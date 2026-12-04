#!/usr/bin/env python3
"""Generates the launcher icons of the PacificLifeROM apps. Original artwork drawn in code: a rounded tile with a blue->cyan
gradient and a warm sunset glow (the palette of the project logo), plus one white glyph per app. No external asset.

Output: android/<module>/src/main/res/mipmap-{mdpi..xxxhdpi}/ic_launcher.png and docs/assets/icons/<module>.png (512).
(API 25 has no adaptive icons, so the shape is baked into the bitmap.)"""
import math, os
from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
S = 1024            # master size
W = 78              # glyph stroke at 1024


def gradient_tile():
    img = Image.new("RGBA", (S, S))
    px = img.load()
    c0, c1 = (24, 78, 245), (44, 212, 255)           # bottom-left -> top-right
    for y in range(S):
        for x in range(S):
            t = ((x / S) + (1 - y / S)) / 2
            px[x, y] = tuple(int(c0[i] + (c1[i] - c0[i]) * t) for i in range(3)) + (255,)
    # warm sunset glow bottom-right
    glow = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    g = ImageDraw.Draw(glow)
    for r in range(760, 0, -8):
        a = int(175 * (1 - r / 760) ** 2)
        g.ellipse((S - 110 - r, S - 60 - r, S - 110 + r, S - 60 + r), fill=(255, 150, 60, a))
    img = Image.alpha_composite(img, glow)
    # soft top highlight
    hi = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    h = ImageDraw.Draw(hi)
    for y in range(S // 2):
        h.line([(0, y), (S, y)], fill=(255, 255, 255, int(46 * (1 - y / (S / 2)))))
    img = Image.alpha_composite(img, hi)
    mask = Image.new("L", (S, S), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, S - 1, S - 1), radius=int(S * 0.23), fill=255)
    img.putalpha(mask)
    return img


def stroke(d, pts, w=W, fill=(255, 255, 255, 255)):
    for a, b in zip(pts, pts[1:]):
        d.line([a, b], fill=fill, width=w)
    for p in pts:
        d.ellipse((p[0] - w / 2, p[1] - w / 2, p[0] + w / 2, p[1] + w / 2), fill=fill)


def arc_pts(cx, cy, r, a0, a1, n=48):
    return [(cx + r * math.cos(math.radians(a0 + (a1 - a0) * i / n)), cy + r * math.sin(math.radians(a0 + (a1 - a0) * i / n))) for i in range(n + 1)]


ORANGE = (255, 170, 70, 255)


def glyph_performance(d):                       # gauge
    stroke(d, arc_pts(512, 600, 270, 160, 380), W)
    for a in (180, 235, 270, 305, 360):          # ticks
        x0, y0 = 512 + 205 * math.cos(math.radians(a)), 600 + 205 * math.sin(math.radians(a))
        x1, y1 = 512 + 150 * math.cos(math.radians(a)), 600 + 150 * math.sin(math.radians(a))
        stroke(d, [(x0, y0), (x1, y1)], 34)
    stroke(d, [(512, 600), (650, 440)], 60, ORANGE)  # needle
    d.ellipse((512 - 56, 600 - 56, 512 + 56, 600 + 56), fill=(255, 255, 255, 255))


def glyph_parcel(d):                             # package with a download arrow
    cx, cy = 512, 540
    hexa = [(cx, 210), (cx + 235, 345), (cx + 235, 625), (cx, 760), (cx - 235, 625), (cx - 235, 345), (cx, 210)]
    stroke(d, hexa, W)
    stroke(d, [(cx - 235, 345), (cx, 480), (cx + 235, 345)], 56)
    stroke(d, [(cx, 480), (cx, 760)], 56)
    stroke(d, [(cx, 800), (cx, 880)], 60, ORANGE)
    stroke(d, [(cx - 60, 830), (cx, 890), (cx + 60, 830)], 60, ORANGE)


