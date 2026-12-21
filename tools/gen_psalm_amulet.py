#!/usr/bin/env python3
"""Swart, The Book of Magical Psalms Part 2 (Psalms 42-89; record ARCHIVE-BOOK-KAB-0014) -> psalm_amulet.json for the Workshop tool
"Psalm amulets" (core/PsalmAmulet.kt reads it; suite PsalmAmuletScreen shows it beside the app's psalm_use table, labelled by source).

From the record only:
  uses        each psalm's uses as the record restates them (one card per record entry, every step kept, with page). Psalm numbers are
              read from the entry's own name. Flagged by the record's ethics flag or by the one harm rule (tools/harm_rules.py); flagged
              uses are kept in full and shown only behind the app's "Show flagged workings" switch.
  index       the book's Index of Magical Applications (21 categories): need -> psalm and verse references, with page.
  constructs  the Divine Name constructs and barbarous words with their transliteration exactly as recorded. Hebrew letters are given
              only where the record holds them as read (the Psalm 67 disk, by letter names; rows the reader marked uncertain are not
              given). Where the record says the Hebrew is garbled or uncertain the construct says "needs checking against the page
              image" and no letters are supplied. The cipher derivations the record states (Atbash, Albam, Achas Beta, Ayak Bachar) are
              listed with their psalm and verse so the cipher calculator can check them.
  objects, timing rules, safety notes, disagreements, open questions: as recorded.

Usage: python3 -I tools/gen_psalm_amulet.py RECORD.json OUT.json [OUT2.json ...]
"""
import importlib.util, json, os, re, sys

_spec = importlib.util.spec_from_file_location('harm_rules', os.path.join(os.path.dirname(os.path.abspath(__file__)), 'harm_rules.py'))
hr = importlib.util.module_from_spec(_spec); _spec.loader.exec_module(hr)

rec, outs = json.load(open(sys.argv[1], encoding='utf-8')), sys.argv[2:]
assert rec['archive_id'] == 'ARCHIVE-BOOK-KAB-0014', rec['archive_id']
one = lambda s: re.sub(r'\s+', ' ', str(s or '')).strip()
SOURCE = 'Swart, The Book of Magical Psalms Part 2 (2022)'

def psalms_in(text):
    """Psalm numbers an entry names: 'Psalm 42', 'Psalms 41, 42, 43', 'Ps 46', 'Psalm 67 construct'."""
    out = []
    for m in re.finditer(r'\b(?:Psalms?|Pss?\.?)\s+((?:\d{1,3}(?::\d{1,3}(?:[-,]\s?\d{1,3})*)?(?:\s*(?:,|and|&)\s*)?)+)', text):
        for n in re.findall(r'(?<![:\d])(\d{1,3})(?::\d+(?:[-,]\s?\d+)*)?', m.group(1)):
            n = int(n)
            if 1 <= n <= 150 and n not in out: out.append(n)
    return out

WORDS = {'once': 1, 'twice': 2, 'three': 3, 'four': 4, 'five': 5, 'six': 6, 'seven': 7, 'eight': 8, 'nine': 9, 'ten': 10, 'eleven': 11, 'twelve': 12,
         'thirteen': 13, 'fourteen': 14, 'fifteen': 15, 'eighteen': 18, 'twenty-three': 23, 'thirty': 30, 'forty': 40, 'seventy-two': 72, 'hundred': 100}
def counts_in(text):
    """Recitation counts the entry states ('seven times', '3 times', 'twice'), for the counter's presets."""
    out = []
    for m in re.finditer(r'\b(\d{1,3}|' + '|'.join(sorted(WORDS, key=len, reverse=True)) + r')\s+times\b', text, re.I):
        v = m.group(1).lower(); n = int(v) if v.isdigit() else WORDS[v]
        if 1 <= n <= 1000 and n not in out: out.append(n)
    for w, n in (('twice', 2), ('once', 1)):
        if re.search(r'\b' + w + r'\b', text, re.I) and n not in out: out.append(n)
    return sorted(out)

