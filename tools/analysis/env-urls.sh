#!/usr/bin/env bash
# Read-only: which hosts/URLs and "environment" assets do the stock Home apps reference?
# Uses the stock APKs extracted from the official OTA (WSL work/), never the device.
set -uo pipefail
A="$HOME/open-pacific/work/apks"
for apk in VrHome VrShell SystemUX Horizon; do
  echo "=== $apk.apk: https:// hosts (unique)"
  for e in $(unzip -Z1 "$A/$apk.apk" | grep -vE '^res/|^META-INF|\.png$|\.ogg$|\.mp3$|\.ttf$'); do
    unzip -p "$A/$apk.apk" "$e" 2>/dev/null | grep -a -o -E 'https?://[A-Za-z0-9._-]+\.[A-Za-z]{2,}'
  done | sort | uniq -c | sort -rn | head -14
done
echo "=== strings with 'environment' (VrHome dex + assets names)"
unzip -Z1 "$A/VrHome.apk" | grep -i -E 'environ|skybox|scene|\.ovrscene|\.zip' | head -10
unzip -p "$A/VrHome.apk" classes.dex | grep -a -o -E '[A-Za-z0-9_./$;-]*[Ee]nvironment[A-Za-z0-9_./$;-]*' | sort -u | head -25
