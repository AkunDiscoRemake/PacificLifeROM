# Solução de problemas (TROUBLESHOOTING)

Todos os itens abaixo aconteceram de verdade durante o desenvolvimento.

| Sintoma | Causa | Solução |
|---|---|---|
| `am start` responde "Activity not started because the current activity is being kept for the user"; o foco fica em `com.oculus.os.clearactivity/.ClearActivity` | O headset não está sendo usado (sensor de proximidade). O shell VR segura a tela | Coloque o headset na cabeça com o Home visível. Não há contorno |
| `adb shell screencap` sai preto | O compositor VR não passa pelo `screencap` | Faça o app escrever no `logcat` (ex.: tag `PacificPerf`) |
| `uiautomator dump` não mostra texto | Os painéis VR não expõem a árvore de acessibilidade | Idem: use `logcat` |
| `wsl -- bash -c "…$VAR…"` usa a variável vazia | O `wsl.exe` expande `$VAR` antes do bash | Escreva o script em arquivo e rode `wsl bash arquivo.sh` |
| Git Bash converte `/system/...` em `C:/Program Files/Git/system/...` no `adb pull/push` | Conversão automática de caminhos do MSYS | `export MSYS_NO_PATHCONV=1` ou use o PowerShell |
| Arquivos `.sh` com CRLF falham no WSL | Escritos pelo Windows | `sed -i 's/\r$//' arquivo.sh` |
| `usbipd attach` → "Device busy" | O servidor `adb` do Windows está usando o aparelho | `adb kill-server` no Windows e tente de novo (sem `--force`) |
| `adb` no WSL → "no permissions" | Faltam regras udev | Inicie o servidor adb como root: `wsl -u root -- adb start-server` |
| Depois de `adb root` o WSL perde o aparelho | O USB re-enumera | `usbipd attach --wsl --busid <id> --auto-attach` |
| Build falha em "could not unpack Magisk-v31.1.apk … assets/stub.apk" | O script baixou o Magisk mais recente (não testado) | Apague o apk baixado e rode com `MAGISK_VER=v30.7` |
| `fastboot flash` imprime `FAILED … super` e `partition size: 0` | Sondagem de partição dinâmica que este bootloader não conhece | Inofensivo: julgue pelas linhas `OKAY`/`Finished` |
| `fastboot getvar partition-size:*` volta vazio | Este bootloader não expõe | Não use como verificação |
| `hbctool asm` com string de comprimento diferente corrompe o bundle | O `hbctool` não atualiza o campo de comprimento (lê os bytes da string seguinte) | Use substitutos de **mesmo comprimento** e releia o resultado (ver `tools/home/build-local-graph.sh`) |
| `input tap/swipe` não acerta a janela do app | O conteúdo da activity começa em y=144 na tela | Some 144 ao y; reponha o foco com `am start` antes do gesto |
| `adb input` parou de funcionar no desktop | O foco passou para a activity embutida | `am start` do desktop de novo |
| `SecurityException … requires android.permission.MANAGE_ACTIVITY_STACKS` | App comum tentando usar `ActivityView` | Só funciona em `/system/priv-app` (permissão `signature|privileged`) |
| `SecurityException: Attempt to embed activity that has not set allowEmbedded="true"` | A activity embutida não declara o atributo | Declare `android:allowEmbedded="true"` (só dá para apps nossos) |
| `UPDATE` bloqueado por RLS não dá erro | É o comportamento do Postgres: afeta 0 linhas | Teste pela contagem de linhas afetadas |
| `/data/data/<app>/…` "Permission denied" no adb | Sem root | `su -c` (só no slot `_b`, com Magisk) |
| O Home não relança após `am force-stop com.oculus.vrshell` | Headset fora da cabeça | Coloque o headset |
| O navegador (painel) abre e fecha na hora; log: `isTrusted=false … failing authentication` | O painel verifica a assinatura do VrShell re-assinado | Patch de confiança no dex do navegador: `tools/browser/build-trusted-browser.sh` (docs/modules/BROWSER.md) |
| Segurar o botão de energia reinicia o sistema por crash (`SIGABRT`, `MakeCurrentVrApiSwapChain failed`) | Bug no desenho do diálogo "Desligar" neste firmware modificado | Causa não investigada; evite desligar pelo botão por enquanto: `adb shell reboot` |
| `set -e` + `pipefail` aborta sem mensagem depois de um `diff` | `diff` sai com 1 quando acha diferença | `diff … \|\| true` e conte as linhas depois |
| Tela de boot da logo aparece invertida | O `vr_bootanimation` desenha o PNG com orientação diferente da esperada (a imagem stock é simétrica, então não revelava) | Aplicar a transformação inversa ao PNG e regravar o `system_b` |
