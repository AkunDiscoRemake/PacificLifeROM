# Roadmap e status (atualizado em 2026-12-03)

Legenda: IMPLEMENTED · COMPILED · EMULATOR TESTED · HARDWARE TESTED · EXPERIMENTAL · BLOCKED. "Parcial" = parte observada no Go, o resto não.
Nada abaixo foi testado em emulador (não há emulador instalado).

## Funciona e foi visto no Oculus Go (HARDWARE TESTED)
| Item | Evidência |
|---|---|
| Pipeline de firmware, imagem derivada, flash do `system_b`, fallback `_a` | 5 flashes; boot 30 s; `su` uid 0; 30 apps na biblioteca; `_a` testado: sobe, dados mantidos |
| Logo de boot do projeto | confirmada pelo usuário: em pé e correta (PNG pré-girado 180°) |
| Navegador do Go | estava rejeitado pelo VrShell re-assinado (log: `isTrusted=false`); patch de 1 branch; **abre e carrega páginas (confirmado pelo usuário)** |
| Desktop: 3 apps reais ao mesmo tempo (`ActivityView`, priv-app) | 4 atividades RESUMED simultâneas (`dumpsys`); controle funciona (usuário). É um painel 2D, **não** janelas na Home |
| Pacific Performance | lê CPU/RAM/frequências/GPU/térmico no Go (via logcat); o visual não foi conferido por mim |
| Pacific Sideload | abre e lista `/sdcard`; instalação com confirmação **não testada** |

## Construído e testado só no PC (COMPILED)
| Item | Evidência |
|---|---|
| `pacific-core` | 49 testes de unidade (perf, apk/hash/verificador, **companheiro: 28**) |
| Protocolo do Companion | pareamento, quadros autenticados, mãos, reconexão, frescor, sincronização de relógio. **Sem** app do celular nem transporte (docs/modules/COMPANION.md) |
| Developer SDK (`pacific-sdk`) | 9 testes; exemplo **instalado mas não executado** (docs/SDK.md) |
| Verificação de assinatura no Sideload | lógica testada; aviso na tela **não visto** |
| Pacific Store (Supabase) | migração + RLS validadas em PostgreSQL local (8 blocos de ataque); **não** em Supabase real; sem Edge Functions nem cliente no headset |
| Conversor panorama→ambiente (KTX ASTC 4×4) | estrutura idêntica ao arquivo stock da Meta; o Home **não** o carregou |

## Parado, bloqueado ou não iniciado
| Item | Situação |
|---|---|
| Ambientes locais na Home | **PARADO a pedido do usuário.** O Home só fala HTTPS e valida certificado; CA local restrita foi desenhada, instalada num teste e **removida**; último teste inválido (defeito meu no túnel) |
| Até 5 janelas flutuantes na Home | **não iniciado.** O VrShell só liga painéis que conhece pelo nome (sonda medida); rota restante exige código do framework de painel da Meta e novo flash |
| Companion: app do celular, MediaPipe, 6DoF, transporte | não iniciado; 6DoF via celular não equivale à pose do headset |
| Navegador "muito melhor que o stock" | não iniciado (só o stock voltou a funcionar) |
| Pacific Store: catálogo/cliente, fontes configuráveis | não iniciado; **sem** Gear VR Vault (arquivo sem licença declarada) |
| AppleXR / Horizon Mode | não iniciado (assets de design da Apple/Meta têm licença restritiva: design original) |
| Perfis de performance (Balanced/Performance/Cool/Battery) | não iniciado: exigem privilégio e não podem forçar frequências inseguras |
| Settings, Library, File Manager, Control Center, Gallery, Recorder, Backup, Updater, Permissions, Runtime Manager, Tracking Studio, Developer Tools | não iniciados |
| OpenXR / Monado | BLOCKED até investigação |
| Desligar pelo botão de energia | **bug encontrado**: o diálogo "Desligar" derruba o `system_server` (`SIGABRT`); causa não investigada |

* [x] UIs novas + ícones novos para os apps Pacific (temas Glass/Spectrum) — COMPILED, renderizado no Go. Tema global da Home: não feito (risco).
