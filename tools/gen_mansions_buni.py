#!/usr/bin/env python3
"""The 28 lunar mansions as al-Buni's books give them, for the mansion dial (Astra) and the Arabic letters (Arcana).

Two records, two different statements, kept apart:
  A. Shams al-Ma'arif, selected translation (Inloes, Revelore 2021; ARCHIVE-UPLD-2026D-01), mansion_table: for each mansion its name, degrees,
     Arabic letter, the nature THE BOOK STATES for the mansion, incense, fortune and works.
  B. Usul 'Ilm al-Huruf (tr. Friend; ARCHIVE-UPLD-2026D-16), letter_table: for each of the 28 LETTERS an element and one of four element angels.
A mansion's nature (A) and its letter's element (B) often differ; the app shows both, labelled, and never merges them. The Usul book gives no
angel per mansion, and Shams names one only for the first. Both books are in copyright: everything here is paraphrase with pdf pages.
Usage: python3 -I tools/gen_mansions_buni.py <shams.json> <usul.json> <out.json> [<out2.json> ...]
"""
import json, sys, re
shams, usul, outs = json.load(open(sys.argv[1], encoding='utf-8')), json.load(open(sys.argv[2], encoding='utf-8')), sys.argv[3:]
assert shams['archive_id'] == 'ARCHIVE-UPLD-2026D-01' and usul['archive_id'] == 'ARCHIVE-UPLD-2026D-16'
ABJAD = 'ابجدهوزحطيكلمنسعفصقرشتثخذضظغ'
VAL = {c: v for c, v in zip(ABJAD, list(range(1, 10)) + list(range(10, 100, 10)) + list(range(100, 1001, 100)))}
by_letter = {l.get('letter_arabic', ''): l for l in usul['letter_table'] if l.get('letter_arabic')}
def short(s, n=420):
    s = re.sub(r'\s+', ' ', str(s or '')).strip(); return s if len(s) <= n else s[:n].rsplit(' ', 1)[0] + ' …'
rows = []
mt = sorted(shams['mansion_table'], key=lambda m: int(m['n']))
assert [int(m['n']) for m in mt] == list(range(1, 29)), 'need mansions 1-28'
for m in mt:
    g = m.get('letter_arabic', ''); assert len(g) == 1 and g in VAL, ('letter not read', m['n'], g)
    assert g == ABJAD[int(m['n']) - 1], ('the record no longer follows the eastern abjad order', m['n'], g)     # as the reader reported; checked, not assumed
    u = by_letter.get(g, {})
    rows.append({'n': int(m['n']), 'name': m['name'], 'letter': g, 'letter_name': m.get('letter_name', ''), 'value': VAL[g],
                 'value_printed': str(m.get('abjad_value', '')), 'sign': short(m.get('sign'), 120), 'nature': short(m.get('element'), 200), 'quality': short(m.get('quality'), 200),
                 'works': short(m.get('works')), 'incense': short(m.get('incense'), 160), 'angel': short(m.get('angel'), 160), 'servant': short(m.get('servant'), 120),
                 'page': str(m.get('page', '')), 'letter_element': short(u.get('element'), 60), 'letter_angel': short(u.get('element_angel'), 60),
                 'letter_qualities': short(u.get('qualities'), 120), 'letter_page': str(u.get('page', ''))})
for r in rows:
    for k, v in r.items():
        if isinstance(v, str):
            for q in re.findall(r'"([^"]+)"', v): assert len(q.split()) <= 15, (r['n'], k)
out = {'shams': {'archive_id': shams['archive_id'], 'title': shams['title'], 'edition': shams.get('edition_note', ''), 'note': short(shams.get('mansion_table_notes'), 700)},
       'usul': {'archive_id': usul['archive_id'], 'title': usul['title'], 'note': short(usul.get('letter_table_notes'), 500)},
       'rights': 'Both translations are in copyright; entries are paraphrased with pdf page numbers. The letters themselves were read from page images.',
       'mansions': rows}
for p in outs: json.dump(out, open(p, 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
el = [(r['n'], r['letter'], r['letter_element']) for r in rows]
print('mansions_buni.json: 28 mansions; nature stated by Shams for', sum(1 for r in rows if r['nature'] and 'not stated' not in r['nature'].lower()), '; letter element from Usul for', sum(1 for r in rows if r['letter_element']),
      '; angel named by Shams for', sum(1 for r in rows if r['angel']), '; value printed differs from eastern abjad in', [r['n'] for r in rows if r['value_printed'] not in ('', str(r['value']))])
