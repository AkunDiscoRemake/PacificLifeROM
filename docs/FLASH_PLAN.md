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

---
# RESULTADO DO FLASH (executado em 2026-12-03, com confirmação explícita do usuário)

## O que foi gravado (fastboot.exe do Windows; imagens conferidas por sha256 WSL vs Windows antes de gravar)
| Partição | Imagem | Resultado |
|---|---|---|
| `system_a` | stock Meta (`544aac24…`) | 4/4 blocos OKAY, Finished |
| `boot_a` | stock Meta (`51ee71a6…`) | OKAY |
| `system_b` | `system_pacific.img` = OpenPacific + nosso priv-app (`f2f0d1cd…`) | 4/4 blocos OKAY, Finished |
| `boot_b` | boot Magisk 30.7, KEEPVERITY=false, LEGACYSAR=true (`6bf703b5…`) | OKAY |
Depois: `fastboot set_active b` + `fastboot reboot`. **Sem `--wipe`**: `/data` preservado. Bootloader (`aboot`, `xbl`…) não tocado.

## Verificação pós-boot (medido)
* `boot_completed=1` após 30 s; um 2º reboot automático do setup do Magisk, depois estável.
* slot `_b`; `/system/etc/openpacific/` presente; `su` → `uid=0(root) context=u:r:magisk:s0`; verity `enforcing`.
* Biblioteca offline do upstream serve **30 apps** (critério de sucesso do upstream: > 0).
* `org.pacificlife.desktophost`: `codePath=/system/priv-app/PacificDesktopHost`, `privateFlags=[PRIVILEGED …]`,
  `android.permission.MANAGE_ACTIVITY_STACKS: granted=true`. **A hipótese do priv-app se confirmou.**

## Ainda NÃO verificado
* Se o `ActivityView` realmente abre 3 apps ao mesmo tempo (experimento `HostActivity`, exige o headset em uso).
* A aparência visual no headset (VR não é capturável por `screencap`).
* O fallback do slot `_a` (gravado, mas **nunca iniciado**). Só será provado de fato ao dar boot nele.
* Armadilha vista no fastboot: `partition-size:*` volta vazio neste bootloader; `fastboot flash` imprime `FAILED ... super` (sondagem inofensiva).

Arquivos temporários com binários da Meta: `C:\Users\ls791\pacific-flash\` (não versionar).

---
# TESTE DO FALLBACK (slot _a) — executado em 2026-12-03, com confirmação do usuário
Procedimento: inventário antes → `adb reboot bootloader` → `fastboot set_active a` → `fastboot reboot` → verificação → o mesmo de volta para `b`.
Não se gravou nenhuma partição; só o slot ativo mudou duas vezes.

| Verificação (slot `_a`) | Resultado medido |
|---|---|
| Boot | `boot_completed` em 30 s |
| É o stock? | `slot_suffix=_a`; sem `/system/etc/openpacific`; sem `/system/priv-app/PacificDesktopHost`; `adb` uid 2000 sem `su` |
| Dados | PMS: `System package <x> signature changed; retaining data.` (ocms, userserver2, systemux, vrshell, systemutilities): **dados mantidos** |
| Apps de terceiros | 8 antes = os mesmos 8 depois; `+ org.pacificlife.desktophost` passou a figurar como app comum (só restou a atualização de /data) |
| `/sdcard/Download` | idêntico |
| Estabilidade | 0 `FATAL EXCEPTION`, 0 ANR; VrShell vivo |
| Home offline | biblioteca OCMS devolve **0 apps** (esperado: o stock não tem os patches do upstream) |

**Conclusão: o fallback `_a` FUNCIONA como recuperação** (SO sobe, adb disponível, dados e apps de terceiros preservados).
**Ressalva honesta:** ele é "bootável e recuperável", **não** uma Home utilizável offline: o stock continua preso ao login da Meta (problema que o upstream existe para resolver).
A correção da minha preocupação anterior: eu temia que o `_a` apagasse dados de apps de sistema; o Android 7.1.1 **reteve** os dados.

Voltando ao `_b`: boot em 30 s, `su` uid 0, biblioteca com 30 apps, priv-app `PRIVILEGED` com permissão concedida. Estado idêntico ao anterior.

## Como voltar para o stock se algo der errado (agora comprovado neste aparelho)
`adb reboot bootloader` → `fastboot set_active a` → `fastboot reboot`. Se o aparelho não responder ao adb, o bootloader também se alcança segurando o botão de volume (a confirmar no seu aparelho).

---
# SEGUNDO FLASH: tela de boot com a logo do projeto (2026-12-03, autorização explícita do usuário)
Só o `system_b` foi regravado (`pacific_system_splash.img`, sha256 `818a9549e334c825…`, conferido WSL × Windows). `boot_b` e todo o slot `_a` **não** foram tocados; sem `-w`.
* Gravação: 4/4 blocos OKAY, `Finished`, 0 falhas reais. Boot em 30 s; `su` uid 0; biblioteca offline com 30 apps (igual ao anterior).
* **Verificado no aparelho:** `md5sum /system/etc/bootanim_splash_2560x1440.png` = md5 do nosso PNG (`712753a6…`): a logo está no sistema.
* **NÃO verificado:** a aparência da tela de boot (ninguém olhou o headset durante o boot) e se o `vr_bootanimation` renderiza o PNG maior
  (292 KB contra 35 KB) como esperado. A partição `splash` do bootloader **não** foi tocada: o logo da Meta do bootloader continua.

---
# TERCEIRO FLASH: orientação da tela de boot (2026-12-03, autorização do usuário)
Relato do usuário após o 2º flash: a logo apareceu **de cabeça para baixo**. A imagem stock da Meta é simétrica (dois logos circulares em y=720), então a orientação real do
`vr_bootanimation` nunca tinha sido observável. Correção: o PNG agora é entregue **girado 180°** (`tools/boot/make_splash.py … 720 180`; `tools/boot/rebuild-splash-image.sh`).
Só o `system_b` foi regravado (`a6307ee1…`, conferido WSL × Windows; 4/4 OKAY; sem `-w`; `boot_b` e `_a` intactos). Boot 30 s, `su` uid 0, 30 apps,
md5 do PNG no aparelho = md5 do nosso (`e4675f14…`).
* **Ressalva:** "de cabeça para baixo" também poderia ser um espelhamento vertical; assumi rotação de 180° (a leitura mais direta). **Resultado visual ainda não confirmado pelo usuário.**
  Se o texto aparecer espelhado, a transformação certa é outra (espelho vertical).
* **CONFIRMADO pelo usuário (2026-12-03):** a logo de boot aparece **em pé e correta** com o PNG pré-girado em 180°. (Boot visto com o headset em uso após `adb shell reboot`.)

---
# 4º e 5º FLASH (2026-12-03): CA local adicionada e removida
* 4º: `system_b` com a CA restrita (`pacific_system_ca.img`, sha256 `e6a2e8cb…`), para o teste dos ambientes. 5º: `system_b` de volta a `a6307ee1…` (sem a CA) quando o usuário abandonou os ambientes.
  Ambos: 4/4 blocos OKAY, boot 30 s, `_a` e `boot_b` intactos, sem `-w`. Verificado no aparelho após o 5º: CA ausente, logo de boot presente, `su` ok, 30 apps.
