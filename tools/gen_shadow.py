#!/usr/bin/env python3
"""Shadow work for the app, from two reading records: Shannon Knight, Dark Shadow, Golden Shadow (ARCHIVE-BOOK-DIV-0008) and Margarita Mistica,
The Esoteric Carl Jung (ARCHIVE-BOOK-PSY-0001). Everything is as the records hold it: prompts restated as questions, exercises as restated steps, each with
its page; the books' own safeguards whole. Nothing is added but the file's structure. Usage: gen_shadow.py <records dir> <out.json>"""
import json, sys, re
rec, out = sys.argv[1], sys.argv[2]
BOOKS = {'K': ('ARCHIVE-BOOK-DIV-0008', 'Knight, Dark Shadow, Golden Shadow'), 'M': ('ARCHIVE-BOOK-PSY-0001', 'Mística, The Esoteric Carl Jung')}
def s(x): return re.sub(r'\s+', ' ', str(x if x is not None else '')).strip()
def clean(v): return '' if s(v).lower() in ('not stated', 'none stated', 'none given', 'none', 'none given on this page') or s(v).lower().startswith('none given') else s(v)
prompts, spreads, works, ideas, gate, rules = [], [], [], [], [], []
for code, (aid, title) in BOOKS.items():
    d = json.load(open(f'{rec}/{aid}.json'))
    for x in d.get('safety') or []:
        if not s(x).startswith("(reader's)"): gate.append([code, s(x)])   # a reader's own note is not the book's safeguard; the app adds its own line and says it is the app's
    for x in d.get('design_rules') or []: rules.append([code, s(x.get('topic')), s(x.get('rule')), s(x.get('page'))])
    for x in d.get('journal_prompts') or []: prompts.append([code, s(x.get('group')), s(x.get('prompt')), s(x.get('page')), int(x['day']) if str(x.get('day', '')).isdigit() else 0])
    for x in d.get('tarot_spreads') or []:
        spreads.append({'book': code, 'name': s(x.get('name')), 'purpose': s(x.get('purpose')), 'theme': s(x.get('theme')), 'needs': clean(x.get('needs')), 'page': s(x.get('page') or x.get('pages')),
                        'positions': [[s(p.get('position')), s(p.get('asks'))] for p in x.get('positions') or []], 'steps': [re.sub(r'^\d+\.\s*', '', s(t)) for t in x.get('steps') or []], 'warning': clean(x.get('warning') or x.get('book_warning'))})
    for kind, key in (('practice', 'practices'), ('rite', 'rituals')):
        for x in d.get(key) or []:
            works.append({'book': code, 'kind': s(x.get('type')) or kind, 'name': s(x.get('name')), 'purpose': s(x.get('purpose')), 'theme': s(x.get('theme')), 'materials': clean(x.get('materials')), 'page': s(x.get('page') or x.get('pages')),
                          'steps': [re.sub(r'^\d+\.\s*', '', s(t)) for t in x.get('steps') or []], 'duration': clean(x.get('duration')), 'frequency': clean(x.get('frequency')), 'record': clean(x.get('record_afterwards')),
                          'warning': '; '.join(t for t in [clean(x.get('book_warning')), clean(x.get('warning')), clean(x.get('hazards')), ('flagged by the reader: ' + s(x.get('ethics_flag')) if x.get('ethics_flag') else '')] if t)})
    for x in d.get('definitions') or []: ideas.append([code, s(x.get('term')), s(x.get('meaning')), s(x.get('attribution')), s(x.get('page'))])
course = sorted([p for p in prompts if p[4]], key=lambda p: p[4])
json.dump({'books': {k: v[1] for k, v in BOOKS.items()}, 'gate': gate, 'rules': rules, 'prompts': prompts, 'spreads': spreads, 'works': works, 'ideas': ideas}, open(out, 'w'), ensure_ascii=False)
print(len(prompts), 'prompts;', len({p[4] for p in course}), 'course days;', len(spreads), 'spreads;', len(works), 'exercises and rites;', len(ideas), 'ideas;', len(gate), 'safeguards;', sum(bool(w['warning']) for w in works), 'with a warning')
