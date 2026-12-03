# Pacific Sideload

**Status: COMPILED** (APK debug gerado; 5 testes de unidade da lógica no host). **Não testado em emulador nem no Oculus Go.**

## Para que serve
Instalar APKs direto no headset, sem PC/ADB: navegar pelos arquivos, ver ícone/nome/versão,
checar compatibilidade, instalar/atualizar/desinstalar e consultar o histórico.

## Como funciona
```
MainActivity (explorador: só pastas e .apk)
   └─ DetailActivity ── ApkInfo.read()  → PackageManager.getPackageArchiveInfo (ícone, nome, versão, minSdk)
        │                               → ZipFile lê lib/<abi>/ → ApkCompatibility.evaluate (core, puro)
        │                               → Hashing.sha256 (thread separada)
        ├─ Install/Update → Installer.install(): PackageInstaller session (MODE_FULL_INSTALL),
        │                   grava base.apk com barra de progresso, commit(IntentSender)
        │                   → InstallReceiver recebe STATUS_PENDING_USER_ACTION e abre a
        │                     tela de confirmação do PRÓPRIO Android; resultado vai ao History
        └─ Uninstall → Intent ACTION_UNINSTALL_PACKAGE (o sistema pede confirmação)
```
## Arquivos
* `pacific-core/.../apk/ApkCompatibility.java` — regras (minSdk > API do aparelho, ABI ausente = incompatível; targetSdk maior = aviso).
* `pacific-core/.../apk/Hashing.java` — SHA-256 em streaming.
* `pacific-sideload/.../{ApkInfo,Installer,InstallReceiver,History,MainActivity,DetailActivity,HistoryActivity}.java`.

## Segurança
Nunca confirma nem contorna a instalação: sempre a UI oficial do instalador. Não verifica
assinatura de desenvolvedor (isso será da Store); o SHA-256 é só exibido. Lembrete: o
firmware upstream enfraquece a checagem de assinatura do SO (ver relatório, 4.1).

## Limitações / a validar no Go
* Permissão de armazenamento: com targetSdk 25 é concedida na instalação; **não confirmado** que o app de sistema/VR consegue listar `/sdcard`.
* Se o instalador de pacotes do Go tem UI utilizável em VR — **desconhecido**; é o principal risco.
* Barra de progresso cobre a cópia para a sessão, não a fase interna do sistema.
* "Compatível" = nenhuma incompatibilidade detectada, não garantia de execução.
* Sem lista de apps instalados nem desinstalação a partir do histórico (futuro).

## Compilar e testar
`source tools/env.sh && cd android && ./gradlew.bat :pacific-core:testDebugUnitTest :pacific-sideload:assembleDebug`
Teste manual (pendente): `adb install -r pacific-sideload-debug.apk`, copiar um APK para `/sdcard/Download`, instalar.
