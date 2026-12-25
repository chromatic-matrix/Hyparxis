#!/usr/bin/env python3
"""Who is who among the gods: names, spellings, peoples, offices and kin, read by program from J. A. Coleman, The Dictionary of Mythology (2007), the owner's copy.
Only facts are taken (name, people, other names, the short description line and the kin lines, each with its page); the dictionary's prose is not copied.
Reads /home/claude/work/coleman/entries.json (made by work/coleman/extract.py) and writes core/build-assets/who.tsvz with a report on how far the kin lines agree with each other."""
import json, re, gzip, collections, unicodedata, sys
E = json.load(open('/home/claude/work/coleman/entries.json'))
def norm(s): s = unicodedata.normalize('NFD', s.lower()); return re.sub(r'[^a-z0-9]+', ' ', ''.join(c for c in s if not unicodedata.combining(c))).strip()
def nn(s): return re.sub(r'\s*\d+$', '', norm(s))
CUL = [c for c, n in collections.Counter(e['cul'] for e in E if e['cul']).most_common() if n >= 2] + ['Etruscan', 'Saxon', 'Lycian', 'Sumerian', 'Babylonian', 'Akkadian', 'Hittite', 'Syrian', 'Swedish', 'Assyrian', 'Gaulish', 'Gallic', 'Hurrian', 'Aztec', 'Mayan', 'Toltec', 'Inca', 'Lithuanian', 'Latvian', 'Dutch', 'Thracian', 'Carthaginian', 'Lapp', 'Estonian', 'Icelandic', 'Singhalese', 'Moabite', 'Philistine', 'Elamite', 'Vedic', 'Sanskrit', 'Pali', 'Cretan', 'Etruscan', 'Phrygian', 'Bulgarian', 'Hungarian', 'Czech', 'Cornish', 'Breton', 'Nepalese']
CUL = sorted(set(CUL), key=len, reverse=True)
FIX = {'Arabian': 'Arab', 'Mongol': 'Mongolian'}   # two spellings of one people in the book
def expand(a):   # "Ygg(r)" gives Ygg and Yggr
    a = a.strip(' []'); out = {re.sub(r'\([^)]*\)', '', a), re.sub(r'[()]', '', a)}; return [re.sub(r'\s+', ' ', x).strip() for x in out if len(x.strip()) > 1]
def alts(s):
    s = s.strip().strip('[]'); parts = re.split(r':?=', s); names = [x for x in parts[0].split('.') if x.strip(' ]:')]; eq = []
    for p in parts[1:]:
        p = p.strip()
        c = next((c for c in CUL if p.startswith(c)), None)
        if c: eq += [(c, x.strip(' ]:')) for x in p[len(c):].split('.') if x.strip(' ]:')]
        else: eq += [('', x.strip(' ]:')) for x in p.split('.') if x.strip(' ]:')]
    return [n.strip(' ]:') for n in names], eq
M = [e for e in E if not e['see'] or e['facts']]; X = [e for e in E if e['see'] and not e['facts']]
for i, e in enumerate(M):
    e['i'] = i; e['cul'] = FIX.get(e['cul'], e['cul']); e['names'], e['eq'] = alts(e['alt']); L = []
    for x, t in e['facts']:   # an entry may run on into the next column or page, so the indent is measured from whichever column the line stands in
        run = any(1.2 > abs(x - c - 5.6) or 1.2 > abs(x - c - 11.3) for c in (4.3, 151.7, -233.9, -347.2))
        if L and (run or (L[-1].endswith(',') and t[:1].islower() and not re.match(r'(?:the |a |twin |half-?|one of )*(?:son|daughter|father|mother|husband|wife|brother|sister|consort|lover|god|goddess|king|queen)\b', t))): L[-1] += ' ' + t
        else: L.append(t)
    e['lines'] = [re.sub(r'\s+', ' ', l).strip() for l in L]
