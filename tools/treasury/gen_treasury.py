#!/usr/bin/env python3
"""The treasury: prompts for statues, shrines, altars, steles and sacred objects, in batches of 20, for Google Flow, Gemini and ChatGPT.
Every correspondence in a line is read from the app's own tables (here Crowley's 777 as mined) and every inscription is a spelling checked against the
page of the owner's copy; the checked spellings are in INSCRIPTIONS below with their page and how they were checked. An inscription is never made up, and a
piece whose spelling has not been checked gets no inscription until it has. Writes the prompt file and a manifest the intake uses to check each returned
picture against the book. Usage: gen_treasury.py <core.sqlite> <out dir>"""
import sqlite3, sys, json, re
db, out = sys.argv[1], sys.argv[2]
c = sqlite3.connect(db)
HEB = {'א': 'Aleph', 'ב': 'Beth', 'ג': 'Gimel', 'ד': 'Daleth', 'ה': 'Heh', 'ו': 'Vau', 'ז': 'Zain', 'ח': 'Cheth', 'ט': 'Teth', 'י': 'Yod', 'כ': 'Kaph', 'ך': 'final Kaph', 'ל': 'Lamed', 'מ': 'Mem', 'ם': 'final Mem', 'נ': 'Nun', 'ן': 'final Nun',
       'ס': 'Samekh', 'ע': 'Ayin', 'פ': 'Peh', 'ף': 'final Peh', 'צ': 'Tzaddi', 'ץ': 'final Tzaddi', 'ק': 'Qoph', 'ר': 'Resh', 'ש': 'Shin', 'ת': 'Tau'}
GRK = {'Α': 'Alpha', 'Β': 'Beta', 'Λ': 'Lambda', 'Ν': 'Nu', 'Θ': 'Theta', 'Ρ': 'Rho', 'Ϲ': 'lunate Sigma (shaped like a C)', 'Ξ': 'Xi', 'Χ': 'Chi', 'Ο': 'Omicron', 'Υ': 'Upsilon'}
# God-names in Assiah, 777 col. V, p. 10: read by eye from the page image of the owner's copy on 23 Dec 2026 and found to agree with the mined table for these rows.
# Row 8 (Hod) is left out: the copy prints its second word with two letters transposed (compare row 7), and the owner has not yet said which form to carve.
CHECKED_777_V = {1, 2, 3, 4, 5, 6, 7, 9, 10}
def row(n): return {col: (v, p) for col, v, p in c.execute('select col,value,page from t777 where rowkey=?', (str(n),))}
def first(v): return re.sub(r'\s+', ' ', re.sub(r'\[\[.*?\]\]|\[.*?\]', '', v)).strip(' ,.')   # the bracketed additions are left for a later piece
def weapon(v): return re.sub(r'^Swastika or Fylfot Cross,\s*', '', v)   # the table's first emblem for Kether is left out of the picture: image tools refuse it or mistake it; the cell is kept whole in the manifest
def spell(t, table): return '; '.join(', '.join(table[ch] for ch in w) for w in t.split())
FORMS = ['a tall niche-shrine of white marble with a single lamp', 'a low cube altar draped in cloth under a canopy of stars', 'a dark grotto shrine cut in living rock beside still water', 'a four-pillared open pavilion altar on a mountain terrace',
         'a five-sided iron-bound war altar in a walled court', 'a six-pillared sun temple altar at dawn', 'a garden bower altar under a rose arbour', '', 'a crescent-shaped silver altar in a moonlit courtyard', 'a square altar of four coloured stones in a field of ripe grain']
items = []
for n in range(1, 11):
    if n not in CHECKED_777_V: continue
    r = row(n); name = re.sub(r'^\*?\s*[\u0590-\u05ff ]+', '', r['II'][0]).strip(); heb = r['V'][0].strip(); assert all(ch in HEB or ch == ' ' for ch in heb), heb
    items.append({'title': f'Shrine of {name}', 'inscription': heb, 'script': 'Hebrew', 'direction': 'right to left', 'source': f"Crowley, 777, col. V (God-Names in Assiah), p. {r['V'][1]}; checked against the page image 23 Dec 2026",
        'line': f"The shrine of {name} ({r['III'][0].strip('*')}), sphere {n} of the Tree of Life: {FORMS[n - 1]}. Its colour throughout is {first(r['XV'][0]).lower()} (the King scale). Set into it: {first(r['XL'][0]).lower()}. Growing or laid as an offering: {first(r['XXXIX'][0]).lower()}. "
                f"Burning in the censer: {first(r['XLII'][0]).lower()}. Laid on the altar: {weapon(first(r['XLI'][0])).lower()}. " + ('' if first(r['XXXVIII'][0]).lower() == 'god' else f"Its creature, carved or living, beside it: {first(r['XXXVIII'][0]).lower()}. ") +
                f"INSCRIPTION, carved and gilded once on the front face of the altar, in square Hebrew letters read from right to left, exactly: {heb}  (the letters, in reading order: {spell(heb, HEB)}). No vowel points. No other writing anywhere.",
        'facts': {k: r[k][0] + f' (777 p. {r[k][1]})' for k in ('XV', 'XL', 'XXXIX', 'XLII', 'XLI', 'XXXVIII')}})
