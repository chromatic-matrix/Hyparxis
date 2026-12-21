"""Geomancy workbench data: John Michael Greer, Earth Divination, Earth Magic (Llewellyn 1999), mined into ARCHIVE-BOOK-DIV-0011,
with what the other mined books say about the same sixteen figures set beside it (never merged).

The book is in copyright. The record restates it in its own words; this generator copies what the record holds and adds nothing of
the app's own except two things, each labelled where it is shown:
  * "polarity": the app's reading of a source's own wording (F favourable, U unfavourable, M mixed, N neutral), used only to mark
    where the sources differ. The book prints no favourable/unfavourable list; the record's derived class for Greer is the reader's.
  * "differs": a field (planet, sign, element, verdict) on which the sources' values are not the same.

Pages: Greer's pages are PDF pages of the owner's copy as the record gives them (printed page = PDF page - 9, the record's edition
note). Other books' pages are as their records give them.

Output (one JSON file): source, figures, houses, triplicities, rules, sigils, spirit_sigils, elements, talisman_rites, sigil_choice,
practices, course_timing, safety, disagreements, open_questions, others (per figure), compare (per figure).

Usage: python3 -I tools/gen_geomancy_earth.py RECORDS_DIR OUT_JSON [OUT_JSON ...]
"""
import json, os, re, sys

ID = 'ARCHIVE-BOOK-DIV-0011'
FIGS = ['Puer', 'Amissio', 'Albus', 'Populus', 'Fortuna Major', 'Conjunctio', 'Puella', 'Rubeus', 'Acquisitio', 'Carcer', 'Tristitia',
        'Laetitia', 'Cauda Draconis', 'Caput Draconis', 'Fortuna Minor', 'Via']
ORD = {'first': 1, 'second': 2, 'third': 3, 'fourth': 4, 'fifth': 5, 'sixth': 6, 'seventh': 7, 'eighth': 8, 'ninth': 9, 'tenth': 10,
       'eleventh': 11, 'twelfth': 12}
ELEMENT_PARAMS = {  # filled from the record's correspondences below; the keys only name the elements
    'Fire': {}, 'Air': {}, 'Water': {}, 'Earth': {}}


def s(v):
    return '' if v is None else re.sub(r'\s+', ' ', str(v)).strip()


def houses_in(text):
    """House numbers named in a phrase like 'favorable in the first, fifth, sixth, and eleventh houses'."""
    return sorted({ORD[w] for w in re.findall(r'\b(' + '|'.join(ORD) + r')\b', s(text).lower())})


def polarity(text):
    """The app's reading of a verdict's wording: F, U, M, N or '' (no verdict words). Not the book's own classification."""
    t = s(text).lower()
    if not t: return ''
    m = re.search(r'\b(good|bad|evil|favou?rable|unfavou?rable)\b rather than \b(good|bad|evil|favou?rable|unfavou?rable)\b', t)
    if m: return 'F' if m.group(1) in ('good', 'favorable', 'favourable') else 'U'
    if re.search(r'\bneither (good|favou?rable) nor (bad|evil|unfavou?rable)\b', t): return 'N'
    head = re.split(r'\b(?:except|save|but|unless|otherwise)\b', t)[0]
    head = re.sub(r'\bnot (?:very |so |too )?(good|favou?rable|fortunate)\b', 'notgood', head)
    neg = lambda x: re.search(r'\b(evil|bad|unfavou?rable|unfortunate|worst|terrible|dangerous|injurious|harmful|notgood)\b', x)
    pos = lambda x: re.search(r'(?<!un)\b(good|favou?rable|fortunate|best|lucky)\b', x)
    if re.search(r'\bneutral\b|\bindifferent\b', head) and not neg(head) and not pos(head): return 'N'
    if neg(head) and pos(head): return 'M'
    if neg(head): return 'U'
    if pos(head): return 'F'
    if re.search(r'\bmixed\b', t): return 'M'
    return ''