idx = collections.defaultdict(set); head = collections.defaultdict(set)
for e in M:
    head[norm(e['h'] + e['n'])].add(e['i']); head[nn(e['h'])].add(e['i']); idx[norm(e['h'] + e['n'])].add(e['i']); idx[nn(e['h'])].add(e['i'])
    for a in e['names']:
        for y in expand(a): idx[norm(y)].add(e['i'])
for x in X:
    for t in re.split(r'\.', x['see']):
        for i in head.get(norm(t), ()): idx[nn(x['h'])].add(i); M[i]['names'].append(x['h']) if x['h'] not in M[i]['names'] and nn(x['h']) != nn(M[i]['h']) else None
REL = {'son': 'P', 'daughter': 'P', 'child': 'P', 'offspring': 'P', 'children': 'P', 'sons': 'P', 'daughters': 'P', 'father': 'C', 'mother': 'C', 'parent': 'C', 'parents': 'C', 'husband': 'S', 'wife': 'S', 'consort': 'S', 'lover': 'S', 'mistress': 'S', 'paramour': 'S', 'concubine': 'S', 'mate': 'S', 'wives': 'S', 'brother': 'B', 'sister': 'B', 'brothers': 'B', 'sisters': 'B', 'twin': 'B', 'half-brother': 'B', 'half-sister': 'B', 'twin-brother': 'B', 'twin-sister': 'B'}
SKIP = re.compile(r'\b(foster|adopted|adoptive|god(father|mother|son|daughter)|step|nurse|in-law)\b')
rx = re.compile(r'^(?:(?:the|a|an|one of the|one of|first|second|third|eldest|youngest|only|elder|younger|twin|mortal|immortal|some say|perhaps|or|and)\s+)*(' + '|'.join(sorted(REL, key=len, reverse=True)) + r')(?:\s+(?:and|or)\s+(' + '|'.join(sorted(REL, key=len, reverse=True)) + r'))?\s+of\s+(.+)$', re.I)
DOUBT = re.compile(r'some say|some accounts|some stories|some versions|perhaps|possibly|other accounts|others say|said to be|\bor\b', re.I)
def names(s):
    s = re.sub(r',?\s*(?:some say|in some (?:accounts|stories|versions|lore)|in (?:one|other|another) (?:accounts?|versions?|story)|others say|perhaps|possibly|finally|later|first|inter alia|among others|and others|(?:and )?many others)\b,?', ',', s)
    s = re.sub(r'\([^)]*\)', '', s); out = []
    for p in re.split(r',|\band\b|\bor\b|&|;', s):
        p = p.strip(' .’‘\''); p = re.sub(r'^(?:the|his|her|by|with)\s+', '', p) if p[:1].islower() else p
        if p and p[:1].isupper() and len(p.split()) <= 5: out.append(p)
    return out
edges = {}; un = collections.Counter(); loose = 0; tot = 0; want = []
def resolve(n, e):
    k = norm(n); c = head.get(k) or idx.get(k) or set()
    c = {i for i in c if i != e['i']}
    if not c: return []
    same = {i for i in c if M[i]['cul'] == e['cul']}; c = same or ({i for i in c} if len(c) == 1 and not e['cul'] else set())
    return sorted(c)
for e in M:
    for l in e['lines']:
        m = rx.match(l)
        if not m or SKIP.search(l[:m.start(3)]): continue
        r = REL[m.group(1).lower()]; tail = m.group(3); by = None
        if ' by ' in ' ' + tail:
            q = re.split(r'\bby\b', tail, maxsplit=1); tail, by = q[0], q[1]
        d = bool(DOUBT.search(l))
        for w in names(tail): want.append((e['i'], r, w, d, by if r == 'C' else None))
        if by:
            for w in names(by): want.append((e['i'], 'P' if r == 'P' else 'S', w, True if r != 'P' else d, None))
