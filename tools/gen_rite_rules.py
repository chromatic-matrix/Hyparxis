"""The rules, whole workings and purpose tables that the rite designer builds from, gathered from every mined record that carries "design_rules".
usage: python3 -I tools/gen_rite_rules.py <records dir> <out json>
Each rule is filed under the methods it speaks of (CANDLE, CORD, PRAYER, PSALM, TALISMAN, AMULET, SQUARE, SIGIL, INCENSE, WASH, MEDITATION, HYMN) and the general heads
RITE (how a rite is built), TIMING, ETHICS, REMAINS, STONE. Whole rituals and spells with their steps are filed the same way; those the reader marked baneful or
coercive keep the mark (the designer never proposes them). Purpose rows: every table row of those books that ties a named thing (oil, blend, colour, fabric, herb, ink,
candle shape) to a purpose."""
import sys, json, glob, os, re, collections
rec, out = sys.argv[1:3]
M = [('CORD', r'\bknot|cord|braid|thread|\bbead|string|fib(er|re)|macram'), ('CANDLE', r'candle|wick|taper|flame|snuff|\bburn'), ('INCENSE', r'incense|censer|charcoal|\boils?\b|anoint|dress|blend|perfume|scent'),
     ('WASH', r'\bbath|wash|lustrat|ablution|cleans'), ('PRAYER', r'chant|rhyme|petition|declar|prayer|words|affirm|statement|speak|spoken|incantat|wording|intention'), ('PSALM', r'psalm'), ('HYMN', r'hymn|offering|libation'),
     ('TALISMAN', r'talisman|charge|consecrat'), ('AMULET', r'amulet|pouch|charm bag|carry|wear'), ('SQUARE', r'magic square|kamea'), ('SIGIL', r'sigil|symbol|written|inscri|carv|alphabet|rune'), ('MEDITATION', r'visuali[sz]|meditat|trance|imagin'),
     ('RITE', r'ritual|\brites?\b|circle|raising|raise power|power rais|ground|closing|opening|stages|construct|altar|quarter|invocation|banish|compose|structure|template|omit|each part|order of|spell (build|fram|compos|struct)|casting|steps|frame'), ('TIMING', r'moon|phase|weekday|\bday\b|\bdays\b|hour|season|sabbat|timing|waxing|waning'),
     ('ETHICS', r'ethic|harm|consent|coerc|never|must not|forbid|beneficiar|permission'), ('REMAINS', r'remains|dispos|bury|buried|leftover|ashes|afterward|keep or|release'), ('STONE', r'stone|crystal|gem|metal')]
TOPIC_ONLY = {'RITE', 'TIMING', 'ETHICS', 'REMAINS', 'STONE', 'SIGIL', 'AMULET', 'TALISMAN', 'MEDITATION'}   # heads too loose to trust on a word in the body of a rule
def methods(text, topic=None):
    """By the rule's own topic first; the body of the rule adds only the concrete methods. A knot candle is a candle, not a cord."""
    if topic is None: return [m for m, rx in M if re.search(rx, text.lower())]
    tp, t = topic.lower(), text.lower(); ms = [m for m, rx in M if re.search(rx, tp)]
    ms += [m for m, rx in M if m not in ms and m not in TOPIC_ONLY and re.search(rx, t)]
    if 'CORD' in ms and re.search(r'candle', tp + ' ' + t) and not re.search(r'cord|thread|string|braid', tp + ' ' + t): ms.remove('CORD')
    if 'ETHICS' in ms and 'no never' in t: ms.remove('ETHICS')
    if 'ETHICS' in ms and re.search(r'must not omit|never omit', topic.lower()): ms.remove('ETHICS'); ms.append('RITE') if 'RITE' not in ms else None   # a rule of construction, not of conduct
    return ms
