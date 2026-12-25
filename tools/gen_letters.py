#!/usr/bin/env python3
"""celtic.json (Ogham from Pennick, Celtic Tree Alphabets; Coelbren from Greer, The Coelbren Alphabet), galdrs.json (Enoksen, Galdrs of the Edda) and greatwork.json (Case, Hermetic Alchemy; Goddard, The Tower of Alchemy),
all from the mining records. Letter shapes are drawn as strokes: Ogham by the book's own rule (group and count), Coelbren traced as straight strokes from the 24 printed figures (pdf 48-62) and compared with them by eye."""
import json, re
R = '/home/claude/archive/mining/records/agent/ARCHIVE-BOOK-%s.json'; O = 'core/build-assets/'
J = lambda i: json.load(open(R % i)); W = lambda n, o: json.dump(o, open(O + n, 'w'), ensure_ascii=False, separators=(',', ':'))
p = J('NOR-0005'); col = {r[0]: (r[1], r[2]) for t in p['tables'] if t['name'].startswith('Colour Ogham') for r in t['rows']}; bird = {r[0].lower()[:3]: (r[3], r[4]) for t in p['tables'] if t['name'].startswith('Appendix 1: Ogham corr') for r in t['rows']}
KEY = ['B', 'L', 'F', 'S', 'N', 'H', 'D', 'T', 'C', 'Q', 'M', 'G', 'Ng', 'St', 'R', 'A', 'O', 'U', 'E', 'I', 'Ea', 'Oi', 'Ui', 'Io', 'Ae']; og = []
ap = next(t for t in p['tables'] if t['name'].startswith('Appendix 1: Ogham corr'))['rows']
for i, r in enumerate(p['tables'][0]['rows']):
    c = col.get(KEY[i], ('', '')); a = ap[i] if i < len(ap) else None
    og.append({'k': KEY[i], 'n': r['name'], 's': r['sound'], 't': r['tree'], 'm': r['meaning'], 'd': r['deity_or_story'], 'w': r['season_or_date'], 'cw': c[0], 'cg': c[1], 'b': [a[3], a[4], a[5]] if a else [], 'pg': r['page']})
assert len(og) == 25 and [x['k'] for x in og[:5]] == list('BLFSN')
g = J('DIV-0007'); rows = g['tables'][0]['rows']; OLD = 'A E I O Bi Ci Di Ffi Gi Li Mi Ni Pi Ri Si Ti'.split()
SHAPE = {'A': '0,100 43,0 86,100', 'E': '0,60 46,100 46,0', 'I': '0,0 0,100', 'O': '43,0 86,50 43,100 0,50 43,0', 'W': '0,0 40,100 82,0', 'Y': '0,5 45,48 90,5;45,48 45,100', 'U': '72,0 10,100;0,0 40,50', 'Bi': '0,0 0,100 48,57', 'Ci': '50,0 0,50 50,100', 'Di': '0,0 50,50 0,100', 'Ffi': '0,100 0,0 52,46;0,38 36,68', 'Gi': '48,0 0,50 48,100 84,64', 'Hi': '0,0 0,100 36,68 60,92', 'Li': '0,0 0,100;0,55 46,100', 'Mi': '0,0 0,100 46,60;46,0 46,100 96,57', 'Ni': '0,5 0,100;0,42 50,0 50,100', 'Pi': '0,100 0,0 48,46', 'Ri': '0,100 0,0 32,30 54,8', 'Si': '0,0 0,100;0,38 38,3', 'Ti': '38,100 38,0;0,44 38,0 76,44', 'Ddi': '0,0 0,100 50,52 0,0', 'Lli': '0,0 0,100;0,60 50,100 50,0', 'Fi': '0,0 0,100 52,54;0,62 34,33', 'Chi': '0,0 0,100;50,6 0,53 52,98'}
co = [{'k': r['name'], 's': r['sound'], 'w': r['welsh_keyword'], 'm': r['meaning'], 'd': r['divinatory_meaning'], 'v': r['number'], 'c': r['colour'], 'g': SHAPE[r['name']], 'o': r['name'] in OLD, 'pg': re.match(r'\d+', str(r['page']))[0]} for r in rows]; assert len(co) == 24 and sum(x['o'] for x in co) == 16
gem = next(t for t in g['tables'] if t['name'].startswith('Gematria'))['rows']; mat = next(t for t in g['tables'] if t['name'].startswith('Sigil matrix'))['rows']
V = {x['k']: x['v'] for x in co}
def value(w):
    w = re.sub(r'\(.*?\)', '', w).lower().replace('rh', 'r').replace('k', 'c'); out = 0; i = 0; D = {'ch': 'Chi', 'dd': 'Ddi', 'ff': 'Ffi', 'll': 'Lli'}; S = {'a': 'A', 'e': 'E', 'i': 'I', 'o': 'O', 'w': 'W', 'y': 'Y', 'u': 'U', 'b': 'Bi', 'c': 'Ci', 'd': 'Di', 'f': 'Fi', 'v': 'Fi', 'g': 'Gi', 'h': 'Hi', 'l': 'Li', 'm': 'Mi', 'n': 'Ni', 'p': 'Pi', 'r': 'Ri', 's': 'Si', 't': 'Ti'}
    while i < len(w):
        if w[i:i+2] in D: out += V[D[w[i:i+2]]]; i += 2
        else: out += V[S[w[i]]] if w[i] in S else 0; i += 1
    return out
