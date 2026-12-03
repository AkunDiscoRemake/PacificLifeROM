#!/usr/bin/env bash
# Host-only step: unpack Meta's official OTA and read stock APKs/framework out of it.
# Reads the zip; touches no device. Output: ~/open-pacific/work/ (git-ignored upstream).
set -euo pipefail
source /mnt/c/Users/ls791/Downloads/PacificLifeROM/tools/wsl-env.sh
if [ ! -d "$HOME/open-pacific/.git" ]; then
  git clone -q /mnt/c/Users/ls791/Downloads/PacificLifeROM/upstream-open-pacific "$HOME/open-pacific"
fi
cd "$HOME/open-pacific"
chmod +x scripts/*.sh scripts/*.py 2>/dev/null || true
scripts/extract_firmware.sh "$OCULUS_ZIP"
