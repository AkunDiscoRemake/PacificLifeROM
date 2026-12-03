#!/usr/bin/env bash
# Read-only: the data schema of an environment as the Home consumes it.
set -uo pipefail
cd "$HOME/open-pacific"
D=work/disasm/reactnative_v74
G="python3 scripts/hbc_grep.py $D strings"
echo "### cubemap"; $G cubemap | head -30
echo "### thumbnail / preview (environment-ish)"; $G thumbnail | head -12
echo "### graphql query text mentioning cubemap/environment (long strings)"
python3 - <<'PY'
import json
s = json.load(open("work/disasm/reactnative_v74/string.json"))
for e in s:
    v = e["value"]
    if isinstance(v, str) and len(v) > 60 and ("cubemap" in v.lower() or "environment" in v.lower()) and ("{" in v):
        print(e["id"], repr(v[:600]))
PY
echo "### getEnvironmentUri / cache key / storage"; $G VrShellEnvironmentDataCacheKey | head -3; $G environmentdatacache | head
