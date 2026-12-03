#!/usr/bin/env bash
# Read-only: why did the instruction streams differ? Separate comment lines from real instructions.
set -uo pipefail
W="$HOME/open-pacific/work/home-local"
D="$HOME/open-pacific/work/disasm/reactnative_v74"
A="$D/instruction.hasm"; B="$W/d2/instruction.hasm"
echo "lines: $(wc -l < "$A") vs $(wc -l < "$B")"
echo "total differing lines: $(diff "$A" "$B" | grep -c '^[<>]')"
echo "differing NON-comment lines: $(diff <(grep -v '^[[:space:]]*;' "$A") <(grep -v '^[[:space:]]*;' "$B") | grep -c '^[<>]')"
echo "--- the differing lines (first 12), to see what they are:"
diff "$A" "$B" | grep '^[<>]' | head -12 | cut -c1-140
