"""Two books side by side: items of two works joined item to item, with the basis of each join kept (table source_pair), and the items
themselves (table paired_text). Generic: a pair set names its two works; any later pair of texts can add a set. Read by core/SourcePairs.kt.

Set "orphic-hymns": Thomas Taylor, The Mystical Hymns of Orpheus (1824; ARCHIVE-BOOK-PDG-0017; public domain, text verbatim, with the
fumigation printed under each title) against Sara L. Mastros, Orphic Hymns Grimoire (ARCHIVE-BOOK-SOL-0046; in copyright, restated; one row
per hymn with her uses and the working built on it). Joined by hymn number when both books number the hymn; the basis line names the god as
each book names it (Taylor's Latin names, Mastros's Greek). A hymn only one book numbers stays unpaired: nothing is guessed. Mastros's
workings (her rituals with no hymn number) are attached to a hymn only when the hymn's row names a working and the working's pages lie
within that hymn's pages.

Set "orphic-same-text": ARCHIVE-BOOK-SOL-0083 (Temple of Solomon crash course) reprints some of Taylor's hymns. Its Daily practice items are
joined to Taylor's by the words of the two records (share of words of four letters or more, 80% or more, best match); relation
"same_text" tells Daily practice to list the hymn once, under Taylor, with "same text as Taylor" on the reprint.

Usage: python3 -I tools/gen_source_pairs.py RECORDS_DIR CORE_SQLITE   (run after tools/gen_daily_practice.py; ritual table from build_core)
"""
import collections, importlib.util, json, os, re, sqlite3, sys

_spec = importlib.util.spec_from_file_location('gdp', os.path.join(os.path.dirname(os.path.abspath(__file__)), 'gen_daily_practice.py'))
g = importlib.util.module_from_spec(_spec); _spec.loader.exec_module(g)
clean, strs = g.clean, g.strs

TAYLOR, MASTROS, CRASH = 'ARCHIVE-BOOK-PDG-0017', 'ARCHIVE-BOOK-SOL-0046', 'ARCHIVE-BOOK-SOL-0083'
SAME_TEXT_MIN = 0.8

def pages_of(p):
    """(first, last) printed page numbers of a field such as '73-77' or '177'; None when it has none."""
    nums = [int(x) for x in re.findall(r'\d+', clean(p))]
    return (min(nums), max(nums)) if nums else None

def within(inner, outer):
    return bool(inner and outer and outer[0] <= inner[0] and inner[1] <= outer[1])

def taylor_items(d):
    out = []
    for x in d.get('rituals') or []:
        n = x.get('number')
        if not isinstance(n, int): continue
        out.append(dict(key=f'hymn:{n}', number=n, kind='hymn', title=clean(x.get('title_printed')) or clean(x.get('name')), deity=clean(x.get('deity_or_power')),
                        incense=clean(x.get('fumigation_printed')), planet=clean(x.get('planet')), planet_basis=clean(x.get('planet_basis')),
                        text='\n'.join(w.strip() for w in strs(x.get('words'))), page=clean(x.get('pages')), rights='public domain',
                        details={'subtitle': clean(x.get('subtitle_printed')), 'incense_short': clean(x.get('incense'))}, flagged=0, flag_reason='',
                        record_name=clean(x.get('name'))))
    return out

