"""Kemet: Rosemary Clark, The Sacred Magic of Ancient Egypt (Llewellyn 2003), mined into ARCHIVE-BOOK-HGA-0003.

The book is in copyright: the record restates procedures in its own words and keeps only anchors (slot, opening words, length, page)
for the spoken parts. This generator copies what the record holds, without adding anything of the app's own, into:

  kemet_rite(id, ord, name, category, season, purpose, timing, place, materials, preparation, steps, words, spoken, pages, book_pages,
             flag, cautions, hazard, substitute, withheld, notes, unsure)
      steps / words / spoken / cautions / unsure are JSON arrays; spoken holds the anchors only. A caution the record-maker added is
      kept with its own words "the app's caution, not the book's". place is the record's own "Setting:" step when there is one.
  kemet_deity(id, ord, name, sources, family, principle, function, role, epithets, correspondences, dekans, page, book_page, unsure)
      every Neter named in Table 1, Table 13, Table 14 or Table 21, and every name the record files as a god or Neter; epithets,
      correspondences and dekans are JSON arrays of {"text", "page"} built from the record's own rows that name the deity.
  kemet_time(id, kind, ord, name, egyptian, sign, deity, start_md, end_md, alt_md, value, detail, page, book_page, unsure)
      the book's calendar: season (Table 13), solar_month and epagomenal_day (Table 10), lunar_month (Figure 33), lunar_day (Table 9),
      lunar_quarter (Figure 30), night_hour (Book of Hours), day_station (Praise of Khepri and Ra), quarter (Table 7), heb (Table 20
      with the chapter introductions), program_month (the Suggested Program), solar_point (Figure 36), observance (dated rules),
      dekan_transit (Table 12), dekan_dendera (the Dendera list), rule (every timing rule). Dates are MM-DD as printed.
  kemet_table(id, ord, name, page, book_page, columns, rows, unsure)        the record's 38 tables, columns and rows as JSON
  kemet_meta(key, value)

Every row carries the record's page (PDF page of the owner's scan, as the record gives it) and the book page (PDF minus 34 from PDF 37,
the record's own rule; blank for front matter). Every item the record calls unsure (open_questions, disagreements, notes "as printed",
misprints) carries an unsure note naming the record's words. When the record is missing, the tables are made empty.

Usage: python3 -I tools/gen_kemet.py RECORD_JSON CORE_SQLITE
"""
import json, os, re, sqlite3, sys

SIGNS = ['Aries', 'Taurus', 'Gemini', 'Cancer', 'Leo', 'Virgo', 'Libra', 'Scorpio', 'Sagittarius', 'Capricorn', 'Aquarius', 'Pisces']
MONTHS = {m: i + 1 for i, m in enumerate(['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October',
                                           'November', 'December'])}
APP_CAUTION = "the app's caution, not the book's"

# Rites the record's open questions and disagreements speak of, with the words that tie them (each must find at least one entry).
RITE_UNSURE = [
    ('Festival of Sokar', 'Sokar rite'),
    ('Anointing into the Temple', "Anointing into the Temple'"),
    ('The Presentation of Maat', '42 Maati'),
    ('The Presentation of Maat', 'Henek Maat'),
    ('Ceremony of Maat', '42 Maati'),
    ('Gasu Ur', 'Great Anointing'),
    ('Hru Setem', 'Chapter 17 gloss'),
    ('Offering to the Neter', 'Figure 44'),
]
# Tables: the label each table is called by in the record's notes.
TABLE_LABEL = re.compile(r'^(Table \d+|Figure \d+|Fig\. \d+|Appendix \d+)')


def s(v):
    if v is None: return ''
    if isinstance(v, list): return '; '.join(s(x) for x in v)
    return str(v).strip()


def book_page(p):
    """'232-235' -> '198-201'; '9' -> '' (front matter). The record's rule: book page = PDF page minus 34 from PDF 37."""
    nums = [int(x) for x in re.findall(r'\d+', str(p or ''))]
    if not nums or any(n < 37 for n in nums): return ''
    out = [str(n - 34) for n in nums]
    return '-'.join(out) if '-' in str(p) and len(out) == 2 else ', '.join(out)


