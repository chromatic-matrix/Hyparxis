import re
"""Fixed stars from Vivian Robson, The Fixed Stars and Constellations in Astrology (1923), mined into ARCHIVE-BOOK-PDG-0021.

Reads the record's sections as the reader wrote them and writes, without adding anything of the app's own:
  fixed_star(id, name, other_names, bayer, constellation, lon_1920_text, lon_1920, lat_text, lat, ra, decl, magnitude, mag, nature,
             influence, notes, page, unsure, archive_id, book_title, author)
  fixed_star_planet(star_id, point, point_as_printed, text, page)        his text for a star with a planet, rising or culminating
  fixed_star_mansion(n, name, from_text, from_deg, to_deg, signification, page, unsure, system, star, star_lon_text, star_lon, ruled_by, spirit, nature)
                  The record holds three lists of 28 (arabic, hindu, chinese; audit D-09: until 1.07 they were dropped), numbered alike by their
                  stars. Robson states the ecliptic rule (second scan pdf 66-67, table printed p. 70): equal mansions of 12 deg 51', "beginning the 27th
                  mansion in the lists from 0 deg Aries"; the Arabic rows get those limits (from_deg, to_deg). The Hindu and Chinese rows keep their
                  star's 1920 place only (from_deg empty): the record's Hindu rule is 13 deg 20' from Asvini, which does not divide 28 mansions.
  fixed_star_constellation(name, nature, influence, page, unsure)
  fixed_star_rule(kind, text, value, page)    kind 'orb' or 'precession' or 'rule'; value only when the text carries exactly one figure
  fixed_star_mag_orb(magnitude, orb, text, page)  his orb for each whole magnitude, read from an orb rule that states them
                                                  ("1st magnitude 7 deg 30'"); none when no rule states them
A star without a page, or without a longitude for 1920, is kept for the list but marked; nothing is guessed. When the record does not
exist yet the tables are made empty, and the app shows "no source yet".

Usage: python3 -I tools/gen_fixed_stars.py RECORD_JSON CORE_SQLITE
"""
import json, os, re, sqlite3, sys

SIGNS = ['Aries', 'Taurus', 'Gemini', 'Cancer', 'Leo', 'Virgo', 'Libra', 'Scorpio', 'Sagittarius', 'Capricorn', 'Aquarius', 'Pisces']
ABBR = {s[:3].lower(): i for i, s in enumerate(SIGNS)}
POINT = {'rising': 'Ascendant', 'ascendant': 'Ascendant', 'asc': 'Ascendant', 'culminating': 'Midheaven', 'midheaven': 'Midheaven', 'mc': 'Midheaven',
         'm.c.': 'Midheaven', 'mid-heaven': 'Midheaven'}

def s(v):
    if v is None: return ''
    if isinstance(v, list): return '; '.join(s(x) for x in v)
    if isinstance(v, dict): return '; '.join(f'{k}: {s(x)}' for k, x in v.items())
    return re.sub(r'(?<=[a-z])- (?=[a-z])', '', str(v).strip())   # a word the scan broke at a line end ("in- temperate") is joined; real hyphens have no space after them

def num(v):
    if isinstance(v, bool) or v is None: return None
    if isinstance(v, (int, float)): return float(v)
    m = re.fullmatch(r'\s*([+-]?\d+(?:\.\d+)?)\s*', str(v))
    return float(m.group(1)) if m else None

def zodiac_deg(text):
    """'4°36' Taurus', 'Taurus 4°36'', '4 Tau 36' -> 34.6; None when not of one of these forms."""
    t = str(text or '')
    pats = [(r"(\d{1,2})\s*°\s*(?:(\d{1,2})\s*['′])?\s*([A-Za-z]{3,})", (0, 1, 2)),
            (r"([A-Za-z]{3,})\s*(\d{1,2})\s*°\s*(?:(\d{1,2}))?", (1, 2, 0)),
            (r"\b(\d{1,2})\s+([A-Za-z]{3})[a-z]*\s+(\d{1,2})\b", (0, 2, 1))]
    for rx, (di, mi, si) in pats:
        m = re.search(rx, t)
        if not m: continue
        g = m.groups(); i = ABBR.get(g[si][:3].lower())
        d, mn = int(g[di]), int(g[mi] or 0)
        if i is None or d >= 30 or mn >= 60: continue
        return i * 30 + d + mn / 60
    return None

def lat_of(it):
    v = it.get('latitude')
    if isinstance(v, dict):
        return s(v.get('printed') or v.get('as_printed') or v.get('text')), num(v.get('decimal') if 'decimal' in v else v.get('deg'))
    dec = next((num(it.get(k)) for k in ('latitude_deg', 'latitude_decimal', 'lat_deg') if num(it.get(k)) is not None), None)
    return s(v), dec if dec is not None else num(v)

