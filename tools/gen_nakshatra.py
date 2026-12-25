"""The 27 nakshatras, the Krishnamurti ayanamsa by year and the 1997 values of four ayanamsas, from Dreyer, Vedic Astrology (record M24AST-244; tables 9.1 pdf 244, 2.1 pdf 60, and pdf 59-61).
Deities and symbols are added from Behari (M24AST-251) when that record is present. Usage: gen_nakshatra.py <records dir> <out json>"""
import json, sys
rec, out = sys.argv[1:3]; d = json.load(open(f'{rec}/ARCHIVE-BOOK-M24AST-244.json'))
def tab(start): return next(t for t in d['tables'] if str(t.get('name') or t.get('title')).startswith(start))
n = [{'n': r[0], 'name': r[1], 'from': r[2], 'to': r[3], 'lord': r[4], 'years': r[5], 'start': r[6]} for r in tab('Table 9.1')['rows']]
assert len(n) == 27 and all(x['start'] == i * 800 for i, x in enumerate(n)) and sum(x['years'] for x in n[:9]) == 120
def dm(s): a, b = s.replace(':', ' ').split()[:2]; return int(a) * 60 + int(b)
ay = {str(r[0]): dm(r[1]) for r in tab('Table 2.1')['rows']}
sy = [{'name': r[0], 'min1997': dm(r[1]), 'note': r[2]} for r in tab('Ayanamsa systems compared')['rows']]
assert ay['1953'] == 23 * 60 + 6 and ay['1960'] == 23 * 60 + 12
# deities, symbols, aims and the two sides, from Behari, Introduction to Hindu Esoteric Astrology (record M24AST-251; pdf 265, 271-276). Caste labels are shown as that book's traditional classification (owner, 25 Dec 2026: "Yes they can show them").
import os
bp = f'{rec}/ARCHIVE-BOOK-M24AST-251.json'
if os.path.exists(bp):
    bt = next(t for t in json.load(open(bp))['tables'] if str(t.get('name') or t.get('title')).startswith('Nakshatras keyed 1-27'))
    for r in bt['rows']:
        x = n[int(r[0]) - 1]; x.update({'b_name': r[2], 'deity': r[3], 'symbol': r[4], 'aim': r[7], 'impulse': r[8], 'evolving': r[9], 'material': r[10], 'animal': r[13], 'sex': r[11], 'caste': r[12], 'temper': r[14], 'kind': r[15], 'direction': r[16]})
    print('with Behari:', sum(1 for x in n if x.get('deity')), 'deities')
json.dump({'book': 'Ronnie Gale Dreyer, Vedic Astrology', 'nakshatras': n, 'ayanamsa': ay, 'systems': sy, 'second': 'Bepin and Madhuri Behari, Introduction to Hindu Esoteric Astrology, pdf 265 and 271-276'}, open(out, 'w'), ensure_ascii=False, separators=(',', ':'))
print(len(n), 'nakshatras', len(ay), 'years', min(ay), max(ay), [(s['name'], s['min1997']) for s in sy])
