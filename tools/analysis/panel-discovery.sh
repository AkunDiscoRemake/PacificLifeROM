#!/usr/bin/env bash
# Read-only: does VrShell hard-code its panel services or discover them? Looks for the known
# panel component names inside VrShell.apk (all entries) and the native libs on the system image.
set -uo pipefail
A="$HOME/open-pacific/work/apks/VrShell.apk"
echo "=== VrShell.apk entries (non-res summary)"
unzip -Z1 "$A" | grep -vE '^res/|^META-INF' | sed 's|/[^/]*$|/|' | sort | uniq -c | sort -rn | head -12
for pat in 'vrshell.desktop' 'vrshell.home' 'LibraryService' 'ExploreService' 'SHELL_MAIN' 'supports_layers'; do
  echo "=== entries containing '$pat'"
  for e in $(unzip -Z1 "$A" | grep -vE '^res/|^META-INF'); do
    n=$(unzip -p "$A" "$e" 2>/dev/null | grep -a -c "$pat")
    [ "$n" -gt 0 ] && echo "  $e : $n"
  done | head -8
done
