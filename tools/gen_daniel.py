#!/usr/bin/env python3
"""The Daniel almanac (Malhamat Daniyal) omen tables, for the shared almanac screen in the three apps.

Source: 'The Book of Daniel the Prophet / Kitab Daniyal al-Nabi', tr. John Friend (ARCHIVE-UPLD-2026D-12; the owner's copy, in copyright).
Everything here is the reader's paraphrase with pdf pages. The translation is damaged; rows the book does not have are kept as explicit
gap rows ("NOT IN THE BOOK") so the app can say so instead of leaving silence. Owner ruling 6 Dec 2026: the missing lunar days 5-11 are
shown from a parallel lunary in the library (the Grand Albert's days of the Moon, restated), labelled as another book's tradition.
Left out on purpose: the illness-prognosis table (a medical prognosis by weekday) and the child-sex reckonings.
Usage: python3 -I tools/gen_daniel.py <record.json> <out.json> [<out2.json> ...]
"""
import json, sys, re
rec, outs = json.load(open(sys.argv[1], encoding='utf-8')), sys.argv[2:]
assert rec['archive_id'] == 'ARCHIVE-UPLD-2026D-12' and rec.get('status') == 'complete', 'need the complete Daniel record'
MONTHS = [('Tishrin al-Awwal', 10), ('Tishrin al-Thani', 11), ('Kanun al-Awwal', 12), ('Kanun al-Thani', 1), ('Shubat', 2), ('Adhar', 3), ('Nisan', 4), ('Ayyar', 5),
          ('Haziran', 6), ('Tammuz', 7), ('Ab', 8), ('Aylul', 9)]
WANT = [  # (position in the record, id, short title of my own, a word that must be in the record's own name)
    (1, 'lunar_days', 'Days of the lunar month', 'Lunar-day'), (2, 'year_weekday', 'The year by the weekday it enters', 'weekday of its entry'),
    (3, 'year_sign', 'The year by the sign it is born in', 'sign in which the year'), (4, 'halo1', 'Ring around the Moon (first list)', 'revolving sphere'),
    (5, 'halo2', 'Ring around the Moon (second list)', 'Ring around the Moon'), (6, 'meteors', 'Shooting stars', 'Meteors'), (7, 'eclipse_moon', 'Eclipse of the Moon', 'Eclipse'),
    (8, 'rainbow', 'Rainbow', 'Rainbow'), (9, 'thunder', 'Thunder', 'Thunder by month'), (10, 'month_list', "Month list under 'Earthquakes and Thunderbolts'", 'Month list'),
    (11, 'thunderbolt', 'Thunderbolt or earthquake', 'Thunderbolt'), (12, 'lightning', 'Lightning', 'Lightning by month')]
def clean(s): return re.sub(r'\s+', ' ', str(s or '')).strip()
def month_of(key):
    """The Syriac month a row is keyed to, or None for gap rows, lost headings and rows naming several months."""
    k = key.strip()
    if k[:1] in "('" or k.startswith(('Other', 'All other')): return None
    k = re.sub(r'^First of ', '', k)
    for name, n in MONTHS:
        if re.match(re.escape(name) + r'\b', k):
            rest = k[len(name):]
            return None if any(re.search(r'\b' + re.escape(m) + r'\b', rest) for m, _ in MONTHS) else n      # a list of months is a gap row
    return None
tables = []
for pos, tid, title, must in WANT:
    t = rec['omen_tables'][pos]; assert must.lower() in t['name'].lower(), (tid, t['name'])
    rows = []
    for w in t['rows']:
        says = clean(w['says']); gap = says.upper().startswith('NOT IN THE BOOK')
        assert max(len(x) for x in says.split('"')) < 600
        rows.append({'key': clean(w['key']), 'says': says, 'page': clean(w.get('page')), 'gap': gap,
                     'month': None if tid in ('lunar_days', 'year_weekday', 'year_sign') else month_of(w['key'])})
    tables.append({'id': tid, 'title': title, 'printed_as': clean(t['name']), 'keyed_by': clean(t['keyed_by']), 'calendar': clean(t['calendar']),
                   'complete': bool(t['complete']), 'note': clean(t.get('note')), 'rows': rows})
ld = {r['key']: r for r in tables[0]['rows']}
assert [k for k in ld if k.isdigit()] == [str(i) for i in (1, 2, 3, 4, *range(12, 31))] and ld['5-11']['gap'], 'lunar days are not 1-4 and 12-30 any more'
assert [r['key'] for r in tables[1]['rows']] == ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday']
assert sorted(r['month'] for r in tables[9]['rows'] if r['month']) == list(range(1, 13)), 'the complete month list no longer has twelve months'
out = {'version': 1, 'source': {'archive_id': rec['archive_id'], 'title': clean(rec['title']), 'author': clean(rec.get('author')), 'edition': clean(rec.get('edition_note')),
       'public_domain': bool(rec.get('public_domain'))}, 'tables': tables,
       'parallel_lunar_days': {'source': "The Grand Albert, 'Joyful and mournful days' (days of the Moon), pdf pp. 120-121 of the owner's copy; restated",
           'note': 'Not from the Book of Daniel: a European lunary of the same family, shown only for the days this book lacks.',
           'days': {'5': 'A wrong done today does not go unpunished; what is lost is not found; the sick recover with difficulty; dreams are doubtful; one born today is short-lived.',
                    '6': 'A joyful day: good for study; stolen things are easily found; illness is short; keep dreams to yourself and do not rely on them; one born today lives long.',
                    '7': 'Wrongdoers are caught; the book calls it a day for bloodletting (historical); illness is short and easily cured; dreams come true; one born today lives long.',
                    '8': 'Good for travellers, hard for those who fall sick; dreams come true; one born today lives long.',
                    '9': 'Neither joyful nor mournful; illness is serious at its start; dreams take effect soon; one born today lives long.',
                    '10': 'Good for many undertakings; dreams are empty; sorrows are short; illness is grave unless tended quickly; one born today is a great traveller.',
                    '11': 'Good for moving from one land to another; illness is slow to mend; one born today is spiritual, ingenious and long-lived.'}},
       'counts': {'tables': len(tables), 'rows': sum(len(t['rows']) for t in tables), 'gap_rows': sum(r['gap'] for t in tables for r in t['rows'])}}
for o in outs: json.dump(out, open(o, 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
print('daniel almanac:', out['counts'], '->', len(outs), 'files')
