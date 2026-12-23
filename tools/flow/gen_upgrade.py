"""The upgrade commission: a better version of every picture the app already draws, new dragons, and one wide scene for each tool. One text file in batches of 20.
usage: python3 -I tools/flow/gen_upgrade.py <out.txt> <out.json>    File names: up__<name> takes the old picture's place (ui Upgrades.kt); dragon__ and scene__ are new."""
import json, re, sys, os
R = '/home/claude/magnum/'; A = R + 'ui/src/main/assets/art/'; PM = '/home/claude/archive/media/painted/prompts_'
IDX = json.load(open(A + 'painted2.json'))['pictures']; MAN = json.load(open(A + 'manifest.json')); H = os.path.dirname(os.path.abspath(__file__))
P = {}
for f in ('samples3', 'great', 'batch3', 'batch2'):
    for x in json.load(open(PM + f + '.json')): P[x['key']] = x['prompt']
def shown(k):
    m = re.search(r'showing: (.*?)\.? No letters', P.get(k, ''), re.S); s = m.group(1) if m else ''
    s = re.sub(r'\(shown as [^)]*\)', '', s); s = re.sub(r', a single talismanic figure', '', s); s = re.sub(r', a small talisman figure', '', s)
    return re.sub(r'\s+', ' ', s).strip()
PLANETS = {  # metal, stones, plants, beasts, colours: the common Renaissance attributions (Agrippa, Three Books, I.23-29)
 'Saturn': ('blackened lead', 'onyx and jet', 'cypress and yew', 'raven and tortoise', 'black, indigo, bone, dull gold'),
 'Jupiter': ('polished tin', 'sapphire and amethyst', 'oak and olive', 'eagle and stag', 'royal blue, violet, pearl white'),
 'Mars': ('forged iron', 'garnet and bloodstone', 'thistle and nettle', 'wolf and hawk', 'scarlet, iron grey, ember orange'),
 'Sun': ('red gold', 'topaz and chrysolite', 'laurel and sunflower', 'lion and cock', 'gold, amber, white fire'),
 'Venus': ('rosy copper', 'emerald and turquoise', 'rose and myrtle', 'dove and swan', 'emerald, rose, sea green, copper'),
 'Mercury': ('quicksilver', 'agate and opal', 'hazel and fern', 'ibis and fox', 'opal, saffron, violet, silver'),
 'Moon': ('fine silver', 'moonstone and pearl', 'willow and white poppy', 'heron and hare', 'silver, deep teal, midnight blue')}
CH = ['Saturn', 'Jupiter', 'Mars', 'Sun', 'Venus', 'Mercury', 'Moon']
SIGNS = ['aries', 'taurus', 'gemini', 'cancer', 'leo', 'virgo', 'libra', 'scorpio', 'sagittarius', 'capricorn', 'aquarius', 'pisces']
LAND = dict(aries='a red stone hillside in the first thunder of spring', taurus='a terraced valley of black earth and flowering orchards', gemini='a high colonnade open to wind on both sides', cancer='a sea cave with a moonlit pool',
 leo='a sun-struck court of golden stone at noon', virgo='a threshing floor among ripe wheat at harvest', libra='a marble bridge exactly between day and night', scorpio='a drowned crypt with green water', sagittarius='a wide steppe under racing clouds',
 capricorn='a black mountain stair in snow', aquarius='a terrace above the clouds beside a falling stream', pisces='the bed of a clear sea with light falling through waves')
VIEW = ['towering, seen from far below', 'face on and very near, filling the height', 'a small powerful silhouette in immense space', 'three-quarter turn, the cloak or wing sweeping the diagonal', 'striding out of deep perspective toward us', 'seen from high above on an inlaid floor',
 'in stern profile against a great disc of light', 'rising out of smoke, water or earth', 'seen through a dark foreground of leaves and carved stone', 'seated, monumental, lit from one side', 'turning away, face caught in a mirror of polished metal']
TECH = ['transparent oil glazes over burnished shell gold', 'hyperreal sculpture in polychrome alabaster and inlaid hard stone', 'visionary painting with jewel-exact layered colour', 'sfumato flesh and razor-sharp goldsmith work together', 'champlevé enamel and chased metal, photographed as a real object the size of a cathedral door',
 'egg tempera hatching on incised gold with deep modern light', 'carved lapis relief with moving water light', 'stained glass and real architecture lit from behind', 'engraving-fine line under luminous watercolour', 'silk and gold thread so fine it reads as paint', 'mosaic of glass and gold with atmospheric depth', 'bronze, patina and living flowers', 'pietra dura landscape that opens into real space']
