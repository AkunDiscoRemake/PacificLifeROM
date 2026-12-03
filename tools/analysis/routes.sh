#!/usr/bin/env bash
# Read-only: the SystemUX routes service and its AIDL interface.
set -uo pipefail
W="$HOME/open-pacific/work/analysis"
S="$W/systemux-smali"
echo "### where is SystemUXRoutesService?"
grep -rl 'SystemUXRoutesService' "$S" | sed "s|$S/||" | head
F="$(grep -rl '\.class.*SystemUXRoutesService' "$S" | head -1)"
echo "### class file: ${F:-none}"
[ -n "${F:-}" ] && { grep -E '^\.(class|super|implements)|^\.method' "$F" | head -25; }
echo "### AIDL route interfaces (com.oculus.systemux.routes.aidl.*)"
find "$S" -ipath '*routes*aidl*' -name '*.smali' | sed "s|$S/||" | head -12
for f in $(find "$S" -ipath '*routes*aidl*' -name '*.smali' | grep -v '\$' | head -6); do
  echo "--- $(basename $f)"; grep -E '^\.(class|super|implements)|^\.method (public|abstract|public abstract)' "$f" | head -12
done
echo "### manifest of the installed SystemUX: the routes service declaration (permission/exported)"
"$HOME/pacific-env/sdk/build-tools/34.0.0/aapt2" dump xmltree --file AndroidManifest.xml "$HOME/open-pacific/work/apks/SystemUX.apk" 2>/dev/null > "$W/systemux-manifest.txt"
grep -n -B2 -A12 'SystemUXRoutesService' "$W/systemux-manifest.txt" | grep -E 'service|name|permission|exported|action' | head -14
echo "### permission declarations in SystemUX/VrShell manifests (protection levels)"
for m in systemux-manifest vrshell-manifest; do grep -E '"com\.oculus\.(vrshell|systemux)[A-Za-z.]*Permission"' "$W/$m.txt" | sort -u | head -6; done
