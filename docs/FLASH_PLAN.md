# Plano de flash (PREPARADO, NÃO EXECUTADO) — 2026-12-03

## Artefatos prontos (WSL, `~/open-pacific/work/`, contêm binários da Meta: não versionar)
| Arquivo | Conteúdo | Verificação |
|---|---|---|
| `ocms/system_final.img` | imagem do upstream (OpenPacific + Magisk 30.7) | sha256 `2be40634e577f5de…`, fsck ok, **intacta** |
| `pacific/system_pacific.img` | a mesma + `/system/priv-app/PacificDesktopHost/` (nosso app) | APK lido de volta da imagem = sha256 `27da6694…`; fsck ok (+2 inodes, +6 blocos) |
| `firmware/boot.img` | boot stock (o boot com Magisk é gerado pelo `flash.sh`/`patch_boot_magisk.sh`) | — |

Gerar de novo: `tools/run-inject.sh` (host-only; copia, nunca altera a imagem do upstream).

## O que o flash faria (`flash.sh work/pacific/system_pacific.img`, lido do código)
`adb reboot bootloader` → `fastboot flash system_b <img>` → `fastboot flash boot_b <boot com Magisk>` → `set_active b` → reboot.
Grava **somente o slot `_b`**. Não toca `aboot`/`xbl` (bootloader).

## Dois pontos que o `flash.sh` sozinho NÃO resolve
1. **O Go está rodando em `_b` agora (firmware stock).** Gravar `_b` sobrescreve o sistema em uso. O slot `_a` tem conteúdo
   **desconhecido** (não lido). O `deploy.sh` do upstream grava o stock oficial em `_a` primeiro justamente para garantir o fallback.
   Sem isso, "voltar para `_a`" pode não dar num sistema bom. **Recomendação: antes de gravar `_b`, gravar o stock da Meta em `_a`.**
2. **Wipe.** O `flash.sh` aceita `--wipe` (`fastboot -w`, apaga `/data`: jogos, saves, configurações). O README do upstream diz que **não é
   necessário** (o patch de `compareSignatures` evita). **Não usar `--wipe`** a menos que haja bootloop de assinatura.

## Riscos
* Boot loop se algo na imagem estiver errado (o upstream relata o bootloader A/B voltando sozinho para `_a` após falhas: só ajuda se `_a` for bom).
* O resultado é um sistema com checagem de assinatura enfraquecida e root (Magisk).
* O nosso app privilegiado **não está validado em runtime**: se `ActivityView` precisar de outra permissão, só descobrimos rodando.
  Mitigação: um priv-app instalado/atualizado por `adb install -r` mantém os privilégios do /system, então dá para iterar o APK sem novo flash.

## Recuperação (de `docs/recovery.md` do upstream; **não testada por nós**)
`adb reboot bootloader` (ou forçar no bootloader) → `fastboot set_active a` → `fastboot reboot`.
Restauração total: `adb reboot sideload` + `adb sideload unlocked_build.zip` (OTA oficial, restaura inclusive o bootloader chain).

## Teste proposto pós-flash (todo somente leitura/adb)
`adb shell am start -n org.pacificlife.desktophost/.HostActivity`, depois `logcat -s PacificHost`, `dumpsys activity activities`, `am stack list`.
Critério: 3 panes criados, 3 `startActivity OK`, 3 tasks em stacks de displays virtuais distintos e ≥2 RESUMED simultâneos.
