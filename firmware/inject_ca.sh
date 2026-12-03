#!/usr/bin/env bash
# Adds ONE certificate to the system trust store (/system/etc/security/cacerts/<hash>.0) of a COPY of a system image.
# Host-only; no device. Refuses a certificate that is not name-constrained, because a CA in the system store is trusted
# for every host unless it is constrained: that is the whole safety argument for this file.
#
#   inject_ca.sh <base_image> <ca.crt> <out_image>
set -euo pipefail

BASE="${1:?base image}"; CRT="${2:?ca certificate (PEM)}"; OUT="${3:?output image}"
DBG="${DBG:-$(command -v debugfs)}"; FSCK="${FSCK:-$(command -v e2fsck)}"
[ -f "$BASE" ] || { echo "error: base image missing: $BASE" >&2; exit 1; }
[ -f "$CRT" ]  || { echo "error: certificate missing: $CRT" >&2; exit 1; }
[ ! -e "$OUT" ] || { echo "error: $OUT already exists; refusing to overwrite" >&2; exit 1; }

# Safety gates on the certificate itself.
TXT="$(openssl x509 -in "$CRT" -noout -text)"
echo "$TXT" | grep -q 'CA:TRUE' || { echo "error: not a CA certificate" >&2; exit 1; }
echo "$TXT" | grep -A8 'Name Constraints' | grep -q 'critical' || { echo "error: no CRITICAL name constraints: refusing to put an unconstrained CA in the system store" >&2; exit 1; }
for t in "IP:" "DNS:" "email:" "URI:"; do
  echo "$TXT" | sed -n '/Permitted:/,/Basic\|Subject Key\|Signature Algorithm/p' | grep -q "$t" || { echo "error: name constraints do not cover type $t" >&2; exit 1; }
done
echo "$TXT" | sed -n '/Permitted:/,/Subject Key/p' | grep -E 'DNS:|URI:|email:' | grep -vq 'invalid' && { echo "error: a DNS/email/URI constraint allows a real domain" >&2; exit 1; } || true

HASH="$(openssl x509 -subject_hash_old -noout -in "$CRT")"
DEST="/system/etc/security/cacerts/$HASH.0"
"$DBG" -R "stat $DEST" "$BASE" 2>/dev/null | grep -q '^Inode:' && { echo "error: $DEST already exists" >&2; exit 1; }
"$DBG" -R "stat /system/etc/security/cacerts" "$BASE" 2>/dev/null | grep -q '^Inode:' || { echo "error: cacerts directory not found" >&2; exit 1; }

# AOSP layout: the PEM followed by the human-readable dump.
PEMFILE="$(mktemp)"; CTX="$(mktemp)"; CMD="$(mktemp)"; ERR="$(mktemp)"; BACK="$(mktemp)"; OK=0
trap 'rm -f "$PEMFILE" "$CTX" "$CMD" "$ERR" "$BACK"; [ "$OK" = 1 ] || rm -f "$OUT"' EXIT
{ openssl x509 -in "$CRT" ; openssl x509 -in "$CRT" -noout -text; } > "$PEMFILE"
printf 'u:object_r:system_file:s0\000' > "$CTX"

cp --reflink=auto "$BASE" "$OUT"
{ echo "write $PEMFILE $DEST"; echo "ea_set -f $CTX $DEST security.selinux"; echo "sif $DEST mode 0100644"; } > "$CMD"
"$DBG" -w -f "$CMD" "$OUT" 2>"$ERR" >/dev/null
if grep -vE '^(debugfs [0-9]|Shell cwd was reset)' "$ERR" | grep -q .; then
  grep -vE '^(debugfs [0-9]|Shell cwd was reset)' "$ERR" >&2; echo "error: debugfs reported errors; $OUT discarded" >&2; exit 1
fi
"$DBG" -R "dump $DEST $BACK" "$OUT" 2>/dev/null
[ "$(sha256sum "$PEMFILE" | cut -d' ' -f1)" = "$(sha256sum "$BACK" | cut -d' ' -f1)" ] || { echo "error: readback mismatch" >&2; exit 1; }
# the file must still parse as the same certificate
[ "$(openssl x509 -in "$BACK" -noout -fingerprint -sha256)" = "$(openssl x509 -in "$CRT" -noout -fingerprint -sha256)" ] || { echo "error: fingerprint mismatch after readback" >&2; exit 1; }
echo "[*] CA installed as $DEST ; readback sha256 matches"
echo "    $(openssl x509 -in "$CRT" -noout -fingerprint -sha256)"
echo "    certs in cacerts now: $("$DBG" -R 'ls /system/etc/security/cacerts' "$OUT" 2>/dev/null | wc -w) names listed"
"$FSCK" -fn "$OUT" 2>&1 | tail -2 || true
OK=1
echo "[*] image -> $OUT"
