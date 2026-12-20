"""Psalm finder: every use of a psalm that a mined book gives, one row per use, in table psalm_use (and the weekday psalms of the Singer
prayer book in psalm_weekday). Read by core/PsalmFinder.kt through CoreDb.psalmUses().

Books read (each only from its mined record; nothing is added):
  ARCHIVE-BOOK-KAB-0008  Anna Riva, Powers of the Psalms          psalm_uses + verse_uses (with a psalm number)
  ARCHIVE-BOOK-KAB-0017  Robert Laremy, The Psalm Workbook        psalm_uses + verse_uses (with a psalm number)
  ARCHIVE-BOOK-KAB-0009  Salomo Baal-Shem, Qabbalistic Magic      psalm_uses (the complete .v3 record when there is one)
  ARCHIVE-BOOK-KAB-0005  Jean Kent, Master Book of Psalms         spells named "Psalm N ..." (one row per spell)
  Swart, The Book of Magical Psalms I-III (records ARCHIVE-UPLD-2026C-01..03): the compiled per-psalm file swart_psalm_uses.json
  ARCHIVE-BOOK-PDG-0020  Singer, Authorised Daily Prayer Book     table "psalms-of-the-week" -> psalm_weekday

need      the book's own words for what the use is for (never rewritten)
families  a plain search family worked out from those words by fixed word lists (protection, health, money and work ...), "other" when
          none fits; the book's words are always shown beside it. Several families when the words name several needs.
flagged   1 when the record flags the use (ethics_flag, Swart's "historical only") or its own words aim at harming, binding or compelling a
          person (the same word rules as tools/gen_daily_practice.py). Shown in full with a warning (owner's ruling, 16 Dec 2026). Builder's
          limit: a step that poisons, drugs or injures a person or an animal is left out and said so in withheld_note.
withheld  what the record itself left out (Swart: "method deliberately omitted"), so the screen can say the record holds no method.
dp_id     the same use in table daily_practice (run after tools/gen_daily_practice.py), so "Open in Daily practice" can open it.

Usage: python3 -I tools/gen_psalm_uses.py RECORDS_DIR SWART_JSON CORE_SQLITE [EXCLUDED_JSON]
"""
import collections, hashlib, importlib.util, json, os, re, sqlite3, sys

_spec = importlib.util.spec_from_file_location('gdp', os.path.join(os.path.dirname(os.path.abspath(__file__)), 'gen_daily_practice.py'))
g = importlib.util.module_from_spec(_spec); _spec.loader.exec_module(g)
clean, strs, single_page = g.clean, g.strs, g.single_page

BOOKS = {'ARCHIVE-BOOK-KAB-0008', 'ARCHIVE-BOOK-KAB-0017', 'ARCHIVE-BOOK-KAB-0009', 'ARCHIVE-BOOK-KAB-0005'}
SWART_TITLE = 'The Book of Magical Psalms, Parts 1-3'
SWART_AUTHOR = 'Jacobus G. Swart'

