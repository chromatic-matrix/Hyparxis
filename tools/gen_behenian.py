"""The fifteen Behenian stars: one row per star joining
- Agrippa I.32 (stones and plants, after Hermes and Thabit; Purdue tr., PLM-0040 pdf 129) and II.31 (his printed degrees and natures, pdf 386-387),
- the translator's notes giving each star's tropical position as of March 2021 (pdf 835, notes 6-23): the basis for live positions,
- Jackson, Celestial Magic (PLM-0012 record): his position, nature, image, stone, plants, incense, uses (paraphrased in the record).
Agrippa and the translator are in copyright here: names, degrees and short facts only. Usage: gen_behenian.py <out.json>"""
import sys, json
J = json.load(open('/home/claude/archive/mining/records/agent/ARCHIVE-BOOK-PLM-0012.json'))
jack = {}
for c in J['correspondences']:
    if c['entity'].startswith('Behenian star'):
        n = int(c['entity'].split(':')[0].split()[-1]); jack.setdefault(n, {})[c['key']] = (c['value'], c.get('page', ''))
SIGNS = ['Aries','Taurus','Gemini','Cancer','Leo','Virgo','Libra','Scorpio','Sagittarius','Capricorn','Aquarius','Pisces']
lon = lambda d, s, m=0: SIGNS.index(s) * 30 + d + m / 60
# n, Agrippa's name, modern star, 2021 position (deg, sign, min, note), Agrippa II.31 degree (deg, sign) and nature, I.32 stones / plants
S = [
 (1, 'Caput Algol', 'Algol', (26, 'Taurus', 27, 'n7'), (18, 'Taurus'), 'Saturn and Jupiter', 'diamond', 'black hellebore, mugwort'),
 (2, 'Pleiades', 'Alcyone (brightest of the Pleiades)', (0, 'Gemini', 16, 'n8'), (22, 'Taurus'), 'lunar nature, martial complexion', 'crystal, diodocos; metal: quicksilver', 'diacedon, frankincense, fennel'),
 (3, 'Aldebaran', 'Aldebaran', (10, 'Gemini', 4, 'n9'), (3, 'Gemini'), 'nature of Mars, complexion of Venus (Hermes placed it at 25 Aries)', 'carbuncle, ruby', 'spurge, woodruff'),
 (4, 'The Goat (Alhayoth)', 'Capella', (22, 'Gemini', 9, 'n10'), (13, 'Gemini'), 'Jupiter and Saturn', 'sapphire', 'horehound (prasium), mint, mugwort, mandrake'),
 (5, 'Canis Major', 'Sirius', (14, 'Cancer', 22, 'n11'), (7, 'Cancer'), 'Venus', 'beryl', "savin juniper, mugwort, dragonwort; animal: serpent's tongue"),
 (6, 'Canis Minor', 'Procyon', (26, 'Cancer', 4, 'n12'), (17, 'Cancer'), 'Mercurial nature, Martial complexion', 'agate', 'heliotrope flowers, pennyroyal'),
 (7, 'Heart of the Lion (Cor Leonis)', 'Regulus', (0, 'Virgo', 7, 'n13'), (21, 'Leo'), 'Jupiter and Mars', 'garnet', 'swallow-wort, mugwort, mastic'),
 (8, 'Tail of the Bear', 'Alkaid', (27, 'Virgo', 14, 'n14'), (19, 'Virgo'), 'Venus and the Moon', 'lodestone', 'chicory, mugwort, periwinkle; animal: tooth of a wolf'),
 (9, "Raven's Wing", 'Gienah (right wing; Algorab, the left wing, 13 Libra 44 in 2021)', (11, 'Libra', 0, 'n15'), (7, 'Libra'), 'Saturn and Mars (both wings)', 'black onyx', 'greater burdock, henbane, comfrey; animal: tongue of a frog'),
 (10, 'Spica', 'Spica', (24, 'Libra', 8, 'n17'), (16, 'Libra'), 'Venus and Mercury', 'emerald', 'sage, trefoil, periwinkle, mugwort, mandrake'),
 (11, 'Alchameth', 'Arcturus', (24, 'Libra', 31, 'n18'), (17, 'Libra'), 'Mars and Jupiter (Jupiter when a luminary aspects it well, Mars when opposed)', 'jasper', 'greater plantain'),
 (12, 'Elpheia', 'Alphecca', (12, 'Scorpio', 35, 'n19'), (4, 'Scorpio'), 'Venus and Mars', 'topaz', 'rosemary, trefoil, ivy'),
 (13, 'Heart of the Scorpion', 'Antares', (10, 'Sagittarius', 3, 'n20'), (3, 'Sagittarius'), 'Mars and Jupiter', 'sardonyx, amethyst', 'long aristolochia, saffron'),
 (14, 'Falling Vulture', 'Vega', (15, 'Capricorn', 36, 'n21'), (7, 'Capricorn'), 'Mercury and Venus, temperate', 'chrysolite', 'savory, fumitory'),
 (15, 'Tail of Capricorn', 'Deneb Algedi', (23, 'Aquarius', 49, 'n22'), (16, 'Aquarius'), 'Saturn and Mercury', 'chalcedony', 'marjoram, mugwort, catnip, calamint, mandrake root')]
H = json.load(open('/home/claude/archive/mining/records/agent/ARCHIVE-BOOK-PLM-0017.json'))
HN = {1: 'Algol', 2: 'Pleiades', 3: 'Aldebaran', 4: 'Capella', 5: 'Sirius', 6: 'Procyon', 7: 'Regulus', 8: 'Alkaid', 9: 'Ala Corvi', 10: 'Spica', 11: 'Arcturus', 12: 'Alphecca', 13: 'Antares', 14: 'Vega', 15: 'Deneb Algedi'}
herm = {}
for c in H['correspondences']:
    e = c['entity']
    if not e.startswith('Star ') or ' - ' not in e: continue
    name, ver = e.split(':', 1)[1].rsplit(' - ', 1)
    for n, hn in HN.items():
        if name.strip().startswith(hn): herm.setdefault(n, []).append({'version': ver.strip(), 'key': c['key'], 'value': c['value'], 'page': str(c.get('page', ''))})
out = []
for n, an, star, (d, s, m, note), (ad, asg), nat, stones, plants in S:
    j = {k: v[0] for k, v in jack.get(n, {}).items()}; jp = sorted({v[1] for v in jack.get(n, {}).values()})
    out.append({'n': n, 'agrippa_name': an, 'star': star, 'lon2021': round(lon(d, s, m), 4), 'pos2021': f"{d}° {s} {m:02d}'",
                'agrippa_pos': f'{ad}° {asg}', 'agrippa_nature': nat, 'stones': stones, 'plants': plants,
                'jackson': j, 'hermes': herm.get(n, []), 'refs': f"Agrippa (Purdue tr., your copy) I.32 pdf 129; II.31 pdf 386-387; translator's March 2021 position, note {note[1:]} pdf 835. Jackson pp. {', '.join(jp)}"})
note = ('Agrippa I.32 names the eighth star the tail of Ursa Minor; II.31 and Jackson say Ursa Major (Alkaid). Both kept. '
        'Agrippa\'s degrees are for his own epoch and differ from the modern places by 6-13 degrees (precession plus his sources).')
json.dump({'source': 'Behenian stars', 'note': note, 'epoch': 2021.2, 'stars': out}, open(sys.argv[1], 'w'), ensure_ascii=False, indent=1)
print(len(out), 'stars')
