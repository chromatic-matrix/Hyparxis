#!/usr/bin/env python3
"""Al-Kattani's practice for each lunar mansion from the owner's copy of Manba' Usul al-Hikma (ARCHIVE-UPLD-2026D-07, pp. 658-671), as its record holds it:
the verse, the Names and their counts, and the aim. The book gives 26 mansions (the 2nd and the 28th are absent, and the first is printed under another
mansion's name); the rows stand in the book's order, so row 1 is the first mansion and the rest are the 3rd to the 27th. An entry the record marks harmful
keeps the mark. Usage: gen_mansion_dhikr.py <records dir> <out.json>"""
import json, sys
d = json.load(open(sys.argv[1] + '/ARCHIVE-UPLD-2026D-07.json'))
rows = [x for x in d['correspondences'] if str(x.get('key', '')).startswith('verse / dhikr')]
assert len(rows) == 26, len(rows)
out = []
for i, x in enumerate(rows):
    v = [p.strip() for p in x['value'].split(' | ')]; assert len(v) == 3, x
    assert (i == 0) or ('al-Thurayy' in rows[1]['entity'] and 'Mu' in rows[25]['entity'])
    out.append({'mansion': 1 if i == 0 else i + 2, 'name': x['entity'].replace('Moon in ', ''), 'verse': '' if v[0] in ('-', '(a) none') else v[0], 'names': v[1], 'aim': v[2], 'flag': 'harmful' in x['value'], 'page': str(x.get('page', ''))})
json.dump({'book': "Manbaʿ Uṣūl al-Ḥikma (al-Būnī, attributed)", 'rows': out}, open(sys.argv[2], 'w'), ensure_ascii=False)
print(len(out), 'mansions;', sum(r['flag'] for r in out), 'marked')