def md(text):
    """'March 21, spring equinox' -> '03-21'; '4/10' -> '04-10'; None otherwise."""
    t = str(text or '')
    m = re.search(r'(January|February|March|April|May|June|July|August|September|October|November|December)\s+(\d{1,2})', t)
    if m: return f'{MONTHS[m.group(1)]:02d}-{int(m.group(2)):02d}'
    m = re.fullmatch(r'\s*(\d{1,2})/(\d{1,2})\s*', t)
    if m: return f'{int(m.group(1)):02d}-{int(m.group(2)):02d}'
    return None


def sign_in(*texts):
    """The sign named first in the first text that names one ('Season of Aquarius ...; before the Anointing in Leo' -> Aquarius)."""
    for t in texts:
        hits = [(m.start(), sg) for sg in SIGNS for m in [re.search(r'\b' + sg + r'\b', t or '')] if m]
        if hits: return min(hits)[1]
    return ''


def label_of(name):
    m = TABLE_LABEL.match(name)
    return m.group(1).replace('Fig. ', 'Figure ') if m else ''


def mentions(text, label):
    """Whether [text] names [label] ('Table 1' must not match 'Table 12'); 'Figure 44' also matches 'Fig. 44'."""
    alts = [label] + ([label.replace('Figure ', 'Fig. ')] if label.startswith('Figure ') else [])
    return any(re.search(re.escape(a) + r'(?!\d)', text) for a in alts)


