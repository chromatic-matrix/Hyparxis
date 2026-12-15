#!/usr/bin/env python3
"""Build-time check: the Egyptian bounds hard-coded in core/Dignities.kt must equal BOTH books that print them:
Brennan, Hellenistic Astrology p. 304 (core.sqlite hell_sign) and Demetra George, Ancient Astrology vol. 1, Table 17 (record PLM-0006).
Usage: python3 -I tools/check_dignities.py <Dignities.kt> <core.sqlite> <PLM-0006 record.json>"""
import sys, re, json, sqlite3
kt, db, rec = sys.argv[1:4]
SIGNS = ['Aries','Taurus','Gemini','Cancer','Leo','Virgo','Libra','Scorpio','Sagittarius','Capricorn','Aquarius','Pisces']
src = open(kt).read(); block = src[src.index('EGYPTIAN_BOUNDS'):src.index('GREATER_YEARS')]
code = [[(l, int(e)) for l, e in re.findall(r'"(\w+)" to (\d+)', line)] for line in block.split('\n') if re.search(r'"\w+" to \d+', line)]
assert len(code) == 12, len(code)
brennan = {s: [] for s in SIGNS}
for s, v in sqlite3.connect(db).execute("select sign, value from hell_sign where key like '%bound%' order by rowid"):
    m = re.match(r'(\w+): (\d+)°-(\d+)°', v); brennan[s].append((m.group(1), int(m.group(3))))
r = json.load(open(rec)); t = next(t for t in r['tables'] if str(t.get('name')).startswith('Table 17'))
george = {row[0]: [(c.split()[0], int(c.split()[1].split('-')[1])) for c in row[1:]] for row in t['rows']}
bad = [(s, code[i], brennan[s], george[s]) for i, s in enumerate(SIGNS) if not (code[i] == brennan[s] == george[s])]
for b in bad: print('MISMATCH', b)
assert not bad, 'Egyptian bounds differ between the code and the books'
print('dignities: Egyptian bounds in the code = Brennan p.304 = George Table 17, all 60 cells')
