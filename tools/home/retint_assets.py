#!/usr/bin/env python3
"""Re-tints the UI textures of the stock VrHome APK with the Glass palette (same rule as build-home-theme.sh for
colour strings): neutral dark pixels -> navy (lightness kept), blue/cyan/violet pixels -> accent hue. White glyphs,
alpha, greens/reds/oranges are untouched. KTX files (ASTC 4x4 sRGB) are decoded/encoded with ARM astcenc; the file
layout (header, mip sizes) is kept byte-for-byte except the compressed blocks.

usage: retint_assets.py <in.apk> <out_dir> [--astcenc PATH]
Writes the changed files to <out_dir>/<path inside the apk>; prints the list. Host-only. Meta assets are never versioned."""
import io, os, re, struct, subprocess, sys, tempfile, zipfile, hashlib
import numpy as np
from PIL import Image

ACC_H, NAVY_H = 199 / 360.0, 226 / 360.0
KTX_ID = b"\xabKTX 11\xbb\r\n\x1a\n"
GL_ASTC_4x4_SRGB = 0x93D0
# UI textures only: skip photos, thumbnails, environments, splash/hero/upsell art, avatar art.
KTX_OK = re.compile(r'^assets/(icons/|UI/(?!Settings/environment_)|[^/]+\.ktx$)')
KTX_SKIP = re.compile(r'(cubemap|creditcard|paypal|facebook|oc_icon_f|store_|landscape|hero|splash|upsell|social_intro|passthrough|bubbles|photo_|avatar|f_logo|nux_|_nux|ota_|user_creation|three_d|snowflake|swipe_flipbook)', re.I)
PNG_OK = re.compile(r'^assets/(src/ocicon/assets/|src/apps/dash/asset_files/icons/|src/ocui/assets/|src/methods/notification/assets/|icons/)')


def tint(rgb):
    """rgb: float array (...,3) in 0..1 -> same shape, recoloured."""
    r, g, b = rgb[..., 0], rgb[..., 1], rgb[..., 2]
    mx, mn = rgb.max(-1), rgb.min(-1)
    l = (mx + mn) / 2
    d = mx - mn
    s = np.where(d == 0, 0, d / (1 - np.abs(2 * l - 1) + 1e-9))
    h = np.zeros_like(l)
    nz = d > 0
    rc = nz & (mx == r); gc = nz & (mx == g) & ~rc; bc = nz & ~rc & ~gc
    h[rc] = (((g - b)[rc] / d[rc]) % 6) / 6
    h[gc] = (((b - r)[gc] / d[gc]) + 2) / 6
    h[bc] = (((r - g)[bc] / d[bc]) + 4) / 6
    neutral = (s < 0.18) & (l < 0.40) & (l > 0.004)
    accent = (h >= 0.46) & (h <= 0.80) & (s >= 0.25)
    h2 = np.where(neutral, NAVY_H, np.where(accent, ACC_H, h))
    s2 = np.where(neutral, 0.42, s)
    ch = (1 - np.abs(2 * l - 1)) * s2
    x = ch * (1 - np.abs((h2 * 6) % 2 - 1))
    m = l - ch / 2
    hs = (h2 * 6).astype(int) % 6
    z = np.zeros_like(l)
    tab = [(ch, x, z), (x, ch, z), (z, ch, x), (z, x, ch), (x, z, ch), (ch, z, x)]
    out = np.zeros_like(rgb)
    for k, (a, bb, c) in enumerate(tab):
        sel = hs == k
        out[..., 0][sel] = (a + m)[sel]; out[..., 1][sel] = (bb + m)[sel]; out[..., 2][sel] = (c + m)[sel]
    changed = neutral | accent
    return np.where(changed[..., None], out, rgb)


def tint_image(im):
    im = im.convert("RGBA")
    a = np.asarray(im).astype(np.float32) / 255.0
    a[..., :3] = np.clip(tint(a[..., :3]), 0, 1)
    return Image.fromarray((a * 255 + 0.5).astype(np.uint8), "RGBA")


def astc_decode(astcenc, payload, w, h, tmp):
    f, o = os.path.join(tmp, "i.astc"), os.path.join(tmp, "i.png")
    with open(f, "wb") as fh:
        fh.write(b"\x13\xab\xa1\x5c" + bytes([4, 4, 1]) + w.to_bytes(3, "little") + h.to_bytes(3, "little") + (1).to_bytes(3, "little") + payload)
    subprocess.run([astcenc, "-ds", f, o], check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    return Image.open(o).convert("RGBA")


def astc_encode(astcenc, im, tmp):
    p, o = os.path.join(tmp, "o.png"), os.path.join(tmp, "o.astc")
    im.save(p)
    subprocess.run([astcenc, "-cs", p, o, "4x4", "-medium"], check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    return open(o, "rb").read()[16:]


def retint_ktx(astcenc, data, tmp):
    f = struct.unpack("<12s13I", data[:64])
    if f[0] != KTX_ID or f[1] != 0x04030201 or f[5] != GL_ASTC_4x4_SRGB or f[11] != 1 or f[10] > 1:
        return None
    w, h, mips, kv = f[7], f[8], max(1, f[12]), f[13]
    out = bytearray(data[:64 + kv])
    pos = 64 + kv
    for i in range(mips):
        size = struct.unpack("<I", data[pos:pos + 4])[0]
        payload = data[pos + 4:pos + 4 + size]
        mw, mh = max(1, w >> i), max(1, h >> i)
        assert size == ((mw + 3) // 4) * ((mh + 3) // 4) * 16, "unexpected mip size"
        new = astc_encode(astcenc, tint_image(astc_decode(astcenc, payload, mw, mh, tmp)), tmp)
        assert len(new) == size
        out += struct.pack("<I", size) + new
        pos += 4 + size
        pad = (-size) % 4
        out += data[pos:pos + pad]; pos += pad
    assert pos == len(data), "trailing data in ktx"
    return bytes(out)


def main():
    apk, outdir = sys.argv[1], sys.argv[2]
    astcenc = sys.argv[sys.argv.index("--astcenc") + 1] if "--astcenc" in sys.argv else os.path.expanduser("~/pacific-env/bin/astcenc")
    z = zipfile.ZipFile(apk)
    cache, changed, skipped = {}, 0, 0
    with tempfile.TemporaryDirectory() as tmp:
        for n in z.namelist():
            base = re.sub(r'^assets/oculus-apps-native/VrShell/Home/', 'assets/', n)   # the apk carries every asset twice
            data = None
            if n.endswith(".ktx") and KTX_OK.match(base) and not KTX_SKIP.search(base) and os.path.basename(base) not in ("environment_oculus_bubbles_2560x1440.ktx",):
                raw = z.read(n); key = hashlib.sha1(raw).hexdigest()
                if key not in cache: cache[key] = retint_ktx(astcenc, raw, tmp)
                data = cache[key]
            elif n.endswith(".png") and PNG_OK.match(base) and not KTX_SKIP.search(base) and z.getinfo(n).file_size < 200000:
                try:
                    buf = io.BytesIO(); tint_image(Image.open(io.BytesIO(z.read(n)))).save(buf, "PNG"); data = buf.getvalue()
                except Exception:
                    data = None
            if data is None: skipped += 1; continue
            p = os.path.join(outdir, n); os.makedirs(os.path.dirname(p), exist_ok=True)
            open(p, "wb").write(data); changed += 1
    print(f"retinted files: {changed}  (ktx unique: {sum(1 for v in cache.values() if v)}), left alone: {skipped}")


main()
