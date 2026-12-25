"""What the oracle deck's reading table works from (owner, 25 Dec 2026: "a more robust divination system similar to my tarot system"):
  flowdeck_ties.json      planet, element, sign, sphere, number, tone and motion of each card, with where each was read
  flowdeck_evidence.json  numbered book lines for each card, in the tarot reader's format
  oracle_spreads.json     every spread of his books that needs no suits, with the page; and the books' advice on asking
Usage: build_desk.py <deck dir> <records dir> <cards.json> <assets dir>"""
import json, glob, re, sys, collections
deck, rec, cardsf, out = sys.argv[1:5]
def J(p): return json.load(open(p))
def dump(o, n): json.dump(o, open(f'{out}/{n}', 'w'), ensure_ascii=False, separators=(',', ':'))
cards = J(cardsf)['cards']; ids = {c['id'] for c in cards}; ties = J(deck + '/ties.json'); mean = {}
for f in sorted(glob.glob(deck + '/meanings_*.json')):
    for m in J(f): mean[m['id']] = m
as_list = lambda v: v if isinstance(v, list) else ([] if v in (None, '') else [v])
T = {}
for i in ids:
    t = ties.get(i, {}); r = {k[0:2]: as_list(t.get(k)) for k in ('planet', 'element', 'sign')}
    r = {'p': as_list(t.get('planet')), 'e': as_list(t.get('element')), 's': as_list(t.get('sign'))}
    if t.get('sphere'): r['k'] = int(as_list(t['sphere'])[0])
    if t.get('number') not in (None, ''):
        try: r['n'] = int(t['number'])
        except Exception: pass
    r['t'] = t.get('tone', 'mixed'); r['m'] = t.get('motion', 'still'); r['b'] = {k: v for k, v in (t.get('basis') or {}).items()}; T[i] = {k: v for k, v in r.items() if v not in ([], {})}
assert all(set(v.get('p', [])) <= {'Saturn', 'Jupiter', 'Mars', 'Sun', 'Venus', 'Mercury', 'Moon'} and set(v.get('e', [])) <= {'Fire', 'Water', 'Air', 'Earth', 'Spirit'} for v in T.values())
dump(T, 'flowdeck_ties.json')
# ---- evidence: the card's own words, the composed meaning, and the lines of the books it was composed from
titles = J(deck + '/book_titles.json'); by = collections.defaultdict(list)
for l in open(deck + '/lookup.tsv', errors='replace'):
    p = l.rstrip('\n').split('\t')
    if len(p) >= 5: by[p[0]].append(p[1:5])
books = [{'id': 'CARD', 't': 'Written on your card', 'tr': ''}, {'id': 'DECK', 't': "The app's meaning for this card", 'tr': 'composed from your books'}]; ix = {}
def bk(b):
    if b not in ix: ix[b] = len(books); books.append({'id': b, 't': titles.get(b, b).split(':')[0][:70], 'tr': ''})
    return ix[b]
STOP = set('the and of for with from card stone god goddess lord king spirit'.split()); ev = {}; n = 0; names = collections.Counter(c['title'] for c in cards)
for c in cards:
    m = mean.get(c['id'], {}); rows = [[0, 'title', c['title'] + (': ' + c['sub'] if c['sub'] else ''), '']]
    if m.get('meaning'): rows.append([1, 'meaning', m['meaning'] + (' Its gift: ' + m['light'] if m.get('light') else ''), ''])
    if m.get('shadow'): rows.append([1, 'reversed', m['shadow'], ''])
    toks = {w for w in re.findall(r"[a-zà-ÿ']{4,}", (c['title']).lower())} - STOP; seen = set()
    for s in m.get('sources') or []:
        b = s.get('book'); pg = str(s.get('page', '')).replace('p.', '').strip()
        if b not in titles: continue
        cand = [r for r in by[b] if str(r[3]).replace('p.', '').strip() == pg]; hit = [r for r in cand if toks & set(re.findall(r"[a-zà-ÿ']{4,}", (r[1] + ' ' + r[2]).lower()))] or (cand if len(cand) <= 2 else [])
        for r in hit[:4]:
            t = f'{r[1]}: {r[2]}'.strip()
            if t in seen: continue
            seen.add(t); rows.append([bk(b), 'meaning', t[:600], pg]); n += 1
    ev[c['title'] if names[c['title']] == 1 else c['title'] + ' (' + c['id'] + ')'] = rows
dump({'books': books, 'cards': ev, 'differ': {}}, 'flowdeck_evidence.json')
# ---- spreads
S = []; seen = set(); SKIP = re.compile(r'78-card|Mathers|Lost object: hunt|Kitten|design example|Herbal layout|manuscript|Aces', re.I)
def add(book, name, purpose, when, pos, page, rules='', order='', diagram=True):
    for i, p in enumerate(pos): p['l'] = p['l'].strip() if p['l'].strip() not in ('', 'None') else (re.split(r'[?.,;]', p['a'])[0].strip()[:38] or f'Card {i + 1}')   # a place the book leaves without a name takes its question
    k = (name.lower(), tuple(p['l'].lower() for p in pos))
    if k in seen or not pos or len(pos) > 25: return
    seen.add(k); S.append({'id': f'{book}:{len(S)}', 'n': name, 'for': purpose or '', 'when': when or '', 'p': pos, 'b': titles.get(book, book).split(':')[0], 'pg': str(page), 'r': rules or '', 'o': order or '', 'd': diagram})
