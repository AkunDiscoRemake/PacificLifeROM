#!/usr/bin/env python3
"""Validates a generated environment KTX two ways:
 1. STRUCTURE: every header field equals Meta's stock cubemap (read straight from the user's firmware APK) and the
    size matches to the byte when the dimensions match.
 2. FIDELITY: decode mip 0 back with astcenc and report PSNR against the source (a wrong swizzle/format would show up).
usage: test_env_ktx.py <out.ktx> <source.png> <stock_vrhome.apk>"""
import math, os, struct, subprocess, sys, tempfile, zipfile
from PIL import Image, ImageChops, ImageStat

ktx_path, src_path, apk = sys.argv[1:4]
astcenc = os.path.expanduser("~/pacific-env/bin/astcenc")


def header(data):
    assert data[:12] == b"\xabKTX 11\xbb\r\n\x1a\n", "not KTX 1.1"
    f = struct.unpack("<13I", data[12:64])
    names = "endian gltype gltypesize glformat glinternal glbase w h depth arrays faces mips kvbytes".split()
    return dict(zip(names, f))


mine = open(ktx_path, "rb").read()
stock = zipfile.ZipFile(apk).read("assets/first_time_nux_cubemap.ktx")
hm, hs = header(mine), header(stock)
ok = True
print("== structure vs Meta's stock cubemap")
for k in hs:
    same = hm[k] == hs[k]
    ok &= same
    print(f"   {k:12} mine={hm[k]!s:>10}  stock={hs[k]!s:>10}  {'OK' if same else 'DIFFERENT'}")
kvm, kvs = mine[64:64 + hm["kvbytes"]], stock[64:64 + hs["kvbytes"]]
print(f"   key/value block identical: {kvm == kvs}")
ok &= kvm == kvs
print(f"   total bytes: mine={len(mine)} stock={len(stock)} -> {'IDENTICAL SIZE' if len(mine) == len(stock) else 'different'}")
ok &= len(mine) == len(stock)

print("== fidelity: decode mip 0 and compare with the source")
off = 64 + hm["kvbytes"]
size0 = struct.unpack("<I", mine[off:off + 4])[0]
blocks = mine[off + 4: off + 4 + size0]
with tempfile.TemporaryDirectory() as t:
    a, o = os.path.join(t, "m0.astc"), os.path.join(t, "m0.png")
    open(a, "wb").write(b"\x13\xab\xa1\x5c" + bytes([4, 4, 1]) + hm["w"].to_bytes(3, "little") + hm["h"].to_bytes(3, "little") + (1).to_bytes(3, "little") + blocks)
    subprocess.run([astcenc, "-ds", a, o], check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    dec = Image.open(o).convert("RGB")
    ref = Image.open(src_path).convert("RGB").resize(dec.size, Image.LANCZOS)
    d = ImageChops.difference(dec, ref)
    mse = sum(ImageStat.Stat(d).sum2) / (3 * dec.width * dec.height)
    psnr = 99.0 if mse == 0 else 10 * math.log10(255 * 255 / mse)
    print(f"   decoded {dec.size}, PSNR vs source = {psnr:.1f} dB (ASTC 4x4 is typically 35-45 dB)")
    ok &= psnr > 30
print("RESULT:", "PASS" if ok else "FAIL")
sys.exit(0 if ok else 1)
