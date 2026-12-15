#!/usr/bin/env python3
"""Hebrew amulets, seals and squares from Swart, The Book of Seals & Amulets (ARCHIVE-UPLD-2026C-08; in copyright).

Everything shown is the reader's paraphrase with page numbers; Hebrew names and number squares are given as recorded.
Each number square is re-checked here (rows, columns, diagonals) and, where it belongs to a planet, compared with the
planetary square the apps already hold (table `kamea`, Rankine's printing of the traditional squares) in all eight
orientations, so "same square, turned" and "a different arrangement" are computed, not asserted.
Usage: python3 -I tools/gen_amulets.py <record.json> <core.sqlite> <out.json> [<out2.json> ...]
"""
import json, sys, sqlite3, re

rec, core, outs = sys.argv[1], sys.argv[2], sys.argv[3:]
d = json.load(open(rec, encoding='utf-8'))
assert d['archive_id'] == 'ARCHIVE-UPLD-2026C-08' and not d['public_domain']
db = sqlite3.connect(core)
kamea = {p: [[int(x) for x in row.split()] for row in rows.split('/')] for p, rows, _ in db.execute('select planet, rows, page from kamea')}

def rot(g): return [list(r) for r in zip(*g[::-1])]                 # quarter-turn clockwise
def flip(g): return [r[::-1] for r in g]                            # mirrored left to right
TURNS = ['as it stands', 'turned a quarter clockwise', 'turned upside down (half-turn)', 'turned a quarter anticlockwise']
def orientations(g):
    out = []; x = g
    for t in TURNS: out.append((t, x)); x = rot(x)
    x = flip(g)
    for t in TURNS: out.append(('mirrored left to right' + ('' if t == TURNS[0] else ', then ' + t), x)); x = rot(x)
    return out

def check(g):
    n = len(g)
    if any(len(r) != n for r in g): return None
    sums = [sum(r) for r in g] + [sum(g[i][j] for i in range(n)) for j in range(n)] + [sum(g[i][i] for i in range(n)), sum(g[i][n - 1 - i] for i in range(n))]
    return sums[0] if len(set(sums)) == 1 else None

def versus(planet, g):
    k = kamea.get(planet)
    if not k or len(k) != len(g): return ''
    for name, x in orientations(k):
        if x == g: return ('The same arrangement as the %s square already in this app.' % planet) if name == TURNS[0] else ('The %s square already in this app, %s.' % (planet, name))
    if sorted(sum(k, [])) == sorted(sum(g, [])): return 'The same numbers as the %s square already in this app, in a different arrangement (not a turn or mirror image of it).' % planet
    return 'Different numbers from the %s square already in this app.' % planet

def pdf_first(p): m = re.search(r'\d+', str(p)); return int(m.group()) if m else 0
chapters = []
for c in d['chapter_map']:
    m = re.findall(r'\d+', str(c.get('pdf_pages', '')))
    if len(m) >= 2 and str(c.get('chapter', '')).isdigit(): chapters.append((int(m[0]), int(m[1]), 'Ch. %s · %s' % (c['chapter'], c['title'])))
def chapter(p): return next((t for a, b, t in chapters if a <= p <= b), '')

HEALTH = re.compile(r'\b(fever|poison|plague|illness|sick|heal|epilep|seizure|disease|pain|wound|bleed|pregnan|birth|barren|eye complaint|heart|medical|remedy)', re.I)
items, bad = [], []
for i, o in enumerate(d['objects'], 1):
    p = pdf_first(o.get('page'))
    it = {'id': 'SW-%03d' % i, 'type': o['type'], 'name': o['name'], 'purpose': o.get('purpose', ''), 'names': o.get('names_used', ''), 'hebrew': o.get('hebrew', ''),
          'layout': o.get('layout', ''), 'material': o.get('material', ''), 'timing': o.get('timing', ''), 'consecration': o.get('consecration', ''), 'use': o.get('how_used', ''),
          'notes': o.get('notes', ''), 'figure': o.get('figure_status', ''), 'source': o.get('source_cited', ''), 'pdf': str(o.get('page', '')), 'printed': str(o.get('printed_page', '')),
          'chapter': chapter(p), 'planet': o.get('planet', ''), 'health': bool(HEALTH.search(o.get('purpose', '') + ' ' + o.get('name', '')))}
    for k in ('timing', 'consecration', 'material'):
        if it[k].strip().lower() in ('none stated', 'not stated', 'none', 'n/a'): it[k] = ''
    g = o.get('grid')
    if g:
        s = check(g); it['grid'] = g; it['sum'] = s if s is not None else 0; it['ok'] = s is not None
        if s is None: bad.append(o['name'])
        it['numbers'] = o.get('numbers_used', '')
        if o['type'] == 'magic_square' and o.get('planet'): it['versus'] = versus(o['planet'], g)
    # in-copyright book: no field may carry a long run of the author's own words
    for k, v in it.items():
        if isinstance(v, str) and '"' in v:
            for q in re.findall(r'"([^"]+)"', v): assert len(q.split()) <= 15, (it['id'], k, q)
    items.append(it)

names = [{'name': n['name'], 'kind': n.get('kind', ''), 'role': n.get('role', ''), 'hebrew': n.get('hebrew', ''), 'pdf': str(n.get('page', ''))} for n in d['names']]
out = {'archive_id': d['archive_id'], 'title': d['title'], 'author': d['author'], 'edition': d['edition_note'],
       'rights': 'In copyright (2014). Everything here is a paraphrase with page numbers; Hebrew names and number squares are given as printed.',
       'summary': d['summary'], 'safety': d['safety'], 'gaps': d['coverage'].get('overview', '') if isinstance(d.get('coverage'), dict) else '',
       'open_questions': d['open_questions'], 'items': items, 'names': names,
       'counts': {t: sum(1 for x in items if x['type'] == t) for t in ('amulet', 'seal', 'magic_square', 'letter_square')}}
assert len(items) >= 200 and all(x['pdf'] for x in items), 'every item needs its page'
for p in outs: json.dump(out, open(p, 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
vs = [x['versus'] for x in items if x.get('versus')]
print('amulets.json:', out['counts'], '| squares that sum:', sum(1 for x in items if x.get('ok')), 'of', sum(1 for x in items if 'grid' in x), '| not summing as printed:', bad,
      '| vs app squares: same', sum(1 for v in vs if v.startswith('The same arrangement')), 'turned/mirrored', sum(1 for v in vs if 'already in this app,' in v), 'rearranged', sum(1 for v in vs if 'different arrangement' in v), 'different numbers', sum(1 for v in vs if v.startswith('Different')),
      '| health-flagged', sum(1 for x in items if x['health']), '| names', len(names))
