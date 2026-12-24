"""Brady's 64 stars for the app: her printed figures kept as printed, and beside them a position from a modern star catalogue (HYG v4.1: Hipparcos, Yale
Bright Star, Gliese; J2000). Owner, 24 Dec 2026: compute from a modern catalogue; show her figures only as what the book prints.
A star is matched by the Bayer letter and constellation the book gives. A star with no match is listed without a computed place."""
import json, math, re, sys
rec, out = sys.argv[1:3]
CON = {'Andromeda':'And','Aquarius':'Aqr','Aquila':'Aql','Aries':'Ari','Auriga':'Aur','Capricornus':'Cap','Bootes':'Boo','Cancer':'Cnc','Canis Major':'CMa','Canis Minor':'CMi','Carina':'Car','Cassiopeia':'Cas','Centaurus':'Cen','Cepheus':'Cep','Cetus':'Cet','Columba Noae':'Col','Coma Berenices':'Com','Corona Borealis':'CrB','Crater':'Crt','Crux':'Cru','Cygnus':'Cyg','Delphinus':'Del','Draco':'Dra','Eridanus':'Eri','Gemini':'Gem','Hercules':'Her','Hydra':'Hya','Leo':'Leo','Libra':'Lib','Lyra':'Lyr','Ophiuchus':'Oph','Orion':'Ori','Pegasus':'Peg','Perseus':'Per','Phoenix':'Phe','Pisces':'Psc','Piscis Australis':'PsA','Sagittarius':'Sgr','Scorpius':'Sco','Taurus':'Tau','Ursa Major':'UMa','Ursa Minor':'UMi','Virgo':'Vir'}
GREEK = {'Alpha':'Alp','Beta':'Bet','Gamma':'Gam','Delta':'Del','Epsilon':'Eps','Eta':'Eta'}
import os
HYG = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'data', 'hyg_bright.json')))
def catalogue(des):
    """The brightest catalogue star with this Bayer letter in this constellation (the book names stars by Bayer letter)."""
    m = re.match(r'(Alpha|Beta|Gamma|Delta|Epsilon|Eta) (.+)$', des or '')
    if not m or m.group(2) not in CON: return None
    c = [r for r in HYG if r['con'] == CON[m.group(2)] and r['bayer'].startswith(GREEK[m.group(1)])]
    return min(c, key=lambda r: float(r['mag'])) if c else None
def ecl(ra_h, dec_d):
    ra, dec, e = math.radians(ra_h * 15), math.radians(dec_d), math.radians(23.4392911)
    lon = math.atan2(math.sin(ra) * math.cos(e) + math.tan(dec) * math.sin(e), math.cos(ra)); lat = math.asin(math.sin(dec) * math.cos(e) - math.cos(dec) * math.sin(e) * math.sin(ra))
    return round(math.degrees(lon) % 360, 4), round(math.degrees(lat), 4)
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
    name = s['key']; lon = lat = ra = dec = pmra = pmdec = None; cat = ''; h = catalogue(s.get('designation'))
    if h: pmra = float(h['pmra'] or 0); pmdec = float(h['pmdec'] or 0)
    if h: ra = round(float(h['ra']), 6); dec = round(float(h['dec']), 6); lon, lat = ecl(ra, dec); cat = (h['proper'] or (h['bayer'] + ' ' + h['con'])) + (' (HIP ' + h['hip'] + ')' if h['hip'] else '')
    p = ped(s.get('ped_2000')); diff = None if (p is None or lon is None) else round(abs(((lon - p + 540) % 360) - 180), 2)
    earlier = [x.strip() for x in re.split(r'\.\s+(?=(?:Ptolemy|Robson|Ebertin|Rigor|Allen|Manilius)\b)', s.get('earlier_opinions') or '') if x.strip()]
    rows.append({'name': name, 'con': s.get('constellation', ''), 'des': s.get('designation', ''), 'mag': str(s.get('magnitude', '')), 'meaning': s.get('meaning', ''), 'pages': str(s.get('meaning_pages', '')), 'dataPage': str(s.get('data_page', '')),
        'earlier': earlier, 'printed': {k: str(s.get(k, '')) for k in ('ra_printed', 'dec_printed', 'ped_2000', 'culmination_degree', 'latitude_limits') if s.get(k)}, 'note': s.get('note', '') or '',
        'cat': cat, 'lon2000': lon, 'lat2000': lat, 'ra2000': ra, 'dec2000': dec, 'pmra': pmra, 'pmdec': pmdec, 'pedDiff': diff, 'myth': myths.get(name.lower()) or myths.get((s.get('constellation') or '').lower()) or ''})
json.dump({'book': "Brady's Book of Fixed Stars", 'catalogue': 'the HYG star database v4.1 (Hipparcos, Yale Bright Star and Gliese catalogues), J2000', 'stars': rows}, open(out, 'w'), ensure_ascii=False, separators=(',', ':'))
placed = [r for r in rows if r['lon2000'] is not None]; print(len(rows), 'stars', len(placed), 'placed; her projected degree differs by over 1 degree for', [(r['name'], r['pedDiff']) for r in placed if r['pedDiff'] and r['pedDiff'] > 1])
