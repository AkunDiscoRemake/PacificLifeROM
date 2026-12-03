#!/usr/bin/env bash
# Read-only: show the Hermes function(s) that fetch/cache environment cubemaps.
set -uo pipefail
cd "$HOME/open-pacific"
D=work/disasm/reactnative_v74
for sid in 10586 6116 10581; do
  echo "################ refs of string $sid"
  python3 scripts/hbc_grep.py "$D" refs "$sid" 2>&1 | head -6
done
FIRST=$(python3 scripts/hbc_grep.py "$D" refs 10586 2>&1 | grep -oE '[0-9]{3,}' | head -1)
echo "################ function around line ${FIRST:-?} (strings resolved, first 140 lines)"
[ -n "${FIRST:-}" ] && python3 scripts/hbc_grep.py "$D" func "$FIRST" 2>&1 | head -140