CHORD = ['obsidian, vermilion, old gold, violet', 'emerald, turquoise, pearl, copper', 'sapphire, ice white, rose quartz', 'indigo, electric silver, saffron', 'amber, moss, garnet, honey', 'blood orange, black, ivory', 'amethyst, silver, deep teal', 'lapis, brass, cream, scarlet', 'ivory, aurora green, magenta, frost', 'charcoal, ember, peacock blue', 'plum, moon white, chartreuse', 'midnight, opal, coral, gold', 'malachite, bone, crimson']
DEEP = ['the same subject repeated tiny in a reflection', 'a second face made by the gaps between branches', 'a constellation of drilled pearls behind the head', 'an eye formed by the nested arches', 'roots below that mirror the branches above', 'smaller figures carved inside the carving', 'a spiral stair hidden in the folds of cloth', 'seven small lights placed from low to high', 'a serpent made only of light and shadow',
 'four corners each ruled by one element: flame, water, wind-blown leaf, crystal', 'a far city seen through a jewel', 'feathers whose barbs are tiny flames', 'a skull-shaped shadow balanced by an egg-shaped light', 'an infinite corridor inside one gem', 'the phases of the Moon as twelve pearls', 'a tree whose fruits are small worlds', 'a labyrinth in the paving']
VIEWP = ['wide and low, the floor running to a far vanishing point', 'from high above, like a map of itself', 'close on the main object, the space opening behind it', 'through a dark doorway', 'along one strong diagonal', 'mirrored in still water', 'from below, looking up into the vault', 'exactly frontal and symmetrical, then broken by one living thing', 'through a veil of smoke or leaves', 'over the shoulder of a great dark foreground form']
TECHP = [t for t in ['transparent oil glazes over burnished shell gold', 'a large-format photograph of a real miniature world built by goldsmiths', 'visionary painting with jewel-exact layered colour', 'egg tempera hatching on incised gold with deep modern light', 'stained glass and real architecture lit from behind', 'engraving-fine line under luminous watercolour', 'mosaic of glass and gold with atmospheric depth', 'pietra dura landscape that opens into real space', 'hyperreal alabaster, bronze and water', 'silk and gold thread so fine it reads as paint', 'lacquer, mother of pearl and gold dust']]
LIGHT = ['raking dawn', 'one low flame', 'moonlight through water', 'storm light with one shaft of sun', 'furnace glow from below', 'an aurora', 'the white ring of an eclipse', 'blue hour with one lamp', 'noon through alabaster', 'starlight on snow']
J, seen = [], set()
def add(f, ar, s, g, kind='picture', w=1, plan=None, n=None, colours='', place='', free=True, extra=''):
    thing = f.startswith(('scene__', 'up__tile', 'up__practice', 'up__hall', 'up__great', 'dragon__')); vw = VIEWP if thing else VIEW; tc = TECHP if thing else TECH
    assert f not in seen, f; seen.add(f); i = len(J); s = s.strip().rstrip('.')
    if free: s += (f'. Place: {place}' if place else '') + f'. View: {vw[i % len(vw)]}. Made as: {tc[i % len(tc)]}' + ('' if place and 'Moon' not in place else f'. Light: {LIGHT[(i * 3) % 10]}')
    if plan: m = PLANETS[plan]; s += f'. Woven in for {plan}: {m[0]}, {m[1]}, {m[2]}, {m[3]}'; colours = colours or m[4]
    elif free and not colours: colours = CHORD[i % len(CHORD)]
    if colours: s += f'. Colours: {colours}'
    if free: s += f'. Hidden layer: {DEEP[i % 17]}'
    J.append(dict(file=f, ar=ar, s=s + (f'. {extra}' if extra else ''), g=g, kind=kind, w=w))
SOFT = lambda s: re.sub(r"the lord's name on his chest", 'a plain gold band on his chest', re.sub(r'\bsigil\b', 'disc', s)) if ('sigil' in s or "lord's name" in s) else re.sub(r'\b(\w+) sigil\b', r'\1 disc', s).replace("the mansion's name on its side", 'a plain band on its side').replace('silver sigil', 'silver disc').replace('zinc sigil', 'zinc disc').replace(' god ,', ' god,').replace('with a bloody neck', 'severed and calm, a thin red line at the neck, no gore').replace('head-cut man', 'headless robed man, no gore').replace('sacrificed god', 'dying and rising god')
# ---- 1. dragons ----
RING = 'one ring dragon biting its own tail, seen exactly flat from above as a perfect circle. The middle line of its body is a circle whose diameter is 80 percent of the picture width, centred exactly; the body is 13 percent of the width thick; the head is at the top, facing right. Nothing inside the ring and nothing outside it'
for p in CH:
    m = PLANETS[p]; add(f'dragon__ring-{p.lower()}', '1:1', f'{RING}. A living jewel: every scale is chased {m[0]}, set with {m[1]}, the spines are carved as {m[2]}, tiny {m[3]} hide among the scales, a gold collar at the throat, eyes that look back. Colours: {m[4]}', 'Dragons', 'cutout', free=False)
