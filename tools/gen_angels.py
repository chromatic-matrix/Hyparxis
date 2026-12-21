"""Angels from Richard Webster, Encyclopedia of Angels (Llewellyn 2009; e-book 2012), mined into ARCHIVE-BOOK-THE-0012.

The book is in copyright: the record restates it in the reader's own words with page numbers, and this generator copies only what the
record holds. Nothing is added of the app's own; a field the record does not fill stays empty. Writes:

  angel(id, name, variants, kind, record_kind, rank, choir, governs, planet, sign, day, hour, month, element, direction, heaven, sephirah,
        tarot, mansion, shem, purpose, source, page, flag, flag_note, see_id)
      one row for every name row of the record except its topics and persons (those are not angels); kind is angel, archangel, fallen,
      demon or other. Fields holding more than one value separate them with '|'. see_id > 0 marks a second row the record gives for the
      same name (the guardian table's short rows on pp. 87-90): its text is also shown on the main entry, and lists show the main entry.
  angel_corr(angel_id, key, value, page, flagged)     every correspondence of the record that names the angel, as the record gives it
  angel_rule(id, kind, source, a_from, a_to, names, extra, text, page, spellings)
      spellings: the lower-case spellings the rule's angel goes by (printed name, bracketed forms, the entry's variants), '|'-separated,
      so the app can tell a real difference between sources from a spelling difference. kind 'guardian' (a_from/a_to = month*100+day; source 'table' or 'entry'), 'weekday' (1 Monday .. 7 Sunday), 'month' (1..12),
      'olympian' and 'steiner' (years, BCE negative; 9999 for "present")
  angel_invoke(angel_id, ritual, purpose, steps, page, flag, cautions)   the record's ritual entries naming the angel; steps restated
  angel_disagreement(n, text, names)                  the record's disagreements, with the names they mention
  angel_meta(key, value)                              counts and the record's own notices

Usage: python3 -I tools/gen_angels.py RECORD_JSON CORE_SQLITE
"""
import json, os, re, sqlite3, sys

PLANETS = ['Sun', 'Moon', 'Mercury', 'Venus', 'Mars', 'Jupiter', 'Saturn', 'Uranus', 'Neptune', 'Pluto']
SIGNS = ['Aries', 'Taurus', 'Gemini', 'Cancer', 'Leo', 'Virgo', 'Libra', 'Scorpio', 'Sagittarius', 'Capricorn', 'Aquarius', 'Pisces']
MONTHS = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December']
MONTH_NO = {m.lower(): i + 1 for i, m in enumerate(MONTHS)}
MONTH_NO.update({m[:3].lower(): i + 1 for i, m in enumerate(MONTHS)}); MONTH_NO['sept'] = 9
WEEKDAYS = ['Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday', 'Sunday']
ELEMENTS = ['fire', 'water', 'air', 'earth']
HEAVENS = ['First', 'Second', 'Third', 'Fourth', 'Fifth', 'Sixth', 'Seventh']
SEPHIROTH = ['Kether', 'Chokmah', 'Binah', 'Chesed', 'Geburah', 'Tiphareth', 'Netzach', 'Hod', 'Yesod', 'Malkuth']
CHOIRS = ['Seraphim', 'Cherubim', 'Thrones', 'Dominions', 'Dominations', 'Virtues', 'Powers', 'Principalities', 'Malakhim', 'Hayyoth', 'Ophanim', 'Erelim']
ORDINAL = {w: i + 1 for i, w in enumerate(['first', 'second', 'third', 'fourth', 'fifth', 'sixth', 'seventh', 'eighth', 'ninth', 'tenth', 'eleventh',
    'twelfth', 'thirteenth', 'fourteenth', 'fifteenth', 'sixteenth', 'seventeenth', 'eighteenth', 'nineteenth', 'twentieth'])}
for i, w in enumerate(['first', 'second', 'third', 'fourth', 'fifth', 'sixth', 'seventh', 'eighth']): ORDINAL['twenty-' + w] = 21 + i
KIND = {'angel': 'angel', 'archangel': 'archangel', 'fallen angel': 'fallen', 'demon': 'demon'}
NOT_ANGELS = {'topic', 'person'}
SOURCE = 'Richard Webster, Encyclopedia of Angels (Llewellyn 2009)'

