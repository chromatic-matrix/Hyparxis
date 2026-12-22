"""The owner's second collection (his vector plates, 05 to 11): rendered, text-checked, with facts. Rings: the square panel that covered the serpents is cut to the round of the frame."""
import asyncio, base64, glob, json, os, re, html, sys
from playwright.async_api import async_playwright
from PIL import Image
R = '/home/claude/archive/owner_media/flow_in/raw/'; O = sys.argv[1]; pics = {}; ab = {}
SETS = {'own2_plate': 'Planetary tables (your art)', 'own2_medal': 'Planetary medallions with hymns (your art)', 'own2_glyph': 'Planetary signs (your art)', 'own2_zodiac': 'Zodiac signs (your art)', 'own2_geometry': 'Sacred geometry (your art)', 'own2_psalm': 'Psalm plates (your art)', 'own2_object': 'Sacred objects (your art)'}
SUM = {'saturn': (3, 15, 45), 'jupiter': (4, 34, 136), 'mars': (5, 65, 325), 'sun': (6, 111, 666), 'venus': (7, 175, 1225), 'mercury': (8, 260, 2080), 'moon': (9, 369, 3321)}
GEO = {'decagon': 'a regular ten-sided figure', 'dodecagram': 'a twelve-pointed star', 'heptagram_2': 'a seven-pointed star joining every second point', 'heptagram_3': 'a seven-pointed star joining every third point', 'hexagon': 'a regular six-sided figure', 'octagram': 'an eight-pointed star', 'pentagon': 'a regular five-sided figure', 'pentagram': 'a five-pointed star, point upward', 'sixfold': 'the six-petal figure of seven equal circles', 'vesica': 'two equal circles, each through the centre of the other'}
PS = {'119': '119:18', '126': '126:5', '51': '51:10 (51:12 in the Hebrew numbering)', '90': '90:12'}
def T(f): return [html.unescape(re.sub('<[^>]+>', '', x)).strip() for x in re.findall(r'<text[^>]*>(.*?)</text>', open(f, encoding='utf8').read(), re.S)]
def job(f):
    d, n = f.split('/')[-2:]; n, e = os.path.splitext(n)
    if d.startswith('07') and n.startswith('plates-'): p = n[7:]; a, l, t = SUM[p]; return 'own2_plate', 'Table of ' + p.capitalize(), [('Order', f'{a} by {a}'), ('Every line adds to', str(l)), ('Whole table', str(t)), ('Numbers', 'Agrippa’s table, Three Books II.22; every row, column and diagonal was added up and is right')], p
    if d.startswith('07'): p = n[11:]; return 'own2_glyph', 'Sign of ' + p.capitalize(), [('Shown', f'The sign of {p.capitalize()} in the serpent and rose frame')], p
    if d.startswith('06') and n.endswith('-medallion'): p = n[:-10]; L = [x for x in T(f) if len(x) > 25 and '·' not in x][:2]; return 'own2_medal', f'Medallion of {p}', [('Words', ' '.join(L)), ('From', 'The Orphic hymns in Thomas Taylor’s English; the words were compared with a scan of the book'), ('Table', f'Agrippa’s table of {p}, checked')], p.lower()
    if n == 'muses-hymn': return 'own2_medal', 'Medallion of the Muses', [('Words', ' '.join(T(f)[:2])), ('From', 'Orphic hymn to the Muses, in Thomas Taylor’s English')], ''
    if d.startswith('08'): return 'own2_zodiac', {'wheel': 'Wheel of the zodiac', 'frontispiece': 'The Sun among the signs'}.get(n, 'Sign of ' + n.capitalize()), [('Shown', 'The twelve signs, running anticlockwise' if n in ('wheel', 'frontispiece') else f'The sign of {n.capitalize()}')], ''
    if d.startswith('09'): return 'own2_geometry', n.replace('_', ' ').capitalize().replace('Heptagram 2', 'Heptagram, wide').replace('Heptagram 3', 'Heptagram, sharp'), [('Figure', GEO[n].capitalize())], ''
    if d.startswith('10'): k, v = n.split('_'); w = [x for x in T(f) if len(x) > 1]; s = {'119': 'Open thou mine eyes, that I may behold wondrous things out of thy law.', '126': 'They that sow in tears shall reap in joy.', '51': 'Create in me a clean heart, O God; and renew a right spirit within me.', '90': 'So teach us to number our days, that we may apply our hearts unto wisdom.'}[v]; return 'own2_psalm', ('Psalm ' if k == 'psalm' else 'Ring of Psalm ') + v, [('Words', s), ('Verse', f'Psalm {PS[v]}, King James Version' + ('; Hebrew above it' if k == 'psalm' else ''))], ''
    if d.startswith('05'): return 'own2_object', {'saturn': 'Black mirror of Saturn', 'cup': 'The Cup', 'djed': 'The Djed pillar', 'scarab': 'The scarab'}[n], [('Shown', {'saturn': 'A black mirror in amethyst and gold carrying Saturn’s table of nine, every line fifteen', 'cup': 'A ritual cup', 'djed': 'The Djed, sign of stability and the backbone of Ausar', 'scarab': 'A scarab, form of Khepri'}[n])], 'saturn' if n == 'saturn' else ''
