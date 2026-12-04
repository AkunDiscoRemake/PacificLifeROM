#!/usr/bin/env bash
# Builds a VrHome APK whose Hermes bundle uses the PacificLifeROM palette (Glass) for its hex colour strings.
# Host-only (WSL). Output: ~/open-pacific/work/home-theme/VrHome_theme.apk (Meta code: never versioned).
#
# Only strings that are EXACTLY #rrggbb / #rrggbbaa change, with the same length (hbctool cannot resize strings).
# Hermes stores strings with overlap ("add" can live inside "#addxyz"), so editing one string can silently corrupt a
# neighbour (seen: 'add' became '7dd'). The driver therefore re-reads every build and DROPS each colour that damaged
# anything, until a build changes ONLY intended colours. Gates: untouched roundtrip byte-identical; every other
# string identical; instruction stream identical; apk re-signed with the project key.
set -euo pipefail
source /mnt/c/Users/ls791/Downloads/PacificLifeROM/tools/wsl-env.sh
cd "$HOME/open-pacific"
source scripts/lib.sh
W="$HOME/open-pacific/work/home-theme"
rm -rf "$W"; mkdir -p "$W/assets-root/assets"
ORIG=work/bundle/reactnative.orig.bcbundle
D=work/disasm/reactnative_v74

hbctool asm "$D" "$W/roundtrip.bcbundle" >/dev/null
[ "$(sha256_of "$ORIG")" = "$(sha256_of "$W/roundtrip.bcbundle")" ] || die "roundtrip not byte-identical"
echo "PASS roundtrip"

python3 - "$D" "$W" <<'PY'
import json, sys, re, colorsys, subprocess, shutil, os
D, W = sys.argv[1], sys.argv[2]
HEX = re.compile(r'#[0-9a-fA-F]{6}([0-9a-fA-F]{2})?')
ACC_H, NAVY_H = 199 / 360.0, 226 / 360.0      # Glass accent #5CC8FF / background hue
def recolor(v):
    m = HEX.fullmatch(v)
    r, g, b = (int(v[i:i+2], 16) / 255.0 for i in (1, 3, 5))
    h, l, s = colorsys.rgb_to_hls(r, g, b)
    if s < 0.18 and l < 0.40: h, s = NAVY_H, 0.42        # neutral dark surface -> navy, same lightness
    elif 0.46 <= h <= 0.80 and s >= 0.25: h = ACC_H        # blue/cyan/indigo/violet brand colours -> accent hue
    else: return v                                         # greys, whites, greens, reds, oranges: keep meaning
    r, g, b = colorsys.hls_to_rgb(h, l, s)
    out = '#%02x%02x%02x' % tuple(round(x * 255) for x in (r, g, b))
    if m.group(1): out += m.group(1)
    return out.upper() if v[1:].upper() == v[1:] else out
orig = json.load(open(D + "/string.json"))
cands = {e["id"]: recolor(e["value"]) for e in orig if isinstance(e.get("value"), str) and HEX.fullmatch(e["value"])}
cands = {i: nv for i, nv in cands.items() if nv != orig[i]["value"]}
print("candidate colours:", len(cands))
dropped = set()
for rnd in range(1, 30):
    use = {i: nv for i, nv in cands.items() if i not in dropped}
    d = W + "/d"; shutil.rmtree(d, ignore_errors=True); shutil.copytree(D, d)
    s = json.load(open(d + "/string.json"))
    for e in s:
        if e["id"] in use:
            assert len(use[e["id"]]) == len(e["value"]); e["value"] = use[e["id"]]; e["isUTF16"] = False
    json.dump(s, open(d + "/string.json", "w"), ensure_ascii=False)
    subprocess.run(["hbctool", "asm", d, W + "/reactnative.bcbundle"], check=True, stdout=subprocess.DEVNULL)
    shutil.rmtree(W + "/d2", ignore_errors=True)
    subprocess.run(["hbctool", "disasm", W + "/reactnative.bcbundle", W + "/d2"], check=True, stdout=subprocess.DEVNULL)
    b = json.load(open(W + "/d2/string.json"))
    assert len(b) == len(orig)
    damaged = [i for i in range(len(orig)) if b[i]["value"] != (use.get(i) or orig[i]["value"])]
    print(f"round {rnd}: using {len(use)} colours, {len(damaged)} unexpected string changes")
    if not damaged: break
    for i in damaged:
        dv = orig[i]["value"]
        for c, nv in use.items():
            if (isinstance(dv, str) and (dv in orig[c]["value"] or dv in nv)) or c == i: dropped.add(c)
        if i in cands: dropped.add(i)
else:
    sys.exit("could not reach a clean build")
print("PASS readback: %d colours recoloured, everything else identical" % len(use))
json.dump({str(i): [orig[i]["value"], nv] for i, nv in use.items()}, open(W + "/changes.json", "w"), indent=0)
PY
diff -q <(grep -v '^[[:space:]]*;' "$D/instruction.hasm") <(grep -v '^[[:space:]]*;' "$W/d2/instruction.hasm") >/dev/null || die "instruction stream changed"
echo "PASS instruction stream identical"
cp work/trust/VrHome_signed.apk "$W/in.apk"
zip -d "$W/in.apk" 'META-INF/*' >/dev/null 2>&1 || true
cp "$W/reactnative.bcbundle" "$W/assets-root/assets/reactnative.bcbundle"
( cd "$W/assets-root" && zip -0 -q "$W/in.apk" assets/reactnative.bcbundle )
# textures/icons: same palette rule (brand marks such as card logos are skipped inside the script)
rm -rf "$W/tint"; mkdir -p "$W/tint"
python3 /mnt/c/Users/ls791/Downloads/PacificLifeROM/tools/home/retint_assets.py work/trust/VrHome_signed.apk "$W/tint"
( cd "$W/tint" && zip -0 -q -r "$W/in.apk" assets )
sign_apk "$W/in.apk" "$W/VrHome_theme.apk"
"$BT/apksigner" verify --print-certs "$W/VrHome_theme.apk" | grep "certificate DN" | head -1
ls -la "$W/VrHome_theme.apk" | awk '{print "apk bytes:", $5}'
