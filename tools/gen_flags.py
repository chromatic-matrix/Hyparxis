"""Flagged workings outside Daily practice (audit D-02 / D-03, 21 Dec 2026).

Owner ruling of 16 Dec 2026: workings meant to harm, bind, coerce or compel a person are kept in full and shown with a plain warning, but
only behind the "Show flagged workings" switch (off by default), and they are never suggested. Daily practice, Psalms and the paired
texts already carried a flag; the ritual table, the Formularium (Illes' spells, a book table) and the mined notes did not, so "Best rites
now" could offer a vengeance sigil. This generator marks them with the same rule (tools/harm_rules.py), applied to the records' own fields:

  ritual        columns flagged (0/1) and flag_reason are added if missing and filled for every rite. A mined rite (MR-<book>-<n>) is judged
                on its mining record item (with the reviews.json ethics flag, as build_core.py uses it); a catalogue rite on its stored record.
                A rite build_core already filed under "Baneful / coercive" or "Historical" is flagged too.
  flagged_item  (scope, key, reason): scope 'spell' keyed "name|page" for the Formularium rows; scope 'mined' keyed by the mined table's
                rowid for its spells and practices sections.

Usage: python3 -I tools/gen_flags.py RECORDS_DIR CORE_SQLITE [REVIEWS_JSON]
Idempotent: every run resets the flags and writes them again.
"""
import glob, json, os, re, sqlite3, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from harm_rules import clean, harm_reasons  # noqa: E402

SPELLS_ID = 'ARCHIVE-BOOK-REF-0010'
MINED_SECTIONS = ('spells', 'practices')


def texts(v):
    """A field as a list of strings (lists and dicts flattened)."""
    if v is None: return []
    if isinstance(v, str): return [v] if v.strip() else []
    if isinstance(v, (int, float)): return [str(v)]
    if isinstance(v, list): return [s for x in v for s in texts(x)]
    if isinstance(v, dict): return [s for x in v.values() for s in texts(x)]
    return [str(v)]


def item_reason(it, section=''):
    """Plain-words reason an item (a record ritual, spell or practice, or a stored rite record) is a flagged working, or ''."""
    if not isinstance(it, dict): return ''
    name = clean(it.get('name') or it.get('title'))
    purpose = clean(' '.join(texts(it.get('purpose')) + texts(it.get('objective')) + texts(it.get('use'))))
    steps = texts(it.get('steps')) or texts(it.get('procedure')) or texts(it.get('method')) or (texts(it.get('summary')) if section == 'spells' else [])
    words = texts(it.get('words')) + texts(it.get('spoken'))
    timing = clean(' '.join(texts(it.get('timing'))))
    cat = clean(it.get('category')) if isinstance(it.get('category'), str) else ''
    scat = clean(it.get('purpose_category') or it.get('chapter')) if section == 'spells' else ''
    withheld = clean(' '.join(texts(it.get('withheld'))))
    reasons, _ = harm_reasons(it, name, purpose, words, steps, timing, cat, scat, withheld)
    return '; '.join(reasons)[:400]


def family_reason(family):
    f = (family or '').strip()
    return 'the record marks it baneful or coercive' if f.startswith('Baneful') or f.startswith('Historical') else ''


def canonical_records(rdir):
    """The record files exactly as build_core.py picks them (.v3 when complete; .part and .tmp skipped)."""
    out = []
    for f in sorted(glob.glob(os.path.join(rdir, '*.json'))):
        if '.v3.' in f or '.part' in f or f.endswith('.tmp'): continue
        v3 = f[:-5] + '.v3.json'
        if os.path.exists(v3):
            try:
                with open(v3, encoding='utf-8') as h:
                    if json.load(h).get('status') == 'complete': f = v3
            except Exception: pass
        try:
            with open(f, encoding='utf-8') as h: d = json.load(h)
        except Exception: continue
        if isinstance(d, dict) and d.get('archive_id'): out.append(d)
    return out


