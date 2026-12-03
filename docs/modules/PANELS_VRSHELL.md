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
