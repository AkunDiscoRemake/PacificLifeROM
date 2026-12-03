#!/usr/bin/env bash
set -uo pipefail
A="$HOME/open-pacific/work/apks"; AA="$HOME/pacific-env/sdk/build-tools/34.0.0/aapt2"
python3 /mnt/c/Users/ls791/Downloads/PacificLifeROM/tools/analysis/shell-meta.py "$AA" \
  /mnt/c/Users/ls791/pacific-backup/browser-original/browser-10.16.0.0.0.296461555-base.apk \
  "$A/SystemUX.apk" "$A/VrHome.apk" "$A/VrShell.apk" 2>&1 | head -80
