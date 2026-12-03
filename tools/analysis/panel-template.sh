#!/usr/bin/env bash
# Read-only: the smallest real Android panel the shell loads (AnytimeUIAndroidPanelService) and what it needs.
set -uo pipefail
S="$HOME/open-pacific/work/analysis/systemux-smali/com/oculus"
echo "################ AnytimeUIAndroidPanelService.smali"
sed -n 1,200p "$S/panelapp/anytimeui/AnytimeUIAndroidPanelService.smali" | grep -v '^\s*$' | grep -v '^\s*\.line\|\.prologue\|\.registers\|\.locals' | head -75
echo "################ PanelService (base): createNativePanelAppInstance / onBind contract"
P="$S/vrshell/panelservice/PanelService.smali"
grep -n -E '^\.method|const-string|loadLibrary|MSG_|nativeInit' "$P" | head -40
echo "################ how many Meta classes would a custom panel pull in? (direct references from the framework)"
cd "$HOME/open-pacific/work/analysis/systemux-smali/com/oculus/vrshell"
ls panels panelservice | wc -l
du -sh panels panelservice 2>/dev/null
echo "################ native libs in SystemUX that implement the panel protocol (armeabi-v7a)"
unzip -Z1 "$HOME/open-pacific/work/apks/SystemUX.apk" | grep -E 'lib/.*(panelappsdk|systemuxapp)'
