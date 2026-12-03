# Navegador do Go no PacificLifeROM (Pacific Browser: diagnóstico e primeiro conserto)

**Status: o conserto foi instalado; ainda NÃO foi confirmado que o navegador abre.** O objetivo original (um navegador "muito melhor") não foi iniciado:
primeiro era preciso fazer o navegador stock funcionar no `_b`.

## O que estava errado (medido no log, 2026-12-03)
O navegador do Go é um **painel do VrShell** (`com.oculus.browser/.PanelService`). Ao abrir, o `logcat` mostrou:
```
CppPanelService: verifyVrShellUID(Debug Signatures=false, uid=10031) => apkSignatureResult=SigCertInfo(isTrusted=false, packageNames=[com.oculus.vrshell] ...)
CppPanelService: Error processing MSG_CREATE_PANEL_APP: Expected com.oculus.vrshell APK to be signed with trusted certificate; failing authentication.
cr_PanelService: onDestroy          (11 ms depois)
```
O OpenPacific re-assina o VrShell com a chave do projeto; o navegador verifica a assinatura do VrShell contra certificados da Meta e se recusa.
Os painéis que o upstream patchou (Home, SystemUX…) mostram `isTrusted=true`; o navegador não era um deles. (Hipótese levantada antes de ver o log; confirmada por ele.)

Detalhe: o navegador em uso é uma **versão atualizada** `10.16.0.0.0.296461555` em `/data/app` (60,8 MB, assinada pela Meta), por cima do `Carmel.apk`
`216932281` de `/system`.

## O conserto
`tools/browser/build-trusted-browser.sh`. O build do navegador é **ofuscado** (`SigCertInfo` = `b01`, `verifyVrShellUID` = `PanelService.b(int)`), então o
`trust_flip.py` do upstream (que acha `createUntrusted` por nome) não serve. O patch troca, em `PanelService.b`, `if-nez <confiável>, :ok` por `goto :ok`.
A checagem do **nome do pacote** (`com.oculus.vrshell`) é mantida; só o veredito do certificado é ignorado, como em todos os outros painéis.
Só o `classes.dex` é substituído: recursos e bibliotecas nativas do Chromium ficam idênticos.

Proteções do build (todas passaram): (1) acha o dex pela mensagem de erro real; (2) exige **exatamente 1** ocorrência do trecho e que ele preceda a mensagem de falha;
(3) re-desmonta o dex novo e compara, após normalizar dois artefatos cosméticos (nomes de rótulo e valores padrão `= null/false` de campos estáticos),
**10 665 classes: exatamente 1 diferença real (`if-nez → goto`)**; (4) das 3092 entradas do APK só `classes.dex` mudou; assinado com a chave do projeto (`CN=OpenPacific`).
Armadilha: com `set -e` + `pipefail`, um `diff` que acha diferença aborta em silêncio; use `|| true`.

## Cópia recuperável do navegador original (pedido do projeto)
`C:\Users\ls791\pacific-backup\browser-original\` (fora do repositório; código da Meta): `browser-10.16.0.0.0.296461555-base.apk` (sha256 `37b2ec0334c00fb4…`)
e `Carmel-system-216932281.apk` (sha256 `65e03c41a5c27b83…`).
Voltar ao original: `adb install -r -d browser-10.16.0.0.0.296461555-base.apk` (a assinatura difere, o que o patch de `compareSignatures` do `_b` tolera).
`adb uninstall com.oculus.browser` **não** restaura essa versão: cai na antiga de `/system` (216932281).

## Outro achado do mesmo log (NÃO é do navegador)
Ao segurar o botão de energia, o diálogo "Desligar" derrubou o `system_server`: `Fatal signal 6 (SIGABRT) ... RenderThread`, abort message
`MakeCurrentVrApiSwapChain failed: failing due to gl error` (`libdialogui.so` ← `ReactWindowLayer::Update`), seguido de `DeadSystemException`.
Ou seja, desligar pelo botão **reinicia o sistema por crash** neste firmware modificado. Causa não investigada; não sei se acontece no stock.

---
## Resultado após instalar o navegador "confiável" (2026-12-03, Go real)
Medido no `logcat` depois de um reinício completo:
* O painel `com.oculus.browser/.PanelService` iniciou (18:05:48) e **continua vivo há mais de 28 minutos** (pid 2416). Antes do conserto ele chamava `onDestroy` 11 ms depois.
* O motor Chromium subiu: `sandboxed_process0/1` e `privileged_process0` iniciados. Dois renderizadores (`sandboxed_process2/3`) morreram em ~0,4 s às 18:06:51–53 (causa **não investigada**: o log daquele minuto já tinha rolado do buffer quando olhei).
* Sem `FATAL EXCEPTION` nem `Fatal signal` nesse período. O Wi-Fi está conectado e há internet (`ping` 28 ms, DNS ok).
* Ruído esperado: `FBNS … edge-mqtt.facebook.com: Connection refused`, a cada 30 s: é o servidor de notificações da Meta, bloqueado de propósito no `/etc/hosts`.

**Ainda NÃO confirmado:** que a janela do navegador **aparece** para o usuário e carrega páginas. As provas acima são de processo/log, não de tela.
Em aberto também: a premissa original do projeto era um navegador "muito melhor" que o stock; isso **não foi iniciado**. Este trabalho só fez o stock voltar a funcionar.

**CONFIRMADO pelo usuário (2026-12-03): o navegador abre e carrega páginas.** Com isso o navegador stock volta a funcionar no `_b` (HARDWARE TESTED). O navegador "melhor que o stock" continua não iniciado.
