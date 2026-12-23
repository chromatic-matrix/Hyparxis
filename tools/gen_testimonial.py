"""Summa Sacre Magice (Ganell, 1346; ed. Skinner 2024; record ARCHIVE-BOOK-UNC-0035) -> testimonial.json for the app's "Names of this hour".
Names exactly as in the record, each with its pdf page; procedures in the record's own words. usage: gen_testimonial.py RECORD.json OUT.json"""
import json, re, sys, collections
r = json.load(open(sys.argv[1])); C = r['correspondences']; SEAS = ['spring', 'summer', 'autumn', 'winter']
T = collections.defaultdict(dict)
for c in C: T[c['entity']].setdefault(c['key'], (c['value'], str(c['page'])))
def g(e, k): v = T.get(e, {}).get(k); return list(v) if v else None
DAYS = ['Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday', 'Sunday']
MON = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December']
SIGNS = ['Aries', 'Taurus', 'Gemini', 'Cancer', 'Leo', 'Virgo', 'Libra', 'Scorpio', 'Sagittarius', 'Capricorn', 'Aquarius', 'Pisces']
PL = ['Saturn', 'Jupiter', 'Mars', 'Sun', 'Venus', 'Mercury', 'Moon']
def ent(rx): return next(e for e in T if re.search(rx, e))
o = {'source': {'title': r['title'], 'author': r['author'], 'edition': r['edition_note']}}
o['hours'] = {d: [g(ent(f'^Hours of the {d}'), f'hour {i}') for i in range(1, 13)] for d in ('day', 'night')}
o['week'] = {s: {d: [g(ent(f'^{s.title()} .*week {d}s'), x) for x in DAYS] for d in ('day', 'night')} for s in SEAS}
o['week_angels'] = [g('Angels of the week days', x) for x in DAYS]
o['months'] = {s: [g(ent(f'^{s.title()} .*names of the months'), x) for x in MON] for s in SEAS}
o['season'] = {s: [[k, v[0], v[1]] for k, v in T[s.title()].items() if 'witness prayer' not in k] for s in SEAS}
WHO = ['God (Adonay)', 'Christ', 'Saint Mary', 'Saint John', 'Saint Peter', 'Saint Paul', 'Moses', 'Aaron', 'Joshua', 'Solomon']
o['holy'] = {s: [[w, *(g(w, f'name in {s}') or ['', ''])] for w in WHO] for s in SEAS}
o['signs'] = {s: {d: [g(x, f'name in {s} by {d}') for x in SIGNS] for d in ('day', 'night')} for s in SEAS}
o['earth'] = {s: [['Earth', *(g('Earth', f'universal name in {s}') or ['', ''])]] + [[f'Earth, {q}', *(g(f'Earth, {q}', f'name in {s} (quarter)') or ['', ''])] for q in ('east', 'south', 'west', 'north')] +
    [[w, *next(([v[0], v[1]] for k, v in T[w].items() if k.startswith(f'name in {s}')), ['', ''])] for w in ('Sea', 'Waters', 'Abyss')] for s in SEAS}
o['winds'] = {s: [[q, *(g(f'{q} wind (natural)', f'name in {s}') or ['', ''])] for q in ('East', 'South', 'West', 'North')] for s in SEAS}
def pl(p, s, d):
    return [[k.replace(f'name in {s} by {d}', '').strip(', '), v[0], v[1]] for k, v in T[p].items() if k.startswith(f'name in {s} by {d}')]
o['planets'] = {s: {d: {p: pl(p, s, d) for p in PL} for d in ('day', 'night')} for s in SEAS}
o['planet_all'] = {p: [[k, v[0], v[1]] for k, v in T[p].items() if re.match(r'universal|ruling angel$|subject angels|greatest angel|moving spirit|spirit of the agree|lord of', k)] for p in PL}
o['planet_sign'] = {p: [g(f'{p} in {x}', 'name (all seasons)') for x in SIGNS] for p in PL}
o['lunar'] = [g('Days of the lunar month (all seasons)', f'day {i}') for i in range(1, 31)]
o['mansions'] = [g('Mansions of the Moon (all seasons)', f'mansion {i}') for i in range(1, 29)]
o['letters'] = {}
for e, m in T.items():
    if re.match(r'Hebrew letter \d+$', e) and 'spelled name used in revolutions' in m: n = m['spelled name used in revolutions'][0].split(' ')[0]; o['letters'][n[0]] = n
o['spirits'] = [{'name': e[7:], **{k: v[0] for k, v in m.items()}, 'page': next(iter(m.values()))[1]} for e, m in T.items() if e.startswith('Spirit ') and 'former order' in m]
o['rites'] = [{'name': t['name'], 'page': str(t.get('pages') or t.get('page')), 'purpose': t.get('purpose', ''), 'why': t.get('why', '') if isinstance(t.get('why', ''), str) else '', 'steps': [x if isinstance(x, str) else x.get('text') or x.get('step') or json.dumps(x, ensure_ascii=False) for x in t['steps']]}
    for t in r['rituals'] if re.search(r'^Testimonial conjuration: the full|^First consecration', t['name'])]
o['theory'] = [[t['topic'], t['claim'], str(t['page'])] for t in r['theory'] if t['topic'] in ('Names change with time', 'Creation as witness', 'Greater and lesser spirits', 'Certainty and helpers')]
def holes(x, path=''):
    if x is None or x == '': return [path]
    if isinstance(x, dict): return [h for k, v in x.items() for h in holes(v, f'{path}/{k}')]
    if isinstance(x, list): return [h for i, v in enumerate(x) for h in holes(v, f'{path}/{i}')]
    return []
json.dump(o, open(sys.argv[2], 'w'), ensure_ascii=False)
print('testimonial', len(o['spirits']), 'spirits', len(o['letters']), 'letters', len(o['rites']), 'rites; not in the source or the record:', [h for h in holes(o) if '/spirits' not in h and '/rites' not in h])
