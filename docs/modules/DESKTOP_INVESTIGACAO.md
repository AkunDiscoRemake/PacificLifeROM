# Pacific Desktop — investigação de janelas 2D (2026-12-03)

**Status: EXPERIMENTAL / investigação.** Medido no Go real (firmware stock, adb shell, somente leitura).
Objetivo: provar 3 apps Android reais rodando ao mesmo tempo em janelas independentes. **Ainda não provado.**

## O que foi medido
| # | Fato | Evidência |
|---|---|---|
| 1 | Apps 2D vão para o **Stack 1 do display 0** (2560x1440), em tela cheia. O VrShell vive sozinho no Stack 0. | `dumpsys activity activities`, `am stack list` |
| 2 | Com 2 apps abertos em sequência só **1 fica RESUMED**; o outro vai a **STOPPED**. O VrShell também fica STOPPED quando um app 2D está na frente. | `dumpsys activity activities` (Performance STOPPED, Sideload RESUMED) |
| 3 | Cada Activity tem sua própria *layer* no SurfaceFlinger; o VrShell (uid system, `ACCESS_SURFACE_FLINGER`) é quem as apresenta no mundo VR. | `dumpsys SurfaceFlinger` |
| 4 | O `com.oculus.systemux` cria um **VirtualDisplay** privado (`AndroidPanelLayer`, 770x241, display 2, FLAG_PRIVATE). Prova que o SO já usa displays virtuais com conteúdo Android. | `dumpsys display` |
| 5 | `VrDesktopPanelApp` (8,5 KB) **não tem Activity**: só `PanelService` (`com.oculus.vrshell.SHELL_MAIN`, `supports_layers=true`), um plugin carregado pelo VrShell. **Correção** do relatório da Fase 1, que o tratava como hospedeiro de apps 2D. | `aapt2 dump xmltree` |
| 6 | `am start` desta versão **não tem `--display`**. Existem `am stack start/movetask/resize/resize-docked-stack/move-top-activity-to-pinned-stack`. | `am` help |
| 7 | `freeform_window_management`, PiP e `vr.mode` não são declarados como features. | `CapabilityProbe` no aparelho |

**Não medido (não tire conclusões):** `framework.jar` do aparelho é só um stub de 306 bytes, então
buscar strings nele não prova a ausência de APIs ocultas (`ActivityView`, `setLaunchDisplayId`).
Isso só se verifica com as classes do boot image ou testando por reflexão.

## Caminhos candidatos
| Caminho | Precisa de | Risco | Estado |
|---|---|---|---|
| A. Split-screen/docked via `am stack movetask <id> 3` | nada de root; depende de o VrShell tolerar e de a config de split-screen estar ativa | baixo (reversível) | **a testar** |
| B. Displays virtuais próprios + atividades neles (`ActivityContainer`/`ActivityView`, ocultos) | permissões de assinatura (`INTERNAL_SYSTEM_WINDOW`, provável) → app de sistema na imagem (pipeline OpenPacific, que já neutraliza `compareSignatures`) | médio: toca `/system` | só após A e com sua confirmação |
| C. Integrar como plugin do VrShell (`SHELL_MAIN`, layers) | engenharia reversa do VrShell nativo | alto | descartado por ora |

## Experimento A (proposto, não executado)
```
am stack list                              # anotar ids de task
am stack movetask <taskA> 3 true           # 3 = DOCKED_STACK_ID (Android 7.x), a confirmar
am stack movetask <taskB> 1 false          # outro em fullscreen
dumpsys activity activities                # há 2 telas visíveis? estados RESUMED/PAUSED?
```
Reversão: `am stack movetask <taskA> 1 true` ou `am stack remove 3`; pior caso reiniciar o headset.
Critério de sucesso: duas Activities visíveis ao mesmo tempo com estados saudáveis. Mesmo assim,
serão no máximo 2 janelas sobre o MESMO display, apresentadas pelo VrShell como um painel só:
**não são painéis independentes no espaço 3D**. Isso exigiria o caminho B/C.

## Resultado do experimento A (executado em 2026-12-03, Go real, firmware stock)
`am stack movetask 13 3 true` →
`IllegalStateException: moveTaskToStackUncheckedLocked: Device doesn't support multi-window task=... to stackId=3`.

* **Caminho A: BLOCKED no firmware stock.** O ActivityManager do Go desliga multi-window por configuração
  (provavelmente `config_supportsMultiWindow`/split-screen em `framework-res`, **não verificado qual chave**).
* Nenhuma mudança de estado: tasks e stacks idênticos antes e depois; sem crash nem ANR relacionado.
* Para reabilitar seria preciso alterar recursos do framework na imagem de sistema (toca `/system`,
  mesmo risco do pipeline OpenPacific; verity/odex/assinatura). Não feito.
