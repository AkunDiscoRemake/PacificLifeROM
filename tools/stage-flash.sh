#!/usr/bin/env bash
# Copies the four images to a Windows folder and records sha256 on the WSL side.
# The Windows side is re-hashed separately before flashing. Writes no partition, touches no device.
set -euo pipefail
W="$HOME/open-pacific"
D=/mnt/c/Users/ls791/pacific-flash
mkdir -p "$D"
cp "$W/work/firmware/system.img"                 "$D/stock_system.img"
cp "$W/work/firmware/boot.img"                   "$D/stock_boot.img"
cp "$W/work/pacific/system_pacific.img"          "$D/pacific_system.img"
cp "$W/downloads/magisk30.7_patched_boot_b.img"  "$D/pacific_boot.img"
( cd "$D" && sha256sum stock_system.img stock_boot.img pacific_system.img pacific_boot.img | tee SHA256SUMS.txt )
