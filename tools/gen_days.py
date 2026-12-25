"""Raman's lists of days for undertakings (record M24AST-278, table 'Muhurtha', pdf 124-127) made computable: weekdays, stars by number, lunar days to avoid. What cannot be
reckoned from the day alone (rising signs, houses, solar months) is kept as text and shown beside. Also Davies's 98 poems for the Taliesin path (record M24MYT-294).
Usage: gen_days.py <records dir> <out days json> <out poems json>"""
import json, re, sys
rec, out, out2 = sys.argv[1:4]
def load(b): return json.load(open(f'{rec}/ARCHIVE-BOOK-{b}.json'))
STAR = {n: i + 1 for i, n in enumerate('Aswini Bharani Krittika Rohini Mrigasira Aridra Punarvasu Pushyami Aslesha Makha Pubba Uttara Hasta Chitta Swati Visakha Anuradha Jyeshta Moola Poorvashadha Uttarashadha Sravana Dhanishta Satabhisha Poorvabhadra Uttarabhadra Revati'.split())}
DAY = {'Sun': 1, 'Mon': 2, 'Tue': 3, 'Wed': 4, 'Thu': 5, 'Fri': 6, 'Sat': 7}
rows = next(t for t in load('M24AST-278')['tables'] if str(t.get('name') or t.get('title')).startswith('Muhurtha'))['rows']
# lunar days to avoid, read from each row's own words: (in either half), (in the dark half only), full, new
AVOID = {'Buying and selling animals': ([4, 9, 14], [], False, True), 'Agriculture': ([], [8, 9, 14], True, True), 'Shaving or hair cutting (heading lost in text)': ([4, 14], [], True, True), 'Marriage': ([6, 8], [], True, True),
         'Nisheka (consummation; adult)': ([4, 6, 8, 14], [], True, True), 'First feeding': ([4, 6, 8, 9, 12, 14], [], True, True)}
ONLY = {'Starting education': [2, 3, 5, 7, 10, 11, 12, 13]}
res = []
for name, days, stars, other, page in rows:
    if name.startswith('Travel'): wd = {'East': [3], 'South': [2, 7], 'West': [4, 5], 'North': [6, 1]}
    elif not days: wd = {}
    elif days.startswith('not '): bad = {DAY[d] for d in re.findall(r'[A-Z][a-z]{2}', days)}; wd = {'': [d for d in range(1, 8) if d not in bad]}
    else: wd = {'': [DAY[d] for d in re.findall(r'[A-Z][a-z]{2}', days.split('(')[0])]}
    names = re.findall(r'[A-Z][a-z]+', stars.split('other than')[-1]); nums = sorted({STAR[n] for n in names if n in STAR}); miss = [n for n in names if n not in STAR]; assert not miss, (name, miss)
    if 'other than' in stars: nums = [n for n in range(1, 28) if n not in nums]; assert len(nums) == 15, len(nums)
    a = AVOID.get(name, ([], [], False, False))
    for w in a[0] + a[1]: assert re.search(rf'\b{w}(th)?\b', other), (name, w, other)
    for w in ONLY.get(name, []): assert str(w) in other
    res.append({'name': re.sub(r' \((heading|consumm).*', '', name), 'adult': 'adult' in name, 'days': wd, 'stars': nums, 'avoid': a[0], 'avoid_dark': a[1], 'no_full': a[2], 'no_new': a[3], 'only': ONLY.get(name, []), 'printed': '; '.join(x for x in (days, other) if x), 'page': str(page)})
json.dump({'book': 'B. V. Raman, Hindu Predictive Astrology', 'rows': res}, open(out, 'w'), ensure_ascii=False, separators=(',', ':'))
P = load('M24MYT-294')['poems']; poems = [{'t': p.get('title', ''), 'pg': str(p.get('page', '')), 'r': p.get('restatement', ''), 'q': p.get('one_line', ''), 's': p.get('source', ''), 'd': p.get('davies_reading', ''), 'b': p.get('reading_basis', '')} for p in P]
json.dump({'book': 'Edward Davies, The Mythology and Rites of the British Druids (1809)', 'poems': poems}, open(out2, 'w'), ensure_ascii=False, separators=(',', ':'))
print(len(res), 'undertakings', [(r['name'], len(r['stars'])) for r in res], len(poems), 'poems', sum('aliesin' in json.dumps(p) for p in poems), 'name Taliesin')
