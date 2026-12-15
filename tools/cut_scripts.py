"""Cut Agrippa's script plates (III.29-30, Purdue tr., owner's copy) into single-letter images.
Plates: Theban (pdf p579), Celestial (p581), Malachim + Passage of the Rivers (p581-582). Labels per row are read from the plates as printed (left to right).
Usage: cut_scripts.py <pdf> <out_dir>  -> <out>/scripts/<script>/<letter>.webp + scripts.json + plates"""
import sys, os, io, json
import pymupdf, numpy as np
from PIL import Image
pdf, out = sys.argv[1], sys.argv[2]
d = pymupdf.open(pdf)
def img(page, w):
    for info in d[page - 1].get_image_info(xrefs=True):
        if info['width'] == w:
            pix = pymupdf.Pixmap(d, info['xref'])
            if pix.n - pix.alpha > 3: pix = pymupdf.Pixmap(pymupdf.csRGB, pix)
            return Image.open(io.BytesIO(pix.tobytes('png'))).convert('L')
    raise SystemExit(f'no image of width {w} on p{page}')
def bands(a, axis, gap):
    prof = (a < 128).sum(axis=axis) > 0; out = []; start = None; last = -10**9
    for i, v in enumerate(prof):
        if v:
            if start is None: start = i
            elif i - last > gap: out.append((start, last)); start = i
            last = i
    if start is not None: out.append((start, last))
    return out
def cols(a, n):
    for gap in range(3, 60):
        c = bands(a, 0, gap)
        if len(c) <= n: break
    while len(c) > n:  # merge closest pair
        k = min(range(len(c) - 1), key=lambda j: c[j + 1][0] - c[j][1]); c[k:k + 2] = [(c[k][0], c[k + 1][1])]
    return c
HEB = {'Aleph': 'א', 'Beth': 'ב', 'Gimel': 'ג', 'Daleth': 'ד', 'He': 'ה', 'Vau': 'ו', 'Zain': 'ז', 'Cheth': 'ח', 'Theth': 'ט', 'Iod': 'י', 'Caph': 'כ', 'Lamed': 'ל',
       'Mem': 'מ', 'Nun': 'נ', 'Samech': 'ס', 'Ain': 'ע', 'Peh': 'פ', 'Tzaddi': 'צ', 'Qoph': 'ק', 'Resh': 'ר', 'Shin': 'ש', 'Tau': 'ת'}
PLATES = {
 'theban': (579, 631, 'glyph-first', [['A','B','C','D','E','F','G','H','I','K','L','M'], ['N','O','P','Q','R','S','T','V','X','Y','Z','Ω']]),
 'celestial': (581, 742, 'label-first', [['Theth','Cheth','Zain','Vau','He','Daleth','Gimel','Beth','Aleph'], ['Tzaddi','Peh','Ain','Samech','Nun','Mem','Lamed','Caph','Iod'], ['Tau','Shin','Resh','Qoph']]),
 'malachim+passage': (581, 740, 'label-first', [['Zain','Vau','He','Daleth','Gimel','Beth','Aleph'], ['Nun','Mem','Lamed','Caph','Iod','Theth','Cheth'], ['Resh','Qoph','Tzaddi','Peh','Ain','Samech','Samech','Shin','Tau'],
                                               ['Cheth','Zain','Vau','He','Daleth','Gimel','Beth','Aleph'], ['Samech','Nun','Mem','Lamed','Caph','Iod','Theth'], ['Tau','Shin','Resh','Qoph','Tzaddi','Peh','Ain']])}
manifest = {'source': "Agrippa, Three Books of Occult Philosophy III.29-30, tr. Eric Purdue (2021); owner's copy, private use. Cut from the printed plates.", 'scripts': {}}
os.makedirs(f'{out}/scripts', exist_ok=True)
for name, (page, w, order, rows) in PLATES.items():
    im = img(page, w); a = np.array(im)
    Image.fromarray(a).save(f'{out}/scripts/plate_{name.replace("+", "_")}.webp', 'WEBP', quality=90)
    hb = [b for b in bands(a, 1, 4) if b[1] - b[0] >= 6]
    tall = [b for b in hb if b[1] - b[0] > 30]                       # glyph bands; label bands are short
    if name == 'malachim+passage': tall = [b for b in tall]           # the heading of the second script is short and ignored
    assert len(tall) == len(rows), (name, [(b, b[1] - b[0]) for b in hb])
    for r, (y0, y1) in enumerate(tall):
        band = a[y0:y1 + 1]; cs = cols(band, len(rows[r]))
        assert len(cs) == len(rows[r]), (name, r, len(cs))
        script = name if name != 'malachim+passage' else ('malachim' if r < 3 else 'passage')
        for (x0, x1), lab in zip(cs, rows[r]):
            crop = Image.fromarray(a[max(0, y0 - 6):y1 + 7, max(0, x0 - 6):x1 + 7])
            key = HEB.get(lab, lab); sd = f'{out}/scripts/{script}'; os.makedirs(sd, exist_ok=True)
            entry = manifest['scripts'].setdefault(script, {})
            safe = 'Omega' if lab == 'Ω' else lab
            fn = f'{safe}.webp' if key not in entry else f'{safe}_2.webp'
            crop.save(f'{sd}/{fn}', 'WEBP', quality=92)
            entry.setdefault(key, []).append(f'scripts/{script}/{fn}')
json.dump(manifest, open(f'{out}/scripts/scripts.json', 'w'), ensure_ascii=False, indent=1)
print({k: len(v) for k, v in manifest['scripts'].items()})
