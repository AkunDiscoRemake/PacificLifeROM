#!/usr/bin/env bash
# Read-only: the three facts that decide whether our own app can host VrShell panels.
set -uo pipefail
S="$HOME/open-pacific/work/analysis/systemux-smali"
PS="$S/com/oculus/vrshell/panelservice"
echo "=== 1. which native library does PanelService load?"
sed -n 40,60p "$PS/PanelService.smali" | grep -E 'const-string|loadLibrary'
echo "=== 2. PanelVerifier: methods and what they compare"
grep -E '^\.method|const-string' "$PS/PanelVerifier.smali" | head -40
echo "=== 3. VerifierConstants / TrustedCertificates strings"
grep -hE 'const-string|\.field' "$PS/VerifierConstants.smali" "$PS/TrustedCertificates.smali" | head -20
echo "=== 4. PanelService.onBind / verifyVrShellUID body (who is allowed to bind)"
awk '/^\.method protected verifyVrShellUID/,/^\.end method/' "$PS/PanelService.smali" | head -50
