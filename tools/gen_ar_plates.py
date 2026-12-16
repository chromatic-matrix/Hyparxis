#!/usr/bin/env python3
"""Magic circles for the AR floor, cut from printed plates in public-domain books (published before 1931) in the owner's library.

Only these operations touch a plate: crop (a box, optionally narrowed to the ellipse inscribed in it so that neighbouring
figures on the same plate fall away), rotate/deskew, scale, a level ramp (black/white points), and turning the paper transparent.
Nothing is drawn, redrawn or retouched. Ink becomes pale gold-white (#F2E6C8) with alpha from the ink density, so it reads on a dark floor.

Sources are the owner's library PDFs and scans fetched from the Internet Archive into LIB/public_domain_archive/<identifier>/ (every one published before 1931).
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

PD = 'public_domain_archive/'
WAITE = PD + 'a.-e.-waite-the-book-of-ceremonial-magic/A.E. Waite - The Book of Ceremonial Magic.pdf'  # Waite 1911 text with its plates, digitised 2003 (plates only 256 px wide)
LEVI = PD + 'transcendentalma00leviuoft/transcendentalma00leviuoft_bw.pdf'  # Levi, Transcendental Magic, tr. Waite (London: Redway 1896)
SCOT = PD + 'discoverieofwitc00scot/discoverieofwitc00scot.pdf'  # Scot, Discoverie of Witchcraft, Nicholson's 1886 reprint of the 1584 first edition
DEE = PD + 'truefaithfulrela00deej/truefaithfulrela00deej.pdf'  # Dee/Casaubon, A True & Faithful Relation (London 1659)
MATHERS = PD + 'b24884431/b24884431.pdf'  # Mathers, The Key of Solomon the King (London: Redway 1889), the 500-copy edition with the original plates

# box: [x0, y0, x1, y1] as fractions of the PDF page. rotate: degrees counter-clockwise (deskew). levels: [black, white] grey points.
# mask: 'ellipse' keeps only the ellipse inscribed in the box (a round crop), 'none' keeps the whole box,
# 'shapes' keeps only the listed circles ('c', cx, cy, r) and polygons ('p', [(x, y), ...]) given as fractions of the box (r as a fraction of its width): a crop along the figure's own outline.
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
         book='Mathers, The Key of Solomon the King', year=1889, first_year=1889, ia='b24884431', pdf=MATHERS, page=8,
         box=[0.515, 0.030, 0.975, 0.347], rotate=0.0, levels=[90, 190], mask='shapes', shapes=[('c', .4915, .49, .4935)], dpi=500, feet=None, east='top (marked East)',
         what='Plate I, Fig. 3: a ring with four divine names in Hebrew and four pentagrams, East, South, West and North marked, the vessel for incense in the middle.',
         note='Book I: the circle in which pentacles are consecrated with incense. East, South, West, North are written on the plate itself; no size is given.'),
    dict(id='kos_fig2_circle_of_art', title='The Circle of Art with four censers (Key of Solomon, Fig. 2)', tradition='Key of Solomon (Mathers)',
         book='Mathers, The Key of Solomon the King', year=1889, first_year=1889, ia='b24884431', pdf=MATHERS, page=8,
         box=[0.005, 0.285, 0.985, 0.995], rotate=0.0, levels=[90, 190], mask='shapes', dpi=450,
         shapes=[('c', .503, .134, .121), ('c', .494, .844, .124), ('c', .1355, .485, .127), ('c', .8626, .494, .127), ('c', .5, .5, .205), ('p', [(.503, .096), (.8935, .481), (.496, .8625), (.1065, .481)])], feet=None, east='top (marked East)',
         what='Plate I, Figure 2: the double ring with Hebrew names, crosses and four marked quarters inside a lozenge, a censer at each of its four corners.',
         note='Book I ch. III: between the circles the four names of God are written, between East and South Tetragrammaton and so on; the disciples stand outside. East is written inside the ring at the top. This scan gives no size, so the figure\'s own scale is used.'),
    dict(id='kos_fig81_form_of_circle', title='The Form of the Circle (Key of Solomon, Fig. 81)', tradition='Key of Solomon (Mathers)',
         book='Mathers, The Key of Solomon the King', year=1889, first_year=1889, ia='b24884431', pdf=MATHERS, page=126,
         box=[0.100, 0.440, 0.890, 1.000], rotate=0.0, levels=[70, 150], mask='shapes', dpi=450,
         shapes=[('c', .516, .073, .067), ('c', .287, .262, .066), ('c', .735, .279, .066), ('c', .081, .488, .066), ('c', .929, .516, .066), ('c', .277, .718, .066), ('c', .727, .728, .066), ('c', .491, .925, .067), ('p', [(.516, .132), (.884, .512), (.494, .885), (.130, .487)])], feet=9, east='top (marked East)',
         what='Plate XIV, Fig. 81: the circle of art with Hebrew names and crosses inside a square inside a lozenge, East, South, West, North marked, eight censers at the angles ("9 feet" marked twice on the circle).',
         note='Book II ch. IX: traced with a cord nine feet long fixed at the centre, further circles a foot apart, two squares, censers at their angles; the entrance is left towards the North. The plate shows the whole figure, so the floor size is the figure\'s, not the inner circle\'s.'),
    dict(id='waite_grand_kabbalistic_circle', title='The Grand Kabbalistic Circle (Grand Grimoire)', tradition='Grand Grimoire via Waite',
         book='Waite, The Book of Ceremonial Magic', year=1911, first_year=1911, ia='a.-e.-waite-the-book-of-ceremonial-magic', pdf=WAITE, page=202,
         box=[0.335, 0.115, 0.685, 0.335], rotate=0.0, levels=[100, 200], mask='none', dpi=900, feet=None, east=None,
         what='A ring of divine names round a triangle holding the fire vessel, with circles for the operator\'s two assistants and the letters at the cardinal points.',
         note='Waite\'s plate of the Grand Grimoire\'s circle; the text gives no size and does not say where East is. The scan is small (256 px), so lines are soft.'),
    dict(id='waite_honorius_circle', title='The Magic Circle of Honorius', tradition='Grimoire of Honorius via Waite',
         book='Waite, The Book of Ceremonial Magic', year=1911, first_year=1911, ia='a.-e.-waite-the-book-of-ceremonial-magic', pdf=WAITE, page=228,
         box=[0.340, 0.115, 0.655, 0.425], rotate=0.0, levels=[100, 200], mask='none', dpi=900, feet=None, east=None,
         what='The double ring of the Honorian circle with the small circle marked "Spiritus Locus" attached on one side, as Waite prints it.',
         note='Plate from the Grimoire of Honorius chapter; the small circle is the spirit\'s place. No size or East given. Scan is small (256 px).'),
    dict(id='waite_lemegeton_magical_circle', title='The Magical Circle of the Lemegeton (Goetia)', tradition='Lemegeton, Goetia via Waite',
         book='Waite, The Book of Ceremonial Magic', year=1911, first_year=1911, ia='a.-e.-waite-the-book-of-ceremonial-magic', pdf=WAITE, page=188,
         box=[0.250, 0.115, 0.750, 0.540], rotate=0.0, levels=[100, 200], mask='none', dpi=800, feet=None, east='North is the top, South the bottom (marked on the plate)',
         what='The double circle with divine names, three hexagrams and a lozenge in the middle, and a pentagram at each corner, as in the Lesser Key.',
         note='North and South are written on the plate, so East is on the right, not at the top as in the other pictures. Waite gives no diameter; the circle is drawn towards the side of the spirit to be called, and the triangle stands outside it (see waite_lemegeton_triangle). Scan is small (256 px).'),
    dict(id='waite_lemegeton_triangle', title='The Triangle of Solomon (Lemegeton)', tradition='Lemegeton, Goetia via Waite',
         book='Waite, The Book of Ceremonial Magic', year=1911, first_year=1911, ia='a.-e.-waite-the-book-of-ceremonial-magic', pdf=WAITE, page=185,
         box=[0.340, 0.120, 0.660, 0.337], rotate=0.0, levels=[100, 200], mask='none', dpi=900, feet=3, east=None,
         what='The triangle into which the spirit is commanded, a circle inside it, with Anephexeton, Tetragrammaton and Primeumaton on its sides.',
         note='Waite: the triangle "must be made two feet outside this circle and three feet over it", on the side of the spirit called. Direction of East is not given. Scan is small (256 px).'),
    dict(id='levi_goetic_circle_black_evocations', title='Goetic Circle of Black Evocations and Pacts (Levi)', tradition='Black evocation (Levi, after the Grand Grimoire)',
         book='Levi, Transcendental Magic (tr. Waite)', year=1896, first_year=1896, ia='transcendentalma00leviuoft', pdf=LEVI, page=331,
         box=[0.080, 0.295, 0.930, 0.712], rotate=0.0, levels=[110, 215], mask='none', dpi=450, feet=None, east=None,
         what='Levi\'s figure of the circle of skin nailed down at four points, the triangle with the three small circles for the operator and assistants, the horned skull and the names round the rim.',
         note='"The Sabbath of the Sorcerers": a circle traced with a sword, a triangle in it, the skin of the victim fastened with four nails; a figure Levi gives, not a historical grimoire plate. No size, no East.'),
    dict(id='scot_circle_for_the_master', title='Circle for the Master and his Fellows (Scot)', tradition='Conjuring circles (Discoverie of Witchcraft, Book XV)',
         book='Scot, The Discoverie of Witchcraft (Nicholson\'s reprint of the 1584 edition)', year=1886, first_year=1584, ia='discoverieofwitc00scot', pdf=SCOT, page=448,
         box=[0.395, 0.250, 0.850, 0.565], rotate=0.0, levels=[90, 190], mask='none', dpi=700, feet=None, east=None,
         what='Scot\'s woodcut "type or figure of the circle for the maister and his fellowes to sit in": a square with pentagrams and crosses at the angles, rings of divine names, Magister in the middle.',
         note='Chalked on the ground; the master and his fellows sit back to back inside it while the spirit Bealphares is called. No size and no quarters are marked on this woodcut.'),
    dict(id='dee_holy_table', title='The Holy Table (Dee, as printed by Casaubon)', tradition='Enochian (Dee)',
         book='Casaubon, A True & Faithful Relation', year=1659, first_year=1659, ia='truefaithfulrela00deej', pdf=DEE, page=94,
         box=[0.116, 0.052, 0.936, 0.960], rotate=0.0, levels=[90, 165], mask='none', dpi=450, feet=None, east=None,
         what='"The Holy Table": the bordered square of Enochian letters, the hexagram, the central table of twelve letters and seven small tables and seals.',
         note='A table, not a floor circle: shown on the floor it is enlarged far beyond its use. The source gives no size here; East is not stated.'),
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
    elif spec['mask'] == 'shapes':
        for sh in spec['shapes']:
            if sh[0] == 'c':
                cxx, cyy, rr = kx0 + sh[1] * w, ky0 + sh[2] * h, sh[3] * w; dr.ellipse((cxx - rr, cyy - rr, cxx + rr, cyy + rr), fill=255)
            else:
                dr.polygon([(kx0 + a * w, ky0 + b * h) for a, b in sh[1]], fill=255)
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
        manifest.append({'id': s['id'], 'title': s['title'], 'source': ('%s, %d, %s, pdf p. %d' % (s['book'], s['year'], s['ia'], s['page'])) if s.get('ia') else ('%s, %d, pdf p. %d' % (s['book'], s['year'], s['page'])),
                         'licence': 'published before 1931',
                         'tradition': s['tradition'], 'feet': s['feet'], 'east': s['east'], 'what': s['what'], 'note': s['note'],
                         'pdf': s['pdf'], 'page': s['page'], 'year': s['year']})
        print('plate', s['id'], img.size)
    with open(os.path.join(od, 'manifest.json'), 'w', encoding='utf-8') as f:
        json.dump(manifest, f, ensure_ascii=False, indent=1)
    print(len(manifest), 'plates ->', od)


if __name__ == '__main__':
    main()
