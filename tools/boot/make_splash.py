#!/usr/bin/env python3
"""Builds the PacificLifeROM boot splash in the exact layout of Meta's stock
/system/etc/bootanim_splash_2560x1440.png: a 2560x1440 STEREO image, one logo per eye.

Measured on the stock file: eye centres at x=620 (left) and x=1940 (right), y=720, i.e. 20 px
inward from each half's centre (640 / 1920): a small convergence offset we keep for comfort.
The logo artwork is the user's own (docs/assets/logo.jpg). Its dark blue vignette is faded to pure
black with an elliptical mask so no rectangle edge shows on the black background.

usage: make_splash.py <logo.jpg> <out.png> [logo_width_per_eye]"""
import sys
from PIL import Image, ImageDraw, ImageFilter, ImageChops

W, H = 2560, 1440
logo_path, out_path = sys.argv[1], sys.argv[2]
logo_w = int(sys.argv[3]) if len(sys.argv) > 3 else 720   # px per eye (half is 1280 wide)

logo = Image.open(logo_path).convert("RGB")
lh = round(logo.height * logo_w / logo.width)
logo = logo.resize((logo_w, lh), Image.LANCZOS)

# Elliptical feather: opaque in the middle, fading to 0 at the borders.
mask = Image.new("L", (logo_w, lh), 0)
d = ImageDraw.Draw(mask)
mx, my = int(logo_w * 0.07), int(lh * 0.09)
d.ellipse((mx, my, logo_w - mx, lh - my), fill=255)
mask = mask.filter(ImageFilter.GaussianBlur(radius=logo_w * 0.04))

canvas = Image.new("RGB", (W, H), (0, 0, 0))
for cx in (620, 1940):
    canvas.paste(logo, (cx - logo_w // 2, 720 - lh // 2), mask)

# The boot service shows this PNG rotated 180 degrees on the user's Go (reported: the logo appeared upside down; the
# stock image is symmetric, so its orientation never revealed it). Ship it pre-rotated so it is seen upright.
# Both halves carry the same picture, so rotating the whole canvas does not swap anything between the eyes.
rot = int(sys.argv[4]) if len(sys.argv) > 4 else 0
if rot not in (0, 180):
    sys.exit("rotation must be 0 or 180")
if rot == 180:
    canvas = canvas.rotate(180)
canvas.save(out_path, optimize=True)
print(f"wrote {out_path}  {W}x{H}  logo {logo_w}x{lh} per eye at x=620/1940,y=720  rotation={rot}")