# Search families: (family, words). Matched on the book's own words for the need; order is the order shown in the picker.
FAMILIES = [
    ('protection', r'protect|safe(?:ty|ly)?\b|guard|danger|evil eye|shield|defen[cs]|harm\b|misfortune|accident|attack'),
    ('health', r'health|heal|sick|ill(?:ness)?\b|disease|fever|pain|wound|cure|recover|eyes?\b|head ?ache|haemorrh|hemorrh|bleed|plague|epilep|ailment|stomach|heart trouble|medic|snake ?bite|\bbites?\b|drunk|broken bones?|worms?\b|infestation|wean|nurs(?:e|ing)\b'),
    ('pregnancy and children', r'pregnan|child ?birth|child bearing|childbearing|labou?r pains?|miscarr|conce(?:ive|ption)|infant|child(?:ren)?\b|barren|fertil|deliver(?:y|ed)\b|newborn|baby|\bbirth'),
    ('money and work', r'money|wealth|prosper|financ|riches|business|\bjob\b|employ|\bwork\b|trade|debt|poverty|success|lucky?\b|fortune|sell|livelihood|income|abundan|inheritance|catch of fish|\bwin\b'),
    ('love and marriage', r'\blove|marri|spouse|husband|wife|romance|lover|reconcil|friend|favou?r\b|beloved|wedding'),
    ('court and justice', r'court|judge|\blaw|trial|justice|lawsuit|legal|\bcase|prison|jail|accus|slander|false witness|testimony|oath|swear|ruler|governor|\bking|petition|contest|debate|criminal|authorit|liars?\b'),
    ('travel', r'travel|journey|voyage|\bsea\b|ship|road|\btrip|passage|sail'),
    ('enemies', r'enem|foe|adversar|opponent|persecut|oppress|wicked|evil (?:men|people|person)|rival|hostil|robber|thie(?:f|ves)|revenge|punish|\bcurs|battle|\bwar\b|captiv|violent'),
    ('sleep and dreams', r'sleep|insomnia|dream|nightmare|night terror|rest at night'),
    ('study and wisdom', r'stud(?:y|ies)|learn|memory|wisdom|knowledge|understand|exam|school|intellig|teach|eloquen|speech|speaking|writer|divination|hidden|find the|discover'),
    ('peace of mind', r'fear|anxi|worry|depress|sorrow|grief|despair|tension|calm|peace|comfort|troubl|stress|anger|temper|nerv|overwhelm|overburden|discourag|solace|suffer|self-esteem|\bjoy|uplift|encourag|persever|obstacle|problem'),
    ('faith and devotion', r'faith|\bgod\b|devotion|\bsins?\b|forgiv|repent|thank|prais|bless|purif|holiness|spiritual|soul|grace\b|merc(?:y|iful)|pious|purity|prayer|transgress|temptation|mitzvah|conscience|guilt|pride|character|heaven|\bhell\b|habits?\b|angels?\b'),
    ('home and family', r'\bhome|house|family|household|neighbou?r|parent|mother|father'),
    ('weather, land and animals', r'\brain\b|storm|weather|harvest|crop|field|animal|cattle|livestock|\btree|garden|\bfire\b|flood|drought|vineyard|beast|fish'),
    ('spirits and exorcism', r'demon|exorc|possess|\bevil spirits?|ghost|witchcraft|sorcer|bewitch|unclean spirit|haunt'),
]
FAM_RX = [(f, re.compile(rx, re.I)) for f, rx in FAMILIES]

def families(text):
    f = [name for name, rx in FAM_RX if rx.search(text)]
    return f or ['other']

PSALM_NAME = re.compile(r'\bPsalm\s+(\d{1,3})\b(?:\s+([A-Z]{2,}))?', re.I)

def flag_of(it_flag, need, steps):
    """(flagged, reason) for a use: the record's own flag first, then the word rules of the daily practice generator."""
    f = clean(it_flag)
    if f and f.lower() not in ('none', 'no', 'false', 'n/a'): return 1, f
    why = g.is_harmful(need, ' '.join(steps))
    return (1, why) if why else (0, '')

def builders_limit(flagged, steps):
    """Steps kept and the note for steps left out: in flagged uses, a step that poisons, drugs or injures a person or an animal."""
    if not flagged: return steps, ''
    bad = [s for s in steps if g.PHYS_HARM_OTHER.search(s) or g.COVERT_DOSE.search(s)]
    if not bad: return steps, ''
    return [s for s in steps if s not in bad], 'A step that poisons, drugs or injures a person or an animal is left out; the rest is shown.'

def short(v, pd):
    """Spoken words from an in-copyright book: only those of 15 words or fewer (the quotation rule)."""
    return [w for w in strs(v) if pd or len(w.split()) <= g.MAXQ]

def row(**k):
    k.setdefault('verses', ''); k.setdefault('materials', ''); k.setdefault('timing', ''); k.setdefault('names', [])
    k.setdefault('source_cited', ''); k.setdefault('numbering', ''); k.setdefault('withheld_note', ''); k.setdefault('notes', '')
    k['need'] = clean(k['need'])[:600]
    k['families'] = families(k['need'])
    k['flagged'], k['flag_reason'] = flag_of(k.pop('ethics_flag', ''), k['need'], k['steps'])
    k['steps'], lim = builders_limit(k['flagged'], [clean(s) for s in k['steps'] if clean(s)])
    if lim: k['withheld_note'] = (k['withheld_note'] + ' ' + lim).strip()
    return k

