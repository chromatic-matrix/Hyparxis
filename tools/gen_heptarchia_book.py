#!/usr/bin/env python3
"""Easy Enochian: 7 Planetary Powers (Hieronomous Goldsmith, 2025; record ARCHIVE-BOOK-ENO-0008) -> heptarchia_book.json for the
Workshop tool "Heptarchia" (core/HeptarchiaBook.kt reads it; suite HeptarchiaScreen shows it).

Kept apart from Dee's own Compendium (ENO-0006, tools/gen_heptarchia.py -> heptarchia.json), which the screen shows beside it.
From the record only: names exactly as printed (capitals as the book prints them), day, planet, the hour each works in (the book's
table, pp. 19-20, which the book attributes to Dee), offices, the goal table, the timing fallback ladder, the workings with their
steps (the reader's restatement with pages), Dee's public-domain texts verbatim where the record holds them (Oration, the two Keys,
the conjurations of Carmara and Hagonel, Gloria Patri, Lord's Prayer), and what the book leaves out (seals, ministers, per-entity
conjurations, the Prayer of Enoch). A working whose words the record does not hold says so; nothing is supplied from elsewhere.

Usage: python3 -I tools/gen_heptarchia_book.py RECORD.json OUT.json [OUT2.json ...]
"""
import json, re, sys

rec, outs = json.load(open(sys.argv[1], encoding='utf-8')), sys.argv[2:]
assert rec['archive_id'] == 'ARCHIVE-BOOK-ENO-0008', rec['archive_id']
clean = lambda s: re.sub(r'[ \t]+', ' ', str(s or '')).strip()
one = lambda s: re.sub(r'\s+', ' ', str(s or '')).strip()
DAYS = ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday']
PLANET = {'Sol': 'Sun', 'Luna': 'Moon', 'Sun': 'Sun', 'Moon': 'Moon', 'Mars': 'Mars', 'Mercury': 'Mercury', 'Jupiter': 'Jupiter', 'Venus': 'Venus', 'Saturn': 'Saturn'}
DAY_PLANET = dict(zip(DAYS, ['Sun', 'Moon', 'Mars', 'Mercury', 'Jupiter', 'Venus', 'Saturn']))

C = rec['correspondences']
def corr(entity, key):
    for c in C:
        if c['entity'] == entity and c['key'] == key: return one(c['value']), one(c['page'])
    return None, None
NAMES = {n['name']: n for n in rec['names']}

entities = []
for c in C:
    if c['key'] != 'day / planet': continue
    name = c['entity']; v = one(c['value'])
    m = re.match(r'(King|Prince) of (\w+)', v); assert m, v
    role, day = m.group(1), m.group(2); assert day in DAYS, v
    hour, hour_page = corr(name, 'hour of working'); office, office_page = corr(name, 'office / specialty')
    hm = re.match(r'hour of (\w+)', hour); assert hm, hour
    hp = PLANET[hm.group(1)]
    nrole = one(NAMES.get(name, {}).get('role', ''))
    pron = re.search(r'pronounced ([^.;]+)', nrole)
    best = re.search(r'Best for: (.+?)(?:\. Book|$)', nrole)
    entities.append({'name': name, 'role': role, 'day': day, 'planet': DAY_PLANET[day], 'hour_planet': hp, 'hour_page': hour_page,
                     'office': office, 'office_page': office_page, 'pronunciation': pron.group(1).strip() if pron else '',
                     'best_for': best.group(1).strip().rstrip('.') if best else '', 'summary': nrole, 'page': one(c['page'])})
assert len(entities) == 14 and sum(e['role'] == 'King' for e in entities) == 7, len(entities)
for e in entities:
    if e['role'] == 'King': assert e['hour_planet'] == e['planet'], e     # the book: a King works in the hour of his own planet
assert len({e['hour_planet'] for e in entities if e['role'] == 'Prince'}) == 7

