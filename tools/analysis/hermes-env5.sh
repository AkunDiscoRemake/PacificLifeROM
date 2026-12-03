#!/usr/bin/env bash
# Read-only: how does the Home read the environment cache? (key, storage API, expected JSON shape)
set -uo pipefail
cd "$HOME/open-pacific"
D=work/disasm/reactnative_v74
G="python3 scripts/hbc_grep.py $D"
echo "### strings: cache / storage near environments"
$G strings "Fetching from cache" | head -3
$G strings VrShellEnvironmentDataCacheKey | head -3
$G strings getItem | head -3
$G strings asyncstorage | head -5
echo "### functions that reference 'EnvironmentUtils: Fetching from cache: ' (id 10585)"
$G refs 10585 | head -5
echo "### functions that reference VrShellEnvironmentDataCacheKey (id 11824)"
$G refs 11824 | head -5
L="$($G refs 10585 | grep -oE '^ *[0-9]+' | head -1 | tr -d ' ')"
echo "### first referencing function at line ${L:-?} (head 170)"
[ -n "${L:-}" ] && $G func "$L" | head -170