def from_riva_laremy(d, pd):
    """Riva (KAB-0008) and Laremy (KAB-0017): psalm_uses, and verse_uses that name a psalm."""
    out = []
    for sec in ('psalm_uses', 'verse_uses'):
        for u in d.get(sec) or []:
            if not isinstance(u, dict) or not isinstance(u.get('psalm'), int) or not 1 <= u['psalm'] <= 150: continue
            mats = [clean(u.get(k)) for k in ('materials', 'candle', 'oil', 'incense') if clean(u.get(k)) and clean(u.get(k)).lower() not in ('none stated', 'none')]
            timing = '; '.join(x for x in (clean(u.get('timing')), clean(u.get('time'))) if x and x.lower() not in ('none stated',))
            if u.get('count'): timing = '; '.join(x for x in (timing, 'count: ' + clean(u['count'])) if x)
            out.append(row(psalm=u['psalm'], verses=clean(u.get('verses')) if sec == 'psalm_uses' else ('v. ' + clean(u.get('verses'))),
                           need=u.get('purpose'), steps=[u.get('procedure')] if u.get('procedure') else [], materials='; '.join(mats), timing=timing,
                           names=short(u.get('holy_name'), pd), page=clean(u.get('page')), numbering=clean(u.get('numbering')), ethics_flag=u.get('ethics_flag'),
                           withheld_note=('Left out by the record: ' + clean(u['withheld'])) if clean(u.get('withheld')) else '',
                           notes='; '.join(strs(u.get('cautions')) + strs(u.get('notes')) + (['Substitute (reader\'s, not the book\'s): ' + clean(u['substitute'])] if u.get('substitute') else [])),
                           section=sec))
    return out

def from_baalshem(d, pd):
    out = []
    for u in d.get('psalm_uses') or []:
        if not isinstance(u, dict) or not isinstance(u.get('psalm'), int): continue
        names = short(u.get('holy_name'), pd)
        if names and clean(u.get('name_letters_from')): names = [names[0] + ' (letters from ' + clean(u['name_letters_from']) + ')'] + names[1:]
        out.append(row(psalm=u['psalm'], need=u.get('purpose'), steps=[u.get('procedure')] if u.get('procedure') else [], names=names, page=clean(u.get('page')),
                       ethics_flag=u.get('ethics_flag'), numbering='Hebrew numbering (verse letters from the Hebrew text)', section='psalm_uses'))
    return out

def from_kent(d, pd):
    """Kent (KAB-0005): spells named "Psalm N ..." (Psalm 119 by its letter sections). The need is the record's purpose; where it gives
    none, the "For ...:" openings of the steps, as recorded."""
    out = []
    for s in d.get('spells') or []:
        m = PSALM_NAME.search(clean(s.get('name')))
        if not m or not 1 <= int(m.group(1)) <= 150: continue
        steps = strs(s.get('steps'))
        need = clean(s.get('purpose'))
        if not need:
            fors = [re.match(r'For ([^:]{3,80}):', x) for x in steps]
            need = '; '.join(f.group(1) for f in fors if f) or clean(s.get('name'))
        names = short(s.get('pass_phrase'), pd) + short(s.get('pass_word'), pd)
        mats = clean(s.get('materials'))
        out.append(row(psalm=int(m.group(1)), verses=('section ' + m.group(2).upper()) if m.group(2) and m.group(2).upper() not in ('WORKING',) else '',
                       need=need, steps=steps, materials='' if mats.lower() in ('none', 'none stated') else mats,
                       timing='' if clean(s.get('timing')).lower() == 'none stated' else clean(s.get('timing')), names=names, page=clean(s.get('page')),
                       ethics_flag=s.get('ethics_flag'), numbering='Hebrew/KJV numbering (modern English text using "Yahweh")',
                       notes='; '.join(strs(s.get('cautions')) + (['Substitute (reader\'s, not the book\'s): ' + clean(s['substitute'])] if s.get('substitute') else [])),
                       title=clean(s.get('name')), section='spells'))
    return out

