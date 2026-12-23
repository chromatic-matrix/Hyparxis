#!/usr/bin/env python3
"""Damon Brand's forty-nine Enochian rites (Success Magick with Enochian Rituals, ARCHIVE-BOOK-ENO-0026) for the course screen.
The data comes from the reading record: names and words exactly as printed, the steps restated. The sigil of each rite is taken as a picture from the
owner's own copy of the book, for his own use inside the app (owner, 23 Dec 2026): it is written to core/build-assets, which is not in Git, and is never
redrawn or described. Usage: gen_brand_rites.py <records dir> <queue.json> <lib dir> <out dir (core/build-assets)>"""
import json, sys, os, io, re
import fitz
from PIL import Image
rec, queue, lib, out = sys.argv[1:5]
d = json.load(open(f'{rec}/ARCHIVE-BOOK-ENO-0026.json'))
q = json.load(open(queue)); q = q if isinstance(q, list) else q.get('queue', q)
path = os.path.join(lib, [x for x in q if x['id'] == 'ARCHIVE-BOOK-ENO-0026'][0]['path']); doc = fitz.open(path)
os.makedirs(f'{out}/brand_sigils', exist_ok=True)
def s(x): return re.sub(r'\s+', ' ', str(x if x is not None else '')).strip()
rites = []; R = d['rituals']; assert len(R) == 49, len(R)
for n, r in enumerate(R, 1):
    pg = int((r.get('sigil') or {}).get('page') or 0); assert pg, r['name']
    ims = doc[pg - 1].get_images(full=True); assert ims, (r['name'], pg)
    x = max(ims, key=lambda i: i[2] * i[3]); im = Image.open(io.BytesIO(doc.extract_image(x[0])['image'])).convert('RGB')
    if max(im.size) > 1100: im.thumbnail((1100, 1100), Image.LANCZOS)
    im.save(f'{out}/brand_sigils/r{n:02d}.webp', 'WEBP', quality=88)
    np_ = r.get('named_powers') or {}
    powers = []
    for k, label in (('god_name', 'God name'), ('divine_names', 'Divine names'), ('aethyr', 'Aethyr'), ('angel_groups', 'Angels'), ('watchtower', 'Watchtower'), ('key', 'Key'), ('source_table', 'From')):
        v = np_.get(k)
        if v: powers.append([label, ', '.join(map(str, v)) if isinstance(v, list) else (s(np_.get('aethyr_number')) + ' Aethyr, ' + s(v) if k == 'aethyr' and np_.get('aethyr_number') else s(v))])
    for a in np_.get('angels') or []: powers.append([s(a.get('class')) or 'Angel', s(a.get('name')) + (f" ({s(a.get('sigil_side'))} of the sigil)" if a.get('sigil_side') else '')])
    sp = (r.get('spoken') or [{}])[0]
    rites.append({'n': n, 'name': s(r['name']), 'purpose': s(r.get('purpose')), 'pages': s(r.get('pages')), 'timing': s(r.get('timing')), 'say': s(r.get('preparation')), 'powers': powers, 'steps': [s(x) for x in r.get('steps') or []],
                  'call_page': s(sp.get('page')), 'call_opens': s(sp.get('opening_words')), 'closing': s(r.get('closing')), 'why': s(r.get('why')), 'sigil': f'brand_sigils/r{n:02d}.webp', 'sigil_page': pg})
rules = [{'topic': s(x.get('topic')), 'rule': s(x.get('rule')), 'page': s(x.get('page'))} for x in d.get('design_rules') or []]
json.dump({'book': 'Damon Brand, Success Magick with Enochian Rituals', 'rites': rites, 'rules': rules, 'safety': [s(x) for x in d.get('safety') or []]}, open(f'{out}/brand_rites.json', 'w'), ensure_ascii=False)
print(len(rites), 'rites;', len(rules), 'rules;', sum(os.path.getsize(f'{out}/brand_sigils/{f}') for f in os.listdir(f'{out}/brand_sigils')) // 1024, 'KB of sigil pictures;', len({r['sigil_page'] for r in rites}), 'distinct pages')