for f in sorted(glob.glob(rec + '/ARCHIVE-BOOK-*.json')):
    d = J(f); b = re.search(r'ARCHIVE-BOOK-(.+)\.json', f)[1]
    if d.get('title') and b not in titles: titles[b] = d['title'] if isinstance(d['title'], str) else b
    for s in d.get('spreads') or []:
        if not isinstance(s, dict) or s.get('tarot_only') or SKIP.search(s.get('name', '')): continue
        pos = [{'l': str(p.get('label') or p.get('n')), 'a': str(p.get('asks') or ''), 'x': float(p.get('x') or 0), 'y': float(p.get('y') or 0)} for p in s.get('positions') or []]
        add(b, re.sub(r'^\d+ (?=[A-Z])', '', s['name'].replace(' (name is the reader\'s)', '')), s.get('purpose'), s.get('when_to_use'), pos, s.get('page'), str(s.get('rules') or ''), str(s.get('reading_order') or ''), 'no diagram' not in str(s.get('layout', '')).lower())
    for s in (d.get('tarot_spreads') or []) if b == 'DIV-0008' else []:
        pos = [{'l': re.sub(r'^\d+\s*', '', str(p.get('position'))), 'a': str(p.get('asks') or ''), 'x': float(i % 4), 'y': float(i // 4)} for i, p in enumerate(s.get('positions') or []) if isinstance(p, dict)]
        add(b, s['name'], s.get('purpose'), s.get('theme'), pos, s.get('page'), diagram=False)
    if b == 'DIV-0024':
        for t, nm, pu in (('Healing tarot spread', 'Healing', 'Being gentle with yourself and moving through a hard time'), ('New deck getting', 'Getting to know the deck', 'What this deck is like and how to work with it')):
            tb = next(x for x in d['tables'] if str(x.get('name')).startswith(t)); add(b, nm, pu, '', [{'l': re.split(r'[?.,]', r[1])[0][:38], 'a': r[1], 'x': float(i % 4), 'y': float(i // 4)} for i, r in enumerate(tb['rows'])], tb['page'].replace('pdf ', ''), diagram=False)
# ---- a layout for every day of the year (Graham, 365 Tarot Spreads): the date, what the book ties to it, and its own index headings
for s in J(f'{rec}/ARCHIVE-BOOK-DIV-0022.json')['day_spreads']:
    pos = [{'l': str(p['label']), 'a': str(p.get('asks') or ''), 'x': float(p.get('x') or 0), 'y': float(p.get('y') or 0)} for p in s['positions']]; k = len(S); seen.discard((s['name'].lower(), tuple(p['l'].lower() for p in pos)))
    add('DIV-0022', re.sub(r'\s+Spread$', '', s['name']), s.get('purpose'), ', '.join(s.get('categories') or []), pos, s.get('page'), s.get('extra') or '', '', bool(s.get('figure_pages')))
    if len(S) > k: S[-1]['day'] = f"{s['month']:02d}-{s['day']:02d}"; S[-1]['oc'] = s.get('occasion') or ''
print('day layouts', sum('day' in s for s in S))
ask = []
for b in ('M24MYT-076', 'M24AST-175', 'DIV-0029', 'DIV-0028', 'DIV-0005', 'UPL13-013', 'DIV-0034', 'DIV-0027', 'DIV-0007', 'DIV-0021', 'UPL13-012'):
    try: d = J(f'{rec}/ARCHIVE-BOOK-{b}.json')
    except Exception: continue
    for q in d.get('question_advice') or []: ask.append({'a': q.get('advice', ''), 'f': q.get('before') or '', 't': q.get('after') or '', 'b': titles.get(b, b).split(':')[0], 'pg': str(q.get('page', '')), 's': q.get('source') or ''})
try:
    for r in next(x for x in J(f'{rec}/ARCHIVE-BOOK-DIV-0024.json')['tables'] if str(x.get('name')).startswith('Question reframes'))['rows']: ask.append({'a': 'Turn a will-I question into one you can act on', 'f': r[0], 't': r[1], 'b': titles['DIV-0024'].split(':')[0], 'pg': '85', 's': ''})
except StopIteration: pass
dump({'spreads': S, 'ask': ask}, 'oracle_spreads.json')
print(len(T), 'ties;', len(ev), 'cards with', n, 'book lines;', len(S), 'spreads', collections.Counter(s['b'] for s in S), len(ask), 'advice', 'no book line:', sum(1 for r in ev.values() if len(r) <= 3))
