#!/usr/bin/env bash
# Makes Meta's Oculus Browser (a VrShell PANEL app) accept the re-signed VrShell.
#
# Why (measured in logcat, 2026-12-03): the OpenPacific VrShell carries the project key. The browser's PanelService
# verifies VrShell's signature and answers `isTrusted=false ... Expected com.oculus.vrshell APK to be signed with trusted
# certificate; failing authentication`, then destroys itself 11 ms later, so the browser never opens.
#
# The browser build is obfuscated (SigCertInfo is class b01, verifyVrShellUID is PanelService.b(int)), so unlike the
# upstream's trust_flip.py (which patches SigCertInfo.createUntrusted by name) we patch the one decision inside
# PanelService.b: `iget-boolean pX, vY, L<SigCertInfo>;->a:Z` + `if-nez pX, :ok`  ->  `goto :ok`.
# The PACKAGE-NAME check (com.oculus.vrshell) stays; only the certificate verdict is skipped, as for every other panel.
#
# Only the ONE dex that holds the class is touched; resources and the Chromium native libs stay byte-identical.
# Host-only (WSL). Output: ~/open-pacific/work/browser/browser_trusted.apk (Meta code: never versioned).
# usage: build-trusted-browser.sh <original base.apk>
set -euo pipefail
source /mnt/c/Users/ls791/Downloads/PacificLifeROM/tools/wsl-env.sh
IN_APK="${1:?original browser apk}"
cd "$HOME/open-pacific"
source scripts/lib.sh
need_sdk; need zip unzip java python3
W="$HOME/open-pacific/work/browser"; rm -rf "$W"; mkdir -p "$W/dex"
BAKSMALI="$(ls tools/baksmali-*.jar | tail -1)"; SMALI="$(ls tools/smali-*.jar | tail -1)"
cp "$IN_APK" "$W/in.apk"

echo "== 1. which dex holds the panel trust failure message?"
TARGET=""
for d in $(unzip -Z1 "$W/in.apk" | grep -E '^classes[0-9]*\.dex$'); do
  unzip -p "$W/in.apk" "$d" > "$W/dex/$d"
  if grep -a -F -q 'to be signed with trusted certificate; failing authentication' "$W/dex/$d"; then echo "   found in $d"; TARGET="$d"; fi
done
[ -n "$TARGET" ] || die "no dex contains the trust failure message: different browser build"

echo "== 2. disassemble that dex and patch PanelService.b(int)"
java -jar "$BAKSMALI" d -a 25 -o "$W/smali0" "$W/dex/$TARGET" 2>&1 | tail -1 || true
cp -r "$W/smali0" "$W/smali"
F="$W/smali/com/oculus/vrshell/panelservice/PanelService.smali"
[ -f "$F" ] || die "PanelService.smali not at the expected path"
python3 - "$F" <<'PY'
import re, sys
p = sys.argv[1]
s = open(p).read()
# the trust verdict read, immediately followed by the branch that accepts when trusted
pat = re.compile(r'(iget-boolean (p\d+|v\d+), (?:p\d+|v\d+), L[\w/$]+;->a:Z\s+)if-nez \2, (:\w+)')
ms = pat.findall(s)
assert len(ms) == 1, f"expected exactly 1 trust branch, found {len(ms)}"
# make sure the message that follows is the trust failure we saw in the log (not some other boolean)
m = pat.search(s)
tail = s[m.end(): m.end() + 900]
assert "to be signed with trusted certificate; failing authentication" in tail, "branch is not the trust check"
new = pat.sub(lambda m: m.group(1) + "goto " + m.group(3), s, count=1)
open(p, "w").write(new)
print("   patched: if-nez <trusted>, %s  ->  goto %s" % (ms[0][2], ms[0][2]))
PY
java -jar "$SMALI" a -a 25 -o "$W/new-$TARGET" "$W/smali" 2>&1 | tail -2