def unsure_of(it):
    u = it.get('unsure')
    if u in (None, False, '', [], {}): return ''
    return 'yes' if u is True else s(u)

def figures(text):
    return sorted({float(x.replace('½', '.5').replace('¼', '.25').replace('¾', '.75')) for x in re.findall(r'(\d+(?:\.\d+)?[½¼¾]?)\s*(?:°|degrees?\b)', text)})

def rule_rows(d):
    out = []
    for it in d.get('computable_rules') or []:
        if not isinstance(it, dict): continue
        text = ' '.join(x for x in (s(it.get('name') or it.get('topic') or it.get('key')), s(it.get('rule')), s(it.get('procedure')), s(it.get('output')), s(it.get('value'))) if x)
        if not text: continue
        low = text.lower()
        kind = 'orb' if re.search(r'\borbs?\b', low) else 'precession' if 'precession' in low else 'rule'
        value = None
        for k in ('orb_deg', 'value_deg', 'orb', 'rate_arcsec_per_year', 'rate_arcsec', 'rate'):
            if num(it.get(k)) is not None: value = num(it.get(k)); break
        if value is None and kind == 'orb':
            f = figures(text); value = f[0] if len(f) == 1 else None
        if value is None and kind == 'precession':
            f = re.findall(r'(\d{2}(?:\.\d+)?)\s*(?:"|″|seconds?|secs?\.?)', text); value = float(f[0]) if len(set(f)) == 1 else None
        out.append((kind, text[:1200], value, s(it.get('page'))))
    return out

MAG_ORB = re.compile(r"(\d)\s*(?:st|nd|rd|th)\s+magnitude[^0-9]{0,12}?(\d{1,2})\s*(?:deg\b|°)\s*(?:(\d{1,2})\s*['′])?", re.I)

def mag_orbs(d):
    """[(magnitude, orb_deg, text, page)] from the first orb rule stating an orb for two or more magnitudes; [] when none does."""
    for it in d.get('computable_rules') or []:
        if not isinstance(it, dict): continue
        text = ' '.join(x for x in (s(it.get('procedure')), s(it.get('rule')), s(it.get('value'))) if x)
        if not re.search(r'\borbs?\b', (s(it.get('name')) + ' ' + text).lower()): continue
        found = {}
        for m in MAG_ORB.finditer(text):
            mag, deg, mn = int(m.group(1)), int(m.group(2)), int(m.group(3) or 0)
            if mn >= 60 or mag in found: continue
            found[mag] = deg + mn / 60
        if len(found) >= 2:
            return [(k, found[k], text[:600], s(it.get('page'))) for k in sorted(found)]
    return []

MANSION = 360.0 / 28
def mansion_items(m):
    """(system, item) for every mansion: a plain list (system ''), or Robson's dict of lists by system (arabic, hindu, chinese)."""
    if isinstance(m, list): return [('', it) for it in m if isinstance(it, dict)]
    if isinstance(m, dict): return [(k, it) for k in ('arabic', 'hindu', 'chinese') for it in (m.get(k) or []) if isinstance(it, dict)]
    return []

def ecliptic_limits(n):
    """Robson: equal mansions of 12 deg 51' (360/28), the 27th of his lists beginning at 0 deg Aries."""
    a = ((n - 27) % 28) * MANSION
    return round(a, 4), round(a + MANSION, 4)

