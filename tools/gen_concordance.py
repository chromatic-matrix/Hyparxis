"""Library concordance: for every name the apps know (entities, Goetia, Shem, Olympic, archangels, planets' herbs and
stones, Skinner single-word names, astrology terms), the owner's books and pages that mention it, from the full-text
index corpus.db (owner's own copies). Stores only term -> (book, page numbers, hit count): no text from the books.
Output: archive/mining/derived/concordance.json (cached; gen_dossier loads it into core.sqlite)."""
import sqlite3, json, re, sys, os, time
corpus, core, out = sys.argv[1], sys.argv[2], sys.argv[3]
c = sqlite3.connect(corpus); k = sqlite3.connect(core)
terms = set()
for (n,) in k.execute('SELECT name FROM entity'): terms.add(n.split('(')[0].strip())
for (n,) in k.execute('SELECT name FROM goetia'): terms.add(n)
for (v,) in k.execute("SELECT value FROM skinner WHERE list='shem_ha_mephorash_72' AND col='angel name'"): terms.add(v)
for (v,) in k.execute("SELECT value FROM attr WHERE key IN ('Archangel','Angel','Intelligence','Spirit','Olympic spirit','Stones','Metal','Incense','Herbs / plants','Essential oil / anointing')"):
    for t in re.split(r'[,;/]| or ', v): t = t.strip(' .()'); terms.add(t) if 2 < len(t) < 30 else None
for (v,) in k.execute("SELECT DISTINCT value FROM skinner WHERE length(value) BETWEEN 4 AND 18 AND value GLOB '[A-Z][a-z]*' AND value NOT GLOB '* *'"): terms.add(v)
terms |= {'Part of Fortune', 'Lot of Spirit', 'zodiacal releasing', 'profection', 'firdaria', 'solar return', 'lunar return', 'progressed Moon', 'solar arc', 'void of course',
          'Via Combusta', 'cazimi', 'combust', 'under the beams', 'sect', 'bounds', 'decan', 'lunar mansion', 'Behenian', 'antiscia', 'planetary hour', 'Algol', 'Regulus', 'Spica', 'Antares', 'Aldebaran', 'Sirius'}
STOP = {'The', 'And', 'For', 'With', 'From', 'This', 'That', 'None', 'Name', 'Table', 'Book', 'Part', 'Fire', 'Water', 'Earth', 'Air'}
terms = sorted(t for t in terms if t and t not in STOP and not t.isdigit())
titles = dict(c.execute('SELECT DISTINCT archive_id, archive_id FROM pages').fetchall())
res = {}; t0 = time.time()
for i, t in enumerate(terms):
    q = '"' + t.replace('"', '') + '"'
    try: rows = c.execute('SELECT archive_id, page FROM pages WHERE pages MATCH ? LIMIT 4000', (q,)).fetchall()
    except Exception: continue
    by = {}
    for a, p in rows: by.setdefault(a, []).append(int(p))
    if by: res[t] = sorted(([a, sorted(set(ps))[:12], len(ps)] for a, ps in by.items()), key=lambda x: -x[2])[:30]
    if i % 500 == 0: print(i, len(terms), round(time.time() - t0), 's', flush=True)
os.makedirs(os.path.dirname(out), exist_ok=True)
json.dump({'terms': res, 'source': 'corpus.db full-text index of the owner\'s own books; pages only'}, open(out, 'w'))
print('terms', len(terms), 'with hits', len(res), 'rows', sum(len(v) for v in res.values()), round(time.time() - t0), 's')