def flag(name, steps, ethics=''):
    if ethics and ethics.lower() not in ('none', 'no', 'false', 'n/a'): return 'the record flags it: ' + ethics
    why = hr.is_harmful(name, ' '.join(steps))
    return ('by the app\'s harm rule (' + why + ')') if why else ''

uses = []
for i, s in enumerate(rec['spells']):
    name, steps = one(s['name']), [one(x) for x in s['steps']]
    ps = psalms_in(name) or psalms_in(' '.join(steps))[:1]
    uses.append({'id': 'kab14-s%03d' % i, 'name': name, 'psalms': ps, 'category': one(s['purpose_category']), 'method': one(s['method']),
                 'timing': one(s['timing']), 'steps': steps, 'page': one(s['page']), 'counts': counts_in(' '.join(steps + [one(s['timing'])])),
                 'flag': flag(name, steps), 'kind': 'use'})
for i, r in enumerate(rec['rituals']):
    name, steps = one(r['name']), [one(x) for x in r['steps']]
    uses.append({'id': 'kab14-r%02d' % i, 'name': name, 'psalms': psalms_in(name) or psalms_in(' '.join(steps))[:1], 'category': one(r['category']),
                 'method': 'rite', 'timing': one(r['timing']), 'steps': steps, 'page': one(r['pages']), 'counts': counts_in(' '.join(steps + [one(r['timing'])])),
                 'flag': flag(name, steps, one(r.get('ethics_flag'))), 'kind': 'rite', 'materials': one(r['materials']), 'preparation': one(r['preparation']),
                 'words': [one(w) for w in r['words']], 'words_status': one(r['words_status']), 'cautions': [one(c) for c in r['cautions']],
                 'withheld': one(r['withheld']), 'notes': one(r['notes'])})
assert sum(1 for u in uses if not u['psalms']) <= 3, [u['name'] for u in uses if not u['psalms']]

index = []
for c in rec['correspondences']:
    if not c['key'].startswith('Index of Magical Applications'): continue
    cat = one(c['key'].split(',', 1)[1]).rstrip(',')
    refs = one(c['value']).replace('Part 2 psalms:', '').strip()
    nums = [int(x) for x in re.findall(r'(?<![:\d])(\d{1,3})(?=(?::|;|$|\s|,))', refs) if 1 <= int(x) <= 150]
    need = one(c['entity'])
    index.append({'need': need, 'category': cat, 'refs': refs, 'psalms': sorted(set(nums)), 'page': one(c['page']), 'flag': flag(need, [])})

# Hebrew held by the record: the Ps 67 disk by letter names (row 3 marked uncertain by the reader).
LETTER = {'Alef': 'א', 'Bet': 'ב', 'Gimel': 'ג', 'Dalet': 'ד', 'He': 'ה', 'Heh': 'ה', 'Vav': 'ו', 'Zayin': 'ז', 'Chet': 'ח', 'Tet': 'ט', 'Yod': 'י',
          'Kaf': 'כ', 'Lamed': 'ל', 'Mem': 'מ', 'Nun': 'נ', 'Samech': 'ס', 'Ayin': 'ע', 'Pe': 'פ', 'Tzade': 'צ', 'Kof': 'ק', 'Resh': 'ר', 'Shin': 'ש', 'Tav': 'ת'}
