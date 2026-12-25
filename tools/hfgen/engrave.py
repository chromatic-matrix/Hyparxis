#!/usr/bin/env python3
"""Cuts the true figure into a bare plate made by the picture model: the letters come only from the app's checked records, never from the model.
Usage: engrave.py <plates dir> <out dir> <hebrew font> <numeral font>"""
import sys, os, json, cv2, numpy as np
from PIL import Image, ImageDraw, ImageFont
P, O, HF, NF = sys.argv[1:5]; os.makedirs(O, exist_ok=True)
def panel(im, round_=False):
    """The flat empty field round the middle: grown outward while its edge stays smooth."""
    g = cv2.GaussianBlur(cv2.cvtColor(im, cv2.COLOR_BGR2GRAY), (0, 0), 3); e = cv2.magnitude(cv2.Sobel(g, cv2.CV_32F, 1, 0), cv2.Sobel(g, cv2.CV_32F, 0, 1)); h, w = g.shape; l, t, r, b = w // 2 - 60, int(h * .47) - 60, w // 2 + 60, int(h * .47) + 60
    lim = max(9., float(np.percentile(e[t:b, l:r], 90)) * 3.2); go = [1, 1, 1, 1]
    while any(go):
        for i, s in enumerate((e[t:b, max(l - 6, 0):l], e[max(t - 6, 0):t, l:r], e[t:b, r:r + 6], e[b:b + 6, l:r])):
            if go[i]:
                if s.size == 0 or np.percentile(s, 88) > lim or [l, t, w - r, h - b][i] < 80: go[i] = 0
                elif i == 0: l -= 4
                elif i == 1: t -= 4
                elif i == 2: r += 4
                else: b += 4
    return l, t, r, b
def grid(rows, side, heb, ring=None):
    S = side * 2; m = Image.new('L', (S, S), 0); d = ImageDraw.Draw(m); n = len(rows); k = max(len(r) for r in rows); pad = int(S * .06); cw = (S - 2 * pad) / k; ch = (S - 2 * pad) / n; lw = max(3, S // 170)
    for i in range(k + 1): x = pad + i * cw; d.line([(x, pad), (x, S - pad)], fill=255, width=lw)
    for i in range(n + 1): y = pad + i * ch; d.line([(pad, y), (S - pad, y)], fill=255, width=lw)
    big = max(len(str(c)) for r in rows for c in r); fz = int(min(ch * .72, cw * (1.15 if heb else 1.35) / max(big, 1) * (1 if heb else 1))); f = ImageFont.truetype(HF if heb else NF, fz)
    for i, r in enumerate(rows):
        for j, c in enumerate(r):   # rows are given right to left for Hebrew, and the letters of a cell likewise
            col = k - 1 - j if heb else j; x = pad + (col + .5) * cw; y = pad + (i + .5) * ch; base = d.textbbox((0, 0), 'ה' if heb else '8', font=f); yy = y - (base[1] + base[3]) / 2
            if not heb: bb = d.textbbox((0, 0), str(c), font=f); d.text((x - (bb[0] + bb[2]) / 2, yy), str(c), font=f, fill=255); continue
            w = [d.textlength(q, font=f) for q in c]; X = x + sum(w) / 2   # each letter is set by itself, the first at the right, so no text engine can turn a word round
            for q, v in zip(c, w): X -= v; d.text((X, yy), q, font=f, fill=255)
    return np.array(m.resize((side, side), Image.LANCZOS)).astype(np.float32) / 255
def cut(im, mask, x, y):
    h, w = mask.shape; roi = im[y:y + h, x:x + w].astype(np.float32); dep = cv2.GaussianBlur(mask, (0, 0), 1.6) * .6 + cv2.GaussianBlur(mask, (0, 0), 4) * .4
    gx = cv2.Sobel(dep, cv2.CV_32F, 1, 0, ksize=3); gy = cv2.Sobel(dep, cv2.CV_32F, 0, 1, ksize=3); lit = np.clip((gx + gy) * 1.5, -1, 1)[..., None]   # light from the upper left falls on the far lower right wall of the cut
    lum = float(cv2.cvtColor(roi.astype(np.uint8), cv2.COLOR_BGR2GRAY).mean()) / 255
    out = roi * (1 - (.62 if lum > .3 else .5) * mask[..., None]); out = out - np.clip(lit, 0, 1) * roi * .45 + np.clip(-lit, 0, 1) * (255 - roi) * .55
    if lum < .3: out = out + mask[..., None] * np.array([70, 150, 200], np.float32) * .85   # dark plates: the cut is filled with gold, as inlay
    im[y:y + h, x:x + w] = np.clip(out, 0, 255).astype(np.uint8)
J = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'engravings.json')))
for e in J:
    f = f"{P}/{e['plate']}.webp"
    if not os.path.exists(f): print('no plate yet', e['id']); continue
    im = cv2.imread(f); l, t, r, b = e.get('box') or panel(im); s = int(min(r - l, b - t) * (e.get('scale', 1.05) if 'box' not in e else 1)); x = (l + r - s) // 2; y = (t + b - s) // 2
    cut(im, grid(e['rows'], s, e['heb']), x, y); cv2.imwrite(f"{O}/{e['id']}.webp", im, [cv2.IMWRITE_WEBP_QUALITY, 92]); print(e['id'], 'panel', (l, t, r, b))
