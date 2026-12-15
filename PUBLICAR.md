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
versionCode 18        // sempre +1 em relação à versão anterior (número inteiro)
versionName "1.5.0"   // versão que aparece para o usuário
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

## 4. Distribuir

- Renomeie o arquivo com a versão, por exemplo `metal-calhas-1.5.0.apk`, e envie aos usuários.
- No celular: abrir o arquivo, permitir "instalar apps desconhecidos" se o Android pedir, e tocar em **Atualizar**.
  **Não desinstale** a versão antiga, para não perder o login salvo.

## 5. Registrar

Faça commit da mudança de versão junto com as mudanças da entrega e anote abaixo o que mudou.

## Histórico de versões

| Versão | versionCode | Data       | O que mudou |
|--------|-------------|------------|-------------|
| 1.5.0  | 18          | 14/12/2026 | Condomínio, quadra e lote no endereço: aparecem nas listas de atendimentos, agendamentos e concluídos, e podem ser editados nas telas de alterar. |
| 1.4.9  | 17          | 04/10/2026 | (versão anterior) |
