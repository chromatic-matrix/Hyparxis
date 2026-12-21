"""Tests for tools/gen_fixed_stars.py with an invented record (run: python3 -I tools/test_gen_fixed_stars.py)."""
import json, os, sqlite3, sys, tempfile
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_fixed_stars as g
bad = 0
def check(c, msg):
    global bad
    if not c: bad += 1; print('FAIL', msg)
check(abs(g.zodiac_deg("4°36' Taurus") - 34.6) < 1e-9, 'deg sign')
check(abs(g.zodiac_deg("Taurus 4°36'") - 34.6) < 1e-9, 'sign deg')
check(abs(g.zodiac_deg("4 Tau 36") - 34.6) < 1e-9, 'd abbr m')
check(g.zodiac_deg("somewhere") is None, 'none')
tmp = tempfile.mkdtemp(); core = os.path.join(tmp, 'c.sqlite')
# no record: empty tables
check(g.build(os.path.join(tmp, 'missing.json'), core)[0] == 0, 'missing record gives no stars')
db = sqlite3.connect(core); check(db.execute('select count(*) from fixed_star').fetchone()[0] == 0, 'empty table'); db.close()
rec = {'archive_id': 'TEST', 'title': 'Invented', 'author': 'Nobody', 'fixed_stars': [
    {'name': 'Alpha Test', 'other_names': ['Al Test'], 'bayer': 'α Tst', 'constellation': 'Testis', 'longitude_1920': "10°0' Leo", 'longitude_1920_deg': 130.0,
     'latitude': {'printed': "+5°0' N", 'decimal': 5.0}, 'magnitude': 1.2, 'nature': 'Mars', 'influence': 'Invented influence.',
     'with_planets': {'Sun': 'Invented Sun text.', 'rising': {'text': 'Invented rising text.', 'page': '99'}, 'culminating': ''}, 'page': '98', 'unsure': 'magnitude'},
    {'name': 'No Longitude', 'page': ''}],
    'mansions': [{'n': 1, 'name': 'First', 'from': "0°0' Aries", 'signification': 'Invented.', 'page': '200'}],
    'computable_rules': [{'name': 'Orb of conjunction', 'rule': 'Allow 2° for a conjunction with a star.', 'page': '50'},
                         {'name': 'Precession', 'rule': 'The stars move 50.2" a year.', 'page': '51'}]}
rf = os.path.join(tmp, 'r.json'); json.dump(rec, open(rf, 'w'))
n = g.build(rf, core)
check(n == (2, 2, 1, 0, 2), f'counts {n}')
db = sqlite3.connect(core)
r = db.execute('select lon_1920, lat, lat_text, mag, unsure, page from fixed_star where name="Alpha Test"').fetchone()
check(r == (130.0, 5.0, "+5°0' N", 1.2, 'magnitude', '98'), f'star row {r}')
check(db.execute('select lon_1920 from fixed_star where name="No Longitude"').fetchone()[0] is None, 'no lon kept as null')
pl = dict(db.execute('select point, page from fixed_star_planet').fetchall())
check(pl == {'Sun': '98', 'Ascendant': '99'}, f'planet texts {pl}')
check(db.execute('select from_deg from fixed_star_mansion').fetchone()[0] == 0.0, 'mansion start')
rules = dict(db.execute('select kind, value from fixed_star_rule').fetchall())
check(rules == {'orb': 2.0, 'precession': 50.2}, f'rules {rules}')
check(db.execute('select count(*) from fixed_star_mag_orb').fetchone()[0] == 0, 'no orbs by magnitude when no rule states them')
db.close()
rec['computable_rules'].append({'name': 'Orbs by magnitude', 'procedure': "allow within: 1st magnitude 7 deg 30'; 2nd magnitude 5 deg 30'; 3rd magnitude 3 deg 40'; 4th magnitude 1 deg 30'.", 'page': 'p. 97'})
json.dump(rec, open(rf, 'w')); g.build(rf, core)
db = sqlite3.connect(core)
mo = db.execute('select magnitude, round(orb, 4), page from fixed_star_mag_orb order by magnitude').fetchall()
check(mo == [(1, 7.5, 'p. 97'), (2, 5.5, 'p. 97'), (3, round(3 + 40 / 60, 4), 'p. 97'), (4, 1.5, 'p. 97')], f'orbs by magnitude {mo}')
check(g.mag_orbs({'computable_rules': [{'name': 'Orb', 'rule': 'Allow 2° for a conjunction.'}]}) == [], 'one figure is not a magnitude table')
# Robson's three lists of 28 (audit D-09): every row kept with its system; the Arabic list gets his ecliptic limits, the 27th from 0 Aries
rec['mansions'] = {'arabic': [{'number': 27, 'name': 'Al Sharatain', 'star': 'b Arietis', 'longitude_1920': "Taurus 2° 51'", 'longitude_1920_deg': 32.85, 'text_ocr': 'Causes journeys.', 'page': '69', 'magic_ruling_spirit': 'Geniel', 'weather_nature': 'Dry'},
                               {'number': 1, 'name': 'Al Thurayya', 'longitude_1920_deg': 58.8667, 'text_ocr': 'For sailors.', 'page': '64'}],
                    'hindu': [{'number': 27, 'name': 'Asvini', 'page': '81'}], 'chinese': [{'number': 27, 'name': 'Leu', 'page': '82'}],
                    'limits_table': {'note': 'x'}, 'hindu_equal_division': 'x'}
json.dump(rec, open(rf, 'w')); g.build(rf, core)
db = sqlite3.connect(core)
ms = db.execute('select system, n, name, from_deg, to_deg, from_text, signification, spirit, nature from fixed_star_mansion order by rowid').fetchall()
check(len(ms) == 4, f'four mansion rows {ms}')
check(ms[0][:5] == ('arabic', 27, 'Al Sharatain', 0.0, round(360 / 28, 4)) and ms[0][5] == "0°00' Aries", f'27th begins at 0 Aries {ms[0]}')
check(ms[1][3] == round(2 * 360 / 28, 4), f'1st (Al Thurayya) is the third from 0 Aries {ms[1]}')
check(ms[0][6:] == ('Causes journeys.', 'Geniel', 'Dry'), f'text, spirit, nature {ms[0]}')
check([r[0] for r in ms[2:]] == ['hindu', 'chinese'] and ms[2][3] is None and ms[3][3] is None, 'Hindu and Chinese keep no invented limits')
db.close()
print(f'{"all" if not bad else bad} {"passed" if not bad else "failed"}'); sys.exit(1 if bad else 0)
