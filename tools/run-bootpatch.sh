#!/usr/bin/env bash
# Generates the Magisk-patched boot image for slot b (headless; Magisk's own binaries run on the
# headset under /data/local/tmp/magiskpatch, removed afterwards). Needs adb root. Writes no partition.
set -euo pipefail
source /mnt/c/Users/ls791/Downloads/PacificLifeROM/tools/wsl-env.sh
export MAGISK_VER=v30.7   # the version the upstream tested; v31.1 is known to break the build
cd "$HOME/open-pacific"
adb root >/dev/null 2>&1 || true
sleep 3; adb wait-for-device
[ "$(adb shell id -u | tr -d '\r')" = "0" ] || { echo "adbd is not root"; exit 1; }
STOCK_BOOT="$HOME/open-pacific/work/firmware/boot.img" scripts/patch_boot_magisk.sh b
ls -la downloads/*patched_boot* 2>&1
