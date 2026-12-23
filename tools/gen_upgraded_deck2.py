"""Second choice of the upgraded deck (23 Dec 2026): the judged best of the owner's own upgrades comes first, other good ones and the earlier pictures stay as versions. Private pictures, git-ignored.
usage: python3 tools/gen_upgraded_deck2.py   (reads /home/claude/flow2/judge/cards*.json; keeps a copy of the first deck in /home/claude/flow2/gsu_v1)"""
import json, os, shutil, glob
from PIL import Image
D = '/home/claude/flow2/judge'; OUT = 'arcana/src/main/assets/tarot/gsu'; OLD = '/home/claude/flow2/gsu_v1'
if not os.path.exists(OLD): shutil.copytree(OUT, OLD)
cards = json.load(open(f'{D}/cards.json')); J = {x['card']: x for i in (1, 2) for x in json.load(open(f'{D}/cards_{i}.out.json'))}; old = json.load(open(f'{OLD}/deck.json')); assert len(J) == 78 == len(old)
WRONG = {('eight_of_swords', 1)}                       # the earlier second picture shows nine swords
for f in glob.glob(OUT + '/*'): os.remove(f)
j = {}; n = 0
for c, x in sorted(J.items()):
    new = {e['k']: e for e in cards[c]['new']}; order = []
    for p in [x['first']] + list(x.get('also') or []):
        p = str(p).strip(); order.append(('new', p) if p in new else ('old', int(p.split()[-1]) - 1) if p.split()[-1].isdigit() else ('old', 0))
    order += [('old', i) for i in range(len(old[c])) if (c, i) not in WRONG]; seen = set(); files = []
    for kind, k in order:
        if (kind, k) in seen or (kind == 'old' and (c, k) in WRONG): continue
        seen.add((kind, k)); first = not files; f = c + ('' if first else f'~{len(files) + 1}') + '.webp'
        if kind == 'new':
            e = new[k]; im = Image.open(e['file']).convert('RGB')
            if e['squeeze'] < .97: im = im.resize((round(im.width / e['squeeze']), im.height), Image.LANCZOS)
            note = ('Changed from the original: ' + x['changes']) if first else ('' if not (x.get('candidates') or {}).get(k) else 'Seen when compared: ' + x['candidates'][k])
        else: im = Image.open(f'{OLD}/{old[c][k]["file"]}').convert('RGB'); note = old[c][k].get('note', '')
        if first: im.save(f'{OUT}/{f}', quality=88, method=6)
        else: im.thumbnail((1200, 1200) if kind == 'new' else (1000, 1000), Image.LANCZOS); im.save(f'{OUT}/{f}', quality=82 if kind == 'new' else 78, method=6)
        files.append({'file': f, 'note': note}); n += 1
    j[c] = files
json.dump(j, open(f'{OUT}/deck.json', 'w'), ensure_ascii=False); print(len(j), 'cards', n, 'pictures', sum(os.path.getsize(p) for p in glob.glob(OUT + '/*')) // 1048576, 'MB')
