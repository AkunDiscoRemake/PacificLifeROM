# Arquitetura (rascunho da Fase 1)

Duas camadas independentes:

1. **Firmware** — `upstream-open-pacific/` (scripts que patcheiam o ZIP oficial da Meta e
   gravam o slot `_b`; `_a` permanece stock). Roda em bash (WSL2). Flash exige USB.
2. **Apps/serviços Android** — `android/` (Gradle, Java, minSdk/targetSdk 25). Compilam no
   Windows e, enquanto não forem integrados à imagem, instalam como APKs comuns via ADB.

Princípio: um módulo só entra na imagem de sistema depois de funcionar como APK comum.
Detalhes e conflitos conhecidos: [docs/RELATORIO_TECNICO_FASE1.md](docs/RELATORIO_TECNICO_FASE1.md).

Fluxo do primeiro módulo:
`/proc, /sys` → `SysfsReader` (null se ilegível) → parsers puros (`CpuStat`, `MemInfo`,
`ThermalZone`, testáveis no host) → `MainActivity` (exibe; nunca estima o que não existe).
