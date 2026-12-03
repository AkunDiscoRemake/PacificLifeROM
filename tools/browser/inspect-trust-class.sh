#!/usr/bin/env bash
# Read-only: disassemble the browser's classes.dex and show how SigCertInfo / the panel verifier are really structured.
set -uo pipefail
source /mnt/c/Users/ls791/Downloads/PacificLifeROM/tools/wsl-env.sh
APK="${1:?browser apk}"
cd "$HOME/open-pacific"
W="$HOME/open-pacific/work/browser-inspect"; rm -rf "$W"; mkdir -p "$W"
unzip -p "$APK" classes.dex > "$W/classes.dex"
java -jar "$(ls tools/baksmali-*.jar | tail -1)" d -a 25 -o "$W/smali" "$W/classes.dex" 2>&1 | tail -1
echo "### smali files mentioning SigCert / PanelVerifier / panelservice"
find "$W/smali" -iname '*SigCert*' -o -iname '*PanelVerifier*' -o -ipath '*panelservice*' | sed "s|$W/smali/||" | head -30
F="$(find "$W/smali" -name '*SigCertInfo*.smali' | head -1)"
echo "### $F"
echo "--- class header and all methods"
grep -E '^\.(class|super|field)|^\.method' "$F" | head -40
echo "--- createUntrusted-like constructors (static factories)"
grep -n -E '^\.method (public|private) static' "$F" | head
echo "--- the method that builds an UNTRUSTED result (look for const/4 ..., 0x0 before the <init>(Z)"
awk '/^\.method.*static/,/^\.end method/' "$F" | head -60
