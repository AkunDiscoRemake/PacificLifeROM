<p align="center"><img src="docs/assets/logo.jpg" alt="PacificLifeROM — Mais vida para seu Oculus Go!" width="640"></p>

# PacificLifeROM

Plataforma XR personalizada para o **Oculus Go** (Snapdragon, Android 7.1.1 / API 25, VrApi original), construída em módulos sobre o
pipeline de firmware do projeto [open-pacific](https://github.com/Poket-jony/open-pacific) (MIT). Não é um AOSP: patcheia o
firmware oficial desbloqueado da Meta e adiciona apps e serviços próprios.

> **Honestidade primeiro.** Só consta como testado no Go o que foi realmente testado nele. Status por recurso em [ROADMAP.md](ROADMAP.md).
> O firmware da Meta não é redistribuído: você baixa o pacote oficial. Instalar **regrava partições**; leia [docs/INSTALLATION_PT-BR.md](docs/INSTALLATION_PT-BR.md) e [docs/RECOVERY.md](docs/RECOVERY.md) antes.

## O que já existe (resumo)
| Módulo | Status |
|---|---|
| Pacific Performance (monitor CPU/RAM/térmico/GPU) | HARDWARE TESTED (parcial) |
| Pacific Sideload (explorador + PackageInstaller) | HARDWARE TESTED (parcial: abre e lista; instalação não testada) |
| Desktop: 3 apps reais simultâneos (`ActivityView`, priv-app) | HARDWARE TESTED (parcial; é um painel 2D, **não** janelas flutuantes na Home) |
| Pacific Store (esquema Supabase + RLS) | COMPILED/validado em PostgreSQL local (não em Supabase real) |
| Imagem de sistema com nosso priv-app, flash, fallback `_a` | HARDWARE TESTED |
| Ambientes locais, painéis 3D na Home, navegador, Companion, SDK | **não concluídos** (ver ROADMAP) |

## Documentação
[Relatório da Fase 1](docs/RELATORIO_TECNICO_FASE1.md) · [Arquitetura](ARCHITECTURE.md) · [Roadmap](ROADMAP.md) · [Changelog](CHANGELOG.md) ·
[Instalação (PT-BR)](docs/INSTALLATION_PT-BR.md) · [Installation (EN)](docs/INSTALLATION.md) · [Recuperação](docs/RECOVERY.md) ·
[Solução de problemas](docs/TROUBLESHOOTING.md) · [Atualização](docs/UPDATING.md) · [Desinstalação](docs/UNINSTALLATION.md) ·
[Desenvolvimento](docs/DEVELOPMENT.md) · [Glossário](docs/GLOSSARIO.md) · [Achados no hardware](docs/ACHADOS_HARDWARE.md) · [Plano e resultado do flash](docs/FLASH_PLAN.md) ·
módulos: [Sideload](docs/modules/SIDELOAD.md), [Desktop](docs/modules/DESKTOP_INVESTIGACAO.md), [Painéis do VrShell](docs/modules/PANELS_VRSHELL.md), [Ambientes do Go](docs/modules/ENVIRONMENTS_GO.md)

## Compilar (Windows)
```bash
source tools/env.sh
cd android && ./gradlew.bat :pacific-core:testDebugUnitTest assembleDebug
```

---
## Licença e avisos

* Código e documentação deste repositório: **MIT** (arquivo `LICENSE`).
* Projeto independente: **não é afiliado nem endossado pela Meta/Oculus**. "Oculus", "Meta" e "Gear VR" são marcas dos seus donos.
* **Nenhum binário da Meta é distribuído aqui.** Firmware, APKs do sistema, texturas e bibliotecas (VrApi etc.) ficam fora do repositório; os scripts operam sobre arquivos que você mesmo extrai do seu aparelho.
* O pipeline de firmware usa o projeto [open-pacific](https://github.com/Poket-jony/open-pacific) (MIT, © Jonas Plamann), que **não** está copiado neste repositório.
* **Aviso:** modificar firmware pode inutilizar o aparelho. Leia `docs/FLASH_PLAN.md` e `docs/RECOVERY.md` antes; use por sua conta e risco.
