#!/usr/bin/env python3
"""One repair of the reading record of the Encyclopedia of Spirits (ARCHIVE-BOOK-REF-0017), found 24 Dec 2026.
Four headwords have no text in the PDF's text layer at the place the reader's script looked (or were not taken as headwords), so their entries were joined
to the entry before: Thoth to Thor (pdf 1832), Hypnos to Hyotoko (pdf 917), Nkisi to Njuzu (pdf 1431), Hvashang to Hutash (pdf 912). The rows below were
re-read from those pages: labelled fields as printed, the summary in the app's own words. Idempotent. Usage: fix_ref0017_merged.py <record.json>"""
import json, sys
p = sys.argv[1]; d = json.load(open(p)); t = [x for x in d['tables'] if 'Spirits' in x['name']][0]; rows = t['rows']; W = len(t['columns']); assert W == 28
def row(**k):
    r = [''] * W
    for i, v in k.items(): r[int(i[1:])] = v
    return r
NEW = {
 'Thor': row(c0='Thor', c1='Drum Beater', c2='Donar; Thunar', c4='Norse', c10='Day: Thursday (literally “Thor’s Day”)', c12='Red', c14='Fire', c15='Metal: Iron',
             c17='Attributes: His iron hammer named Mjollnir, iron-clad gloves | Amulet: Miniature Thor’s hammers are worn as a pendant similar to wearing a Christian cross or a Wiccan pentacle.',
             c18='Animal: goat (but bulls were once sacrificed to him) | Mount: Thor drives a wagon pulled by goats.',
             c19='Trees: Oak, mountain ash, hazel | Plants: Thor’s Beard, also known as the house-leek (Sempervirum tectorum) protects against malicious spirits …',
             c21='Sacred site: Thor was venerated in sacred groves, including one near Dublin. | Realm: Thor presides over his hall, Bilskirnir, which he shares with Sif and their children …',
             c22='Consort: Sif', c25='Aesir; Barbaro, Mr.; Jotun; Loki; Maria Lionza; Odin; Perkunas; Shango; Sif', c26='1829'),
 'Thoth': row(c0='Thoth', c1='Lord of Divine Words; Lord of Books', c2='Tehuti; Djehuti', c4='Egypt',
              c7='Favored people: Scribes, secretaries, authors, magicians, shamans, sorcerers, witches, alchemists, occultists, librarians', c8='Moon', c10='Days: Thoth rules the equinoxes', c12='White',
              c17='Attribute: Ink pot, palette, ankh, scepter', c18='Bird: Ibis | Animal: Baboon',
              c21='Sacred sites: His primary shrine was in Khemennu (renamed Hermopolis by Greeks); he also had an important shrine in the holy city Abydos as well as others throughout Egypt.',
              c22='Consorts: Ma’at and Seshet are identified as Thoth’s wives. | Spirit allies: Hathor, Ma’at, Isis, Seshet',
              c25='Anubis; Hathor; Hermes; Isis; Ma’at; Obatala; Osiris; Seshet; Sekhmet; Set; and the Glossary entry for Identification', c26='1832',
              c27='Egyptian lord of writing, measure and magic, self-created before Creation in some myths; inventor of writing, mathematics, medicine and spells, scribe in the Hall of the Dead and companion of Ra in the solar barque, teacher of Isis. Shown ibis-headed as patron of scribes and as a baboon as master magician; the Greeks identified him with Hermes Trismegistus.'),
 'Hyotoko': row(c0='Hyotoko', c2='Hiotoko, Usoboki', c3='Kami', c4='Japan', c17='Attribute: The bamboo tube through which he blows to ignite or stimulate fire', c25='Kami; Okame', c26='916'),
 'Hypnos': row(c0='Hypnos', c4='Greek', c19='Sacred plant: Opium poppies (Papaver somniferum)', c20='Offers: Sleep-inducing incense, flowers, warm milk, anything that evokes sleep',
               c25='Morpheus; Nyx; Oneiroi; Somnus; Thanatos', c26='917',
               c27='Greek lord of sleep, a child of Nyx and twin of Thanatos, who sleeps in a dark cave where opium poppies grow, guarded by Morpheus. Those who cannot sleep may ask his help; his altar is kept dark and quiet. He appears as a dark-winged man or a night bird. The headword itself is missing from the file\'s text; the name is taken from the entry\'s first sentence.'),
 'Njuzu': row(c0='Njuzu', c2='Njusu; Nzuzu; Zuzu', c4='Shona (Zimbabwe)', c6='Mermaids', c7='Favored people: Njuzu kidnaps and instructs both men and women.', c25='Mermaid', c26='1430'),
 'Nkisi': row(c0='Nkisi', c2='Inkisi; Mpungo', c4='Congo', c25='Centella Ndoki; Lucero; Mpun gu; Orisha; Siete Rayos', c26='1431',
              c27='Congolese spirits (divine ancestors, elemental forces and others) venerated in African Diaspora traditions such as Cuba\'s Reglas de Palo and Brazil\'s Candomblé Congo. Many seem to correspond to Orishas; whether they are the same is debated. The headword itself is missing from the file\'s text; the name is taken from the entry\'s first sentence.'),
 'Hutash': row(c0='Hutash', c4='Chumash', c11='Sacred time: An almost week-long annual festival honoring Hutash is scheduled after the autumn harvest.', c18='Sacred animal: Dolphin', c26='911'),
 'Hvashang': row(c0='Hvashang', c3='Arhat', c4='Tibet', c25='Arbat; Buddha; Dbarmatala; Hotei', c26='912',
                 c27='One of the two Tibetan additions to the sixteen Arhats, usually counted the eighteenth: a layman who serves the Arhats, rotund and cheerful, often shown among children, and one of the figures mistaken for the Laughing Buddha. The headword itself is missing from the file\'s text; the name is taken from the entry\'s first sentence.'),
}
PAIRS = [('Thor', 'Thoth'), ('Hyotoko', 'Hypnos'), ('Njuzu', 'Nkisi'), ('Hutash', 'Hvashang')]; ix = {r[0]: i for i, r in enumerate(rows)}
for first, second in PAIRS:
    old = rows[ix[first]]; n = NEW[first]; n[1] = n[1] or (old[1] if first != 'Hyotoko' else old[1]); n[6] = n[6] or (old[6] if ' | ' not in old[6] else old[6].split(' | ')[0]); n[20] = n[20] or (old[20].split(' | ')[0] if first == 'Thor' else '')
    n[27] = old[27]; rows[ix[first]] = n   # the first entry keeps its own-words summary, which was written from its own text
    if second in ix: rows[ix[second]] = NEW[second]
    else: rows.insert(ix[first] + 1, NEW[second]); ix = {r[0]: i for i, r in enumerate(rows)}
