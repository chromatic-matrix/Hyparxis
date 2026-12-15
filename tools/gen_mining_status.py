"""Mining progress for the app's Archive: every book in the mining queue, whether a reader has mined it, how deeply,
and how many of its tables are in the app. Reads the queue and the records; writes one JSON file (titles and counts only)."""
import json, os, sys, sqlite3
queue, recdir, db, out = sys.argv[1:5]
q = json.load(open(queue))
recs = {}
for f in os.listdir(recdir):
    if not f.endswith('.json'): continue
    aid = f[:-5].split('.v3')[0]
    try: r = json.load(open(os.path.join(recdir, f)))
    except Exception: continue
    cur = recs.get(aid)
    if cur is None or f.endswith('.v3.json'): recs[aid] = r
tables = {}
try:
    c = sqlite3.connect(db)
    for aid, n, rows in c.execute("SELECT archive_id, COUNT(*), SUM(nrows) FROM book_table GROUP BY archive_id"): tables[aid] = (n, rows or 0)
except Exception: pass
def depth(r):
    if r is None: return ""
    st = str(r.get('status', '')).lower()
    return 'complete' if 'complete' in st else (st[:40] or 'mined')
items = []
for i in q:
    aid = i.get('id') or ''
    r = recs.get(aid)
    t = tables.get(aid, (0, 0))
    items.append({"id": aid, "title": (i.get('title') or aid)[:160], "tier": i.get('tier', ''), "rank": i.get('rank', 0), "pages": i.get('pages', 0),
                  "mined": r is not None, "status": depth(r), "tables": t[0], "rows": t[1],
                  "counts": {k: len(r.get(k) or []) for k in ('rituals', 'correspondences', 'names', 'tables') if r is not None and isinstance(r.get(k), list)} if r else {}})
extra = [a for a in recs if a not in {i.get('id') for i in q}]
json.dump({"queue": len(q), "mined": sum(1 for x in items if x['mined']), "outside_queue": len(extra), "items": items}, open(out, 'w'), ensure_ascii=False)
print(len(q), sum(1 for x in items if x['mined']), len(extra))
