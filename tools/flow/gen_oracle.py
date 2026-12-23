"""The Hyparxis oracle decks: card data from the mined tables, and the prompt packs that paint them.
usage: python3 -I tools/flow/gen_oracle.py core/build-assets/core.sqlite core/build-assets/oracle.json /home/claude/ship
Five decks, every correspondence taken from a table in the database with its source: the 72 Names (Skinner A24/A25 with the Goetia of M15 in Rudd's pairing),
the 36 Faces (Picatrix 2.11-12, Agrippa, Liber Hermetis), the 28 Mansions (Picatrix 1.4 and 4.9, Jackson), the Tree (777, 32 keys) and the 16 figures of geomancy.
Where two traditions place a thing differently both are kept (the 72 by Skinner's table from 0 Aries and by the Golden Dawn from 0 Leo). No lettering is asked
of a generator: each card has blank plaques, and the app sets names, letters and signs there from the same data (owner ruling: never invented script)."""
import sys, json, re, sqlite3, collections
db, out_json, ship = sys.argv[1:4]; c = sqlite3.connect(db)
SIGNS = ['Aries', 'Taurus', 'Gemini', 'Cancer', 'Leo', 'Virgo', 'Libra', 'Scorpio', 'Sagittarius', 'Capricorn', 'Aquarius', 'Pisces']
ELEMENT = ['Fire', 'Earth', 'Air', 'Water']; SUIT = {'Fire': 'Wands', 'Water': 'Cups', 'Air': 'Swords', 'Earth': 'Pentacles'}; NUM = ['Two', 'Three', 'Four', 'Five', 'Six', 'Seven', 'Eight', 'Nine', 'Ten']
def minor(d):   # Golden Dawn Book T: the 36 decans from 0 Aries hold the Twos to Tens; cardinal signs 2-4, fixed 5-7, mutable 8-10
    s = d // 3; return f"{NUM[(s % 3) * 3 + d % 3]} of {SUIT[ELEMENT[s % 4]]}"
def clean(v): return re.sub(r'^Luna (?=Almond)', '', re.sub(r'(\w)- (\w)', r'\1\2', re.sub(r'\s+', ' ', re.sub(r'\[\[.*?\]\]', '', v or '')))).replace(' *', '').strip(' ,;')
def sk(tbl):
    d = collections.defaultdict(dict)
    for row, ent, col, val, bp in c.execute("select row,entity,col,value,book_page from skinner where tbl=? order by rowid", (tbl,)): d[ent][col] = (val, bp)
    return d
A24, A25, M15 = sk('A24'), sk('A25'), sk('M15')
def num(ent): return int(re.search(r'(\d+)', ent).group(1))
ang = {num(e): v for e, v in A24.items()}; psa = {num(e): v for e, v in A25.items()}; goe = {num(e): v for e, v in M15.items()}
faces = collections.defaultdict(dict); [faces[(s, n)].__setitem__(k, (v, p)) for s, n, k, v, p in c.execute("select sign,n,key,value,page from decan_face")]
streams = collections.defaultdict(dict); [streams[(s, int(n))].__setitem__(st, (ru, nm, im)) for s, n, st, ru, nm, im in c.execute("select sign,decan_no,stream,ruler,name,image from as_decan")]
tree = {(k, int(n)): (name, astro, king, queen) for k, n, name, astro, king, queen in c.execute("select kind,n,name,astro,king,queen from as_tree")}
king_of = {astro: king for (k, n), (name, astro, king, queen) in tree.items() if k != 'sephirah'}
T = collections.defaultdict(dict); [T[k].__setitem__(col, (v, p)) for k, col, v, p in c.execute("select rowkey,col,value,page from t777")]
METAL = {'Sun': 'gold', 'Moon': 'silver', 'Mercury': 'quicksilver and electrum', 'Venus': 'copper', 'Mars': 'iron', 'Jupiter': 'tin', 'Saturn': 'lead'}
cards = []; SHORT = {}
def card(deck, n, title, sub, fields, scene, below, corners, colours, plaques):
    cards.append(dict(id=f"{deck}-{n:02d}", deck=deck, n=n, title=title, sub=sub, fields=[f for f in fields if f[1]], scene=scene, below=below, corners=corners, colours=colours, plaques=plaques))

