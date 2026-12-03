#!/usr/bin/env bash
# Adds ONE app to /system/priv-app of an already-built system image, on a COPY.
# Host-only: reads/writes files, never touches a device. Run inside WSL.
#
#   inject_priv_app.sh <base_image> <apk> <package_dir_name> <out_image>
#
# Why a copy: the upstream image (work/ocms/system_final.img) stays pristine, so a bad
# experiment here can never contaminate the reviewed upstream build.
# Why priv-app: the permission our desktop host needs (MANAGE_ACTIVITY_STACKS) is
# signature|privileged on this firmware (measured), so living in /system/priv-app is what
# grants it; no platform signature is needed.
set -euo pipefail

BASE="${1:?base image}"; APK="${2:?apk}"; NAME="${3:?dir name, e.g. PacificDesktopHost}"; OUT="${4:?output image}"
DBG="${DBG:-$(command -v debugfs)}"; FSCK="${FSCK:-$(command -v e2fsck)}"
[ -f "$BASE" ] || { echo "error: base image missing: $BASE" >&2; exit 1; }
[ -f "$APK" ]  || { echo "error: apk missing: $APK" >&2; exit 1; }
[ ! -e "$OUT" ] || { echo "error: $OUT already exists; refusing to overwrite (delete it yourself)" >&2; exit 1; }
case "$NAME" in *[!A-Za-z0-9_]*|"") echo "error: bad dir name" >&2; exit 1;; esac

DEST="/system/priv-app/$NAME"
# debugfs answers a missing/duplicate path with a message on stderr but exit 0, so look first.
if "$DBG" -R "stat $DEST" "$BASE" 2>/dev/null | grep -q '^Inode:'; then
  echo "error: $DEST already exists in the base image" >&2; exit 1
fi

CTX="$(mktemp)"; CMD="$(mktemp)"; ERR="$(mktemp)"; BACK="$(mktemp)"
OK=0
trap 'rm -f "$CTX" "$CMD" "$ERR" "$BACK"; [ "$OK" = 1 ] || rm -f "$OUT"' EXIT
printf 'u:object_r:system_file:s0\000' > "$CTX"   # same label the upstream gives every file it adds

cp --reflink=auto "$BASE" "$OUT"
{
  # debugfs mkdir creates the directory WITHOUT a security.selinux attribute: label it.
  echo "mkdir $DEST"
  echo "ea_set -f $CTX $DEST security.selinux"
  echo "sif $DEST mode 040755"
  echo "write $APK $DEST/$NAME.apk"
  echo "ea_set -f $CTX $DEST/$NAME.apk security.selinux"
  echo "sif $DEST/$NAME.apk mode 0100644"
} > "$CMD"
"$DBG" -w -f "$CMD" "$OUT" 2>"$ERR" >/dev/null
if grep -vE '^(debugfs [0-9]|Shell cwd was reset)' "$ERR" | grep -q .; then
  grep -vE '^(debugfs [0-9]|Shell cwd was reset)' "$ERR" >&2
  echo "error: debugfs reported errors; $OUT discarded" >&2; exit 1
fi

# Read it back from the image and compare: proves the bytes in the image are ours.
"$DBG" -R "dump $DEST/$NAME.apk $BACK" "$OUT" 2>/dev/null
want="$(sha256sum "$APK" | cut -d' ' -f1)"; got="$(sha256sum "$BACK" | cut -d' ' -f1)"
[ "$want" = "$got" ] || { echo "error: readback mismatch ($want vs $got)" >&2; exit 1; }
echo "[*] readback sha256 matches: $got"
"$DBG" -R "ls -l $DEST" "$OUT" 2>/dev/null | sed 's/^/    /'
# e2fsck -n: report only, never repair. Non-zero is expected for the counters debugfs -w leaves.
"$FSCK" -fn "$OUT" 2>&1 | tail -2 || true
OK=1
echo "[*] image -> $OUT"
