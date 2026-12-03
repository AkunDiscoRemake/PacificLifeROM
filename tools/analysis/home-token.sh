#!/usr/bin/env bash
# Read-only: how does the Home application receive and use the access token?
set -uo pipefail
F="$HOME/open-pacific/work/analysis/vrhome-smali/smali/com/oculus/vrshell/home/HomeApplication.smali"
echo "### getAccessTokenForwarder"; awk '/^\.method public static getAccessTokenForwarder/,/^\.end method/' "$F"
echo "### onAccessToken";           awk '/^\.method public onAccessToken/,/^\.end method/' "$F"
echo "### who else mentions access token (other classes)"
grep -rl -i 'onAccessToken\|AccessTokenForwarder' "$HOME/open-pacific/work/analysis/vrhome-smali/smali" | sed "s|.*/smali/||" | head
echo "### onCreate"; awk '/^\.method public onCreate/,/^\.end method/' "$F" | head -70
