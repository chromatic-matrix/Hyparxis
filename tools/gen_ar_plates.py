#!/usr/bin/env python3
"""Magic circles for the AR floor, cut from printed plates in public-domain books (published before 1931) in the owner's library.

Only these operations touch a plate: crop (a box, optionally narrowed to the ellipse inscribed in it so that neighbouring
figures on the same plate fall away), rotate/deskew, scale, a level ramp (black/white points), and turning the paper transparent.
Nothing is drawn, redrawn or retouched. Ink becomes pale gold-white (#F2E6C8) with alpha from the ink density, so it reads on a dark floor.

Usage: python3 -I tools/gen_ar_plates.py <outdir>
Writes <outdir>/plates/<id>.webp (2048x2048, quality 90) and <outdir>/plates/manifest.json (read by suite ArExtra).
A spec whose PDF is missing is skipped with a note; the run still succeeds."""
import json, os, sys
import fitz  # PyMuPDF
from PIL import Image, ImageDraw, ImageFilter

LIB = '/home/claude/lib'
SIZE, INK = 2048, (0xF2, 0xE6, 0xC8)
MAGI = 'Books_5/Books 5/The Book of the Magi -Francis Barrett.pdf'   # Harmon, Boston 1896: reprint of Barrett, The Magus (London 1801); Internet Archive scan b24926747
KEY1 = 'Books_3/Books 3/Mathers, MacGregor - The Greater Key of Solomon Vol 1.pdf'  # Mathers, The Key of Solomon the King (1889), Peterson digital edition with the 1889 figures
KEY2 = 'Books_3/Books 3/Mathers, MacGregor - The Greater Key of Solomon Vol 2.pdf'

# box: [x0, y0, x1, y1] as fractions of the PDF page. rotate: degrees counter-clockwise (deskew). levels: [black, white] grey points.
# mask: 'ellipse' keeps only the ellipse inscribed in the box (a round crop), 'none' keeps the whole box.
# feet: diameter the source gives, else None. east: where East / the operator's facing is on the plate if the source says, else None.
SPECS = [
    dict(id='barrett_heptameron_sunday', title='Magic Circle of the Heptameron (Barrett\'s plate)', tradition='Heptameron (Pseudo-Abano) via Barrett',
         book='Barrett, The Magus (Boston reprint of London 1801)', year=1896, first_year=1801, pdf=MAGI, page=239,
         box=[0.212, 0.152, 0.660, 0.448], rotate=1.4, levels=[70, 215], mask='ellipse', dpi=650, feet=9, east='top (Alpha)',
         what='The engraved "Magic Circle" of Book II: three rings, the cross dividing it, Alpha and et omega, Varcan Rex and Michael: the circle for the first hour of Sunday in spring.',
         note='Book II, "The Composition of the Circle": three circles nine feet across, a hand\'s breadth apart; Alpha towards the East, Omega towards the West. The app\'s computed Heptameron circle builds the same rule for any day and hour; this is the plate as printed.'),
    dict(id='barrett_trithemius_crystal_circle', title='Trithemius\' Circle for the Crystal (Barrett\'s plate)', tradition='Trithemius, "Of the Art of Drawing Spirits into Crystals", via Barrett',
         book='Barrett, The Magus (Boston reprint of London 1801)', year=1896, first_year=1801, pdf=MAGI, page=260,
         box=[0.364, 0.362, 0.662, 0.566], rotate=0.0, levels=[70, 215], mask='ellipse', dpi=650, feet=None, east=None,
         what='Fig. 2 of the crystal plate: "The magic circle of a simple construction in which the operator must stand or sit when he uses the crystal" (Tetragrammaton, Adonai, Elohim, four hexagrams).',
         note='The source gives no size or orientation for this circle.'),
    dict(id='barrett_michael_holy_table', title='Holy Table (Lamen) of the Archangel Michael (Barrett\'s plate)', tradition='Trithemius crystal working via Barrett',
         book='Barrett, The Magus (Boston reprint of London 1801)', year=1896, first_year=1801, pdf=MAGI, page=260,
         box=[0.340, 0.571, 0.713, 0.832], rotate=0.0, levels=[70, 215], mask='ellipse', dpi=650, feet=None, east=None,
         what='"The Lamen, or Holy Table of the Archangel Michael": the round table on which the crystal stands, Michael in Hebrew, hexagram with Michael and his seal, six pentagrams, a ring of divine names.',
         note='A table, not a floor circle: shown on the floor it is enlarged far beyond its use. No size in the source.'),
    dict(id='kos_fig3_pentacle_circle', title='Circle for the Consecration of Pentacles (Key of Solomon, Fig. 3)', tradition='Key of Solomon (Mathers)',
         book='Mathers, The Key of Solomon the King', year=1889, first_year=1889, pdf=KEY1, page=43,
         box=[0.172, 0.120, 0.780, 0.572], rotate=0.0, levels=[60, 225], mask='ellipse', dpi=300, feet=None, east='top (marked East)',
         what='Figure 3: a ring with four divine names in Hebrew and four pentagrams, East, South, West and North marked, the vessel for incense in the middle.',
         note='Book I: the circle in which pentacles are consecrated with incense. East, South, West, North are written on the plate itself.'),
    dict(id='kos_fig81_form_of_circle', title='The Form of the Circle (Key of Solomon, Fig. 81)', tradition='Key of Solomon (Mathers)',
         book='Mathers, The Key of Solomon the King', year=1889, first_year=1889, pdf=KEY2, page=24,
         box=[0.165, 0.160, 0.835, 0.667], rotate=0.0, levels=[60, 225], mask='none', dpi=300, feet=None, east='top (marked East)',
         what='Figure 81: the circle of art with Hebrew names and crosses inside a square inside a lozenge, East, South, West, North marked, eight censers at the angles.',
         note='Book II ch. IX "Of the Formation of the Circle": traced with a cord nine feet long fixed at the centre, further circles a foot apart, two squares, censers at their angles; the entrance is left towards the North. The plate shows the whole figure, so the floor size is the figure\'s, not the inner circle\'s.'),
]