def mastros_items(d):
    hymns, works = [], []
    for x in d.get('rituals') or []:
        det = {k: (strs(x.get(k)) if k in ('steps', 'words', 'spoken', 'cautions') else clean(x.get(k)))
               for k in ('purpose', 'timing', 'materials', 'preparation', 'steps', 'words', 'spoken', 'cautions', 'withheld', 'notes', 'substitute', 'hazard', 'working_built_on_hymn')}
        det = {k: v for k, v in det.items() if v and v != 'none stated'}
        flag = clean(x.get('ethics_flag')); flagged = 1 if flag and flag.lower() not in ('none', 'no') else 0
        if not flagged:
            why = g.is_harmful(clean(x.get('name')) + ' ' + clean(x.get('purpose')), ' '.join(strs(x.get('steps'))))
            if why: flagged, flag = 1, why
        it = dict(number=x.get('hymn_number'), title=clean(x.get('name')), deity=clean(x.get('deity')), incense='', planet='', planet_basis='', text='',
                  page=clean(x.get('pages')), rights='paraphrase', details=det, flagged=flagged, flag_reason=flag if flagged else '', record_name=clean(x.get('name')))
        if isinstance(x.get('hymn_number'), int): it.update(key=f'hymn:{x["hymn_number"]}', kind='hymn'); hymns.append(it)
        else: it.update(key='working:' + re.sub(r'[^a-z0-9]+', '-', it['title'].lower()).strip('-')[:60], kind='working'); works.append(it)
    # a working belongs to a hymn when the hymn's row names a working and the working's pages lie inside the hymn's pages
    for w in works:
        wp = pages_of(w['page']); owners = [h for h in hymns if h['details'].get('working_built_on_hymn') and within(wp, pages_of(h['page']))]
        if len(owners) == 1: w['number'] = owners[0]['number']; w['details']['attached_basis'] = f"named in the row of hymn {owners[0]['number']} and printed within its pages ({owners[0]['page']})"
    return hymns, [w for w in works if isinstance(w.get('number'), int)]

def words4(t): return set(re.findall(r"[a-z]{4,}", (t or '').lower()))

def same_text_pairs(crash, taylor, dp):
    """(Taylor's dp id, the reprint's dp id, basis) for each hymn the crash course reprints, judged by the words in the two records (the
    reprint's Daily practice item carries no words of its own). [dp]: (archive id, title) -> daily practice id."""
    tay = [(x, words4(' '.join(strs(x.get('words'))))) for x in taylor.get('rituals') or [] if isinstance(x.get('number'), int)]
    out = []
    for x in crash.get('rituals') or []:
        if 'hymn' not in clean(x.get('name')).lower(): continue
        ws = words4(' '.join(strs(x.get('words'))))
        if len(ws) < 20 or not tay: continue
        best = max(tay, key=lambda t: len(ws & t[1]) / len(ws)); share = len(ws & best[1]) / len(ws)
        a, b = dp.get((TAYLOR, clean(best[0].get('name')))), dp.get((CRASH, clean(x.get('name'))))
        if share >= SAME_TEXT_MIN and a and b:
            out.append((a, b, f"same text as Taylor's hymn {best[0]['number']} ({round(share * 100)}% of the reprint's words of four letters or more are in Taylor's); reprinted at p. {clean(x.get('pages') or x.get('page'))}"))
    return out

