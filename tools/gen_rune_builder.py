"""Rune builder data: Michael Kelly, Aegishjalmur: The Book of Dragon Runes (2011), mined into ARCHIVE-BOOK-NOR-0003.

The book is in copyright. The record restates its prose; rune names, sounds, numbers and the rune songs (letter strings) are exact as
printed. This generator copies what the record holds, adding nothing of the app's own:
  runes        the 24 rows of the book's table (p. 25-26): number, name as Kelly spells it, sound, primary meaning, his Draconian meaning,
               the stadha posture (in words; the posture pictures are not transcribed) and the rune song lines, each with its page
  song_method  the breath rule for singing (p. 99-100), the song structure note and the pronunciation key (p. 100-101)
  bind_rule, helm_rules, sum_rule   the record's computable rules, as worded there
  helm_presets the Galdrabok helms (18) and the time-travel helm: the composition in words, the runes used, the page, and "drawable"
               only where the record gives the construction in enough words to draw it without guessing (the simplest form only)
  rites        the book's rites with cautions, hazard and flag, in the record's order. A rite flagged baneful/coercive by the record,
               or by the shared rule (tools/harm_rules.py), carries flag reasons; one with a hazard list carries it. Neither kind is
               ever offered as a practice by the screen.
  practices    breath and study practices (p. 68-69 and on), never including a hazard-flagged rite

Usage: python3 -I tools/gen_rune_builder.py RECORDS_DIR OUT_JSON [OUT_JSON ...]
"""
import json, os, re, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from harm_rules import clean, harm_reasons  # noqa: E402

ID = 'ARCHIVE-BOOK-NOR-0003'
s = clean


def row(d, entity, key):
    return next((c for c in d['correspondences'] if s(c['entity']) == entity and s(c['key']) == key), None)


