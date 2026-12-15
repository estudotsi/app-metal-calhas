package br.com.metalcalhas.app;

import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import androidx.core.content.FileProvider;
import androidx.core.content.pm.PackageInfoCompat;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Atualização do app sem loja: baixa o APK publicado no backend e abre o instalador do Android.
 * O Android sempre pede a confirmação do usuário ("Atualizar"); não existe instalação silenciosa.
 */
@CapacitorPlugin(name = "NativeAppUpdate")
public class NativeAppUpdatePlugin extends Plugin {
    private static final String APK_MIME = "application/vnd.android.package-archive";
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @PluginMethod
    public void getVersion(PluginCall call) {
        try {
            PackageInfo info = getContext()
                .getPackageManager()
                .getPackageInfo(getContext().getPackageName(), 0);
            JSObject response = new JSObject();
            response.put("versionCode", PackageInfoCompat.getLongVersionCode(info));
            response.put("versionName", info.versionName);
            call.resolve(response);
        } catch (PackageManager.NameNotFoundException exception) {
            call.reject("Não foi possível ler a versão do aplicativo.");
        }
    }

    @PluginMethod
    public void downloadAndInstall(PluginCall call) {
        String url = call.getString("url");
        String sha256 = call.getString("sha256");

        if (url == null) {
            call.reject("Endereço da atualização não informado.");
            return;
        }

        executor.execute(() -> {
            try {
                File apk = apkFile();
                boolean jaBaixado = sha256 != null && apk.exists() && sha256.equalsIgnoreCase(hash(apk));
                if (!jaBaixado) {
                    download(url, apk);
                    if (sha256 != null && !sha256.equalsIgnoreCase(hash(apk))) {
                        apk.delete();
                        throw new IOException("O arquivo baixado está corrompido. Tente novamente.");
                    }
                }

                getActivity().runOnUiThread(() -> install(call, apk));
            } catch (Exception exception) {
                call.reject(exception.getMessage() == null
                    ? "Não foi possível baixar a atualização."
                    : exception.getMessage());
            }
        });
    }

    private void install(PluginCall call, File apk) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
            && !getContext().getPackageManager().canRequestPackageInstalls()) {
            Intent settings = new Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:" + getContext().getPackageName()));
            settings.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(settings);
            call.reject(
                "Permita que o Metal Calhas instale atualizações e toque em Atualizar de novo.",
                "SEM_PERMISSAO");
            return;
        }

        Uri uri = FileProvider.getUriForFile(
            getContext(),
            getContext().getPackageName() + ".fileprovider",
            apk);
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(uri, APK_MIME);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        getContext().startActivity(intent);
        call.resolve();
    }

    private File apkFile() throws IOException {
        File pasta = new File(getContext().getCacheDir(), "atualizacao");
        if (!pasta.exists() && !pasta.mkdirs())
            throw new IOException("Não foi possível preparar a pasta da atualização.");
        return new File(pasta, "metal-calhas.apk");
    }

    private void download(String targetUrl, File destino) throws IOException {
        File temporario = new File(destino.getParentFile(), destino.getName() + ".part");
        HttpURLConnection connection = (HttpURLConnection) new URL(targetUrl).openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(30_000);
        connection.setReadTimeout(120_000);

        try {
            int status = connection.getResponseCode();
            if (status < 200 || status >= 300)
                throw new IOException("Falha ao baixar a atualização (HTTP " + status + ").");

            long total = connection.getContentLengthLong();
            long baixado = 0;
            int ultimoPercentual = -1;

            try (InputStream input = new BufferedInputStream(connection.getInputStream());
                 OutputStream output = new FileOutputStream(temporario)) {
                byte[] buffer = new byte[64 * 1024];
                int read;
                while ((read = input.read(buffer)) != -1) {
                    output.write(buffer, 0, read);
                    baixado += read;
                    if (total > 0) {
                        int percentual = (int) (baixado * 100 / total);
                        if (percentual != ultimoPercentual) {
                            ultimoPercentual = percentual;
                            JSObject progresso = new JSObject();
                            progresso.put("percentual", percentual);
                            notifyListeners("progresso", progresso);
                        }
                    }
                }
            }

            if (destino.exists() && !destino.delete())
                throw new IOException("Não foi possível substituir a atualização anterior.");
            if (!temporario.renameTo(destino))
                throw new IOException("Não foi possível salvar a atualização.");
        } finally {
            connection.disconnect();
            if (temporario.exists()) temporario.delete();
        }
    }

    private String hash(File file) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (InputStream input = new FileInputStream(file)) {
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = input.read(buffer)) != -1) digest.update(buffer, 0, read);
        }
        StringBuilder result = new StringBuilder();
        for (byte b : digest.digest()) result.append(String.format("%02x", b));
        return result.toString();
    }
}
