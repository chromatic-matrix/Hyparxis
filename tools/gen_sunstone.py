"""The Aztec Calendar Stone's twenty day signs, the world ages in their rival versions and the five directions, from Alexander, Mythology of All Races XI
(record M24MYT-311; key pdf 176, ages pdf 161-169 and 261-267, directions pdf 95-96). English names only where that book prints them.
Also Raman's day-election tables (record M24AST-278, pdf 126-127). Usage: gen_sunstone.py <records dir> <out sunstone json> <out vedic json>"""
import json, sys, re
rec, out, out2 = sys.argv[1:4]
def tabs(book): return json.load(open(f'{rec}/ARCHIVE-BOOK-{book}.json'))['tables']
def tab(ts, start): return next(t for t in ts if str(t.get('name') or t.get('title')).startswith(start))
A = tabs('M24MYT-311'); s = tab(A, 'Aztec twenty day signs'); w = tab(A, 'World ages'); d = tab(A, 'Directions')
signs = [{'n': r[0], 'name': r[1].title(), 'english': '' if r[2].startswith('not given') else r[2]} for r in s['rows']]; assert len(signs) == 20
json.dump({'book': 'Hartley Burr Alexander, The Mythology of All Races XI: Latin-American (1920)', 'signs': signs, 'signs_note': str(s.get('note') or ''), 'signs_page': str(s.get('page')),
    'ages': [{'source': r[0], 'tale': r[1], 'page': str(r[2])} for r in w['rows']], 'directions': [{'quarter': r[0], 'colour': r[1], 'symbol': r[2], 'gods': r[3]} for r in d['rows']], 'directions_page': str(d.get('page')), 'directions_note': str(d.get('note') or '')},
    open(out, 'w'), ensure_ascii=False, separators=(',', ':'))
R = tabs('M24AST-278'); t = tab(R, 'Tarabala'); p = tab(R, 'Panchaka'); k = tab(R, 'Rahu Kala')
pan = {}
for r in p['rows']:
    for n in re.findall(r'\d+', str(r[0])): pan[n] = {'name': r[1], 'reading': r[2]}
assert len(pan) == 9 and len(t['rows']) == 9 and len(k['rows']) == 7
json.dump({'book': 'B. V. Raman, Hindu Predictive Astrology', 'tara': {str(r[0]): {'name': r[1], 'result': r[2]} for r in t['rows']}, 'panchaka': pan, 'rahu': {r[0]: [r[1], r[2]] for r in k['rows']}}, open(out2, 'w'), ensure_ascii=False, separators=(',', ':'))
print(len(signs), 'signs', len(w['rows']), 'versions of the ages', len(d['rows']), 'directions;', len(pan), 'panchaka', len(k['rows']), 'rahu kala')
