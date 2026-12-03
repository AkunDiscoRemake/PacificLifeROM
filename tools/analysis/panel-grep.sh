#!/usr/bin/env bash
# Read-only: where does "AndroidPanel" live in Meta's stock APKs? Uses the stock copies extracted
# from the official OTA (WSL ~/open-pacific/work), never the device.
set -uo pipefail
A="$HOME/open-pacific/work/apks"
for apk in SystemUX VrShell; do
  echo "=== $apk.apk: dex/lib entries"
  unzip -Z1 "$A/$apk.apk" | grep -E '\.dex$|^lib/arm64' | head -20
  echo "--- strings matching panel/layer (dex)"
  for d in $(unzip -Z1 "$A/$apk.apk" | grep -E '^classes[0-9]*\.dex$'); do
    unzip -p "$A/$apk.apk" "$d" | grep -a -o -E '[A-Za-z0-9_./$;-]*(AndroidPanel|android_panel|PanelLayer|VirtualDisplay|createVirtualDisplay)[A-Za-z0-9_./$;-]*' | sort -u | head -40
  done
done
echo "=== VrShell native libs: AndroidPanel / layer strings"
for so in $(unzip -Z1 "$A/VrShell.apk" | grep -E '^lib/arm64.*\.so$'); do
  n=$(unzip -p "$A/VrShell.apk" "$so" | grep -a -c -E 'AndroidPanel|android_panel|PanelLayer')
  [ "$n" -gt 0 ] && { echo "$so : $n hits"; unzip -p "$A/VrShell.apk" "$so" | grep -a -o -E '[A-Za-z0-9_./$:#-]*(AndroidPanel|android_panel|PanelLayer)[A-Za-z0-9_./$:#-]*' | sort -u | head -30; }
done
