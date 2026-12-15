#!/usr/bin/env python3
"""The Cube of Space (Townley 1993; record CHA-0012, paraphrased): each Hebrew letter's position, attribution and Tarot key.
Usage: gen_cube.py <record> <out.json>..."""
import json, sys, re
rec = json.load(open(sys.argv[1], encoding='utf-8')); assert rec['archive_id'] == 'ARCHIVE-BOOK-CHA-0012'
APP = {'Sheen': 'Shin', 'Zain': 'Zayin', 'Vav': 'Vav', 'Tav': 'Tav'}
t = rec['tables'][0]; assert t['name'].startswith('Letter-to-Cube')
keys = {row[1]: row[0] for row in next(x for x in rec['tables'] if x['name'].startswith('Major Arcana'))['rows']}
DIRS = ['above', 'below', 'east', 'west', 'south', 'north']
out = []
for row in t['rows']:
    name = APP.get(row[0], row[0]); pos = row[4]; kind = row[5]
    dirs = [d for d in DIRS if re.search(r'\b' + d + r'\b', pos.split('(')[0])]
    if kind.startswith('edge'): assert len(dirs) == 2, (name, pos)
    out.append({'letter': name, 'class': row[2], 'attribution': row[3], 'position': pos, 'kind': kind.split(' (')[0], 'dirs': dirs, 'tarot': keys.get(row[0], '')})
assert len(out) == 22
for o in sys.argv[2:]: json.dump({'source': 'Kevin Townley, The Cube of Space (1993), pp. 29-35, 98-100', 'letters': out}, open(o, 'w', encoding='utf-8'), ensure_ascii=False)
print('cube: 22 letters;', sum(1 for x in out if x['kind'] == 'edge'), 'edges')