def from_swart(sw):
    out = []
    for p in sw.get('psalms') or []:
        n = p.get('psalm')
        if not isinstance(n, int) or not 1 <= n <= 150: continue
        for u in p.get('uses') or []:
            hist = bool(u.get('historical_only'))
            names = [x for x in [clean(u.get('divine_name'))] + [clean(a) for a in (u.get('angels') or [])] if x]
            out.append(row(psalm=n, verses=clean(u.get('verses')), need=u.get('purpose'), steps=strs(u.get('method')), timing=clean(u.get('timing')), names=names,
                           page=clean(u.get('page')), source_cited=clean(u.get('source_cited')),
                           ethics_flag=('historical only: ' + clean(u.get('note'))) if hist else '',
                           withheld_note=('The record holds no method for this use: ' + clean(u.get('note')) + '.') if hist and not u.get('method') else '',
                           numbering='Hebrew numbering; verse numbers follow the Hebrew and can be one ahead of the KJV', archive_id=p.get('record') or 'ARCHIVE-UPLD-2026C-01',
                           section='swart'))
    return out

def weekday_psalms(d):
    """Rows of the Singer prayer book's table of psalms for each day: (weekday, psalm, book's day, pdf page)."""
    for t in d.get('tables') or []:
        if t.get('id') == 'psalms-of-the-week' or 'each day of the week' in clean(t.get('title')).lower():
            cols = [c.lower() for c in t.get('columns') or []]
            out = []
            for r in t.get('rows') or []:
                rec = dict(zip(cols, r))
                wd = clean(rec.get('weekday (app\'s identification)') or r[1]); ps = int(clean(rec.get('psalm') or r[2]))
                out.append((wd, ps, clean(rec.get('book\'s day') or r[0]), clean(rec.get('pdf page') or (r[3] if len(r) > 3 else ''))))
            return out
    return []

def link_practice(db, rows):
    """dp_id: the same use in daily_practice (same book, same section, same page, the psalm's number in its title; the need breaks ties)."""
    try: have = db.execute("SELECT 1 FROM sqlite_master WHERE type='table' AND name='daily_practice'").fetchone()
    except Exception: have = None
    if not have: return 0
    idx = collections.defaultdict(list)
    for i, aid, sec, title, purpose, page in db.execute('SELECT id, archive_id, section, title, purpose, page FROM daily_practice'):
        idx[(aid, sec, page)].append((i, title or '', purpose or ''))
    n = 0
    for r in rows:
        if r['section'] == 'swart': continue
        cands = [c for c in idx.get((r['archive_id'], r['section'], single_page(r['page'])), []) if re.search(r'\bPsalms?\s+%d\b' % r['psalm'], c[1])]
        if len(cands) > 1:
            key = r['need'][:40].lower()
            cands = [c for c in cands if key and key in (c[1] + ' ' + c[2]).lower()] or (cands if r.get('title') is None else [c for c in cands if c[1] == r.get('title')])
        if len(cands) == 1: r['dp_id'] = cands[0][0]; n += 1
    return n

COLS = ['id', 'psalm', 'verses', 'need', 'families', 'steps', 'materials', 'timing', 'names', 'source_cited', 'numbering', 'archive_id', 'book', 'author',
        'page', 'rights', 'flagged', 'flag_reason', 'withheld_note', 'notes', 'dp_id', 'seq']

