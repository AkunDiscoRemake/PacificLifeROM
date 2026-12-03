#!/usr/bin/env bash
# Read-only: the two candidate doors for asking the shell to launch a panel:
#   (1) com.oculus.vrshell/.ShellOverlayBroadcastReceiver  (OVERLAY_COMMAND)
#   (2) com.oculus.systemux/.SystemUXRoutesService          (AIDL routes)
set -uo pipefail
source /mnt/c/Users/ls791/Downloads/PacificLifeROM/tools/wsl-env.sh
cd "$HOME/open-pacific"
W="$HOME/open-pacific/work/analysis"; mkdir -p "$W/vrshell-dex"
unzip -p work/apks/VrShell.apk classes.dex > "$W/vrshell-dex/classes.dex"
[ -d "$W/vrshell-smali" ] || java -jar "$(ls tools/baksmali-*.jar | tail -1)" d -a 25 -o "$W/vrshell-smali" "$W/vrshell-dex/classes.dex" 2>&1 | tail -1
V="$W/vrshell-smali/com/oculus/vrshell"
echo "################ (1) ShellOverlayBroadcastReceiver"
F="$V/ShellOverlayBroadcastReceiver.smali"; ls "$F" 2>&1
grep -E '^\.(class|super)|^\.method' "$F" | head -12
echo "--- strings and extras it reads"
grep -n -E 'const-string|getStringExtra|getAction|getExtras|getParcelable|startService|sendBroadcast' "$F" | head -40
echo "################ manifest declarations (receiver permission, exported)"
P=work/analysis/vrshell-manifest.txt
"$HOME/pacific-env/sdk/build-tools/34.0.0/aapt2" dump xmltree --file AndroidManifest.xml work/apks/VrShell.apk > "$P" 2>/dev/null
awk '/E: receiver/{r=1} r{print} /E: intent-filter/{if(r) c++} c>=2{r=0;c=0}' "$P" | grep -E 'E: receiver|name|permission|exported' | grep -B1 -A4 'ShellOverlay' | head -14
grep -n -E 'permission|VrBroadcastReceiverPermission' "$P" | head -12
echo "################ (2) SystemUXRoutesService (SystemUX smali)"
R="$W/systemux-smali/com/oculus/systemux"
ls "$R"/SystemUXRoutesService*.smali 2>&1 | head
grep -E '^\.(class|super|implements)|^\.method' "$R/SystemUXRoutesService.smali" | head -20
grep -rl 'routes/aidl' "$W/systemux-smali" | sed "s|$W/systemux-smali/||" | head -8
