#!/usr/bin/env bash
# Builds ~/open-pacific/work/pacific/system_pacific.img = upstream image + our desktop host priv-app.
# Host-only; reads the Windows-built apk, writes a COPY of the image in the WSL disk.
set -euo pipefail
PROJ=/mnt/c/Users/ls791/Downloads/PacificLifeROM
W="$HOME/open-pacific/work"
mkdir -p "$W/pacific"
cp "$PROJ/android/pacific-desktop-host/build/outputs/apk/debug/pacific-desktop-host-debug.apk" "$W/pacific/PacificDesktopHost.apk"
rm -f "$W/pacific/system_pacific.img"   # our own derived file from a previous run, never the upstream image
echo "baseline upstream image fsck:"; e2fsck -fn "$W/ocms/system_final.img" 2>&1 | tail -1
bash "$PROJ/firmware/inject_priv_app.sh" "$W/ocms/system_final.img" "$W/pacific/PacificDesktopHost.apk" PacificDesktopHost "$W/pacific/system_pacific.img"
ls -la "$W/ocms/system_final.img" "$W/pacific/system_pacific.img"
echo "upstream image sha256 (must stay 2be40634e577f5de…): $(sha256sum "$W/ocms/system_final.img" | cut -c1-16)"
