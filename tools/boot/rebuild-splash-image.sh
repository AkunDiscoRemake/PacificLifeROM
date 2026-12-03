#!/usr/bin/env bash
# Regenerates the splash PNG (rotated 180 degrees, as the user's Go displays it upside down otherwise), injects it into a
# COPY of system_pacific.img and stages the result for flashing. Host-only; nothing is written to the device.
set -euo pipefail
source /mnt/c/Users/ls791/Downloads/PacificLifeROM/tools/wsl-env.sh
P=/mnt/c/Users/ls791/Downloads/PacificLifeROM
python3 "$P/tools/boot/make_splash.py" "$P/docs/assets/logo.jpg" "$P/work/bootanim/pacific_splash_2560x1440.png" 720 180
bash "$P/tools/boot/run-splash.sh"
cp "$HOME/open-pacific/work/pacific/system_pacific_splash.img" /mnt/c/Users/ls791/pacific-flash/pacific_system_splash.img
( cd /mnt/c/Users/ls791/pacific-flash && sha256sum pacific_system_splash.img | tee -a SHA256SUMS.txt )
