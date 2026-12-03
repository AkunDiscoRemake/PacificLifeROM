#!/usr/bin/env bash
# Read-only: where does the browser keep its panel trust check? Searches every APK entry for strings seen in logcat.
set -uo pipefail
A="${1:?browser apk}"
echo "entries: $(unzip -Z1 "$A" | wc -l)"
unzip -Z1 "$A" | grep -E '\.dex$|^lib/' | head -20
for pat in 'SigCertInfo' 'isTrusted' 'verifyVrShellUID' 'failing authentication' 'SigCertVerifier' 'TrustedCertificates' 'PanelVerifier' 'cppPanelService' 'libcpppanelservice' 'MSG_CREATE_PANEL_APP' 'panelservice'; do
  echo "=== '$pat'"
  for e in $(unzip -Z1 "$A" | grep -E '\.dex$|^lib/.*\.so$|^assets/.*\.(json|txt)$'); do
    n=$(unzip -p "$A" "$e" 2>/dev/null | grep -a -c -F "$pat")
    [ "$n" -gt 0 ] && echo "   $e : $n"
  done
done
