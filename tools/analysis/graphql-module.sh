#!/usr/bin/env bash
# Read-only: where is the native module method queryGraphQL implemented (Java side)?
set -uo pipefail
S="$HOME/open-pacific/work/analysis/vrhome-smali/smali"
echo "### smali files defining/mentioning queryGraphQL"
grep -rl 'queryGraphQL' "$S" | sed "s|$S/||" | head
echo "### native libs mentioning queryGraphQL / RCTVRNET (VrHome.apk)"
A="$HOME/open-pacific/work/apks/VrHome.apk"
for e in $(unzip -Z1 "$A" | grep -E '^lib/.*\.so$'); do
  n=$(unzip -p "$A" "$e" | grep -a -c -E 'queryGraphQL|RCTVRNET'); [ "$n" -gt 0 ] && echo "  $e: $n"
done
F="$(grep -rl 'queryGraphQL' "$S" | grep -i 'module' | head -1)"
echo "### $F"
[ -n "$F" ] && { grep -E '^\.(class|super|implements)|^\.method' "$F" | head -40; echo '--- queryGraphQL body (first 80 lines)'; awk '/^\.method.*queryGraphQL/,/^\.end method/' "$F" | head -80; }