def base_of(name):
    return re.split(r'\s+\(', name, maxsplit=1)[0].strip()

def parens_of(name):
    return [p.strip() for p in re.findall(r'\(([^()]*)\)', name)]

def variant_tokens(name):
    """Spellings in the name's brackets: 'also' dropped; meanings in quotes and sounded-out guides ('Ay-kar-hee-yah') left out."""
    out = []
    for p in parens_of(name):
        if '"' in p or '\u201c' in p: continue
        for t in re.split(r'[;,]', p):
            t = re.sub(r'^\s*also\s+', '', t.strip()).strip()
            if not t or re.search(r'-[a-z]', t): continue
            if t.lower().startswith(('see ', 'or ')): continue
            out.append(t)
    return out

def split_multi(vals):
    seen = []
    for v in vals:
        v = v.strip()
        if v and v not in seen: seen.append(v)
    return '|'.join(seen)

def words_in(text, vocab, flags=0):
    return [v for v in vocab if re.search(r'\b' + re.escape(v) + r's?\b', text, flags)]

def md(month_word, day):
    m = MONTH_NO.get(month_word.lower().rstrip('.'))
    return None if m is None else m * 100 + int(day)

DATE_RANGE = re.compile(r'([A-Za-z]{3,9})\.?\s*(\d{1,2})\s*[-\u2013]\s*(?:([A-Za-z]{3,9})\.?\s*)?(\d{1,2})')

def ranges_of(text):
    """'March 21-25', 'June 27\u2013July 1', 'May 11-16 and June 11-15', 'Sept 24-28' -> [(321, 325), ...]; nothing unparsed is guessed."""
    out = []
    for m in DATE_RANGE.finditer(text):
        a = md(m.group(1), m.group(2)); b = md(m.group(3) or m.group(1), m.group(4))
        if a and b and a <= b: out.append((a, b))
    return out

def years_of(text):
    """'550 BCE to 60 BCE', '60 BCE to AD 430', '430 to 920 CE', '200 BCE-150 CE', '1879 CE-present' -> (from, to); BCE negative."""
    t = text.replace('AD ', '')
    m = re.match(r'\s*(\d+)\s*(BCE|CE)?\s*(?:to|-)\s*(\d+|present)\s*(BCE|CE)?', t)
    if not m: return None
    a, ea, b, eb = m.groups()
    to = 9999 if b == 'present' else int(b) * (-1 if eb == 'BCE' else 1)
    fr = int(a) * (-1 if (ea == 'BCE' or (ea is None and eb == 'BCE')) else 1)
    return (fr, to) if fr <= to else None