def load(path):
    return json.load(open(path, encoding='utf-8')) if os.path.exists(path) else None


def fig_of(entity):
    e = s(entity)
    e2 = re.sub(r'^Geomantic figure ', '', e)
    return e2 if e2 in FIGS else ''


def other_sources(rd):
    """Per figure: rows from the other mined books, each {book, work, author, key, value, page, polarity, talisman}."""
    out = {f: [] for f in FIGS}

    def add(f, rec, key, value, page, talisman=False, verdict=False):
        out[f].append({'book': rec['archive_id'], 'work': s(rec.get('title')), 'author': s(rec.get('author')), 'key': s(key), 'value': s(value),
                       'page': s(page), 'polarity': polarity(value) if verdict else '', 'talisman': talisman})

    d = load(os.path.join(rd, 'ARCHIVE-BOOK-DIV-0035.json'))
    if d:
        keep = {'planet', 'sign', 'outer element', 'inner element', 'quality', 'keyword', 'divinatory meaning', 'favourable', 'unfavourable',
                'house relationships', 'magic'}
        for c in d.get('correspondences', []):
            f = s(c.get('figure'))
            if f in FIGS and s(c.get('column')) in keep and s(c.get('entity')) == f:
                add(f, d, c.get('key'), c.get('value'), c.get('page'))
    d = load(os.path.join(rd, 'ARCHIVE-BOOK-GDQ-0418.json'))
    if d:
        keep = {'planet', 'zodiac sign', 'element', 'divinatory meaning', 'general judgment (Regardie table)', 'ruler (spirit)'}
        for c in d.get('correspondences', []):
            f = fig_of(c.get('entity'))
            if f and s(c.get('key')) in keep:
                add(f, d, c.get('key'), c.get('value'), c.get('page'), verdict=s(c.get('key')) in ('divinatory meaning', 'general judgment (Regardie table)'))
    d = load(os.path.join(rd, 'ARCHIVE-BOOK-REF-0004-P8.json'))
    if d:
        for c in d.get('correspondences', []):
            f = fig_of(c.get('entity')); k = s(c.get('key'))
            if f and re.match(r'G(2|3|4|8) ', k):
                add(f, d, k, c.get('value'), c.get('page'))
    d = load(os.path.join(rd, 'ARCHIVE-BOOK-PLM-0019.json'))
    if d:   # Regardie, How to Make and Use Talismans: the figures he lists per element for talismans, and the one he leaves out as evil
        for c in d.get('correspondences', []):
            if s(c.get('key')) != 'geomantic figures': continue
            v = s(c.get('value'))
            for f in FIGS:
                m = re.search(re.escape(f) + r'\s*\([^)]*\)\s*omitted as (\w+)', v)
                if m:
                    add(f, d, 'talismans of ' + s(c.get('entity')) + ': ' + f + ' left out', 'omitted as ' + m.group(1) + ' (the record: "' + v + '")',
                        c.get('page'), talisman=True, verdict=True)
                elif re.search(r'\b' + re.escape(f) + r'\b', v):
                    add(f, d, 'talismans of ' + s(c.get('entity')), v, c.get('page'), talisman=True)
    return out


