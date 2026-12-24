#!/usr/bin/env python3
"""Three tables the books give for the days and hours, checked against the printed pages as the reading records hold them:
 1. The Key of Solomon, Book One, Tables 1 and 2 (p. 10-11): the 24 hours from midnight, their names, planets and angels. The rule is tested on every printed row;
    rows 5 and 12 of Table 2 are misprinted in the copy and, by the owner's choice (23 Dec 2026), shown corrected, with what the copy prints kept beside them.
 2. Shams al-Ma'arif, ch. 13 (pp. 285-292): the seven letters of the days with their Names and 7x7 lettered squares. The rule is tested on the three squares the copy prints whole.
 3. Shams al-Ma'arif, ch. 34 (pp. 1037-1039): casting a number for sign, day, mansion, element and incense.
Usage: gen_day_tables.py <records dir> <out.json>"""
import json, sys, re
rec, out = sys.argv[1], sys.argv[2]
ORDER = ['Saturn', 'Jupiter', 'Mars', 'Sun', 'Venus', 'Mercury', 'Moon']; DAYS = ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday']
RULER = {'Sunday': 'Sun', 'Monday': 'Moon', 'Tuesday': 'Mars', 'Wednesday': 'Mercury', 'Thursday': 'Jupiter', 'Friday': 'Venus', 'Saturday': 'Saturn'}
ANGEL = {'Saturn': 'Cassiel', 'Jupiter': 'Sachiel', 'Mars': 'Zamael', 'Sun': 'Michael', 'Venus': 'Anael', 'Mercury': 'Raphael', 'Moon': 'Gabriel'}
ABBR = {'Sat': 'Saturn', 'Jup': 'Jupiter', 'Ma': 'Mars', 'Mar': 'Mars', 'Mars': 'Mars', 'Sun': 'Sun', 'Ven': 'Venus', 'Mer': 'Mercury', 'Merc': 'Mercury', 'Moon': 'Moon'}
def planet(day, h): return ORDER[(ORDER.index(RULER[day]) + h - 6) % 7]
k = json.load(open(f'{rec}/ARCHIVE-BOOK-SOL-0032.json')); names, printed, bad1 = {}, {}, []
for c in k['correspondences']:
    m = re.match(r'Table 1 row (\d+):', c['entity'])
    if m:
        h = int(m.group(1))
        for part in c['value'].split(';'):
            d, v = part.strip().split('='); p = ABBR[v.strip().rstrip('.')]
            if planet(d, h) != p: bad1.append((h, d, p))
    m = re.match(r'Table 2 hour (\d+) after midnight', c['entity'])
    if m:
        h = int(m.group(1)); nm, rest = c['value'].split('|'); names[h] = re.sub(r'^\d+\.\s*', '', nm).strip().rstrip('.'); printed[h] = {d.strip(): a.strip().rstrip('.') for d, a in (x.split('=') for x in rest.split(';'))}
assert not bad1, bad1; assert sorted(names) == list(range(1, 25)), sorted(names)
wrong = sorted({h for h in printed for d in DAYS if printed[h][d] != ANGEL[planet(d, h)]}); assert wrong == [5, 12], wrong   # every other printed row follows the rule
key = {'source': 'The Key of Solomon the King, Book One (Mathers 1889), Tables 1 and 2, pp. 10-11', 'order': ORDER, 'ruler': RULER, 'angel': ANGEL, 'names': [names[h] for h in range(1, 25)],
       'corrected': {str(h): printed[h] for h in wrong}, 'note': 'Rows 5 and 12 of the table of angels are misprinted in your copy: they repeat rows 1 and 8. They are shown corrected by the rule every other row follows, as you chose; what the copy prints is shown beside them.'}
s = json.load(open(f'{rec}/ARCHIVE-UPLD-2026D-10.json')); CYC = 'ثخفشظزج'; sq = {}
def walk(o):
    if isinstance(o, dict):
        if 'cells' in o and 'omitted letters' in str(o.get('name', '')): sq[re.search(r'\((\w+)\)', o['name']).group(1)] = ([[str(x)[0] for x in r] for r in o['cells']], str(o.get('page')))
        else:
            for v in o.values(): walk(v)
    elif isinstance(o, list):
        for v in o: walk(v)
