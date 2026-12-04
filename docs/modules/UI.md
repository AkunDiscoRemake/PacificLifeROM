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

## Home do Go (VrHome) — recolor parcial
`tools/home/build-home-theme.sh` troca, no bundle Hermes da Home, as strings de cor `#rrggbb(aa)` (tons escuros neutros → azul-marinho do Glass; azuis/violetas de marca → ciano de destaque), mesmo comprimento.
* O Hermes guarda strings com sobreposição ("add" dentro de "#addxyz"); editar uma corrompia vizinhas (`'add'` virou `'7dd'`). O script relê cada build e descarta cores que causem dano: **35 de 62** candidatas sobraram, 0 mudanças inesperadas, fluxo de instruções idêntico.
* Instalado como **atualização** do app de sistema (`/data/app/com.oculus.vrshell.home-1`); o original segue em `/system/app/VrHome`. Reverter: `adb uninstall com.oculus.vrshell.home`.
* Alcance real: só cores definidas no JS da Home. Texturas, imagens, ambiente 3D e painéis nativos do VrShell não mudam. Status: COMPILED + instalado; **efeito visual não verificado** (precisa do headset).

### Texturas e ícones da Home (2ª passada)
`tools/home/retint_assets.py` re-tinge, com a mesma regra de cor, **241 texturas KTX únicas** (ASTC 4×4 sRGB, decodificadas/recodificadas com `astcenc`, layout e tamanhos idênticos) e centenas de PNGs de ícones. Logos de marca (cartões, PayPal, Facebook), fotos, ambientes e arte de splash/NUX não são tocados.
* Limite honesto: a maior parte dos glifos da Home é **branca sobre transparente**, então só ~7% dos arquivos mudam de forma visível (fundos cinza-escuro → azul-marinho, azuis → ciano). O **layout, formas, tipografia e shaders** da Home vivem em `libhome.so`/VrShell nativo e **não foram redesenhados**: isso exigiria reescrever a Home, o que está fora do que dá para fazer com segurança por patch.
* Status: COMPILED, instalado como atualização; efeito no headset **não verificado**.
