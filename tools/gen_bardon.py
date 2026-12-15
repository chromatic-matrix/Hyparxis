"""Generate Magus's Bardon trainer asset from the mined record BAR-0004 (Initiation into Hermetics; in copyright: the record is paraphrase). Deterministic."""
import json, re, sys
d = json.load(open('/home/claude/archive/mining/records/agent/ARCHIVE-BOOK-BAR-0004.json'))
ROMAN = ['I', 'II', 'III', 'IV', 'V', 'VI', 'VII', 'VIII', 'IX', 'X']
steps = {r: [] for r in ROMAN}
for p in d['practices']:
    m = re.match(r'Step ([IVX]+)\b\s*(mental|psychic|physical|appendix)?:?\s*(.*)', p['name'])
    if not m or m.group(1) not in steps: continue
    steps[m.group(1)].append({'id': f"{m.group(1)}-{len(steps[m.group(1)]) + 1}", 'part': m.group(2) or 'general', 'name': m.group(3).strip() or p['name'],
                              'page': p.get('page', ''), 'duration': p.get('duration', ''), 'steps': p.get('steps', [])})
out = {'source': d.get('title', ''), 'archive_id': d['archive_id'],
       'note': 'Paraphrased from the book (in copyright). Steps VI-X were mined at lower detail; read the book for those.',
       'steps': [{'step': r, 'exercises': steps[r]} for r in ROMAN],
       'safety': [s if isinstance(s, str) else json.dumps(s) for s in d.get('safety', [])],
       'rule': "Never move on before the previous exercise is mastered; train mind, soul and body together (pp. 27-28, 34, 52, 69)."}
assert all(s['exercises'] for s in out['steps']), [s['step'] for s in out['steps'] if not s['exercises']]
json.dump(out, open(sys.argv[1], 'w'), ensure_ascii=False, indent=0)
print('bardon.json:', [(s['step'], len(s['exercises'])) for s in out['steps']])
