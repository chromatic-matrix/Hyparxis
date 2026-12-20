"""Tests for the astro_readings part of tools/gen_placement_readings.py (run: python3 -I tools/test_gen_placement_readings.py)."""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_placement_readings as g

def k(entity, placement): return g.astro_reading_keys({'entity': entity, 'placement': placement})
cases = [
    (('Aries', 'Aries sign (symbolical aspect), as ascendant or sign emphasis'), ['asc_sign:Aries']),
    (('Leo (rising)', 'Leo on the ascendant (second of the fiery trigon)'), ['asc_sign:Leo']),
    (('Jupiter', 'Jupiter in the 11th house'), ['planet_house:Jupiter:11']),
    (('Mars', 'Mars in the second angle (second house)'), ['planet_house:Mars:2']),
    (('Mars', 'Mars rising'), ['planet_house:Mars:1']),
    (('Saturn', 'Saturn in the mid-heaven (M.C.)'), ['planet_house:Saturn:10']),
    (('Venus', 'Venus (general astrological)'), ['planet:Venus']),
    (('Moon', 'Moon configured with other orbs'), ['planet:Moon']),
    (('Uranus', 'Uranus (general)'), []),
    (('Saturn / Cassiel', 'Governor of the world (planetary regent of the 308-year term) B.C. 120'), []),
    (('Mars and Saturn, marriage compatibility', 'Martial man with Saturnine woman'), []),
    (('Sun and Moon', 'position, aspect and power at birth'), []),
    (('Jupiter (brain)', 'Jupiter ruling brain organ group'), []),
]
bad = 0
for (e, p), want in cases:
    got = k(e, p)
    if got != want: bad += 1; print('FAIL', e, '|', p, '->', got, 'want', want)
# a row is kept with its record's own tradition tag and its page
d = {'archive_id': 'X', 'title': 'T', 'public_domain': True, 'astro_readings': [
    {'entity': 'Mars', 'placement': 'Mars (general astrological)', 'reading': 'Bold.', 'page': 'pdf 276', 'tradition': 'Hermetic Brotherhood of Luxor, 19th century'},
    {'entity': 'Mars', 'placement': 'Mars (general astrological)', 'reading': 'No page.', 'tradition': 'x'}]}
import collections
dr, un = collections.Counter(), collections.Counter()
rows = g.astro_rows(d, 'X', 'T', 'A', True, '', 'w', dr, un)
if len(rows) != 1 or rows[0][13] != 'Hermetic Brotherhood of Luxor, 19th century' or rows[0][12] != '276' or rows[0][5] != 'paraphrase' or dr['no page'] != 1:
    bad += 1; print('FAIL rows', rows, dr)
print(f'{len(cases) + 1 - bad}/{len(cases) + 1} passed'); sys.exit(1 if bad else 0)
