#!/usr/bin/env bash
# Read-only: the LAUNCH action as ShellControlBroadcastReceiver / BroadcastReceiverHelpers handle it.
set -uo pipefail
V="$HOME/open-pacific/work/analysis/vrshell-smali/com/oculus/vrshell"
echo "################ ShellControlBroadcastReceiver.onReceive around the LAUNCH handling"
sed -n 536,700p "$V/ShellControlBroadcastReceiver.smali" | grep -v '^\s*$' | grep -v -E '^\s*\.(line|prologue|registers|locals|local|end local)' | head -85
echo "################ BroadcastReceiverHelpers.submitAsLaunchIntent and isLaunchAction"
awk '/^\.method public static isLaunchAction/,/^\.end method/' "$V/BroadcastReceiverHelpers.smali" | grep -v '^\s*$' | grep -v -E '^\s*\.(line|prologue|registers|locals)' | head -40
awk '/submitAsLaunchIntent/,/^\.end method/' "$V/BroadcastReceiverHelpers.smali" | grep -v '^\s*$' | grep -v -E '^\s*\.(line|prologue|registers|locals)' | head -60
echo "################ declared permission on ShellControlBroadcastReceiver in the manifest"
P="$HOME/open-pacific/work/analysis/vrshell-manifest.txt"
sed -n 305,330p "$P" | grep -E 'receiver|name|permission|exported|action'
