# Achados medidos no Oculus Go real (2026-12-03)

Aparelho: `oculus/vr_pacific/pacific:7.1.1/NGI77B/20480400000200000:user/release-keys`.
Fonte: `adb shell getprop`, logcat do app Performance rodando no headset. Firmware **stock
desbloqueado**; OpenPacific **não** instalado (`/system/etc/openpacific` ausente).

| Fato | Valor medido |
|---|---|
| Android / API | 7.1.1 / 25, ABIs arm64-v8a, armeabi-v7a, armeabi |
| Bootloader | `ro.boot.flash.locked=0`, `verifiedbootstate=orange`, slot ativo `_b`, verity enforcing |
| Kernel | 3.18.31, `overlay` ausente em /proc/filesystems, SELinux Enforcing |
| SoC (cpuinfo) | "Qualcomm APQ8096pro"; 4 núcleos (2 a ~979 MHz, 2 a ~2342 MHz observados) |
| RAM | ~2,7 GB visíveis (≈1,4 GB em uso com o shell) |
| /system | 98% cheio, ~48 MB livres (stock) |
| Térmico | zonas `tsens_tz_sensor*` em décimos de °C (INFERIDO); `mpp4_div3` não é temperatura; termistores da placa 29–39 °C |
| GPU | `gpuclk` legível pelo app (214 MHz ocioso); **negado** ao shell do adb |
| Sensores via Android | giroscópio, rotation_vector, câmera: **ausentes** (3DoF vem pela VrApi) |
| Windowing | `freeform_window_management`, PiP, `vr.mode`: **não declarados** |
| Instalados | com.oculus.vrshell, vrdesktop, browser, horizon, ocms, home, systemux… |

Correção aprendida: a heurística de unidade térmica errou nas `tsens` (417 °C); agora há
regra por nome, valor cru sempre exibido e valores implausíveis marcados.

Nota: o chip reportado difere do "Snapdragon 821" do pedido original (APQ8096pro é da
família 821/820, variante sem modem) — nomenclatura a confirmar, sem impacto agora.

## Status por recurso
| Recurso | Status |
|---|---|
| pacific-performance | **HARDWARE TESTED (parcial)**: abre, lê CPU/RAM/freq/GPU/térmico no Go. Exibição visual em VR não conferida por mim (screencap sai preto). |
| pacific-sideload | **HARDWARE TESTED (parcial)**: abre sem crash; listagem de /sdcard confirmada. Fluxo de instalação com confirmação **não** testado. |