objects = []
for o in rec['objects']:
    d = {k: one(o.get(k)) for k in ('type', 'name', 'purpose', 'material', 'timing', 'consecration', 'page')}
    d['hebrew_rows'] = []; d['hebrew_note'] = ''
    if 'miscarriage disk' in d['name']:
        m = re.search(r'rows as printed: (.+?) \(row (\d) reading uncertain', d['purpose']); assert m, d['purpose']
        bad = int(m.group(2))
        for k, row in enumerate(m.group(1).split('/'), 1):
            if k == bad: d['hebrew_rows'].append(''); continue
            d['hebrew_rows'].append(''.join(LETTER[w] for w in row.split()))
        d['hebrew_note'] = 'Rows as the reader read them from the page image (letter names in the record); row %d was uncertain and needs checking against the page image (p. %s).' % (bad, d['page'])
    elif re.search(r'[\u0590-\u05FF]', d['purpose']):
        d['purpose'] = re.sub(r'cells as printed.*$', 'cells read from the page image, some letters uncertain', d['purpose'])
        d['hebrew_note'] = 'The record holds a partial reading of this square from the page image with letters marked uncertain; needs checking against the page image (p. %s). No letters are shown here.' % d['page']
    objects.append(d)
assert not any(re.search(r'[\u0590-\u05FF]', json.dumps({k: v for k, v in o.items() if k != 'hebrew_rows'}, ensure_ascii=False)) for o in objects)

# Pages whose Hebrew the record calls garbled.
GARBLED_PAGES = set()
for q in rec['open_questions']:
    if 'garbled' in q or 'image' in q:
        GARBLED_PAGES |= set(re.findall(r'\bpp?\s*(\d{2,3})', q)) | set(re.findall(r',\s*(\d{2,3})\b', q))
constructs = []
for n in rec['names']:
    page = one(n['page'])
    garbled = any(p in GARBLED_PAGES for p in re.findall(r'\d+', page))
    constructs.append({'name': one(n['name']), 'kind': one(n['kind']), 'role': one(n['role']), 'page': page,
                       'hebrew': 'needs checking against the page image (p. %s): the record says the Hebrew on this page is garbled in the text layer' % page if garbled
                                 else 'the record holds the transliteration only; Hebrew letters not held'})
CIPHER = re.compile(r'Atbash|Albam|Albach|Achas Beta|Ayak Bachar', re.I)
derivations = []
for s in rec['spells'] + rec['rituals']:
    for st in (s.get('steps') or []) + (s.get('words') or []):
        st = one(st)
        if CIPHER.search(st): derivations.append({'text': st, 'psalms': psalms_in(one(s['name'])), 'page': one(s.get('page') or s.get('pages')),
                                                   'garbled': bool(re.search(r'garbled|uncertain|obscure|not reconstructed', st, re.I))})

out = {'version': 1,
       'source': {'archive_id': rec['archive_id'], 'title': one(rec['title']), 'author': one(rec['author']), 'short': SOURCE,
                  'rights': 'in copyright (2022): procedures restated with pages; names and words of power exact as transliterated; Hebrew Bible verses public domain'},
       'page_note': one(rec['coverage'].get('offset')), 'hebrew_note': one(rec['coverage'].get('hebrew_note')),
       'uses': uses, 'index': index, 'constructs': constructs, 'derivations': derivations, 'objects': objects,
       'timing_rules': [{k: one(t[k]) for k in ('rule', 'applies_to', 'page')} for t in rec['timing_rules']],
       'spoken': [{k: one(x.get(k)) for k in ('title', 'opening_words', 'page')} for x in rec['spoken']],
       'safety': [one(s) for s in rec['safety']], 'disagreements': [one(d.get('topic') or d.get('point')) + ': ' + one(d.get('detail')) + ' (p. ' + one(d.get('page')) + ')' for d in rec['disagreements']],
       'open_questions': [one(q) for q in rec['open_questions']]}
for o in outs:
    json.dump(out, open(o, 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
print('psalm_amulet: %d uses (%d flagged, %d with counts), %d index entries (%d flagged), %d constructs (%d need the page image), %d cipher derivations, %d objects' % (
    len(uses), sum(1 for u in uses if u['flag']), sum(1 for u in uses if u['counts']), len(index), sum(1 for x in index if x['flag']),
    len(constructs), sum(1 for c in constructs if c['hebrew'].startswith('needs')), len(derivations), len(objects)))
