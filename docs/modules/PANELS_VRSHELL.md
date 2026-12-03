# Painéis flutuantes no VrShell — investigação (2026-12-03)

**Status: EXPERIMENTAL / investigação (somente leitura). Nada foi implementado nem gravado.**
Objetivo: cada app 2D (hoje 3 `ActivityView` dentro de UM painel 2D) virar um painel 3D independente no espaço, como o Meta faz.
Fonte: desmontagem local do `SystemUX.apk` stock (extraído do OTA oficial, em WSL `work/analysis`, **código da Meta: não versionar**) + consultas ao Go.

## Como os painéis do Go funcionam (medido/lido)
* Um "shell app" é um APK com um `Service` que **estende `com.oculus.vrshell.panelservice.PanelService`**, filtro de intent
  `com.oculus.vrshell.SHELL_MAIN` e meta-data `com.oculus.vrshell.supports_layers=true` (ex.: `com.oculus.vrshell.desktop/.PanelService`).
* O VrShell faz `bind`, entrega um **token do shell** (`onShellTokenReady(IBinder)`) e uma `Surface`
  (`createNativePanelAppInstance(Surface, Map, Bundle)` → `nativeInitializePanelInstance`).
* O app cria **`AndroidPanelLayer`**: posição/rotação 3D (`setPositionAndRotation(x,y,z,…)`), `setSize`, `show/hide`,
  `Spec` (`Shape`, `HitTestingBehavior`, `ResizeBehavior`, `BorderRadiusType`) e `setContentView(View)`.
  Para o conteúdo Android o framework usa um `VirtualDisplay` próprio (`AndroidPanelApp.createVirtualDisplay`) + `AndroidPanelWindowManager`.
* O trabalho pesado é nativo: `libpanelappsdk.so` (carregada por `PanelService`) e `/system/lib64/libcpppanelservice.so`
  (símbolos JNI `Java_com_oculus_vrshell_panels_*`: `nativeShowLayer`, `nativeHideLayer`, `nativeQueueRawCommand`…). Protocolo **não documentado**.
* Confiança: `PanelVerifier`/`SigCertVerifier` checam a assinatura do UID chamador contra pacotes/certs da própria Meta
  (`com.oculus.browser`, `horizon`, `systemux`, `vrshell`, `vrshell.home`, `tv`, …). O upstream já inverte `createUntrusted → isTrusted=true`
  no Java de VrShell/SystemUX/VrHome/SystemUtilities/VrDesktopPanelApp; **se o lado nativo do VrShell faz uma checagem própria, não sei.**
* Já ligados agora: `com.oculus.vrshell.desktop/.PanelService`, `com.oculus.vrshell.home/.ExploreService` e `.LibraryService`.

## Descoberta: lista fixa ou por intent? (AINDA INDEFINIDO)
Os nomes `vrshell.desktop`, `vrshell.home`, `LibraryService`, `ExploreService` aparecem **dentro do nativo do VrShell** (`libovrapp.so`, `liboverlay.so`),
o que sugere lista conhecida. `SHELL_MAIN` e `supports_layers` aparecem também no dex dele, o que sugere consulta por intent. Só um teste decide.

## Rotas para o nosso Desktop virar painéis 3D
| Rota | O que exige | Risco | Observação |
|---|---|---|---|
| R1. Serviço nosso (`SHELL_MAIN` + `supports_layers`) que o VrShell descubra | classes do framework de painel + `libpanelappsdk.so` | médio | depende de a descoberta ser genérica E de passar na confiança |
| R2. Ocupar o slot de um painel já conhecido (mesmo pacote/serviço, ex. `vrshell.desktop`) | substituir/patchar VrDesktopPanelApp na imagem | alto (mexe em componente do shell; flash) | contorna a descoberta; o upstream já patcha o odex dele |
| R3. Atuar como o `AndroidPanelApp` da Meta carregando as classes **da própria firmware do usuário** | build local que extrai classes do firmware (padrão do upstream: nada da Meta redistribuído) | médio/alto | juridicamente cinzento: nunca distribuir o resultado |

Em R1–R3 as **classes do framework de painel são código da Meta**, hoje embutidas em cada APK de shell app. Reimplementar o protocolo nativo do zero é
inviável sem engenharia reversa do `libpanelappsdk.so`; reaproveitar exige extrair do firmware do usuário em tempo de build.

## Experimento proposto (não executado): sondar a descoberta
Adicionar ao `pacific-desktop-host` (priv-app, já na imagem; atualizável por `adb install -r`, sem reflash) um `Service` mínimo com
`SHELL_MAIN` + `supports_layers`, que só **registra no logcat** quando alguém faz bind (e devolve `null`). Observa-se se o VrShell o encontra/tenta ligar,
com que Intent/extras, e se a checagem de confiança barra. Efeito colateral possível: reiniciar o VrShell para ele reler os serviços (a sessão VR pisca).
Reversão: `adb install -r` do APK anterior ou desinstalar a atualização do priv-app.

---
## Resultado do teste de descoberta (executado em 2026-12-03, Go real, firmware OpenPacific)
Sonda: `Service` exportado no priv-app com `com.oculus.vrshell.SHELL_MAIN` + `supports_layers=true`, que só logava e devolvia `null`.

| Observação | Resultado |
|---|---|
| `adb install -r` da sonda (priv-app atualizado) | privilégios mantidos: `PRIVILEGED`, `MANAGE_ACTIVITY_STACKS granted=true` (**iterar sem reflash funciona**) |
| VrShell após o install, sem reiniciar | **não reagiu** (nenhum `onCreate`/`onBind` da sonda) |
| `am force-stop com.oculus.vrshell` (pid 1629 → 5702) | VrShell voltou e religou **só** os serviços que já conhece: `systemux/AnytimeUIAndroidPanelService`, `vrshell.home/ExploreService`, `vrshell.home/LibraryService` |
| A sonda | **nunca instanciada nem ligada** (logcat `PacificProbe` vazio) |

