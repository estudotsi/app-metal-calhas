# Publicar uma nova versão do app (Android)

Passo a passo para gerar o APK assinado do app Metal Calhas e entregar aos montadores e orçamentistas.

## Antes de começar

- O build de produção usa a API de `src/environments/environment.production.ts` (`https://metalcalhas.tech/api`).
  O backend dessa API precisa já ter as mudanças que o app novo usa.
- A assinatura vem de `android/keystore.properties` e do arquivo `.jks` que ele aponta.
  Os dois ficam **só nesta máquina** (estão no `.gitignore`). Sem eles o APK sai sem assinatura e
  não atualiza o app já instalado. Guarde uma cópia segura do `.jks` e das senhas.
- O Android SDK fica no caminho de `android/local.properties`.

## 1. Subir a versão

Em `android/app/build.gradle`, dentro de `defaultConfig`:

```gradle
versionCode 20        // sempre +1 em relação à versão anterior (número inteiro)
versionName "1.6.1"   // versão que aparece para o usuário
```

- `versionCode` **tem que aumentar** a cada entrega. Se não aumentar, o Android recusa a atualização.
- Mantenha `"version"` do `package.json` igual ao `versionName` para não confundir.

## 2. Gerar o APK

Na raiz do projeto:

```bash
npx ng build                      # gera dist/app-metal-calhas (configuração production)
npx cap sync android              # copia o build para android/app/src/main/assets/public
cd android
./gradlew.bat assembleRelease     # gera o APK assinado
```

Resultado: `android/app/build/outputs/apk/release/app-release.apk`

Para a Play Store, use `./gradlew.bat bundleRelease`, que gera
`android/app/build/outputs/bundle/release/app-release.aab`.

## 3. Conferir antes de distribuir

```bash
# versão gerada
cat android/app/build/outputs/apk/release/output-metadata.json   # versionCode / versionName

# assinatura (deve mostrar CN=Metal Calhas)
"%LOCALAPPDATA%/Android/Sdk/build-tools/<versão>/apksigner.bat" verify --print-certs android/app/build/outputs/apk/release/app-release.apk
```

Se possível, instale primeiro num celular de teste por cima da versão anterior, sem desinstalar.
Assim você confirma que a atualização é aceita e que o login continua funcionando.

## 4. Distribuir (atualização pelo próprio app, a partir da 1.6.0)

No sistema web, entre como Admin e abra **Gerenciamento → App Android**:

1. Em **Publicar nova versão**, escolha o `app-release.apk` e escreva as notas. Elas aparecem no aviso do app.
2. Marque **Obrigatória** só quando quem estiver na versão anterior não puder continuar usando o app,
   por exemplo quando o backend mudou de um jeito que a versão velha quebra.
3. Clique em **Publicar**. A versão é lida do próprio APK. O backend recusa APK de outro app ou mais antigo que o publicado.

O que acontece nos celulares:

- Ao abrir o app, ou ao voltar para ele depois de 30 minutos, aparece **"Nova versão disponível"**.
  A pessoa toca em **Atualizar agora**: o app baixa o APK com barra de progresso e abre o instalador do Android.
  Aí ela toca em **Atualizar**. O Android sempre pede essa confirmação; não existe instalação silenciosa fora da Play Store.
- Na primeira vez, o Android pede para **permitir que o Metal Calhas instale apps**. A pessoa permite, volta e toca em Atualizar agora de novo.
- Se a versão for opcional, dá para tocar em **Depois**. O aviso volta na próxima abertura do app.
- Se for obrigatória, o aviso não fecha até atualizar.
- **Não desinstale** a versão antiga, para não perder o login salvo.

O APK fica no servidor em `{StorageServiceSettings:Path}/app-android/`: só a versão mais recente, mais o `versao.json`.
Os endpoints públicos são `GET api/mobile/app/versao` e `GET api/mobile/app/apk`.

### Quem ainda está numa versão anterior à 1.6.0

Essas versões não têm o aviso. Elas precisam ser atualizadas **uma última vez** pelo Firebase App Distribution
(console do Firebase → App Distribution → Versões → enviar o APK e **adicionar os testadores ou o grupo**)
ou mandando o APK direto para a pessoa. Daí em diante, as atualizações chegam pelo próprio app.

## 5. Registrar

Faça commit da mudança de versão junto com as mudanças da entrega e anote abaixo o que mudou.

## Histórico de versões

| Versão | versionCode | Data       | O que mudou |
|--------|-------------|------------|-------------|
| 1.6.1  | 20          | 14/12/2026 | Versão de teste da atualização pelo próprio app (sem mudanças de tela). |
| 1.6.0  | 19          | 14/12/2026 | Atualização pelo próprio app: aviso de nova versão, download e instalador; versão obrigatória bloqueia o uso. |
| 1.5.0  | 18          | 14/12/2026 | Condomínio, quadra e lote no endereço: aparecem nas listas de atendimentos, agendamentos e concluídos, e podem ser editados nas telas de alterar. |
| 1.4.9  | 17          | 04/10/2026 | (versão anterior) |
