"""Full public-domain texts for the in-app reader (T0 tier, doc 30). Text is taken from the full-text index of the owner's
copies (corpus.db) and split into sections; wrapped lines are joined into paragraphs; nothing is rewritten.
Works (all public domain): Barrett, The Magus (1801) Books I-II; Mathers, The Sacred Magic of Abramelin (1898);
Mead, Thrice-Greatest Hermes (1906). Writes core.sqlite table pd_text(work, seq, title, text, page)."""
import sqlite3, re, sys, json
corpus, core = sys.argv[1], sys.argv[2]
c = sqlite3.connect(corpus); k = sqlite3.connect(core)
WORKS = [('ARCHIVE-BOOK-CHA-0013', 'The Magus, Volume 1', 'Francis Barrett', '1801', 'chap'), ('ARCHIVE-BOOK-CHA-0014', 'The Magus, Volume 2', 'Francis Barrett', '1801', 'chap'),
         ('ARCHIVE-BOOK-HGA-0007', 'The Sacred Magic of Abramelin the Mage', 'S. L. MacGregor Mathers (tr.)', '1898', 'page'),
         ('ARCHIVE-BOOK-PAN-0006', 'Thrice-Greatest Hermes, Volume 1', 'G. R. S. Mead', '1906', 'page'), ('ARCHIVE-BOOK-PAN-0007', 'Thrice-Greatest Hermes (second file)', 'G. R. S. Mead', '1906', 'page'),
         ('ARCHIVE-BOOK-PLM-0035', 'Talismanic Magic (The Magus, Book I part 2)', 'Francis Barrett', '1801', 'page'),
         ('ARCHIVE-BOOK-ENO-0001', 'The 48 Angelical Keys (English)', 'John Dee and Edward Kelley (transcription as in your file)', '1584', 'page'),
         ('ARCHIVE-BOOK-ENO-0006', 'Compendium Heptarchiae Mysticae (English)', 'John Dee', '1588', 'page'),
         ('ARCHIVE-BOOK-UNC-0034', 'Steganographia', 'Johannes Trithemius', '1606', 'page'),
         ('ARCHIVE-BOOK-PLM-0041', 'Arbatel of Magick', 'tr. Robert Turner (Rowe transcription)', '1655', 'page')]
def paras(t):
    t = t.replace('\r', ''); t = re.sub(r'-\n(?=[a-z])', '', t)
    ps = [re.sub(r'\s*\n\s*', ' ', p).strip() for p in re.split(r'\n\s*\n|\n\t', t)]
    return '\n\n'.join(p for p in ps if p and not re.fullmatch(r'[\d\W]{0,6}', p))
k.execute('DROP TABLE IF EXISTS pd_text'); k.execute('CREATE TABLE pd_text(work TEXT, title TEXT, author TEXT, year TEXT, seq INT, section TEXT, text TEXT, page INT)')
rows = []
for aid, title, author, year, mode in WORKS:
    pages = c.execute('SELECT page, text FROM pages WHERE archive_id=? ORDER BY page', (aid,)).fetchall()
    if not pages: print('missing', aid); continue
    secs = []
    if mode == 'chap':
        cur = None
        for p, t in pages:
            if len(re.findall(r'(?m)^\s*CHAP\.\s*[IVXLC]+', t)) > 3: continue   # table of contents
            for part in re.split(r'(?m)^(?=\s*(?:CHAP\.\s*[IVXLC]+|BOOK\s+[IVX]+|PART\s+[IVX]+)\b)', t):
                head = part.strip().split('\n', 1)[0].strip()
                if re.match(r'(CHAP\.\s*[IVXLC]+|BOOK\s+[IVX]+|PART\s+[IVX]+)', head):
                    cur = [head[:120], [part], p]; secs.append(cur)
                elif cur: cur[1].append(part)
                else: cur = ['Front matter', [part], p]; secs.append(cur)
    else:
        for p, t in pages:
            lines = [l.strip() for l in t.split('\n') if l.strip()]
            if len(lines) > 1 and lines[0].lower().startswith(title.lower()[:20].lower()): lines = lines[1:]
            good = [l for l in lines[:6] if len(re.findall(r'[A-Za-z]', l)) >= 12 and not l.upper().startswith(('TALISMANIC MAGIC', 'THE MAGUS'))]
            head = f"p. {p} · " + (good[0] if good else ' '.join(lines[:8]))[:90]
            if secs and len(' '.join(lines)) < 400: secs[-1][1].append(t); continue
            secs.append([head, [t], p])
    for i, (h, parts, p) in enumerate(secs):
        txt = paras('\n'.join(parts))
        if len(txt) > 80: rows.append((aid, title, author, year, i, h, txt, p))
    print(title, len(secs), 'sections', sum(len(r[6]) for r in rows if r[0] == aid) // 1000, 'k chars')
k.executemany('INSERT INTO pd_text VALUES (?,?,?,?,?,?,?,?)', rows); k.execute('CREATE INDEX i_pd ON pd_text(work, seq)'); k.commit()

if len(sys.argv) > 3:   # Magus ships no core.sqlite: the practice texts as JSON
    out = []
    for aid in ('ARCHIVE-BOOK-HGA-0007', 'ARCHIVE-BOOK-ENO-0001', 'ARCHIVE-BOOK-PLM-0035', 'ARCHIVE-BOOK-PLM-0041'):
        rs = [r for r in rows if r[0] == aid]
        if rs: out.append({'work': aid, 'title': rs[0][1], 'author': rs[0][2], 'year': rs[0][3], 'sections': [{'s': r[5], 'p': r[7], 't': r[6]} for r in rs]})
    json.dump({'works': out}, open(sys.argv[3], 'w'), ensure_ascii=False); print('magus pd works', len(out))