executives = [{'name': n, 'summary': one(NAMES[n]['role']), 'page': one(NAMES[n]['page'])} for n in ('CARMARA', 'HAGONEL')]
any_time, any_page = corr('CARMARA / HAGONEL', 'timing')

goals = []
for c in C:
    m = re.match(r'Goal: (.+)', c['entity'])
    if not m: continue
    who, day, kind = [one(x) for x in c['value'].split(';')]
    goals.append({'goal': m.group(1), 'entities': [w.strip().upper() for w in who.split('+')], 'day': day, 'type': kind, 'page': one(c['page'])})
assert len(goals) == 14, len(goals)
names_upper = {e['name'] for e in entities} | {'CARMARA', 'HAGONEL'}
for g in goals: assert all(w in names_upper for w in g['entities']), g

ladder_rule = next(t for t in rec['timing_rules'] if t['applies_to'] == 'fallback hierarchy')
ladder = []
for part in one(ladder_rule['rule']).split(';'):
    k, _, v = part.partition(':'); ladder.append({'level': k.strip(), 'rule': v.strip()})
assert [x['level'] for x in ladder] == ['Best', 'Good', 'Acceptable', 'Backup', 'Emergency'], ladder

def working(r):
    status = one(r['words_status'])
    pd = status.lower().startswith('verbatim pd')
    words = [clean(w) for w in r['words']]
    return {'name': one(r['name']), 'category': one(r['category']), 'pages': one(r['pages']), 'timing': one(r['timing']),
            'materials': one(r['materials']), 'preparation': one(r['preparation']), 'steps': [one(s) for s in r['steps']],
            'texts': words if pd else [], 'names': [] if pd else words, 'words_status': status,
            'spoken': [{'slot': one(s.get('slot')), 'opening': one(s.get('opening_words')), 'length': one(s.get('length')), 'page': one(s.get('page'))} for s in r.get('spoken') or []],
            'cautions': [one(c) for c in r['cautions']], 'notes': one(r['notes']), 'flag': one(r.get('ethics_flag'))}
workings = [working(r) for r in rec['rituals']]
nine = next(w for w in workings if w['name'].startswith('Full nine-phase'))
assert len(nine['steps']) >= 20

# The licence to depart the book gives: the record holds only its opening words and pages (the text is in the book, pp. 8 and 32).
lic = max((s for w in workings for s in w['spoken'] if s['slot'] == 'License to Depart'), key=lambda s: len(s['page']))

out = {'version': 1,
       'source': {'archive_id': rec['archive_id'], 'title': one(rec['title']), 'author': one(rec['author']),
                  'rights': 'in copyright (2025); Dee, the Keys, Gloria Patri and the Lord\'s Prayer public domain and verbatim; the author\'s prose restated with pages'},
       'summary': one(rec['summary']), 'entities': entities, 'executives': executives, 'any_time': any_time, 'any_time_page': any_page,
       'goals': goals, 'ladder': ladder, 'ladder_page': one(ladder_rule['page']),
       'timing_rules': [{'rule': one(t['rule']), 'applies_to': one(t['applies_to']), 'page': one(t['page'])} for t in rec['timing_rules']],
       'hour_rule': next(one(c['procedure']) + ' (example: ' + one(c['example']) + ')' for c in rec['computable_rules']),
       'workings': workings, 'licence': lic,
       'practices': [{'name': one(p['name']), 'steps': [one(s) for s in p['steps']], 'page': one(p['page'])} for p in rec['practices']],
       'omissions': [one(q) for q in rec['open_questions']], 'disagreements': [one(d) for d in rec['disagreements']], 'safety': [one(s) for s in rec['safety']]}
for o in outs:
    json.dump(out, open(o, 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
print('heptarchia_book: %d entities, %d goals, %d workings (%d with Dee/PD texts), licence opening "%s" p. %s' % (
    len(entities), len(goals), len(workings), sum(1 for w in workings if w['texts']), lic['opening'], lic['page']))