* Mesmo com isso ligado, o resultado seria split-screen no display 0, apresentado pelo VrShell como um painel.
  Janelas realmente independentes no espaço 3D continuam dependendo do caminho B (displays virtuais).

## Resultado do experimento B (app `pacific-desktop-lab`, executado no Go real, 2026-12-03)
App comum (uid 10060, sem privilégios), medido via logcat `PacificLab` e `dumpsys`:

| Passo | Resultado |
|---|---|
| `DisplayManager.createVirtualDisplay` (4 variações de flags, incl. PUBLIC) | **FUNCIONA** sem permissão. Cria displays 3..6 (1280x720). |
| `ActivityOptions.setLaunchDisplayId` | **não existe** nesta build |
| `createDisplayContext(d).startActivity()` | sem exceção, mas **a task cai no display 0** (nenhuma stack nova): não lança no display virtual |
| `new ActivityView(activity)` (classe oculta presente) | **SecurityException**: `createActivityContainer() requires android.permission.MANAGE_ACTIVITY_STACKS` |
| `IActivityManager.createStackOnDisplay(0)` | **SecurityException**: `requires android.permission.MANAGE_ACTIVITY_STACKS` |
| API presentes (reflexão) | `ActivityView`, `IActivityContainer`, `createVirtualActivityContainer`, `createStackOnDisplay`, `ActivityOptions.setLaunchStackId` |

### Qual permissão e quem a tem
`MANAGE_ACTIVITY_STACKS`: **`protectionLevel = signature|privileged`** (origem: pacote `android`).
O `com.oculus.systemux` (uid **10028**, não é o uid system; `/system/priv-app/SystemUX`) a tem `granted=true`.
Conclusão: **um app em `/system/priv-app` que declare a permissão a recebe, sem precisar da chave da plataforma.**
Isso é consistente com o display `AndroidPanelLayer` que o systemux cria.

### Consequência (caminho B, agora concreto)
* Janelas Android reais independentes no Go exigem um **app privilegiado na imagem de sistema** (`/system/priv-app`),
  usando `ActivityView`/`IActivityContainer` (cada janela = um container/display virtual com sua própria Activity).
* Em app comum é **impossível**, medido, não suposto.
* **Ainda não provado:** que várias Activities fiquem RESUMED ao mesmo tempo em containers distintos no 7.1.1, que o
  desempenho no Adreno 530 seja aceitável, e como levar as superfícies para painéis 3D do VrShell (hoje só o systemux faz isso).
* Risco: exige regravar `system` (pipeline open-pacific + firmware oficial da Meta). Nada disso foi feito.

---
## Resultado com o priv-app no Go real (2026-12-03, após o flash do `system_pacific.img`)
`org.pacificlife.desktophost` em `/system/priv-app` (`PRIVILEGED`, `MANAGE_ACTIVITY_STACKS granted=true`), 3 `ActivityView` lado a lado.

| Passo | Resultado medido |
|---|---|
| Criar 3 `ActivityView` | **OK** (antes, como app comum: `SecurityException ... MANAGE_ACTIVITY_STACKS`) |
| 1ª tentativa de `startActivity` nos 3 | **recusada**: `Attempt to embed activity that has not set allowEmbedded="true"` |
| Após `android:allowEmbedded="true"` nos 3 apps (só `adb install -r`, sem reflash) | **3 × `startActivity OK`** na 1ª tentativa |
| Stacks | uma por painel: ids 8, 9, 10, ~853×1135, todas `visible=true` |
| Estados | `dumpsys activity`: **4 `mResumedActivity` simultâneos** (host + 3 apps), 4 processos distintos |
| Execução real | o Performance segue escrevendo no logcat (só roda com a Activity RESUMED) |

**Conclusão: três apps Android REAIS rodando ao mesmo tempo, em janelas/containers independentes, no Android 7.1.1 do Oculus Go.** Marco do pedido original (item 3) atingido em nível de sistema.

### Limitações importantes (não esconder)
1. **`allowEmbedded` é exigência do app embutido.** Só apps que declaram o atributo (os nossos) podem ser embutidos. Apps de terceiros
   (Chrome, YouTube…) não declaram: seriam recusados. Contornar exigiria patch no ActivityManager (framework), **não feito**.
2. **Visual e entrada NÃO verificados.** O host é, para o VrShell, **um único app 2D em tela cheia**: as 3 janelas ficam dentro dele, lado a lado,
   não como painéis 3D independentes no espaço. Mover/redimensionar/tocar/teclado: **não testado**.
3. Desempenho no Adreno 530 e consumo de memória com 3 apps: **não medidos**.
4. Quando o `HostActivity` é fechado, o sistema deve liberar os containers; vazamento de stacks (ex.: stack 5 sobrou) **não investigado**.
