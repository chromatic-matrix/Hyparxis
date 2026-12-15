"""Dee's Enochian alphabet as he drew it: the 21-row table (glyph - name - Latin letter) in Sloane MS 3188, fol. 64v,
as reproduced in Peterson's Mysteriorum Libri Quinque (owner's PDF, ENO-0022 group; pdf p. 296). Manuscript 1583: public domain.
Each glyph is cut from its row up to the gap before the dash (checked visually against the table, 2026-11-23).
Sound notes are Dee's own words from the same page (verbatim). 'later' = values in later usage, not in this table.
Usage: extract_enochian.py <mysteriorum.pdf> <out_assets_dir>"""
import sys, os, io, json
import numpy as np, pymupdf
from PIL import Image
pdf, out = sys.argv[1:3]
ROWS = [('Pa','b','',''),('Veh','c','','K'),('Ged','g','',''),('Gal','d','',''),('Or','f','the voyce seemed Orh.','Orth'),('Un','a','und.',''),
        ('Graph','e','The sownd as Grakpha, in the throte.',''),('Tal','m','in sownd stall or xtall.',''),('Gon','i','','Y, J; Dee\'s decipherment row writes i with y beneath'),
        ('Na','h','but in sownd Nach as it were in the nose.',''),('Ur','l','in sownd our or ourh.',''),('Mals','p','in sownd machls.',''),('Ger','q','in sownd gierh.',''),
        ('Drux','n','in sownd drovx.',''),('Pal','x','the p being sownded remissly.',''),('Med','o','',''),('Don','r','',''),('Ceph','z','sownded like Keph',''),
        ('Van','u','','V, W'),('Fam','s','',''),('Gisg','t','','')]
d = pymupdf.open(pdf); x = d[295].get_image_info(xrefs=True)[0]
im = Image.open(io.BytesIO(pymupdf.Pixmap(d, x['xref']).tobytes('png'))).convert('L')
assert im.size == (207, 560), im.size
a = np.array(im) < 140
p = a[:, :30].sum(1) > 0; runs = []; s = None
for y, v in enumerate(p):
    if v and s is None: s = y
    if not v and s is not None: runs.append((s, y)); s = None
assert len(runs) == 21, runs
os.makedirs(f'{out}/enochian', exist_ok=True); rec = []
for k, (y0, y1) in enumerate(runs):
    Y0, Y1 = max(0, y0 - 3), min(im.height, y1 + 3); sub = a[Y0:Y1, :60]
    h = [(np.nonzero(sub[:, c])[0][-1] - np.nonzero(sub[:, c])[0][0] + 1) if sub[:, c].any() else 0 for c in range(60)]
    s = next(c for c in range(60) if h[c]); last = s; gap = 0
    for c in range(s, 60):                                    # glyph ends at the last solid column before a 4-column gap (the dash follows)
        if h[c] == 0: gap += 1
        else:
            if gap >= 4: break
            gap = 0
            if h[c] >= 3: last = c
    g = im.crop((max(0, s - 2), Y0, last + 3, Y1)); g = g.resize((g.width * 4, g.height * 4), Image.LANCZOS)
    name, lat, sound, later = ROWS[k]
    g.save(f'{out}/enochian/{name.lower()}.webp', 'WEBP', quality=92)
    rec.append({'name': name, 'latin': lat, 'sound': sound, 'later': later, 'file': f'enochian/{name.lower()}.webp', 'row': k + 1})
json.dump({'source': "John Dee, Sloane MS 3188, fol. 64v (1583), the alphabet table in Dee's hand, as reproduced in Peterson, Mysteriorum Libri Quinque, pdf p. 296. "
                     "Order as in Dee's table. Sound notes are Dee's own words. The source image is small (207 x 560 px), so the glyphs are enlarged and soft.",
           'letters': rec}, open(f'{out}/enochian/alphabet.json', 'w'), ensure_ascii=False, indent=1)
print(len(rec), 'Enochian letters')
