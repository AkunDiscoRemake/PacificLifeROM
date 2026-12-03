#!/usr/bin/env bash
# Read-only: strings about environments inside VrHome's React Native (Hermes) bundle.
# Uses the stock APK from the official OTA. Output is Meta data: stays in WSL work/, never versioned.
set -uo pipefail
A="$HOME/open-pacific/work/apks"
OUT="$HOME/open-pacific/work/analysis"; mkdir -p "$OUT"
for apk in VrHome VrShell; do
  echo "##### $apk: bundle-like entries"
  unzip -Z1 "$A/$apk.apk" | grep -iE 'bundle|\.hbc|reactnative|index\.android' | head -5
done
B="$OUT/vrhome.bcbundle"
unzip -p "$A/VrHome.apk" assets/reactnative.bcbundle > "$B" 2>/dev/null || true
ls -la "$B" | awk '{print "bundle bytes:", $5}'
head -c 8 "$B" | xxd | head -1
echo "##### strings with 'nvironment' (unique, longest first)"
grep -a -o -E '[A-Za-z0-9_./:?=&{}$%-]{4,160}' "$B" | grep -iE 'nvironment' | sort -u | awk '{print length($0), $0}' | sort -rn | cut -d' ' -f2- | head -70
echo "##### URLs / graph endpoints near environments"
grep -a -o -E 'https?://[A-Za-z0-9._/-]{4,120}' "$B" | sort -u | head -30
