# Roadmap e status

Legenda: IMPLEMENTED · COMPILED · EMULATOR TESTED · HARDWARE TESTED · EXPERIMENTAL · BLOCKED

| Fase | Item | Status |
|---|---|---|
| 1 | Inspeção, relatório, ambiente de build | feito (ambiente: JDK17, SDK34, ADB) |
| 2 | pacific-core, pacific-performance | HARDWARE TESTED parcial (ver docs/ACHADOS_HARDWARE.md) |
| 3 | UI Glass/Spectrum (nomes de código AppleXR/Horizon Mode) | não iniciado |
| 4 | Troca de interface sem reboot | não iniciado |
| 5 | Desktop (3 apps 2D reais) | HARDWARE TESTED (parcial): 3 apps reais RESUMED ao mesmo tempo via ActivityView (priv-app, apps com allowEmbedded). Visual/entrada/3D não verificados. Antes: split-screen BLOCKED no stock; via ActivityView exige priv-app na imagem (MANAGE_ACTIVITY_STACKS, medido). Ver docs/modules/DESKTOP_INVESTIGACAO.md |
| 6 | Sideload (PackageInstaller) | HARDWARE TESTED parcial: abre e lista /sdcard; instalação não testada |
| 7 | Store/Supabase, Environments, Browser | não iniciados |
| 8 | Companion (mãos MediaPipe; 6DoF) | EXPERIMENTAL, não iniciado |
| 9 | OpenXR/Monado | BLOCKED até investigação |
| 10 | SDK, docs completas, manuais | parcial (relatório Fase 1) |

Nada acima é HARDWARE TESTED.
