#!/usr/bin/env python3
"""The 72 Genii of the Tetragrammaton (A. M. Janos; record ARCHIVE-BOOK-THE-0022) -> genii.json for the Workshop tool "Genii"
(core/Genii.kt reads it; suite GeniiScreen shows it).

Everything is taken from the mined record and kept as printed: heading, pronunciation, the three name forms (Bardon, Agrippa,
Abulafia, in the book's order), Latin title, office, sign, degrees, dates and time slot, planet, order notes, psalm reference, Rudd.
The book prints no Hebrew letters and no seals; those fields say so. The record's own computable rules (5-degree segment, 20-minute
slot, 5-day span, choir by position) are copied as text; the date spans are parsed from the printed dates so the app can look a date
up by the printed spans, and a span that cannot be read as printed (an end before its start) is kept with its printed text and a
visible note, never silently mended. The printed errors the record lists are attached to each genius they name.

The KJV verse text shown in the app comes from the app's own Psalter (psalms.json, KJV, public domain). When the psalms source is given,
this generator checks the record's quoted verse against it (letters only, case ignored) and stores the result, so the screen can say
where the book's quotation differs from the KJV.

Usage: python3 -I tools/gen_genii.py RECORD.json [--psalms DIR_WITH_Psalms.json] OUT.json [OUT2.json ...]
"""
import json, re, sys

args = sys.argv[1:]
psalms_dir = None
if '--psalms' in args:
    i = args.index('--psalms'); psalms_dir = args[i + 1]; del args[i:i + 2]
rec_path, outs = args[0], args[1:]
rec = json.load(open(rec_path, encoding='utf-8'))
assert rec['archive_id'] == 'ARCHIVE-BOOK-THE-0022', rec['archive_id']
clean = lambda s: re.sub(r'\s+', ' ', str(s or '')).strip()

MONTHS = {m: i + 1 for i, m in enumerate(['jan', 'feb', 'mar', 'apr', 'may', 'jun', 'jul', 'aug', 'sep', 'oct', 'nov', 'dec'])}
def month(s):
    return MONTHS[s.strip().lower()[:3]]

DATE = re.compile(r'^\s*([A-Za-z]+)\.?\s*(\d{1,2})\s*[-\u2013\u2014]\s*(?:([A-Za-z]+)\.?\s*)?(\d{1,2})\s*$')
DAYS_IN = [31, 29, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31]

def parse_span(printed):
    """(sm, sd, em, ed, ok) from a printed span such as 'March 21-25' or 'Aug 29 \u2013 Sept 2'; ok False when the end is before the start."""
    m = DATE.match(printed)
    assert m, printed
    sm, sd = month(m.group(1)), int(m.group(2))
    em = month(m.group(3)) if m.group(3) else sm
    ed = int(m.group(4))
    ok = (em, ed) >= (sm, sd) and ed <= DAYS_IN[em - 1]
    return sm, sd, em, ed, ok

PSALM = re.compile(r'Psalm\s+(\d{1,3}):(\d{1,3})(?:\s*-\s*(\d{1,3}))?')

kjv = None
if psalms_dir:
    kjv = {int(c['chapter']): [v['text'] for v in c['verses']] for c in json.load(open(psalms_dir + '/Psalms.json', encoding='utf-8'))['chapters']}
letters = lambda s: re.sub(r'[^a-z]', '', s.lower())

# Printed errors and oddities the record lists, attached to the genii they name ("#62", "#39").
DIS = [clean(d) for d in rec['disagreements']]
def notes_for(n):
    out = [d for d in DIS if re.search(r'#%d\b' % n, d)]
    if n == 17 or n == 11:
        out += [d for d in DIS if d.startswith('p17: the Genii Index entry for #17') and d not in out]
    return out

