"""Fetch openly licensed images from Wikimedia Commons categories (public domain, CC0, CC BY, CC BY-SA only) with
author/licence/source recorded per file. Usage: fetch_commons.py outdir per_category  (categories listed below)."""
import json, os, sys, time, urllib.request, urllib.parse, re
OUT, N = sys.argv[1], int(sys.argv[2])
UA = {'User-Agent': 'MagnumPrivateStudyApp/1.0 (private, non-commercial; contact via owner)'}
CATS = {
 'Alchemy: Splendor Solis': 'Splendor Solis', 'Alchemy: Atalanta Fugiens': 'Atalanta fugiens', 'Alchemy: Rosarium philosophorum': 'Rosarium philosophorum',
 'Alchemy: Mutus Liber': 'Mutus Liber', 'Alchemy: Musaeum Hermeticum': 'Musaeum Hermeticum', 'Alchemy: Ripley Scroll': 'Ripley Scroll',
 'Fludd: Utriusque Cosmi': 'Utriusque cosmi historia', 'Fludd: other plates': 'Robert Fludd', 'Kircher: Oedipus Aegyptiacus': 'Oedipus Aegyptiacus',
 'Khunrath: Amphitheatrum': 'Amphitheatrum sapientiae aeternae', 'Agrippa: De occulta philosophia': 'De occulta philosophia libri tres',
 'Sigillum Dei': 'Sigillum Dei', 'Tree of Life (Kabbalah)': 'Sefirot', 'Alchemical symbols': 'Alchemical symbols', 'Astrological symbols': 'Astrological symbols',
 'Celestial maps: Harmonia Macrocosmica': 'Harmonia Macrocosmica', 'Celestial maps: Uranometria': 'Uranometria', 'Zodiac: Très Riches Heures': 'Très Riches Heures du Duc de Berry',
 'Heptameron and grimoires': 'Grimoires', 'Enochian': 'Enochian', 'Runes': 'Runic alphabets',
 'Dee: Monas Hieroglyphica': 'Monas Hieroglyphica', 'Dee: John Dee': 'John Dee', 'Runes: Elder Futhark': 'Elder Futhark',
 'Talismans (historical)': 'Talismans', 'Magic squares (historical)': 'Magic squares in art', 'Lunar mansions': 'Lunar mansions',
 'Zodiac in manuscripts': 'Zodiac in illuminated manuscripts', 'Decans': 'Decans', 'Planets in art (children of the planets)': 'Children of the planets',
}
OK = re.compile(r'^(public domain|pd\b|pd-|cc0|cc by(-sa)? [0-9.]+|cc-by(-sa)?-[0-9.]+)', re.I)
def api(**p):
    p.update(format='json'); q = 'https://commons.wikimedia.org/w/api.php?' + urllib.parse.urlencode(p)
    return json.load(urllib.request.urlopen(urllib.request.Request(q, headers=UA), timeout=30))
man = json.load(open(os.path.join(OUT, 'commons.json'))) if os.path.exists(os.path.join(OUT, 'commons.json')) else []
have = {m['title'] for m in man}
ONLY = set(sys.argv[3].split('|')) if len(sys.argv) > 3 else None
for group, cat in CATS.items():
    if ONLY and group not in ONLY: continue
    time.sleep(20)
    try:
        r = api(action='query', generator='categorymembers', gcmtitle='Category:' + cat, gcmtype='file', gcmlimit=N * 2, prop='imageinfo', iiprop='url|extmetadata|mime', iiurlwidth=960)
    except Exception as e: print('fail', cat, e); continue
    n = 0
    for pg in (r.get('query', {}).get('pages', {}) or {}).values():
        if n >= N or pg['title'] in have: continue
        ii = (pg.get('imageinfo') or [{}])[0]; md = ii.get('extmetadata', {})
        lic = md.get('LicenseShortName', {}).get('value', ''); mime = ii.get('mime', '')
        if not OK.search(lic.strip()) or not mime.startswith('image/') or mime == 'image/tiff': continue
        url = ii.get('thumburl') or ii.get('url')
        fn = re.sub(r'[^A-Za-z0-9._-]+', '_', pg['title'][5:])[:80]; fn = os.path.splitext(fn)[0] + '.jpg'
        d = os.path.join(OUT, re.sub(r'[^A-Za-z0-9]+', '_', group)); os.makedirs(d, exist_ok=True)
        try:
            data = urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=60).read(); open(os.path.join(d, fn), 'wb').write(data)
        except Exception as e: print('dl fail', fn, e); continue
        strip = lambda h: re.sub(r'<[^>]+>', '', h or '').strip()
        man.append(dict(group=group, title=pg['title'], file=os.path.relpath(os.path.join(d, fn), OUT), licence=lic, author=strip(md.get('Artist', {}).get('value'))[:120],
                        description=strip(md.get('ImageDescription', {}).get('value'))[:300], source='https://commons.wikimedia.org/wiki/' + urllib.parse.quote(pg['title'].replace(' ', '_'))))
        n += 1; time.sleep(6)
    print(group, n)
json.dump(man, open(os.path.join(OUT, 'commons.json'), 'w'), ensure_ascii=False, indent=0)
print('total', len(man))
