#!/usr/bin/env python3
"""The two Angelic (Enochian) dictionaries of the owner's library as one small file for the word finder (core AngelicWords).
Laycock, The Complete Enochian Dictionary (ARCHIVE-BOOK-ENO-0029) and Vinci, GMICALZOMA (ARCHIVE-BOOK-ENO-0003), each row as its record holds it:
the word as printed, its gloss, a pronunciation only where the book prints one, Laycock's source code, and the page. Nothing is normalised or merged;
where the books differ both stand. Rows that are plainly page furniture (running heads) are dropped. Usage: gen_angelic_words.py <records dir> <out.json>"""
import json, re, sys
rec, out = sys.argv[1], sys.argv[2]
BOOKS = [('L', 'ARCHIVE-BOOK-ENO-0029', 'Laycock, The Complete Enochian Dictionary'), ('V', 'ARCHIVE-BOOK-ENO-0003', 'Vinci, GMICALZOMA')]
LEITCH = 'Leitch, The Angelical Language, vol. II'   # the owner's first choice for pronunciation (23 Dec 2026), then Laycock; Vinci for comparison
import os
def s(x): return re.sub(r'\s+', ' ', str(x if x is not None else '')).strip()
words, phrases, letters, numbers, calls, aethyrs = [], [], [], [], [], []
ORD = ['First','Second','Third','Fourth','Fifth','Sixth','Seventh','Eighth','Ninth','Tenth','Eleventh','Twelfth','Thirteenth','Fourteenth','Fifteenth','Sixteenth','Seventeenth','Eighteenth','Nineteenth','Twentieth','Twenty-First','Twenty-Second','Twenty-Third','Twenty-Fourth','Twenty-Fifth','Twenty-Sixth','Twenty-Seventh','Twenty-Eighth','Twenty-Ninth','Thirtieth']
proof = {}; side = os.path.join(os.path.dirname(rec.rstrip('/')), 'side')   # side files of a record (a proofread copy, a fuller lexicon) live beside the records folder so they are never taken for books
for code, aid, _ in BOOKS:
    d = json.load(open(f'{rec}/{aid}.json'))
    pf = next((x for x in (f'{side}/{aid}.proofed.json', f'{rec}/{aid}.proofed.json') if os.path.exists(x)), '')   # a proofread copy of the dictionary rows, read against the page images, replaces the scanned ones for the pages it covers
    if pf:
        pr = json.load(open(pf)); lo, hi = pr['pages_proofed']; inside = lambda x: str(x.get('page', '')).isdigit() and lo <= int(x['page']) <= hi
        d['dictionary'] = [x for x in d['dictionary'] if not inside(x) and int(str(x.get('page', '0')) if str(x.get('page', '0')).isdigit() else 0) < lo] + [x for x in pr['dictionary'] if inside(x)] + [x for x in d['dictionary'] if not inside(x) and int(str(x.get('page', '0')) if str(x.get('page', '0')).isdigit() else 0) > hi]
        proof[code] = [lo, hi, len(pr.get('corrections') or [])]
    for x in d.get('dictionary') or []:
        w = s(x.get('word'))
        if not w or len(w) > 40: continue
        words.append([code, w, s(x.get('meaning')), s(x.get('pronunciation')), s(x.get('source')), s(x.get('variant_of')), s(x.get('page'))])
    for x in d.get('english_index') or []:
        e, a = s(x.get('english')), s(x.get('enochian'))
        if not e or not a or re.search(r'^E n g|^ENGLISH/ENOCHIA', e) and len(e) < 14 or e.startswith('—'): continue
        e = re.sub(r'^ENGLISH/ENOCHIA\s+', '', e)
        phrases.append([code, e + (f" ({s(x.get('context'))})" if s(x.get('context')) else ''), a, s(x.get('page'))])
    k = 0
    for x in d.get('prayers') or []:   # the nineteen Calls: Dee's Angelic text and his English, as this edition prints them
        if 'Call' not in s(x.get('name')) or 'pronunciation' in s(x.get('name')).lower(): continue
        k += 1; calls.append([code, k, s(x.get('name')), s(x.get('page')), s(x.get('words')), s(x.get('english'))])
    assert k in (0, 19), (aid, k)
    for x in d.get('names') or []:
        m = re.match(r'(?i)name of the ([A-Za-z-]+) Aethyr', s(x.get('role')))
        if code == 'L' and s(x.get('kind')) == 'Aethyr' and m: aethyrs.append([ORD.index(m.group(1).title().replace('-F', '-F')) + 1 if m.group(1).title() in ORD else ORD.index('-'.join(w.capitalize() for w in m.group(1).split('-'))) + 1, s(x.get('name')), s(x.get('page'))])
    for x in d.get('letter_table') or []: letters.append([code, s(x.get('name')), s(x.get('value')), s(x.get('page'))])
    for x in d.get('numbers') or []: numbers.append([code, s(x.get('value')), s(x.get('words')), s(x.get('page'))])