G = 'Greek and Egyptian Magical Formularies: Text and Translation, vol. I'
for title, word, page, what, line in [
    ('Gold lamella of the palindrome', 'ΑΒΛΑΝΑΘΑΝΑΛΒΑ', '480', 'a palindrome spoken in a charm for favour', 'A thin rectangular sheet of hammered pure gold foil with softly worn edges, lying flat and square to the eye on deep indigo linen, a small bronze stylus and a rolled papyrus tied with red thread beside it, raking lamplight.'),
    ('Amulet stone of Abrasax', 'ΑΒΡΑϹΑΞ', '74', "a god whose strength is asked for; the edition prints it Αβραϲαξ", 'A large oval amulet stone of dark green jasper flecked with red, highly polished, in a heavy worn bezel of old gold with granulated beading, on a braided leather cord, resting on rough black basalt, an oil lamp glowing out of focus behind.'),
    ('Egg shrine of Chnoub', 'ΧΝΟΥΒ', '472', 'Khnum, Chnoubis, named in a rite of love worked with an egg', 'A small household shrine: an egg of pale alabaster standing upright in a low bronze cup on a square block of honey-coloured limestone, between two lit clay lamps, grains of myrrh and a sprig of laurel before it, a dark plastered wall behind.')]:
    assert all(ch in GRK for ch in word), word
    items.append({'title': title, 'inscription': word, 'script': 'Greek capitals', 'direction': 'left to right', 'source': f'{G}, p. {page}: {what}. The object is a new piece made for this app, not a historical one.',
        'line': f"{line} INSCRIPTION, cut once into the smooth face of the {'gold' if 'lamella' in title else 'stone'}, in plain Greek capital letters of even height read from left to right, exactly: {word}  (the letters in order: {spell(word, GRK)}). No other writing anywhere.", 'facts': {}})
for title, line in [
    ('Ankh of blue faience', 'An ankh, the Egyptian sign of life, a hand tall, of deep blue-green glazed faience with a worn gold rim, standing upright in a slot cut in a block of black granite, lotus flowers laid before it, a shaft of sunlight falling on it in a dim temple chamber.'),
    ('Tibetan singing bowl', 'A hand-hammered bronze singing bowl of seven metals, wide and deep, dark with age and bright where the hand has rubbed it, on a red silk ring cushion, a leather-wrapped wooden striker laid across the rim, butter lamps behind, on a low carved wooden table.'),
    ('Crystal singing bowl', 'A large frosted quartz crystal singing bowl standing on a white rubber ring on a pale wooden floor in morning light, a suede-tipped wand resting inside it, faint rings of light thrown on the floor through the crystal.'),
    ('Temple gong', 'A great hammered bronze gong, a full arm-span wide, hanging by two cords from a carved dark wooden frame, its centre boss bright and its face rippled with hammer marks, a padded mallet hanging at the side, in a stone hall with a single high window.'),
    ('Frame drum of the journey', 'A round frame drum of rawhide stretched and laced with sinew over a bent wooden hoop, the skin unpainted and marked only by its own grain, a padded beater bound with red cloth resting on it, on a woven wool blanket beside a small fire at dusk.'),
    ('Tuning forks', 'A set of nine polished steel tuning forks of graded length laid in order in a fitted case lined with dark blue velvet, a small rubber striking block beside them, soft daylight, very sharp and clean.'),
    ('Didgeridoo', 'A long eucalyptus didgeridoo, its bark stripped and the pale wood oiled, the mouth end rimmed with dark beeswax, bare and unpainted, lying across two stones on red earth at sunrise.'),
    ('Cedar flute', 'A cedar flute with six finger holes and a carved block tied on with a leather thong, the wood red-brown and oiled, lying on a folded wool blanket beside a clay bowl of dried sage, warm evening light.')]:
    items.append({'title': title, 'inscription': '', 'script': '', 'direction': '', 'source': '', 'line': line + ' No writing, letters, signs or painted figures anywhere on it.', 'facts': {}})
assert len(items) == 20, len(items)
for i, it in enumerate(items, 1): it['code'] = f'T{i:02d}'
HEAD = open(__file__.replace('gen_treasury.py', 'treasury_head.txt')).read()
body = '\n\n'.join(f"{i}. {it['code']} {it['title'].upper()}. {it['line']}" for i, it in enumerate(items, 1))
open(f'{out}/Hyparxis_Treasury_Batch_01.txt', 'w').write(HEAD.replace('{N}', '20') + '\n\nBATCH 1 OF 1\n\n' + body + '\n\nEnd of batch 1. Write: "Batch finished, 20 of 20."\n')
json.dump([{k: it[k] for k in ('code', 'title', 'inscription', 'script', 'direction', 'source', 'facts')} for it in items], open(f'{out}/treasury_batch_01.json', 'w'), ensure_ascii=False, indent=1)
print(len(items), 'pieces;', sum(bool(i['inscription']) for i in items), 'with a checked inscription')
