#!/usr/bin/env bash
# Read-only: SystemUXRoute (route table) and who uses it.
set -uo pipefail
V="$HOME/open-pacific/work/analysis/vrshell-smali/com/oculus/vrshell"
F="$V/SystemUXRoute.smali"
echo "lines: $(wc -l < "$F")"
grep -E '^\.(class|super|implements)|^\.field|^\.method' "$F" | head -60
echo "################ the entry for browser"
grep -n -B3 -A10 'systemux://browser' "$F" | head -40
echo "################ who references SystemUXRoute (callers in the VrShell dex)"
grep -rl 'SystemUXRoute' "$HOME/open-pacific/work/analysis/vrshell-smali" | sed "s|.*/vrshell-smali/||" | head -12
echo "################ how a route is resolved to a launch (methods using SystemUXRoute)"
grep -rn 'SystemUXRoute;->' "$HOME/open-pacific/work/analysis/vrshell-smali" | grep -v 'SystemUXRoute.smali' | sed "s|.*/vrshell-smali/||" | head -15