# ---- I. the 72 Names
for n in range(1, 73):
    a = ang[n]; g = goe[n]; name = a['angel name'][0]; gname = re.sub(r'\s+or$', '', g['name (Wierus spelling, variants in brackets)'][0].split('[')[0].strip()); planet = g.get('planet', ('', ''))[0]; rank = g.get('rank', ('', ''))[0]
    sd = (n - 1) * 5; ssign = SIGNS[sd // 30]; gd_dec = (12 + (n - 1) // 2) % 36; gsign = SIGNS[gd_dec // 3]
    look = clean(g.get('evocatory appearance', ('', ''))[0]); nature = clean(a.get('characteristics', ('', ''))[0]).rstrip('.')
    f = [['Angel', name, f"Skinner, Complete Magician's Tables, A24, p. {a['angel name'][1]}"], ['Root of the Name', a.get('Hebrew root (three letters)', ('', ''))[0], 'A24; read from the page image, to be checked before it is engraved'],
         ['The angel helps', nature, 'A24'], ['Psalm verse', psa.get(n, {}).get('Psalm verse reference (KJV numbering)', ('', ''))[0], 'A25'],
         ['Degrees by Skinner\'s table', f"{sd % 30}° to {sd % 30 + 5}° {ssign} (counted from 0° Aries)", 'A24'], ['Place by the Golden Dawn', f"{'first' if (n - 1) % 2 == 0 else 'second'} half of the {['first', 'second', 'third'][gd_dec % 3]} face of {gsign}: {minor(gd_dec)} (counted from 0° Leo)", 'Book T, as the tarot table holds it'],
         ['Spirit under this angel (Rudd)', gname, f"M15, p. {g['rank'][1] if 'rank' in g else ''}"], ['Its rank and planet', f"{rank}, {planet}", 'M15'], ['Its appearance', look, 'M15'], ['Its office', clean(g.get('powers & attributes', ('', ''))[0]), 'M15'], ['Legions', g.get('legions', ('', ''))[0], 'M15']]
    rudd = g.get('ruling angel (Shem ha-Mephorash, Rudd)', ('', ''))[0]
    if rudd: f.append(['Rudd names the ruling angel', rudd, 'M15'])
    shown = look.rstrip('.') if len(look) >= 25 else f"a still, veiled and crowned figure of {METAL.get(planet, 'brass')} (the book gives its nature, {look.rstrip('.').lower() or 'unnamed'}, and no shape)"
    plant = lambda sign: (clean(T[str(next(nn for (kk, nn), v in tree.items() if kk != 'sephirah' and v[1] == sign))].get('XXXIX', ('', ''))[0]).split(',')[0].split('(')[0].strip().lower() or 'a green branch')
    scene = f"a great angel of the Name stands in the upper two thirds, calm, robed, two wings only, both hands visible, bearing a sign of what this angel helps ({nature.split(';')[0].lower()[:110]}). The angel's light falls on a still dark water that fills the lower third; in the water, as a held and bounded reflection under the angel's feet, the spirit set under this angel: {shown[:230]}. A fine ring of {METAL.get(planet, 'brass')} lies on the water round the spirit"
    f += [['Plant of the sign by Skinner\'s table', f"{plant(ssign)} ({ssign})", '777 col. XXXIX'], ['Plant of the sign by the Golden Dawn', f"{plant(gsign)} ({gsign})", '777 col. XXXIX']]
    SHORT[f'names-{n:02d}'] = f"a calm robed angel with two wings stands above still dark water, bearing a sign of {nature.split(';')[0].lower()[:70]}; reflected in the water below, held inside a ring of {METAL.get(planet, 'brass')}: {shown[:190]}"
    card('names', n, name, f"with {gname}", f, scene, '', ['an open psalter with blank pages', f"a {METAL.get(planet, 'brass')} seal-disc with a plain empty face", f"{plant(ssign)}, growing (lower left)", f"{plant(gsign)}, growing (lower right)"],
         f"deep lapis night, white fire and gold for the angel; {METAL.get(planet, 'brass')} and the dull colour of its planet for the spirit", ['angel name', 'three-letter root', 'degrees', 'spirit name'])

# ---- II. the 36 Faces
for d in range(36):
    s = SIGNS[d // 3]; k = d % 3 + 1; fc = faces[(s, str(k))] if (s, str(k)) in faces else faces[(s, k)]; st = streams[(s, k)]
    ruler = fc['ruler (Chaldean order, Picatrix 2.11)'][0]; pic = clean(fc['decan image (Picatrix 2.11)'][0]); agr = clean(st.get('Agrippa', ('', '', ''))[2]); lh = st.get('Liber Hermetis', ('', '', ''))
    tri = fc.get('adorugen ruler (triplicity order, Picatrix 2.12)', ('', ''))[0]; a1, a2 = (2 * d + 1 - 24 - 1) % 72 + 1, (2 * d + 2 - 24 - 1) % 72 + 1   # the Golden Dawn's two angels of the face (from 0 Leo)
    f = [['Face', f"{['First', 'Second', 'Third'][k - 1]} face of {s}, {(k - 1) * 10}° to {k * 10}°", ''], ['Lord (Chaldean order)', ruler, f"Picatrix 2.11, p. {fc['ruler (Chaldean order, Picatrix 2.11)'][1]}"], ['Lord (triplicity order)', tri, 'Picatrix 2.12'],
         ['Image (Picatrix)', pic, f"Picatrix 2.11, p. {fc['decan image (Picatrix 2.11)'][1]}"], ['Its meaning (Picatrix)', clean(fc.get('decan meaning (Picatrix 2.11)', ('', ''))[0]), 'Picatrix 2.11'], ['Image (Agrippa)', agr, 'Agrippa, Three Books II.37, as the decan table holds it'],
         ['Image (Liber Hermetis)', clean(lh[2]), 'Liber Hermetis'], ['Name (Liber Hermetis)', lh[1], 'Liber Hermetis'], ['Tarot (Golden Dawn)', minor(d), 'Book T'], ['Angels of the face (Golden Dawn)', f"{ang[a1]['angel name'][0]} and {ang[a2]['angel name'][0]}", 'Book T order with the names of A24'],
         ['Talisman of the face is made for', clean(fc.get('adorugen image purpose (Picatrix 2.12)', ('', ''))[0]), 'Picatrix 2.12']]
    card('faces', d + 1, f"{s} {['I', 'II', 'III'][k - 1]}", f"face of {ruler}", f, f"the image of this face as the Picatrix gives it, large and whole: {pic}", f"the same face as Agrippa gives it, small: {agr}" if agr else '',
         [f"{METAL[ruler]} worked as the tool of {ruler}", f"{minor(d).split(' of ')[0].lower()} {minor(d).split(' of ')[1].lower()} laid in a row, counted exactly", 'two small winged lights, one at each side', f"the beast or figure of {s}, small"],
         f"{king_of.get(s, 'gold')} for the sign (King scale), the colour and metal of {ruler} ({METAL[ruler]}) in the frame", ['face and degrees', 'lord', 'tarot card', 'two angels'])

# ---- III. the 28 Mansions
man = collections.defaultdict(dict); [man[int(n)].__setitem__((src, k), (v, p)) for n, src, k, v, p in c.execute("select n,source,key,value,page from mansion")]
for n in range(1, 29):
    m = man[n]; g = lambda src, key: clean(m.get((src, key), ('', ''))[0]); name = g('Picatrix', 'name'); img = g('Picatrix', "image (Picatrix 4.9, 'according to Plinio')"); tel = g('Jackson', 'telesmatic image (Jackson)')
    f = [['Mansion', f"{n}. {name}", f"Picatrix 1.4, p. {m.get(('Picatrix', 'name'), ('', ''))[1]}"], ['Arabic name', g('Jackson', 'Arabic name (Jackson)'), 'Jackson'], ['Span', g('Picatrix', 'zodiacal span (tropical, as printed)'), 'Picatrix 1.4'],
         ['Good for', g('Picatrix', 'workings (beneficial) - Picatrix 1.4'), 'Picatrix 1.4'], ['Image', img, 'Picatrix 4.9'], ['The image is made for', g('Picatrix', 'image purpose (Picatrix 4.9)'), 'Picatrix 4.9'], ['Made of', g('Picatrix', 'image material (Picatrix 4.9)'), 'Picatrix 4.9'],
         ['Suffumigation', g('Picatrix', 'suffumigation (Picatrix 4.9)'), 'Picatrix 4.9'], ['Lord of the mansion', g('Picatrix', 'lord of the mansion (Picatrix 4.9)'), 'Picatrix 4.9'], ['Angel (Jackson)', g('Jackson', 'ruling angel (Jackson)'), 'Jackson'],
         ['Ray colour (Jackson)', g('Jackson', "'ray' colour (Jackson's lunar-zodiacal colour scale)"), 'Jackson'], ['Telesmatic image (Jackson)', tel, 'Jackson'], ['Uses (Jackson)', g('Jackson', 'beneficial uses (Jackson)'), 'Jackson']]
    card('mansions', n, name or f"Mansion {n}", g('Jackson', 'Arabic name (Jackson)').split(' - ')[-1], f, f"under a night sky with a bright Moon over a wide land, the image of this mansion as the Picatrix gives it: {img or tel}", f"the same mansion as Jackson gives it, small: {tel}" if tel and img else '',
         [f"a ring or seal of the stated material ({g('Picatrix', 'image material (Picatrix 4.9)') or 'silver'}) with a plain empty face", f"a censer burning {g('Picatrix', 'suffumigation (Picatrix 4.9)') or 'incense'}", 'a silver crescent', 'a small star group, the stars counted and sharp'],
         f"silver, moonstone and midnight blue; one accent of {g('Jackson', chr(39) + 'ray' + chr(39) + ' colour (Jackson' + chr(39) + 's lunar-zodiacal colour scale)') or 'pale light'}", ['mansion name', 'span of degrees', 'lord', 'angel'])

# ---- IV. the Tree: 10 sephiroth and 22 paths from 777
for n in range(1, 33):
    r = T[str(n)]; g = lambda col: clean(r.get(col, ('', ''))[0]); kind = 'sephirah' if n <= 10 else 'path'; tr = tree.get((kind, n), ('', '', '', '')); name = tr[0] or g('III')
    f = [['Key', f"{n}: {name}" + (f" ({g('III')})" if g('III') and g('III') != name else ''), f"777 col. II-III, p. {r.get('III', ('', ''))[1]}"], ['Heaven or attribution', g('VII') or tr[1], '777 col. VII'], ['Tarot', g('XIV'), '777 col. XIV'],
         ['King scale', g('XV'), '777 col. XV'], ['Queen scale', g('XVI'), '777 col. XVI'], ['Emperor scale', g('XVII'), '777 col. XVII'], ['Empress scale', g('XVIII'), '777 col. XVIII'], ['Egyptian gods', g('XIX'), '777 col. XIX'], ['Greek gods', g('XXXIV'), '777 col. XXXIV'],
         ['Roman gods', g('XXXV'), '777 col. XXXV'], ['Animals', g('XXXVIII'), '777 col. XXXVIII'], ['Plants', g('XXXIX'), '777 col. XXXIX'], ['Stones', g('XL'), '777 col. XL'], ['Magical weapons', g('XLI'), '777 col. XLI'], ['Perfumes', g('XLII'), '777 col. XLII'], ['Magical power', g('XLV'), '777 col. XLV']]
    first = lambda col: (g(col).split(',')[0].split('(')[0].strip() or '')
    scene = (f"the sphere of {name} as a temple of one colour, {g('XV').lower() or 'white'}: in it the god-form {first('XXXIV') or first('XIX')} enthroned, with the {first('XXXVIII').lower() or 'guardian beast'} at the feet" if kind == 'sephirah'
             else f"a road between two far temples, seen from the road itself, in {g('XV').lower() or 'gold'} light: on it the figure of the tarot key {g('XIV')} in a new design of your own (not a copy of any printed deck), with the {first('XXXVIII').lower() or 'beast'} beside the road and {first('XXXIX').lower() or 'flowers'} growing at its edge")
    card('tree', n, name, g('XIV') if kind == 'path' else g('III'), f, scene, '', [f"{first('XL') or 'a clear stone'}, cut and set", f"{first('XLI').lower() or 'a wand'}", f"a censer of {first('XLII').lower() or 'incense'}", f"{first('XXXIX').lower() or 'a branch'} in a vase"],
         f"King scale {g('XV').lower()} for the field, Queen scale {g('XVI').lower()} for the frame enamel", ['name', 'letter or number', 'tarot key', 'attribution'])

# ---- V. the 16 figures
for i, (name, rows, attrs) in enumerate(c.execute("select name,rows,attrs from geo_figure order by seq"), 1):
    a = {k: (v, p) for k, v, p in json.loads(attrs)}; g = lambda k: clean(a.get(k, ('', ''))[0]); dots = [int(x) for x in rows.split('-')]
    f = [['Figure', f"{name} ({g('translation')})", f"p. {a.get('translation', ('', ''))[1]}"], ['Points', ' / '.join('one' if d == 1 else 'two' for d in dots) + ' (head to feet)', ''], ['Other names', g('other names'), ''], ['Image', g('image'), ''], ['Keyword', g('keyword'), ''], ['Quality', g('quality'), ''],
         ['Outer element', g('outer element'), ''], ['Inner element', g('inner element'), ''], ['Planet', g('planet'), ''], ['Sign', g('sign'), ''], ['Colour', g('colour'), ''], ['Part of the body', g('anatomy'), ''], ['House strengthened', g('house strengthened'), ''], ['House weakened', g('house weakened'), '']]
    for x in f[1:]: x[2] = x[2] or f"Greer, Earth Divination, Earth Magic, p. {a.get('planet', ('', ''))[1]}"
    pattern = '; '.join(f"row {j + 1}: {'one stone' if d == 1 else 'two stones side by side'}" for j, d in enumerate(dots))
    card('figures', i, name, g('translation'), f, f"a tray of raked earth seen from above at a slight angle, in it the figure marked with exactly {sum(dots)} round river stones in four rows from top to bottom ({pattern}); round the tray, the figure's image: {g('image').lower()}", '',
         [f"{METAL.get(g('planet'), 'bronze')} worked small", f"a sign of {g('outer element').lower() or 'earth'}: {dict(Fire='a flame', Water='a cup of water', Air='a feather', Earth='a clod with a seed').get(g('outer element'), 'a stone')}", 'a staff for marking the earth', 'a small heap of the same river stones'],
         f"{g('colour').lower() or 'earth brown'}, with bronze and ochre", ['figure name', 'planet', 'sign', 'element'])

# ---- VI. THE DECK OF ALL KEYS: one deck that stacks every system on its shared ground. A new arrangement, the app's own; every line on a card is from a source.
# 72 Gates (each five degrees of the zodiac), 7 Planets, 5 Elements, 10 Spheres = 94 cards.
SIGNROW = dict(zip(SIGNS, ['15', '16', '17', '18', '19', '20', '22', '24', '25', '26', '28', '29'])); PLANETROW = {'Saturn': '32', 'Jupiter': '21', 'Mars': '27', 'Sun': '30', 'Venus': '14', 'Mercury': '12', 'Moon': '13'}
ELROW = {'Fire': '31', 'Water': '23', 'Air': '11', 'Earth': '32 bis', 'Spirit': '31 bis'}
hs = collections.defaultdict(dict); [hs[sg].__setitem__(k, v) for sg, k, v in c.execute("select sign,key,value from hell_sign")]
geo_by_sign = collections.defaultdict(list); [geo_by_sign[dict((k, v) for k, v, pg in json.loads(a)).get('sign', '')].append(nm) for nm, a in c.execute("select name,attrs from geo_figure order by seq")]
latin = lambda v: clean(re.sub(r'[\u0590-\u05ff]+', '', re.sub(r'\(\s*\d+\s*\)', '', v or '')))   # 777's Hebrew was decoded from a font and is unchecked: the Latin form only
def row777(key, cols):
    r = T[key]; return [[title, clean(r[col][0]) if col not in HEB else latin(r[col][0]), f"777 col. {col}, p. {r[col][1]}"] for col, title in cols if col in r and clean(r[col][0]) and 'Triplicity' not in r[col][0]]
HEB = {'II', 'V', 'VI', 'LVI', 'LVII', 'LIX', 'LX', 'LXI', 'LXIII', 'LXIV', 'LXVI', 'LXVII', 'LXXVIII', 'LXXIX', 'LIV', 'LXXXIV', 'LXXXV', 'LXXXVI'}
COMMON = [('XIV', 'Tarot'), ('XV', 'King scale'), ('XVI', 'Queen scale'), ('XVII', 'Emperor scale'), ('XVIII', 'Empress scale'), ('XIX', 'Egyptian gods'), ('XXXIV', 'Greek gods'), ('XXXV', 'Roman gods'), ('XXII', 'Hindu deities'), ('XXXVIII', 'Animals'), ('XXXIX', 'Plants'), ('XL', 'Stones'),
          ('XLI', 'Magical weapons'), ('XLII', 'Perfumes'), ('XLV', 'Magical power'), ('XLIX', 'Lineal figure'), ('L', 'Virtue or vice')]
first = lambda key, col: next((x.split('(')[0].strip(' []') for x in clean(T[key].get(col, ('', ''))[0]).split(',') if 'enstrual' not in x and x.strip(' []')), '')
for q in range(72):
    s = SIGNS[q // 6]; d = q // 2; k = d % 3 + 1; lo = (q % 6) * 5; fc = faces[(s, str(k))] if (s, str(k)) in faces else faces[(s, k)]; st = streams[(s, k)]; ruler = fc['ruler (Chaldean order, Picatrix 2.11)'][0]; pic = clean(fc['decan image (Picatrix 2.11)'][0]); agr = clean(st.get('Agrippa', ('', '', ''))[2])
    gdn = (q - 24) % 72 + 1; skn = q + 1; g = goe[skn]; gname = re.sub(r'\s+or$', '', g['name (Wierus spelling, variants in brackets)'][0].split('[')[0].strip()); look = clean(g.get('evocatory appearance', ('', ''))[0])
    ms = sorted({int((q * 5 + x) // (360 / 28)) + 1 for x in (0.01, 4.99)}); key = SIGNROW[s]; letter = tree[('path', int(key))][0]
    f = [['Gate', f"{lo}° to {lo + 5}° {s}: the {'first' if q % 2 == 0 else 'second'} half of its {['first', 'second', 'third'][k - 1]} face", ''], ['Sign', f"{s}: {hs[s].get('triplicity element', '')}, {hs[s].get('quadruplicity', '').split(' (')[0]}; house of {hs[s].get('domicile lord', '')}" + (f"; exaltation of {hs[s]['exaltation'].split(' (')[0]}" if hs[s].get('exaltation') else ''), 'Brennan, Hellenistic Astrology, as the sign table holds it'],
         ['Lord of the face', f"{ruler} (Chaldean order); {fc.get('adorugen ruler (triplicity order, Picatrix 2.12)', ('', ''))[0]} (triplicity order)", 'Picatrix 2.11-12'], ['Image of the face (Picatrix)', pic, f"Picatrix 2.11, p. {fc['decan image (Picatrix 2.11)'][1]}"], ['Image of the face (Agrippa)', agr, 'Agrippa II.37, as the decan table holds it'],
         ['Meaning of the face', clean(fc.get('decan meaning (Picatrix 2.11)', ('', ''))[0]), 'Picatrix 2.11'], ['Small card', minor(d), 'Golden Dawn, Book T'], ['Letter of the sign', f"{letter} (key {key})", '777 col. II'],
         ['Angel of these five degrees (Golden Dawn, from 0° Leo)', f"{ang[gdn]['angel name'][0]} (Name {gdn} of the 72): {clean(ang[gdn].get('characteristics', ('', ''))[0]).split(';')[0].lower()}; Psalm {psa.get(gdn, {}).get('Psalm verse reference (KJV numbering)', ('', ''))[0]}", 'Book T order; names and natures of Skinner A24, A25'],
         ['Angel of these five degrees (Skinner\'s table, from 0° Aries)', f"{ang[skn]['angel name'][0]} (Name {skn} of the 72): {clean(ang[skn].get('characteristics', ('', ''))[0]).split(';')[0].lower()}; Psalm {psa.get(skn, {}).get('Psalm verse reference (KJV numbering)', ('', ''))[0]}", 'Skinner A24, A25'],
         ['Spirit under that Name (Rudd)', f"{gname}, {g.get('rank', ('', ''))[0]} of {g.get('planet', ('', ''))[0]}: {look.rstrip('.').lower()}; {clean(g.get('powers & attributes', ('', ''))[0]).rstrip('.').lower()}", 'Skinner M15'],
         ['Mansion of the Moon', '; '.join(f"{m}. {clean(man[m].get(('Picatrix', 'name'), ('', ''))[0])}: {clean(man[m].get(('Picatrix', 'workings (beneficial) - Picatrix 1.4'), ('', ''))[0])}" for m in ms), 'Picatrix 1.4'], ['Figure of geomancy', ' and '.join(geo_by_sign.get(s, [])), 'Greer, Earth Divination, Earth Magic']] + row777(key, COMMON)
    scene = (f"a tall gate of carved stone in {clean(T[key].get('XV', ('gold', ''))[0]).lower()} light, with the {first(key, 'XXXVIII').lower() or 'beast of the sign'} carved large on its lintel; in the open gate stands the figure of this face as the Picatrix gives it: {pic}; above the gate hovers a calm robed angel with two wings, "
             f"one hand raised; {first(key, 'XXXIX').lower() or 'a green plant'} grows at the foot of the gate; a {'waxing' if q % 2 == 0 else 'full'} Moon low in the sky")
    card('keys', q + 1, f"{s} {lo}°", f"{ang[gdn]['angel name'][0]} · {minor(d)}", f, scene, f"held within a ring of {METAL.get(g.get('planet', ('', ''))[0], 'brass')} on dark water, still: {look[:200].rstrip('.') if len(look) >= 25 else 'a veiled crowned figure of ' + METAL.get(g.get('planet', ('', ''))[0], 'brass')}",
         [f"{first(key, 'XL') or 'a clear stone'}, cut and set", f"{first(key, 'XLI').lower() or 'a wand'}", f"a censer of {first(key, 'XLII').lower() or 'incense'}", f"{METAL[ruler]} worked as the tool of {ruler}"],
         f"King scale {clean(T[key].get('XV', ('', ''))[0]).lower()} for the field, Queen scale {clean(T[key].get('XVI', ('', ''))[0]).lower()} for the frame enamel, {METAL[ruler]} for the fittings", ['gate and degrees', 'angel', 'small card', 'spirit'])
kam = {pl: (rows, pg) for pl, rows, pg in c.execute("select planet,rows,page from kamea")}; ent = collections.defaultdict(dict)
for nm, k2, v in c.execute("select e.name,a.key,a.value from attr a join entity e on e.id=a.entity_id"): ent[nm][k2] = v
olym = {pl: nm for nm, pl in c.execute("select name,planet from olympic")}
for i, pl in enumerate(['Saturn', 'Jupiter', 'Mars', 'Sun', 'Venus', 'Mercury', 'Moon']):
    key = PLANETROW[pl]; e = ent.get(pl, {}); order = len(kam[pl][0].split(' / ')) if pl in kam else 0
    f = [['Planet', f"{pl}: metal {METAL[pl]}; day {['Saturday', 'Thursday', 'Tuesday', 'Sunday', 'Friday', 'Wednesday', 'Monday'][i]}", ''], ['Letter', f"{tree[('path', int(key))][0]} (key {key})", '777 col. II'],
         ['Square', f"{order} by {order}; each line adds to {e.get('agrippa_table_line', '')}; the whole to {e.get('agrippa_table_total', '')}" if order else '', f"Agrippa II.22, p. {e.get('agrippa_table_pages', '')}"], ['When fortunate, its table gives', e.get('agrippa_table_fortunate', ''), f"Agrippa II.22, p. {e.get('agrippa_table_pages', '')}"],
         ['Intelligence', latin(T[key].get('CXCIV', ('', ''))[0]), '777 col. CXCIV'], ['Spirit', latin(T[key].get('CXCIII', ('', ''))[0]), '777 col. CXCIII'], ['Olympic spirit', olym.get(pl, ''), 'Arbatel'], ['Orphic hymn', e.get('Orphic hymn', ''), 'Dunn, The Orphic Hymns'], ['Incense', e.get('Incense', ''), 'the planet page of the app'],
         ['Vowel', e.get('Greek vowel to tone', ''), 'the planet page of the app']] + row777(key, COMMON)
    card('keys', 73 + i, pl, f"{METAL[pl]} · {tree[('path', int(key))][0]}", f, f"the realm of {pl}: the god-form {first(key, 'XXXV') or first(key, 'XXXIV')} enthroned under a canopy of {METAL[pl]}, with the {first(key, 'XXXVIII').lower() or 'beast'} at the feet and {first(key, 'XXXIX').lower() or 'the plant of the planet'} growing round the throne; behind, a floor of exactly {order} by {order} plain square tiles with no marks on them", '',
         [f"{first(key, 'XL') or 'a stone'}, cut and set", f"{first(key, 'XLI').lower() or 'a wand'}", f"a censer of {first(key, 'XLII').lower() or 'incense'}", f"a bar of {METAL[pl]}"], f"King scale {clean(T[key].get('XV', ('', ''))[0]).lower()}, Queen scale {clean(T[key].get('XVI', ('', ''))[0]).lower()}, {METAL[pl]}", ['planet', 'letter', 'square', 'intelligence'])
ELCOLS = [('LV', 'Sense'), ('LVII', 'Quarter'), ('LIX', 'Archangel'), ('LX', 'Ruler'), ('LXI', 'Angel'), ('LXII', 'King of the elemental spirits'), ('LVIII', 'Supreme elemental king'), ('LXIII', 'World'), ('LXVII', 'Part of the soul'), ('LXVIII', 'Demon king'), ('LXX', 'Point of the pentagram'), ('LXXV', 'Tattwa'), ('LVI', 'River')]
for i, el in enumerate(['Fire', 'Water', 'Air', 'Earth', 'Spirit']):
    key = ELROW[el]; f = [['Element', el, ''], ['Letter', f"{latin(T[key].get('II', ('', ''))[0])} (key {key})", '777 col. II']] + row777(key, ELCOLS + COMMON)
    card('keys', 80 + i, el, clean(T[key].get('LXXV', ('', ''))[0]).split('—')[0], f, f"the kingdom of {el.lower()}: " + dict(Fire='a desert of red rock under a noon sun, a salamander in a standing flame', Water='a deep sea-cave at dusk, an undine rising from a still pool', Air='a mountain summit in a morning wind, a sylph in the moving clouds', Earth='a cavern of roots and ore at midnight, a gnome beside a seam of gold', Spirit='a round temple open to the stars, an egg of light above an empty altar')[el] + f"; the {first(key, 'XXXVIII').lower() or 'beast'} keeps the place", '',
         [f"{first(key, 'XL') or 'a stone'}", f"{first(key, 'XLI').lower() or 'a weapon'}", f"a censer of {first(key, 'XLII').lower() if 'No attribution' not in first(key, 'XLII') else 'clear smoke'}", f"{first(key, 'XXXIX').lower() or 'a plant'}"], f"King scale {clean(T[key].get('XV', ('', ''))[0]).lower()}, Queen scale {clean(T[key].get('XVI', ('', ''))[0]).lower()}", ['element', 'quarter', 'archangel', 'tattwa'])
SPH = [('LXXXV', 'Angels of Briah'), ('LXXXVI', 'Choir of angels'), ('VII', 'Heaven'), ('XXI', 'The Perfected Man')]
for n in range(1, 11):
    old = next(x for x in cards if x['deck'] == 'tree' and x['n'] == n); extra = row777(str(n), SPH)
    card('keys', 84 + n, old['title'], old['sub'], old['fields'] + extra, old['scene'], '', old['corners'], old['colours'], old['plaques'])


# ---- VII. the Stones (Cunningham) and VIII. the Runes as Blum gives them: decks from books mined on 23 December 2026
REC = '/home/claude/archive/mining/records/agent/'; import os
if os.path.exists(REC + 'ARCHIVE-BOOK-HRB-0003.json'):
    E = collections.OrderedDict()
    for x in json.load(open(REC + 'ARCHIVE-BOOK-HRB-0003.json'))['correspondences']: E.setdefault(x['entity'], {})[x['key']] = (clean(str(x['value'])), str(x['page']))
    CU = "Cunningham, Encyclopedia of Crystal, Gem and Metal Magic"; TOK = dict(Fire='a small flame in a bronze bowl', Water='a shell cup of clear water', Air='a single white feather', Earth='a clod of dark earth with a seed', Akasha='a small clear sphere')
    stones = [(e, v) for e, v in E.items() if ('powers' in v or 'powers and uses' in v) and not e.endswith(' stones')]
    for i, (e, v) in enumerate(stones, 1):
        g = lambda k: v.get(k, ('', ''))[0]; pg = lambda k: f"{CU}, p. {v[k][1]}" if k in v else ''
        f = [[lab, g(k), pg(k)] for k, lab in [('energy', 'Energy'), ('planet', 'Planet'), ('element', 'Element'), ('deity', 'Deity'), ('powers', 'Powers'), ('powers and uses', 'Powers and uses'), ('magical uses (author order)', 'How it is used'), ('magical/ritual lore', 'Lore'), ('folk names', 'Folk names'),
             ('associated metal/stone/herb', 'Goes with'), ('table: magical intention', 'Listed under the intention'), ('table: magical substitute', 'May stand in for'), ('table: birthstone', 'Birthstone of'), ('table: candle colour', 'Candle colour'), ('divinatory meaning', 'In divination')]]
        pw = [x.strip().lower() for x in (g('powers') or g('powers and uses')).split(',')][:3]; el = g('element').split(',')[0].strip()
        card('stones', i, e, (g('planet').split(',')[0].strip() + ' · ' + el).strip(' ·'), f, f"one piece of {e.lower()} rough as it comes from the earth and one piece cut and polished, side by side on a slab of pale stone under clear morning light, every colour and band of the mineral true to nature; behind them, small and quiet, three tokens of what the stone is used for: {'; '.join(pw) or 'its powers'}", '',
             [TOK.get(el, 'a small clear sphere'), 'a plain ring setting with no stone in it', 'a folded cloth of undyed linen', f"a small bar of {METAL.get(g('planet').split(',')[0].strip(), 'bronze')}"], f"the stone's own colours, set against pale limestone and {('warm gold' if g('energy').startswith('Proj') else 'cool silver')}", ['stone', 'planet', 'element', 'energy'])
if os.path.exists(REC + 'ARCHIVE-BOOK-NOR-0025.json'):
    BL = "Blum, The New Book of Runes"
    for x in json.load(open(REC + 'ARCHIVE-BOOK-NOR-0025.json'))['runes']:
        f = [['Rune', f"{x['name_as_printed']}" + (f" ({x.get('pronunciation')})" if x.get('pronunciation') else ''), f"{BL}, p. {x['page']}"], ['Stave', x.get('glyph_builder_mapping') or '', 'the Unicode rune of that name'], ['Blum\'s title', x.get('keyword_title', ''), f"{BL}, p. {x['page']}"], ['Upright', x.get('upright', ''), f"{BL}, p. {x['page']} (restated)"],
             ['Reversed', x.get('reversed', ''), f"{BL}, p. {x['page']} (restated)"], ['Can be reversed', 'yes' if x.get('reversible') else 'no: it reads the same both ways', ''], ['Family', x.get('aett', ''), BL], ['Older meaning of the name', x.get('traditional_meaning_table', ''), BL],
             ['Place', f"{x['blum_order']} of 25 in Blum's own order, which is not the order of the Elder Futhark" + ('. The blank rune is his addition; no old rune row has one' if 'lank' in x['name_as_printed'] else ''), f"{BL}, pp. 7, 20-22"]]
        card('runes', x['blum_order'], x['name_as_printed'], x.get('keyword_title', ''), f, f"one smooth oval river stone, palm-sized, lying on moss beside running water in northern light; its upper face is perfectly plain, flat and empty (the app cuts the stave there); around it the land speaks of the rune's title, {x.get('keyword_title', '').lower()}", '',
             ['a small leather bag, closed', 'a knife with a plain horn handle', 'a sprig of birch', 'a white cloth, folded'], 'grey stone, moss green, cold water and one line of red ochre', ['rune name', 'title', 'family', 'place'])

json.dump({'decks': {'names': 'The Seventy-two Names', 'faces': 'The Thirty-six Faces', 'mansions': 'The Twenty-eight Mansions', 'tree': 'The Tree of Life', 'figures': 'The Sixteen Figures', 'keys': 'The Deck of All Keys', 'stones': 'The Stones', 'runes': 'The Runes'}, 'cards': cards}, open(out_json, 'w'), ensure_ascii=False)

# ---------------- the prompt packs
DECK = {'names': ('THE SEVENTY-TWO NAMES', 'lapis and gold with white enamel', 'N'), 'faces': ('THE THIRTY-SIX FACES', 'gold with enamel of the sign\'s colour', 'F'), 'mansions': ('THE TWENTY-EIGHT MANSIONS', 'silver and moonstone on midnight blue', 'M'),
        'tree': ('THE TREE OF LIFE', 'gold with enamel of the Queen scale colour named in the line', 'T'), 'figures': ('THE SIXTEEN FIGURES', 'bronze and ochre', 'G'), 'stones': ('THE STONES', 'pale gold with enamel of the stone\'s own colour', 'S'), 'runes': ('THE RUNES', 'grey iron and silver knotwork', 'R'), 'keys': ('THE DECK OF ALL KEYS', 'gold with enamel of the Queen scale colour named in the line, set with the stone named in the first corner', 'K')}
def line(cd, i):
    t = f"{i:02d}. {DECK[cd['deck']][2]}{cd['n']:02d} {cd['title']} [9:16] MAIN WINDOW: {cd['scene']}."
    if cd['below']: t += f" LOWER PANEL: {cd['below']}."
    t += f" CORNERS, one thing in each: {'; '.join(cd['corners'])}. COLOURS: {cd['colours']}."; return re.sub(r'\s+', ' ', t)
def packs(ORDER, flow_name, free_name, what):
    HEAD = open(__file__.replace('gen_oracle.py', 'oracle_head.txt')).read()
    order = [x for d in (ORDER or ('names', 'faces', 'mansions', 'tree', 'figures')) for x in cards if x['deck'] == d]; B = [order[i:i + 20] for i in range(0, len(order), 20)]
    body = []
    for bi, b in enumerate(B, 1):
        decks = sorted({DECK[x['deck']][0] for x in b}, key=lambda s: [v[0] for v in DECK.values()].index(s))
        body.append(f"\nBATCH O{bi:02d}  ({len(b)})  {' and '.join(decks)}\n" + '\n'.join(f"FRAME for {DECK[d][0]}: {DECK[d][1]}." for d in DECK if DECK[d][0] in decks) + '\n' + '\n'.join(line(x, i) for i, x in enumerate(b, 1)))
    open(f"{ship}/{flow_name}", 'w').write(HEAD.replace('{N}', str(len(order))).replace('{B}', str(len(B))).replace('{WHAT}', what) + '\n'.join(body) + '\n')
    STYLE = "Tall ornate oracle card, 9:16, painted as one sacred visionary masterwork in oil and real gold leaf, maximal ornament, hyperreal detail, deep jewel colours. Engraved {frame} frame. One plain flat empty plaque across the top and three plain flat empty round medallions in a band at the bottom. Absolutely no text, letters, numbers or symbols anywhere."
    short = []
    for bi, b in enumerate(B, 1):
        short.append(f"\nBATCH S{bi:02d}  ({len(b)})")
        for i, x in enumerate(b, 1):
            s = f"{i:02d}. {DECK[x['deck']][2]}{x['n']:02d} {x['title']} :: " + STYLE.format(frame=DECK[x['deck']][1].split(' named')[0]) + f" Scene: {(SHORT.get(x['id']) or x['scene'][:330]).rstrip(' ,;')}." + (f" Small lower panel: {x['below'][:120].rstrip(' ,;')}." if x['below'] else '') + f" Corners: {'; '.join(k[:48] for k in x['corners'])}. Colours: {x['colours'][:110]}."
            short.append(re.sub(r'\s+', ' ', s))
    open(f"{ship}/{free_name}", 'w').write(open(__file__.replace('gen_oracle.py', 'oracle_free_head.txt')).read().replace('{N}', str(len(order))).replace('{B}', str(len(B))).replace('{WHAT}', what) + '\n'.join(short) + '\n')
    print(len(cards), 'cards', collections.Counter(x['deck'] for x in cards), len(B), 'batches', 'longest line', max(len(line(x, 1)) for x in cards), 'longest short', max(len(s) for s in short))

packs(('names', 'faces', 'mansions', 'tree', 'figures'), 'Hyparxis_Oracle_FLOW_GEMINI.txt', 'Hyparxis_Oracle_FREE_SITES.txt', 'Five decks: the Seventy-two Names, the Thirty-six Faces, the Twenty-eight Mansions, the Tree of Life, the Sixteen Figures.')
packs(('keys',), 'Hyparxis_Oracle_ALL_KEYS_FLOW_GEMINI.txt', 'Hyparxis_Oracle_ALL_KEYS_FREE_SITES.txt', 'One deck, the Deck of All Keys: 72 Gates of five degrees each, the 7 Planets, the 5 Elements and the 10 Spheres. Each card stacks every system that shares its ground.')
packs(('stones', 'runes'), 'Hyparxis_Oracle_STONES_RUNES_FLOW_GEMINI.txt', 'Hyparxis_Oracle_STONES_RUNES_FREE_SITES.txt', 'Two decks from books read on 23 December: the Stones (Cunningham) and the Runes as Blum gives them.')
