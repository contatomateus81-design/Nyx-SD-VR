# NYX Spatial Desktop

Aplicativo Android nativo em Kotlin para criar uma área de trabalho em realidade aumentada (AR), com janelas Web independentes posicionadas no ambiente.

> **Estado atual:** fundação Android, verificação de compatibilidade ARCore e ciclo de vida inicial da sessão. Renderização espacial, rastreamento visual, gestos e janelas serão implementados nas próximas etapas.

## Escopo da primeira versão

- AR exclusivamente; sem VR/Cardboard, PC, spacedesk ou espelhamento externo.
- Aplicativo independente executado no próprio telefone.
- Janelas Web independentes, com layouts livres e organizados.
- Gestos locais para mover, selecionar e criar janelas.
- Processamento de câmera e mãos no dispositivo.

A experiência espacial completa exige um dispositivo compatível com ARCore. A compatibilidade é verificada pelo próprio aplicativo em tempo de execução; não é inferida apenas pelo modelo do telefone. O ARCore é declarado como opcional para que aparelhos incompatíveis ainda possam abrir a tela de diagnóstico.

## Stack inicial fixada

| Componente | Versão |
|---|---:|
| Android Gradle Plugin | 8.13.2 |
| Gradle | 8.13 |
| Kotlin | 2.2.20 |
| JDK | 17 |
| Android compile/target SDK | 36 |
| Android min SDK | 26 |
| ARCore SDK | 1.58.0 |
| ABI inicial | arm64-v8a |

## Build e testes

O fluxo padrão é o GitHub Actions. Em um ambiente com Android SDK e JDK 17:

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

O workflow `.github/workflows/android-ci.yml` executa testes e build em pushes para `main` e branches `feat/**`, além de pull requests para `main`. O APK de depuração é publicado como artefato `nyx-spatial-debug.apk`.

## Permissões

A permissão de câmera é declarada no manifesto, mas só é solicitada quando o usuário toca em **Iniciar AR**. O aplicativo não inicia a câmera durante a abertura normal.

## Segurança e privacidade

Frames de câmera e landmarks de mãos devem ser processados localmente. Segredos de assinatura de release nunca devem ser commitados; quando necessários, serão configurados como GitHub Actions Secrets.