named = collections.defaultdict(set)
for a, r, w, d, _ in want: named[a].add(norm(w)); named[a].add(nn(w))
INV = {'P': 'C', 'C': 'P', 'S': 'S', 'B': 'B'}; said = {}
for a, r, w, d, _ in want:
    tot += 1; c = resolve(w, M[a])
    if len(c) > 1:   # several bearers of the name: take the one whose own entry names this one back, else leave it as plain words
        mine = {nn(M[a]['h'])} | {norm(y) for n in M[a]['names'] for y in expand(n)}
        c2 = [i for i in c if named[i] & mine or norm(M[a]['h'] + M[a]['n']) in named[i]]
        c = c2 if len(c2) == 1 else []
        if not c: un['several bear the name'] += 1; continue
    if not c: un['no entry of that name'] += 1; continue
    said[(a, r, c[0])] = said.get((a, r, c[0]), True) and d
# how far the two ends agree
ok = sum(1 for (a, r, b) in said if (b, INV[r], a) in said); clash = [(a, r, b) for (a, r, b) in said if r == 'P' and ((b, 'P', a) in said)]
for (a, r, b), d in said.items():
    k = (a, b) if r == 'C' else (b, a) if r == 'P' else (min(a, b), max(a, b)); t = 'P' if r in 'PC' else r; both = (b, INV[r], a) in said
    v = edges.get((k, t)); edges[(k, t)] = ((d if v is None else v[0] and d), both)
bad = {frozenset((a, b)) for a, r, b in clash}
edges = {k: v for k, v in edges.items() if not (k[1] == 'P' and frozenset(k[0]) in bad)}
# offices
OFF = re.compile(r'\b(?:gods?|goddess(?:es)?|deity|deities|patron(?:ess)?|guardian) of ([^.;()]+)', re.I); HY = re.compile(r'\b([a-z]+)[- ](?:gods?|goddess(?:es)?|deity|spirit)\b', re.I)
BADO = {'supreme', 'creator', 'a', 'the', 'primitive', 'chief', 'mother', 'father', 'tutelary', 'minor', 'local', 'evil', 'ancient', 'great', 'early', 'primordial', 'supreme-', 'or', 'and', 'of', 'national', 'major', 'some', 'greek', 'female', 'male', 'aztec', 'mayan', 'maya', 'inca', 'vedic', 'river-', 'celtic', 'two', 'three', 'four', 'other', 'triple', 'old', 'pagan', 'semitic', 'buddhist', 'hindu', 'first', 'high', 'demi', 'principal', 'jain', 'household', 'white', 'black', 'red', 'local', 'nature'} - {'household'}
ALIAS = {'sea': 'the sea', 'moon': 'the moon', 'sun': 'the sun', 'sky': 'the sky', 'underworld': 'the underworld', 'wind': 'winds', 'earth': 'the earth', 'dead': 'the dead', 'storm': 'storms', 'fertility': 'fertility', 'rain': 'rain', 'thunder': 'thunder', 'fire': 'fire', 'war': 'war', 'water': 'water', 'love': 'love', 'death': 'death', 'river': 'rivers', 'the wind': 'winds', 'the winds': 'winds', 'mountain': 'mountains', 'the mountains': 'mountains', 'the harvest': 'harvest', 'the hunt': 'hunting', 'hunters': 'hunting', 'the dawn': 'dawn', 'the night': 'night', 'corn': 'corn', 'maize': 'corn', 'battle': 'war', 'wine': 'wine', 'the rain': 'rain', 'lightning': 'lightning', 'doors': 'doors', 'the home': 'the home', 'home': 'the home', 'the household': 'the home', 'household': 'the home', 'healing': 'healing', 'medicine': 'healing', 'health': 'healing', 'smiths': 'smiths', 'metal-workers': 'smiths', 'blacksmiths': 'smiths', 'the east': 'the east', 'heaven': 'the sky', 'the heavens': 'the sky', 'vegetation': 'vegetation', 'plants': 'vegetation', 'luck': 'fortune', 'good fortune': 'fortune', 'good luck': 'fortune', 'wealth': 'wealth', 'riches': 'wealth', 'dreams': 'dreams', 'sleep': 'sleep', 'learning': 'learning', 'wisdom': 'wisdom', 'writing': 'writing', 'magic': 'magic', 'prophecy': 'prophecy', 'poetry': 'poetry', 'music': 'music', 'stars': 'stars', 'childbirth': 'childbirth', 'birth': 'childbirth', 'the ocean': 'the sea', 'ocean': 'the sea', 'the seas': 'the sea', 'time': 'time', 'justice': 'justice', 'trade': 'commerce', 'commerce': 'commerce', 'merchants': 'commerce', 'agriculture': 'agriculture', 'crops': 'agriculture', 'farming': 'agriculture', 'thieves': 'thieves', 'the hearth': 'the hearth', 'hearth': 'the hearth', 'darkness': 'darkness', 'light': 'light', 'the forest': 'forests', 'forest': 'forests', 'forests': 'forests', 'the forests': 'forests', 'woods': 'forests', 'youth': 'youth', 'beauty': 'beauty', 'marriage': 'marriage', 'victory': 'victory', 'snakes': 'serpents', 'serpents': 'serpents', 'serpent': 'serpents', 'snake': 'serpents'}
cnt = collections.Counter()
for e in M:
    s = set()
    for l in e['lines'][:3]:
        if rx.match(l): continue
        for m in OFF.finditer(l):
            for p in re.split(r',|\band\b|\bor\b', m.group(1)):
                p = re.sub(r'\s+(?:in|as|who|which|from|worshipped|invoked|to)\b.*', '', p.strip()).strip(' ’‘\'')
                if p != p.lower(): continue   # a people or a place, not an office
                if 2 < len(p) < 26 and len(p.split()) <= 3 and not p[0].isdigit(): s.add(ALIAS.get(p, ALIAS.get(re.sub(r'^the ', '', p), p)))
        for m in HY.finditer(l):
            p = m.group(1).lower()
            if p in ALIAS: s.add(ALIAS[p])
    e['off'] = s; cnt.update(s)
