#!/usr/bin/env python3
"""Hekate epithet nights (Grayle, The Hekataeon, Book II) from record CHA-0006: names and short glosses only (in copyright)."""
import json
r = json.load(open('/home/claude/archive/mining/records/agent/ARCHIVE-BOOK-CHA-0006.json'))
seen, out = set(), []
for e in sorted((e for e in r['epithets'] if isinstance(e.get('day'), int)), key=lambda e: e['day']):
    if e['day'] in seen: continue
    seen.add(e['day']); out.append({'night': e['day'], 'name': e['name'], 'meaning': (e.get('meaning') or '')[:40]})
doc = {'source': 'Grayle, The Hekataeon (2019), Book II; names and short glosses only', 'epithets': out}
for p in ('core/build-assets/hekate_epithets.json', 'magus/src/main/assets/hekate_epithets.json'):
    json.dump(doc, open(p, 'w'), ensure_ascii=False, indent=0)
print('hekate epithets', len(out))
