"""Scrying module data for all three apps: the scrying methods already mined from the owner's books (paraphrased procedures, as in core.sqlite),
and Trithemius's crystal rite from Barrett's Magus (1801), public domain, complete from the owner's copy (pd_text).
Usage: python3 -I gen_scrying.py <core.sqlite> <out.json> [<second out.json> ...]"""
import json, re, sqlite3, sys
db = sqlite3.connect(sys.argv[1])
METHODS = [  # (ritual id, speculum the method uses)
    ('MR-GDQ-0280-24', 'mirror'), ('MR-GDQ-0417-42', 'tattva'), ('MR-GDQ-0354-29', 'tattva'), ('MR-GDQ-0417-43', 'tattva'), ('MR-GDQ-0355-03', 'tattva'),
    ('MR-GDQ-0355-04', 'tattva'), ('MR-GDQ-0417-47', 'tattva'), ('MR-SOL-0021-16', 'crystal'), ('MR-PLM-0015-01', 'crystal'), ('MR-PLM-0012-03', 'crystal'),
    ('MR-GDQ-0280-30', 'crystal'), ('MR-SOL-0085-07', 'crystal'), ('MR-SOL-0064-01', 'crystal'), ('MR-SOL-0037-06', 'mirror')]
AUTHOR = {'GDQ-0417': 'Israel Regardie', 'GDQ-0280': 'Denning and Phillips', 'GDQ-0354': 'Chic and Sandra Tabatha Cicero', 'GDQ-0355': 'Cicero', 'SOL-0021': 'Aaron Leitch',
          'PLM-0015': "Rankine and d'Este", 'PLM-0012': 'Nigel Jackson', 'SOL-0085': 'Jake Stratton-Kent', 'SOL-0064': 'Mitch Henson (ed.)', 'SOL-0037': 'Jake Stratton-Kent'}
def short_source(s):
    title = s.split(' (')[0].strip(); pp = re.search(r'(pp?\.\s*\d[^()]*)$', s.strip())
    return title + (', ' + pp.group(1).strip() if pp else '')
methods = []
for rid, spec in METHODS:
    r = db.execute('SELECT name, record FROM ritual WHERE id=?', (rid,)).fetchone()
    if not r or not r[1]: continue
    rec = json.loads(r[1]); steps = [s for s in (rec.get('steps') or []) if isinstance(s, str)]
    if not steps: continue
    who = AUTHOR.get(rid[3:11], '')
    methods.append({'id': rid, 'name': r[0], 'speculum': spec, 'source': (who + ', ' if who else '') + short_source(rec.get('source', '')), 'objective': rec.get('objective', ''),
                    'timing': rec.get('timing', ''), 'materials': rec.get('materials', ''), 'steps': steps, 'notes': rec.get('safety', '')})
assert len(methods) >= 10, len(methods)
row = db.execute("SELECT text, page FROM pd_text WHERE work='ARCHIVE-BOOK-CHA-0014' AND text LIKE '%Of the making of the CRYSTAL%'").fetchone()
pd = None
if row:
    t = row[0]; a = t.index('Of the making of the CRYSTAL'); b = t.find('THE CONCLUSION OF THE MAGUS', a)
    body = t[a:b if b > 0 else len(t)].strip()
    assert 'PROCURE of a lapidary' in body and 'planetary hour' in body
    pd = {'title': 'Of the making of the Crystal and the Form of Preparation for a Vision',
          'source': 'Trithemius of Spanheim, in Francis Barrett, The Magus (1801), Book II Part IV: public domain, complete and unaltered from your copy (pdf p. %s on). The plates it refers to are in your copy.' % row[1],
          'text': body}
out = {'methods': methods, 'crystal_text': pd,
       'tattva_source': "Regardie, The Golden Dawn (7th ed.), your copy: symbols and colours pdf p. 767; making the cards and the gaze of about twenty seconds, then a white surface, pdf pp. 768-769; the course from sunrise pdf pp. 767 and 792."}
for path in sys.argv[2:]: json.dump(out, open(path, 'w'), ensure_ascii=False)
print('scrying methods', len(methods), 'crystal text', len(pd['text']) if pd else 0)
