# Manual de instalação (PT-BR)

> **Leia antes.** Este procedimento regrava partições do seu Oculus Go. Ele foi executado **uma vez**, num único aparelho
> (build `20480400000200000`, Android 7.1.1), com bootloader já desbloqueado. Não foi testado em outros aparelhos nem firmwares.
> Cada etapa diz o que faz, o risco e se foi **TESTADA**. O que não foi testado está marcado. Nada aqui é "um clique".

## 1. Requisitos
| Item | Detalhe |
|---|---|
| Headset | Oculus Go com **bootloader desbloqueado** pelo procedimento oficial da Meta (não é automatizado aqui: desbloquear apaga os dados) |
| Firmware | O pacote oficial **Oculus Go SW Unlock** (`unlocked_build.zip`, ~745 MB). Você mesmo baixa; não é redistribuído |
| PC | Windows 11, ~16 GB de RAM, 30 GB livres. WSL2 com Ubuntu |
| Cabo | USB de **dados** |
| Bateria | ≥ 50% no headset |

## 2. Ferramentas no Windows (sem administrador)
Tudo portátil em `C:\Users\<você>\pacific-env`: JDK 17 (Temurin), Android SDK 34 + build-tools 34, platform-tools (adb, fastboot) e Gradle 8.7.
`source tools/env.sh` (Git Bash) aponta o shell para elas. **Driver USB:** o "Oculus ADB Interface" (`oculus-go-adb-driver`) deve aparecer no
Gerenciador de Dispositivos; o `fastboot.exe` do Windows enxergou o aparelho no bootloader **sem driver extra** neste PC.

## 3. Ferramentas no WSL2
`tools/setup-wsl.sh` instala o SDK Linux e o `payload_dumper` em `~/pacific-env`. Pacotes via apt (como root do WSL): `unzip zip openjdk-17-jdk-headless apktool zipalign apksigner android-sdk-build-tools python3-pip python3-venv adb fastboot`.
O WSL2 **não enxerga USB**: por isso o flash é feito pelo `fastboot.exe` do Windows e o `usbipd-win` só é usado para a etapa `dex2oat`.

## 4. Verificações antes de instalar (somente leitura)
```powershell
adb devices -l
adb shell getprop ro.product.device           # esperado: pacific
adb shell getprop ro.build.version.release     # esperado: 7.1.1
adb shell getprop ro.boot.flash.locked         # esperado: 0  (desbloqueado)
adb shell getprop ro.boot.slot_suffix          # slot ativo
```
Se `flash.locked` for 1, **pare**: o bootloader está travado.

## 5. Construir a imagem (nada é gravado ainda)
1. Extrair o firmware: `tools/run-extract.sh` (lê o ZIP; gera `system.img`, `boot.img` e os APKs stock). 
2. Patches de host: `build_all.sh host` do upstream — remove login/NUX, abre as checagens de assinatura necessárias.
3. Etapa com o headset (`dex2oat` roda só no aparelho): conecte ao WSL com `usbipd` (`bind` exige admin; `attach --wsl --auto-attach`), `adb root`, então `build_all.sh device` com **`MAGISK_VER=v30.7`** (a versão 31.1 falhou). Escreve só em `/data/local/tmp`.
4. Nosso app privilegiado: `tools/run-inject.sh`. Boot Magisk: `tools/run-bootpatch.sh`. Tela de boot (opcional): `tools/boot/run-splash.sh`.
Resultado: `system_pacific.img` (+ `_splash`) e o boot patcheado, com SHA-256 conferidos.

## 6. Gravar (⚠ destrutivo) — TESTADO uma vez
Conferir os SHA-256 das imagens no Windows (`Get-FileHash`) e então, com o headset no bootloader (`adb reboot bootloader`):
```powershell
fastboot flash system_a stock_system.img     # 1º: o fallback stock em A
fastboot flash boot_a   stock_boot.img
fastboot flash system_b pacific_system.img   # 2º: o PacificLifeROM em B
fastboot flash boot_b   pacific_boot.img
fastboot set_active b
fastboot reboot
```
Ordem proposital: o **slot `_a` stock é gravado primeiro** para existir sempre uma saída. **Não** use `fastboot -w` (apaga os dados).
Risco: boot loop se a imagem estiver errada; o bootloader não é tocado, então o `fastboot` continua acessível (`docs/RECOVERY.md`).

## 7. Primeiro boot (medido)
Sobe em ~30 s; o Magisk faz **um reinício extra** sozinho. Espere `sys.boot_completed=1` e o serviço `openpacific_setup` parar. Verifique:
`adb shell su -c id` → `uid=0(root)`; a biblioteca offline lista seus apps (30 no aparelho de teste).

## 8. Configuração inicial
Não há assistente de conta: o Home abre offline sem login da Meta. Rede Wi-Fi é opcional.

## 9. AppleXR × Horizon Mode
**Não implementado.** As duas interfaces ainda não existem; ver `ROADMAP.md`.

## 10. Instalar aplicativos
Pelo **Pacific Sideload** (APK em `/sdcard/Download`; abre, lista e instala com a confirmação do sistema — o fluxo de instalação ainda **não foi testado** no aparelho) ou por `adb install`.

## 11. Smartphone companheiro
**Não implementado.**

## 12. Recuperação e restauração do stock
`docs/RECOVERY.md` e `docs/UNINSTALLATION.md`. A volta ao slot `_a` foi **testada**; a restauração completa por OTA **não**.
