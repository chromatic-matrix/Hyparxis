"""Adds the third painted batch (Behenian stars, archangels, Hekate, Mesopotamian gods, great planet plates, the threshold) to art/painted2.json.
usage: gen_painted3.py <painted dir>   (idempotent; pictures resized to 1024 px long side, WebP q82)"""
import json, os, sys
from PIL import Image
P = sys.argv[1]; A = 'ui/src/main/assets/art/'; idx = json.load(open(A + 'painted2.json'))
SETS = {'behenian': 'Behenian fixed stars (Bodleian MS 52, after Crowhurst)', 'archangels': 'Archangels of the planets', 'hekate_month': 'Hekate by her epithets',
        'mesopotamian': 'Gods of Mesopotamia', 'great': 'Great plates and the threshold'}
meta = {e['key']: e for e in json.load(open(P + '/prompts_batch3.json'))}
def put(src, key, sub, e):
    im = Image.open(src).convert('RGB'); im.thumbnail((1024, 1024)); os.makedirs(A + 'painted2/' + sub, exist_ok=True)
    im.save(A + f'painted2/{sub}/{key}.webp', 'WEBP', quality=82); e.update(path=f'painted2/{sub}/{key}.webp', w=im.width, h=im.height); idx['pictures'][key] = e
n = 0
for f in sorted(os.listdir(P + '/batch3')):
    k = os.path.splitext(f)[0]; m = meta.get(k)
    if not m or not f.endswith(('.jpg', '.png')): continue
    s = m['set']; assert s in SETS, s; page = m.get('source_page', '')
    put(P + '/batch3/' + f, k, s, dict(set=s, caption=m['caption'], source_work=m['source_work'], source_page=page, stream=m.get('stream', ''),
        source_line='Painted from the description in ' + m['source_work'] + (', ' + page if page else ''), file=f)); n += 1
for f, cap in [('great_saturn.png', 'A great plate for Saturn'), ('great_jupiter.png', 'A great plate for Jupiter'), ('great_sun.png', 'A great plate for the Sun'),
               ('great_mercury.png', 'A great plate for Mercury'), ('hall_splash.png', 'The threshold of the temple')]:
    if os.path.exists(P + '/great/' + f):
        k = f[:-4]; put(P + '/great/' + f, k, 'great', dict(set='great', caption=cap + '.', source_work='', source_page='', stream='',
            source_line='Interface art painted for this app; the planet\'s traditional animals, plants and metals, no lettering', file=f)); n += 1
idx['sets'].update(SETS); json.dump(idx, open(A + 'painted2.json', 'w'), ensure_ascii=False, indent=0); print('placed', n, 'total', len(idx['pictures']))
