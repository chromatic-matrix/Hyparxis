"""Cuts the Heptacle and the seven night seals of Wellcome MS 4669 (owner's copy, GDQ-0008 pp. 36, 41-47) into pictured metal. Seals: the manuscript's own ink. Heptacle: drawn from its names.
Usage: seals1796.py <blank disc png> <dir with the book's jpegs> <out dir>"""
import sys, cv2, glob, math, os, numpy as np
from PIL import Image, ImageDraw, ImageFont
blank, src, out = sys.argv[1:4]; os.makedirs(out, exist_ok=True); B = cv2.imread(blank); CX, CY, R = 780, 812, 440; S = 2 * R
g0 = B.astype(np.float32)
def metal(tint, k=1., sat=0.):
    l = cv2.cvtColor(B, cv2.COLOR_BGR2GRAY).astype(np.float32)[..., None] / 255; return np.clip((l ** k) * np.array(tint[::-1], np.float32) * 1.28, 0, 255).astype(np.uint8)
M = dict(Saturn=lambda: metal((112, 116, 124), 1.25), Jupiter=lambda: metal((206, 208, 204), 1.05), Mars=lambda: metal((138, 122, 116), 1.35), Sun=lambda: B.copy(), Venus=lambda: metal((224, 132, 88), 1.15), Mercury=lambda: metal((214, 196, 140), 1.05), Moon=lambda: metal((232, 236, 242), .98))
def cut(im, m):
    y, x = CY - R, CX - R; roi = im[y:y + S, x:x + S].astype(np.float32); m = m.astype(np.float32); dep = cv2.GaussianBlur(m, (0, 0), 1.4) * .6 + cv2.GaussianBlur(m, (0, 0), 3.5) * .4
    l = np.clip((cv2.Sobel(dep, cv2.CV_32F, 1, 0) + cv2.Sobel(dep, cv2.CV_32F, 0, 1)) * 1.5, -1, 1)[..., None]; o = roi * (1 - .68 * m[..., None]) - np.clip(l, 0, 1) * roi * .4 + np.clip(-l, 0, 1) * (255 - roi) * .6
    im[y:y + S, x:x + S] = np.clip(o, 0, 255).astype(np.uint8); return im
C0 = {36: (285, 263, 236), 37: (281, 282, 256), 38: (283, 248, 213), 39: (284, 276, 249), 40: (287, 256, 231), 41: (284, 281, 254), 42: (295, 266, 236)}   # outer ring of each drawing, read by eye, then fitted
def ink(n):
    """The pen strokes, evened out; both rings are drawn again as true circles where the scan has them."""
    a = cv2.imread(glob.glob(f'{src}/**/{n:05d}.jpeg', recursive=True)[0], 0); k = 4; a = cv2.resize(a, None, fx=k, fy=k, interpolation=cv2.INTER_CUBIC); v = 255 - cv2.GaussianBlur(a, (0, 0), 2.2).astype(np.float32); v -= np.percentile(v, 50); v = np.clip(v, 0, None)
    A = np.linspace(0, 2 * np.pi, 720, endpoint=False)
    def score(x, y, r): return float(np.minimum(v[np.clip((y * k + r * k * np.sin(A)).astype(int), 0, v.shape[0] - 1), np.clip((x * k + r * k * np.cos(A)).astype(int), 0, v.shape[1] - 1)], 60).mean())
    x, y, r = C0[n]
    for st, w in ((2, 10), (1, 3), (.25, 1)):
        q = np.arange(-w, w + .01, st); _, x, y, r = max((score(x + i, y + j, r + l), x + i, y + j, r + l) for i in q for j in q for l in q)
    r2 = max(np.arange(r * .55, r * .92, .25), key=lambda t: score(x, y, t)); print(n, 'rings', round(r, 1), round(r2, 1), 'ink on them', round(score(x, y, r)), round(score(x, y, r2)))
    z = (R - 14) / (r * k); T = np.float32([[z, 0, R - x * k * z], [0, z, R - y * k * z]]); o = cv2.warpAffine(v, T, (S, S), flags=cv2.INTER_AREA); hi = np.percentile(o[o > 20], 85) if (o > 20).any() else 60; o = np.clip((o / hi - .16) * 2.6, 0, 1)
    o = cv2.morphologyEx(o, cv2.MORPH_CLOSE, cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (3, 3))); yy, xx = np.mgrid[:S, :S]; dist = np.sqrt((xx - R) ** 2 + (yy - R) ** 2); ri = r2 / r * (R - 14)
    for q in (R - 14, ri): o[np.abs(dist - q) < 15] = 0
    o[dist > R - 14] = 0; u, c, st, _ = cv2.connectedComponentsWithStats((o > .2).astype(np.uint8), connectivity=8)
    for i in range(1, u):
        if st[i, 4] < 40: o[c == i] = 0
    m = Image.new('L', (S * 2, S * 2), 0); d = ImageDraw.Draw(m); [d.ellipse([2 * (R - q), 2 * (R - q), 2 * (R + q), 2 * (R + q)], outline=255, width=13) for q in (R - 14, ri)]
    return np.maximum(o, np.array(m.resize((S, S), Image.LANCZOS)).astype(np.float32) / 255)
