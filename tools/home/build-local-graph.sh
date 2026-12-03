#!/usr/bin/env bash
# Builds a VrHome APK whose Hermes bundle talks to a LOCAL GraphQL server instead of graph.oculus.com.
# Host-only (WSL). Output: ~/open-pacific/work/home-local/VrHome_localgraph.apk (Meta code: never versioned).
#
# Safety gates, in order (each aborts the build):
#   1. disasm -> asm of the UNTOUCHED bundle must be byte-identical (the upstream's go/no-go).
#   2. replacement strings must have EXACTLY the length of the originals. hbctool does not update the
#      length field of an edited string: a different length silently corrupts the string table (it read the
#      bytes of the NEXT string; found by reading the result back).
#   3. a second disasm of the new bundle must show exactly 3 differing strings, each equal to the expected
#      value, and an identical instruction stream (comment lines embed string text, so they are ignored).
#   4. the apk is re-signed with the project key, which the already-installed VrHome carries.
set -euo pipefail
source /mnt/c/Users/ls791/Downloads/PacificLifeROM/tools/wsl-env.sh
# MUST be exactly 24 chars, the length of https://graph.oculus.com (see gate 2). With the /graphql and
# /graphqlbatch suffixes the other two strings then also match their originals (32 and 37).
BASE="${LOCAL_GRAPH_BASE:-http://127.0.0.1:8765/pa}"
cd "$HOME/open-pacific"
source scripts/lib.sh
W="$HOME/open-pacific/work/home-local"
rm -rf "$W"; mkdir -p "$W/assets-root/assets"
ORIG=work/bundle/reactnative.orig.bcbundle
D=work/disasm/reactnative_v74

echo "== 1. roundtrip of the untouched disassembly"
hbctool asm "$D" "$W/roundtrip.bcbundle" >/dev/null
a="$(sha256_of "$ORIG")"; b="$(sha256_of "$W/roundtrip.bcbundle")"
[ "$a" = "$b" ] || die "roundtrip is NOT byte-identical ($a vs $b): refusing to patch"
echo "   PASS byte-identical ($a)"

echo "== 2. edit the three endpoint strings -> $BASE"
cp -r "$D" "$W/d"
python3 - "$W/d/string.json" "$BASE" <<'PY'
import json, sys
path, base = sys.argv[1], sys.argv[2].rstrip("/")
want = {3304: ("https://graph.oculus.com", base),
        3305: ("https://graph.oculus.com/graphql", base + "/graphql"),
        3306: ("https://graph.oculus.com/graphqlbatch", base + "/graphqlbatch")}
s = json.load(open(path))
for e in s:
    if e["id"] in want:
        old, new = want[e["id"]]
        assert e["value"] == old, f"string {e['id']} is {e['value']!r}, expected {old!r}: wrong bundle version?"
        assert len(new) == len(old), f"new string {new!r} has length {len(new)}, must be {len(old)} (hbctool cannot resize strings)"
        e["value"] = new
        e["isUTF16"] = False
        print(f"   {e['id']}: {old}  ->  {new}")
json.dump(s, open(path, "w"), ensure_ascii=False)
PY
hbctool asm "$W/d" "$W/reactnative.bcbundle" >/dev/null
hbctool disasm "$W/reactnative.bcbundle" "$W/d2" >/dev/null

echo "== 3. read the new bundle back: only those 3 strings may differ, and with the exact values"
python3 - "$D" "$W/d2" "$BASE" <<'PY'
import json, sys
a = json.load(open(sys.argv[1] + "/string.json")); b = json.load(open(sys.argv[2] + "/string.json"))
base = sys.argv[3].rstrip("/")
assert len(a) == len(b), f"string count changed {len(a)} -> {len(b)}"
diff = [x["id"] for x, y in zip(a, b) if x["value"] != y["value"]]
print("   differing string ids:", diff)
assert sorted(diff) == [3304, 3305, 3306], "unexpected string differences"
expect = {3304: base, 3305: base + "/graphql", 3306: base + "/graphqlbatch"}
for e in b:
    if e["id"] in expect:
        assert e["value"] == expect[e["id"]], f"readback mismatch for {e['id']}: {e['value']!r} != {expect[e['id']]!r}"
print("   readback of the 3 strings matches exactly")
PY
# comment lines ("; Oper[n]: String(id) 'value'") embed string TEXT, so compare real instructions only
diff -q <(grep -v '^[[:space:]]*;' "$D/instruction.hasm") <(grep -v '^[[:space:]]*;' "$W/d2/instruction.hasm") >/dev/null \
  || die "instruction stream changed: refusing"
echo "   PASS: instruction stream identical"

echo "== 4. repack VrHome_signed.apk with the new bundle (STORED) and re-sign with the project key"
cp work/trust/VrHome_signed.apk "$W/in.apk"
zip -d "$W/in.apk" 'META-INF/*' >/dev/null 2>&1 || true
cp "$W/reactnative.bcbundle" "$W/assets-root/assets/reactnative.bcbundle"
( cd "$W/assets-root" && zip -0 -q "$W/in.apk" assets/reactnative.bcbundle )
sign_apk "$W/in.apk" "$W/VrHome_localgraph.apk"
"$BT/apksigner" verify --print-certs "$W/VrHome_localgraph.apk" | grep -E "certificate DN" | head -1
unzip -v "$W/VrHome_localgraph.apk" assets/reactnative.bcbundle | sed -n 4p
ls -la "$W/VrHome_localgraph.apk" | awk '{print "apk bytes:", $5}'
