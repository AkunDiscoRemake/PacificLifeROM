#!/usr/bin/env bash
# Replaces Meta's stock boot splash (/system/etc/bootanim_splash_2560x1440.png, shown by the
# vr_bootanimation service) with our own PNG, on a COPY of a system image. Host-only; no device.
#
#   inject_boot_splash.sh <base_image> <splash.png> <out_image>
#
# Only the Android-level splash changes. The bootloader's own logo lives in the `splash` partition;
# this script never touches partitions and nothing here may be flashed to it.
set -euo pipefail

BASE="${1:?base image}"; PNG="${2:?splash png}"; OUT="${3:?output image}"
DBG="${DBG:-$(command -v debugfs)}"; FSCK="${FSCK:-$(command -v e2fsck)}"
T=/system/etc/bootanim_splash_2560x1440.png
[ -f "$BASE" ] || { echo "error: base image missing: $BASE" >&2; exit 1; }
[ -f "$PNG" ]  || { echo "error: png missing: $PNG" >&2; exit 1; }
[ ! -e "$OUT" ] || { echo "error: $OUT already exists; refusing to overwrite" >&2; exit 1; }
# Must be a real 2560x1440 PNG: the boot service renders it as-is.
read -r magic < <(head -c 8 "$PNG" | od -An -tx1 | tr -d ' \n'; echo)
[ "$magic" = "89504e470d0a1a0a" ] || { echo "error: not a PNG" >&2; exit 1; }
dim="$(od -An -tu1 -j16 -N8 "$PNG" | tr -s ' ' | sed 's/^ //')"
w=$(( $(echo "$dim" | cut -d' ' -f1)*16777216 + $(echo "$dim" | cut -d' ' -f2)*65536 + $(echo "$dim" | cut -d' ' -f3)*256 + $(echo "$dim" | cut -d' ' -f4) ))
h=$(( $(echo "$dim" | cut -d' ' -f5)*16777216 + $(echo "$dim" | cut -d' ' -f6)*65536 + $(echo "$dim" | cut -d' ' -f7)*256 + $(echo "$dim" | cut -d' ' -f8) ))
[ "$w" = 2560 ] && [ "$h" = 1440 ] || { echo "error: png is ${w}x${h}, must be 2560x1440" >&2; exit 1; }

"$DBG" -R "stat $T" "$BASE" 2>/dev/null | grep -q '^Inode:' || { echo "error: $T not present in base image" >&2; exit 1; }
old="$("$DBG" -R "stat $T" "$BASE" 2>/dev/null | sed -n 's/.*Size: \([0-9]*\).*/\1/p' | head -1)"

CTX="$(mktemp)"; CMD="$(mktemp)"; ERR="$(mktemp)"; BACK="$(mktemp)"; OK=0
trap 'rm -f "$CTX" "$CMD" "$ERR" "$BACK"; [ "$OK" = 1 ] || rm -f "$OUT"' EXIT
printf 'u:object_r:system_file:s0\000' > "$CTX"

cp --reflink=auto "$BASE" "$OUT"
{ echo "rm $T"; echo "write $PNG $T"; echo "ea_set -f $CTX $T security.selinux"; echo "sif $T mode 0100644"; } > "$CMD"
"$DBG" -w -f "$CMD" "$OUT" 2>"$ERR" >/dev/null
if grep -vE '^(debugfs [0-9]|Shell cwd was reset)' "$ERR" | grep -q .; then
  grep -vE '^(debugfs [0-9]|Shell cwd was reset)' "$ERR" >&2; echo "error: debugfs reported errors; $OUT discarded" >&2; exit 1
fi
"$DBG" -R "dump $T $BACK" "$OUT" 2>/dev/null
[ "$(sha256sum "$PNG" | cut -d' ' -f1)" = "$(sha256sum "$BACK" | cut -d' ' -f1)" ] || { echo "error: readback mismatch" >&2; exit 1; }
echo "[*] splash replaced (was ${old:-?} bytes, now $(stat -c %s "$PNG")); readback sha256 matches"
"$FSCK" -fn "$OUT" 2>&1 | tail -2 || true
OK=1
echo "[*] image -> $OUT"
