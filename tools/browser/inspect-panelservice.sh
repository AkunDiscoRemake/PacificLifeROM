#!/usr/bin/env bash
# Read-only: the browser's own PanelService trust logic (uses the disassembly produced by inspect-trust-class.sh).
set -uo pipefail
S="$HOME/open-pacific/work/browser-inspect/smali"
F="$S/com/oculus/vrshell/panelservice/PanelService.smali"
echo "lines: $(wc -l < "$F")"
echo "### strings / names of interest in this file"
grep -n -E 'SigCert|isTrusted|verifyVrShellUID|failing auth|Debug Signatures|checkApkSignature|trusted|Trusted|signature|Signature|PanelVerifier' "$F" | head -40
echo "### method list"
grep -E '^\.method' "$F"
echo "### other classes whose name or strings mention trust (whole dex)"
grep -rl -E 'isTrusted' "$S" | sed "s|$S/||" | head
