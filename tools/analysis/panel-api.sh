#!/usr/bin/env bash
# Read-only summary of the panel framework API from the disassembly produced by disasm-panels.sh.
set -uo pipefail
S="$HOME/open-pacific/work/analysis/systemux-smali"
P="$S/com/oculus/vrshell/panels"
echo "=== loadLibrary calls in panel framework / service"
grep -rn 'loadLibrary' "$P" "$S/com/oculus/vrshell/panelservice" 2>/dev/null | head
grep -rn 'const-string.*"\(vrshell\|ovr\|panel\)[a-z_-]*"' "$P" 2>/dev/null | head -5
echo "=== native methods"
grep -rn '^\.method.* native ' "$P" "$S/com/oculus/vrshell/panelservice" 2>/dev/null | sed "s|$S/||" | head -40
echo "=== PanelService (base class of shell-app services)"
ls "$S/com/oculus/vrshell/panelservice/" 2>/dev/null | head -20
grep -E '^\.(super|implements)|^\.method (public|protected)' "$S/com/oculus/vrshell/panelservice/PanelService.smali" 2>/dev/null | head -30
echo "=== AndroidPanelApp: public methods"
grep -E '^\.method public' "$P/AndroidPanelApp.smali" | sed 's/^\.method //' | head -80
echo "=== AndroidPanelLayer: public methods"
grep -E '^\.method public' "$P/AndroidPanelLayer.smali" | sed 's/^\.method //' | head -60
echo "=== createVirtualDisplay context"
grep -n -B14 -A4 'createVirtualDisplay' "$P/AndroidPanelApp.smali" | head -60