add('dragon__ring-seven', '1:1', RING + '. Its body passes through seven equal stretches of enamel and stone, in this order from the head: blackened lead with onyx, tin with sapphire, iron with garnet, gold with topaz, copper with emerald, quicksilver with opal, silver with moonstone. Gold spines, a jewelled collar, feather-fine engraving on every scale', 'Dragons', 'cutout', free=False)
RE = {'Saturn': 'a vast ancient dragon coiled round a leaning black tower in a snowfield of ash, wings folded like a mourner’s cloak', 'Jupiter': 'a storm dragon uncoiling through thunderheads above an oak-crowned mountain, lightning running along its ribs', 'Mars': 'a war dragon rising from a forge the size of a canyon, scales half molten',
 'Sun': 'a dragon of living gold circling the noon sun above a temple stair, its breath the corona', 'Venus': 'a dragon with petal-like fins asleep round a rose garden in a sunken lagoon, copper and emerald', 'Mercury': 'a slender feathered dragon with two heads that look at each other, twining up a crystal spire of mirrors', 'Moon': 'a pale sea dragon lifting the tide toward a huge low moon, pearls falling from its beard'}
for p in CH: add(f'dragon__realm-{p.lower()}', '3:4', f'the dragon of {p}: ' + RE[p], 'Dragons', plan=p)
for k, tr, s in [('apep', 'ancient Egyptian', 'the great serpent Apep rising from the dark river before the bow of the solar barque, a spear of light answering him'), ('mushussu', 'Babylonian', 'the mushussu, horned serpent head, lion forelegs, eagle hind legs and scorpion tail, walking alive out of a blue glazed gate'), ('tiamat', 'Mesopotamian', 'Tiamat as the salt sea itself taking the shape of a dragon under the first sky'),
 ('ladon', 'Greek', 'Ladon coiled in the tree of golden apples at the western edge of the world'), ('python', 'Greek', 'Python wound about the cleft of Delphi, vapour rising'), ('colchis', 'Greek', 'the sleepless dragon of Colchis guarding the golden fleece on an oak'), ('hydra', 'Greek', 'the Lernaean Hydra with exactly nine heads in a misted marsh'),
 ('fafnir', 'Norse', 'Fafnir asleep on red gold in a rock hall, breath frosting the metal'), ('jormungandr', 'Norse', 'Jormungandr circling the whole sea, the land of people tiny inside the ring'), ('nidhogg', 'Norse', 'Nidhogg gnawing at the root of the world ash in a well of cold mist'), ('y-ddraig', 'Welsh', 'the red dragon and the white dragon wrestling in an underground lake beneath a hill'),
 ('azure', 'Chinese', 'the Azure Dragon of the East, five-clawed, winding through spring rain clouds with the flaming pearl'), ('yellow', 'Chinese', 'the Yellow Dragon of the centre carrying a pattern of dots on its back out of a great river'), ('ryujin', 'Japanese', 'Ryujin the sea king below his coral palace holding the tide jewels'), ('druk', 'Himalayan', 'the thunder dragon among snow peaks, a jewel in each claw'),
 ('naga', 'Indian', 'Ananta with a thousand hoods as a canopy over the milk ocean'), ('quetzalcoatl', 'Mesoamerican', 'the Feathered Serpent descending a pyramid stair as light and shadow'), ('rainbow', 'Aboriginal Australian story, treated with great restraint', 'a rainbow serpent as a bend of light in a desert waterhole, no body markings, no sacred designs'),
 ('alchemy-wingless', 'European alchemical', 'the wingless dragon of fixed sulphur and the winged dragon of mercury biting each other’s tails'), ('alchemy-green', 'European alchemical', 'the green dragon dissolving in a glass vessel, gold rising from it'), ('peacock', 'European alchemical', 'a dragon whose opened wings are a peacock’s tail, every eye a small landscape'), ('michael', 'Christian', 'the archangel Michael standing over the dragon, calm, the scales level'),
 ('nehushtan', 'biblical', 'the bronze serpent lifted on a pole in the wilderness, people small below'), ('guardian', '', 'the dragon that guards this library, coiled round a tower of closed books, one eye open')]:
    add(f'dragon__{k}', '3:4', (f'{tr} tradition: ' if tr else '') + s, 'Dragons')
