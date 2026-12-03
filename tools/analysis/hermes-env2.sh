#!/usr/bin/env bash
# Read-only: decoded Hermes strings about environments (needs hermes-env.sh to have produced the disassembly).
set -uo pipefail
cd "$HOME/open-pacific"
D=work/disasm/reactnative_v74
G="python3 scripts/hbc_grep.py $D strings"
echo "### FAKE_PACKAGE_NAME constants"; $G FAKE_PACKAGE | head -12
echo "### Go / fake entitlement"; $G fakego | head; $G environmententitlement | head
echo "### environment + source-ish words"
$G environment | grep -iE 'query|fetch|source|entitle|library|categor|url|uri|cache|graphql|prefetch|combine' | head -45
echo "### strings that look like environment ids / paths"
$G environment | grep -iE "^[0-9 ]+ +'[^']*(/|\.ktx|\.ovrscene|\.zip|\.apk|oculus\.|com\.)" | head -25
