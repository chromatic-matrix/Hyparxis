#!/usr/bin/env python3
"""Telesmatic letter attributes (Mathers, as Zalewski prints them: Talismans & Evocations of the GD, pp. 220-221; record SOL-0060)
and the King-scale colour of each letter's path (Liber 777 column XV, from core.sqlite). Usage: gen_telesmatic.py <record> <core.sqlite> <out.json>..."""
import json, sys, sqlite3
rec = json.load(open(sys.argv[1], encoding='utf-8')); assert rec['archive_id'] == 'ARCHIVE-BOOK-SOL-0060'
db = sqlite3.connect(sys.argv[2]); outs = sys.argv[3:]
APP = ['Aleph', 'Beth', 'Gimel', 'Daleth', 'Heh', 'Vav', 'Zayin', 'Cheth', 'Teth', 'Yod', 'Kaph', 'Lamed', 'Mem', 'Nun', 'Samekh', 'Ayin', 'Peh', 'Tzaddi', 'Qoph', 'Resh', 'Shin', 'Tav']
ALIAS = {'Vau': 'Vav', 'Tau': 'Tav'}
t = next(t for t in rec['tables'] if t['name'].startswith('Telesmatic letter attributes'))
attr = {ALIAS.get(r[0], r[0]): r[1] for r in t['rows']}
assert set(attr) <= set(APP) and len(attr) == 21, sorted(set(APP) - set(attr))
king = {}
for i, name in enumerate(APP):
    v = db.execute("select value from t777 where col='XV' and rowkey=?", (str(11 + i),)).fetchone(); assert v, name; king[name] = v[0]
out = {'source': 'Mathers via Zalewski, Talismans & Evocations of the Golden Dawn (2002) pp. 212-221; colours Liber 777 col. XV',
       'letters': [{'name': n, 'attribute': attr.get(n), 'king_colour': king[n]} for n in APP],
       'missing': [n for n in APP if n not in attr]}
for o in outs: json.dump(out, open(o, 'w', encoding='utf-8'), ensure_ascii=False)
print('telesmatic: 21 of 22 letters have attributes; missing', out['missing'])
