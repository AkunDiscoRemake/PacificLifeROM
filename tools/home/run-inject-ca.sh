#!/usr/bin/env bash
# system_pacific_splash.img (what is flashed now) -> system_pacific_ca.img (+ the constrained local CA). Host-only; stages the result.
set -euo pipefail
P=/mnt/c/Users/ls791/Downloads/PacificLifeROM
W="$HOME/open-pacific/work/pacific"
rm -f "$W/system_pacific_ca.img"        # our own derived file only
bash "$P/firmware/inject_ca.sh" "$W/system_pacific_splash.img" "$P/work/home-local/ca/ca.crt" "$W/system_pacific_ca.img"
ls -la "$W/system_pacific_splash.img" "$W/system_pacific_ca.img" | awk '{print $5, $9}'
echo "base (flashed) image sha256 must stay a6307ee1…: $(sha256sum "$W/system_pacific_splash.img" | cut -c1-8)…"
cp "$W/system_pacific_ca.img" /mnt/c/Users/ls791/pacific-flash/pacific_system_ca.img
( cd /mnt/c/Users/ls791/pacific-flash && sha256sum pacific_system_ca.img | tee -a SHA256SUMS.txt )