def deg_text(x):
    sg = int(x // 30) % 12; d = x - 30 * int(x // 30); m = int(round((d - int(d)) * 60))
    di = int(d)
    if m == 60: di += 1; m = 0
    return f"{di}°{m:02d}' {SIGNS[sg]}"

def build(record, core):
    d = json.load(open(record)) if os.path.exists(record) else {}
    if not isinstance(d, dict): d = {}
    aid = s(d.get('archive_id')); title = s(d.get('title')); author = s(d.get('author'))
    db = sqlite3.connect(core)
    for t in ('fixed_star', 'fixed_star_planet', 'fixed_star_mansion', 'fixed_star_constellation', 'fixed_star_rule', 'fixed_star_mag_orb'): db.execute(f'DROP TABLE IF EXISTS {t}')
    db.execute('''CREATE TABLE fixed_star(id INTEGER PRIMARY KEY, name TEXT NOT NULL, other_names TEXT, bayer TEXT, constellation TEXT, lon_1920_text TEXT,
        lon_1920 REAL, lat_text TEXT, lat REAL, ra TEXT, decl TEXT, magnitude TEXT, mag REAL, nature TEXT, influence TEXT, notes TEXT, page TEXT, unsure TEXT,
        archive_id TEXT, book_title TEXT, author TEXT)''')
    db.execute('CREATE TABLE fixed_star_planet(star_id INT, point TEXT, point_as_printed TEXT, text TEXT, page TEXT)')
    db.execute('CREATE TABLE fixed_star_mansion(n INT, name TEXT, from_text TEXT, from_deg REAL, to_deg REAL, signification TEXT, page TEXT, unsure TEXT, '
               'system TEXT, star TEXT, star_lon_text TEXT, star_lon REAL, ruled_by TEXT, spirit TEXT, nature TEXT)')
    db.execute('CREATE TABLE fixed_star_constellation(name TEXT, nature TEXT, influence TEXT, page TEXT, unsure TEXT)')
    db.execute('CREATE TABLE fixed_star_rule(kind TEXT, text TEXT, value REAL, page TEXT)')
    db.execute('CREATE TABLE fixed_star_mag_orb(magnitude INT, orb REAL, text TEXT, page TEXT)')
    n_star = n_pl = 0; no_lon = no_page = 0
    for it in d.get('fixed_stars') or []:
        if not isinstance(it, dict) or not s(it.get('name')): continue
        lon = num(it.get('longitude_1920_deg'))
        if lon is not None and not 0 <= lon < 360: lon = None
        if lon is None: no_lon += 1
        page = s(it.get('page'))
        if not page: no_page += 1
        lt, la = lat_of(it)
        n_star += 1
        db.execute('INSERT INTO fixed_star VALUES (' + ','.join('?' * 21) + ')', (n_star, s(it['name']), s(it.get('other_names')), s(it.get('bayer')), s(it.get('constellation')),
            s(it.get('longitude_1920')), lon, lt, la, s(it.get('right_ascension')), s(it.get('declination')), s(it.get('magnitude')), num(it.get('magnitude')),
            s(it.get('nature')), s(it.get('influence')), s(it.get('notes')), page, unsure_of(it), aid, title, author))
        wp = it.get('with_planets')
        if isinstance(wp, dict):
            for k, v in wp.items():
                txt = s(v.get('text') if isinstance(v, dict) else v)
                if not txt: continue
                pp = s(v.get('page')) if isinstance(v, dict) else ''
                key = k.strip(); point = POINT.get(key.lower(), key[:1].upper() + key[1:])
                db.execute('INSERT INTO fixed_star_planet VALUES (?,?,?,?,?)', (n_star, point, key, txt, pp or page)); n_pl += 1
    n_m = 0
    for system, it in mansion_items(d.get('mansions')):
        n = int(num(it.get('n') or it.get('number')) or 0) or None
        ft = s(it.get('from') or it.get('start') or it.get('limits') or it.get('longitude'))
        fd = next((num(it.get(k)) for k in ('from_deg', 'start_deg', 'longitude_deg', 'begins_deg') if num(it.get(k)) is not None), None)
        if fd is None and ft: fd = zodiac_deg(ft)
        td = next((num(it.get(k)) for k in ('to_deg', 'end_deg', 'ends_deg') if num(it.get(k)) is not None), None)
        if system == 'arabic' and n and fd is None:   # Robson's ecliptic rule, his own words (see the module note)
            fd, td = ecliptic_limits(n); ft = deg_text(fd)
        db.execute('INSERT INTO fixed_star_mansion VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)', (n, s(it.get('name')), ft, fd, td,
            s(it.get('signification') or it.get('influence') or it.get('nature') or it.get('meaning') or it.get('text_ocr')), s(it.get('page')), unsure_of(it),
            system, s(it.get('star')), s(it.get('longitude_1920')), num(it.get('longitude_1920_deg')), s(it.get('ruled_by')), s(it.get('magic_ruling_spirit')),
            s(it.get('weather_nature') or it.get('nature')))); n_m += 1
    n_c = 0
    for it in d.get('constellations') or []:
        if not isinstance(it, dict) or not s(it.get('name')): continue
        db.execute('INSERT INTO fixed_star_constellation VALUES (?,?,?,?,?)', (s(it['name']), s(it.get('nature')), s(it.get('influence') or it.get('notes')), s(it.get('page')), unsure_of(it))); n_c += 1
    rules = rule_rows(d)
    db.executemany('INSERT INTO fixed_star_rule VALUES (?,?,?,?)', rules)
    mo = mag_orbs(d)
    db.executemany('INSERT INTO fixed_star_mag_orb VALUES (?,?,?,?)', mo)
    db.execute('CREATE INDEX ix_fixed_star_planet ON fixed_star_planet(star_id)')
    db.commit(); db.close()
    print(f'fixed stars from {record if d else "(no record yet)"}: {n_star} stars ({no_lon} without a 1920 longitude, {no_page} without a page), '
          f'{n_pl} star-with-planet texts, {n_m} mansions, {n_c} constellations, {len(rules)} rules ({sum(1 for r in rules if r[0] == "orb")} on orbs), '
          f'orbs by magnitude for {len(mo)} magnitudes')
    return n_star, n_pl, n_m, n_c, len(rules)

if __name__ == '__main__':
    build(sys.argv[1], sys.argv[2])
