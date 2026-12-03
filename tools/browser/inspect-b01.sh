#!/usr/bin/env bash
# Read-only: the obfuscated SigCertInfo equivalent (b01) and who builds an untrusted verdict.
set -uo pipefail
S="$HOME/open-pacific/work/browser-inspect/smali"
F="$S/b01.smali"
echo "### b01.smali: $(wc -l < "$F") lines"
grep -E '^\.(class|super|implements|field)|^\.method' "$F"
echo "### b01 full text of its static methods and constructors"
awk '/^\.method (public|private).*(static|constructor)/,/^\.end method/' "$F" | head -120
echo "### callers that construct b01 anywhere (invoke-direct ...b01;-><init>)"
grep -rl 'Lb01;-><init>' "$S" | sed "s|$S/||" | head
echo "### PanelService.b(I): the verifyVrShellUID body (lines 90-200)"
sed -n 90,200p "$S/com/oculus/vrshell/panelservice/PanelService.smali"
