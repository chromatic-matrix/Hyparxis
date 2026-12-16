#!/usr/bin/env python3
"""Exercise pictures for the daily-practice programme, cut from printed photographs in public-domain books in the owner's library.

Only these operations touch a plate: crop (a box as fractions of the pdf page), deskew (none needed so far), scale (longest side 1200) and levels. Nothing is drawn, redrawn or retouched.
Source: J. P. Muller, My System: 15 Minutes' Work a Day for Health's Sake (London: Ewart, Seymour & Co., 1912), Internet Archive scan b28130121, fetched into
LIB/public_domain_archive/b28130121/. A spec whose PDF is missing is skipped with a note; the run still succeeds.

Usage: python3 -I tools/gen_practice_images.py <outdir>
Writes <outdir>/practice_img/<archive_id>_<n>.webp (longest side 1200, quality 85) and <outdir>/practice_img/manifest.json:
a list of {"archive_id", "page", "file", "caption", "source"}; "page" is the page field, exactly as written, of the practice record it illustrates
(the practices of ARCHIVE-BOOK-PDG-0010). Deterministic: same inputs, same bytes."""
import json, os, sys
import fitz  # PyMuPDF
from PIL import Image

LIB = '/home/claude/lib'
AID = 'ARCHIVE-BOOK-PDG-0010'
MULLER = 'public_domain_archive/b28130121/b28130121.pdf'  # Muller, My System, London: Ewart, Seymour 1912 (Wellcome Library scan, Internet Archive b28130121)
SOURCE = 'J. P. Muller, My System: 15 Minutes\' Work a Day for Health\'s Sake (London: Ewart, Seymour & Co., 1912), Internet Archive scan b28130121, photograph on pdf p. %d, cropped and scaled only'
LONG, QUALITY, DPI = 1200, 85, 300
LEVELS = None   # [black, white] grey points, or None for none (the scan is used as printed)

# archive_id, page (the practice record's page field, exactly), pdf (relative to LIB), pdf_page (of the photograph), box [x0, y0, x1, y1] as fractions of the pdf page, caption
SPECS = [
    dict(archive_id=AID, page='scan b28130121 pdf p. 64', pdf=MULLER, pdf_page=65, box=[0.025, 0.043, 0.964, 0.992], caption='Exercise No. 1: circling the trunk from the hips (Figs. a to d)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 66', pdf=MULLER, pdf_page=67, box=[0.037, 0.053, 0.943, 0.994], caption='Respiratory exercise with "hip-hold": positions for exhaling, inhaling, and the deep knee-bending (Figs. a to c)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 66', pdf=MULLER, pdf_page=69, box=[0.034, 0.036, 0.943, 0.994], caption='Respiratory exercise with raised arms: exhaling, inhaling, deep knee-bending with clenched hands (Figs. d to f)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 70', pdf=MULLER, pdf_page=71, box=[0.006, 0.024, 0.964, 0.995], caption='Exercise No. 2: alternate forward and backward swinging of the outstretched leg (Figs. a to d)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 72', pdf=MULLER, pdf_page=73, box=[0.009, 0.007, 0.949, 0.995], caption='Exercise No. 3: raising the trunk from a recumbent position, degrees from medium to severest (Figs. a to f)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 74', pdf=MULLER, pdf_page=75, box=[0.006, 0.047, 0.952, 0.981], caption='Exercise No. 4: trunk twisting, "ready" position, side-bending and the twist to the right (Figs. a to d)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 76', pdf=MULLER, pdf_page=77, box=[0.022, 0.028, 0.955, 0.995], caption='Exercise No. 5: arm circles in the lunge position, left foot and right foot forward (Figs. a to f)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 78', pdf=MULLER, pdf_page=79, box=[0.069, 0.034, 0.995, 0.995], caption='Exercise No. 6: circling of the legs, lying down (Figs. a to e)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 80', pdf=MULLER, pdf_page=81, box=[0.097, 0.036, 0.986, 0.995], caption='Exercise No. 7: leaning over alternate legs with the trunk twisted (Figs. a to f)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 82', pdf=MULLER, pdf_page=83, box=[0.118, 0.013, 0.912, 0.995], caption='Exercise No. 8: bending and straightening the arms face down, easy degree to severest (Figs. a to f)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 86', pdf=MULLER, pdf_page=87, box=[0.034, 0.028, 0.98, 0.977], caption='Exercise No. 9: rubbing of the feet, the top of the back, and round the neck (Figs. a to d)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 88', pdf=MULLER, pdf_page=89, box=[0.028, 0.0, 0.965, 0.995], caption='Exercise No. 10: rubbing of the arms, shoulders, and from the shoulder-blades under the armpits (Figs. a to f)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 90', pdf=MULLER, pdf_page=91, box=[0.028, 0.011, 0.968, 0.995], caption='Exercise No. 11: trunk bending with rubbing of breast, stomach, back and legs (Figs. a to f)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 92', pdf=MULLER, pdf_page=93, box=[0.04, 0.004, 0.986, 0.995], caption='Exercise No. 12: trunk leaning to alternate sides with rubbing of thigh, hip and stomach (Figs. a to f)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 94', pdf=MULLER, pdf_page=95, box=[0.037, 0.0, 0.99, 0.995], caption='Exercise No. 13: trunk twisting with arm swing, downward pressure and rubbing of the back (Figs. a to f)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 96', pdf=MULLER, pdf_page=97, box=[0.05, 0.023, 0.995, 0.995], caption='Exercise No. 14: alternate raising of the legs sideways with rubbing of the sides and thighs (Figs. a to f)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 98', pdf=MULLER, pdf_page=99, box=[0.044, 0.0, 0.993, 0.995], caption='Exercise No. 15: raising of each knee with rubbing of the legs, front and back of the body (Figs. a to f)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 100', pdf=MULLER, pdf_page=101, box=[0.033, 0.0, 0.995, 0.995], caption='Exercise No. 16: flinging of the trunk to the sides, each hand rubbing its own side (Figs. a to c)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 102', pdf=MULLER, pdf_page=103, box=[0.033, 0.0, 0.961, 0.995], caption='Exercise No. 17: flinging twist of the trunk with rubbing across the breast (Figs. a to c)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 104', pdf=MULLER, pdf_page=105, box=[0.012, 0.038, 0.986, 0.995], caption='Exercise No. 18: flinging of the trunk backwards and forwards, rubbing breast and loins (Figs. a to d)'),
    dict(archive_id=AID, page='scan b28130121 pdf p. 117', pdf=MULLER, pdf_page=119, box=[0.04, 0.056, 0.983, 0.992], caption='Neck exercises Nos. 1 to 3: resisted bending and turning of the head (Figs. a to b and plates)'),
]

