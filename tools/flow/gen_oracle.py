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
def clean(v): return re.sub(r'\s+', ' ', re.sub(r'\[\[.*?\]\]', '', v or '')).strip(' ,;')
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
json.dump({'decks': {'names': 'The Seventy-two Names', 'faces': 'The Thirty-six Faces', 'mansions': 'The Twenty-eight Mansions', 'tree': 'The Tree of Life', 'figures': 'The Sixteen Figures'}, 'cards': cards}, open(out_json, 'w'), ensure_ascii=False)

# ---------------- the prompt packs
DECK = {'names': ('THE SEVENTY-TWO NAMES', 'lapis and gold with white enamel', 'N'), 'faces': ('THE THIRTY-SIX FACES', 'gold with enamel of the sign\'s colour', 'F'), 'mansions': ('THE TWENTY-EIGHT MANSIONS', 'silver and moonstone on midnight blue', 'M'),
        'tree': ('THE TREE OF LIFE', 'gold with enamel of the Queen scale colour named in the line', 'T'), 'figures': ('THE SIXTEEN FIGURES', 'bronze and ochre', 'G')}
def line(cd, i):
    t = f"{i:02d}. {DECK[cd['deck']][2]}{cd['n']:02d} {cd['title']} [9:16] MAIN WINDOW: {cd['scene']}."
    if cd['below']: t += f" LOWER PANEL: {cd['below']}."
    t += f" CORNERS, one thing in each: {'; '.join(cd['corners'])}. COLOURS: {cd['colours']}."; return re.sub(r'\s+', ' ', t)
HEAD = open(__file__.replace('gen_oracle.py', 'oracle_head.txt')).read()
order = [x for d in ('names', 'faces', 'mansions', 'tree', 'figures') for x in cards if x['deck'] == d]; B = [order[i:i + 20] for i in range(0, len(order), 20)]
body = []
for bi, b in enumerate(B, 1):
    decks = sorted({DECK[x['deck']][0] for x in b}, key=lambda s: [v[0] for v in DECK.values()].index(s))
    body.append(f"\nBATCH O{bi:02d}  ({len(b)})  {' and '.join(decks)}\n" + '\n'.join(f"FRAME for {DECK[d][0]}: {DECK[d][1]}." for d in DECK if DECK[d][0] in decks) + '\n' + '\n'.join(line(x, i) for i, x in enumerate(b, 1)))
open(f"{ship}/Hyparxis_Oracle_FLOW_GEMINI.txt", 'w').write(HEAD.replace('{N}', str(len(order))).replace('{B}', str(len(B))) + '\n'.join(body) + '\n')
STYLE = "Tall ornate oracle card, 9:16, painted as one sacred visionary masterwork in oil and real gold leaf, maximal ornament, hyperreal detail, deep jewel colours. Engraved {frame} frame. One plain flat empty plaque across the top and three plain flat empty round medallions in a band at the bottom. Absolutely no text, letters, numbers or symbols anywhere."
short = []
for bi, b in enumerate(B, 1):
    short.append(f"\nBATCH S{bi:02d}  ({len(b)})")
    for i, x in enumerate(b, 1):
        s = f"{i:02d}. {DECK[x['deck']][2]}{x['n']:02d} {x['title']} :: " + STYLE.format(frame=DECK[x['deck']][1].split(' named')[0]) + f" Scene: {(SHORT.get(x['id']) or x['scene'][:330]).rstrip(' ,;')}." + (f" Small lower panel: {x['below'][:120].rstrip(' ,;')}." if x['below'] else '') + f" Corners: {'; '.join(k[:48] for k in x['corners'])}. Colours: {x['colours'][:110]}."
        short.append(re.sub(r'\s+', ' ', s))
open(f"{ship}/Hyparxis_Oracle_FREE_SITES.txt", 'w').write(open(__file__.replace('gen_oracle.py', 'oracle_free_head.txt')).read().replace('{N}', str(len(order))).replace('{B}', str(len(B))) + '\n'.join(short) + '\n')
print(len(cards), 'cards', collections.Counter(x['deck'] for x in cards), len(B), 'batches', 'longest line', max(len(line(x, 1)) for x in cards), 'longest short', max(len(s) for s in short))
