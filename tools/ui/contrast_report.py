#!/usr/bin/env python3
"""Prints every text/background contrast pair of both themes with the same WCAG maths as pacific-ui's ContrastTest,
so a failing token can be fixed with a number in hand. Edit the TOKENS below to mirror Theme.java, or pass --java."""
import re, sys

def lum(c):
    def ch(v):
        s = v / 255.0
        return s / 12.92 if s <= 0.03928 else ((s + 0.055) / 1.055) ** 2.4
    return 0.2126 * ch((c >> 16) & 255) + 0.7152 * ch((c >> 8) & 255) + 0.0722 * ch(c & 255)

def blend(fg, bg):
    a = ((fg >> 24) & 255) / 255.0
    f = lambda sh: round(((fg >> sh) & 255) * a + ((bg >> sh) & 255) * (1 - a))
    return 0xFF000000 | (f(16) << 16) | (f(8) << 8) | f(0)

def ratio(fg, bg):
    a, b = lum(blend(fg, bg)), lum(bg)
    hi, lo = max(a, b), min(a, b)
    return (hi + 0.05) / (lo + 0.05)

src = open(sys.argv[1]).read()
themes = {}
for m in re.finditer(r'new Theme\("(\w+)",\s*(0x[0-9A-Fa-f]+), (0x[0-9A-Fa-f]+), (0x[0-9A-Fa-f]+), (0x[0-9A-Fa-f]+), (0x[0-9A-Fa-f]+), (0x[0-9A-Fa-f]+),\s*(0x[0-9A-Fa-f]+), (0x[0-9A-Fa-f]+), (0x[0-9A-Fa-f]+), (0x[0-9A-Fa-f]+), (0x[0-9A-Fa-f]+), (0x[0-9A-Fa-f]+)', src):
    n, *v = m.groups()
    k = "bgTop bgBottom cardFill cardStroke textPrimary textSecondary accent accent2 onAccent good warn bad".split()
    themes[n] = {a: int(b, 16) for a, b in zip(k, v)}
bad = 0
for n, t in themes.items():
    print(f"=== {n}")
    for bg_name in ("bgTop", "bgBottom"):
        bg = t[bg_name]; card = blend(t["cardFill"], bg)
        pairs = [("textPrimary/page", t["textPrimary"], bg), ("textSecondary/page", t["textSecondary"], bg),
                 ("textPrimary/card", t["textPrimary"], card), ("textSecondary/card", t["textSecondary"], card),
                 ("accent/card", t["accent"], card), ("accent2/card", t["accent2"], card), ("good/card", t["good"], card),
                 ("warn/card", t["warn"], card), ("bad/card", t["bad"], card)]
        for label, fg, b in pairs:
            r = ratio(fg, b); flag = "" if r >= 4.5 else "   <-- FAIL (<4.5)"; bad += bool(flag)
            print(f"  [{bg_name}] {label:20} {r:5.2f}{flag}")
    for fill in ("accent", "accent2", "good", "warn", "bad"):
        r = ratio(t["onAccent"], t[fill]); flag = "" if r >= 4.5 else "   <-- FAIL (<4.5)"; bad += bool(flag)
        print(f"  onAccent on {fill:8} {r:5.2f}{flag}")
print("FAILS:", bad)
