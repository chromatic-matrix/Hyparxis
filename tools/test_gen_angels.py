"""Tests for tools/gen_angels.py (run: python3 -I tools/test_gen_angels.py [RECORD_JSON]).

First with an invented record (nothing from the book), then, when the real record is present, against it: the counts must match the
record, every row and rule must carry a page, and the guardian table must give exactly one angel for every day of the year."""
import json, os, sqlite3, sys, tempfile
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_angels as g
bad = 0
def check(c, msg):
    global bad
    if not c: bad += 1; print('FAIL', msg)

check(g.ranges_of('March 21\u201325') == [(321, 325)], 'en dash range')
check(g.ranges_of('June 27\u2013July 1') == [(627, 701)], 'range across months')
check(g.ranges_of('May 11-16 and June 11-15') == [(511, 516), (611, 615)], 'two ranges')
check(g.ranges_of('Sept 24-28') == [(924, 928)], 'abbreviated month')
check(g.ranges_of('somewhere') == [], 'no range')
check(g.years_of('550 BCE to 60 BCE (printed)') == (-550, -60), 'BCE years')
check(g.years_of('60 BCE to AD 430') == (-60, 430), 'BCE to AD')
check(g.years_of('1879 CE-present') == (1879, 9999), 'present')
check(g.variant_tokens('Achaiah (Ay-kar-hee-yah; also Achajah)') == ['Achajah'], 'variants skip sounded-out guide')
check(g.variant_tokens('Azazel ("God Strengthens")') == [], 'meaning is not a variant')

tmp = tempfile.mkdtemp(); core = os.path.join(tmp, 'c.sqlite')
check(g.build(os.path.join(tmp, 'missing.json'), core)[0] == 0, 'missing record gives no rows')
rec = {'archive_id': 'TEST', 'title': 'Invented', 'author': 'Nobody',
       'names': [{'name': 'Testiel (also Testael)', 'kind': 'archangel', 'role': 'Prince of the Order of Thrones; invoke for invented things', 'page': '10'},
                 {'name': 'Testiel', 'kind': 'angel', 'role': 'Guardian angel (table), March 1-5', 'page': '87'},
                 {'name': 'Fallax', 'kind': 'fallen angel', 'role': 'Invented fallen one', 'page': '11'},
                 {'name': 'Cogiel', 'kind': 'angel', 'role': 'Invented', 'page': '12'},
                 {'name': 'A Topic', 'kind': 'topic', 'role': 'not an angel', 'page': '13'}],
       'correspondences': [{'entity': 'Testiel', 'key': 'planet', 'value': 'Venus (Third Heaven); month December; sign Capricorn', 'page': '10'},
                           {'entity': 'Monday', 'key': 'day angels', 'value': 'Archangel Testael; angel Cogiel', 'page': '62'},
                           {'entity': 'Testiel', 'key': 'birth dates', 'value': 'March 2-6', 'page': '10'}],
       'tables': [{'name': 'Guardian angels by birth date (invented)', 'page': '87', 'rows': ['Pisces', 'March 1\u20135: Testiel']},
                  {'name': 'Monthly angels (invented)', 'page': '149', 'rows': ['January: Cogiel']}],
       'flags': [{'item': 'Cogiel invocation: compel someone', 'flag': 'baneful/coercive: full record with cautions', 'note': 'no words'}],
       'rituals': [{'name': 'Invocation of Cogiel', 'purpose': 'invented', 'steps': ['Face south.'], 'pages': '12', 'ethics_flag': 'baneful/coercive', 'cautions': ['coercive']}],
       'disagreements': ['Testiel: entry says March 2-6, table March 1-5.']}
rf = os.path.join(tmp, 'r.json'); json.dump(rec, open(rf, 'w'))
n = g.build(rf, core)
db = sqlite3.connect(core)
check(n[0] == 4, f'four rows (topic left out): {n}')
t = db.execute("select planet, sign, month, heaven, rank, choir, kind, purpose, see_id from angel where name='Testiel' and see_id=0").fetchone()
check(t == ('Venus', 'Capricorn', 'December', 'Third Heaven', 'Prince of the Order of Thrones', 'Thrones', 'archangel', 'invoke for invented things', 0), f'main row {t}')
check(db.execute("select count(*) from angel where name='Testiel' and see_id>0").fetchone()[0] == 1, 'the table row points at the main entry')
check(db.execute("select day from angel where name='Testiel' and see_id=0").fetchone()[0] == 'Monday', 'weekday reached through a variant spelling')
check(db.execute("select flag from angel where name='Fallax'").fetchone()[0] == 'fallen', 'fallen flagged')
check(db.execute("select flag from angel where name='Cogiel'").fetchone()[0] == 'coercive', 'coercive flagged')
check(db.execute("select count(*) from angel_rule where kind='guardian'").fetchone()[0] == 2, 'table and entry guardian rules')
check(db.execute("select a_from, a_to, names from angel_rule where kind='month'").fetchone() == (1, 1, 'Cogiel'), 'month rule')
check(db.execute("select names from angel_disagreement").fetchone()[0] == 'Testiel', 'disagreement names')
check(db.execute("select count(*) from angel_invoke").fetchone()[0] == 1, 'ritual linked')
db.close()

