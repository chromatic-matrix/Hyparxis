#!/usr/bin/env python3
"""al-Buni's number squares from 'al-Asrar al-Rabbaniyyah: The Divine Secrets' (ARCHIVE-UPLD-2026D-18, the owner's copy, in copyright).

Only squares whose every cell the reader could read are taken, and each one is re-added here: rows, columns and both diagonals.
A square that does not add up is kept and marked, never corrected. Purposes are the reader's paraphrase of the book's historical claims.
Usage: python3 -I tools/gen_buni_squares.py <record.json> <out.json> [<out2.json> ...]
"""
import json, sys, re
rec, outs = json.load(open(sys.argv[1], encoding='utf-8')), sys.argv[2:]
assert rec['archive_id'] == 'ARCHIVE-UPLD-2026D-18'
def clean(s): return re.sub(r'\s+', ' ', str(s or '')).strip()
out = []
for s in rec['squares']:
    c = s.get('cells')
    if not c or not all(isinstance(x, int) for row in c for x in row): continue          # lettered squares and squares with unread cells stay in the record
    n = len(c); assert all(len(r) == n for r in c) and n == s['order'], s['name']
    sums = [sum(r) for r in c] + [sum(c[i][j] for i in range(n)) for j in range(n)] + [sum(c[i][i] for i in range(n)), sum(c[i][n - 1 - i] for i in range(n))]
    flat = sorted(x for r in c for x in r)
    out.append({'name': clean(s['name']), 'order': n, 'cells': c, 'constant': sums[0] if len(set(sums)) == 1 else None, 'magic': len(set(sums)) == 1,
                'normal': flat == list(range(1, n * n + 1)), 'lowest': flat[0], 'highest': flat[-1], 'printed_sum': clean(s.get('sum')),
                'purpose': clean(s.get('purpose')), 'timing': clean(s.get('timing')), 'page': clean(s.get('page')), 'read_from': clean(s.get('read_from')), 'note': clean(s.get('note'))[:420]})
# compare each with the traditional planetary square of the same order (table kamea in core.sqlite, from Agrippa via the tables book) in all 8 orientations
import sqlite3, os
KDB = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'core', 'build-assets', 'core.sqlite')
trad = {}
if os.path.exists(KDB):
    for planet, rows, page in sqlite3.connect(KDB).execute('select planet, rows, page from kamea'):
        g = [[int(x) for x in r.split()] for r in rows.split('/')]; trad[len(g)] = (planet, g)
def orientations(g):
    n = len(g); rot = lambda m: [[m[n - 1 - j][i] for j in range(n)] for i in range(n)]; flip = lambda m: [r[::-1] for r in m]
    names = ['as printed', 'quarter turn', 'half turn', 'three-quarter turn', 'mirrored', 'mirrored, quarter turn', 'mirrored, half turn', 'mirrored, three-quarter turn']
    res = []; m = g
    for k in range(4): res.append(m); m = rot(m)
    m = flip(g)
    for k in range(4): res.append(m); m = rot(m)
    return list(zip(names, res))
for s in out:
    t = trad.get(s['order'])
    if not t: s['traditional'] = 'No traditional planetary square of this order is in the tables to compare with.'; continue
    hit = next((nm for nm, m in orientations(t[1]) if m == s['cells']), None)
    s['traditional'] = ('The same arrangement as the traditional square of %s (%s).' % (t[0], 'as it stands' if hit == 'as printed' else 'the traditional square given a ' + hit)) if hit \
        else 'A different arrangement from the traditional square of %s in every one of the eight orientations.' % t[0]
assert len(out) >= 9, len(out)
doc = {'version': 1, 'source': {'archive_id': rec['archive_id'], 'title': clean(rec['title']), 'author': clean(rec.get('author'))}, 'squares': out,
       'counts': {'squares': len(out), 'magic': sum(s['magic'] for s in out), 'normal': sum(s['normal'] for s in out)}}
for o in outs: json.dump(doc, open(o, 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
print('buni squares:', doc['counts']); [print('  ', s['order'], s['constant'], s['traditional']) for s in out]
