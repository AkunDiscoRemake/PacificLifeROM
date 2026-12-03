# PacificLifeROM

Plataforma XR personalizada para o **Oculus Go** (Snapdragon 821, Android 7.1.1/API 25,
VrApi original), construída em módulos sobre o pipeline de firmware do projeto
[open-pacific](https://github.com/Poket-jony/open-pacific) (MIT).

> **Honestidade primeiro:** nenhum recurso foi testado em um Oculus Go até agora.
> Veja a matriz de status em [ROADMAP.md](ROADMAP.md). O firmware da Meta não é
> redistribuído; você baixa o ZIP oficial de desbloqueio.

## Estado atual (Fase 1)
* Relatório técnico: [docs/RELATORIO_TECNICO_FASE1.md](docs/RELATORIO_TECNICO_FASE1.md)
* `android/pacific-core` — status de recursos, `CapabilityProbe`, leitores de /proc e /sys. **COMPILED**, 6 testes de unidade no host passando.
* `android/pacific-performance` — monitor somente-leitura (CPU, RAM, frequências, térmico). **COMPILED**; não executado em emulador nem no Go.

## Compilar (Windows)
```bash
source tools/env.sh          # JDK 17 + SDK + Gradle portáteis
cd android
./gradlew.bat :pacific-core:testDebugUnitTest :pacific-performance:assembleDebug
# APK: android/pacific-performance/build/outputs/apk/debug/
```
Instalar num Go já desbloqueado e com ADB: `adb install -r <apk>` (**não testado**).