walk(s); assert sorted(sq) == sorted(DAYS), sorted(sq)
LET = {'Sunday': ('ف', 'fāʾ', 'al-Fard'), 'Monday': ('ج', 'jīm', 'al-Jabbār'), 'Tuesday': ('ش', 'shīn', 'al-Shahīd'), 'Wednesday': ('ث', 'thāʾ', 'al-Thābit'), 'Thursday': ('ظ', 'ẓāʾ', 'al-Ẓahīr'), 'Friday': ('خ', 'khāʾ', 'al-Khabīr'), 'Saturday': ('ز', 'zāy', 'al-Zakī')}
def regular(day): st = CYC.index(LET[day][0]) + 1; return [[CYC[(st + 2 * r + c) % 7] for c in range(7)] for r in range(7)]
whole = [d for d in DAYS if sq[d][0] == regular(d)]; assert whole == ['Tuesday', 'Friday', 'Saturday'], whole   # the three squares the copy prints without a slip all follow the rule
for d in DAYS:
    g = regular(d); assert all(sorted(r) == sorted(CYC) for r in g) and all(sorted(g[r][c] for r in range(7)) == sorted(CYC) for c in range(7)), d   # each letter once in every row and column
letters = {'source': "al-Būnī (attrib.), Shams al-Maʿārif al-Kubrā, ch. 13, pp. 285-292", 'cycle': list(CYC),
           'days': [{'day': d, 'letter': LET[d][0], 'letter_name': LET[d][1], 'name': LET[d][2], 'planet': RULER[d], 'page': sq[d][1], 'square': regular(d), 'printed': sq[d][0], 'differs': sum(a != b for ra, rb in zip(regular(d), sq[d][0]) for a, b in zip(ra, rb))} for d in DAYS],
           'note': 'Each row runs along the cycle th, kh, f, sh, ẓ, z, j and begins two places further on than the row above; the first row ends with the letter of the day (so it begins with it when read from the right). Your copy prints the squares of Tuesday, Friday and Saturday exactly so. In the squares of Sunday, Monday and Wednesday a few cells break the pattern, and the square of Thursday is printed on another order of the seven letters. For those four the square by the rule is shown first and the printed one beside it, so you can choose.'}
cast = {'source': "al-Būnī (attrib.), Shams al-Maʿārif al-Kubrā, ch. 34, pp. 1037-1039", 'example': 'The book\'s own example: 34 (the sum of a 4 by 4 square of 1 to 16) cast by 12 leaves 10, Capricorn; cast by 7 it leaves 6.',
        'kings': {'1': 'al-Mudhhib', '2': 'al-Ḥāris (as printed)', '4': 'Burqān'}, 'elements': ['fire', 'air', 'water', 'earth'], 'incense': ['animal', 'mineral', 'plant'],
        'note': 'The book gives the divisors and that a remainder of 1 is Aries. Two things are this app\'s reading and not printed: a remainder of nothing is counted as the last of the series, and the days are counted from Sunday, which the kings the book names for 1, 2 and 4 bear out.'}
# 4. Rune Might, Table 12.1 (pp. 143-144): the sixteen runes of the Younger Futhark as tides of the year and of the day (after Jossé, 1955).
import datetime
MON = {m: i for i, m in enumerate(['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December'], 1)}
rm = json.load(open(f'{rec}/ARCHIVE-BOOK-NOR-0018.json'))['runic_mal_tides_table_12_1']; tides = []
for i, r in enumerate(rm['rows']):
    a, b = [x.strip() for x in r['year_mal'].split('-')]; (d1, m1), (d2, m2) = a.split(), b.split()
    t = r['day_mal_begins'].replace('Midnight', 'AM').replace('Noon', 'PM'); hm, ap = t.split(); h, mi = map(int, hm.split(':')); h = (h % 12) + (12 if ap == 'PM' else 0)
    assert h * 60 + mi == i * 90, (r, h, mi)   # each tide of the day begins an hour and a half after the one before, from midnight
    tides.append({'rune': r['rune'], 'from': [MON[m1], int(d1)], 'to': [MON[m2], int(d2)], 'begins': h * 60 + mi})
assert len(tides) == 16
for i, t in enumerate(tides):   # the tides of the year leave no day out and share none (checked on a leap year)
    nxt = tides[(i + 1) % 16]; end = datetime.date(2024, *t['to']); assert (end + datetime.timedelta(days=1)).timetuple()[1:3] == tuple(nxt['from']), (t, nxt)
hag = next(t for t in tides if t['rune'] == 'Hagall'); assert hag['from'] == [5, 6] and hag['to'] == [5, 28] and hag['begins'] == 540   # the book's own example
runes = {'source': 'Rune Might, Table 12.1, pp. 143-144 (after Jossé, Die Tala der Raunen, 1955)', 'tides': tides,
         'note': 'The table gives the clock times for central European time and calls that optional; here your own clock is used. In this table Logr comes before Madhr; the same book\'s Table 6.3 numbers them the other way round and does not reconcile the two.'}
json.dump({'key': key, 'letters': letters, 'cast': cast, 'runes': runes}, open(out, 'w'), ensure_ascii=False)
print('Key hours: 24 names, all 24 printed planet rows and 22 of 24 angel rows follow the rule, rows', wrong, 'corrected; day squares: printed whole', whole, '; cells that differ from the print:', {x['day'][:3]: x['differs'] for x in letters['days']})
