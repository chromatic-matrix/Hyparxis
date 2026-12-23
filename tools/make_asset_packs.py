#!/usr/bin/env python3
"""Builds the picture packs that used to be built into the app, from packs_src/<id>/ (each a tree of art/..., tarot/..., data/... paths as ui/Packs.kt takes them).
The app lists only pictures that are on the phone, so each pack is optional: without it the hall shows what it showed before those pictures existed.
Usage: make_asset_packs.py <out dir>"""
import json, os, sys, zipfile, datetime
out = sys.argv[1]; root = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'packs_src')
PACKS = {'tarot-upgraded': ('Golden Serpent, upgraded', 'The upgraded tarot pictures: every version of each of the 78 cards. Without it the tarot uses the first paintings.'),
         'painted-pictures': ('The painted pictures', 'The painted Moon mansions, decan faces, planets, gods, Orphic hymn pictures, Behenian stars, spheres and the rest. Without it those places show their text only.')}
for pid, (title, about) in PACKS.items():
    base = os.path.join(root, pid); files = sorted(os.path.join(d, f) for d, _, fs in os.walk(base) for f in fs)
    total = sum(os.path.getsize(f) for f in files); zp = os.path.join(out, f'Hyparxis-pack-{pid}-1.zip')
    with zipfile.ZipFile(zp, 'w', zipfile.ZIP_STORED) as z:
        z.writestr('pack.json', json.dumps({'id': pid, 'title': title, 'version': datetime.date.today().isoformat(), 'about': about, 'files': len(files), 'bytes': total}))
        for f in files: z.write(f, os.path.relpath(f, base).replace(os.sep, '/'))
    print(pid, len(files), 'files', total // 1048576, 'MB ->', zp)