keep = {o for o, n in cnt.items() if n >= 4} - {'some say', 'uncertain identity', 'referred', 'many', 'things', 'type', 'form', 'the same name'}
# write
adj = collections.defaultdict(list)
for ((a, b), t), (d, both) in sorted(edges.items()):
    tail = ('?' if d else '') + ('=' if both else ''); adj[a].append(f"{t}{b}{tail}"); adj[b].append(f"{INV[t]}{a}{tail}")
rows = []
for e in M:
    f = lambda s: re.sub(r'[\t\n|]', ' ', s)
    al = []; [al.append(n) for n in e['names'] if n and n not in al]
    rows.append('\t'.join([f(e['h']), e['n'], e['cul'], str(e['page']), '|'.join(f(a) for a in al), '|'.join(f(c + ':' + n) for c, n in e['eq']), '|'.join(f(l) for l in e['lines']), '|'.join(sorted(e['off'] & keep)), ' '.join(adj[e['i']])]))
out = 'core/build-assets/who.tsvz'
with open(out, 'wb') as fh:
    with gzip.GzipFile(fileobj=fh, mode='wb', mtime=0, filename='') as g: g.write('\n'.join(rows).encode())
import os
print('entries', len(M), 'cross-references', len(X), 'bytes', os.path.getsize(out)); print('kin named', tot, 'linked', len(said), dict(un)); print('links', len(edges), collections.Counter(k[1] for k in edges), 'confirmed from both ends', sum(v[1] for v in edges.values()), 'contradicting', len(bad)); print('offices', len(keep), cnt.most_common(60)); print('equivalents', sum(len(e['eq']) for e in M))
if '-t' in sys.argv:
    def find(h, c): return next(e for e in M if e['h'] == h and e['cul'] == c)
    for h, c in [('Hermes', 'Greek'), ('Freya', 'Norse'), ('Horus', 'Egyptian'), ('Rama', 'Hindu')]:
        try: e = find(h, c)
        except StopIteration: print('none', h); continue
        print(h, e['names'][:6], e['eq'][:6], e['off'] & keep, [(t, M[a]['h'], M[b]['h'], v) for ((a, b), t), v in edges.items() if e['i'] in (a, b)][:14])