def compare(fig, others):
    """Fields set side by side for one figure: planet, sign, element, verdict. Each row: field, values [{who, value, page}], differs."""
    who_g = 'Greer, Earth Divination, Earth Magic (derived class: the record reader\'s reading)'
    rows = []
    def vals(pred):
        return [{'who': o['author'] + ', ' + o['work'], 'key': o['key'], 'value': o['value'], 'page': o['page']} for o in others if pred(o)]
    def norm(v): return re.sub(r'[^a-z ]', '', v.lower()).strip()
    planet = [{'who': 'Greer, Earth Divination, Earth Magic', 'key': 'planet', 'value': fig['planet'], 'page': fig['pages']}] + \
        vals(lambda o: o['key'] in ('planet',) and o['book'] in ('ARCHIVE-BOOK-DIV-0035', 'ARCHIVE-BOOK-GDQ-0418'))
    sign = [{'who': 'Greer, Earth Divination, Earth Magic', 'key': 'sign', 'value': fig['sign'], 'page': fig['pages']}] + \
        vals(lambda o: o['key'] in ('sign', 'zodiac sign') or o['key'].startswith('G4 '))
    elem = [{'who': 'Greer, Earth Divination, Earth Magic', 'key': 'outer element', 'value': fig['outer_element'], 'page': fig['pages']}] + \
        vals(lambda o: o['key'] in ('outer element', 'element') or o['key'].startswith('G3 '))
    verdict = [{'who': who_g, 'key': 'class (derived)', 'value': fig['book_words'], 'page': fig['class_pages'], 'polarity': fig['derived_class'].rstrip('*')}] + \
        [dict(v, polarity=o['polarity']) for o in others if o['polarity'] for v in [{'who': o['author'] + ', ' + o['work'], 'key': o['key'], 'value': o['value'], 'page': o['page']}]]
    def differs_text(rs):
        vs = {norm(r['value'].split('(')[0].split(':')[-1]) for r in rs if r['value']}
        return len(vs) > 1
    rows.append({'field': 'Planet', 'values': planet, 'differs': differs_text(planet)})
    rows.append({'field': 'Sign', 'values': sign, 'differs': differs_text(sign)})
    rows.append({'field': 'Element (each source\'s own term)', 'values': elem, 'differs': differs_text(elem)})
    ps = {r['polarity'] for r in verdict if r.get('polarity') in ('F', 'U', 'M')}
    rows.append({'field': 'Verdict (the app\'s reading of each source\'s wording)', 'values': verdict, 'differs': len(ps) > 1})
    return rows