assert value('Pryderi') == 281 == value('Peredur')
words = [[r[1], r[2], value(r[1]), r[0], str(r[3])] for r in gem]; print('words', len(words), 'whose printed value agrees with the letters', sum(a[2] == a[3] for a in words))
W('celtic.json', {'ogham': og, 'coelbren': co, 'words': words, 'matrix': mat, 'orders': next(t for t in p['tables'] if t['name'].startswith('Rival'))['rows']})
e = J('NOR-0010'); out = []
for i, r in enumerate(e['rituals']):
    f = r.get('ethics_flag') or ''; poem = r['poem'].split('(')[0].strip()
    if poem.startswith('chapter'): poem = 'Sigrdrifumal'
    out.append({'n': i + 1, 't': re.sub(r'^Galdr \d+\. ', '', r['name']), 'p': r['purpose'], 'o': poem, 'by': 'app' if r['poem'].startswith('chapter') else 'book', 'w': r['words'], 'ms': r['words_manuscript_transcription'], 'm': r['meaning_own_words'], 'a': r['author_instruction'], 'f': bool(f), 'pg': r['pages']})
assert len(out) == 38 and sum(x['f'] for x in out) == 4
close = [r for r in e['theory']]; W('galdrs.json', {'galdrs': out, 'theory': close})
c = J('ALC-0011'); d = J('ALC-0019'); trib = {r[0]: r[2] for t in d['tables'] if t['name'].startswith('Zodiac, alch') for r in t['rows']}; st2 = {r[0]: r[1] for t in d['tables'] if t['name'].startswith('Zodiac, alch') for r in t['rows']}
stages = [{'n': int(s['no.']), 'st': s['stage'], 'z': s['sign'], 'h': s['Hebrew letter'], 'i': s['Intelligence'], 'f': s['function'], 'd': s['direction'], 'k': s['Tarot Key'], 'pl': s['planet(s) as given'], 'c': s['bodily centres'], 'e': s['element'].replace(' (by sign; book does not name it)', ''), 'm': s['spiritual meaning'].replace('false race knowledge', 'false inherited beliefs'), 'pg': s['pages'], 'g': st2[s['sign']], 'tr': trib[s['sign']]} for s in c['stages']]
assert len(stages) == 12 and sum(s['st'].split(' (')[0] == s['g'] for s in stages) == 12
star = next(t for t in c['tables'] if t['name'].startswith('Colour and sound'))['rows']; W('greatwork.json', {'stages': stages, 'stars': star, 'practices': c['practices'], 'tower': [r for r in d['rituals']]}); print('stages agree in both books: 12 of 12')
