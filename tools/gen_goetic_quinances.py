#!/usr/bin/env python3
"""Goetic spirits by quinance, day and night by decan, as Qliphotic Astrology (Duvendack, 2nd ed. 2020; ARCHIVE-BOOK-AST-0014, pdf 94-96)
prints them from 0 Aries. Names and numbers only. Usage: python3 -I tools/gen_goetic_quinances.py <record> <out.json>"""
import json, sys, re
rec = json.load(open(sys.argv[1], encoding='utf-8')); assert rec['archive_id'] == 'ARCHIVE-BOOK-AST-0014'
names = {}; seq = []
for x in rec['correspondences']:
    if x['entity'].startswith('Goetic quinances'):
        for m in re.finditer(r"(\d+)-(\d+) '?([A-Za-z\-]+)'? \((\d+)(?:, i\.e\. ([A-Za-z\-]+))?\) (Day|Night)", x['value']):
            n = int(m.group(4)); names[n] = m.group(5) or m.group(3); seq.append(n)
assert len(seq) == 72 and sorted(names) == list(range(1, 73)), (len(seq), len(names))
expect = [k // 2 + 1 if k % 2 == 0 else k // 2 + 37 for k in range(72)]
assert seq == expect, 'the printed table does not follow day n / night n+36 by decan'
json.dump({'source': 'Duvendack, Qliphotic Astrology (2020), pdf 94-96 (printed from 0 Aries)', 'names': [names[i] for i in range(1, 73)]}, open(sys.argv[2], 'w', encoding='utf-8'), ensure_ascii=False)
print('goetic quinances: 72 names; table follows day n / night n+36 per decan from 0 Aries')
