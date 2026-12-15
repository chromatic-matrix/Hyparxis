#!/usr/bin/env python3
"""Figure Atlas: exact figure crops from the owner's books (archive/mining/figures/*.json).
BUNDLE (public domain): the crop ships in the app. OWN_COPY (in copyright): only page + bbox ship; the app crops
from the owner's own file at runtime (My Library). Writes core/build-assets/figures.json (+ figures/ dir) and Magus copies."""
import json, glob, os, re, shutil
OUT_DIRS = ['core/build-assets', 'magus/src/main/assets']
rows = []
ENH = '/home/claude/archive/figures_enh'; ENHMAN = {}

for d in OUT_DIRS:
    shutil.rmtree(os.path.join(d, 'figures'), ignore_errors=True); os.makedirs(os.path.join(d, 'figures'), exist_ok=True)
for f in sorted(glob.glob('/home/claude/archive/mining/figures/*.json')):
    F = json.load(open(f)); aid = F['archive_id']; mode = F.get('rights_mode', 'OWN_COPY'); short = re.sub(r'^ARCHIVE-(BOOK-)?', '', aid)
    for g in F.get('figures', []):
        src = f"/home/claude/archive/figures/{aid}/{g['fid']}.webp"
        if not os.path.exists(src): continue
        asset = ''; enh = ''; note = ''; review = False
        if mode == 'BUNDLE':
            asset = f"figures/{short}/{g['fid']}.webp"
            for d in OUT_DIRS:
                os.makedirs(os.path.join(d, 'figures', short), exist_ok=True); shutil.copy(src, os.path.join(d, asset))
            esrc = f"{ENH}/{aid}/{g['fid']}.webp"; man = ENHMAN.setdefault(aid, (json.load(open(f"{ENH}/{aid}.json")) if os.path.exists(f"{ENH}/{aid}.json") else {}))
            if os.path.exists(esrc) and g['fid'] in man:
                m = man[g['fid']]; enh = f"figures/{short}/{g['fid']}.e.webp"
                note = '; '.join(m['steps']) + f"; {m['w']}x{m['h']} from {m['native'][0]}x{m['native'][1]}"; review = bool(m.get('review'))
                for d in OUT_DIRS: shutil.copy(esrc, os.path.join(d, enh))
        rows.append({'fid': g['fid'], 'aid': aid, 'title': F.get('title', ''), 'page': g['page'], 'bbox': g['bbox'], 'kind': g.get('kind', 'other'),
                     'caption': g.get('caption', ''), 'object': g.get('object_name', ''), 'entities': g.get('entities', []), 'purpose': g.get('purpose', ''),
                     'text': g.get('text_in_figure', ''), 'condition': g.get('condition', ''), 'mode': mode, 'asset': asset, 'enh': enh, 'enhNote': note, 'review': review, 'w': g.get('w', 0), 'h': g.get('h', 0)})
for d in OUT_DIRS:
    json.dump({'figures': rows}, open(os.path.join(d, 'figures.json'), 'w'), ensure_ascii=False, separators=(',', ':'))
print('figures', len(rows), 'bundled', sum(1 for r in rows if r['asset']), 'enhanced', sum(1 for r in rows if r['enh']), 'review', sum(1 for r in rows if r['review']))