KEYS = {8: 'planet', 9: 'sky', 10: 'day', 11: 'feast/time', 12: 'color', 13: 'number', 14: 'element', 15: 'metal/mineral', 16: 'direction', 17: 'emblem/attributes'}
names8 = [x for pr in PAIRS for x in pr]
d['correspondences'] = [c for c in d['correspondences'] if c.get('entity') not in names8]
for nm in names8:
    r = rows[ix[nm]]
    for i, k in KEYS.items():
        if r[i]: d['correspondences'].append({'entity': nm, 'key': k, 'value': r[i], 'page': r[26]})
d['names'] = [x for x in d['names'] if x.get('name') not in names8]
for nm in names8:
    r = rows[ix[nm]]; d['names'].append({'name': nm, 'kind': (r[3].lower() or 'spirit entry (classification not stated)'), 'role': r[1] or r[6], 'page': r[26]})
d.setdefault('open_questions', []).append({'topic': 'four joined entries repaired', 'note': 'Thoth, Hypnos, Nkisi and Hvashang were joined to the entries before them by the scripted reading; re-read from pdf 1832-1834, 917-918, 1431-1432, 912 on 24 Dec 2026 (tools/repairs/fix_ref0017_merged.py).', 'page': '912, 917, 1431, 1832'}) if not any('four joined entries' in str(q) for q in d.get('open_questions', [])) else None
json.dump(d, open(p, 'w'), ensure_ascii=False, indent=1)
print('rows', len(rows), [(n, sum(1 for c in rows[ix[n]] if c)) for n in names8], 'correspondences', len(d['correspondences']), 'names', len(d['names']))