def short(t): return re.sub(r'\s*[:(\[].*$', '', t or '').strip()[:60] or (t or '')[:60]
def page(x): p = x.get('page') or x.get('pages') or ''; return re.sub(r'[\[\]]', '', str(p))
rules, works, purpose = [], [], []; books = []
for f in [x for x in sorted(glob.glob(os.path.join(rec, '*.json'))) if '.lexicon.' not in x and '.proofed.' not in x]:
    if re.search(r'\.v\d+\.json$', f): continue
    try: d = json.load(open(f))
    except Exception: continue
    if not isinstance(d, dict) or not d.get('design_rules'): continue
    aid = d.get('archive_id') or os.path.basename(f)[:-5]; bk = short(d.get('title', aid)); books.append(bk)
    for x in d['design_rules']:
        if not isinstance(x, dict) or not x.get('rule'): continue
        ms = methods(x['rule'], str(x.get('topic', '')))
        tm = [m for m, rx in M if re.search(rx, str(x.get('topic', '')).lower())]
        if 'Rune' in bk: ms = ['RUNE']
        elif not ms: ms = {'Cord Magic': ['CORD'], 'General Instructions For Using Ritual Candles': ['CANDLE']}.get(bk, ['STONE'] if 'Cunningham' in bk else ['INCENSE'] if 'Incense' in bk else ['RITE'])
        rules.append({'m': ms, 't': [m for m in tm if m in ms], 'topic': str(x.get('topic', '')).strip(), 'rule': re.sub(r'\s+', ' ', x['rule']).strip(), 'why': (str(x.get('why') or '').strip() if str(x.get('why') or '').strip().lower() not in ('not stated', 'none stated', '') else ''), 'book': bk, 'id': aid, 'page': page(x)})
    for kind in ('rituals', 'spells'):
        for x in d.get(kind) or []:
            if not isinstance(x, dict): continue
            steps = [re.sub(r'\s+', ' ', str(s)).strip() for s in (x.get('steps') or []) if str(s).strip()]
            if len(steps) < 2: continue
            mat = x.get('materials'); mat = ', '.join(map(str, mat)) if isinstance(mat, list) else str(mat or '')
            ms = methods(' '.join([str(x.get('name', '')), str(x.get('method', '')), mat, str(x.get('purpose') or x.get('purpose_category') or '')]))
            haz = x.get('hazard'); haz = ', '.join(haz) if isinstance(haz, list) else ''
            works.append({'m': ms or ['RITE'], 'name': str(x.get('name', '')).strip(), 'purpose': str(x.get('purpose') or x.get('purpose_category') or '').strip(), 'timing': (str(x.get('timing') or '') if 'none stated' not in str(x.get('timing') or '').lower() else ''),
                          'materials': mat, 'steps': steps, 'book': bk, 'id': aid, 'page': page(x), 'flag': bool(str(x.get('ethics_flag') or '').strip() not in ('', 'None')), 'hazard': haz})
    if aid.endswith('HRB-0003'): continue   # the stones reach the designer through the Stones deck
    for x in d.get('correspondences') or []:
        if not isinstance(x, dict): continue
        k = str(x.get('key', '')); e = str(x.get('entity', '')); v = re.sub(r'\s+', ' ', str(x.get('value', ''))).strip()
        if re.search(r'^angel by purpose$|^need -> angel', k) and e and v: purpose.append({'kind': 'Angel', 'name': e if k.startswith('angel') else v, 'use': v if k.startswith('angel') else e, 'book': bk, 'page': page(x)}); continue   # a table of angels by need
        if not re.search(r'purpose|magical use|^use|candle formula|colour; purpose|correspondences|^magic$|properties|^meaning$', k) or ':' not in e or not v: continue
        kind, name = [s.strip() for s in e.split(':', 1)]
        if kind in ('Tarot', 'Chakra', 'Sephirah', 'Hour chart', 'Sign', 'Planet', 'Element'): continue
        purpose.append({'kind': kind, 'name': name, 'use': v, 'book': bk, 'page': page(x)})
share = collections.Counter((r['book'], m) for r in rules for m in r['m']); tot = collections.Counter(r['book'] for r in rules)
for r in rules: r['w'] = {m: round(share[(r['book'], m)] * share[(r['book'], m)] / tot[r['book']], 3) for m in r['m']}   # many rules on the method, and most of the book given to it   # how much of its book speaks of that method: the dedicated book is read first
json.dump({'books': books, 'rules': rules, 'works': works, 'purpose': purpose}, open(out, 'w'), ensure_ascii=False)
print(len(books), 'books;', len(rules), 'rules', dict(collections.Counter(m for r in rules for m in r['m'])), ';', len(works), 'workings,', sum(w['flag'] for w in works), 'marked;', len(purpose), 'purpose rows', dict(collections.Counter(p['kind'] for p in purpose)))
