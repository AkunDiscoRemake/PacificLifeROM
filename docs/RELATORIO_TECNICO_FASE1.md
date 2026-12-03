# PacificLifeROM — Relatório Técnico da Fase 1

Data: 2026-12-03 · Escopo: inspeção do repositório, do PC, compatibilidade e proposta de estrutura.

> **Regra de honestidade deste projeto:** nada aqui foi testado em um Oculus Go. Nenhum
> headset estava conectado durante a Fase 1. Todo recurso carrega um status de
> maturidade (seção 7) e **HARDWARE TESTED só pode ser usado depois de um teste real**.

---

## 1. O que o repositório `Poket-jony/open-pacific` realmente é

**Não é uma distribuição AOSP e não contém código-fonte do Android.** É uma coleção de
46 arquivos (~270 KB): scripts shell/Python que **pegam o firmware oficial desbloqueado
da Meta** (o ZIP "Oculus Go SW Unlock"), aplicam patches binários/smali em APKs do
sistema e reflasheiam a partição `system` + `boot` no slot B.

Licença: MIT (Jonas Plamann). Os binários da Meta **não** são redistribuídos — o usuário
precisa baixar o ZIP oficial.

### O que ele faz (e o que isso significa para nós)

| Componente upstream | O que resolve | Reutilizável por nós? |
|---|---|---|
| `patch_ocms.sh` + `patch/java/.../InstalledApps.java` | Biblioteca do Home lista apps instalados, offline | **Sim** — base da biblioteca offline |
| `patch_horizon.sh` | Login "conta vazia" offline, remove setup inicial | **Sim** (necessário para o shell subir) |
| `patch_companionserver.sh`, `patch_systemux.sh` | Remove bloqueios de primeiro boot (OTA/NUX) | **Sim** |
| `patch_framework.sh` | `compareSignatures` → sempre MATCH | **Reutilizar com cautela — ver 4.1** |
| `patch_boot_magisk.sh` | Boot com Magisk, `KEEPVERITY=false`, `LEGACYSAR=true` | Opcional (root) |
| `build_system_image.sh`, `deploy.sh`, `flash.sh` | Monta `system.img`, grava slot `_b`, mantém `_a` stock | **Sim — é nosso pipeline de entrega** |
| `lib.sh` | Helpers (assinatura, dex2oat no device, hashes) | **Sim** |

Fatos de hardware/OS confirmados **pela documentação do upstream** (não por nós):
kernel 3.18, **sem overlayfs**, dm-verity enforcing, system-as-root, bootloader A/B com
fallback automático para `_a`, `/vendor` dentro de `/system`, partição system ~91% cheia
(≈170 MB livres), zygote 32 e 64 bits, SELinux enforcing, uma app de painel 2D
(`VrDesktopPanelApp`) já existente e platform-signed.

### Invariantes que **não podemos quebrar** (de `AGENTS.md`)
Dez armadilhas silenciosas (boot loop sem log). As mais relevantes para nós:
(1) `KEEPVERITY=false`; (2) odex compilado contra o boot classpath da *base image*;
(3) smali/baksmali ≥ 3.0.9; (7) nunca re-assinar app platform-signed (SIGABRT no zygote)
e manter `com.oculus.uid` com a mesma chave; (10) `deploy.sh` deve reaproveitar `work/`.
O upstream também diz: **não commitar/pushar sem pedir**, e nunca gravar partições fora
dos caminhos revisados de `deploy.sh`/`flash.sh`.

---

## 2. O PC (estado inicial)

| Item | Estado |
|---|---|
| SO | Windows 11 Home 10.0.26300, PowerShell 5.1 + Git Bash |
| RAM / disco | 15,9 GB / C: 337 GB livres (D: 0,5 GB) |
| Git 2.x | ✅ |
| Node.js | ✅ (npm) |
| Python | ❌ só o atalho da Microsoft Store (não funciona) |
| JDK, Android SDK, ADB, fastboot, Gradle, CMake, NDK | ❌ nada instalado |
| WSL2 | ✅ Ubuntu 26.04 (parado) com `python3` e `debugfs`; sem adb/java |
| Oculus Go conectado | ❌ nenhum dispositivo detectado |

Consequência: o **pipeline de firmware do upstream (bash)** deve rodar no **WSL2**, mas o
WSL2 não enxerga USB. O flash exige `usbipd-win` ou o `fastboot.exe` do Windows. O
**código Android nosso** (Java/Kotlin/Gradle) compila nativamente no Windows.

---

## 3. Compatibilidade com Oculus Go / Android 7.1.1

* Base escolhida: **Android 7.1.1 (API 25)** do firmware oficial desbloqueado. Mantida.
* `minSdk = 25`, `targetSdk = 25` para apps de sistema (sem comportamento de API 26+).
* VrApi: o upstream **não mexe** na VrApi; os patches são em shell/biblioteca/primeiro boot.
  Nossa regra: nada de substituir `libvrapi`/`libovrapp`/VrShell nativos.
* **Pré-requisito do usuário:** bootloader já desbloqueado (procedimento oficial da Meta).
  Sem isso nenhum flash é possível. Não vamos automatizar o desbloqueio (apaga dados).
* Versões de firmware: o upstream diz que a build de origem do headset não importa, pois
  `deploy.sh` regrava tudo a partir do ZIP oficial. **A validar em hardware.**

---

