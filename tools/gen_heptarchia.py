#!/usr/bin/env python3
"""Dee's Heptarchia Mystica: the King and Prince of each day, their offices, forms and the table of the 42 ministers.
Source: record ARCHIVE-BOOK-ENO-0006 (Compendium Heptarchiae Mysticae, English version; Dee's words public domain; the
reader's summaries of offices and forms are paraphrase with Dee's own short phrases). Usage: python3 -I tools/gen_heptarchia.py <record> <out.json>...
"""
import json, sys, re
rec, outs = json.load(open(sys.argv[1], encoding='utf-8')), sys.argv[2:]
assert rec['archive_id'] == 'ARCHIVE-BOOK-ENO-0006'
DAYS = [('Sunday', 'Sun'), ('Monday', 'Moon'), ('Tuesday', 'Mars'), ('Wednesday', 'Mercury'), ('Thursday', 'Jupiter'), ('Friday', 'Venus'), ('Saturday', 'Saturn')]
clean = lambda s: re.sub(r'\s+', ' ', str(s or '')).strip()
C = rec['correspondences']
def get(entity, key):
    for x in C:
        if x['entity'].lower().replace('v', 'u') == entity.lower().replace('v', 'u') and x['key'] == key: return clean(x['value']), clean(x['page'])      # Dee writes v for u
    return None, None
def lead(name): return re.match(r'[A-Za-z]+', name).group(0).capitalize()
rites = {r['name'].split(':')[0].strip(): r['name'] for r in rec['rituals'] if r['name'].split(':')[0].strip() in [d for d, _ in DAYS]}
days = []
for d, planet in DAYS:
    king, kp = get(d, 'king'); prince, pp = get(d, 'prince'); table, tp = get(d, 'table of 42 letters (rows)')
    assert king and prince and table, d
    rows, _, shown = table.partition(' — ')
    rows = [r.strip().upper() for r in rows.split('/')]; assert len(rows) == 6 and all(len(r) == 7 for r in rows), (d, rows)
    K, P = lead(king), lead(prince)
    ko, kop = get(K, 'office'); po, pop = get(P, 'office'); kf, kfp = get(K, 'form of appearance'); pf, pfp = get(P, 'form of appearance')
    days.append({'day': d, 'planet': planet, 'king': king, 'prince': prince, 'page': kp,
                 'king_office': ko, 'king_office_page': kop, 'prince_office': po, 'prince_office_page': pop,
                 'king_form': kf, 'king_form_page': kfp, 'prince_form': pf, 'prince_form_page': pfp,
                 'ministers': rows, 'shown': clean(shown), 'ministers_page': tp, 'invitation': rites.get(d)})
assert len(rites) == 7, sorted(rites)
span, _ = get('42 Ministers', 'span of rule'); whole, _ = get('King and Prince', 'span of rule')
carmara, cp = get('Carmara', 'days supplied')
out = {'version': 1, 'source': {'archive_id': rec['archive_id'], 'title': clean(rec['title']), 'author': clean(rec.get('author'))[:120]},
       'span_king_prince': whole, 'span_ministers': span, 'carmara_note': carmara, 'carmara_page': cp,
       'disagreements': [clean(x.get('topic')) + ': ' + clean(x.get('detail')) + ' (p. ' + clean(x.get('page')) + ')' for x in rec['disagreements'] if x.get('topic') in
                         ('Which Prince serves which King', 'Carmara / Baligon / Marmara', 'Bagenol / Hagonel', 'Monday', 'Spellings')], 'days': days}
for o in outs: json.dump(out, open(o, 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
print('heptarchia:', len(days), 'days;', sum(1 for d in days if d['king_office']), 'king offices;', sum(1 for d in days if d['prince_office']), 'prince offices')