def glyph_windows(d):                            # window grid
    for i, (x, y) in enumerate(((190, 250), (540, 250), (190, 600), (540, 600))):
        fill = ORANGE if i == 3 else (255, 255, 255, 255)
        d.rounded_rectangle((x, y, x + 294, y + 174 + (60 if i < 2 else 0)), radius=42, fill=fill)
        d.rounded_rectangle((x + 24, y + 24, x + 120, y + 52), radius=14, fill=(20, 60, 160, 150))


def glyph_code(d):                               # </>
    stroke(d, [(330, 330), (170, 512), (330, 694)], W)
    stroke(d, [(694, 330), (854, 512), (694, 694)], W)
    stroke(d, [(575, 270), (449, 754)], 60, ORANGE)


def glyph_flask(d):                              # experiment
    stroke(d, [(400, 210), (400, 440), (210, 790), (814, 790), (624, 440), (624, 210)], W)
    stroke(d, [(350, 210), (674, 210)], W)
    d.polygon([(300, 640), (724, 640), (790, 770), (234, 770)], fill=ORANGE)
    for (x, y, r) in ((470, 560, 30), (560, 500, 22), (600, 580, 18)):
        d.ellipse((x - r, y - r, x + r, y + r), outline=(255, 255, 255, 255), width=16)


def glyph_folder(d):                             # folder with a magnifier-free clean tab
    stroke(d, [(170, 330), (170, 800), (854, 800), (854, 400), (480, 400), (420, 300), (170, 300), (170, 330)], W)
    stroke(d, [(170, 520), (854, 520)], 56, ORANGE)


def glyph_globe(d):                              # 360 sphere with a floating panel
    d.ellipse((190, 190, 834, 834), outline=(255, 255, 255, 255), width=W)
    stroke(d, arc_pts(512, 512, 322, 200, 340), 56)
    d.rounded_rectangle((330, 400, 694, 624), radius=40, fill=ORANGE)


ICONS = {
    "pacific-host360": glyph_globe,
    "pacific-files": glyph_folder,
    "pacific-performance": glyph_performance,
    "pacific-sideload": glyph_parcel,
    "pacific-desktop-host": glyph_windows,
    "pacific-sdk-sample": glyph_code,
    "pacific-desktop-lab": glyph_flask,
}
DENS = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}


def build(name, fn):
    tile = gradient_tile()
    glyph = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    fn(ImageDraw.Draw(glyph))
    shadow = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    shadow.paste((10, 25, 90, 120), (0, 14), glyph.split()[3])      # soft drop shadow under the glyph
    shadow = shadow.filter(ImageFilter.GaussianBlur(16))
    out = Image.alpha_composite(Image.alpha_composite(tile, shadow), glyph)
    # keep the rounded silhouette
    a = tile.split()[3]
    out.putalpha(Image.composite(out.split()[3], Image.new("L", (S, S), 0), a))
    return out


os.makedirs(os.path.join(ROOT, "docs", "assets", "icons"), exist_ok=True)
for name, fn in ICONS.items():
    big = build(name, fn)
    big.resize((512, 512), Image.LANCZOS).save(os.path.join(ROOT, "docs", "assets", "icons", name + ".png"))
    for d, px in DENS.items():
        out = os.path.join(ROOT, "android", name, "src", "main", "res", "mipmap-" + d)
        os.makedirs(out, exist_ok=True)
        big.resize((px, px), Image.LANCZOS).save(os.path.join(out, "ic_launcher.png"))
    print("icon:", name)

# contact sheet for a quick look
sheet = Image.new("RGBA", (5 * 300, 340), (14, 18, 36, 255))
for i, name in enumerate(ICONS):
    sheet.paste(Image.open(os.path.join(ROOT, "docs", "assets", "icons", name + ".png")).resize((256, 256), Image.LANCZOS), (i * 300 + 22, 40), Image.open(os.path.join(ROOT, "docs", "assets", "icons", name + ".png")).resize((256, 256), Image.LANCZOS))
sheet.save(os.path.join(ROOT, "work", "icons_sheet.png")) if os.path.isdir(os.path.join(ROOT, "work")) else None
print("done")
