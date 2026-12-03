#!/usr/bin/env bash
# Read-only: how the permission-protected ShellControl receiver turns an intent into a route (panel launch).
set -uo pipefail
V="$HOME/open-pacific/work/analysis/vrshell-smali/com/oculus/vrshell"
for c in ShellControlBroadcastReceiver BroadcastReceiverHelpers ShellControlProtectedReceiver; do
  F="$V/$c.smali"; [ -f "$F" ] || continue
  echo "################ $c ($(wc -l < "$F") lines)"
  grep -E '^\.(class|super)|^\.method' "$F" | head -14
  echo "--- actions, extras, route handling"
  grep -n -E 'const-string' "$F" | grep -v -E '"[A-Z][A-Za-z]+ ?[a-z ]+"$' | head -40
done
echo "################ the manifest filter of ShellControlProtectedReceiver / ShellControlBroadcastReceiver"
P="$HOME/open-pacific/work/analysis/vrshell-manifest.txt"
grep -n -E 'ShellControl' "$P" | head
awk '/ShellControlProtectedReceiver/{f=1} f&&/E: action/{getline a; print a} /E: receiver/&&f&&!/ShellControlProtected/{f=0}' "$P" | grep -o 'name([^)]*)="[^"]*"' | head -12