## 4. Conflitos entre o pedido e a realidade (decisões necessárias)

### 4.1 Verificação de assinatura vs. patch do upstream
O upstream **neutraliza `PackageManagerService.compareSignatures`** (todo par de pacotes
"combina") e o trust dos painéis. O pedido exige "assinatura de APKs" na Pacific Store.
Isso conflita: **a verificação de assinatura do SO fica enfraquecida** neste sistema.
Decisão proposta: a Store/Sideload fazem **suas próprias verificações em nível de app**
(SHA-256 do APK + assinatura do pacote com chave do desenvolvedor, validada pelo app) e
**documentam claramente** que a barreira do SO é mais fraca. Não vamos prometer o
contrário.

### 4.2 Recursos de design da Apple / Meta
Os "Apple Design Resources" e o "Meta UI Set" têm licenças que, em geral, **limitam o uso
a mockups/plataformas do próprio fabricante** e restringem marcas. Não vamos embarcar
assets, ícones, fontes (SF) ou nomes registrados no sistema. Faremos **design original**
inspirado na linguagem visual (vidro, profundidade, cores) e usaremos fontes/ícones de
licença aberta. **"AppleXR" e "Horizon Mode" são nomes de marca de terceiros**: usar como
nomes de código internos, mas recomendamos nomes próprios (ex.: *Glass* e *Spectrum*) antes
de qualquer distribuição. A confirmar com você.

### 4.3 Janelas Android 2D reais (Desktop)
Plausível mas **não provado**. Pistas reais: (a) o Go já tem `VrDesktopPanelApp`, que
hospeda apps 2D em painéis do VrShell — é o ponto de partida mais barato; (b) Android 7.x
tem multi-window e `VirtualDisplay`; `ActivityView` existe como API oculta. Nada disso foi
verificado neste firmware. O marco "3 apps reais em 3 janelas" será tratado como
**experimento**, e só entra como funcional após teste no headset.

### 4.4 6DoF e mãos via smartphone
Mãos via MediaPipe no celular são viáveis. **6DoF do headset via celular não é
equivalente à posição do headset**: o celular não está rigidamente preso ao Go, e
VIO/SLAM no celular estima a pose *do celular*. Só serve se houver montagem rígida +
calibração mão-olho. Será **EXPERIMENTAL**, e o Go mantém o 3DoF nativo se o celular cair.

### 4.5 OpenXR / Monado
Sem runtime OpenXR para este device/driver conhecido e sem ABI testada. Fica como
**investigação**; nenhuma promessa. VrApi permanece intacta.

### 4.6 Escopo
A lista pedida (20+ apps, Store, SDK, browser…) são anos de trabalho. O plano é
incremental e cada módulo só avança de status com evidência.

---

## 5. Estrutura final proposta

```
PacificLifeROM/
├─ README.md  ARCHITECTURE.md  ROADMAP.md  CHANGELOG.md
├─ docs/                       relatórios, manuais, glossário
├─ upstream-open-pacific/      clone do upstream (git-ignorado; pipeline de firmware)
├─ firmware/                   (futuro) wrappers/patches NOSSOS sobre o upstream, sem binários
├─ android/                    projeto Gradle (compila no Windows)
│  ├─ pacific-core/            biblioteca: status, capacidades, leitores de sistema
│  ├─ pacific-performance/     app: monitor CPU/RAM/térmico  ← primeiro módulo
│  ├─ (futuro) pacific-sideload, pacific-store, pacific-environments, pacific-browser…
│  └─ (futuro) pacific-sdk/
├─ companion/                  (futuro) app de smartphone
├─ backend/supabase/           (futuro) migrations SQL + RLS + edge functions
└─ tools/                      scripts de setup do ambiente Windows
```

Regra: **módulos Android compilam independentes do firmware**. Eles podem ser testados
como APKs comuns instalados com `adb install` num Go já desbloqueado, **antes** de qualquer
alteração de `system`. Só depois entram na imagem. Isso reduz o risco de brick.

---

## 6. Ordem de trabalho

1. ✅ Inspeção · 2. Ambiente (JDK 17, SDK 34, platform-tools, Gradle) ·
3. **`pacific-core` + `pacific-performance`** (compiláveis e com testes de unidade no host) ·
4. `pacific-sideload` (PackageInstaller) · 5. Experimento de janelas 2D no headset ·
6. Schema Supabase + RLS · 7. Environments · 8. Browser (investigação) · 9. Companion.

## 7. Matriz de status (todos sem teste em hardware)

| Recurso | Status |
|---|---|
| Pipeline de firmware (upstream) | Existente; **não executado por nós** |
| pacific-core / pacific-performance | em desenvolvimento → alvo COMPILED |
| Desktop multitarefa | EXPERIMENTAL (não iniciado) |
| Store / Environments / Sideload / Browser / SDK | não iniciados |
| Rastreamento de mãos | EXPERIMENTAL (não iniciado) |
| 6DoF via celular | EXPERIMENTAL / possivelmente BLOCKED |
| OpenXR/Monado | BLOCKED até investigação |

## 8. Riscos

* Flash de `system`/`boot`: risco de boot loop; mitigado por slot `_a` stock e bootloader
  intocado (segundo a doc do upstream — **não verificado por nós**).
* Re-assinatura de apps de sistema e trust flip: ver 4.1.
* Firmware da Meta não pode ser redistribuído.
* Licenças de assets (ver 4.2 e Environments).
