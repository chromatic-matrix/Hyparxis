"""Reader reviews (records' `review`) and the owner's decisions -> book_reviews.json, shown on each book's page and in the Reviews tab of "In your books".
usage: python3 -I tools/gen_book_reviews.py RECORDS_DIR DECISIONS_JSON OUT_JSON"""
import glob, json, os, sys
D = json.load(open(sys.argv[2])); out = {}
L = lambda x: [str(i) for i in x] if isinstance(x, list) else [str(x)] if x else []
for f in sorted(glob.glob(sys.argv[1] + '/*.json')):
    d = json.load(open(f)); r = d.get('review'); a = d.get('archive_id')
    if not isinstance(r, dict) or not a or a != os.path.basename(f)[:-5]: continue
    s = str(r.get('suggest', '')).lower(); s = 'all' if s.startswith('use all') else 'parts' if s.startswith('use parts') else 'out' if s.startswith('leave') else ''
    out[a] = dict(title=d.get('title', a), what=str(r.get('what_it_is', '')), best=L(r.get('best_things')), weak=L(r.get('weak_points')), suggest=s, why=str(r.get('why', '')), decided=D.get(a, {}).get('use', ''), on=D.get(a, {}).get('on', ''))
json.dump(out, open(sys.argv[3], 'w'), ensure_ascii=False); print('book reviews', len(out), 'decided', sum(1 for x in out.values() if x['decided']))
