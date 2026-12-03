#!/usr/bin/env bash
# Read-only: source and consumers of the Home's access token.
set -uo pipefail
S="$HOME/open-pacific/work/analysis/vrhome-smali/smali/com/oculus"
echo "### AccessTokenForwarder: methods and key strings"
grep -E '^\.(class|super|field)|^\.method' "$S/device/AccessTokenForwarder.smali"
grep -n -E 'const-string|bindService|Intent|IDeviceAuth|getAccessToken|authToken|device_auth|ACTION' "$S/device/AccessTokenForwarder.smali" | head -30
echo "### ServiceModuleImpl: lines that touch the token"
grep -n -i -E 'token' "$S/modules/ServiceModuleImpl.smali" | head -25
echo "### JSBundleModuleImpl / GraphQLPrefetch: token use"
grep -n -i -E 'token' "$S/modules/JSBundleModuleImpl.smali" | head -10
grep -n -i -E 'token' "$S/modules/GraphQLPrefetch.smali" | head -10
