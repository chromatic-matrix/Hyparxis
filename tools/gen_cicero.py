"""Generate Magus's Golden Dawn self-initiation curriculum from the mined Cicero record (GDQ-0354; in copyright: the record is paraphrase).
Items are placed in a grade by the book's page order (the book runs grade by grade). Deterministic."""
import json, re, sys
d = json.load(open('/home/claude/archive/mining/records/agent/ARCHIVE-BOOK-GDQ-0354.json'))
GRADES = [('Probationer', 'Probationer', 1, 84), ('Neophyte 0=0', 'Neophyte', 85, 192), ('Zelator 1=10', 'Zelator', 193, 369),
          ('Theoricus 2=9', 'Theoricus', 370, 510), ('Practicus 3=8', 'Practicus', 511, 714), ('Philosophus 4=7', 'Philosophus', 715, 902),
          ('Portal', 'Portal', 903, 1100)]
NUM = {'one': 1, 'two': 2, 'three': 3, 'four': 4, 'five': 5, 'six': 6, 'seven': 7, 'eight': 8, 'nine': 9, 'ten': 10, 'twelve': 12}
first = lambda p: int(m.group()) if (m := re.search(r'\d+', str(p))) else -1
def grade_of(page):
    for g, _, a, b in GRADES:
        if a <= page <= b: return g
out = {'source': d.get('title', ''), 'archive_id': d['archive_id'], 'note': 'Paraphrased from the book (in copyright); pages are PDF pages of your copy.', 'grades': []}
for g, short, a, b in GRADES:
    cs = [c for c in d['correspondences'] if c.get('entity') == g]
    dur = next((c for c in cs if c.get('key') == 'duration'), None)
    months = None
    if dur:
        w = re.search(r'(\d+|' + '|'.join(NUM) + r')\b', dur['value'].lower()); months = (int(w.group(1)) if w.group(1).isdigit() else NUM[w.group(1)]) if w else None
    items = [{'kind': 'ritual', 'name': r['name'], 'pages': r.get('pages', ''), 'timing': r.get('timing', ''), 'steps': r.get('steps', [])}
             for r in d['rituals'] if grade_of(first(r.get('pages'))) == g]
    items += [{'kind': 'practice', 'name': p['name'], 'pages': p.get('page', ''), 'timing': p.get('duration', '') or p.get('frequency', ''), 'steps': p.get('steps', [])}
              for p in d['practices'] if grade_of(first(p.get('page'))) == g]
    out['grades'].append({'id': short, 'title': g, 'months': months, 'duration': dur['value'] if dur else '', 'duration_page': dur.get('page', '') if dur else '',
                          'facts': [{'key': c['key'], 'value': c['value'], 'page': c.get('page', '')} for c in cs if c.get('key') != 'duration'], 'items': items})
out['all_grades'] = [{'key': c['key'], 'value': c['value'], 'page': c.get('page', '')} for c in d['correspondences'] if c.get('entity') == 'All grades']
out['safety'] = [s if isinstance(s, str) else json.dumps(s) for s in d.get('safety', [])]
assert all(g['items'] for g in out['grades']), [g['id'] for g in out['grades'] if not g['items']]
json.dump(out, open(sys.argv[1], 'w'), ensure_ascii=False, indent=0)
print('cicero.json:', [(g['id'], g['months'], len(g['items'])) for g in out['grades']])
