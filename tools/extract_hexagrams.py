"""Golden Dawn hexagram figures from the owner's Regardie, The Golden Dawn (7th ed.), pdf pp. 504-512, rendered from the page
(the embedded images are masks). Planet plates on pdf 506 are split at blank bands; the label printed inside each band
(Invoking X / Banishing X) was checked by eye on the contact sheet. Lesser-ritual forms are matched to the caption printed
directly below each figure. In-copyright edition: private use only, not for redistribution.
Usage: extract_hexagrams.py <regardie.pdf> <out_dir>"""
import sys, os, json
import numpy as np, pymupdf
from PIL import Image
pdf, out = sys.argv[1:3]; os.makedirs(out, exist_ok=True)
d = pymupdf.open(pdf)
def render(p, rect, dpi=220):
    pix = d[p - 1].get_pixmap(dpi=dpi, clip=pymupdf.Rect(rect), colorspace=pymupdf.csGRAY)
    return Image.frombytes('L', [pix.width, pix.height], pix.samples)
def bands(im, min_gap=18):
    a = np.array(im) < 160; rows = a.any(1); out, s, gap = [], None, 0
    for y, v in enumerate(rows):
        if v:
            if s is None: s = y
            gap = 0; e = y
        elif s is not None:
            gap += 1
            if gap >= min_gap: out.append((s, e)); s = None
    if s is not None: out.append((s, e))
    return out
def save(im, name):
    a = np.array(im) < 160; ys, xs = np.nonzero(a)
    im = im.crop((max(0, xs.min() - 12), max(0, ys.min() - 12), min(im.width, xs.max() + 12), min(im.height, ys.max() + 12)))
    im.save(f'{out}/{name}.webp', 'WEBP', quality=90); return im.size
meta = {}
def put(key, im, p, cap):
    meta[key] = {'file': f'hexagrams/{key}.webp', 'pdf_page': p, 'caption': cap, 'size': save(im, key)}
info = lambda p: [x['bbox'] for x in d[p - 1].get_image_info()]
put('saturn', render(504, info(504)[0]), 504, 'Hexagrams of Saturn (invoking and banishing)')
PL = ['moon', 'mercury', 'jupiter', 'mars', 'venus']; k = 0
for bb in info(506):
    im = render(506, bb); bs = bands(im, 30)
    for (y0, y1) in bs:
        if y1 - y0 < 80: continue                       # stray marks
        put(PL[k], im.crop((0, max(0, y0 - 6), im.width, min(im.height, y1 + 6))), 506, f'Invoking and banishing hexagrams of {PL[k].title()}'); k += 1
assert k == 5, k
put('sun_invoking', render(508, info(508)[0]), 508, 'Invoking hexagrams of the Sun (six, one per planetary angle)')
put('sun_banishing', render(509, info(509)[0]), 509, 'Banishing hexagrams of the Sun')
caps = {}
for p in (511, 512):
    for b in d[p - 1].get_text('blocks'):
        if b[4].strip().startswith('Hexagram of '): caps[(p, b[1])] = b[4].strip().split()[-1].lower()
for p in (511, 512):
    for bb in info(p):
        el = next(v for (pp, y), v in sorted(caps.items(), key=lambda kv: kv[0][1]) if pp == p and y >= bb[3] - 2)   # caption directly below
        put(f'lesser_{el}', render(p, bb), p, f'Lesser ritual: hexagram of {el.title()} (form)')
assert {'lesser_fire', 'lesser_earth', 'lesser_air', 'lesser_water'} <= set(meta), meta.keys()
json.dump({'source': "Regardie, The Golden Dawn (7th ed., owner's PDF), pdf pp. 504-512. Private use only.", 'figures': meta}, open(f'{out}/hexagrams.json', 'w'), indent=1)
print(len(meta), 'hexagram figures')
