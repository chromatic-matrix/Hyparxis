"""In your books: every mined item of every record as one row (audit section 2, D-07 first slice, D-08, D-63; 21 Dec 2026).

The records hold about 133,000 items that reached the app only as JSON text in table `mined` (correspondences, names, timing rules) or not
at all (materia, source_texts, disagreements outside the placements). This writes them as plain rows that a screen can browse by book and by
kind and search in full text:

  mined_book(book, archive_id, work)          one row per book (the work's title is kept once, not on every item)
  mined_item(id, book, kind, name, text, page, flags, flag_reason, seq)
      kind   correspondence | name | timing | table | materia | disagreement | source_text   (one per record section of that name)
      name   the item's subject (entity, name, item, topic ...); text: the rest of the item in plain words, as the record has it (in-copyright
             prose stays the reader's paraphrase; public-domain text stays verbatim); page: the page as the record gives it, shortened
      flags  comma list: 'flagged' (the one harm rule of tools/harm_rules.py: a record's ethics flag on any item; the word rule on items that
             are things to do: timing rules and materia), 'public domain' (the item or its record is marked so), 'unsure'
  mined_item_fts  full-text index (FTS4, content table mined_item, simple tokenizer: works on any script split by spaces)
  mined_item_count(book, kind, n)               counts for browsing by book

A disagreement keeps both (or all) sides, one per line, each with the source the record names. Long texts are kept whole unless the table
would pass MAX_MB; then texts longer than TRIM letters end with "... (more on p. N)". BAR-0007 and every other id in excluded.json is left out.

Usage: python3 -I tools/gen_mined_items.py RECORDS_DIR CORE_SQLITE [EXCLUDED_JSON]
"""
import json, os, re, sqlite3, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from harm_rules import clean, ethics_out  # noqa: E402
from gen_flags import canonical_records, item_reason, texts  # noqa: E402

SECTIONS = [('correspondences', 'correspondence'), ('names', 'name'), ('timing_rules', 'timing'), ('tables', 'table'), ('materia', 'materia'),
            ('disagreements', 'disagreement'), ('source_texts', 'source_text'),
            # theory (owner ruling 22 Dec 2026): what a method rests on; definitions, doctrines and glossaries of the older records are the same thing
            ('theory', 'theory'), ('definitions', 'theory'), ('doctrines', 'theory'), ('glossary', 'theory'), ('computable_rules', 'rule'), ('design_rules', 'rule'), ('chapter_map', 'chapter')]
NAME_KEYS = {'correspondence': ('entity',), 'name': ('name',), 'timing': ('applies_to', 'name'), 'table': ('name', 'title', 'id'),
             'materia': ('name', 'item', 'substance', 'entry', 'latin'), 'disagreement': ('topic', 'issue', 'point', 'claim', 'kind'),
             'source_text': ('name', 'title', 'label', 'kind', 'work'), 'theory': ('topic', 'term', 'name', 'title', 'entry', 'concept'),
             'rule': ('name', 'title', 'topic'), 'chapter': ('chapter', 'title', 'name', 'section', 'heading')}
PAGE_KEYS = ('page', 'pages', 'pdf_page', 'p', 'book_page')
WORD_RULE_KINDS = {'timing', 'materia'}   # things to do: the word rule applies; elsewhere (quoted texts such as the Enochian Calls included) only the record's own ethics flag
SKIP_KEYS = set(PAGE_KEYS) | {'ethics_flag', 'pages_all', 'extraction', 'heading_source', 'text_checked', 'second_scan'}
MAX_MB = 120
TRIM = 600


def short_page(v):
    p = clean(' '.join(texts(v)))
    m = re.search(r'pdf\.?\s*p{0,2}\.?\s*(\d+(?:\s*[-\u2013]\s*\d+)?)', p, re.I)
    if m: return re.sub(r'\s+', '', m.group(1))
    return p[:40]


def plain(v):
    """A field in plain words: lists one item per line (rows of a table joined by ' | '), dicts as 'key: value'."""
    if v is None: return ''
    if isinstance(v, str): return clean(v)
    if isinstance(v, (int, float, bool)): return str(v)
    if isinstance(v, list):
        out = []
        for x in v:
            if isinstance(x, list): out.append(' | '.join(plain(y) for y in x))
            else: out.append(plain(x))
        return '\n'.join(o for o in out if o)
    if isinstance(v, dict): return '; '.join(f'{k.replace("_", " ")}: {plain(x)}' for k, x in v.items() if plain(x))
    return clean(v)


