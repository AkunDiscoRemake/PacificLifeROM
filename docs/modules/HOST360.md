# Host 360 (investigação) — fundo 360 próprio com janelas por cima

Status: **INVESTIGAÇÃO. Nada de 360 foi construído ainda.**

## Pedido
Um app que cobre os 360° e, sobre esse fundo, abre apps em janelas. O fundo **não** pode ser o ambiente da Meta (um app VR completo não é transparente sobre a Home); seria um fundo nosso.

## Achados no aparelho (medidos, 2026-12-03)
* `/system/lib/libvrapi.so`: ELF **32-bit ARM**, NDK r18b, API moderna: `vrapi_WaitFrame`, `vrapi_SubmitFrame2`, `vrapi_GetCurrentInputState2`, suporte a Vulkan e hand tracking.
* Existe `vrapi_CreateAndroidSurfaceSwapChain*` + `vrapi_GetTextureSwapChainAndroidSurface`: dá para criar uma **camada quad cujo conteúdo é uma `android.view.Surface`**. Isso permite pôr no espaço 3D qualquer coisa que consiga desenhar numa Surface (Views nossas via `lockCanvas`, ou um VirtualDisplay).
* Não há NDK nem cabeçalhos da VrApi neste PC (`pacific-env` tem JDK, SDK Android, Gradle).

## O que é possível, em ordem de risco
1. **Shell próprio (viável):** app nativo VrApi com fundo 360 (equirretangular ou céu procedural) + painéis quad cujo conteúdo são **Views do nosso próprio código** (Files, Performance, Sideload, SDK) e ponteiro do controle injetando toques. Só roda código nosso.
2. **Apps de terceiros dentro das janelas (incerto):** exigiria `VirtualDisplay` + lançar a Activity no display virtual (API de lançamento por display é oculta no API 25) + permissões de sistema (priv-app). Não sei se o Go 7.1.1 permite. Tratar como experimento.
3. **Transparência sobre a Home da Meta:** **não viável** (a Home é outro compositor/ambiente; app VR em tela cheia o substitui).

## Trabalho necessário para o item 1
* Baixar o NDK (para compilar C++ ARMv7) e obter `VrApi.h`/`VrApi_Types.h` compatíveis com esta `libvrapi.so`. As structs precisam bater **exatamente**; erro = crash do app (não do sistema).
* Laço de renderização EGL/GLES3, `vrapi_EnterVrMode`, `WaitFrame/SubmitFrame2`, camadas quad, entrada do controle, ponte JNI para as Views.
* Verificação: só dá para testar com o headset em uso (VR não tem screencap).

## Riscos
* App nativo que falha só fecha; não toca partições nem o sistema. Cabeçalhos/NDK da Meta: baixados para uso local, **não versionados**.

---
## Execução (2026-12-03): protótipo A compilado e instalado — **ainda não rodou no headset**
* `android/pacific-host360`: `NativeActivity` + `host360.cpp` (VrApi 1.9 headers, compilado com NDK r25c para ARMv7; `libvrapi.so` do aparelho só como biblioteca de link/loader, em `jniLibs/`, **não versionada**).
* O que o protótipo faz: entra em VR mode; desenha um **céu 360 procedural** (pôr do sol, estrelas, sol) por olho em um swapchain; mostra **um painel flutuante** (2,6 m × 1,46 m a 2,3 m) com o launcher desenhado em Java pelo kit pacific-ui (Arquivos, Sideload, Performance, SDK, Desktop 2D, Sair); **raio do controle** (3DoF, mão estimada) ou olhar como alternativa; destaque do bloco sob o ponteiro; gatilho/touchpad abre o app; Voltar sai.
* Build nativo: `tools/host360/build-native.ps1` (precisa do NDK e dos cabeçalhos fora do repositório) e depois `gradlew :pacific-host360:assembleDebug`.
* **Status: COMPILED, instalado (`primaryCpuAbi=armeabi-v7a`).** `am start` com o headset fora do rosto é recusado pelo sistema ("current activity is being kept for the user"); falta o primeiro teste com o headset em uso.
* Limites que continuam: os apps abrem **fora** do fundo 360 (o sistema os coloca em painel da Home e o app VR sai de cena); janelas de apps de terceiros dentro do 360 continuam sendo o experimento do item 2.
