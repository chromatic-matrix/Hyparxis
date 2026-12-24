#!/usr/bin/env python3
"""Two sigils of The 360 Angels of Power (ARCHIVE-BOOK-THE-0021) are misprinted: the name bar of Aries 27 (p. 95) is the bar of Tohael (p. 156) and the
name bar of Gemini 19 (p. 201) is the bar of Bachael (p. 203), while the line figure under each bar is not theirs. Owner, 24 Dec 2026: "please fix them".

How the right names were found (24 Dec 2026). The line figure of every sigil in this book is the angel's Hebrew name traced on the Rose of 22 letters
(12 simple letters on the outer ring, 7 doubles on the middle ring, 3 mothers inside), begun with a small ring and ended with a foot bar, then fitted to the
triangle. Fitting that rose to the 86 figures that could be traced without crossings gives each letter its place to within about 2 pixels. Against it:
  Aries 27 (p. 95): the figure traces Teth, Beth, Aleph, Lamed (1.1 px); the spelling of Libra 11, Teth Vav Aleph Lamed, misses it by 21 px.
  Gemini 19 (p. 201): the figure traces Cheth, Zayin, Yod, Aleph, Lamed (1.5 px), and is the same figure as Chaziel's on pp. 140 and 160.
So the bars are rebuilt to say what the figures say, only from the book's own printing:
  Gemini 19: the whole bar of p. 140 (the same Hebrew and Malachim, same template).
  Aries 27: the bar of p. 343 (Samekh Beth Aleph Lamed) with its first letter, in both lines, replaced by the first letter of the bar of p. 429 (Teth ...).
Nothing is drawn or typed: every letter is a piece of a page of the owner's copy. The printed pages are kept and shown beside the corrected ones.

Second pass, 24 Dec 2026, after the audit of all 360 pages (tools/audit/audit_the0021_sigils.py): 358 figures say the name above them (33 of them under the
book's practice of passing each petal once). Two more pages disagree with themselves, and here it cannot be proved which part slipped, so nothing is replaced:
  Cancer 9 (p. 242): headed Athiel, bar Ayin Teth Yod Aleph Lamed; the figure traces Ayin Peh Yod Aleph Lamed, the name of Leo 9 (Aphiel, p. 303). The Lesser
    Key's list of these angels (Peterson, pp. 149-151) has Aphiel at Cancer 9.
  Pisces 12 (p. 736): headed Gobiel, bar Gimel Vav Beth Yod Aleph Lamed; the figure traces Gimel Beth Yod Aleph Lamed. The Lesser Key has Gebiel at Pisces 12.
For each the printed page stays the page shown; a second picture, with the bar made to agree with the figure from the book's own printing (the bar of p. 303,
the bar of p. 67), is offered beside it with the evidence, for the owner to rule on.
Usage: fix_the0021_sigils.py <record.json> <queue.json> <lib dir> <figures pack dir>"""
import json, sys, os, io, subprocess
import fitz
from PIL import Image
rec, queue, lib, pack = sys.argv[1:5]
d = json.load(open(rec)); A = {a['number']: a for a in d['angels']}
q = [x for x in json.load(open(queue)) if x['id'] == 'ARCHIVE-BOOK-THE-0021'][0]; pdf = os.path.join(lib, q['path']); doc = fitz.open(pdf)
def sig(page):
    im = Image.open(io.BytesIO(doc.extract_image(doc[page - 1].get_images(full=True)[0][0])['image'])).convert('RGB'); assert im.size == (624, 476), (page, im.size); return im
BAR = (192, 189, 386, 273)          # the white name bar between the two small medallions; the medallions hold the page's own figure and are not touched
HEB, MAL = (189, 234), (238, 273)   # rows of the Hebrew line and of the Malachim line
def ink_runs(im, rows):
    g = im.convert('L').point(lambda v: 255 if v < 128 else 0).crop((BAR[0], rows[0], BAR[2], rows[1])); w, h = g.size; px = g.load(); runs = []; s = None
    for x in range(w):
        on = any(px[x, y] for y in range(h))
        if on and s is None: s = x
        if not on and s is not None: runs.append((s + BAR[0], x + BAR[0])); s = None
    if s is not None: runs.append((s + BAR[0], BAR[2]))
    return runs
