"""Thorsson, The Nine Doors of Midgard (NOR-0026, paraphrased record) -> magus/src/main/assets/ninedoors.json, in the
same shape as cicero.json so Magus's grade tracker can run it. Each door: its lesson (steps) plus the rites and practices
whose pages fall inside the door's pages. Durations as printed (days); Door IX has no limit (p.205; p.125 says 72: kept as note)."""
import json, re, sys
R = json.load(open('/home/claude/archive/mining/records/agent/ARCHIVE-BOOK-NOR-0026.json'))
DAYS = [108, 108, 240, 240, 72, 72, 72, 72, None]
def first_page(p):
    m = re.search(r'\d+', str(p or '')); return int(m.group()) if m else None
lessons = sorted([r for r in R['rituals'] if r['name'].startswith('Nine Doors lesson')], key=lambda r: int(re.search(r'lesson (\d+)', r['name']).group(1)))
assert len(lessons) == 9, len(lessons)
spans = []
for r in lessons:
    a, b = (re.findall(r'\d+', r['pages']) + ['0', '0'])[:2]; spans.append((int(a), int(b or a)))
others = [r for r in R['rituals'] if not r['name'].startswith('Nine Doors lesson')] + R.get('practices', [])
grades = []
for i, r in enumerate(lessons):
    lo, hi = spans[i]
    items = [{'name': r['name'].split(': ', 1)[-1], 'kind': 'lesson', 'pages': r['pages'], 'timing': r.get('timing', ''), 'steps': r.get('steps', [])}]
    for o in others:
        p = first_page(o.get('pages') or o.get('page'))
        if p and lo <= p <= hi:
            items.append({'name': o['name'], 'kind': 'rite' if 'steps' in o and o in R['rituals'] else 'practice', 'pages': str(o.get('pages') or o.get('page')),
                          'timing': o.get('timing', ''), 'steps': o.get('steps', [])})
    grades.append({'id': f'Door {i+1}', 'title': r['name'].split(': ', 1)[-1], 'days': DAYS[i], 'duration': (f'{DAYS[i]} days' if DAYS[i] else 'no time limit'),
                   'duration_page': r['pages'], 'months': None, 'items': items,
                   'facts': [{'key': 'purpose', 'value': r.get('purpose', ''), 'page': r['pages']}]})
out = {'source': 'Edred Thorsson, The Nine Doors of Midgard (5th ed. 2016), paraphrased; Thorsson\'s own Rune-Gild curriculum',
       'note': 'Door I length is implied by its schedule (9 days x 12 runes; p.52). Door IX: p.205 says no limit, p.125 says 72 days. Fellow eligibility differs between p.26 and p.212.',
       'grades': grades, 'safety': [s.get('text', s) if isinstance(s, dict) else s for s in R.get('safety', [])]}
json.dump(out, open(sys.argv[1], 'w'), ensure_ascii=False, indent=1)
print('doors', len(grades), 'items', sum(len(g['items']) for g in grades))