def build(rdir, swart_path, core, excluded=frozenset(), quiet=False):
    rows = []
    weekday = []; wd_meta = ('', '')
    for d in g.load_records(rdir):
        aid = d['archive_id']
        if aid in excluded: continue
        pd = bool(d.get('public_domain'))
        title = clean(d.get('title')); author = d.get('author') or ''; author = '; '.join(author) if isinstance(author, list) else clean(author)
        got = []
        if aid in ('ARCHIVE-BOOK-KAB-0008', 'ARCHIVE-BOOK-KAB-0017'): got = from_riva_laremy(d, pd)
        elif aid == 'ARCHIVE-BOOK-KAB-0009': got = from_baalshem(d, pd)
        elif aid == 'ARCHIVE-BOOK-KAB-0005': got = from_kent(d, pd)
        elif aid == 'ARCHIVE-BOOK-PDG-0020': weekday = weekday_psalms(d); wd_meta = (title, author)
        for r in got: r.update(archive_id=aid, book=title, author=author, rights='public domain' if pd else 'paraphrase')
        rows += got
    if swart_path and os.path.exists(swart_path) and not any(k.startswith('ARCHIVE-UPLD-2026C') for k in excluded):
        with open(swart_path, encoding='utf-8') as f: sw = json.load(f)
        for r in from_swart(sw): r.update(book=SWART_TITLE, author=SWART_AUTHOR, rights='paraphrase'); rows.append(r)
    stats = collections.Counter()
    seen = set(); kept = []
    for r in rows:
        if not r['page']: stats['dropped: no page'] += 1; continue
        if not r['need']: stats['dropped: no need'] += 1; continue
        sig = (r['archive_id'], r['psalm'], r['verses'], r['need'].lower(), r['page'], tuple(r['steps']))
        if sig in seen: stats['duplicate copy'] += 1; continue
        seen.add(sig); kept.append(r)
    for i, r in enumerate(kept):
        r['seq'] = i; r.setdefault('dp_id', '')
        r['id'] = 'PU-' + hashlib.sha1('|'.join([r['archive_id'], str(r['psalm']), r['verses'], r['need'].lower(), r['page'], ' '.join(r['steps'])[:200]]).encode()).hexdigest()[:12]
    db = sqlite3.connect(core)
    stats['linked to daily practice'] = link_practice(db, kept)
    db.execute('DROP TABLE IF EXISTS psalm_use'); db.execute('DROP TABLE IF EXISTS psalm_weekday')
    db.execute('''CREATE TABLE psalm_use(id TEXT PRIMARY KEY, psalm INT NOT NULL, verses TEXT, need TEXT NOT NULL, families TEXT NOT NULL, steps TEXT, materials TEXT,
        timing TEXT, names TEXT, source_cited TEXT, numbering TEXT, archive_id TEXT NOT NULL, book TEXT NOT NULL, author TEXT, page TEXT NOT NULL, rights TEXT,
        flagged INT NOT NULL DEFAULT 0, flag_reason TEXT, withheld_note TEXT, notes TEXT, dp_id TEXT, seq INT)''')
    def val(r, c):
        v = r.get(c)
        if c in ('steps', 'names'): return json.dumps(v or [], ensure_ascii=False)
        if c == 'families': return ','.join(v)
        return v if v is not None else ''
    db.executemany(f'INSERT INTO psalm_use VALUES ({",".join("?" * len(COLS))})', [tuple(val(r, c) for c in COLS) for r in kept])
    db.execute('CREATE INDEX ix_psalm_use_psalm ON psalm_use(psalm)')
    db.execute('CREATE TABLE psalm_weekday(weekday TEXT PRIMARY KEY, psalm INT NOT NULL, book_day TEXT, archive_id TEXT, book TEXT, page TEXT)')
    db.executemany('INSERT INTO psalm_weekday VALUES (?,?,?,?,?,?)', [(w, p, bd, 'ARCHIVE-BOOK-PDG-0020', wd_meta[0], pg) for w, p, bd, pg in weekday])
    db.commit(); db.close()
    if not quiet: report(kept, stats, weekday)
    return kept, stats, weekday

def report(rows, stats, weekday):
    print('psalm_use rows', len(rows), 'psalms covered', len({r['psalm'] for r in rows}))
    for k, n in collections.Counter(r['book'][:60] for r in rows).most_common(): print('  book', n, k)
    print('  flagged', sum(r['flagged'] for r in rows), 'by book', dict(collections.Counter(r['archive_id'] for r in rows if r['flagged'])))
    print('  with a withheld note', sum(1 for r in rows if r['withheld_note']))
    for k, n in collections.Counter(f for r in rows for f in r['families']).most_common(): print('  family', k, n)
    for k, n in stats.most_common(): print('  ', k, n)
    print('psalm_weekday rows', len(weekday), weekday)

if __name__ == '__main__':
    rdir, swart, core = sys.argv[1], sys.argv[2], sys.argv[3]
    exf = sys.argv[4] if len(sys.argv) > 4 else ''
    excl = set(k for k in (json.load(open(exf)) if exf and os.path.exists(exf) else {}) if not k.startswith('_'))
    build(rdir, swart, core, excl)
