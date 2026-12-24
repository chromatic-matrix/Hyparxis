#!/usr/bin/env python3
"""Treasury intake: places returned pictures by their code (T01_..., M07_...), and lets a piece with an inscription in only when proj/treasury/checked.json
records that the inscription was read by eye and matches its manifest line exactly. Writes app-size pictures and thumbnails (kept out of Git with the rest
of core/build-assets) and treasury.json with each piece's sources. A retouch listed in checked.json is applied to the app's copy only.
Usage: intake.py <dir of returned pictures> <proj/treasury> <core/build-assets>"""
import json, sys, os, re, glob
from PIL import Image, ImageFilter
src, man, out, pack = sys.argv[1:5]   # full-size pictures go to the pack folder (art_hi/), small ones into the app
COLS = {'XV': 'Colour (King scale)', 'XL': 'Precious stone', 'XXXIX': 'Plant', 'XLII': 'Perfume', 'XLI': 'Magical weapon', 'XXXVIII': 'Animal'}
checked = json.load(open(f'{man}/checked.json')); pieces = {}
for f in sorted(glob.glob(f'{man}/treasury_batch_*.json')):
    for p in json.load(open(f)): pieces[p['code']] = dict(p, batch=int(re.search(r'_(\d+)\.json', f).group(1)))
os.makedirs(f'{out}/treasury/t', exist_ok=True); os.makedirs(f'{pack}/art_hi', exist_ok=True); rows, held = [], []
own = [p['own_file'] for p in pieces.values() if p.get('own_file') and os.path.exists(p['own_file'])]   # pictures taken straight from the owner's own books (facsimiles), not generated
for f in sorted(glob.glob(f'{src}/*.jpg') + glob.glob(f'{src}/*.png') + glob.glob(f'{src}/*.webp')) + sorted(own):
    m = re.match(r'([A-Z]\d\d)[_ .-]', os.path.basename(f))
    if not m or m.group(1) not in pieces: held.append((os.path.basename(f), 'no piece with this code')); continue
    code = m.group(1); p = pieces[code]; c = checked.get(code, {})
    words = [w for w in re.findall(r'[a-z]{4,}', p['title'].lower())]; fn = os.path.basename(f).lower()
    if words and not any(w in fn for w in words): held.append((os.path.basename(f), f'the file name does not name the piece {code} ({p["title"]}): the oracle decks use some of the same code letters')); continue
    if c.get('hold'): held.append((code, c['hold'])); continue
    if p.get('inscription') and not (c.get('ok') and c.get('read') == p['inscription']): held.append((code, 'inscription not yet checked, or it does not match')); continue
    im = Image.open(f).convert('RGB'); W, H = im.size
    for x0, y0, x1, y1 in c.get('retouch', []):
        box = (int(x0 * W), int(y0 * H), int(x1 * W), int(y1 * H)); patch = im.crop(box).filter(ImageFilter.GaussianBlur(26 if box[3] - box[1] > 160 else 20))
        e = min(40, patch.height // 6); bottom = patch.height if box[3] >= H - 2 else patch.height - e   # feathered on every side that does not reach the picture's edge
        mask = Image.new('L', patch.size, 0); mask.paste(255, (e, e, patch.width - e, bottom)); im.paste(patch, box, mask.filter(ImageFilter.GaussianBlur(max(4, e // 2))))
    big = im.copy(); big.thumbnail((2600, 2600) if p.get('own_file') else (1600, 1600), Image.LANCZOS); big.save(f'{pack}/art_hi/treasury_{code}.webp', 'WEBP', quality=84, method=4)
    th = im.copy(); th.thumbnail((760, 600), Image.LANCZOS); th.save(f'{out}/treasury/t/{code}.webp', 'WEBP', quality=76)
    group = 'Shrines of the Tree' if p.get('script') == 'Hebrew' else 'From the Greek formularies' if p.get('script', '').startswith('Greek') and code[0] == 'T' else {'G': 'Gods of Greece', 'O': 'The Orphic hymns', 'P': 'Steles of the Headless rite', 'V': 'Gods of the North', 'A': 'The Papyrus of Ani', 'R': 'As they were new', 'S': 'Things of the papyri', 'E': 'Gods of Egypt', 'M': 'Pyramids, megaliths and Egypt', 'N': 'Temples of the world', 'F': 'Furnishings, tools and the apothecary'}.get(code[0], 'Sacred things')
    facts = [[(COLS[k] + f', col. {k}') if k in COLS else k, v] for k, v in (p.get('facts') or {}).items()]
    rows.append({'code': code, 'title': p['title'], 'group': group, 'file': f'art_hi/treasury_{code}.webp', 'thumb': f'treasury/t/{code}.webp', 'inscription': p.get('inscription', ''), 'script': p.get('script', ''),
                 'direction': p.get('direction', ''), 'source': p.get('source', ''), 'facts': facts, 'facts_source': p.get('facts_source', 'Crowley, 777' if facts else ''), 'checked': ('Read letter by letter against the source line on ' + c['on']) if p.get('inscription') else '', 'note': c.get('retouch_note', ''), 'flag': p.get('flag', ''), 'shows': p.get('shows', ''), 'batch': p['batch'], 'facsimile': bool(p.get('own_file'))})
rows.sort(key=lambda r: (r['batch'], r['code']))
json.dump({'pieces': rows}, open(f'{out}/treasury.json', 'w'), ensure_ascii=False)
import zipfile, datetime
files = sorted(glob.glob(f'{pack}/art_hi/treasury_*.webp')); total = sum(os.path.getsize(f) for f in files); zp = os.path.abspath(f'{pack}/../Hyparxis-pack-treasury-1.zip')
with zipfile.ZipFile(zp, 'w', zipfile.ZIP_STORED) as z:
    z.writestr('pack.json', json.dumps({'id': 'treasury', 'title': 'The Treasury at full size', 'version': datetime.date.today().isoformat(), 'about': f'{len(files)} full-size pictures for the Treasury gallery. Without it the gallery shows the smaller pictures that come with the app.', 'files': len(files), 'bytes': total}))
    for f in files: z.write(f, 'art_hi/' + os.path.basename(f))
print(len(rows), 'pieces placed;', sum(os.path.getsize(out + '/' + r['thumb']) for r in rows) // 1024, 'KB in the app;', total // 1024, 'KB in the pack', zp, '; held back:', [h[0] for h in held])