def main(out):
    d = os.path.join(out, 'practice_img'); os.makedirs(d, exist_ok=True)
    for f in os.listdir(d):
        if f.endswith('.webp') or f == 'manifest.json': os.remove(os.path.join(d, f))
    man, n, docs = [], {}, {}
    for s in SPECS:
        path = os.path.join(LIB, s['pdf'])
        if not os.path.exists(path):
            print('skip (missing pdf):', s['pdf'], s['caption'][:40]); continue
        doc = docs.get(path) or docs.setdefault(path, fitz.open(path))
        page = doc[s['pdf_page'] - 1]
        r = page.rect; b = s['box']
        clip = fitz.Rect(r.x0 + b[0] * r.width, r.y0 + b[1] * r.height, r.x0 + b[2] * r.width, r.y0 + b[3] * r.height)
        pm = page.get_pixmap(dpi=DPI, clip=clip, alpha=False)
        im = Image.frombytes('RGB', (pm.width, pm.height), pm.samples)
        if LEVELS:
            lo, hi = LEVELS; im = im.point(lambda v: 0 if v <= lo else 255 if v >= hi else int((v - lo) * 255 / (hi - lo)))
        k = im.size; sc = LONG / max(k)
        if sc < 1: im = im.resize((max(1, round(k[0] * sc)), max(1, round(k[1] * sc))), Image.LANCZOS)
        n[s['archive_id']] = n.get(s['archive_id'], 0) + 1
        name = '%s_%d.webp' % (s['archive_id'], n[s['archive_id']])
        im.save(os.path.join(d, name), 'WEBP', quality=QUALITY, method=6)
        man.append({'archive_id': s['archive_id'], 'page': s['page'], 'file': name, 'caption': s['caption'], 'source': SOURCE % s['pdf_page']})
    with open(os.path.join(d, 'manifest.json'), 'w', encoding='utf-8') as f: json.dump(man, f, ensure_ascii=False, indent=1)
    print('practice_img: %d pictures written to %s' % (len(man), d))

if __name__ == '__main__':
    if len(sys.argv) != 2: sys.exit('usage: python3 -I tools/gen_practice_images.py <outdir>')
    main(sys.argv[1])