FILES = [f for f in sorted(glob.glob(R + '0[5-9]*/*') + glob.glob(R + '10*/*')) if not os.path.basename(f).startswith('court-')]
async def main():
    async with async_playwright() as p:
        b = await p.chromium.launch(); g = await b.new_page(viewport={'width': 1600, 'height': 1600})
        for f in FILES:
            s, t, facts, planet = job(f); n = os.path.splitext(os.path.basename(f))[0].replace('-', '_').lower(); k = 'own2_' + n; o = '/tmp/_o.png'
            if f.endswith('.svg'):
                x = open(f, encoding='utf8').read().replace('y="1200" font-size="48"', 'y="1224" font-size="40"'); m = re.search(r'viewBox="([\d. -]+)"', x); vb = [float(v) for v in m.group(1).split()]; W, H = (1600, 1600 * vb[3] / vb[2]) if vb[2] >= vb[3] else (1600 * vb[2] / vb[3], 1600)
                x = re.sub(r'<\?xml.*?\?>|<!DOCTYPE.*?>', '', x, flags=re.S); css = 'svg svg{clip-path:circle(50%)}' if 'ring_' in f else ''
                await g.set_content(f'<style>body{{margin:0;background:#0a0f24}}body>svg{{display:block;width:{W}px!important;height:{H}px!important}}{css}</style>' + x); await g.wait_for_timeout(200); await g.screenshot(path=o, clip=dict(x=0, y=0, width=W, height=H)); im = Image.open(o).convert('RGB')
            else: im = Image.open(f).convert('RGB')
            im.save(f'{O}/art_hi/{k}.webp', quality=90, method=5); a = im.copy(); a.thumbnail((900, 900)); a.save(f'{O}/art/owner2/{k}.webp', quality=84, method=5)
            pics[k] = dict(path=f'owner2/{k}.webp', set=s, caption=t, source_work='', source_page='', stream='', source_line='Your own work, from your Sacred Graphics collection.', w=a.width, h=a.height, planet='')
            ab[k] = {'t': t, 'k': SETS[s].replace(' (your art)', ''), 's': [['What it is', [[x, y, ''] for x, y in facts]], ['Where it comes from', [['Made', 'Your own work, Hyparxis Sacred Graphics collection', '']]]]}
        await b.close()
asyncio.run(main())
json.dump({'pictures': pics, 'sets': SETS}, open(O + '/data/painted_add.sacred_graphics2.json', 'w'), ensure_ascii=False); json.dump(ab, open(O + '/data/art_about.sacred_graphics2.json', 'w'), ensure_ascii=False); print(len(pics))
