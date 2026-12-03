#!/usr/bin/env python3
"""Converts an equirectangular (2:1) panorama into a Go Home environment: KTX 1.1, ONE face, ASTC 4x4 sRGB,
4096x2048, 13 mip levels, KTXOrientation "S=r,T=d,R=i" — the exact structure measured on Meta's own
assets/first_time_nux_cubemap.ktx (11,184,996 bytes). Blocks come from ARM's astcenc (built from source).

usage: make_env_ktx.py <panorama> <out.ktx> [--astcenc PATH] [--quality medium] [--thumbs PREFIX]

--thumbs PREFIX also writes PREFIX_thumb.jpg (square), PREFIX_horizontal.jpg (16:9) and PREFIX_spherical.jpg (2:1).
The size/format of those three is a BEST GUESS from the Home's query field names; not yet verified on the device.
"""
import argparse, os, struct, subprocess, sys, tempfile
from PIL import Image

W, H, LEVELS = 4096, 2048, 13
GL_ASTC_4x4_SRGB, GL_RGBA = 0x93D0, 0x1908
KTX_ID = b"\xabKTX 11\xbb\r\n\x1a\n"


def blocks(w, h):  # ASTC 4x4: 16 bytes per 4x4 block
    return ((w + 3) // 4) * ((h + 3) // 4) * 16


def compress(astcenc, img, quality, tmp):
    png, astc = os.path.join(tmp, "m.png"), os.path.join(tmp, "m.astc")
    img.save(png)
    subprocess.run([astcenc, "-cs", png, astc, "4x4", f"-{quality}"], check=True,
                   stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    data = open(astc, "rb").read()
    assert data[:4] == b"\x13\xab\xa1\x5c", "not an .astc file"
    payload = data[16:]
    assert len(payload) == blocks(*img.size), f"{img.size}: got {len(payload)} bytes, expected {blocks(*img.size)}"
    return payload


def build(src, out, astcenc, quality):
    im = Image.open(src).convert("RGB")
    if abs(im.width / im.height - 2.0) > 0.01:
        sys.exit(f"panorama must be 2:1 (equirectangular); got {im.width}x{im.height}")
    base = im.resize((W, H), Image.LANCZOS).convert("RGBA")   # opaque alpha, as in the stock file
    levels, cur = [], base
    with tempfile.TemporaryDirectory() as tmp:
        for i in range(LEVELS):
            levels.append(compress(astcenc, cur, quality, tmp))
            if i + 1 < LEVELS:
                cur = cur.resize((max(1, cur.width // 2), max(1, cur.height // 2)), Image.LANCZOS)
    key, val = b"KTXOrientation\x00", b"S=r,T=d,R=i\x00"
    kv = struct.pack("<I", len(key) + len(val)) + key + val
    kv += b"\x00" * ((-len(kv)) % 4)
    header = struct.pack("<13I", 0x04030201, 0, 1, 0, GL_ASTC_4x4_SRGB, GL_RGBA, W, H, 0, 0, 1, LEVELS, len(kv))
    with open(out, "wb") as f:
        f.write(KTX_ID + header + kv)
        for lv in levels:
            f.write(struct.pack("<I", len(lv)) + lv)
            f.write(b"\x00" * ((-len(lv)) % 4))
    return os.path.getsize(out)


def thumbs(src, prefix):
    im = Image.open(src).convert("RGB")
    s = min(im.size)
    im.crop(((im.width - s) // 2, 0, (im.width - s) // 2 + s, s)).resize((270, 270), Image.LANCZOS).save(prefix + "_thumb.jpg", quality=88)
    h = im.width * 9 // 16
    im.crop((0, max(0, (im.height - h) // 2), im.width, max(0, (im.height - h) // 2) + min(h, im.height))).resize((480, 270), Image.LANCZOS).save(prefix + "_horizontal.jpg", quality=88)
    im.resize((1024, 512), Image.LANCZOS).save(prefix + "_spherical.jpg", quality=88)


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("src"); ap.add_argument("out")
    ap.add_argument("--astcenc", default=os.path.expanduser("~/pacific-env/bin/astcenc"))
    ap.add_argument("--quality", default="medium", choices=["fastest", "fast", "medium", "thorough"])
    ap.add_argument("--thumbs")
    a = ap.parse_args()
    size = build(a.src, a.out, a.astcenc, a.quality)
    print(f"wrote {a.out}: {size} bytes")
    if a.thumbs:
        thumbs(a.src, a.thumbs); print(f"wrote thumbnails with prefix {a.thumbs}")