def record_rite_reasons(records, reviews):
    """MR id -> reason for every ritual item of every record (the id build_core.py gives it: MR-<short>-<nn>, counted from 1)."""
    out = {}
    for d in records:
        aid = d['archive_id']; short = re.sub(r'^ARCHIVE-(BOOK-)?', '', aid)
        for i, r in enumerate(d.get('rituals') or [], 1):
            if not isinstance(r, dict) or 'name' not in r: continue
            it = dict(r)
            rv = reviews.get(f"{aid}::{r['name']}", {}) if isinstance(reviews, dict) else {}
            if isinstance(rv, dict) and rv.get('ethics_flag'): it['ethics_flag'] = rv['ethics_flag']
            out[f'MR-{short}-{i:02d}'] = item_reason(it, 'rituals')
    return out


def build(rdir, core, reviews_path=None, quiet=False):
    reviews = {}
    if reviews_path and os.path.exists(reviews_path):
        with open(reviews_path, encoding='utf-8') as h: reviews = json.load(h)
    by_record = record_rite_reasons(canonical_records(rdir), reviews) if rdir and os.path.isdir(rdir) else {}
    db = sqlite3.connect(core)
    cols = [r[1] for r in db.execute('PRAGMA table_info(ritual)')]
    if 'flagged' not in cols: db.execute('ALTER TABLE ritual ADD COLUMN flagged INT NOT NULL DEFAULT 0')
    if 'flag_reason' not in cols: db.execute('ALTER TABLE ritual ADD COLUMN flag_reason TEXT')
    upd = []
    for rid, family, rec in db.execute('SELECT id, family, record FROM ritual').fetchall():
        why = by_record.get(rid, '') or family_reason(family)
        if not why and rec:
            try: why = item_reason(json.loads(rec), 'rituals')
            except Exception: why = ''
        upd.append((1 if why else 0, why, rid))
    db.executemany('UPDATE ritual SET flagged=?, flag_reason=? WHERE id=?', upd)
    db.execute('DROP TABLE IF EXISTS flagged_item')
    db.execute('CREATE TABLE flagged_item(scope TEXT NOT NULL, key TEXT NOT NULL, reason TEXT, PRIMARY KEY(scope, key))')
    spells = 0
    if db.execute("SELECT 1 FROM sqlite_master WHERE name='book_table'").fetchone():
        for cols_j, rows_j in db.execute("SELECT cols, rows FROM book_table WHERE archive_id=? AND title='Spells'", (SPELLS_ID,)).fetchall():
            cs = json.loads(cols_j or '[]')
            for row in json.loads(rows_j or '[]'):
                it = {c: (row[k] if k < len(row) else '') for k, c in enumerate(cs)}
                why = item_reason(it, 'spells')
                if why:
                    db.execute('INSERT OR IGNORE INTO flagged_item VALUES (?,?,?)', ('spell', clean(it.get('name')) + '|' + clean(it.get('page')), why)); spells += 1
    mined = 0
    if db.execute("SELECT 1 FROM sqlite_master WHERE name='mined'").fetchone():
        for rowid, sec, body in db.execute('SELECT rowid, section, body FROM mined WHERE section IN (%s)' % ','.join('?' * len(MINED_SECTIONS)), MINED_SECTIONS).fetchall():
            try: it = json.loads(body)
            except Exception: continue
            why = item_reason(it, sec)
            if why: db.execute('INSERT OR IGNORE INTO flagged_item VALUES (?,?,?)', ('mined', str(rowid), why)); mined += 1
    db.commit()
    n = db.execute('SELECT COUNT(*) FROM ritual WHERE flagged=1').fetchone()[0]; total = db.execute('SELECT COUNT(*) FROM ritual').fetchone()[0]
    db.close()
    if not quiet:
        print('ritual flagged', n, 'of', total, '(record-judged', sum(1 for v in by_record.values() if v), ')')
        print('flagged spells (Formularium)', spells, '; flagged mined spells and practices', mined)
    return dict(rituals=n, total=total, spells=spells, mined=mined)


if __name__ == '__main__':
    rdir, core = sys.argv[1], sys.argv[2]
    rev = sys.argv[3] if len(sys.argv) > 3 else os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(rdir.rstrip('/')))), 'reviews.json')
    build(rdir, core, rev)