**Conclusão: a rota R1 (descoberta por intent) NÃO funciona.** O VrShell religa componentes por nome (lista que já vimos embutida no nativo dele), e ignora um serviço
desconhecido mesmo com a ação e o meta-data corretos. Ressalva: testei só o início do VrShell; se ele ligar outros painéis sob demanda (ex.: `vrshell.desktop`), não observei.
Restam **R2** (ocupar o slot de um painel conhecido: patchar/substituir um serviço já ligado, via imagem/flash) e **R3** (variante com código da firmware do usuário).
Sonda removida; host reinstalado limpo.

---
# Segunda investigação (2026-12-03, após o navegador voltar a funcionar): como um painel é LANÇADO
**Status: ANÁLISE (somente leitura). Nada foi alterado no aparelho nesta etapa.** Objetivo do usuário: até 5 janelas de apps na Home.

## O que o log do navegador revelou
Ao abrir o navegador: `actionNavigate - App: systemux://browser` (SystemUX) → `SystemUXController: Registering pending Shell Application launch for com.oculus.browser/PanelService`
→ `DesktopPanelController: LaunchOrRestore(...) Launching ... in the active Desktop:Theater` e `LegacyDesktop: Launch Package name:com.oculus.browser`.
**A Home já tem um gerenciador de painéis nativo ("Desktop") com barra de tarefas.** A sonda anterior (serviço desconhecido com `SHELL_MAIN`) falhou porque nada **pediu** o lançamento dele.

## Como um painel se descreve (metadados dos serviços `SHELL_MAIN` nos APKs da Meta)
`supports_layers`, `supports_taskbar`, `supports_multiapp` (browser: true), `supports_multi_instance` (browser: false), `is_default_service`, `required_panel_surfaces`,
`layer_definition` (um XML de camadas), `supports_ime_composition`. O multitarefa da Home é **declarativo e nativo**; o navegador usa `supports_multiapp=true` + `supports_taskbar=true`.
Os verificadores só aceitam pacotes de primeira parte (`com.oculus.browser/horizon/socialplatform/systemutilities/systemux/tv/venues/vrshell/vrshell.home/systemui`), mais o patch de confiança.

## Onde está cada peça
| Peça | Onde | Observação |
|---|---|---|
| Tabela de rotas `systemux://…` | enum Java `com.oculus.vrshell.SystemUXRoute` (só **caminhos**) **e** tabelas nativas em `liboverlay.so`/`libovrapp.so` (ARM32, sem símbolos) | quem resolve rota→painel é o **nativo**; não há rota genérica "abrir pacote X" |
| Entrada de lançamento | `ShellControlBroadcastReceiver`, ação `com.oculus.vrshell.intent.action.LAUNCH` (extras `intent_data`, `intent_pkg`) → `BroadcastReceiverHelpers.submitAsLaunchIntent` → `MainActivity` do VrShell | é o caminho da própria Home |
| Ganchos de depuração do shell | mesmo receptor, ações `PANEL_SHOT`, `QUEUE_COMMAND`, `SEND_KEYS`, `SHELL_ACTION`, `SHELL_SETTING`, `DUMPER`, `GATEKEEPER`, `QUICK_EXPERIMENTS` | **nenhuma declara permissão no manifesto** (a confirmar no aparelho) |
| Receptores protegidos | `ShellControlProtectedReceiver` e `VrBroadcastReceiverPermission`/`VrNotificationServicePermission`: **`signature\|privileged`** | o nosso priv-app **pode** recebê-las (como já recebeu `MANAGE_ACTIVITY_STACKS`) |
| `OVERLAY_COMMAND` (`ShellOverlayBroadcastReceiver`) | assistente, afordância de mãos, notificações | **não** lança painéis |
| Painel Android mínimo (molde) | `AnytimeUIAndroidPanelService` (~50 linhas de smali): `onCreate` carrega a lib nativa; `createNativePanelAppInstance` cria um `AndroidPanelApp` e devolve `getNativePointer()` | o framework são **48 classes (~630 KB de smali)** + `libpanelappsdk.so`, todos **dentro dos APKs do firmware** |

## Rotas candidatas (da mais barata à mais arriscada) — NENHUMA implementada
1. **Lançar apps 2D pelo próprio shell** (`LAUNCH` com `intent_pkg`), em vez de `am start`. Hipótese **não testada**: o Desktop nativo pode apresentar apps 2D como janelas com barra de tarefas e aceitar vários.
   Todos os testes até agora usaram `am start`, que pula o shell e joga o app em tela cheia no display 0. Teste: 2 apps lançados via `LAUNCH` e leitura dos logs `[OAR] DesktopPanelController/LegacyDesktop` (`new:N`).
2. **Ocupar um slot conhecido**: substituir a implementação de um painel do SystemUX raramente usado (ex.: `BugReporterPanelService`, rota `systemux://bug_report`) por um `AndroidPanelApp` nosso com até 5 `AndroidPanelLayer`, cada uma com um app embutido.
   Exige escrever o painel em smali/Java mesclado ao dex do SystemUX, resolver `ActivityView`/`attachToSurface` dentro do processo do SystemUX (uid próprio, já com `MANAGE_ACTIVITY_STACKS`), e reflash. Vários ciclos de tentativa e erro; se o SystemUX quebrar, o menu da Home quebra (fallback: slot `_a`).
3. **Rota nova de verdade** (`systemux://pacific`): exige patch binário nas tabelas nativas ARM32 do VrShell. Um erro derruba o shell no boot. **Não recomendada.**
