#!/usr/bin/env python3
"""Generates a SYNTHETIC 4096x2048 equirectangular test panorama (sky gradient, sun, ocean, longitude grid).
Only for validating the pipeline: it is not an environment to ship. usage: make_test_panorama.py <out.png>"""
import sys
from PIL import Image, ImageDraw

W, H = 4096, 2048
im = Image.new("RGB", (W, H))
d = ImageDraw.Draw(im)
for y in range(H):                      # vertical gradient: zenith (deep blue) -> horizon (warm) -> ocean
    t = y / (H / 2)
    if y < H // 2:
        c = (int(20 + 215 * t ** 2), int(40 + 140 * t ** 1.5), int(120 + 100 * t))
    else:
        u = (y - H // 2) / (H / 2)
        c = (int(30 + 10 * (1 - u)), int(90 - 50 * u), int(150 - 80 * u))
    d.line([(0, y), (W, y)], fill=c)
sx, sy = int(W * 0.25), int(H * 0.46)    # sun, with a glow
for r in range(260, 0, -10):
    a = 1 - r / 260
    d.ellipse((sx - r, sy - r, sx + r, sy + r), fill=(255, int(190 + 60 * a), int(90 + 120 * a)))
for lon in range(0, 360, 30):            # meridians every 30 degrees, labelled: orientation check
    x = int(lon / 360 * W)
    d.line([(x, 0), (x, H)], fill=(255, 255, 255), width=2)
    d.text((x + 8, H // 2 + 12), f"{lon}", fill=(255, 255, 255))
d.text((W // 2 - 120, 60), "PACIFICLIFEROM TEST PANORAMA", fill=(255, 255, 255))
im.save(sys.argv[1])
print("wrote", sys.argv[1])
