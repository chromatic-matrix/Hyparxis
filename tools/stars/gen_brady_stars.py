"""Brady's 64 stars for the app: her printed figures kept as printed, and beside them a position from a modern star list (PyEphem's built-in bright-star
catalogue, J2000, with proper motion to 2000). Owner, 24 Dec 2026: compute from a modern catalogue; show her figures only as what the book prints.
A star is matched by name; nine by an accepted other spelling of the same Bayer star (ALIAS). A star with no match is listed without a computed place."""
import json, math, re, sys
import ephem
rec, out = sys.argv[1:3]
ALIAS = {'Murzims': 'Mirzam', 'Toliman': 'Rigil Kentaurus', 'Deneb Adige': 'Deneb', 'Ras Algethi': 'Rasalgethi', 'Wega': 'Vega', 'Ras Alhague': 'Rasalhague', 'El Nath': 'Elnath', 'Zuben Elgenubi': 'Zubenelgenubi', 'Sadalmelek': 'Sadalmelik'}
SIGNS = ['Ari', 'Tau', 'Gem', 'Can', 'Leo', 'Vir', 'Lib', 'Sco', 'Sag', 'Cap', 'Aqu', 'Pis']
def ped(txt):
    m = re.match(r'\s*(\d+)\s+([A-Za-z]{3})\w*\s+(\d+)', txt or '')
    if not m or m.group(2).title() not in SIGNS: return None
    return SIGNS.index(m.group(2).title()) * 30 + int(m.group(1)) + int(m.group(3)) / 60
d = json.load(open(rec)); myths = {}
for m in d.get('myths', []):
    for f in (m.get('figures') or []): myths.setdefault(str(f).lower(), m.get('title'))
rows = []
for s in d['stars']:
    name = s['key']; cat = ALIAS.get(name, name); lon = lat = None
    try:
        st = ephem.star(cat); st.compute('2000/1/1 12:00', epoch='2000'); e = ephem.Ecliptic(st, epoch='2000'); lon = round(math.degrees(e.lon), 4); lat = round(math.degrees(e.lat), 4)
    except KeyError: cat = ''
    p = ped(s.get('ped_2000')); diff = None if (p is None or lon is None) else round(abs(((lon - p + 540) % 360) - 180), 2)
    earlier = [x.strip() for x in re.split(r'\.\s+(?=(?:Ptolemy|Robson|Ebertin|Rigor|Allen|Manilius)\b)', s.get('earlier_opinions') or '') if x.strip()]
    rows.append({'name': name, 'con': s.get('constellation', ''), 'des': s.get('designation', ''), 'mag': str(s.get('magnitude', '')), 'meaning': s.get('meaning', ''), 'pages': str(s.get('meaning_pages', '')), 'dataPage': str(s.get('data_page', '')),
        'earlier': earlier, 'printed': {k: str(s.get(k, '')) for k in ('ra_printed', 'dec_printed', 'ped_2000', 'culmination_degree', 'latitude_limits') if s.get(k)}, 'note': s.get('note', '') or '',
        'cat': cat, 'lon2000': lon, 'lat2000': lat, 'pedDiff': diff, 'myth': myths.get(name.lower()) or myths.get((s.get('constellation') or '').lower()) or ''})
json.dump({'book': "Brady's Book of Fixed Stars", 'catalogue': "PyEphem's bright-star list (Hipparcos-based), J2000", 'stars': rows}, open(out, 'w'), ensure_ascii=False, separators=(',', ':'))
placed = [r for r in rows if r['lon2000'] is not None]; print(len(rows), 'stars', len(placed), 'placed; her projected degree differs by over 1 degree for', [(r['name'], r['pedDiff']) for r in placed if r['pedDiff'] and r['pedDiff'] > 1])
