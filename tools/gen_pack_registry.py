#!/usr/bin/env python3
"""The packs this version of the app knows of, read from the built zips, so the app can say plainly which are not on the phone and what each brings.
Usage: gen_pack_registry.py <dir with the zips> <out packs_known.json>"""
import json, sys, os, zipfile
src, out = sys.argv[1], sys.argv[2]
WITHOUT = {'tarot-upgraded': 'the tarot uses the first paintings', 'painted-pictures': 'the Moon mansions, decans, planets and gods show their text without the paintings', 'treasury': 'the Treasury shows its smaller pictures',
           'book-figures': 'the Making Bench describes each figure but cannot show the book\'s own drawing', 'oracle-deck': 'your own oracle deck does not open from the Oracle', 'seals': 'you have no seal to wear', 'oracle-painted-2': 'the Names and Faces decks show their drawn faces for those cards', 'flow-new': 'the Flow pictures that were not yet in the app are absent from the galleries', 'flow-to-judge': 'the doubtful Flow pictures set aside for you to judge are absent (that is the choice by default)', 'oracle-names': 'those oracle cards show their drawn faces', 'letters-e-n': 'the upgraded capitals E and N are absent and the first letters are shown', 'chosen-visions': 'the chosen tablets, statues and visions are absent from the galleries', 'chosen-scenes': 'the chosen scenes from the myths are absent from the galleries', 'month-seals': 'the Making Bench shows these seals without their pictures', 'stone-tarot': 'your stone tarot is not among the decks', 'living-amulets-2': 'the second set of gold amulets is not shown', 'planet-shrines': 'the five planet statues are not shown', 'living-hexagrams': 'the twelve gold hexagram amulets are not shown', 'star-gems-and-seals': 'the star gems and the seals of the night angels are not shown', 'sacred-objects': 'the engraved kameas, psalm amulets, rings and star gems are absent from the galleries', 'made-from-the-books': 'things a book describes in words only show their description without a picture'}
# The packs made before the slimming: found by file name, since their ids were given before the naming rule. The first of each pair is what the app shows without it.
OLDER = {'best-of-flow-1': ('the new versions of the app\'s own art (the upgraded decans, mansions, planets, gods, pieces and plates) and the best Flow pictures are absent, and the first pictures are shown', True),
         'flow-tarot-more-1': ('the extra Flow versions of the tarot cards are absent', False), 'flow-rest-1': ('the other Flow pictures, part 1, are absent from the galleries', False),
         'flow-rest-2': ('the other Flow pictures, part 2, are absent from the galleries', False), 'flow-rest-3': ('the other Flow pictures, part 3, are absent from the galleries', False),
         'flow-films-1': ('the moving backgrounds and films are absent', False), 'first-flow': ('the first twelve Flow pictures and two films are absent', False),
         'spirits-and-iching': ('the painted spirits and I Ching pictures are absent', False), 'your-sacred-graphics-1': ('your own Sacred Graphics, first set, are absent', False),
         'your-sacred-graphics-2': ('your own Sacred Graphics, second set, are absent', False), 'art-full-1': ('paintings and plates open at screen size and cannot be zoomed to full detail', False)}
ESSENTIAL = {'tarot-upgraded', 'painted-pictures', 'treasury'}
rows = []
for pid, why in WITHOUT.items():
    f = f'Hyparxis-pack-{pid}-1.zip'; z = zipfile.ZipFile(os.path.join(src, f)); m = json.loads(z.read('pack.json'))
    assert m['id'] == pid, (pid, m['id'])
    rows.append({'id': pid, 'title': m['title'], 'file': f, 'files': sum(1 for n in z.namelist() if not n.endswith('/')) - 1, 'bytes': sum(i.file_size for i in z.infolist()), 'without': why, 'essential': pid in ESSENTIAL})
for name, (why, ess) in OLDER.items():
    f = f'Hyparxis-pack-{name}.zip'; p = os.path.join(src, f)
    if not os.path.exists(p): print('not built here, left out of the list:', f); continue
    z = zipfile.ZipFile(p); m = json.loads(z.read('pack.json'))
    rows.append({'id': m['id'], 'title': m['title'], 'file': f, 'files': sum(1 for n in z.namelist() if not n.endswith('/')) - 1, 'bytes': sum(i.file_size for i in z.infolist()), 'without': why, 'essential': ess})
assert len({r['id'] for r in rows}) == len(rows)
json.dump({'packs': rows}, open(out, 'w'), ensure_ascii=False); print([(r['id'], r['files'], r['bytes'] // 1048576) for r in rows])
