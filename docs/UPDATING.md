# Atualização (UPDATING)

## Atualizar um app nosso (sem reflash) — TESTADO
```powershell
cd android
.\gradlew.bat :pacific-desktop-host:assembleDebug
adb install -r pacific-desktop-host\build\outputs\apk\debug\pacific-desktop-host-debug.apk
```
`-r` reinstala mantendo os dados. Para o priv-app (`org.pacificlife.desktophost`) a atualização **mantém os privilégios** da cópia
de `/system` (`PRIVILEGED`, `MANAGE_ACTIVITY_STACKS granted=true`, medido). Os outros módulos (`performance`, `sideload`, `desktop-lab`)
são apps comuns.

## Atualizar o VrHome (Hermes) — TESTADO até a instalação
`tools/home/build-local-graph.sh` gera `VrHome_localgraph.apk` (assinado com a chave do projeto) e `adb install -r` o instala como
atualização do app de sistema. Desfazer: `adb uninstall com.oculus.vrshell.home`. Os testes de comportamento da Home ainda estão pendentes.

## Atualizar a imagem de sistema — exige reflash (TESTADO uma vez)
Mudanças em `/system` (framework, apps do upstream, tela de boot, novos priv-apps) só entram regravando o `system_b`:
`tools/run-inject.sh`, `tools/boot/run-splash.sh`, depois o procedimento de `docs/RECOVERY.md` §5. **Sempre** com o slot `_a` stock intacto.

## O que NÃO existe
Não há atualização OTA do PacificLifeROM: o sistema é regravado manualmente. Não use o Pacific Updater (não implementado) nem o
atualizador da Meta (`com.oculus.updater`): ele pode sobrescrever o slot e não conhece os patches.

## Atualizar as ferramentas
`tools/env.sh` e `tools/setup-wsl.sh` fixam JDK 17, SDK 34 e Gradle 8.7. **Não suba** o smali abaixo da 3.0.9 nem o Magisk acima da 30.7 sem testar
(o upstream avisa; o Magisk 31.1 falhou aqui).