# Leitch: the full lexicon when it has been read (ARCHIVE-BOOK-ENO-0002.lexicon.json), otherwise the words the first pass sampled
lx = next((x for x in (f'{side}/ARCHIVE-BOOK-ENO-0002.lexicon.json', f'{rec}/ARCHIVE-BOOK-ENO-0002.lexicon.json') if os.path.exists(x)), ''); full = bool(lx); keys = []
if full:
    L = json.load(open(lx)); seen = {}
    fk = lambda w: ''.join({'v': 'u', 'y': 'i', 'j': 'g', 'k': 'c'}.get(c, c) for c in w.lower() if 'a' <= c <= 'z')
    rows = sorted(L.get('dictionary') or [], key=lambda x: (0 if not s(x.get('parent')) else 2 if s(x.get('relation')).startswith('compare') else 1))   # a word's own entry first, then where it stands under another, then bare Loagaeth words
    for x in rows:
        w = s(x.get('word')).strip('"“”')
        if not w or len(w) > 40: continue
        pr = s(x.get('pronunciation')); k = fk(w); had = seen.setdefault(k, set())
        if pr in had or (not pr and had): continue   # the same word said the same way is listed once; a word with no reading of its own is not repeated beside one that has
        had.add(pr)
        said = pr + ((' (Dee: ' + s(x.get('dee_sound')) + ')') if s(x.get('dee_sound')) else (' (Dee left a sound note)' if x.get('dee_note') and pr else ''))
        ks = x.get('keys') if isinstance(x.get('keys'), list) else ([s(x.get('keys'))] if s(x.get('keys')) else [])
        rel = s(x.get('relation'))
        note = '; '.join(t for t in [s(x.get('pos')), ('Leitch marks the word uncertain' if x.get('uncertain') else ''), ('a word of Loagaeth; the book gives it no meaning or reading' if rel.startswith('compare') and not pr else (rel + ' under ' + s(x.get('parent')) if s(x.get('parent')) else '')),
                                      ('Keys ' + ', '.join(map(str, ks[:6])) + (f' and {len(ks) - 6} more' if len(ks) > 6 else '') if ks else ''), s(x.get('note'))] if t)
        words.append(['E', w, s(x.get('meaning')), said, note, '', s(x.get('page'))])
    for x in L.get('keys') or []:
        kn = int(x['key']); ws = [s(w).replace(' ', '-') for w in x['words']]; en = [s(e) for e in x['english']]; assert len(ws) == len(en), kn
        pg = x.get('page'); pg = (f'{pg[0]}-{pg[-1]}' if len(pg) > 1 else str(pg[0])) if isinstance(pg, list) else s(pg)
        calls.append(['E', 19 if kn == 30 else kn, ('Key 30, the Call of the Aethyrs' if kn == 30 else f'Key {kn}'), pg, '|'.join(ws), '|'.join(en)])
    assert sum(c[0] == 'E' for c in calls) == 19
else:
    d = json.load(open(f'{rec}/ARCHIVE-BOOK-ENO-0002.json')); by = {}
    for x in d.get('correspondences') or []:
        e = s(x.get('entity'))
        if e.startswith('Angelical word '): by.setdefault(e[15:], {})[s(x.get('key'))] = (s(x.get('value')), s(x.get('page')))
    for w, k in by.items():
        if 'pronunciation (Leitch)' not in k: continue
        said, pg = k['pronunciation (Leitch)']; said = re.sub(r'\s*\[\* Dee left a sound note\]', ' (Dee left a sound note)', said)
        words.append(['E', w, k.get('meaning (Leitch)', ('', ''))[0], said, ('Keys ' + k['found in (Key/Call)'][0]) if 'found in (Key/Call)' in k else '', '', re.sub(r'printed (\d+) \[pdf \d+\]', r'\1', pg)])
json.dump({'books': {'E': LEITCH, **{c: t for c, _, t in BOOKS}}, 'leitch_full': full, 'proofed': proof, 'words': words, 'phrases': phrases, 'letters': letters, 'numbers': numbers, 'calls': calls, 'aethyrs': sorted(aethyrs)}, open(out, 'w'), ensure_ascii=False, separators=(',', ':'))
assert len(aethyrs) == 30 and [a[0] for a in sorted(aethyrs)] == list(range(1, 31)), aethyrs
print('Leitch', sum(w[0] == 'E' for w in words), 'full' if full else 'sampled', '; proofed', proof, ';', len(calls), 'calls;', len(words), 'words;', len(phrases), 'English entries;', len(letters), 'letters;', len(numbers), 'numbers')