# ---- 2. one wide scene for each tool ----
KT = open(R + 'suite/src/main/kotlin/net/magnum/suite/Workshop.kt').read(); T = dict((a, (b, c)) for a, b, c in re.findall(r'Tool\("([a-z0-9]+)", "([^"]+)", "([^"]+)"', KT))
SC = json.load(open(H + '/scenes.json'))
for k, s in SC.items(): add(f'scene__{k}', '16:9', s, 'Tool scenes', w=1, extra='Keep the lowest quarter dark and simple, because the title sits there')
miss = [k for k in T if k not in SC]; assert not miss, miss
# ---- 3. everything painted ----
def rich(k, e):
    st = e['set']; s = SOFT(shown(k))
    if st == 'decans':
        i = SIGNS.index(e['sign'].lower()); pl = CH[(i * 3 + e['n'] - 1 + 2) % 7]; return dict(s=s, plan=pl, place=LAND[SIGNS[i]])
    if st == 'mansions': s = re.sub(r', worked in (.*)$', r'. The traditional material appears in the scene: \1', s); return dict(s=s, colours='silver, midnight blue and one warm colour of your choice', place='a night place under the Moon')
    if st == 'planet_images': return dict(s=s, plan=e['planet'])
    if st == 'behenian': return dict(s=s, place='a high observatory terrace, the one star huge and exact above')
    if k == 'hall_splash': return dict(s='the great gate of the temple library just opening at night, two colossal bronze leaves worked with every star and beast, one hair of gold light down the exact centre, stars above')
    if st == 'great': p = k.split('_')[1].capitalize(); return dict(s=f'the throne hall of {p}, the planet itself risen behind an empty throne, its creatures alive on the steps', plan=p)
    if st == 'tiles': return dict(s=s, extra='One object group filling 80 percent of the square, clear at thumbnail size')
    if st == 'practice': return dict(s=s, extra='Peaceful, no people')
    return dict(s=s)
FALL = {'shrine_hekate': 'the shrine of three-formed Hekate at a crossroads by night, torches, keys, a black dog, saffron cloth', 'shrine_djehuti': 'the sanctuary of ibis-headed Djehuti with palette and reed pen, lunar disc and crescent, a baboon beside him, papyrus columns, smooth walls without carving'}
ORDER = ['tiles', 'archangels', 'sephiroth', 'planet_images', 'great', 'neteru', 'orphic', 'hekate_month', 'mesopotamian', 'practice', 'extras', 'behenian', 'decans', 'mansions']
G = {'tiles': 'Tiles', 'archangels': 'Archangels', 'sephiroth': 'Sephiroth', 'planet_images': 'Images of the planets', 'great': 'Great planets', 'neteru': 'Neteru', 'orphic': 'Orphic shrines', 'hekate_month': 'Hekate', 'mesopotamian': 'Gods of Mesopotamia', 'practice': 'Daily practice', 'extras': 'Shrines', 'behenian': 'Behenian stars', 'decans': 'Decans', 'mansions': 'Mansions of the Moon'}
def folder(e): return e['path'].split('/')[1]
skipped = []
def paintings(which):
    for st in which:
        for k, e in sorted(IDX.items(), key=lambda x: (SIGNS.index(x[1]['sign'].lower()) if x[1].get('sign') else 0, x[1].get('n') or 0, x[0])):
            if folder(e) != st: continue
            e = dict(e, set=st); a = rich(k, e); a['s'] = a['s'] or FALL.get(k, '')
            if not a['s']: skipped.append(k); continue
            r = (e['w'] or 1) / (e['h'] or 1); ar = '1:1' if .9 < r < 1.1 else '3:4' if r < 1 else '4:3'
            s = a.pop('s'); add('up__' + k.replace('_', '-').lower(), ar, s, G[st], w={'tiles': 1}.get(st, 2 if st not in ('decans', 'mansions', 'behenian') else 3), **a)