real = sys.argv[1] if len(sys.argv) > 1 else '/home/claude/archive/mining/records/agent/ARCHIVE-BOOK-THE-0012.json'
if os.path.exists(real):
    r = json.load(open(real, encoding='utf-8'))
    n = g.build(real, core)
    db = sqlite3.connect(core)
    want = sum(1 for x in r['names'] if x['kind'] not in g.NOT_ANGELS)
    check(n[0] == want and db.execute('select count(*) from angel').fetchone()[0] == want, f'angel rows {n[0]} == record names without topics and persons {want}')
    for k, rk in (('angel', 'angel'), ('archangel', 'archangel'), ('fallen', 'fallen angel'), ('demon', 'demon')):
        check(db.execute('select count(*) from angel where kind=?', (k,)).fetchone()[0] == sum(1 for x in r['names'] if x['kind'] == rk), f'{k} count')
    check(db.execute("select count(*) from angel where page is null or trim(page)=''").fetchone()[0] == 0, 'every angel row has a page')
    check(db.execute("select count(*) from angel_rule where page is null or trim(page)=''").fetchone()[0] == 0, 'every rule has a page')
    check(db.execute("select count(*) from angel_corr where page is null or trim(page)=''").fetchone()[0] == 0, 'every correspondence has a page')
    check(db.execute("select count(*) from angel_disagreement").fetchone()[0] == len(r['disagreements']), 'disagreements')
    gt = next(t for t in r['tables'] if t['name'].startswith('Guardian angels by birth date'))
    check(db.execute("select count(*) from angel_rule where kind='guardian' and source='table'").fetchone()[0] == sum(1 for x in gt['rows'] if ':' in x), 'guardian table rows')
    check(db.execute("select count(*) from angel_rule where kind='month'").fetchone()[0] == 12, 'twelve month rules')
    check(db.execute("select count(distinct a_from) from angel_rule where kind='weekday'").fetchone()[0] == 7, 'seven weekdays')
    import datetime
    d = datetime.date(2024, 1, 1); gaps = []
    while d.year == 2024:
        k = d.month * 100 + d.day
        c = db.execute("select count(*) from angel_rule where kind='guardian' and source='table' and ? between a_from and a_to", (k,)).fetchone()[0]
        if c != 1: gaps.append((k, c))
        d += datetime.timedelta(days=1)
    check(not gaps, f'one table angel for every day of the year: {gaps[:5]}')
    check(db.execute("select names from angel_rule where kind='guardian' and source='table' and 422 between a_from and a_to").fetchone()[0] == 'Achaiah', 'April 22 -> Achaiah (the record\'s example)')
    check(db.execute("select names from angel_rule where kind='guardian' and source='table' and 1110 between a_from and a_to").fetchone()[0] == 'Ariel', 'Nov 10 -> Ariel (the record\'s example)')
    check(db.execute("select names from angel_rule where kind='olympian' and 2026 between a_from and a_to").fetchone()[0] == 'Ophiel', '2026 -> Ophiel (the record\'s example)')
    check(db.execute("select names from angel_rule where kind='steiner' and 2026 between a_from and a_to").fetchone()[0] == 'Michael', '2026 -> Michael (the record\'s example)')
    check(db.execute("select shem from angel where name='Achaiah' and see_id=0").fetchone()[0] == '7', 'Achaiah is no. 7 of the 72')
    check(db.execute("select count(*) from angel where flag='coercive'").fetchone()[0] >= 1, 'the record\'s coercive entry is flagged')
    db.close()
else:
    print('real record not present; invented record only')
print(f'{"all" if not bad else bad} {"passed" if not bad else "failed"}'); sys.exit(1 if bad else 0)
