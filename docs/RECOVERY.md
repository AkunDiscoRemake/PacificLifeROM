# Recuperação (RECOVERY)

Cada procedimento abaixo está marcado como **TESTADO** (executado neste Oculus Go, 2026-12-03) ou **NÃO TESTADO**
(vem da documentação do upstream/Meta e não foi validado aqui). Não invente nomes de partição: os usados aqui são
os que o `fastboot` do upstream usa e que gravaram com sucesso neste aparelho.

## Modelo de segurança do sistema
O aparelho tem dois slots A/B. O PacificLifeROM vive no **slot `_b`**; o slot **`_a` guarda o firmware stock oficial da Meta**.
O bootloader (`aboot`, `xbl`, …) **nunca é gravado** por este projeto, então o `fastboot` continua alcançável mesmo com um sistema quebrado.

## 1. Voltar ao firmware stock pelo slot `_a` — TESTADO
Com o aparelho respondendo ao ADB:
```powershell
adb reboot bootloader        # reinicia no bootloader (modo fastboot)
fastboot set_active a        # escolhe o slot A como o próximo a iniciar
fastboot reboot
```
Resultado medido: subiu em 30 s no firmware stock, **dados mantidos** (o Android registrou `signature changed; retaining data`),
apps de terceiros e downloads intactos, sem crash. **Ressalva:** o stock não tem os patches do upstream, então a Home offline
fica sem biblioteca (0 apps) e presa ao login da Meta. É um modo de **recuperação**, não de uso diário.
Para voltar ao PacificLifeROM: o mesmo com `fastboot set_active b` (TESTADO, 30 s).

## 2. O aparelho não responde ao ADB — NÃO TESTADO
Segure o botão de volume (combinação exata de botões **não verificada** neste aparelho) ao ligar para entrar no bootloader,
depois `fastboot set_active a` e `fastboot reboot`. O upstream também relata que, após falhas repetidas de boot do `_b`,
o bootloader troca sozinho para o `_a` (relato do upstream, **não observado por nós**).

## 3. Restauração completa com o OTA oficial — NÃO TESTADO
O `unlocked_build.zip` da Meta é um OTA A/B completo (inclui a cadeia do bootloader). Segundo o upstream:
```powershell
adb reboot sideload
adb sideload unlocked_build.zip
```
Não executamos isto. Faça-o só se os passos 1 e 2 falharem, e saiba que mexe em mais partições do que o PacificLifeROM.

## 4. Remover só uma atualização de app (sem reflash) — TESTADO (para o nosso priv-app)
Apps de sistema atualizados por `adb install -r` ficam em `/data/app`. `adb uninstall <pacote>` remove só a atualização e
restaura a cópia de `/system`. Ex.: `adb uninstall com.oculus.vrshell.home` desfaz o VrHome com o endpoint local.

## 5. Gravar de novo o `_b` — TESTADO
Com o aparelho no bootloader: `fastboot flash system_b <imagem>` e `fastboot flash boot_b <boot>`; depois `fastboot set_active b`
e `fastboot reboot`. **Não use `fastboot -w`** (apaga `/data`: jogos e saves) a menos que haja bootloop de assinatura.

## O que NÃO fazer
Não grave `splash`, `aboot`, `xbl`, `modem`, `persist`, `devinfo` nem partições de calibração. Não existe, neste projeto,
nenhum procedimento que as exija.
