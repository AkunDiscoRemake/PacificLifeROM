# Pacific UI — interface e ícones novos

Status: **COMPILED + renderizado no Oculus Go real (View→Bitmap)**. **Não** testado visualmente dentro do headset pelo usuário.

## O que é
`android/pacific-ui` é uma biblioteca com o visual dos apps PacificLifeROM: tokens de tema, componentes (card de vidro, pílula de status, botão grande, barra, cabeçalho), ícones de traço desenhados em código e o renderizador de pré-visualização. Nenhum asset, fonte ou ícone da Apple/Meta foi usado: tudo é desenho próprio.

## Dois temas
| Tema | Ideia |
|---|---|
| **Glass** | azul-noite com vidro fosco, destaque ciano + laranja |
| **Spectrum** | roxo→azul profundo, destaque rosa + amarelo |

O botão "Tema: …" no cabeçalho de cada app alterna e grava em `SharedPreferences` (`pacific_ui`).
Todos os pares texto/fundo dos dois temas passam em WCAG AA (≥ 4,5:1), verificado por `ContrastTest` (6 testes) e `tools/ui/contrast_report.py`.

## Pensado para VR
Painel 2D do Go = 2560×1440 px a densidade 3,0 (≈ 853×480 dp). Botões nunca menores que 64 dp; texto de corpo 17 sp, legenda 14 sp.

## Apps redesenhados
Performance, Sideload (explorador, detalhes, histórico), SDK Sample. Desktop Host/Lab receberam apenas o ícone novo.

## Ícones de launcher
Gerados por `tools/ui/make_icons.py` (Pillow): quadrado arredondado azul→ciano com brilho de pôr do sol + um glifo por app. API 25 não tem ícone adaptativo, então o formato é gravado no PNG (`mipmap-*/ic_launcher.png`). Prévias em `docs/assets/icons/` e `docs/assets/ui/icons_sheet.png`.

## Como pré-visualizar sem headset
```
adb shell am instrument -w org.pacificlife.performance/.PerformancePreview
adb shell am instrument -w org.pacificlife.sideload/.SideloadPreview
adb shell am instrument -w org.pacificlife.sdksample/.SamplePreview
adb pull /sdcard/Android/data/<pacote>/files/preview/ .
```
(`screencap` sai preto em painéis VR; por isso a tela é desenhada direto num Bitmap.) Capturas atuais: `docs/assets/ui/`.

## Limites honestos
* O tema é **por app**; não altera a Home da Meta (VrShell/Home em React Native/Hermes), que continua intacta por risco de brick.
* "Modernizar o óculos" nesta etapa = apps Pacific + ícones na biblioteca. Não há tema global do sistema.
* Os ícones na biblioteca da Home ainda não foram confirmados visualmente pelo usuário.
* Mensagens de compatibilidade vindas do `pacific-core` ainda estão em inglês.
* Limites de cor (verde/amarelo/vermelho) no Performance são ilustrativos, não limites do fabricante.