def side_lines(it):
    """The sides of a disagreement, one per line, each with its source where the record names one."""
    lines = []
    for a, b in (('position_a', 'source_a'), ('position_b', 'source_b')):
        if it.get(a): lines.append(plain(it[a]) + (' (' + plain(it[b]) + ')' if it.get(b) else ''))
    pos = it.get('positions')
    if isinstance(pos, list):
        for x in pos:
            if isinstance(x, dict):
                who = plain(x.get('source') or x.get('who') or x.get('author') or x.get('book') or '')
                what = plain(x.get('position') or x.get('view') or x.get('text') or x.get('claim') or {k: v for k, v in x.items() if k not in ('source', 'who', 'author', 'book')})
                lines.append((who + ': ' if who else '') + what)
            else: lines.append(plain(x))
    elif isinstance(pos, dict):
        lines.extend(f'{k}: {plain(v)}' for k, v in pos.items())
    return [l for l in lines if l]


def row_of(kind, it, rec_pd):
    """(name, text, page, flags, reason) for one record item, or None when it holds nothing."""
    if isinstance(it, str):
        t = clean(it)
        return (t[:120], t if len(t) > 120 else '', '', 'public domain' if rec_pd else '', '') if t else None
    if not isinstance(it, dict): return None
    nk = next((k for k in NAME_KEYS[kind] if clean(' '.join(texts(it.get(k))))), None)
    name = clean(' '.join(texts(it.get(nk))))[:200] if nk else ''
    page = next((short_page(it.get(k)) for k in PAGE_KEYS if it.get(k) not in (None, '', [])), '')
    used = {nk} | SKIP_KEYS
    if kind == 'correspondence':
        body = [f"{plain(it.get('key'))}: {plain(it.get('value'))}".strip(': ')]; used |= {'key', 'value'}
    elif kind == 'timing':
        body = [plain(it.get('rule'))]; used |= {'rule'}
    elif kind == 'theory':
        body = [plain(it.get('claim') or it.get('definition') or it.get('meaning'))]; used |= {'claim', 'definition', 'meaning'} if not (it.get('claim') and it.get('definition')) else {'claim'}
        if plain(it.get('how_to_use')): body.append('In practice: ' + plain(it['how_to_use'])); used.add('how_to_use')
        if plain(it.get('applies_to')): body.append('Explains: ' + plain(it['applies_to'])); used.add('applies_to')
    elif kind == 'source_text':
        body = [plain(it.get('text'))]; used |= {'text'}
    elif kind == 'table':
        cols = it.get('columns') or it.get('cols')
        body = ([' | '.join(plain(c) for c in cols)] if isinstance(cols, list) else []) + [plain(it.get('rows'))]; used |= {'columns', 'cols', 'rows'}
    elif kind == 'disagreement':
        sides = side_lines(it); body = [plain(it.get('detail') or it.get('text') or it.get('note'))] + sides
        used |= {'detail', 'text', 'note', 'position_a', 'position_b', 'source_a', 'source_b', 'positions'}
    else:
        body = []
    rest = [f'{k.replace("_", " ")}: {plain(v)}' for k, v in it.items() if k not in used and plain(v)]
    text = '\n'.join(b for b in body + rest if b)
    if not name:
        name = text.split('\n', 1)[0][:120]
    if not name and not text: return None
    flags, why = [], ''
    if ethics_out(it) or kind in WORD_RULE_KINDS:
        why = item_reason(dict(it, objective=plain(it.get('objective')) + ' ' + text), '') if kind in WORD_RULE_KINDS else ('the record marks it baneful or coercive' if ethics_out(it) else '')
        if not why and ethics_out(it): why = 'the record marks it baneful or coercive'
    if why: flags.append('flagged')
    st = ' '.join(clean(it.get(k)) for k in ('status', 'words_status', 'rights'))
    if rec_pd or re.search(r'\bPD\b|public domain|verbatim', st, re.I): flags.append('public domain')
    if it.get('unsure') or re.search(r'unsure|uncertain', st, re.I): flags.append('unsure')
    return name, text, page, ','.join(flags), why[:300]


