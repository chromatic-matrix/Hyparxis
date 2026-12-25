#!/usr/bin/env python3
"""The stories and beings of the mythology books, for the storytelling layer (owner, 24 Dec 2026: "I think we should add mythology and mysticism to
the app ... Storytelling is very important"). Reads the "myths" and "beings" lists the readers write (READER_BRIEF 4f) and writes myths.json.
A telling is the reader's restatement with the book's pages; nothing is added and nothing is taken out (owner, 24 Dec 2026: "you need the light and dark to see the whole picture ... yes keep the stories").
Usage: gen_myths.py <records dir> <out myths.json>"""
import json, sys, os, re, glob
# A telling whose source is not what it seems: said on the story itself, so it is never taken for old lore.
# Encyclopedias whose 'beings' are every headword: a being, but also a place, a book, an object or an idea. Marked so the app says so.
HEADWORD_BOOKS = {'M24MYT-266': '/home/claude/archive/mining/dennis_kinds.json'}
BEING_KINDS = {'angel', 'demon', 'spirit or creature', 'divine name or aspect', 'person', 'group of beings'}
PROVENANCE = {('M24AST-233', 'Creation: Eurynome, Rhea and Zeus'): " Not an ancient text: the book's own note 75 (pdf 348) says this telling comes from Robert Graves' novel The Golden Fleece."}
rec, out = sys.argv[1:3]
def bcj(x):
    """An entry whose own 'basis' line says it rests on the author's conjecture gets the badge too (Davies 1809, whose Flood theory runs through his readings)."""
    b = x.get('basis'); b = b if isinstance(b, str) else ''
    return [b[:1].upper() + b[1:]] if re.search(r'conjectur|own theory|his theory', b, re.I) else []
NOT = re.compile(r'suicid|self-harm|kills? (him|her|them)sel|hang(s|ed)? (him|her)self|took (his|her) own life', re.I)
def s(x): return '' if x is None else (x if isinstance(x, str) else json.dumps(x, ensure_ascii=False)).strip()
def lst(x): return [s(v) for v in x if s(v)] if isinstance(x, list) else ([s(x)] if s(x) else [])
def clean(t): return s(t)
books, stories, beings = [], [], []
for f in sorted(glob.glob(f'{rec}/ARCHIVE-BOOK-*.json')):
    if re.search(r'\.v\d', f): continue
    try: d = json.load(open(f))
    except Exception: continue
    if not d.get('myths') or not str(d.get('status', '')).startswith('complete'): continue
    b = os.path.basename(f)[13:-5]; n0 = len(stories)
    conj = {}
    for c in d.get('conjectures') or []:
        if isinstance(c, dict) and str(c.get('page', '')).strip().isdigit() and s(c.get('conjecture')): conj.setdefault(int(c['page']), []).append(clean(c['conjecture']))
    def cj(pg):
        """The author's own stated conjectures printed on the pages of this entry (owner, 24 Dec 2026: show them with a badge)."""
        nums = [int(x) for x in re.findall(r'\d+', str(pg))]; pages = set(nums)
        for m in re.finditer(r'(\d+)\s*[-\u2013]\s*(\d+)', str(pg)):
            if 0 < int(m.group(2)) - int(m.group(1)) < 40: pages |= set(range(int(m.group(1)), int(m.group(2)) + 1))
        return [t for p in sorted(pages) for t in conj.get(p, [])][:4]
    kinds = {}
    if b in HEADWORD_BOOKS and os.path.exists(HEADWORD_BOOKS[b]): kinds = json.load(open(HEADWORD_BOOKS[b]))
    for i, m in enumerate(d['myths']):
        if not isinstance(m, dict) or not s(m.get('title')): continue
        tell = clean(m.get('telling'))
        if len(tell) < 40: continue
        pr = [[s(x.get('thing')), s(x.get('page'))] if isinstance(x, dict) else [s(x), ''] for x in ([y.strip() for y in m['places_and_rites'].split(';') if y.strip() and y.strip().lower() not in ('none', 'not given', 'n/a', 'none given')] if isinstance(m.get('places_and_rites'), str) else m.get('places_and_rites') or [])]   # some records give one line of text here; until 25 Dec 2026 it was cut into single letters
        tell = tell + PROVENANCE.get((b, s(m['title'])), '')
        stories.append({'id': f'{b}#m{i}', 'b': b, 't': s(m['title']), 'k': s(m.get('kind')) or 'other', 'pg': s(m.get('pages') or m.get('page')), 'f': lst(m.get('figures')), 'tell': tell,
                        'mo': lst(m.get('motifs')), 'pr': [x for x in pr if x[0]], 'var': [clean(v) for v in lst(m.get('variants')) if clean(v)], 'cj': cj(m.get('pages') or m.get('page')) + bcj(m)})
    titles = {x['t'] for x in stories[n0:]}
    own = d.get('beings') or ([dict(x, other_names=x.get('others'), symbols_and_animals=x.get('symbols'), domain='; '.join(y for y in (s(x.get('people')), s(x.get('domain'))) if y), stories=[t for t in titles if s(x.get('name')) and s(x['name']).lower() in t.lower()]) for x in d.get('names') or [] if isinstance(x, dict)] if b in ('M24MYT-112', 'M24MYT-124') else [])   # two dictionaries list their beings under names
    for i, x in enumerate(own):
        if not isinstance(x, dict) or not s(x.get('name')): continue
        beings.append({'id': f'{b}#b{i}', 'b': b, 'n': s(x['name']), 'o': lst(x.get('other_names')), 'kin': clean(x.get('kin')), 'dom': clean(x.get('domain')), 'sym': s(x.get('symbols_and_animals')),
                       'st': [t for t in lst(x.get('stories')) if t in titles], 'pg': s(x.get('page') or x.get('pages')), 'app': clean(x.get('appearance')) if d.get('public_domain') else '', 'cj': cj(x.get('page') or x.get('pages')) + bcj(x), 'hw': (b in HEADWORD_BOOKS) and kinds.get(str(i)) not in BEING_KINDS, 'kd': kinds.get(str(i), '')})
    books.append({'id': b, 'title': s(d.get('title')), 'author': s(d.get('author')), 'n': len(stories) - n0, 'pd': bool(d.get('public_domain'))})
assert not [x['id'] for x in stories if len(x['pr']) > 4 and all(len(p[0]) == 1 for p in x['pr'])]
json.dump({'books': books, 'stories': stories, 'beings': beings}, open(out, 'w'), ensure_ascii=False, separators=(',', ':'))
print('stories', len(stories), 'beings', len(beings), 'books', [(x['id'], x['n']) for x in books], os.path.getsize(out) // 1024, 'KB')