def build(rd, outs):
    d = load(os.path.join(rd, ID + '.json'))
    if not d:
        for o in outs: json.dump({'missing': True}, open(o, 'w', encoding='utf-8'))
        return None
    opp = {}
    for r in d['computable_rules']:
        if r['name'].startswith('Opposite figures'):
            for a, b in re.findall(r'([A-Z][a-z]+(?: [A-Z][a-z]+)?)/([A-Z][a-z]+(?: [A-Z][a-z]+)?)', r['procedure']):
                opp[a] = b; opp[b] = a
    figs = []
    for f in d['figures']:
        code = re.match(r'([FUNM]\*?)', s(f.get('class_code_derived')))
        rows = f['lines_top_to_bottom_Fire_Air_Water_Earth']
        assert len(rows) == 4 and all(v in (1, 2) for v in rows), f['name']
        figs.append({'n': f['number'], 'name': f['name'], 'english': s(f['english']), 'rows': rows, 'points': sum(rows),
                     'quality': s(f['quality']), 'planet': s(f['planet']), 'sign': s(f['sign']), 'outer_element': s(f['outer_element']),
                     'inner_element': s(f['inner_element']), 'keyword': s(f['keyword']), 'meaning': s(f['basic_meaning']),
                     'image': s(f['image']), 'other_names': s(f['other_names']), 'anatomy': s(f['anatomy']), 'appearance': s(f['appearance']),
                     'character': s(f['character']), 'colors': {k: s(v) for k, v in f['colors'].items()},
                     'house_favorable': s(f['house_favorable']), 'house_unfavorable': s(f['house_unfavorable']), 'house_strengthened': s(f['house_strengthened']),
                     'houses_fav': houses_in(f['house_favorable']), 'houses_str': houses_in(f['house_strengthened']),
                     'houses_unfav': (sorted(set(range(1, 13)) - set(houses_in(f['house_unfavorable']))) if 'all houses except' in s(f['house_unfavorable'])
                                      else houses_in(f['house_unfavorable'])),
                     'book_words': s(f['favorable_class_as_book_words_it']), 'derived_class': code.group(1) if code else '',
                     'derived_note': s(f['class_code_derived']), 'class_pages': '6-8, 83-84, 99, 101',
                     'commentary': s(f['commentary_restated']), 'pages': s(f['pages']), 'opposite': opp.get(f['name'], '')})
    assert [f['name'] for f in figs] == FIGS, [f['name'] for f in figs]
    assert len({tuple(f['rows']) for f in figs}) == 16
    corr = d['correspondences']
    houses = []
    for n in range(1, 13):
        g = next((c for c in corr if c['entity'] == f'House {n}' and c['key'].startswith('rulership')), None)
        p = next((c for c in corr if c['entity'] == f'House {n}' and c['key'].startswith('questions assigned')), None)
        houses.append({'n': n, 'greer': s(g and g['value']), 'greer_page': s(g and g['page']), 'pietro': s(p and p['value']), 'pietro_page': s(p and p['page'])})
    trip = [{'n': i + 1, 'text': s(c['value']), 'page': s(c['page'])} for i, c in enumerate(c for c in corr if c['entity'].endswith('triplicity'))]
    elements = {}
    for e in ELEMENT_PARAMS:
        row = {'element': e}
        for c in corr:
            if c['entity'] == e and c['key'].startswith('sigil-ritual visualisation colour'):
                colour, _, name = s(c['value']).partition(' / '); row.update(colour=colour, god_name=name, colour_page=s(c['page']))
            if c['entity'] == e and c['key'].startswith('general geomantic meaning'):
                m = re.search(r'direction (\w+)', s(c['value'])); row.update(direction=m.group(1) if m else '', meaning=s(c['value']), meaning_page=s(c['page']))
            if c['entity'] == e + ' sigil ritual': row.update(figures=[x.strip() for x in s(c['value']).split(',')], ritual_page=s(c['page']))
        elements[e] = row
    deco = next(r for r in d['rituals'] if r['name'].startswith('Deconsecrating'))
    for st in deco['steps']:
        for e, how in re.findall(r'(Fire|Water|Air|Earth) - ([^;.]+)', st): elements[e]['disposal'] = s(how); elements[e]['disposal_page'] = s(deco['pages'])
    pron = {}
    for r in d['rituals']:
        for st in r.get('steps', []):
            for nm, pr in re.findall(r'\b(YHVH|ALHIM|AL|ADNI) \(([a-z\- ]+)\)', st): pron.setdefault(nm, pr)
    for e in elements.values(): e['pronunciation'] = pron.get(e.get('god_name', ''), '')
    rules = [{'name': s(r['name']), 'procedure': s(r['procedure']), 'example': s(r['example']), 'page': s(r['page'])} for r in d['computable_rules']]
    sigils = []
    for o in d['objects']:
        if o['type'] != 'sigil': continue
        m = re.match(r'Geomantic sigil of (.+?), form (\d+) \((Diagram [\d-]+)\)', o['name'])
        if m:
            desc = re.sub(r'^.*?Described verbally from the printed drawing:\s*', '', s(o['purpose']))
            sigils.append({'figure': m.group(1), 'form': int(m.group(2)), 'diagram': m.group(3), 'description': desc, 'page': s(o['page'])})
    spirit = []
    for o in d['objects']:
        m = re.match(r'Planetary Spirit sigil of (\w+) \((\w+)\)', o['name'])
        if m: spirit.append({'spirit': m.group(1), 'planet': m.group(2), 'description': re.sub(r'^.*\(verbal description: (.*)\)$', r'\1', s(o['purpose'])), 'page': s(o['page'])})
    rites = []
    for r in d['rituals']:
        if 'talisman' in r['name'].lower() or r['name'].startswith('Geomantic sigil magic'):
            rites.append({'name': s(r['name']), 'pages': s(r['pages']), 'purpose': s(r['purpose']), 'timing': s(r['timing']), 'materials': s(r['materials']),
                          'steps': [s(x) for x in r['steps']], 'cautions': [s(x) for x in (r['cautions'] if isinstance(r['cautions'], list) else [r['cautions']]) if s(x)],
                          'words_status': s(r.get('words_status')), 'notes': s(r.get('notes'))})
    choice = next(r for r in d['rituals'] if r['name'].startswith('Geomantic sigil magic'))
    practices = [{'name': s(p['name']), 'type': s(p['type']), 'steps': [s(x) for x in p['steps']], 'duration': s(p['duration']), 'page': s(p['page'])} for p in d['practices']]
    course = [{'rule': s(t['rule']), 'page': s(t['page'])} for t in d['timing_rules'] if re.search(r'Meditation|breath|scry', t['rule'], re.I)]
    exalt = {}
    ex_rule = next(r for r in d['computable_rules'] if r['name'].startswith('Pietro: exaltation'))
    for names, h in re.findall(r'\w+ \(([^)]+)\) (\d+)', ex_rule['procedure']):
        parts = [x.strip() for x in names.split(',')]
        if parts == ['Fortuna Major', 'Minor']: parts = ['Fortuna Major', 'Fortuna Minor']   # the record's shorthand
        for x in parts: assert x in FIGS, x; exalt[x] = int(h)
    others = other_sources(rd)
    for f in figs:
        f['compare'] = compare(f, others[f['name']])
        f['record_disagreements'] = [s(x) for x in d['disagreements'] if re.search(r'\b' + re.escape(f['name']) + r'\b', s(x))]
        f['record_safety'] = [s(x) for x in d['safety'] if re.search(r'\b' + re.escape(f['name']) + r'\b', s(x))]
    out = {'source': {'archive_id': ID, 'title': s(d['title']), 'author': s(d['author']), 'edition': s(d['edition_note']),
                      'rights': 'In copyright: restated in the record\'s own words; names, numbers and short traditional formulas exact.',
                      'page_note': 'Pages are PDF pages of your copy, as the record gives them (printed page = PDF page - 9).'},
           'figures': figs, 'houses': houses, 'triplicities': trip, 'rules': rules, 'sigils': sigils, 'spirit_sigils': spirit,
           'elements': [elements[e] for e in ('Fire', 'Air', 'Water', 'Earth')], 'talisman_rites': rites,
           'sigil_choice': {'steps': [s(x) for x in choice['steps']], 'pages': s(choice['pages'])},
           'practices': practices, 'course_timing': course, 'safety': [s(x) for x in d['safety']],
           'disagreements': [s(x) for x in d['disagreements']], 'open_questions': [s(x) for x in d['open_questions']],
           'others': others, 'exaltation': exalt, 'exaltation_page': s(ex_rule['page']),
           'derived_note': 'Greer prints no list of favourable and unfavourable figures. The class shown (F favourable, U unfavourable, N neutral, '
                           'M mixed, * conditional on the question) is the record reader\'s reading of the book\'s wording (PDF pp. 6-8, 83-84, 99, 101); '
                           'the book\'s own words are shown beside it.'}
    for o in outs:
        os.makedirs(os.path.dirname(os.path.abspath(o)), exist_ok=True)
        with open(o, 'w', encoding='utf-8') as fh: json.dump(out, fh, ensure_ascii=False, indent=0)
    return out


if __name__ == '__main__':
    if len(sys.argv) < 3: sys.exit(__doc__)
    r = build(sys.argv[1], sys.argv[2:])
    if r is None: print('geomancy_earth: record missing, wrote an empty file')
    else: print('geomancy_earth: %d figures, %d rules, %d sigils, %d other-source rows' % (len(r['figures']), len(r['rules']), len(r['sigils']),
                                                                                         sum(len(v) for v in r['others'].values())))
