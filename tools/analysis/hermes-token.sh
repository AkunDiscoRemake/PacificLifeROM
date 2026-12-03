#!/usr/bin/env bash
# Read-only: the null-access-token branch of the cubemap fetch in the Hermes bundle.
set -uo pipefail
cd "$HOME/open-pacific"
D=work/disasm/reactnative_v74
echo "### is the fallback app token also a bundle string?"
python3 scripts/hbc_grep.py "$D" strings "OC|" | head -5
echo "### strings: access token related"
python3 scripts/hbc_grep.py "$D" strings accesstoken | head -12
python3 scripts/hbc_grep.py "$D" strings access_token | head -8
echo "### the code around string 6116 (null access token), in function 15362"
awk 'NR>=756925 && NR<=757010' work/disasm/reactnative_v74/instruction.hasm