def build(rdir, core, quiet=False):
    recs = {d['archive_id']: d for d in g.load_records(rdir) if d['archive_id'] in (TAYLOR, MASTROS, CRASH)}
    db = sqlite3.connect(core)
    has = lambda t: db.execute("SELECT 1 FROM sqlite_master WHERE type='table' AND name=?", (t,)).fetchone() is not None
    rit = {}
    if has('ritual'):
        for i, n in db.execute('SELECT id, name FROM ritual'): rit.setdefault(n, i)
    dp = {}
    if has('daily_practice'):
        for i, a, t in db.execute('SELECT id, archive_id, title FROM daily_practice WHERE archive_id IN (?, ?, ?)', (TAYLOR, MASTROS, CRASH)): dp.setdefault((a, t), i)
    items, pairs, stats = [], [], collections.Counter()
    tay = taylor_items(recs[TAYLOR]) if TAYLOR in recs else []
    mh, mw = mastros_items(recs[MASTROS]) if MASTROS in recs else ([], [])
    for aid, lst in ((TAYLOR, tay), (MASTROS, mh + mw)):
        for it in lst:
            it.update(archive_id=aid, rit_id=rit.get(it['record_name'], ''), dp_id=dp.get((aid, it['record_name']), ''))
            items.append(it)
    tby = {it['number']: it for it in tay}; mby = {it['number']: it for it in mh}
    for n in sorted(set(tby) & set(mby)):
        t, m = tby[n], mby[n]
        pairs.append(('orphic-hymns', TAYLOR, t['key'], MASTROS, m['key'], f"same hymn number ({n}); Taylor names it \"{t['deity'].title()}\", Mastros \"{m['deity']}\"", 'pair'))
    stats['hymns paired'] = len(pairs)
    stats['Taylor hymns unpaired'] = len(set(tby) - set(mby)); stats['Mastros hymns unpaired'] = len(set(mby) - set(tby))
    stats['Mastros workings attached'] = len(mw)
    if TAYLOR in recs and CRASH in recs:
        for a, b, basis in same_text_pairs(recs[CRASH], recs[TAYLOR], dp): pairs.append(('orphic-same-text', TAYLOR, a, CRASH, b, basis, 'same_text'))
    stats['crash course reprints marked same text'] = sum(1 for p in pairs if p[6] == 'same_text')
    for t in ('source_pair', 'paired_text', 'source_pair_set'): db.execute(f'DROP TABLE IF EXISTS {t}')
    db.execute('CREATE TABLE source_pair_set(set_id TEXT PRIMARY KEY, title TEXT, a_archive TEXT, a_label TEXT, b_archive TEXT, b_label TEXT, note TEXT)')
    db.executemany('INSERT INTO source_pair_set VALUES (?,?,?,?,?,?,?)', [
        ('orphic-hymns', 'Orphic Hymns: two translations', TAYLOR, 'Thomas Taylor, 1824 (public domain, verbatim)', MASTROS, 'Sara L. Mastros, Orphic Hymns Grimoire (in copyright, restated)',
         'Joined by hymn number. A hymn only one book numbers is left unpaired. Mastros prints no incense lines; Taylor gives no workings.'),
        ('orphic-same-text', 'Hymns reprinted from Taylor', TAYLOR, 'Thomas Taylor, 1824', CRASH, 'Temple of Solomon crash course (reprint)',
         'The reprint carries Taylor\'s words; it is listed once, under Taylor.')])
    db.execute('CREATE TABLE source_pair(set_id TEXT NOT NULL, a_archive TEXT NOT NULL, a_key TEXT NOT NULL, b_archive TEXT NOT NULL, b_key TEXT NOT NULL, basis TEXT NOT NULL, relation TEXT NOT NULL)')
    db.executemany('INSERT INTO source_pair VALUES (?,?,?,?,?,?,?)', pairs)
    db.execute('''CREATE TABLE paired_text(set_id TEXT NOT NULL, archive_id TEXT NOT NULL, item_key TEXT NOT NULL, kind TEXT, number INT, title TEXT, deity TEXT,
        incense TEXT, planet TEXT, planet_basis TEXT, text TEXT, page TEXT, rights TEXT, details TEXT, flagged INT NOT NULL DEFAULT 0, flag_reason TEXT,
        rit_id TEXT, dp_id TEXT, seq INT, PRIMARY KEY(set_id, archive_id, item_key))''')
    db.executemany('INSERT INTO paired_text VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)', [
        ('orphic-hymns', it['archive_id'], it['key'], it['kind'], it['number'], it['title'], it['deity'], it['incense'], it['planet'], it['planet_basis'], it['text'],
         it['page'], it['rights'], json.dumps(it['details'], ensure_ascii=False), it['flagged'], it['flag_reason'], it['rit_id'], it['dp_id'], i) for i, it in enumerate(items)])
    db.commit(); db.close()
    if not quiet:
        print('paired_text rows', len(items), 'source_pair rows', len(pairs))
        for k, n in stats.items(): print('  ', k, n)
        print('   Taylor with ritual id', sum(1 for i in tay if i['rit_id']), 'with daily practice id', sum(1 for i in tay if i['dp_id']), 'with a planet', sum(1 for i in tay if i['planet']))
        print('   unpaired numbers: Taylor', sorted(set(tby) - set(mby)), 'Mastros', sorted(set(mby) - set(tby)))
    return items, pairs, stats

if __name__ == '__main__':
    build(sys.argv[1], sys.argv[2])
