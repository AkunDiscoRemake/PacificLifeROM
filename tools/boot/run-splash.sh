#!/usr/bin/env bash
# system_pacific.img (upstream + our priv-app)  ->  system_pacific_splash.img (+ our boot splash). Host-only.
set -euo pipefail
PROJ=/mnt/c/Users/ls791/Downloads/PacificLifeROM
W="$HOME/open-pacific/work/pacific"
cp "$PROJ/work/bootanim/pacific_splash_2560x1440.png" "$W/pacific_splash_2560x1440.png"
rm -f "$W/system_pacific_splash.img"   # our own derived file only
bash "$PROJ/firmware/inject_boot_splash.sh" "$W/system_pacific.img" "$W/pacific_splash_2560x1440.png" "$W/system_pacific_splash.img"
ls -la "$W/system_pacific.img" "$W/system_pacific_splash.img" | awk '{print $5, $9}'
echo "base image sha256 (must stay f2f0d1cd…): $(sha256sum "$W/system_pacific.img" | cut -c1-8)…"
