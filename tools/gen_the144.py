"""Sydan Moone, "The 144 of the Left & Right Hand of God" (2021), the owner's copy: 72 pairs, each a Goetia seal with its
enn (left page) and a Shem ha-Mephorash seal with its psalm verse in Hebrew transliteration (right page).
Pairing and page numbers come from the book's own contents (pdf pp. 152-154): Goetia on even pages 8-150, the Shem angel
on the following odd page. Writes core/build-assets/the144/{g,s}_NN.webp and the144.json. Private use (owner ruling:
seals and spirits may be reproduced for private use); build assets are git-ignored."""
import json, os, re, subprocess, sys, tempfile
from PIL import Image
pdf, out = sys.argv[1], sys.argv[2]
os.makedirs(os.path.join(out, 'the144'), exist_ok=True)
def text(p):
    t = subprocess.run(['pdftotext', '-f', str(p), '-l', str(p), '-layout', pdf, '-'], capture_output=True, text=True).stdout
    lines = [l.strip() for l in t.splitlines() if l.strip() and not re.fullmatch(r'\d+', l.strip())]
    return ' '.join(lines)
toc = subprocess.run(['pdftotext', '-f', '152', '-l', '154', '-layout', pdf, '-'], capture_output=True, text=True).stdout
pairs = [(int(m.group(1)), m.group(2), m.group(3)) for m in re.finditer(r'^\s*(\d+)\s+(\S+)\s+(\S+)\s*$', toc, re.M)]
pairs = sorted({p[0]: p for p in pairs if 8 <= p[0] <= 150 and p[0] % 2 == 0}.values())
if len(pairs) != 72: sys.exit(f'contents gives {len(pairs)} pairs, expected 72')
items = []
with tempfile.TemporaryDirectory() as tmp:
    for k, (pg, goetia, shem) in enumerate(pairs, 1):
        if pg != 6 + 2 * k: sys.exit(f'pair {k} on page {pg}, expected {6 + 2 * k}')
        for side, page in (('g', pg), ('s', pg + 1)):
            subprocess.run(['pdfimages', '-f', str(page), '-l', str(page), '-j', pdf, os.path.join(tmp, f'{side}{k}')], check=True)
            imgs = sorted(f for f in os.listdir(tmp) if f.startswith(f'{side}{k}-'))
            if len(imgs) != 1: sys.exit(f'page {page}: {len(imgs)} images')
            im = Image.open(os.path.join(tmp, imgs[0])).convert('L'); im.thumbnail((520, 520))
            im.save(os.path.join(out, 'the144', f'{side}_{k:02d}.webp'), 'WEBP', quality=82)
            for f in imgs: os.remove(os.path.join(tmp, f))
        enn, psalm = text(pg), text(pg + 1)
        items.append({'n': k, 'goetia': goetia, 'shem': shem, 'enn': enn, 'psalm_translit': psalm, 'goetia_page': pg, 'shem_page': pg + 1,
                      'enn_names_spirit': goetia.lower()[:4] in enn.lower().replace('’', "'").replace("'", '')})
json.dump({'source': 'Sydan Moone, The 144 of the Left & Right Hand of God (2021), owner\'s copy; text and images by the author',
           'rights': 'in copyright; reproduced for the owner\'s private use only (owner ruling: seals, sigils and spirits may be reproduced for private use)',
           'note': 'Pairing is the author\'s own (Goetia n with Shem angel n). Enns are the author\'s; psalm verses are given only in the author\'s Hebrew transliteration.',
           'items': items}, open(os.path.join(out, 'the144.json'), 'w', encoding='utf-8'), ensure_ascii=False, indent=0)
print('pairs', len(items), 'enn names its spirit:', sum(i['enn_names_spirit'] for i in items))
