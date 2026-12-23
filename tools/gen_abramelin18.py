"""The 18-month operation (The Book of Abramelin, ed. Dehn, tr. Guth, Ibis 2006; record ARCHIVE-BOOK-HGA-0004) -> abramelin18.json: the rites of the operation
in the record's own words, and its differences from Mathers. usage: gen_abramelin18.py RECORD.json OUT.json"""
import json, re, sys
d = json.load(open(sys.argv[1])); L = lambda s: s if isinstance(s, str) else s.get('text') or s.get('step') or json.dumps(s, ensure_ascii=False)
W = [('h1', r'^Half-year 1'), ('h1', r'^Permitted and forbidden'), ('h2', r'^Half-year 2'), ('h3', r'^Half-year 3'), ('h3', r'^Consecration of operator'), ('angel', r'^Invocation days 1-3'), ('spirits', r'^Spirit day'), ('spirits', r'^Retiring the spirits'), ('spirits', r'^Answering the spirits'), ('spirits', r'^Discipline'),
     ('praise', r'^Eight days'), ('after', r'^Rules of chapter twenty'), ('prepare', r'^Preparation of'), ('prepare', r'^Holy oil'), ('prepare', r'^Incense \(Dehn')]
out = []
for r in d['rituals']:
    k = next((k for k, x in W if re.search(x, r['name'])), None)
    if k: out.append(dict(part=k, name=r['name'], page=str(r.get('page') or r.get('pages')), why=str(r.get('why') or '').replace('not stated', '').strip(' .;') and str(r['why']), steps=[L(s) for s in r['steps']]))
cmp_ = [dict(topic=x['topic'], dehn=x['dehn'], dp=str(x.get('dehn_page', '')), mathers=x['mathers'], mp=str(x.get('mathers_page', ''))) for x in d['disagreements'] if x.get('dehn') and x.get('mathers') and not x['topic'].startswith('Servant spirit list')]
ws = {x['id']: x for x in d.get('word_squares', [])}; FL = {9, 13, 20, 22, 23}; LOVE = re.compile(r'\blove|wom[ae]n|wife|daughter|widow|maid|girl|married|king|prince', re.I); squares = []
def g(rows): return [''.join(r) if isinstance(r, list) else r for r in rows]
for q in d.get('square_comparison', []):
    x = ws[q['id']]; assert all(len(c) <= 1 for r in x['cells'] for c in r), x['id']
    m = q.get('mathers') or {}; l = q.get('leitch') or {}
    squares.append(dict(id=x['id'], ch=x['chapter'], title=x['chapter_title'], purpose=x['purpose'], page=str(x['page']), rows=g(x['rows']), flag=bool(re.search(r'baneful|coerc', json.dumps(x), re.I)) or x['chapter'] in FL or (x['chapter'] == 19 and bool(LOVE.search(x['purpose']))), m=g(m.get('rows') or []), mp=str(m.get('page') or ''), l=g(l.get('rows') or [])))
json.dump(dict(squares=squares, rites=out, compare=cmp_, questions=[str(q) for q in d['open_questions']][:9]), open(sys.argv[2], 'w'), ensure_ascii=False)
print(len(squares), 'squares', sum(q['flag'] for q in squares), 'flagged', sum(bool(q['m']) for q in squares), 'with Mathers');
print('abramelin18', len(out), 'rites', len(cmp_), 'differences', {k: sum(o['part'] == k for o in out) for k, _ in W})
