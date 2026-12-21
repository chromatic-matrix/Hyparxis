"""Tests for tools/gen_kemet.py: helpers, a missing record, and the real record HGA-0003 when it is present
(run: python3 -I tools/test_gen_kemet.py [RECORD_JSON])."""
import json, os, sqlite3, sys, tempfile
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_kemet as g
bad = 0
def check(c, msg):
    global bad
    if not c: bad += 1; print('FAIL', msg)

check(g.book_page('232-235') == '198-201', 'book page range')
check(g.book_page('37') == '3' and g.book_page('9') == '' and g.book_page('') == '', 'book page front matter')
check(g.md('March 21, spring equinox') == '03-21' and g.md('4/10') == '04-10' and g.md('none') is None, 'month-day')
check(g.sign_in('Season of Aquarius (Fixed Air); before the Anointing in Leo') == 'Aquarius', 'first sign named wins')
check(g.mentions('see Table 12 here', 'Table 1') is False and g.mentions('Table 1 numbers', 'Table 1'), 'table label not a prefix of another')
check(g.mentions('Fig. 44 caption', 'Figure 44'), 'Fig. matches Figure')

tmp = tempfile.mkdtemp(); core = os.path.join(tmp, 'c.sqlite')
check(g.build(os.path.join(tmp, 'missing.json'), core) == (0, 0, 0, 0), 'missing record gives empty tables')
db = sqlite3.connect(core); check(db.execute('select count(*) from kemet_rite').fetchone()[0] == 0, 'empty rite table'); db.close()

REC = sys.argv[1] if len(sys.argv) > 1 else '/home/claude/archive/mining/records/agent/ARCHIVE-BOOK-HGA-0003.json'
if os.path.exists(REC):
    d = json.load(open(REC, encoding='utf-8'))
    n = g.build(REC, core)
    db = sqlite3.connect(core)
    q = lambda sql, *a: db.execute(sql, a).fetchall()
    # counts match the record
    check(n[0] == len(d['rituals']) == q('select count(*) from kemet_rite')[0][0], f'rites {n[0]} vs {len(d["rituals"])}')
    check(n[3] == len(d['tables']) == 38, f'tables {n[3]}')
    for t in d['tables']:
        r = q('select columns, rows from kemet_table where name=?', t['name'])
        check(r and len(json.loads(r[0][1])) == len(t['rows']) and json.loads(r[0][0]) == t['columns'], f'table rows kept: {t["name"]}')
    kinds = dict(q('select kind, count(*) from kemet_time group by kind'))
    T = {t['name'].split(' ')[0] + ' ' + t['name'].split(' ')[1]: t for t in d['tables']}
    check(kinds.get('season') == len(T['Table 13']['rows']) == 13, f'seasons {kinds.get("season")}')
    check(kinds.get('lunar_day') == 30 and kinds.get('night_hour') == 12 and kinds.get('heb') == 12, f'lunar days, night hours, hebu {kinds}')
    check(kinds.get('dekan_transit') == 36 and kinds.get('dekan_dendera') == 36, 'two dekan lists of 36, kept apart')
    check(kinds.get('solar_month') == 12 and kinds.get('epagomenal_day') == 5 and kinds.get('lunar_month') == 13, 'solar and lunar months')
    check(kinds.get('rule') == len(d['timing_rules']), 'every timing rule kept')
    check(kinds.get('program_month') == 12, 'suggested program by month')
    deities = {r[0] for r in q('select name from kemet_deity')}
    t1 = {r[1] for r in T['Table 1']['rows']}
    check(t1 <= deities and len(t1) == 42, 'all 42 Neteru of Table 1')
    check('Heru' in deities and 'Neteru' not in deities, 'Heru from Table 13; the plural is not a deity')
    # every row has a page
    for tbl, col in (('kemet_rite', 'pages'), ('kemet_deity', 'page'), ('kemet_time', 'page'), ('kemet_table', 'page')):
        check(q(f"select count(*) from {tbl} where {col} is null or {col}=''")[0][0] == 0, f'{tbl}: every row has a page')
    for (sp,) in q('select spoken from kemet_rite'):
        for a in json.loads(sp): check(a['page'] != '', 'every spoken anchor has a page')
    # unsure flags carried
    u = lambda sql, *a: (q(sql, *a) or [('',)])[0][0]
    check('248' in u("select unsure from kemet_time where kind='lunar_day' and ord=29"), 'Table 9 day 29 unsure')
    check(u("select unsure from kemet_time where kind='lunar_day' and ord=28") == '', 'day 28 is not unsure')
    check(all('progression' in x for (x,) in q("select unsure from kemet_time where kind='dekan_transit' and ord>=25")), 'dekans 25-36 unsure')
    check('progression' not in u("select unsure from kemet_time where kind='dekan_transit' and ord=24"), 'dekan 24 read from the image')
    check('NOT confirmed' in u("select unsure from kemet_table where name like 'Figure 44%'"), 'Eye of Heru fractions unsure')
    check('deduced' in u("select unsure from kemet_table where name like 'Table 17%'"), 'Table 17 signs deduced')
    check('approximate' in u("select unsure from kemet_rite where name like 'Festival of Sokar%'"), 'Sokar speaker order unsure')
    check('VI' in u("select unsure from kemet_time where kind='night_hour' and ord=8"), 'hour VIII printed VI')
    check('Shesmu' in u("select unsure from kemet_time where kind='dekan_transit' and name='Shesmu'"), 'Shesmu numbering differs')
    for head, needle in g.RITE_UNSURE:
        check(any(needle in x for x in d['open_questions'] + d['disagreements']), f'unsure link has a source: {needle}')
        check(needle in u('select unsure from kemet_rite where name like ?', head + '%'), f'unsure carried to {head}')
    # cautions: the record-maker's are kept with their label; the execration rite keeps its flag
    cs = [c for (x,) in q('select cautions from kemet_rite') for c in json.loads(x)]
    check(len(cs) == sum(len(r['cautions']) for r in d['rituals']), 'every caution kept')
    check(any(g.APP_CAUTION in c for c in cs), "the app's cautions keep their label")
    check(u("select flag from kemet_rite where category='execration'").startswith('baneful'), 'execration flagged')
    # seasons parse the printed dates
    check(q("select start_md, alt_md, deity from kemet_time where kind='season' and name='Capricorn'") == [('12-22', '01-15', 'Set')], 'Capricorn dates')
    check(u("select season from kemet_rite where name like 'The Presentation of Maat%'") == 'Aquarius', 'Presentation of Maat in Aquarius')
    db.close()
else:
    print('record not present: only the helper tests ran')
print(f'{"all" if not bad else bad} {"passed" if not bad else "failed"}'); sys.exit(1 if bad else 0)