SE = dict(Saturn=('Uriel', 36), Jupiter=('Salatiel', 37), Mars=('Michael', 38), Sun=('Raphael', 39), Venus=('Anatiel', 40), Mercury=('Adoniel', 41), Moon=('Gabriel', 42))
for p, (a, n) in SE.items(): cv2.imwrite(f'{out}/NIGHT_{p}_{a}.webp', cut(M[p](), ink(n)), [cv2.IMWRITE_WEBP_QUALITY, 92])
SEQ = [('Elohim Gibor', 'Samael'), ('Eloha Vaudaoth', 'Michael'), ('Jehovah Sabaoth', 'Anael'), ('Elohim Sabaoth', 'Raphael'), ('Sadaï', 'Gabriel'), ('Elohim', 'Cassiel'), ('El', 'Sachiel')]
def heptacle(top=0, k=2):
    Z = S * k; m = Image.new('L', (Z, Z), 0); d = ImageDraw.Draw(m); c = Z / 2; r = c * .97; f = lambda s: ImageFont.truetype('/usr/share/fonts/truetype/google-fonts/ofl/cardo/Cardo-Regular.ttf', int(s * k)); P = [(c + r * math.sin(i * 2 * math.pi / 7), c - r * math.cos(i * 2 * math.pi / 7)) for i in range(7)]; lw = 5 * k
    d.ellipse([c - r, c - r, c + r, c + r], outline=255, width=lw)
    for i in range(7): d.line([P[i], P[(i + 2) % 7]], fill=255, width=lw)
    ap = r * math.cos(2 * math.pi / 7); hb = ap - 50 * k; q = hb / math.cos(math.pi / 7); H = [(c + q * math.sin((i + .5) * 2 * math.pi / 7), c - q * math.cos((i + .5) * 2 * math.pi / 7)) for i in range(7)]; d.polygon(H, outline=255, width=lw)
    for i in range(7):   # each side of the star between two chords faces a point; the name of God outside the side, the angel inside
        gn, an = SEQ[(i + top) % 7]; L = Image.new('L', (Z, Z), 0); e = ImageDraw.Draw(L); e.text((c, c - ap + 26 * k), an, font=f(38), fill=255, anchor='mm'); w = gn.split()
        for j, t in enumerate(w): e.text((c, c - ap - (26 + 34 * (len(w) - 1 - j)) * k), t, font=f(33), fill=255, anchor='mm')
        m = Image.fromarray(np.maximum(np.array(m), np.array(L.rotate(-i * 360 / 7, resample=Image.BICUBIC))))
    return np.array(m.resize((S, S), Image.LANCZOS)).astype(np.float32) / 255
cv2.imwrite(f'{out}/HEPTACLE_as_drawn.webp', cut(B.copy(), heptacle()), [cv2.IMWRITE_WEBP_QUALITY, 92])
