#!/usr/bin/env bash
# Read-only: disassemble the stock SystemUX dex with the baksmali the upstream already downloaded,
# and keep the panel-framework classes. Output is Meta code: stays in WSL work/, never versioned.
set -euo pipefail
source /mnt/c/Users/ls791/Downloads/PacificLifeROM/tools/wsl-env.sh
W="$HOME/open-pacific"
OUT="$W/work/analysis/systemux-smali"
rm -rf "$OUT"; mkdir -p "$OUT" "$W/work/analysis/dex"
unzip -p "$W/work/apks/SystemUX.apk" classes.dex > "$W/work/analysis/dex/systemux.dex"
java -jar "$W"/tools/baksmali-*.jar d -o "$OUT" "$W/work/analysis/dex/systemux.dex" 2>&1 | tail -2 || true
echo "--- panel framework classes:"
find "$OUT/com/oculus/vrshell/panels" "$OUT/com/oculus/panelapp" -name '*.smali' 2>/dev/null | sed "s|$OUT/||" | sort | head -60
echo "--- who extends what (super classes):"
for f in com/oculus/vrshell/panels/AndroidPanelApp com/oculus/vrshell/panels/AndroidPanelLayer com/oculus/vrshell/panels/AndroidPanelWindowManager com/oculus/panelapp/anytimeui/AnytimeUIAndroidPanelService; do
  [ -f "$OUT/$f.smali" ] && { echo "$f"; grep -E '^\.(super|implements)' "$OUT/$f.smali" | sed 's/^/    /'; wc -l < "$OUT/$f.smali" | sed 's/^/    lines: /'; }
done
