"""Commons plates (archive/media/commons, fetched by fetch_commons.py) -> core/build-assets/commons/*.webp + commons.json with licence and author per image."""
import json, os, sys
from PIL import Image
src, dst = sys.argv[1], sys.argv[2]; os.makedirs(dst, exist_ok=True)
man = json.load(open(os.path.join(src, 'commons.json'))); out = []
for i, m in enumerate(man):
    try:
        im = Image.open(os.path.join(src, m['file'])).convert('RGB'); im.thumbnail((1100, 1100))
        f = f'commons/{i:03d}.webp'; im.save(os.path.join(os.path.dirname(dst), f), 'WEBP', quality=74)
        out.append(dict(m, file=f, credit=f"{m['author'] or 'unknown'} · {m['licence']} · Wikimedia Commons"))
    except Exception as e: print('skip', m['file'], e)
json.dump({'images': out}, open(os.path.join(dst, 'commons.json'), 'w'), ensure_ascii=False)
print('plates', len(out))
