#!/usr/bin/env bash
# Read-only: which CA store does the Home's native HTTP client use? Searches the stock VrHome native libs and the system
# image's platform libs for CA-bundle paths / options.
set -uo pipefail
A="$HOME/open-pacific/work/apks/VrHome.apk"
echo "### VrHome native libs: CA / TLS related strings"
for e in $(unzip -Z1 "$A" | grep -E '^lib/.*\.so$'); do
  unzip -p "$A" "$e" | grep -a -o -E '(/system/etc/security[A-Za-z0-9_./-]*|[A-Za-z0-9_./-]*(cacert|ca-bundle|cabundle|cacerts|ca_bundle)[A-Za-z0-9_./-]*|CURLOPT_[A-Z_]*(CAINFO|CAPATH|VERIFY)[A-Z_]*|SSL_CERT_(FILE|DIR)|libcurl[0-9./a-z-]*)' | sort -u | sed "s|^|  $e: |" | head -12
done
echo "### assets that look like a CA bundle inside the APK"
unzip -Z1 "$A" | grep -iE 'cacert|\.pem$|\.crt$|ca-bundle|certs?/' | head
echo "### platform lib used by OVRPlatform (CurlHttpClient) on the system image"
S="$HOME/open-pacific/work/firmware/system.img"
for lib in libovrplatform libovrapp liboverlay libhome; do
  for p in /system/lib64/$lib.so /system/lib/$lib.so; do
    out="/tmp/_probe.so"; debugfs -R "dump $p $out" "$S" 2>/dev/null; [ -s "$out" ] || continue
    echo "  $p:"; grep -a -o -E '(/system/etc/security[A-Za-z0-9_./-]*|[A-Za-z0-9_./-]*(cacert|ca-bundle|cabundle)[A-Za-z0-9_./-]*)' "$out" | sort -u | head -6 | sed 's/^/     /'; rm -f "$out"
  done
done
echo "### system trust store location on the device image"
debugfs -R "ls /system/etc/security" "$S" 2>/dev/null | head -5
debugfs -R "ls /system/etc/security/cacerts" "$S" 2>/dev/null | wc -l | sed 's/^/ certs in cacerts dir: /'