genii = []
for g in rec['genii']:
    n = g['number']
    dt = clean(g['dates_and_times_as_printed'])
    dates, _, time = dt.partition(';')
    sm, sd, em, ed, ok = parse_span(dates)
    pm = PSALM.search(g['psalm_reference_normalised'])
    assert pm, (n, g['psalm_reference_normalised'])
    ps, v1 = int(pm.group(1)), int(pm.group(2)); v2 = int(pm.group(3) or v1)
    quoted = clean(g['psalm_text_KJV_verbatim_PD']).strip('\u201c\u201d"')
    match = None
    if kjv is not None:
        app = ' '.join(kjv[ps][v - 1] for v in range(v1, v2 + 1))
        match = letters(app) == letters(quoted)
    forms = [clean(f) for f in g['forms_as_printed_Bardon_Agrippa_Abulafia'].split(',')]
    assert len(forms) == 3, (n, forms)
    genii.append({
        'n': n, 'heading': clean(g['heading_as_printed']), 'pronunciation': clean(g['pronunciation_as_printed']),
        'forms': forms, 'latin': clean(g['latin_as_printed']), 'office': clean(g['office_as_printed']),
        'sign': clean(g['sign']), 'sign_alt': clean(g['sign_alternate_as_printed']), 'degrees': clean(g['degrees_as_printed']),
        'dates_printed': clean(dates), 'time_printed': clean(time), 'span': [sm, sd, em, ed], 'span_ok': ok,
        'planet': clean(g['planet']), 'order_notes': clean(g['order_notes_as_printed']), 'choir': clean(g['choir_by_position_derived']),
        'psalm_printed': clean(g['psalm_reference_as_printed']), 'psalm': ps, 'verse_from': v1, 'verse_to': v2,
        'kjv_quoted': quoted, 'kjv_matches_app': match, 'rudd': clean(g['rudd_as_printed']),
        'hebrew': 'not printed in the book (it gives only the Roman-letter heading)', 'seal': 'not given in the book (no seal or sigil is printed or described)',
        'page': clean(g['page']), 'notes': notes_for(n)})

assert [x['n'] for x in genii] == list(range(1, 73))
# The degree windows must agree with the 5-degree rule of the record (genius n covers ((n-1)*5, n*5] within its sign).
SIGNS = ['Aries', 'Taurus', 'Gemini', 'Cancer', 'Leo', 'Virgo', 'Libra', 'Scorpio', 'Sagittarius', 'Capricorn', 'Aquarius', 'Pisces']
for x in genii:
    assert x['sign'] == SIGNS[(x['n'] - 1) // 6], (x['n'], x['sign'])
    lo = int(re.match(r'(\d+)', x['degrees']).group(1)); assert lo == ((x['n'] - 1) % 6) * 5, (x['n'], x['degrees'])

# Coverage of the year by the printed spans (for the screen's note and the test): dates no valid span covers, and dates two spans cover.
def covers(x, m, d):
    sm, sd, em, ed = x['span']; return x['span_ok'] and (sm, sd) <= (m, d) <= (em, ed)
gaps, overlaps = [], []
for m in range(1, 13):
    for d in range(1, DAYS_IN[m - 1] + 1):
        hit = [x['n'] for x in genii if covers(x, m, d)]
        if not hit: gaps.append('%d-%d' % (m, d))
        elif len(hit) > 1: overlaps.append('%d-%d:%s' % (m, d, '/'.join(map(str, hit))))

rules = [{'name': clean(r['name']), 'procedure': clean(r['procedure']), 'example': clean(r['example']), 'page': clean(r['page'])} for r in rec['computable_rules']]
rite = rec['rituals'][0]
out = {'version': 1,
       'source': {'archive_id': rec['archive_id'], 'title': clean(rec['title']), 'author': clean(rec['author']), 'rights': 'in copyright (modern); KJV verses public domain; names, numbers, degrees and dates exact; prose restated'},
       'rules': rules, 'disagreements': DIS, 'safety': [clean(s) for s in rec['safety']], 'open_questions': [clean(s) for s in rec['open_questions']],
       'method': {'name': clean(rite['name']), 'pages': clean(rite['pages']), 'timing': clean(rite['timing']), 'steps': [clean(s) for s in rite['steps']],
                  'preparation': clean(rite['preparation']), 'cautions': [clean(c) for c in rite['cautions']], 'notes': clean(rite['notes'])},
       'gaps': gaps, 'overlaps': overlaps, 'genii': genii}
for o in outs:
    json.dump(out, open(o, 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
print('genii: %d; spans not readable as printed: %s; dates no printed span covers: %d (%s); dates two spans cover: %s; KJV quotations differing from the app: %s' % (
    len(genii), [x['n'] for x in genii if not x['span_ok']], len(gaps), ', '.join(gaps[:8]), ', '.join(overlaps),
    'not checked' if kjv is None else [x['n'] for x in genii if x['kjv_matches_app'] is False]))