def build(record_path, core_path):
    db = sqlite3.connect(core_path)
    for t in ('angel', 'angel_corr', 'angel_rule', 'angel_invoke', 'angel_disagreement', 'angel_meta'): db.execute(f'DROP TABLE IF EXISTS {t}')
    db.execute('''CREATE TABLE angel(id INTEGER PRIMARY KEY, name TEXT, variants TEXT, kind TEXT, record_kind TEXT, rank TEXT, choir TEXT, governs TEXT,
        planet TEXT, sign TEXT, day TEXT, hour TEXT, month TEXT, element TEXT, direction TEXT, heaven TEXT, sephirah TEXT, tarot TEXT, mansion TEXT,
        shem TEXT, purpose TEXT, source TEXT, page TEXT, flag TEXT, flag_note TEXT, see_id INT)''')
    db.execute('CREATE TABLE angel_corr(angel_id INT, key TEXT, value TEXT, page TEXT, flagged INT)')
    db.execute('CREATE TABLE angel_rule(id INTEGER PRIMARY KEY, kind TEXT, source TEXT, a_from INT, a_to INT, names TEXT, extra TEXT, text TEXT, page TEXT, spellings TEXT)')
    db.execute('CREATE TABLE angel_invoke(angel_id INT, ritual TEXT, purpose TEXT, steps TEXT, page TEXT, flag TEXT, cautions TEXT)')
    db.execute('CREATE TABLE angel_disagreement(n INT, text TEXT, names TEXT)')
    db.execute('CREATE TABLE angel_meta(key TEXT, value TEXT)')
    if not os.path.exists(record_path):
        db.execute("INSERT INTO angel_meta VALUES('status','no record')"); db.commit(); db.close(); return (0, 0, 0, 0, 0)
    rec = json.load(open(record_path, encoding='utf-8'))
    names = [n for n in rec.get('names', []) if n.get('kind') not in NOT_ANGELS]

    # rows; a repeated name's richest row (not a cross-reference, longest text) is the main entry
    rows = []
    for i, n in enumerate(names, 1):
        rows.append(dict(id=i, raw=n['name'], name=base_of(n['name']), variants='; '.join(parens_of(n['name'])), kind=KIND.get(n['kind'], 'other'),
                         record_kind=n['kind'], role=n.get('role', ''), page=str(n.get('page', '')), see_id=0,
                         f={k: [] for k in ('rank', 'choir', 'governs', 'planet', 'sign', 'day', 'hour', 'month', 'element', 'direction', 'heaven',
                                            'sephirah', 'tarot', 'mansion', 'shem', 'purpose')}, corr=[], flag='', flag_note=''))
    by_base = {}
    for r in rows: by_base.setdefault(r['name'], []).append(r)
    main = {}
    for b, rs in by_base.items():
        best = max(rs, key=lambda r: (r['record_kind'] != 'cross-reference', len(r['role']) + len(r['raw'])))
        main[b] = best
        for r in rs:
            if r is not best: r['see_id'] = best['id']; best['corr'].append(('also listed', r['role'], r['page'], 0))
    lookup = {b.lower(): r for b, r in main.items() if r['record_kind'] != 'cross-reference'}
    for b, r in main.items():
        if r['record_kind'] == 'cross-reference': lookup.setdefault(b.lower(), r)
    var_owner = {}
    for r in main.values():
        if r['record_kind'] == 'cross-reference': continue
        for t in variant_tokens(r['raw']): var_owner.setdefault(t.lower(), set()).add(r['id'])
    by_id = {r['id']: r for r in rows}

    def find(token):
        t = token.strip().strip('.').strip("'").lower()
        if not t: return None
        r = lookup.get(t)
        if r is not None and r['record_kind'] != 'cross-reference': return r
        owners = var_owner.get(t, set())
        if len(owners) == 1: return by_id[next(iter(owners))]
        return r

    SKIP = {'Archangel', 'Archangels', 'Angel', 'Angels', 'See', 'God', 'The', 'Lord'}
    def names_in(text):
        """Names of the record's entries in [text]: runs of capitalised words, the longest run of up to three words that is a name first."""
        out = []
        for run in re.findall(r"[A-Z][A-Za-z'\u2019-]*(?:\s+[A-Z][A-Za-z'\u2019-]*)*", text):
            ws = run.split(); i = 0
            while i < len(ws):
                for L in (3, 2, 1):
                    if i + L > len(ws): continue
                    cand = ' '.join(ws[i:i + L])
                    if cand in SKIP: continue
                    r = find(cand)
                    if r is not None:
                        if r not in out: out.append(r)
                        i += L; break
                else: i += 1
        return out

    # role text: rank and choir as printed, purpose clauses
    choir_rx = '|'.join(CHOIRS)
    for r in rows:
        role = r['role']
        for m in re.finditer(r'(?:(?:[Pp]rince|[Rr]uler|[Cc]hief|[Ll]eader|[Hh]ead|[Dd]irector|[Rr]egent)\s+of\s+(?:the\s+)?(?:(?:[Cc]hoir|[Oo]rder)\s+of\s+(?:the\s+)?)?'
                             r'(?:' + choir_rx + r')(?:\s+and\s+(?:the\s+)?(?:' + choir_rx + r'))?|(?:[Cc]hoir|[Oo]rder)\s+of\s+(?:the\s+)?(?:' + choir_rx + r')'
                             r'|[Oo]ne\s+of\s+(?:the\s+)?(?:\w+\s+)?(?:' + choir_rx + r'))\b', role):
            r['f']['rank'].append(m.group(0)); r['f']['choir'] += words_in(m.group(0), CHOIRS)
        for seg in role.split(';'):
            s = seg.strip()
            if s in CHOIRS: r['f']['rank'].append(s); r['f']['choir'].append(s)
            if re.search(r'\b(invoke|invoked|call on|called on)\b', s, re.I): r['f']['purpose'].append(s)
        r['f']['governs'].append(role)

    def corr_into(r, key, value, page, flagged=0, own=True):
        r['corr'].append((key, value, page, flagged))
        segs = [x.strip() for x in value.split(';')]
        head = re.sub(r'\s*\(.*?\)', '', segs[0]).strip() if segs else ''
        f = r['f']
        if own:
            if key == 'planet': f['planet'] += [p for p in PLANETS if re.search(r'\b' + p + r'\b', head)]
            if key == 'zodiac sign': f['sign'] += words_in(head, SIGNS)
            if key == 'month': f['month'] += words_in(head, MONTHS)
            if key == 'element': f['element'] += [e for e in ELEMENTS if re.search(r'\b' + e + r'\b', head)]
            if key == 'sephirah': f['sephirah'] += words_in(head, SEPHIROTH)
            if key in ('hour', 'time', 'choir watch'): f['hour'].append(head)
            if key == 'day and hour': f['hour'] += [s for s in segs if 'hour' in s]
            if key in ('governs', 'domain', 'Zoroastrian domain'): f['governs'].append(value)
            if key == 'lunar mansion':
                m = re.match(r'(\d+)\s+([A-Za-z\'-]+)', value)
                if m: f['mansion'].append(m.group(1) + ' ' + m.group(2))
            for s in segs:
                for rx, fld, vocab in ((r'\bmonth\s+(\w+)', 'month', MONTHS), (r'\bsign\s+(\w+)', 'sign', SIGNS), (r'\belement\s+(\w+)', 'element', ELEMENTS)):
                    m = re.search(rx, s)
                    if m and m.group(1) in vocab: f[fld].append(m.group(1))
                if s in SIGNS: f['sign'].append(s)
            f['day'] += words_in(value, WEEKDAYS)
            f['heaven'] += [h + ' Heaven' for h in HEAVENS if re.search(r'\b' + h + r' Heaven\b', value)]

    unlinked = 0
    mansions = {}
    for c in rec.get('correspondences', []):
        ent, key, val, page = c.get('entity', ''), c.get('key', ''), c.get('value', ''), str(c.get('page', ''))
        m = re.match(r'([A-Za-z-]+) mansion$', ent)
        if m and ORDINAL.get(m.group(1).lower()):
            mansions.setdefault(ORDINAL[m.group(1).lower()], {})[key] = (val, page); continue
        if key in ('day angels', 'angel of day (alt table)'):
            for r in names_in(val): r['f']['day'].append(ent); r['corr'].append((key, f'{ent}: {val}', page, 0))
            continue
        if key == 'planet' and ent in WEEKDAYS:
            for r in names_in(val): r['f']['day'].append(ent); r['corr'].append(('day (planetary angels)', f'{ent}: {val}', page, 0))
            continue
        if key.startswith('month angel'):
            for r in names_in(val): r['f']['month'].append(ent); r['corr'].append((key, f'{ent}: {val}', page, 0))
            continue
        if key.startswith('zodiac angel'):
            for r in names_in(val): r['f']['sign'].append(ent); r['corr'].append((key, f'{ent}: {val}', page, 0))
            continue
        if key.startswith('planetary angel') or key == 'Olympian spirit':
            for r in names_in(val): r['f']['planet'].append(ent); r['corr'].append((key, f'{ent}: {val}', page, 0))
            continue
        if key == 'Kabbalah Archangel of sephirah':
            for r in names_in(val): r['f']['sephirah'].append(base_of(ent)); r['corr'].append((key, f'{ent}: {val}', page, 0))
            continue
        m = re.match(r'Tarot trump \(number (\d+)\)', key)
        if m:
            for r in names_in(val): r['f']['tarot'].append(f'{m.group(1)} {ent}'); r['corr'].append(('Tarot trump', f'{m.group(1)} {ent}: {val}', page, 0))
            continue
        if key.startswith('Ruler of the Earth'):
            hit = names_in(val)[:1]
            for r in hit: r['f']['governs'].append(f'Ruler of the Earth (3 Enoch): {ent}'); r['corr'].append((key, f'{ent}: {val}', page, 0))
            if not hit: unlinked += 1
            continue
        if key in ('preceptor angel (Kabbalah)', 'seasonal angels'):
            hit = names_in(val)
            for r in hit: r['corr'].append((key, f'{ent}: {val}', page, 0))
            if not hit: unlinked += 1
            continue
        if key == 'Heaven ruler/description':
            continue                                   # the heavens' rulers come from the 'heaven' rows, which name them one by one
        targets = [find(e) for e in re.split(r'\s+and\s+', ent)]
        targets = [t for t in targets if t is not None]
        if not targets: unlinked += 1; continue
        for r in targets:
            if key == 'Steiner era of influence': r['corr'].append((key, val, page, 0))
            else: corr_into(r, key, val, page)

    # mansions of the moon: the table's rows go to their angel; the record flags some mansions' virtues
    flagged_mansions = set()
    coercive_names = set()
    flag_text = {}
    for fl in rec.get('flags', []):
        item = fl.get('item', '')
        if 'baneful' in fl.get('flag', '') or 'coercive' in fl.get('flag', ''):
            m = re.search(r'[Ll]unar mansions\s+([\d,\s]+)', item)
            if m:
                ns = {int(x) for x in re.findall(r'\d+', m.group(1))}; flagged_mansions |= ns
                for n in ns: flag_text[('m', n)] = f"{fl['flag']}. {item}. {fl.get('note', '')}"
            else:
                nm = item.split()[0] if item else ''
                if nm: coercive_names.add(nm); flag_text[('n', nm)] = f"{fl['flag']}. {item}. {fl.get('note', '')}"
    for n, kv in sorted(mansions.items()):
        ang = kv.get('angel', ('', ''))[0]
        r = find(ang) if ang else None
        if r is None: unlinked += 1; continue
        parts = [f'{n} {kv["name"][0]}' if 'name' in kv else str(n)]
        if 'zodiac sign' in kv: parts.append('sign ' + kv['zodiac sign'][0])
        if 'virtues (Agrippa)' in kv: parts.append('virtues (Agrippa): ' + kv['virtues (Agrippa)'][0])
        page = kv.get('angel', ('', ''))[1]
        r['corr'].append(('lunar mansion (table)', '; '.join(parts), page, 1 if n in flagged_mansions else 0))
        r['f']['mansion'].append(f'{n} ' + re.split(r' \(| or |, ', kv['name'][0])[0] if 'name' in kv else str(n))
    for r in rows:   # an entry's own mansion line is flagged too when its mansion is
        r['corr'] = [(k, v, p, 1 if (k == 'lunar mansion' and re.match(r'(\d+)', v) and int(re.match(r'(\d+)', v).group(1)) in flagged_mansions) else fl)
                     for (k, v, p, fl) in r['corr']]

    for r in rows:
        if r['kind'] in ('fallen', 'demon'): r['flag'] = 'fallen'; r['flag_note'] = 'A fallen angel or demon, recorded as the book describes it; the book gives no workings for it.'
        if r['name'] in coercive_names: r['flag'] = 'coercive'; r['flag_note'] = flag_text[('n', r['name'])]

    # direction: the quarters of the guardian-angel invocation (spoken slots 'East: Raphael')
    for sp in rec.get('spoken', []):
        m = re.match(r'(East|South|West|North):\s*(\w+)', sp.get('slot', ''))
        if m and find(m.group(2)):
            r = find(m.group(2)); r['f']['direction'].append(m.group(1)); r['corr'].append(('quarter in Invocation One', f'{m.group(1)}: {m.group(2)}', str(sp.get('page', '')), 0))

    # rules
    rules = []
    tables = {t['name']: t for t in rec.get('tables', [])}
    def table(prefix):
        return next((t for n, t in tables.items() if n.startswith(prefix)), None)
    gt = table('Guardian angels by birth date')
    shem_slots = []
    if gt:
        sign = ''
        for row in gt['rows']:
            if row.strip() in SIGNS: sign = row.strip(); continue
            m = re.match(r'(.+?):\s*(.+)$', row)
            if not m: continue
            rg = ranges_of(m.group(1)); nm = base_of(m.group(2))
            if not rg: continue
            shem_slots.append(nm)
            spell = [nm] + [t for t in parens_of(m.group(2)) if not t.lower().startswith('also')]
            hit = find(nm)
            rules.append(('guardian', 'table', rg[0][0], rg[0][1], hit['name'] if hit else nm, f'{sign}; no. {len(shem_slots)} of 72', row.strip(), str(gt['page']),
                          spell + (variant_tokens(hit['raw']) + [hit['name']] if hit else [])))
    for c in rec.get('correspondences', []):
        if c.get('key') != 'birth dates': continue
        hit = find(c['entity'])
        for a, b in ranges_of(c['value'].split(';')[0]):
            rules.append(('guardian', 'entry', a, b, hit['name'] if hit else c['entity'], '', f"{c['entity']}: {c['value']}", str(c.get('page', '')),
                          [c['entity']] + (variant_tokens(hit['raw']) + [hit['name']] if hit else [])))
    for r in rows:   # entries whose guardian dates sit only in the role text (e.g. 'guardian of April 2-6')
        for m in re.finditer(r'guardian (?:angel )?of (?:people born )?([A-Z][a-z]+\.? ?\d{1,2}\s*[-\u2013]\s*(?:[A-Z][a-z]+\.? ?)?\d{1,2}(?: and [A-Z][a-z]+\.? ?\d{1,2}\s*[-\u2013]\s*(?:[A-Z][a-z]+\.? ?)?\d{1,2})?)', r['role']):
            if r['see_id'] or any(x[0] == 'guardian' and x[1] == 'entry' and x[4] == r['name'] for x in rules): continue
            for a, b in ranges_of(m.group(1)):
                rules.append(('guardian', 'entry', a, b, r['name'], '', f"{r['name']}: {m.group(0)}", r['page'], [r['name']] + variant_tokens(r['raw'])))
    # the 72 numbers: the date table lists the 72 in the order of the verse list (no. 42 Mikael and 48 Mihael as the record notes)
    vt = table('The 72 Schemhamphoras')
    verse_names = {}
    if vt:
        for row in vt['rows']:
            m = re.match(r'(\d+)\.\s*([^:]+):', row)
            if m: verse_names[int(m.group(1))] = m.group(2).strip()
    for i, nm in enumerate(shem_slots, 1):
        r = find(nm)
        if r is not None:
            r['f']['shem'].append(str(i))
            r['corr'].append(('one of the 72 (birth-date table order)', f'no. {i}' + (f'; the verse list spells it {verse_names[i]}' if i in verse_names else ''), str(gt['page']), 0))
    # weekdays
    def weekday_no(w): return WEEKDAYS.index(w) + 1
    for c in rec.get('correspondences', []):
        if c.get('key') == 'day angels' and c['entity'] in WEEKDAYS:
            nm = '|'.join(r['name'] for r in names_in(c['value']))
            rules.append(('weekday', 'Day, Angels of the (pp. 62-63)', weekday_no(c['entity']), weekday_no(c['entity']), nm, '', f"{c['entity']}: {c['value']}", str(c['page'])))
    pt = table('Planets and angels by day of week')
    if pt:
        for row in pt['rows']:
            m = re.match(r'(\w+day):\s*(\w+),\s*(.+)$', row)
            if m and m.group(1) in WEEKDAYS:
                nm = '|'.join(r['name'] for r in names_in(m.group(3)))
                rules.append(('weekday', 'Planetary Angels entry (pp. 163-164)', weekday_no(m.group(1)), weekday_no(m.group(1)), nm, m.group(2), row, str(pt['page'])))
    wt = table('Angels of the week')
    if wt:
        for row in wt['rows']:
            m = re.match(r'(Barrett|Peter de Abano[^:]*?, Heptameron)[^:]*:\s*(.+)$', row)
            if not m: continue
            src = 'Barrett, The Magus (p. 220)' if m.group(1) == 'Barrett' else 'Peter de Abano, Heptameron (p. 220)'
            for part in m.group(2).split(';'):
                pm = re.match(r'\s*(\w+day)\s+(.+)$', part)
                if pm and pm.group(1) in WEEKDAYS:
                    nm = '|'.join(r['name'] for r in names_in(pm.group(2)))
                    rules.append(('weekday', src, weekday_no(pm.group(1)), weekday_no(pm.group(1)), nm, '', part.strip(), str(wt['page'])))
    mt = table('Monthly angels')
    if mt:
        for row in mt['rows']:
            m = re.match(r'(\w+):\s*(.+)$', row)
            if m and m.group(1) in MONTHS:
                nm = '|'.join(r['name'] for r in names_in(m.group(2))) or m.group(2).strip()
                rules.append(('month', 'Monthly angels (p. 149)', MONTHS.index(m.group(1)) + 1, MONTHS.index(m.group(1)) + 1, nm, '', row, str(mt['page'])))
    ot = table('Olympian spirit reign dates')
    if ot:
        for row in ot['rows']:
            m = re.match(r'(\w+):\s*(.+)$', row)
            if not m: continue
            for part in m.group(2).split(';'):
                y = years_of(part.replace('again', '').strip())
                if y: rules.append(('olympian', 'Olympian spirits, reigns (as printed)', y[0], y[1], m.group(1), '', row, str(ot['page'])))
    st = table('Rudolf Steiner: seven Archangels')
    if st:
        for row in st['rows']:
            m = re.match(r'(\w+):\s*(.+)$', row)
            y = years_of(m.group(2)) if m else None
            if y: rules.append(('steiner', "Rudolf Steiner's eras of the Archangels", y[0], y[1], m.group(1), '', row, str(st['page'])))

    # rituals naming the angel
    invokes = []
    for rt in rec.get('rituals', []):
        hits = names_in(rt.get('name', '')) or names_in(rt.get('purpose', ''))   # the ritual's own name first; its purpose only when the name names none
        for r in hits:
            invokes.append((r['id'], rt.get('name', ''), rt.get('purpose', ''), '\n'.join(rt.get('steps', [])), str(rt.get('pages', '')),
                            rt.get('ethics_flag', ''), '; '.join(rt.get('cautions', []))))

    for r in rows:
        f = r['f']
        db.execute('INSERT INTO angel VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)',
                   (r['id'], r['name'], r['variants'], r['kind'], r['record_kind'], split_multi(f['rank']), split_multi(f['choir']), split_multi(f['governs']),
                    split_multi(f['planet']), split_multi(f['sign']), split_multi(f['day']), split_multi(f['hour']), split_multi(f['month']),
                    split_multi([e.capitalize() for e in f['element']]), split_multi(f['direction']), split_multi(f['heaven']), split_multi(f['sephirah']),
                    split_multi(f['tarot']), split_multi(f['mansion']), split_multi(f['shem']), split_multi(f['purpose']), SOURCE, r['page'], r['flag'],
                    r['flag_note'], r['see_id']))
        for k, v, p, fl in r['corr']: db.execute('INSERT INTO angel_corr VALUES(?,?,?,?,?)', (r['id'], k, v, p, fl))
    for i, x in enumerate(rules, 1):
        x = x if len(x) == 9 else x + ([x[4]] if x[4] else [],)
        db.execute('INSERT INTO angel_rule VALUES(?,?,?,?,?,?,?,?,?,?)', (i,) + x[:8] + (split_multi(v.lower() for v in x[8]),))
    for x in invokes: db.execute('INSERT INTO angel_invoke VALUES(?,?,?,?,?,?,?)', x)
    for i, t in enumerate(rec.get('disagreements', []), 1):
        db.execute('INSERT INTO angel_disagreement VALUES(?,?,?)', (i, t, '|'.join(r['name'] for r in names_in(t))))
    meta = {'archive_id': rec.get('archive_id', ''), 'title': rec.get('title', ''), 'author': rec.get('author', ''), 'rights': rec.get('rights_notice', ''),
            'count.angel': str(len(rows)), 'count.main': str(sum(1 for r in rows if not r['see_id'])), 'count.rule': str(len(rules)),
            'count.corr': str(sum(len(r['corr']) for r in rows)), 'count.invoke': str(len(invokes)), 'count.unlinked_corr': str(unlinked),
            'withheld': "the 72 verses (the book's printing); the words of the four invocations (in copyright); topics and persons (not angels)",
            'safety': ' | '.join(rec.get('safety', []))}
    for k, v in meta.items(): db.execute('INSERT INTO angel_meta VALUES(?,?)', (k, v))
    db.commit(); db.close()
    return (len(rows), len(rules), sum(len(r['corr']) for r in rows), len(invokes), len(rec.get('disagreements', [])))

if __name__ == '__main__':
    if len(sys.argv) != 3: print(__doc__); sys.exit(2)
    n = build(sys.argv[1], sys.argv[2])
    print(f'angels: {n[0]} rows, {n[1]} rules, {n[2]} correspondences, {n[3]} ritual links, {n[4]} disagreements')
