"""The seven Olympic spirits of the Arbatel (1575), characters + Turner's 1655 English text (both public domain).
Characters: cropped from the 1575 Latin facsimile pages in the owner's Peterson edition (PLM-0008); each crop sits directly under the
caption naming that spirit, and Peterson's facing English page repeats it under the English name (checked visually 2026-11-23).
Text: Robert Turner's 1655 translation, from the owner's Rowe edition (PLM-0041, pdf pp. 16-19), verbatim.
Cross-check against Rowe's 1999 redrawn characters (not extracted: modern drawings) recorded in 'variants'.
Usage: extract_olympic.py <peterson.pdf> <turner.pdf> <out_assets_dir> <out_json>"""
import sys, os, re, json
import pymupdf
from PIL import Image, ImageOps
pet, tur, out, js = sys.argv[1:5]
# name: (planet, provinces (Turner's list), Peterson pdf page, clip y0, y1 in pt, x 40-310)
O = {'Aratron': ('Saturn', 49, 62, 72, 136), 'Bethor': ('Jupiter', 42, 62, 330, 406), 'Phaleg': ('Mars', 35, 64, 100, 204),
     'Och': ('Sun', 28, 64, 316, 395), 'Hagith': ('Venus', 21, 66, 135, 203), 'Ophiel': ('Mercury', 14, 66, 278, 398), 'Phul': ('Moon', 7, 68, 72, 193)}
VARIANTS = {'Och': 'The 1575 facsimile ends the stem in a filled blot; Peterson\'s English page and Rowe\'s 1999 redraw show a small open circle.',
            'Bethor': 'Rowe\'s 1999 redraw adds two dots where the inner lines meet; the 1575 facsimile has none.',
            'Phul': 'Rowe\'s 1999 redraw adds dots at two crossings of the base curve; the 1575 facsimile has none.',
            'Phaleg': 'The small mark inside (an A over a hooked stroke) is the same in all three printings.'}
d = pymupdf.open(pet); os.makedirs(f'{out}/olympic', exist_ok=True)
t = '\n'.join(pymupdf.open(tur)[i].get_text() for i in range(15, 19))
t = re.sub(r'\n\d{2}\n', '\n', t)                                        # running page numbers 12-15
t = re.sub(r'-\n(?=[a-z])', '', t)                                       # rejoin hyphenated line breaks
t = re.sub(r'\s*\n\s*', ' ', t)
STARTS = ['The governor Aratron', 'Bethor governeth', 'Phaleg ruleth', 'Och governeth', 'Hagith governeth', 'Ophiel is the governour', 'Phul hath this Character', 'The most general Precepts']
spans = [t.index(s) for s in STARTS]
texts = {n: re.sub(r'\s*(His|The) [Cc]haracter\.\s*', ' [character] ', t[spans[k]:spans[k + 1]]).strip() for k, n in enumerate(O)}
rec = []
for n, (pl, prov, p, y0, y1) in O.items():
    pix = d[p - 1].get_pixmap(dpi=500, clip=pymupdf.Rect(40, y0, 310, y1), colorspace=pymupdf.csGRAY)
    im = Image.frombytes('L', [pix.width, pix.height], pix.samples)
    box = ImageOps.invert(im.point(lambda v: 255 if v > 150 else 0)).getbbox()
    im = im.crop((max(0, box[0] - 30), max(0, box[1] - 30), min(im.width, box[2] + 30), min(im.height, box[3] + 30)))
    im.thumbnail((900, 900)); im.save(f'{out}/olympic/{n.lower()}.webp', 'WEBP', quality=88)
    rec.append({'name': n, 'planet': pl, 'provinces': prov, 'file': f'olympic/{n.lower()}.webp',
                'char_source': f'Arbatel 1575 (facsimile in Peterson ed., PLM-0008), pdf p. {p}, printed p. {p - 30}', 'text': texts[n],
                'text_source': f'Turner 1655 tr. (Rowe ed., PLM-0041), pdf pp. 16-19, printed pp. 12-15', 'variant_note': VARIANTS.get(n, '')})
    assert n in texts[n] or n.upper() in texts[n] or n == 'Aratron', n
json.dump({'source': 'Arbatel of Magic (Basel 1575; Turner tr. 1655). Both public domain. Characters from the 1575 printing; text from Turner. '
                     'Each spirit rules on its planet\'s day and in the first hour of that day (Aphorism 17). Province counts from Turner\'s list (Aratron 49 ... Phul 7).',
           'spirits': rec}, open(js, 'w'), ensure_ascii=False, indent=1)
print(len(rec), 'Olympic spirits')