def whole_bar(page, from_page, letters):
    out = sig(page); src = sig(from_page); assert len(ink_runs(src, HEB)) == letters and len(ink_runs(src, MAL)) == letters, (from_page, ink_runs(src, HEB)); out.paste(src.crop(BAR), BAR[:2]); return out
def chazael(): return whole_bar(201, 140, 5)
def tavael():
    out = sig(95); body = sig(343); head = sig(429); out.paste((255, 255, 255), BAR)
    for rows, gap in ((HEB, 4), (MAL, 2)):
        rb = ink_runs(body, rows); rh = ink_runs(head, rows); assert len(rb) == 4 and len(rh) == 4, (rb, rh)   # four letters each, written right to left: the first letter is the rightmost
        b0, b1 = rb[0][0], rb[2][1]; h0, h1 = rh[3]; width = (b1 - b0) + gap + (h1 - h0); x = round(288.5 - width / 2)   # the bars are centred on x = 288.5
        out.paste(body.crop((b0 - 1, rows[0], b1 + 1, rows[1])), (x - 1, rows[0])); out.paste(head.crop((h0 - 1, rows[0], h1 + 1, rows[1])), (x + (b1 - b0) + gap - 1, rows[0]))
    return out
os.makedirs(f'{pack}/art_hi', exist_ok=True)
FIX = {27: (95, tavael, 'טבאל', 'Teth, Beth, Aleph, Lamed', 'Its figure traces Teth, Beth, Aleph, Lamed on the rose of letters (within 1.1 px; the spelling used at Libra 11 misses by 21 px), the same use of Beth for V as in the book\'s סבאל, זבאל and הובאל. The corrected bar is the bar of p. 343 with its first letter, in both lines, taken from the bar of p. 429.'),
       79: (201, chazael, 'חזיאל', 'Cheth, Zayin, Yod, Aleph, Lamed', 'Its figure traces Cheth, Zayin, Yod, Aleph, Lamed (within 1.5 px) and is the same figure as on pp. 140 and 160. The corrected bar is the bar of p. 140.')}
def page_picture(page, fixed, suffix):
    tmp = f'{pack}/art_hi/_tmp_{page}'; r = subprocess.run(['pdftoppm', '-f', str(page), '-l', str(page), '-scale-to', '1300', '-jpeg', '-jpegopt', 'quality=92', '-singlefile', pdf, tmp], capture_output=True); assert r.returncode == 0
    pg = Image.open(tmp + '.jpg').convert('RGB'); os.remove(tmp + '.jpg'); k = pg.height / doc[page - 1].rect.height; x0, y0, x1, y1 = [round(v * k) for v in doc[page - 1].get_image_bbox(doc[page - 1].get_images(full=True)[0])]
    pg.paste(fixed.resize((x1 - x0, y1 - y0), Image.LANCZOS), (x0, y0)); pg.save(f'{pack}/art_hi/make_THE_0021_p{page}{suffix}.webp', 'WEBP', quality=82, method=4)
ALT = {99: (242, 303, 5, 'עפיאל', 'The figure on this page traces Ayin, Peh, Yod, Aleph, Lamed (to within a hundredth of a pixel\'s gap), which is the name of Leo 9, Aphiel (p. 303), and not the Ayin, Teth, Yod, Aleph, Lamed printed above it. The Lesser Key\'s list of these angels (Peterson, pp. 149-151, in your library) has Aphiel at Cancer 9. Either the figure or the name slipped; the book gives no way to tell, so the page is shown as printed. The second picture puts the name bar of p. 303 over it, so that bar and figure agree.'),
       342: (736, 67, 5, 'גביאל', 'The figure on this page traces Gimel, Beth, Yod, Aleph, Lamed, without the Vav of the Gimel, Vav, Beth, Yod, Aleph, Lamed printed above it. The Lesser Key\'s list (Peterson, pp. 149-151) has Gebiel at Pisces 12. Either the figure or the name slipped; the book gives no way to tell, so the page is shown as printed. The second picture puts the name bar of p. 67 over it, so that bar and figure agree.')}
