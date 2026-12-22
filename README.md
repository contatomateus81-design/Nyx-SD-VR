# NYX Spatial Desktop

Aplicativo Android nativo em Kotlin para criar uma área de trabalho em realidade aumentada (AR), com janelas Web independentes posicionadas no ambiente.

> **Estado atual:** fundação Android e CI. A sessão AR, o rastreamento, os gestos e as janelas espaciais serão implementados nas próximas etapas.

## Escopo da primeira versão

- AR exclusivamente; sem VR/Cardboard, PC, spacedesk ou espelhamento externo.
- Aplicativo independente executado no próprio telefone.
- Janelas Web independentes, com layouts livres e organizados.
- Gestos locais para mover, selecionar e criar janelas.
- Processamento de câmera e mãos no dispositivo.

A experiência espacial completa exige um dispositivo compatível com ARCore. A compatibilidade será verificada pelo próprio aplicativo em tempo de execução; não é inferida apenas pelo modelo do telefone.

## Stack inicial fixada

| Componente | Versão |
|---|---:|
| Android Gradle Plugin | 8.13.2 |
| Gradle | 8.13 |
| Kotlin | 2.2.20 |
| JDK | 17 |
| Android compile/target SDK | 36 |
| Android min SDK | 26 |
| ABI inicial | arm64-v8a |

## Build e testes

O fluxo padrão é o GitHub Actions. Em um ambiente com Android SDK e JDK 17:

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

O workflow `.github/workflows/android-ci.yml` executa testes e build em pushes para `main` e branches `feat/**`, além de pull requests para `main`. O APK de depuração é publicado como artefato `nyx-spatial-debug.apk`.

## Permissões

A fundação inicial não solicita permissão de câmera. Ela será declarada e solicitada somente quando a etapa de inicialização AR estiver implementada.

## Segurança e privacidade

Frames de câmera e landmarks de mãos devem ser processados localmente. Segredos de assinatura de release nunca devem ser commitados; quando necessários, serão configurados como GitHub Actions Secrets.
