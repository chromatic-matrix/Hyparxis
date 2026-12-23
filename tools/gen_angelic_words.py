#!/usr/bin/env python3
"""The two Angelic (Enochian) dictionaries of the owner's library as one small file for the word finder (core AngelicWords).
Laycock, The Complete Enochian Dictionary (ARCHIVE-BOOK-ENO-0029) and Vinci, GMICALZOMA (ARCHIVE-BOOK-ENO-0003), each row as its record holds it:
the word as printed, its gloss, a pronunciation only where the book prints one, Laycock's source code, and the page. Nothing is normalised or merged;
where the books differ both stand. Rows that are plainly page furniture (running heads) are dropped. Usage: gen_angelic_words.py <records dir> <out.json>"""
import json, re, sys
rec, out = sys.argv[1], sys.argv[2]
BOOKS = [('L', 'ARCHIVE-BOOK-ENO-0029', 'Laycock, The Complete Enochian Dictionary'), ('V', 'ARCHIVE-BOOK-ENO-0003', 'Vinci, GMICALZOMA')]
def s(x): return re.sub(r'\s+', ' ', str(x if x is not None else '')).strip()
words, phrases, letters, numbers = [], [], [], []
for code, aid, _ in BOOKS:
    d = json.load(open(f'{rec}/{aid}.json'))
    for x in d.get('dictionary') or []:
        w = s(x.get('word'))
        if not w or len(w) > 40: continue
        words.append([code, w, s(x.get('meaning')), s(x.get('pronunciation')), s(x.get('source')), s(x.get('variant_of')), s(x.get('page'))])
    for x in d.get('english_index') or []:
        e, a = s(x.get('english')), s(x.get('enochian'))
        if not e or not a or re.search(r'^E n g|^ENGLISH/ENOCHIA', e) and len(e) < 14 or e.startswith('—'): continue
        e = re.sub(r'^ENGLISH/ENOCHIA\s+', '', e)
        phrases.append([code, e + (f" ({s(x.get('context'))})" if s(x.get('context')) else ''), a, s(x.get('page'))])
    for x in d.get('letter_table') or []: letters.append([code, s(x.get('name')), s(x.get('value')), s(x.get('page'))])
    for x in d.get('numbers') or []: numbers.append([code, s(x.get('value')), s(x.get('words')), s(x.get('page'))])
json.dump({'books': {c: t for c, _, t in BOOKS}, 'words': words, 'phrases': phrases, 'letters': letters, 'numbers': numbers}, open(out, 'w'), ensure_ascii=False, separators=(',', ':'))
print(len(words), 'words;', len(phrases), 'English entries;', len(letters), 'letters;', len(numbers), 'numbers')
