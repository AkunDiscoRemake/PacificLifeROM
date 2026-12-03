# Pipeline de firmware (open-pacific) neste PC — estado em 2026-12-03

## O que foi feito (somente host, nenhum dispositivo envolvido)
1. Pacote oficial da Meta (`Oculus_Go_SW_Unlock_v1`, em Downloads) → `unlocked_build.zip` (OTA A/B, `payload.bin` 745 MB).
2. `tools/setup-wsl.sh`: SDK Linux (build-tools 34, platform 34) + `payload_dumper` em `~/pacific-env` (WSL).
   Pacotes via apt (como root do WSL): unzip, zip, JDK 17, apktool, zipalign, apksigner, adb, fastboot.
3. `tools/run-extract.sh` → `extract_firmware.sh`: `system.img` (1,93 GB) e `boot.img` (19 MB) extraídos; APKs stock lidos via debugfs.
4. `build_all.sh host`: **concluído**, 0 ocorrências de erro no log. APKs patcheados e assinados com a chave local
   `CN=OpenPacific`: Horizon, OCMS, SystemUtilities, VrShell, SystemUX, VrHome, UserServer2, MiniHome.

Nada foi gravado no headset: nenhum `fastboot`, `flash.sh` ou `deploy.sh` foi executado, e o `adb` do WSL não enxerga o aparelho (USB está no Windows).

## O que NÃO foi feito
* `build_all.sh device`: 3 passos de `dex2oat` que **só rodam no aparelho** + montagem de `system_final.img`.
  Exige o headset conectado ao WSL (`usbipd-win`) ou adaptar o fluxo; grava arquivos temporários no aparelho.
* Flash (`flash.sh`/`deploy.sh`): grava `_a` (stock) e `_b` (OpenPacific). **Só com confirmação explícita.**
* Nada ainda inclui o nosso app privilegiado (`MANAGE_ACTIVITY_STACKS`): exigiria estender `build_system_image.sh`
  (e o `/system` tem ~48 MB livres no stock; o upstream já gasta ~15 MB com Magisk — espaço é um risco real).

## Onde fica
Cópia de trabalho: `~/open-pacific` no ext4 do WSL (rápido). O clone em `upstream-open-pacific/` (Windows) é só referência.
Artefatos em `~/open-pacific/work/` (git-ignorado; contêm binários da Meta, **não versionar nem redistribuir**).

## usbipd-win (instalado em 2026-12-03)
`winget install dorssel.usbipd-win` → v5.3.0 (hash do instalador verificado; pediu UAC). O headset aparece como
BUSID `1-1` (VID:PID `2833:0086`, "Oculus ADB Interface"), estado **Not shared** (nada compartilhado ainda).
Compartilhar exige admin (`usbipd bind`) e, enquanto anexado ao WSL, o `adb` do Windows deixa de ver o aparelho.

## O que a etapa `device` grava (lido do código, `lib.sh`/`patch_*.sh`)
Só `/data/local/tmp` (jar, odex, classpath de boot; apagados ao fim) e leituras de `/system`. Exige `adb root`:
o upstream afirma que o build desbloqueado oficial concede, mas **não verificado neste aparelho**
(shell atual: uid 2000, `ro.secure=1`, sem `su`).

## Etapa `device` concluída (2026-12-03) — imagem montada, NÃO gravada
Headset ligado ao WSL via usbipd (`bind` + `attach`), `adb root` funcionou (uid 0; o upstream estava certo para este aparelho).
* 3 compilações `dex2oat` no Go: VrDesktopPanelApp.odex, CompanionServer.odex, services (patch `compareSignatures`). Só `/data/local/tmp`.
* Imagem: `~/open-pacific/work/ocms/system_final.img`, 1 932 734 464 bytes, `e2fsck` OK (5 passes), sha256 `2be40634e577f5de…`.
  ~419 128 de 464 489 blocos usados (≈90%): ~45 mil blocos de 4 KB (~180 MB) livres para nossos apps.
* Tropeço: o script baixou o Magisk **v31.1** (último), sem `assets/stub.apk` → falha. Refeito com `MAGISK_VER=v30.7` (versão testada
  pelo upstream). Lição: **sempre fixar MAGISK_VER=v30.7**; smali ficou em 3.0.10 (≥ 3.0.9 testado), funcionou.
* Aparelho após o build: slot `_b`, mesmo fingerprint, nenhuma partição gravada. `/data/local/tmp` contém `dalvik-cache` (origem não determinada).
* Headset devolvido ao Windows (`usbipd detach`; estado "Shared"). `adb` do Windows o enxerga de novo.

## Próximo (não feito): flash
`scripts/deploy.sh` grava stock em `_a` e OpenPacific em `_b` (e Magisk). Exige confirmação explícita, e a imagem ainda não contém nosso app privilegiado.
