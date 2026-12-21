"""Checks the app's straight-stroke Elder Futhark drawings (core RuneStaves.kt, TABLE) against the bundled Noto Sans Runic font: each drawing,
rendered and scaled to its glyph's box, must be closer to the glyph of its own code point than to any of the other 23, and the code point
must carry the Unicode name the app expects (unicodedata). Prints a table and exits non-zero on a mismatch.

Usage: python3 -I tools/check_rune_strokes.py core/src/main/kotlin/net/magnum/core/RuneStaves.kt ui/src/main/res/font/noto_runic.ttf
"""
import re, sys, unicodedata
from PIL import Image, ImageDraw, ImageFilter, ImageFont

NAMES = {1: 'FEHU', 2: 'URUZ', 3: 'THURISAZ', 4: 'ANSUZ', 5: 'RAIDO', 6: 'KAUNA', 7: 'GEBO', 8: 'WUNJO', 9: 'HAGLAZ', 10: 'NAUDIZ', 11: 'ISAZ',
         12: 'JERAN', 13: 'IWAZ', 14: 'PERTHO', 15: 'ALGIZ', 16: 'SOWILO', 17: 'TIWAZ', 18: 'BERKANAN', 19: 'EHWAZ', 20: 'MANNAZ', 21: 'LAUKAZ',
         22: 'INGWAZ', 23: 'DAGAZ', 24: 'OTHALAN'}
N = 64


def parse(kt):
    src = open(kt, encoding='utf-8').read()
    out = []
    for m in re.finditer(r'Stave\((\d+), "(\w+)", 0x([0-9A-F]+), (true|false), (.*?)\),\n', src):
        n, name, cp, body = int(m.group(1)), m.group(2), int(m.group(3), 16), m.group(5)
        segs = []
        if 'listOf(S' in body: segs.append((0, 0, 0, 1))
        for a in re.findall(r'Seg\(([-.\d]+)f, ([-.\d]+)f, ([-.\d]+)f, ([-.\d]+)f\)', body): segs.append(tuple(float(v) for v in a))
        for p in re.findall(r'poly\(([^)]*)\)', body):
            v = [float(x.strip().rstrip('f')) for x in p.split(',')]
            segs += [(v[i], v[i + 1], v[i + 2], v[i + 3]) for i in range(0, len(v) - 2, 2)]
        out.append((n, name, cp, segs))
    return out


def norm(img):
    bb = img.point(lambda v: 255 if v < 128 else 0).getbbox()
    c = img.crop(bb) if bb else img
    return c.resize((N, N)).filter(ImageFilter.MinFilter(5)).point(lambda v: 1 if v < 128 else 0)   # each scaled to its own box (stroke widths differ), then thickened: a small tolerance in position


def draw(segs):
    xs = [v for s in segs for v in (s[0], s[2])]; ys = [v for s in segs for v in (s[1], s[3])]
    x0, y0 = min(xs), min(ys); sc = 400
    im = Image.new('L', (int((max(xs) - x0) * sc) + 60, int((max(ys) - y0) * sc) + 60), 255); d = ImageDraw.Draw(im)
    for s in segs: d.line([((s[0] - x0) * sc + 30, (s[1] - y0) * sc + 30), ((s[2] - x0) * sc + 30, (s[3] - y0) * sc + 30)], fill=0, width=36)
    return norm(im)


def glyph(font, cp):
    im = Image.new('L', (500, 500), 255); ImageDraw.Draw(im).text((50, 20), chr(cp), font=font, fill=0)
    return norm(im)


def score(a, b):
    pa, pb = list(a.tobytes()), list(b.tobytes())
    inter = sum(1 for x, y in zip(pa, pb) if x and y); union = sum(1 for x, y in zip(pa, pb) if x or y)
    return inter / union if union else 0


def main(kt, ttf):
    font = ImageFont.truetype(ttf, 400); table = parse(kt); bad = 0
    if len(table) != 24 or len({t[1] for t in table}) != 24: print('FAIL: table has', len(table), 'runes'); return 1
    glyphs = {t[2]: glyph(font, t[2]) for t in table}
    for n, name, cp, segs in table:
        uname = unicodedata.name(chr(cp))
        if NAMES[n] not in uname.split(): print('FAIL name', n, name, uname); bad += 1
        mine = draw(segs); sc = {c: score(mine, g) for c, g in glyphs.items()}
        best = max(sc, key=sc.get)
        ok = best == cp
        print('%2d %-9s U+%04X %-34s own %.2f best U+%04X %.2f %s' % (n, name, cp, uname, sc[cp], best, sc[best], 'ok' if ok else 'MISMATCH'))
        bad += 0 if ok else 1
    print('PASS' if not bad else 'FAIL %d' % bad)
    return 1 if bad else 0


if __name__ == '__main__':
    sys.exit(main(sys.argv[1], sys.argv[2]))
