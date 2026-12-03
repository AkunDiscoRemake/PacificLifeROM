# Desinstalação (UNINSTALLATION)

## Remover só os apps do PacificLifeROM (sem tocar no sistema) — TESTADO (instalação/remoção por adb)
```powershell
adb uninstall org.pacificlife.performance
adb uninstall org.pacificlife.sideload
adb uninstall org.pacificlife.desktoplab
adb uninstall org.pacificlife.desktophost   # remove só a atualização; a cópia em /system/priv-app permanece até trocar a imagem
```

## Voltar ao firmware stock — TESTADO (slot `_a`)
```powershell
adb reboot bootloader
fastboot set_active a
fastboot reboot
```
Isso deixa o `_b` (PacificLifeROM) gravado, mas inativo. Seus dados ficam (medido), mas a Home volta a depender do login da Meta.

## Remover de vez o PacificLifeROM do aparelho — NÃO TESTADO
Grave o stock também em `_b`: `fastboot flash system_b stock_system.img` e `fastboot flash boot_b stock_boot.img` (as imagens stock
saem do `unlocked_build.zip` pelo `payload_dumper`), depois `fastboot set_active a`. Ou aplique o OTA oficial (`adb sideload`,
ver `docs/RECOVERY.md` §3). **Fazer backup** do que importa antes: nada disto foi executado até o fim.

## Remover o Magisk/root
O root vem do boot patcheado (`boot_b`). Regravar o `boot_b` stock (`fastboot flash boot_b stock_boot.img`) o remove. Sem o boot do
Magisk, o sistema modificado **não inicia** (o verity bloqueia o `/system` alterado): regrave também o `system_b` stock.

## Ferramentas do PC
Apague `C:\Users\<você>\pacific-env` (JDK, SDK, Gradle portáteis), `~/pacific-env` e `~/open-pacific` no WSL, e rode `usbipd unbind --busid <id>`
(admin) se compartilhou o headset. Desinstale o `usbipd-win` pelo `winget uninstall dorssel.usbipd-win` se não precisar mais.
