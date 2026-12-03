#!/usr/bin/env bash
# Read-only: how does the Home's AsyncStorage ("asynclocal") map a key to a file name? Uses the stock VrHome.apk.
set -uo pipefail
source /mnt/c/Users/ls791/Downloads/PacificLifeROM/tools/wsl-env.sh
cd "$HOME/open-pacific"
W="$HOME/open-pacific/work/analysis/vrhome-smali"; rm -rf "$W"; mkdir -p "$W/dex"
A=work/apks/VrHome.apk
for d in $(unzip -Z1 "$A" | grep -E '^classes[0-9]*\.dex$'); do
  unzip -p "$A" "$d" > "$W/dex/$d"
  n=$(grep -a -c 'asynclocal' "$W/dex/$d"); echo "$d: asynclocal x$n"
  java -jar "$(ls tools/baksmali-*.jar | tail -1)" d -a 25 -o "$W/smali" "$W/dex/$d" 2>&1 | tail -1
done
echo "### smali files mentioning asynclocal"
grep -rl 'asynclocal' "$W/smali" | sed "s|$W/smali/||" | head
F="$(grep -rl 'asynclocal' "$W/smali" | head -1)"
echo "### $F : methods"
grep -E '^\.(class|super)|^\.method' "$F" | head -40
echo "### the file-name derivation (MessageDigest / hex / keys)"
grep -n -E 'MessageDigest|getInstance|digest|toHexString|\.keys|const-string|format' "$F" | head -50
