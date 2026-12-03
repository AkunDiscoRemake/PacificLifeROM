#!/usr/bin/env bash
# End-to-end pipeline test with a synthetic panorama: panorama -> KTX (ASTC 4x4 sRGB, 13 mips) -> structure + fidelity checks.
set -euo pipefail
source /mnt/c/Users/ls791/Downloads/PacificLifeROM/tools/wsl-env.sh
T=/mnt/c/Users/ls791/Downloads/PacificLifeROM/tools/environments
O="$HOME/open-pacific/work/envtest"; mkdir -p "$O"
python3 "$T/make_test_panorama.py" "$O/test_pano.png"
time python3 "$T/make_env_ktx.py" "$O/test_pano.png" "$O/test_env.ktx" --quality medium --thumbs "$O/test"
python3 "$T/test_env_ktx.py" "$O/test_env.ktx" "$O/test_pano.png" "$HOME/open-pacific/work/apks/VrHome.apk"
ls -la "$O" | awk 'NR>1 {print $5, $9}'
