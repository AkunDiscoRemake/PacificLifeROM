#!/usr/bin/env bash
# Read-only: what exactly differs after smali assemble -> baksmali? (patched source vs re-disassembly)
set -uo pipefail
W="$HOME/open-pacific/work/browser"
for f in com/oculus/vrshell/panelservice/PanelService mu1 qF1 t70 uF1; do
  echo "################ $f.smali"
  diff "$W/smali/$f.smali" "$W/smali2/$f.smali" | head -24
  echo "   (diff lines: $(diff "$W/smali/$f.smali" "$W/smali2/$f.smali" | grep -c '^[<>]'))"
done
