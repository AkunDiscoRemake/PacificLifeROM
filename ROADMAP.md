# Roadmap e status

Legenda: IMPLEMENTED · COMPILED · EMULATOR TESTED · HARDWARE TESTED · EXPERIMENTAL · BLOCKED
(Atualizado em 2026-12-03. "Parcial" = parte do comportamento foi observada no Go, o resto não.)

| Item | Status | Observação |
|---|---|---|
| Ambiente de build (JDK17, SDK34, WSL, usbipd) | feito | |
| Pipeline de firmware (upstream) + imagem derivada | HARDWARE TESTED | extração, build host/device, flash, boot, fallback `_a` |
| pacific-core (13 testes de unidade) | COMPILED | |
| Pacific Performance | HARDWARE TESTED (parcial) | dados lidos no Go; visual não conferido por mim |
| Pacific Sideload | HARDWARE TESTED (parcial) | instalação com confirmação **não testada** |
| Desktop: apps reais simultâneos | HARDWARE TESTED (parcial) | 4 atividades RESUMED; controle funciona (relato do usuário). Painel único 2D |
| Desktop: até 5 janelas flutuantes na Home | EXPERIMENTAL / não iniciado | rota: ocupar um painel que o VrShell já liga por nome; exige código do framework de painel extraído do firmware |
| Pacific Store (Supabase) | COMPILED (schema + RLS testados em PostgreSQL local) | Edge Functions, cliente no headset e Supabase real: não feitos. **Sem** integração com o Gear VR Vault (ver abaixo) |
| Ambientes locais (Home do Go) | PARADO a pedido do usuário (rota HTTPS+CA restrita desenhada, último teste inválido; tudo desfeito no aparelho) | formato e query mapeados; APK com endpoint local gerado e instalado; **comportamento da Home não verificado**; conversor panorama→KTX pronto e validado contra o arquivo stock (estrutura); carregamento pelo Home não verificado |
| Tela de boot com a logo do projeto | HARDWARE TESTED | confirmada pelo usuário: em pé e correta (PNG pré-girado 180°) |
| Pacific Browser (stock funcionando) | HARDWARE TESTED (abre e carrega páginas, confirmado pelo usuário) | causa medida: o painel do navegador rejeita o VrShell re-assinado; patch de 1 branch no dex; ver docs/modules/BROWSER.md |
| Interfaces AppleXR / Horizon Mode | não iniciado | licenças de design da Apple/Meta restringem uso de assets: design original |
| Companion (MediaPipe, 6DoF) | não iniciado | 6DoF via celular não equivale à pose do headset |
| Pacific Environments (biblioteca) | não iniciado | depende do caminho local acima |
| Developer SDK, Control Center, Gallery, Recorder, Backup… | não iniciado | `pacific-core` + `CapabilityProbe` são a base |
| OpenXR / Monado | BLOCKED até investigação | |

**Sobre o "Gear VR Vault":** é um arquivo comunitário sem licença/termos declarados, com APKs re-assinados de apps comerciais. A Pacific Store
não será ligada a ele. Plano: fontes configuráveis com verificação de SHA-256 e catálogo padrão só com licenças claras.
