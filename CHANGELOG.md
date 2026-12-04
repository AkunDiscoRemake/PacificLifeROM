# Changelog
## 0.1.0 — 2026-12-03
* Relatório técnico da Fase 1; ambiente portátil (JDK 17, Android SDK 34, ADB 37, Gradle 8.7).
* pacific-core (FeatureStatus, CapabilityProbe, parsers /proc e /sys) com 6 testes de unidade.
* pacific-performance 0.1.0 (monitor somente-leitura) — APK debug compilado.

## 0.2.0 — 2026-12-03
* pacific-sideload 0.1.0: explorador de APK, detalhes, compatibilidade, instalação via PackageInstaller com confirmação do sistema, desinstalação, histórico. COMPILED.
* pacific-core: `ApkCompatibility`, `Hashing` (SHA-256) + 5 testes (11 no total).

## 0.2.1 — 2026-12-03
* Primeiro teste em Oculus Go real: Performance e Sideload instalados e abertos. Achados em docs/ACHADOS_HARDWARE.md.
* Fix: unidade térmica das zonas tsens (décimos de °C); valores implausíveis não são mais exibidos como temperatura. 8 testes no core.
* Performance agora também escreve o relatório no logcat (tag PacificPerf), pois o painel VR não pode ser capturado por screencap.

## 0.3.0 — 2026-12-03
* pacific-desktop-lab: app de investigação (não é produto). Mede o que um app comum consegue fazer com displays virtuais no Go.
* Achado: MANAGE_ACTIVITY_STACKS é signature|privileged; priv-app basta. Multi-window nativo desligado no stock.

## 0.4.0 — 2026-12-03
* pacific-desktop-host: priv-app experimental (3 ActivityView, 3 apps reais). COMPILED; só funciona de /system/priv-app.
* firmware/inject_priv_app.sh + tools/run-inject.sh: imagem derivada system_pacific.img (nosso app injetado numa CÓPIA). Verificada por readback+fsck. Nada gravado no headset.
* docs/FLASH_PLAN.md.

## 0.5.0 — 2026-12-03
* Flash do OpenPacific + nosso priv-app no Go (slot _a stock, _b custom, sem wipe). Ver docs/FLASH_PLAN.md.
* Desktop Host: 3 apps reais em 3 ActivityView, 4 atividades RESUMED simultâneas (dumpsys). Apps embutidos precisam de allowEmbedded="true".

## 0.6.0 — 2026-12-03
* Teste do fallback `_a` no Go (boot, dados mantidos). Tela de boot com a logo do projeto (imagem de sistema derivada pronta, não gravada).
* Pacific Store: migração SQL + RLS (`backend/supabase`) validada em PostgreSQL local; 8 blocos de testes de ataque passam.
* Home do Go: ambientes = `home_cubemap_assets` (KTX ASTC 4x4, 4096x2048); `tools/home/build-local-graph.sh` gera o VrHome com endpoint local com 4 proteções; descoberta do bug de comprimento do `hbctool`.
* Documentação completa: instalação (PT/EN), recuperação, solução de problemas, atualização, desinstalação, desenvolvimento, glossário.

## 0.7.0 — 2026-12-03
* Navegador do Go consertado (patch de confiança do painel, só no dex) e confirmado funcionando; cópia do original guardada.
* Logo de boot confirmada (pré-girada 180°). CA local de ambientes adicionada e **removida**; ambientes parados.
* Protocolo do Companion (28 testes), Developer SDK (9 testes + exemplo), verificação de assinatura/hash (8 testes) e aviso no Sideload.
* Testes mutados para provar que falham; um teste vazio do SDK foi encontrado e corrigido.

## 0.3.0 — 2026-12-03
* Novo módulo `pacific-ui`: temas Glass/Spectrum (WCAG AA, 6 testes), kit de componentes, ícones em código e renderizador de prévia no aparelho.
* Performance, Sideload e SDK Sample redesenhados; ícones de launcher novos para os 5 apps. Detalhes em docs/modules/UI.md.
* Pílulas de status não quebram mais linha. Testes: core 49, sdk 9, ui 6 — todos passando.

## 0.4.0 — 2026-12-03
* Novo app **Pacific Files** (gerenciador de arquivos): lixeira recuperável, nunca sobrescreve, progresso/cancelar, miniaturas, ordenação natural. 18 testes no host + autoteste no Go. Detalhes em docs/modules/FILES.md.
* Pacific Sideload: `DetailActivity` exportada para o Files abrir APKs. Ícones novos no kit pacific-ui.