def render(spec):
    """Render the boxed part of the page in grey, deskew, pad to a square, scale to SIZE: still the book's own pixels."""
    d = fitz.open(os.path.join(LIB, spec['pdf']))
    pg = d[spec['page'] - 1]; r = pg.rect; x0, y0, x1, y1 = spec['box']
    pad = 0.04  # a little extra page around the box so that rotation never pulls blank corners into it
    clip = fitz.Rect(r.width * max(0, x0 - pad), r.height * max(0, y0 - pad), r.width * min(1, x1 + pad), r.height * min(1, y1 + pad))
    z = spec['dpi'] / 72.0
    pix = pg.get_pixmap(matrix=fitz.Matrix(z, z), clip=clip, colorspace=fitz.csGRAY, alpha=False)
    im = Image.frombytes('L', (pix.width, pix.height), pix.samples)
    # the box in the rendered image
    bx0 = (r.width * x0 - clip.x0) * z; by0 = (r.height * y0 - clip.y0) * z
    bx1 = (r.width * x1 - clip.x0) * z; by1 = (r.height * y1 - clip.y0) * z
    cx, cy = (bx0 + bx1) / 2, (by0 + by1) / 2
    if spec['rotate']:
        im = im.rotate(spec['rotate'], resample=Image.BICUBIC, center=(cx, cy), fillcolor=255)
    w, h = bx1 - bx0, by1 - by0; side = max(w, h)
    sq = im.crop((round(cx - side / 2), round(cy - side / 2), round(cx + side / 2), round(cy + side / 2)))  # outside the page fills with 0: fixed below
    if cx - side / 2 < 0 or cy - side / 2 < 0 or cx + side / 2 > im.width or cy + side / 2 > im.height:
        bg = Image.new('L', sq.size, 255); bg.paste(im.crop((max(0, round(cx - side / 2)), max(0, round(cy - side / 2)), min(im.width, round(cx + side / 2)), min(im.height, round(cy + side / 2)))),
                                                   (max(0, -round(cx - side / 2)), max(0, -round(cy - side / 2)))); sq = bg
    # keep only the box itself (the square may reach past it on the short side)
    keep = Image.new('L', sq.size, 0); dr = ImageDraw.Draw(keep)
    kx0, ky0 = (side - w) / 2, (side - h) / 2
    if spec['mask'] == 'ellipse':
        dr.ellipse((kx0, ky0, kx0 + w, ky0 + h), fill=255)
    else:
        dr.rectangle((kx0, ky0, kx0 + w, ky0 + h), fill=255)
    sq = sq.resize((SIZE, SIZE), Image.LANCZOS)
    keep = keep.resize((SIZE, SIZE), Image.BILINEAR).filter(ImageFilter.GaussianBlur(2))
    return sq, keep


def to_gold(grey, keep, levels):
    b, wpt = levels
    # level ramp: paper (>= white point) becomes transparent, ink (<= black point) opaque
    lut = [max(0, min(255, round((wpt - v) * 255 / (wpt - b)))) for v in range(256)]
    a = grey.point(lut)
    a = Image.composite(a, Image.new('L', a.size, 0), keep)
    out = Image.new('RGBA', a.size, INK + (0,)); out.putalpha(a)
    return out


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    od = os.path.join(sys.argv[1], 'plates'); os.makedirs(od, exist_ok=True)
    manifest = []
    for s in SPECS:
        path = os.path.join(LIB, s['pdf'])
        if not os.path.isfile(path):
            print('skip (pdf missing):', s['id'], path); continue
        grey, keep = render(s)
        img = to_gold(grey, keep, s['levels'])
        img.save(os.path.join(od, s['id'] + '.webp'), 'WEBP', quality=90, method=6)
        manifest.append({'id': s['id'], 'title': s['title'], 'source': '%s, %d, pdf p. %d' % (s['book'], s['year'], s['page']),
                         'tradition': s['tradition'], 'feet': s['feet'], 'east': s['east'], 'what': s['what'], 'note': s['note'],
                         'pdf': s['pdf'], 'page': s['page'], 'year': s['year']})
        print('plate', s['id'], img.size)
    with open(os.path.join(od, 'manifest.json'), 'w', encoding='utf-8') as f:
        json.dump(manifest, f, ensure_ascii=False, indent=1)
    print(len(manifest), 'plates ->', od)


if __name__ == '__main__':
    main()
