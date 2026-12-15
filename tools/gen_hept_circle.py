#!/usr/bin/env python3
"""Tables for the Heptameron circle, from Barrett's The Magus, Book II (London 1801; public domain; record ARCHIVE-BOOK-CHA-0014):
the magical names of the hours (p.103), the four seasons with their angels, head of the sign, names of earth, sun and moon (p.104),
the considerations of the seven days (pp.110-118) and the angels of the hours (Trithemius table, pp.127-128).
Usage: python3 -I tools/gen_hept_circle.py <record.json> <out.json> [<out2.json> ...]"""
import json, sys, re
rec, outs = json.load(open(sys.argv[1], encoding='utf-8')), sys.argv[2:]
assert rec['archive_id'] == 'ARCHIVE-BOOK-CHA-0014' and rec.get('public_domain') is True
T = {t['name']: t for t in rec['tables']}
def tab(prefix): return next(t for k, t in T.items() if k.startswith(prefix))
hours = tab('A Table shewing the Magical Names of the')['rows']
seasons = tab('Names of the four seasons')['rows']
days = tab('Considerations of the seven days')['rows']
angels = tab('Table of the names of Spirits and Planets')['rows']
WEEK = ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday']
assert [h['hour'] for h in hours] == list(range(1, 13)) and [s['season'] for s in seasons] == ['Spring', 'Summer', 'Autumn', 'Winter']
assert [d['day'] for d in days] == WEEK and [a['day'] for a in angels] == WEEK
split = lambda s: [x.strip() for x in re.split(r',| vel ', s) if x.strip()]
# the hour angels must follow the Chaldean order of their planets from the day's own angel (a structural check of the table as read)
PLANET_ANGEL = {'Saturn': 'Cassiel', 'Jupiter': 'Sachiel', 'Mars': 'Samael', 'Sun': 'Michael', 'Venus': 'Anael', 'Mercury': 'Raphael', 'Moon': 'Gabriel'}
CH = ['Saturn', 'Jupiter', 'Mars', 'Sun', 'Venus', 'Mercury', 'Moon']
for a, d in zip(angels, days):
    seq = [PLANET_ANGEL[CH[(CH.index(d['planet']) + i) % 7]] for i in range(24)]
    assert a['day_hours_1_to_12'] + a['night_hours_1_to_12'] == seq, a['day']
ex = next(x for x in rec['computable_rules'] if x['name'].startswith('Inscriptions of the Heptameron circle'))
out = {'version': 1, 'source': {'archive_id': rec['archive_id'], 'title': 'Francis Barrett, The Magus, Book II (London 1801)', 'public_domain': True},
       'hour_names': [{'hour': h['hour'], 'day': h['day'], 'night': h['night']} for h in hours], 'hour_names_page': '103',
       'seasons': [{'season': s['season'], 'name': s['name_of_season'], 'angels': split(s['angels']), 'head_of_sign': s['head_of_the_sign'], 'earth': s['name_of_the_earth'],
                    'sun': s['name_of_the_sun'], 'moon': s['name_of_the_moon']} for s in seasons], 'seasons_page': '104',
       'days': [{'day': d['day'], 'planet': d['planet'], 'angels': split(d['angels_of_the_day']), 'king': d['king_of_the_air'], 'ministers': split(d['ministers']),
                 'wind': d['wind'], 'perfume': d['perfume']} for d in days], 'days_page': '110-118',
       'hour_angels': {a['day']: a['day_hours_1_to_12'] + a['night_hours_1_to_12'] for a in angels}, 'hour_angels_page': '127-128',
       'book_example': ex['example'], 'rule_page': ex['page']}
for o in outs: json.dump(out, open(o, 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
print('heptameron circle tables: 12 hour names, 4 seasons, 7 days, 168 hour angels (Chaldean order verified) ->', len(outs), 'files')