def build(rd, outs):
    p = os.path.join(rd, ID + '.json')
    if not os.path.exists(p):
        for o in outs: json.dump({'missing': True}, open(o, 'w', encoding='utf-8'))
        return None
    d = json.load(open(p, encoding='utf-8'))
    runes = []
    for c in d['correspondences']:
        m = re.match(r'Elder Futhark rune (\d+) (\w+)$', s(c['entity']))
        if not m or s(c['key']) != 'number / name / sound / meaning (book table)': continue
        n, name = int(m.group(1)), m.group(2)
        v = s(c['value'])
        sound = re.search(r"sound value '([^']*)'", v); meaning = re.search(r"primary meaning '([^']*)'", v)
        runes.append({'n': n, 'name': name, 'sound': sound.group(1) if sound else '', 'meaning': meaning.group(1) if meaning else '', 'table_page': s(c['page'])})
    runes.sort(key=lambda r: r['n'])
    assert [r['n'] for r in runes] == list(range(1, 25)), [r['n'] for r in runes]
    # the text spells some names differently from the table (the record's disagreements: nauthiz/naudhiz)
    alias = {'nauthiz': ['naudhiz', 'nauthiz']}
    for r in runes:
        names = alias.get(r['name'], [r['name']])
        def find(key):
            for nm in names:
                x = row(d, 'rune ' + nm, key)
                if x: return x
            return None
        dm, po, so = find('Draconian meaning (Kelly)'), find('stadha posture'), find("rune song (galdor, exact as printed; lines separated by ' / ')")
        r['draconian'] = s(dm and dm['value']); r['draconian_page'] = s(dm and dm['page'])
        r['posture'] = s(po and po['value']); r['posture_page'] = s(po and po['page'])
        r['song'] = [x.strip() for x in s(so and so['value']).split(' / ') if x.strip()]; r['song_page'] = s(so and so['page'])
    assert all(r['song'] for r in runes), [r['name'] for r in runes if not r['song']]
    assert len({r['name'] for r in runes}) == 24
    method = {k: (lambda x: {'text': s(x and x['value']), 'page': s(x and x['page'])})(row(d, 'rune songs', k)) for k in ('breath method', 'structure', 'pronunciation key')}
    singing = next((r for r in d['rituals'] if s(r['name']).startswith('Rune Singing')), None)
    if singing: method['daily'] = {'text': s(singing['timing']), 'page': s(singing['pages'])}
    rules = {s(r['name']): {'procedure': s(r['procedure']), 'example': s(r['example']), 'page': s(r['page'])} for r in d['computable_rules']}
    comp = {s(c['entity']): c for c in d['correspondences'] if s(c['key']) == 'rune composition of helm'}
    used = {s(c['entity']): c for c in d['correspondences'] if s(c['key']) == 'runes used (computable list)'}
    flags = {}
    for r in d['rituals']:
        m = re.match(r"Fafnir's Galdrab.k, spell (\d+)", s(r['name']))
        if m:
            reasons, _ = harm_reasons(r, s(r['name']), s(r.get('purpose')), [s(w) for w in r.get('words', [])], [s(x) for x in r.get('steps', [])])
            flags[int(m.group(1))] = (reasons, s(r.get('purpose')))
    presets = []
    for ent, c in comp.items():
        m = re.match(r'Galdrabok spell (\d+) (.+)$', ent); n = int(m.group(1))
        u = next((v for k, v in used.items() if re.match(r'Galdrabok spell %d\b' % n, k)), None)
        reasons, purpose = flags.get(n, ([], ''))
        presets.append({'id': 'galdrabok%d' % n, 'name': "Fafnir's Galdrabok %d: %s" % (n, m.group(2)), 'purpose': purpose, 'composition': s(c['value']),
                        'runes': [x.strip() for x in s(u and u['value']).split(',') if x.strip()], 'page': s(c['page']),
                        'flag': reasons, 'drawable': False,
                        'why_not_drawn': 'The record gives the runes and their roles in words, not where each stands on the helm; the seal is printed on the page.'})
    presets.sort(key=lambda x: int(x['id'][9:]))
    simple = row(d, 'Helm of Awe (simplest form, from image)', 'shape')
    if simple:
        presets.insert(0, {'id': 'simplest', 'name': 'Helm of Awe, simplest form', 'purpose': 'aggressive defence; protective talisman (the helm rule)',
                           'composition': s(simple['value']), 'runes': ['elhaz'], 'page': s(simple['page']), 'flag': [], 'drawable': True,
                           'arms': 4, 'terminal': 'elhaz', 'why_not_drawn': ''})
    tt = rules.get('Helm of Awe time-travel design')
    if tt:
        presets.append({'id': 'timetravel', 'name': 'Helm of Awe for time travel (core only)', 'purpose': 'mental time travel (the author calls it experimental)',
                        'composition': tt['procedure'], 'runes': ['elhaz', 'raidho', 'gebo', 'hagalaz', 'isa', 'jera', 'eihwaz', 'dagaz'], 'page': tt['page'],
                        'flag': [], 'drawable': True, 'arms': 4, 'terminal': 'elhaz',
                        'why_not_drawn': 'Only the core (a cross with an elhaz at each arm end) is drawn; the book leaves the place of the other runes to the practitioner.'})
    rites = []
    for r in d['rituals']:
        reasons, _ = harm_reasons(r, s(r['name']), s(r.get('purpose')), [s(w) for w in r.get('words', [])], [s(x) for x in r.get('steps', [])])
        rites.append({'name': s(r['name']), 'category': s(r.get('category')), 'purpose': s(r.get('purpose')), 'pages': s(r.get('pages')),
                      'timing': s(r.get('timing')), 'materials': s(r.get('materials')), 'preparation': s(r.get('preparation')),
                      'steps': [s(x) for x in r.get('steps', [])], 'cautions': [s(x) for x in (r.get('cautions') or [])],
                      'hazard': [s(x) for x in (r.get('hazard') or [])], 'flag': reasons, 'words_status': s(r.get('words_status'))})
    practices = [{'name': s(x['name']), 'type': s(x['type']), 'steps': [s(t) for t in x['steps']], 'duration': s(x['duration']), 'page': s(x['page'])}
                 for x in d['practices'] if x['type'] in ('breath', 'meditation', 'study')]
    out = {'source': {'archive_id': ID, 'title': s(d['title']), 'author': s(d['author']), 'edition': s(d['edition_note']),
                      'rights': 'In copyright: prose restated by the record; rune names, sounds, numbers and rune songs exact as printed.',
                      'page_note': 'Pages are PDF pages of your copy, as the record gives them.'},
           'runes': runes, 'song_method': method,
           'bind_rule': rules.get('Bind rune construction (Kelly)'), 'helm_rules': rules.get('Helm of Awe (\u00c6gishj\u00e1lmur) geometry'),
           'helm_charging': rules.get('Helm charging and sending'), 'sum_rule': rules.get('Rune number sum for a formula'),
           'helm_presets': presets, 'rites': rites, 'practices': practices, 'safety': [s(x) for x in d['safety']],
           'disagreements': [s(x) for x in d['disagreements']]}
    for o in outs:
        os.makedirs(os.path.dirname(os.path.abspath(o)), exist_ok=True)
        with open(o, 'w', encoding='utf-8') as fh: json.dump(out, fh, ensure_ascii=False, indent=0)
    return out


if __name__ == '__main__':
    if len(sys.argv) < 3: sys.exit(__doc__)
    r = build(sys.argv[1], sys.argv[2:])
    if r is None: print('rune_builder: record missing, wrote an empty file')
    else: print('rune_builder: %d runes, %d helm presets (%d drawable), %d rites (%d flagged, %d with hazards)' % (
        len(r['runes']), len(r['helm_presets']), sum(p['drawable'] for p in r['helm_presets']), len(r['rites']),
        sum(bool(x['flag']) for x in r['rites']), sum(bool(x['hazard']) for x in r['rites'])))