paintings(['tiles'])
# ---- 4. the gilded parts ----
PIECE = json.load(open(H + '/pieces.json')); BASE = 'one whole object, seen straight on, '
for k, a in MAN['pieces'].items():
    f = 'up__pieces-' + k.replace('_', '-').lower(); r = a['w'] / a['h']; ar = '1:1' if .75 < r < 1.35 else '9:16' if r < .75 else '16:9'
    if k.startswith('letter_'):
        L = k[-1]; add(f, '1:1', f'a square illuminated initial: the one Latin capital letter {L}, readable at a glance, raised burnished gold, in deep relief on lapis; behind it a miniature paradise with one creature whose name begins with {L}, vines, gems, a hairline white pattern. The letter {L} is the only writing', 'Illuminated capitals', 'letter', free=False); continue
    if k.startswith('tex_'): add(f, '1:1', 'seamless surface: ' + PIECE[k], 'Materials', 'seamless', free=False); continue
    if k.startswith('zodiac_'):
        z = k[7:]; i = SIGNS.index(z); pl = ['Mars', 'Venus', 'Mercury', 'Moon', 'Sun', 'Mercury', 'Venus', 'Mars', 'Jupiter', 'Saturn', 'Saturn', 'Jupiter'][i]; m = PLANETS[pl]
        add(f, '1:1', f'{BASE}a round medallion in very high relief: {PIECE["z_" + z]}, breaking out over the rim; behind it, carved in lapis, {LAND[z]}; rim of {m[0]} with {m[1]}, garland of {m[2]}', 'Zodiac medallions', 'cutout', free=False); continue
    s = PIECE.get(k); assert s, k
    wide = '. A long thin ornament lying across the full width, everything else empty' if r > 4 else ''
    add(f, ar, BASE + s + wide, 'Gilded parts', 'cutout', free=False)
for k, a in MAN['medallions'].items():
    if not k.startswith('painted_'): continue
    q = k[8:]
    if q.capitalize() in PLANETS: m = PLANETS[q.capitalize()]; s = f'a round planetary medallion for {q.capitalize()} in {m[0]}: {m[3]} among {m[2]} in very high relief round a domed centre of {m[1]}, granulated rim, no planetary sign'
    else: s = {'air': 'a round medallion of Air: an eagle wheeling in carved cloud, pale yellow enamel, rock crystal', 'fire': 'a round medallion of Fire: a salamander in living flame, red enamel, fire opals', 'water': 'a round medallion of Water: a dolphin in a carved wave, deep blue enamel, pearls', 'earth': 'a round medallion of Earth: a bull among wheat and crystal, green and russet enamel, moss agate'}[q]
    add('up__medallions-' + k.replace('_', '-'), '1:1', BASE + s, 'Medallions', 'cutout', free=False)
WIN = json.load(open(H + '/plates.json'))
for k, a in MAN['plates'].items():
    l, t, r, b = a['hole']; q = a['w'] / a['h']; ar = '3:4' if q < .9 else '4:3'
    sh = 'round or oval' if a['shape'] == 'round' else 'rectangular'
    add('up__plates-' + k.replace('_', '-'), ar, f'a sumptuous upright frame filling the whole picture edge to edge, seen exactly straight on: {WIN[k]}. In it one {sh} opening, {round((r - l) * 100)} percent of the width wide and {round((b - t) * 100)} percent of the height tall, its centre {round((l + r) * 50)} percent across and {round((t + b) * 50)} percent down. Fill the opening with one perfectly flat pure magenta, no shadow in it. No magenta anywhere else', 'Great frames', 'window', free=False)
paintings([x for x in ORDER if x != 'tiles'])
# ---- write ----
KIND = {'picture': '', 'cutout': 'transparent background', 'letter': 'one letter only', 'seamless': 'seamless material', 'window': 'magenta opening'}
J.sort(key=lambda j: j['w']); B = [J[i:i + 20] for i in range(0, len(J), 20)]
o = open(H + '/upgrade_head.txt').read().replace('{N}', f'{len(J):,}').replace('{B}', str(len(B)))
for n, b in enumerate(B, 1):
    o += f'\nBATCH U{n:02d}  ({len(b)} pictures)\n'
    for i, j in enumerate(b, 1): o += f"{i}. {j['file']} [{j['ar']}{' | ' + KIND[j['kind']] if KIND[j['kind']] else ''}] {j['s']}.\n"
open(sys.argv[1], 'w').write(o); json.dump({'pictures': J}, open(sys.argv[2], 'w'), ensure_ascii=False)
import collections; print(len(J), 'pictures', len(B), 'batches', len(o), 'characters'); print(collections.Counter(j['g'] for j in J)); print('not commissioned:', skipped)
