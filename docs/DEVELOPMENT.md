# Desenvolvimento (DEVELOPMENT)

## Estrutura do repositório
```
android/                 projeto Gradle (Java, minSdk/targetSdk 25)
  pacific-core/          biblioteca: FeatureStatus, CapabilityProbe, leitores /proc e /sys, ApkCompatibility, Hashing  (13 testes de unidade)
  pacific-performance/   monitor somente-leitura (CPU, RAM, frequências, térmico, GPU)
  pacific-sideload/      explorador de APK + instalação pelo PackageInstaller oficial
  pacific-desktop-lab/   experimento (descartável): o que um app comum consegue com displays virtuais
  pacific-desktop-host/  priv-app experimental: ActivityView (3 apps reais) + gerenciador 2D (plano B)
backend/supabase/        migração SQL + testes de RLS (validados em PostgreSQL local)
firmware/                scripts que alteram uma CÓPIA da imagem (priv-app, tela de boot)
tools/                   ambiente (env.sh, wsl-env.sh), extração/inspeção, Home (Hermes), análise de painéis
docs/                    relatórios, manuais, módulos, glossário
upstream-open-pacific/   clone do upstream (git-ignorado; só referência)
```

## Compilar e testar
```bash
source tools/env.sh                 # JDK 17, SDK 34, Gradle portáteis
cd android
./gradlew.bat :pacific-core:testDebugUnitTest      # testes de unidade (rodam no PC)
./gradlew.bat assembleDebug                        # todos os APKs
adb install -r pacific-performance/build/outputs/apk/debug/pacific-performance-debug.apk
```
`android/local.properties` (git-ignorado) deve conter `sdk.dir=C:/Users/<você>/pacific-env/sdk`.
Banco da loja: `wsl -u root -- bash backend/supabase/tests/run.sh` (cria um banco descartável e roda os testes de RLS).

## Regras do projeto
1. **Status honesto.** Todo recurso é IMPLEMENTED, COMPILED, EMULATOR TESTED, HARDWARE TESTED, EXPERIMENTAL ou BLOCKED (`FeatureStatus`). Nunca diga "testado no Go" sem ter testado.
2. **Não invente valores.** O que o kernel não expõe aparece como "unavailable". Unidades inferidas são marcadas (ex.: `0.1C inferred`).
3. **Imagem de sistema: sempre numa cópia.** Os scripts de `firmware/` recusam sobrescrever, tratam stderr do `debugfs` como erro, releem o arquivo gravado e comparam o SHA-256.
4. **Código da Meta nunca é versionado.** `work/`, `downloads/`, `*.img`, `*.apk` estão no `.gitignore`.
5. **Uma coisa por vez, reversível.** Preferir `adb install -r` (desfaz com `adb uninstall`) a regravar partições.

## Como adicionar um módulo Android
Crie `android/pacific-<nome>` com um `build.gradle` (copie o de `pacific-performance`), `namespace`, `minSdk 25`, `targetSdk 25`; inclua em `android/settings.gradle`.
Lógica pura vai para `pacific-core` (testável no PC); `Context`/UI ficam no app. Registre o status em `ROADMAP.md` e `CHANGELOG.md`.

## Ferramentas de análise (somente leitura)
`tools/analysis/*.sh` (painéis do VrShell, ambientes, bundle Hermes), `tools/home/` (patch do endpoint e servidor de teste), `tools/boot/`.
Saídas contêm código da Meta e ficam em `~/open-pacific/work` (WSL), fora do git.

## Debug no headset
O painel VR não é capturável por `screencap` nem por `uiautomator`: escreva no `logcat` com uma tag própria. Há captura contínua em
`work/logs/logcat-live.txt`. O headset precisa estar **em uso** para que `am start` funcione. Mais em `docs/TROUBLESHOOTING.md`.
