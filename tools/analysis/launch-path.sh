#!/usr/bin/env bash
# Read-only: how is a shell application (panel) LAUNCHED? Looks at the stock SystemUX/VrShell sources for the URI -> component
# mapping, the panel configuration meta-data and any whitelist.
set -uo pipefail
S="$HOME/open-pacific/work/analysis/systemux-smali"
echo "### SystemUX smali: where does 'systemux://browser' and its component live?"
grep -rl 'systemux://browser' "$S" | sed "s|$S/||" | head -5
grep -rl 'com.oculus.browser.PanelService' "$S" | sed "s|$S/||" | head -5
echo "### all systemux:// URIs defined in SystemUX"
grep -rhoE '"systemux://[A-Za-z0-9_/.-]*"' "$S" | sort -u | head -40
echo "### 'actionNavigate' handling"
F="$(grep -rl 'actionNavigate' "$S" | head -3)"; echo "$F" | sed "s|$S/||"
echo "### VrShell.apk native libs: URI table / component strings"
A="$HOME/open-pacific/work/apks/VrShell.apk"
for e in $(unzip -Z1 "$A" | grep -E '^lib/.*\.so$'); do
  n=$(unzip -p "$A" "$e" | grep -a -c 'systemux://'); [ "$n" -gt 0 ] && { echo "  $e: $n"; unzip -p "$A" "$e" | grep -a -o -E 'systemux://[A-Za-z0-9_/.-]*' | sort -u | head -30; }
done
echo "### strings with PanelService / shell_app / supports_ in VrShell natives"
for e in $(unzip -Z1 "$A" | grep -E '^lib/.*\.so$'); do
  unzip -p "$A" "$e" | grep -a -o -E '(com\.oculus\.vrshell\.[a-z_]+|com\.oculus\.[a-z_.]*PanelService|oculus\.vrshell\.[a-zA-Z_.]*)' | sort -u | head -25 | sed "s|^|  $e: |"
done