def build(record, core):
    d = json.load(open(record, encoding='utf-8')) if os.path.exists(record) else {}
    if not isinstance(d, dict): d = {}
    notes = [('open question', s(x)) for x in d.get('open_questions') or []] + [('sources differ', s(x)) for x in d.get('disagreements') or []]
    db = sqlite3.connect(core)
    for t in ('kemet_rite', 'kemet_deity', 'kemet_time', 'kemet_table', 'kemet_meta'): db.execute(f'DROP TABLE IF EXISTS {t}')
    db.execute('''CREATE TABLE kemet_rite(id INTEGER PRIMARY KEY, ord INT, name TEXT, category TEXT, season TEXT, purpose TEXT, timing TEXT, place TEXT,
        materials TEXT, preparation TEXT, steps TEXT, words TEXT, spoken TEXT, pages TEXT, book_pages TEXT, flag TEXT, cautions TEXT, hazard TEXT,
        substitute TEXT, withheld TEXT, notes TEXT, unsure TEXT)''')
    db.execute('''CREATE TABLE kemet_deity(id INTEGER PRIMARY KEY, ord INT, name TEXT, sources TEXT, family TEXT, principle TEXT, function TEXT, role TEXT,
        epithets TEXT, correspondences TEXT, dekans TEXT, page TEXT, book_page TEXT, unsure TEXT)''')
    db.execute('''CREATE TABLE kemet_time(id INTEGER PRIMARY KEY, kind TEXT, ord INT, name TEXT, egyptian TEXT, sign TEXT, deity TEXT, start_md TEXT,
        end_md TEXT, alt_md TEXT, value REAL, detail TEXT, page TEXT, book_page TEXT, unsure TEXT)''')
    db.execute('CREATE TABLE kemet_table(id INTEGER PRIMARY KEY, ord INT, name TEXT, page TEXT, book_page TEXT, columns TEXT, rows TEXT, unsure TEXT)')
    db.execute('CREATE TABLE kemet_meta(key TEXT PRIMARY KEY, value TEXT)')
    if not d:
        db.commit(); db.close(); return (0, 0, 0, 0)
    tables = d.get('tables') or []
    T = {}
    for t in tables:
        lab = label_of(t.get('name', ''))
        T.setdefault(lab or t.get('name', ''), t)
    def table(prefix):
        return next((t for t in tables if s(t.get('name')).startswith(prefix)), None)

    # ---- rites
    n_rite = 0
    for i, r in enumerate(d.get('rituals') or []):
        if not isinstance(r, dict) or not s(r.get('name')): continue
        name = s(r['name'])
        season = sign_in(name, s(r.get('timing'))) if s(r.get('category')) in ('seasonal', 'Heb') else ''
        place = next((x for x in r.get('steps') or [] if re.match(r'\s*(Setting|Place)\b', s(x))), '')
        uns = []
        for head, needle in RITE_UNSURE:
            if name.startswith(head): uns += [f'{k}: {t}' for k, t in notes if needle in t]
        if 'misprint' in s(r.get('notes')).lower(): uns.append('record note: ' + s(r.get('notes')))
        db.execute('INSERT INTO kemet_rite VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)', (
            n_rite + 1, i, name, s(r.get('category')), season, s(r.get('purpose')), s(r.get('timing')), s(place), s(r.get('materials')),
            s(r.get('preparation')), json.dumps([s(x) for x in r.get('steps') or []], ensure_ascii=False),
            json.dumps([s(x) for x in r.get('words') or []], ensure_ascii=False),
            json.dumps([{k: s(sp.get(k)) for k in ('slot', 'purpose', 'opening_words', 'length', 'page')} | {'book_page': book_page(sp.get('page'))}
                        for sp in r.get('spoken') or [] if isinstance(sp, dict)], ensure_ascii=False),
            s(r.get('pages')), book_page(r.get('pages')), s(r.get('ethics_flag')),
            json.dumps([s(x) for x in r.get('cautions') or []], ensure_ascii=False), s(r.get('hazard')), s(r.get('substitute')),
            s(r.get('withheld')), s(r.get('notes')), json.dumps(list(dict.fromkeys(uns)), ensure_ascii=False)))
        n_rite += 1

    # ---- deities
    order, info = [], {}
    def add(name, src, page, **kw):
        name = s(name)
        if not name or name == 'Neteru': return
        if name not in info: order.append(name); info[name] = {'sources': [], 'page': s(page), 'family': '', 'principle': '', 'function': '', 'role': []}
        e = info[name]
        if src not in e['sources']: e['sources'].append(src)
        for k, v in kw.items():
            if k == 'role': e['role'].append(v)
            elif v and not e[k]: e[k] = v
    t1 = table('Table 1 ')
    for row in (t1 or {}).get('rows', []):
        add(row[1], 'Table 1', t1['page'], family=row[0], principle=row[2], function=row[3])
    for prefix, col in (('Table 13 ', 1), ('Table 14 ', 1), ('Table 21 ', 0)):
        t = table(prefix)
        for row in (t or {}).get('rows', []):
            if len(row) > col and s(row[col]) and not re.search(r'\bor\b', s(row[col])): add(row[col], prefix.strip(), t['page'])
    for nm in d.get('names') or []:
        if s(nm.get('kind')) in ('god', 'neter'):
            add(nm['name'], 'named as a ' + ('Neter' if nm['kind'] == 'neter' else 'god'), nm.get('page'), role={'text': s(nm.get('role')), 'page': s(nm.get('page'))})
    corr = d.get('correspondences') or []
    dendera = table('Dekan Spirits in the Dendera')
    t12 = table('Table 12 ')
    n_deity = 0
    for k, name in enumerate(order):
        e = info[name]
        ep = []
        for nm in d.get('names') or []:
            m = re.search(r"(?:epithet of|a name of|name of) (.+?)(?:[:;,']|$)", s(nm.get('role')))
            if m and m.group(1).strip() == name and not s(nm.get('role')).startswith('throne name'):
                ep.append({'text': f"{s(nm['name'])}: {s(nm['role'])}", 'page': s(nm.get('page'))})
        for c in corr:
            if s(c.get('entity')) == f'{name} epithets': ep.append({'text': f"{s(c['key'])}: {s(c['value'])}", 'page': s(c.get('page'))})
        cs = []
        for c in corr:
            ent = s(c.get('entity'))
            base = re.sub(r'\s*\(.*\)\s*$', '', ent)
            parts = [x.strip() for x in base.split('/')]
            if ent == f'{name} epithets': continue
            if ent == name or base == name or name in parts:
                cs.append({'text': f"{ent}: {s(c.get('key'))}: {s(c.get('value'))}", 'page': s(c.get('page'))})
        for t in tables:
            cols = [s(x) for x in t.get('columns') or []]
            ncol = [i for i, c in enumerate(cols) if re.search(r'Neter|Deity|deity', c)]
            for row in t.get('rows') or []:
                if any(i < len(row) and s(row[i]) == name for i in ncol):
                    cs.append({'text': s(t['name']) + ': ' + '; '.join(f'{cols[i] if i < len(cols) else i}: {s(v)}' for i, v in enumerate(row) if s(v)),
                               'page': s(t.get('page'))})
        dk = []
        for row in (dendera or {}).get('rows', []):
            if re.search(r'\bdeity ' + re.escape(name) + r'\b', s(row[2])):
                dk.append({'text': f'Dendera dekan {row[0]} {row[1]}: {row[2]}', 'page': s(dendera['page'])})
        for row in (t12 or {}).get('rows', []):
            if s(row[3]) == name: dk.append({'text': f'Table 12 transit dekan {row[0]} {row[3]} (CE 2000 {row[2]})', 'page': s(t12['page'])})
        uns = [f'{kk}: {t}' for kk, t in notes if re.search(r'\b' + re.escape(name) + r'\b', t)]
        db.execute('INSERT INTO kemet_deity VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)', (
            k + 1, k, name, ', '.join(e['sources']), e['family'], e['principle'], e['function'], json.dumps(e['role'], ensure_ascii=False),
            json.dumps(ep, ensure_ascii=False), json.dumps(cs, ensure_ascii=False), json.dumps(dk, ensure_ascii=False), e['page'], book_page(e['page']),
            json.dumps(uns, ensure_ascii=False)))
        n_deity += 1

    # ---- the calendar
    rows = []
    def time(kind, ordn, name, page, egyptian='', sign='', deity='', start=None, end=None, alt=None, value=None, detail='', unsure=''):
        rows.append((kind, ordn, s(name), s(egyptian), s(sign), s(deity), start, end, alt, value, s(detail), s(page), book_page(page), s(unsure)))
    t13 = table('Table 13 ')
    for i, row in enumerate((t13 or {}).get('rows', [])):
        sign, neter, trop, sid, season, civ, greek, obs, soth = (list(row) + [''] * 9)[:9]
        # start_md: the printed tropical ingress; alt_md: the printed sidereal ingress; the other columns as printed, in detail
        time('season', i, sign, t13['page'], egyptian=civ, sign=sign if sign in SIGNS else '', deity=neter, start=md(trop), alt=md(sid),
             detail=json.dumps({'tropical ingress': trop, 'sidereal ingress': sid, 'Egyptian season': season, 'Solar/civil month': civ,
                                'Greek/Coptic month': greek, 'observed dates': obs, 'Sothic dates': soth}, ensure_ascii=False))
    t10 = table('Table 10 ')
    k = 0
    for row in (t10 or {}).get('rows', []):
        if 'Epagomenae' in s(row[0]):
            for j, part in enumerate(s(row[1]).split(';')):
                time('epagomenal_day', j, part.strip(), t10['page'], detail=s(row[0]))
        else:
            for m in s(row[1]).split(','):
                k += 1; time('solar_month', k, m.strip(), t10['page'], detail=s(row[0]))
    f33 = table('Figure 33 ')
    for row in (f33 or {}).get('rows', []):
        time('lunar_month', int(row[0]), row[1], f33['page'], detail=row[2])
    t9 = table('Table 9 ')
    for row in (t9 or {}).get('rows', []):
        u = ''
        if 'printed' in s(row[2]): u = 'Table 9 prints 248 degrees for day 29; the record reads 348 as likely: ' + s(row[2])
        time('lunar_day', int(row[0]), f'Lunar day {row[0]}', t9['page'], value=float(row[1]), detail=row[2], unsure=u)
    q = [c for c in corr if s(c.get('entity')).startswith('Lunar deities by quarter')]
    for i, c in enumerate(q):
        time('lunar_quarter', i + 1, c['key'], c['page'], deity=c['value'])
    bh = table('Book of Hours ')
    for i, row in enumerate((bh or {}).get('rows', [])):
        u = 'The text layer prints hour VIII as "VI"; the record reads it as a misprint' if 'printed' in s(row[0]) else ''
        time('night_hour', i + 1, f'Night hour {i + 1}', bh['page'], deity=row[2], detail=json.dumps({'hour as printed': row[0], 'reciter': row[1], 'places named': row[3], 'offering': row[4]}, ensure_ascii=False), unsure=u)
    pr = next((r for r in d.get('rituals') or [] if s(r.get('name')).startswith('Praise of Khepri')), None)
    if pr:
        for i, (st, god) in enumerate((('dawn', 'Khepri'), ('noon', 'Ra'), ('evening', 'Atum'))):
            if god in s(pr.get('timing')):
                time('day_station', i + 1, st, pr['pages'], deity=god, detail=s(pr.get('timing')))
    t7 = table('Table 7 ')
    for i, row in enumerate((t7 or {}).get('rows', [])):
        time('quarter', i + 1, row[0], t7['page'], deity=row[4], detail=f'{row[2]}; {row[3]}',
             unsure='Table 7 prints "Set or Anpu" for the North' if ' or ' in s(row[4]) else '')
    t20 = table('Table 20 ')
    hov = table('The Twelve Hebu')
    for i, row in enumerate((t20 or {}).get('rows', [])):
        sign = sign_in(row[0])
        rec = next((h for h in (hov or {}).get('rows', []) if sign and sign in s(h[1])), None)
        u = '; '.join(f'{kk}: {t}' for kk, t in notes if s(row[3]) and s(row[3]) in t)
        time('heb', i + 1, row[4], t20['page'], egyptian=row[3], sign=sign, deity=row[2],
             detail=json.dumps({'energy dynamic': row[1], 'service': row[5], 'recommended for': s(rec[3]) if rec else '', 'introduction page': s(rec[4]) if rec else ''}, ensure_ascii=False),
             unsure='; '.join(x for x in ('Table 20 columns are garbled in the text layer; the record lists the Hebu in the order of the chapter introductions (record safety note)', u) if x))
    prog = next((p for p in d.get('practices') or [] if s(p.get('name')).startswith('Suggested Program')), None)
    if prog:
        st = next((x for x in prog.get('steps') or [] if s(x).startswith('III.')), '')
        for m in re.finditer(r'(January|February|March|April|May|June|July|August|September|October|November|December) ([^;(]+?) \((p\.\d+)\)', st):
            time('program_month', MONTHS[m.group(1)], m.group(2).strip(), prog['page'], start=f'{MONTHS[m.group(1)]:02d}-01',
                 detail=f'{m.group(1)}; the program gives book {m.group(3)}',
                 unsure='The Suggested Program assigns Hebu by calendar month, a different order from the zodiac seasons (record open question)')
    rules = d.get('timing_rules') or []
    for r in rules:
        if s(r.get('rule')).startswith('Equinox and solstice dates printed in Fig. 36'):
            for m in re.finditer(r'(Spring Equinox|Summer Solstice|Autumnal Equinox|Winter Solstice) ((?:March|June|September|December) \d+)', s(r['rule'])):
                time('solar_point', len([x for x in rows if x[0] == 'solar_point']) + 1, m.group(1), r['page'], start=md(m.group(2)), detail=s(r['rule']))
    for r in rules:
        txt = s(r.get('rule'))
        if txt.startswith('Winter solstice (Dec 22): Feast of Sokar'):
            time('observance', 1, 'Feast of Sokar (winter solstice)', r['page'], start='12-22', detail=txt)
            time('observance', 2, 'Summer solstice: the most important, with the inundation', r['page'], start='06-21', detail=txt)
    for r in rules:
        if 'heliacal rising' in s(r.get('rule')) and s(r.get('page')) == '124':
            time('observance', 3, 'Lunar year begins: first New Moon after the heliacal rising of Sopdet', r['page'], detail=s(r['rule']))
    for nm in d.get('names') or []:
        if s(nm.get('name')) == 'Wag':
            time('observance', 4, 'Wag: first day of the Lunar New Year', nm['page'], egyptian='Wag', detail=s(nm['role']))
    if t13:
        sop = next((row for row in t13['rows'] if s(row[0]).startswith('Sopdet')), None)
        if sop: time('observance', 5, 'Heliacal rising of Sopdet (Wep Renpet)', t13['page'], egyptian='Wep Renpet', deity='Sopdet', start=md(sop[2]), detail=f'Table 13: {sop[2]}')
    for r in d.get('rituals') or []:
        if s(r.get('category')) == 'memoir':
            mm = re.search(r'(\d{1,2}) (December|November|January)', s(r.get('timing')))
            if mm:
                time('observance', 6, r['name'], r['pages'], start=f'{MONTHS[mm.group(2)]:02d}-{int(mm.group(1)):02d}',
                     detail='Reported in Appendix 4 (a memoir); the book does not set it as a rite: ' + s(r.get('timing')))
    for r in rules:
        txt = s(r.get('rule'))
        if 'first day of Tybi' in txt or 'eleventh month of the Solar year' in txt or 'Six Day Feast' in txt:
            time('observance', 7 + len([x for x in rows if x[0] == 'observance']), txt.split(';')[0], r['page'], detail=txt)
    for i, row in enumerate((t12 or {}).get('rows', [])):
        n = int(row[0])
        u = []
        if n >= 25: u.append('Table 12 positions for dekans 25-36 were read from the text layer by the +10 degree progression; signs confirmed by the progression, not individually viewed (record open question)')
        u += [f'{kk}: {t}' for kk, t in notes if s(row[3]) and re.search(r'\b' + re.escape(s(row[3])) + r'\b', t)]
        time('dekan_transit', n, row[3], t12['page'], sign=sign_in(row[2]), detail=f'2780 BCE: {row[1]}; CE 2000: {row[2]}', unsure='; '.join(u))
    for row in (dendera or {}).get('rows', []):
        m = re.search(r'\bdeity ([^;]+)', s(row[2]))
        u = '; '.join(f'{kk}: {t}' for kk, t in notes if re.search(r'\b' + re.escape(s(row[1])) + r'\b', t))
        time('dekan_dendera', int(row[0]), row[1], dendera['page'], sign=sign_in(row[2]), deity=m.group(1).strip() if m else '', detail=row[2],
             unsure=u)
    for i, r in enumerate(rules):
        time('rule', i + 1, s(r.get('applies_to')), r.get('page'), detail=s(r.get('rule')))
    for j, row in enumerate(rows):
        db.execute('INSERT INTO kemet_time VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)', (j + 1,) + row)

    # ---- the tables
    n_tab = 0
    for i, t in enumerate(tables):
        lab = label_of(s(t.get('name')))
        u = [f'{kk}: {tx}' for kk, tx in notes if lab and mentions(tx, lab)]
        u += [f'record note: {x}' for x in d.get('safety') or [] if lab and mentions(s(x), lab)]
        if lab == 'Figure 44': u.insert(0, 'The fractions are illegible in the scan; the standard Eye of Heru scheme shown is NOT confirmed from the page (record open question)')
        if 'deduced' in json.dumps(t.get('columns')): u.append('A column is deduced, not read: ' + '; '.join(c for c in t['columns'] if 'deduced' in c))
        if any('printed' in json.dumps(r) for r in t.get('rows') or []): u.append('Some cells carry "printed …" notes: the record keeps the page as printed')
        db.execute('INSERT INTO kemet_table VALUES (?,?,?,?,?,?,?,?)', (i + 1, i, s(t.get('name')), s(t.get('page')), book_page(t.get('page')),
                   json.dumps([s(c) for c in t.get('columns') or []], ensure_ascii=False),
                   json.dumps([[s(c) for c in r] for r in t.get('rows') or []], ensure_ascii=False), json.dumps(list(dict.fromkeys(u)), ensure_ascii=False)))
        n_tab += 1
    meta = {'archive_id': s(d.get('archive_id')), 'title': s(d.get('title')), 'author': s(d.get('author')), 'edition': s(d.get('edition_note')),
            'rights': s(d.get('rights_notice')), 'page_rule': 'Pages are the PDF pages of the scan as the record gives them; book page = PDF page minus 34 from PDF 37 (record timing rule, p. 11-37)',
            'safety': json.dumps([s(x) for x in d.get('safety') or []], ensure_ascii=False),
            'open_questions': json.dumps([s(x) for x in d.get('open_questions') or []], ensure_ascii=False),
            'disagreements': json.dumps([s(x) for x in d.get('disagreements') or []], ensure_ascii=False),
            'generated_by': 'tools/gen_kemet.py'}
    db.executemany('INSERT INTO kemet_meta VALUES (?,?)', meta.items())
    db.commit(); db.close()
    return (n_rite, n_deity, len(rows), n_tab)


if __name__ == '__main__':
    if len(sys.argv) != 3: sys.exit(__doc__)
    n = build(sys.argv[1], sys.argv[2])
    print(f'kemet: {n[0]} rites, {n[1]} Neteru, {n[2]} calendar rows, {n[3]} tables')
