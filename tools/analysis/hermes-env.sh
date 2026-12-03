#!/usr/bin/env bash
# Read-only analysis: disassemble VrHome's Hermes bundle and find how environments are sourced.
# Meta code: output stays in ~/open-pacific/work, never versioned.
set -uo pipefail
source /mnt/c/Users/ls791/Downloads/PacificLifeROM/tools/wsl-env.sh
cd "$HOME/open-pacific"
if ! command -v hbctool >/dev/null 2>&1; then
  pip install -q hbctool 2>&1 | tail -2
fi
command -v hbctool >/dev/null 2>&1 || { echo "hbctool NOT available"; exit 1; }
chmod +x scripts/*.sh scripts/*.py 2>/dev/null || true
[ -f work/disasm/reactnative_v74/instruction.hasm ] || scripts/disasm_bundle.sh 2>&1 | tail -4
D=work/disasm/reactnative_v74
echo "### strings: fake package names / environment sources"
python3 scripts/hbc_grep.py "$D" strings FAKE_PACKAGE | head -12
echo "### strings: environment + graphql/query/fetch"
python3 scripts/hbc_grep.py "$D" strings environment | grep -iE 'query|fetch|graphql|source|entitle|store|library|categor|url|uri|cache' | head -40
