#!/usr/bin/env bash
# Copies the splash image to the Windows flash folder and prints its sha256 (re-hashed on the Windows side before flashing).
set -euo pipefail
D=/mnt/c/Users/ls791/pacific-flash
cp "$HOME/open-pacific/work/pacific/system_pacific_splash.img" "$D/pacific_system_splash.img"
( cd "$D" && sha256sum pacific_system_splash.img | tee -a SHA256SUMS.txt )