def collect(rdir, excluded):
    rows = []
    for d in canonical_records(rdir):
        aid = d['archive_id']
        if aid in excluded: continue
        work = clean(d.get('title') or aid)[:200]; rec_pd = bool(d.get('public_domain'))
        for sec, kind in SECTIONS:
            items = d.get(sec)
            if not isinstance(items, list): continue
            for i, it in enumerate(items):
                r = row_of(kind, it, rec_pd)
                if r: rows.append((aid, work, kind) + r + (i,))
    seen, out = set(), []                                   # the same row twice in one book is shown once; an empty cell is a dash, never the word None
    for x in rows:
        x = x[:4] + (re.sub(r'(?m)^[^\n:|]{1,40}: None\n?', '', re.sub(r'(?m)(^|\| )None(?= \||$)', r'\1—', x[4] or '')).strip(),) + x[5:]
        if x[:6] in seen or not (x[3] or x[4]): continue
        seen.add(x[:6]); out.append(x)
    return out


def trimmed(rows):
    out = []
    for aid, work, kind, name, text, page, flags, why, seq in rows:
        if len(text) > TRIM:
            text = text[:TRIM].rsplit(' ', 1)[0] + ' ... (more ' + (f'on p. {page}' if page else 'in the book') + ')'
        out.append((aid, work, kind, name, text, page, flags, why, seq))
    return out


def write(db, rows):
    for t in ('mined_item_fts', 'mined_item_count', 'mined_item', 'mined_book'): db.execute(f'DROP TABLE IF EXISTS {t}')
    db.execute('CREATE TABLE mined_book(book INTEGER PRIMARY KEY, archive_id TEXT NOT NULL, work TEXT)')
    books = {}
    for r in rows:
        if r[0] not in books: books[r[0]] = (len(books) + 1, r[1])
    db.executemany('INSERT INTO mined_book VALUES (?,?,?)', [(b, aid, w) for aid, (b, w) in books.items()])
    db.execute('CREATE TABLE mined_item(id INTEGER PRIMARY KEY, book INT NOT NULL, kind TEXT NOT NULL, name TEXT, text TEXT, page TEXT, '
               'flags TEXT, flag_reason TEXT, seq INT)')
    db.executemany('INSERT INTO mined_item(book, kind, name, text, page, flags, flag_reason, seq) VALUES (?,?,?,?,?,?,?,?)',
                   [(books[r[0]][0],) + tuple(r[2:]) for r in rows])
    db.execute('CREATE INDEX ix_mined_item_book ON mined_item(book, kind, seq)')
    db.execute('CREATE INDEX ix_mined_item_kind ON mined_item(kind)')
    db.execute('CREATE VIRTUAL TABLE mined_item_fts USING fts4(content="mined_item", name, text)')
    db.execute("INSERT INTO mined_item_fts(mined_item_fts) VALUES('rebuild')")
    db.execute('CREATE TABLE mined_item_count(book INT, kind TEXT, n INT)')
    db.execute('INSERT INTO mined_item_count SELECT book, kind, COUNT(*) FROM mined_item GROUP BY book, kind')
    db.commit()


def size_mb(rows):
    """The bytes the tables take, measured by writing them to a scratch database in memory."""
    m = sqlite3.connect(':memory:'); write(m, rows)
    n = m.execute('PRAGMA page_count').fetchone()[0] * m.execute('PRAGMA page_size').fetchone()[0]; m.close()
    return n / 1e6


def build(rdir, core, excluded=(), quiet=False, max_mb=MAX_MB):
    rows = collect(rdir, set(excluded))
    mb = size_mb(rows); trim = mb > max_mb
    if trim: rows = trimmed(rows); mb = size_mb(rows)
    db = sqlite3.connect(core)
    write(db, rows)
    stats = dict(db.execute('SELECT kind, COUNT(*) FROM mined_item GROUP BY kind').fetchall())
    stats['flagged'] = db.execute("SELECT COUNT(*) FROM mined_item WHERE flags LIKE '%flagged%'").fetchone()[0]
    stats['books'] = db.execute('SELECT COUNT(*) FROM mined_book').fetchone()[0]
    db.close()
    stats['rows'] = len(rows); stats['size_mb'] = round(mb, 1); stats['trimmed'] = trim
    if not quiet: print('mined_item', stats)
    return stats


if __name__ == '__main__':
    rdir, core = sys.argv[1], sys.argv[2]
    exf = sys.argv[3] if len(sys.argv) > 3 else os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(rdir.rstrip('/')))), 'excluded.json')
    ex = [k for k in (json.load(open(exf, encoding='utf-8')) if os.path.exists(exf) else {}) if not k.startswith('_')]
    build(rdir, core, ex)
