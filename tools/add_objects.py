#!/usr/bin/env python3
"""Adds to makes.json the physical objects the older reading records hold under "objects" (talismans, amulets, pentacles, rings, tools), then writes the exact picture prompts.
Rows are as the records hold them. Lettering from these rows was not compared with the page image letter by letter, so none is marked sure. Run after gen_makes.py; safe to run again.
Usage: add_objects.py <records dir> <makes.json> <prompt out dir>"""
import json, sys, os, re, glob, collections
rec, mk, out = sys.argv[1:4]; src = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'gen_makes.py')).read()
TOXIC = eval(re.search(r'^TOXIC = (.*)$', src, re.M)[1]); D = json.load(open(mk)); rows = [r for r in D['makes'] if '@' not in r['id']]
def s(x): return re.sub(r'\s+', ' ', '; '.join(map(str, x)) if isinstance(x, list) else str(x if x is not None else '') if not isinstance(x, dict) else json.dumps(x, ensure_ascii=False)).strip()
def c(v): v = s(v); return '' if re.match(r'(not stated|none stated|none given|none$|n/a|unknown|not given|unspecified|see )', v, re.I) or not v else v
KIND = {'talisman': 'talisman', 'amulet': 'amulet', 'charm': 'amulet', 'pentacle': 'pentacle', 'ring': 'ring', 'lamen': 'lamen', 'tool': 'object', 'ritual tool': 'object', 'working tool': 'object', 'wand': 'object', 'weapon': 'object', 'garment': 'object', 'shield': 'object', 'object': 'object', 'other': 'object', 'seal': 'seal'}
seen = {(r['book'], r['thing'].lower()) for r in rows}; n0 = len(rows)
for f in sorted(glob.glob(f'{rec}/ARCHIVE-BOOK-*.json')) + sorted(glob.glob(f'{rec}/ARCHIVE-UPLD-2026C-0?.json')):
    m = re.match(r'ARCHIVE-(?:BOOK|UPLD)-([A-Z0-9]+-\d+)\.json$', os.path.basename(f))
    if not m: continue
    d = json.load(open(f)); b = m[1]
    for n, o in enumerate(d.get('objects') or [], 1):
        if not isinstance(o, dict): continue
        k = KIND.get(s(o.get('type')).lower()); mat = c(o.get('material')); name = c(o.get('name'))
        fig = '. '.join(t for t in (c(o.get('description')), c(o.get('figure')), c(o.get('engraving')), c(o.get('layout'))) if t)
        how = [re.sub(r'^\d+[.)]\s*', '', s(x)) for x in o['steps'] if s(x)] if isinstance(o.get('steps'), list) else ([c(o.get('steps'))] if c(o.get('steps')) else [])
        if not k or not mat or not name or (b, name.lower()) in seen or re.search(r'printed (image|page|sigil|seal|figure|in|as|on)|printed$|image in book|digital', mat, re.I) or len(fig) + len(' '.join(how)) < 30: continue
        seen.add((b, name.lower())); D['books'].setdefault(b, s(d.get('title'))); tox = bool(TOXIC.search(' '.join([name, mat] + how)))
        eth = '; '.join(t for t in (c(o.get('ethics_flag')), ('hazard: ' + c(o.get('hazard'))) if c(o.get('hazard')) else '', c(o.get('cautions')), 'hazard: names a poisonous plant or substance; shown so that you know what the book says, not offered step by step' if tox else '') if t)
        rows.append({'id': f'{b}@{n}', 'book': b, 'thing': name, 'kind': k, 'materials': mat, 'form': c(o.get('size_or_form') or o.get('size')), 'colours': c(o.get('colours')), 'figure': fig, 'inscription': '; '.join(t for t in (c(o.get('words')), c(o.get('inscription'))) if t), 'script': '', 'check': '', 'sure': False,
                     'when': c(o.get('timing')), 'how': how, 'consecration': [c(o.get('consecration'))] if c(o.get('consecration')) else [], 'use': '. '.join(t for t in (c(o.get('purpose')), c(o.get('how_used'))) if t), 'rule': '', 'substitute': '', 'page': s(o.get('page')), 'pic': '', 'flag': eth, 'apart': tox or bool(re.search(r'baneful|coerci|harm|curse', eth + ' ' + s(o.get('purpose')), re.I))})
D['makes'] = rows; json.dump(D, open(mk, 'w'), ensure_ascii=False)
print(len(rows) - n0, 'objects added;', len(rows), 'things in all;', dict(collections.Counter(r['kind'] for r in rows[n0:])))
# exact prompts: only standing objects with a named natural material and a figure or form
REAL = re.compile(r'gold|silver|copper|tin\b|lead\b|iron|steel|bronze|brass|electrum|mercury|metal|stone|marble|granite|lapis|jasper|agate|onyx|carnelian|crystal|quartz|obsidian|amethyst|emerald|ruby|sapphire|haematite|hematite|magnetite|wood|oak|hazel|ash\b|elder|cedar|ebony|almond|willow|ivory|bone|horn|wax|clay|glass|parchment|vellum|papyrus|leather|silk|linen', re.I)
P = [r for r in rows if r['kind'] in ('talisman', 'amulet', 'pentacle', 'ring', 'lamen', 'object', 'seal', 'furnishing', 'garment', 'image') and not r['apart'] and REAL.search(r['materials']) and len(r['figure'] + r['form']) > 60]
RULE = '''EXACT OBJECTS FROM YOUR BOOKS, for the best image model there is. Paste START HERE once, then one object at a time.

START HERE
Make ONE object, alone and whole, standing free on a plain dark ground with clear space on every side, as if it were to be scanned into a 3D world. Hyperrealistic and fully three-dimensional: real weight, thickness, edges, tool marks, true reflections of true materials, one soft temple light. Rich sacred craftsmanship like a museum's finest goldsmith and stone-carver, in the materials the line names. Follow every material, size, colour and part exactly; count them. "Our choice" is ours, not the book's. No people, hands, room, page, border, caption or glow without a source.
Writing: leave every place for letters, seals and signs smooth and clear; the true inscription is laid on afterwards from the book. Never invent a letter or sign.
'''
os.makedirs(out, exist_ok=True); [os.remove(x) for x in glob.glob(out + '/Exact_*.txt')]
by = collections.defaultdict(list); [by[r['kind']].append(r) for r in P]
for k, L in by.items():
    L.sort(key=lambda r: -len(r['figure'] + r['form'] + r['materials']) if r['how'] or r['consecration'] else 0)
    for i in range(0, len(L), 20):
        t = RULE
        for r in L[i:i + 20]:
            t += f"\n{r['id'].replace('#','_M').replace('@','_O')}  {r['thing']}  ({D['books'][r['book']]}, p. {r['page']})\nMaterial: {r['materials']}\n" + ''.join(f'{a}: {r[b]}\n' for a, b in (('Form and size', 'form'), ('Colours', 'colours'), ('The figure', 'figure')) if r[b]) + (f"Where the writing goes, left clear: {r['inscription'][:200]}\n" if r['inscription'] else '') + (f"For: {r['use'][:220]}\n" if r['use'] else '') + ('' if r['colours'] else 'Our choice: the natural colours of the material, with fine gold and lapis lazuli only on its stand.\n')
        open(f'{out}/Exact_{k}_{i // 20 + 1:02d}.txt', 'w').write(t)
print(len(P), 'exact prompts;', {k: len(v) for k, v in by.items()}, sum(bool(r['consecration']) for r in rows), 'things with a consecration')