echo "== 3. verify by disassembling the NEW dex"
java -jar "$BAKSMALI" d -a 25 -o "$W/smali2" "$W/new-$TARGET" 2>&1 | tail -1 || true
# smali/baksmali are not byte-stable for two cosmetic reasons, both semantically neutral, so they are normalised away:
#   * labels get renamed (:cond_6b -> :goto_6a)
#   * explicit static-field defaults (`= null`, `= false`, `= 0x0`) are dropped: they are the implicit Java defaults
# After that, the ORIGINAL dex and the NEW dex must differ in exactly one place: the trust branch in PanelService.
python3 - "$W/smali0" "$W/smali2" <<'PY'
import difflib, os, re, sys
a_root, b_root = sys.argv[1], sys.argv[2]
def norm(text):
    out = []
    for line in text.splitlines():
        if line.startswith(".field"):
            line = re.sub(r"\s=\s(null|false|0x0|0)$", "", line)
        # branch targets: the assembler picks the prefix (:cond_ / :goto_) by how a label is used, so unify them.
        line = re.sub(r":(cond|goto|label)_[0-9a-fA-F]+", ":L", line)
        line = re.sub(r":(try_start|try_end|catch|catchall|sswitch|pswitch|array|data)_[0-9a-fA-F]+", r":\1", line)
        out.append(line)
    return out
def files(root):
    for d, _, fs in os.walk(root):
        for f in fs: yield os.path.relpath(os.path.join(d, f), root)
fa, fb = set(files(a_root)), set(files(b_root))
assert fa == fb, f"class set differs: {sorted(fa ^ fb)[:5]}"
real = {}
for rel in sorted(fa):
    x, y = norm(open(os.path.join(a_root, rel)).read()), norm(open(os.path.join(b_root, rel)).read())
    if x != y:
        real[rel] = [l for l in difflib.unified_diff(x, y, lineterm="", n=0) if l[:1] in "+-" and l[:3] not in ("+++", "---")]
print(f"   classes compared: {len(fa)} | classes with a REAL (normalised) difference: {len(real)}")
assert list(real) == ["com/oculus/vrshell/panelservice/PanelService.smali"], f"unexpected differences: {list(real)[:6]}"
d = real["com/oculus/vrshell/panelservice/PanelService.smali"]
for l in d: print("     " + l.strip())
assert len(d) == 2 and d[0].strip().startswith("-") and "if-nez" in d[0] and d[1].strip().startswith("+") and "goto" in d[1], "the single difference is not if-nez -> goto"
print("   PASS: the only semantic change is if-nez -> goto in PanelService (the certificate verdict)")
PY

echo "== 4. repack the apk with only that dex replaced, re-sign with the project key"
zip -d "$W/in.apk" 'META-INF/*' >/dev/null 2>&1 || true
cp "$W/new-$TARGET" "$W/$TARGET"
( cd "$W" && zip -q in.apk "$TARGET" )
sign_apk "$W/in.apk" "$W/browser_trusted.apk"
"$BT/apksigner" verify --print-certs "$W/browser_trusted.apk" | grep -E "certificate DN" | head -1
python3 - "$IN_APK" "$W/browser_trusted.apk" "$TARGET" <<'PY'
import sys, zipfile
a, b, tgt = zipfile.ZipFile(sys.argv[1]), zipfile.ZipFile(sys.argv[2]), sys.argv[3]
na = {i.filename for i in a.infolist() if not i.filename.startswith("META-INF/")}
nb = {i.filename for i in b.infolist() if not i.filename.startswith("META-INF/")}
assert na == nb, f"entry sets differ: {sorted(na ^ nb)[:5]}"
changed = [n for n in sorted(na) if a.read(n) != b.read(n)]
print("   entries:", len(na), "| changed:", changed)
assert changed == [tgt], "only the patched dex may change"
PY
ls -la "$W/browser_trusted.apk" | awk '{print "apk bytes:", $5}'