# Owner's ruling, 24 Dec 2026: "Cancer 9 and Pisces 12: keep the printed names, or take what the figures say? Take what the figures say".
# Both pages now show the name bar that agrees with the page's own figure; the page as printed is kept beside it with the evidence.
RULED = {99: (242, 303, 5, 'עפיאל', 129), 342: (736, 67, 5, 'גביאל', None)}
for n, (page, src, k, heb, same_as) in RULED.items():
    a = A[n]; assert a['sigil_page'] == page; page_picture(page, whole_bar(page, src, k), 'c')
    old = f'{pack}/art_hi/make_THE_0021_p{page}alt.webp'
    if os.path.exists(old): os.remove(old)
    printed = a.get('hebrew_printed') or a['hebrew_on_sigil']; assert printed != heb
    a['hebrew_printed'] = printed; a['hebrew_on_sigil'] = heb; a['hebrew_check'] = 'corrected 24 Dec 2026 from the page\'s own figure, by the owner\'s ruling; the print is kept'
    why = ALT[n][4].split(' Either the figure or the name slipped')[0]
    if same_as:
        o = A[same_as]; a.setdefault('name_printed', a['name']); a.setdefault('pronunciation_printed', a.get('pronunciation'))
        assert o['hebrew_on_sigil'] == heb, (o['name'], o['hebrew_on_sigil']); a['name'] = o['name']; a['pronunciation'] = o.get('pronunciation')
        why += f" By your ruling the figure is followed: the angel is shown as {o['name']} ({heb}), spoken as the book gives that name on p. {o['sigil_page']}; the page heads it {a['name_printed']} ({printed})."
    else:
        why += f" By your ruling the figure is followed: the Hebrew is shown as {heb}; the page prints {printed}. The name in Latin letters and the way it is spoken stay as printed, because the figure fixes only the Hebrew letters."
    a['correction'] = why + f' The corrected bar is the bar of p. {src}. The page as printed is kept beside it.'
    a.pop('figure_note', None); a.pop('figure_says', None); a.pop('sigil_warning', None)
for n, (page, make, heb, letters, why) in FIX.items():
    a = A[n]; assert a['sigil_page'] == page; fixed = make()
    page_picture(page, fixed, 'c')
    fixed.save(f'/tmp/sig_fixed_{page}.png')
    printed = a.get('hebrew_printed') or a['hebrew_on_sigil']
    a['hebrew_printed'] = printed; a['hebrew_on_sigil'] = heb; a['hebrew_check'] = 'corrected 24 Dec 2026 from the page\'s own figure; the print is kept'
    a['correction'] = f'The printed sigil (p. {page}) carries another angel\'s name bar ({printed}). {why} The page as printed is kept beside it.'
    a.pop('sigil_warning', None)
d['sigil_audit'] = {'on': '2026-12-24', 'pages': 360, 'figure_is_the_name_as_spelled': 325, 'figure_is_the_name_each_petal_once': 33, 'corrected_from_the_book': [27, 79], 'figure_followed_by_owner_ruling': [99, 342], 'method': 'tools/audit/audit_the0021_sigils.py: the name\'s path on the rose of Echols, Ritual p. 172, laid over the printed figure; a figure that is its name leaves a gap under half a pixel, one that is another name several pixels'}
json.dump(d, open(rec, 'w'), ensure_ascii=False, indent=1); print('ruled', [(n, A[n]['name'], A[n]['hebrew_on_sigil'], 'printed', A[n].get('name_printed'), A[n]['hebrew_printed']) for n in RULED]); print('corrected', [(n, A[n]['name'], A[n]['hebrew_on_sigil'], 'printed', A[n]['hebrew_printed']) for n in FIX])
