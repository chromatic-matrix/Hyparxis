"""One text file: the master prompt with every job in batches of 20. usage: gen_master.py <registry.json> <out.txt> <out.json>"""
import json, re, sys, os, collections
H = os.path.dirname(os.path.abspath(__file__)); reg, out, outj = sys.argv[1:4]
ns = {}; exec(open(H + '/more.py').read(), ns); fs = {}; exec(open(H + '/films.py').read(), fs)
R = json.load(open(reg)); J = []
SHORT = {'visionary':'visionary','oil':'oil','photo':'photo','vellum':'illumination','gouache':'miniature','tempera':'tempera','relief':'relief','mosaic':'mosaic','glass':'stained glass','pietra':'inlay','cloisonne':'enamel','engraving':'engraving','embroidery':'embroidery','ink':'ink','botanical':'watercolour study','goldwork':'goldsmith'}
def add(file, ar, med, s, g, tr='', rule='', kind='image', det='maximal', w=2, ref='', dest=''):
    J.append(dict(file=file, ar=ar, med=med, s=re.sub(r'\s+', ' ', s).strip().rstrip('.'), g=g, tr=tr, rule=rule, kind=kind, det=det, w=w, ref=ref, dest=dest))
# 1. first registry (without its old films)
for x in R['items']:
    if x['m'] in ('video', 'audio'): continue
    s = x['s'] + (f". Colours: {x['p']}" if x['p'] else '') + (f". Light: {x['l']}" if x['l'] else ''); st = x['k'][:-4].split('__')[0]
    if x['m'] == 'texture': s = 'seamless surface of ' + x['s']
    extra = x['x'] or ''; co = x['co'] or ''
    ref = ''
    if x['r']: ref = re.sub(r'__v1', '', x['r'])
    add(x['k'][:-4], x['ar'], SHORT.get(x['md'], 'photo') if x['m'] not in ('vector', 'texture') else '', s + (f'. {extra}' if extra else ''), x['c'], x['tr'], co, x['m'], x['dt'] or 'maximal', x['pr'], ref)
# 2. the wide inventory
ROT = {'god': ['visionary','oil','tempera','relief','mosaic','illumination','stained glass','oil'], 'default': ['visionary','oil','photo','illumination','tempera','inlay','mosaic','enamel','miniature','relief','stained glass','engraving','embroidery'],
       'placement': ['oil','tempera','illumination','miniature','engraving','visionary'], 'building': ['photo'], 'texts': ['visionary','oil','illumination','engraving','tempera','mosaic'], 'beast': ['illumination','oil','miniature','visionary','mosaic','engraving','enamel']}
for i, m in enumerate(ns['M']):
    r = ROT.get(m['set'], ROT['default']); med = SHORT[m['md']] if m['md'] else r[i % len(r)]
    if m['m'] == 'vector': med = ''
    add(m['set'] + '__' + m['key'], m['ar'], med, m['s'], m['g'], m['tr'], m['rule'], m['m'], m['dt'], m['w'])
# 3. the owner's own earlier commissions that need no attached picture
n = 0
for o in R['own']:
    if o['id'].startswith('TGS') or 'clip' in o['body'][:80] or re.search(r'\b(supplied|attached|approved|provided|existing control|Requires|Do not use this job)\b', o['body'].replace('When supplied', '')): continue
    b = o['body']; q = re.search(r'\b(\d+:\d+)\b', b); s = re.sub(r'^Create one .*?(?:app|HYPARXIS)[^.]*\.\s*', '', b); s = re.split(r'\s*No UI, watermark', s)[0]; s = re.split(r'\s*When supplied', s)[0]
    if len(s) < 30: continue
    ar = q.group(1) if q else '3:4'; ar = {'2:3': '3:4', '3:2': '4:3', '21:9': '16:9'}.get(ar, ar); n += 1
    add('own__' + o['id'].lower(), ar if ar in ('1:1','3:4','4:3','9:16','16:9') else '3:4', 'visionary' if n % 3 else 'photo', s, 'Your own commissions', w=1 if o['id'].startswith('FLOW') else 2)
# 4. stills for films
F = fs['F']; LIGHT = {}
EIGHT = [('gold','warm gold light','gold|lamp|sunlight|yellow'),('amber','deep amber light','amber|furnace|torch|orange'),('moonlight','silver moonlight','moon|star'),('blue','deep blue light','blue'),('violet','violet dusk light','violet'),('green-gold','green-gold sunlight under leaves','green-gold'),('two-sided','light that is warm at the left and cool at the right','warm on one side'),('white','clear soft white light','')]
def light(words):
    for k, w, pat in sorted(EIGHT, key=lambda e: e[0] not in ('green-gold', 'two-sided', 'moonlight', 'amber')):
        if pat and re.search(pat, words): break
    else: k, w = 'white', 'clear soft white light'
    LIGHT['light__' + k] = w; return 'light__' + k
for f in F:
    if f['g'] == 'Palace entrances':
        li = [g[3] for g in fs['GATE'] if 'enter-' + g[0] == f['key']][0]; f['last'] = light(li)
        f['cam'] = 'The camera moves straight forward the whole time at a slow walking pace, from ten paces away to the threshold, until the opening is larger than the frame. Eyes level, no bob, no turn'
        f['beats'][2] = f'{li} grows through the opening while the camera keeps going into it, until it covers everything'
    if f['key'] == 'opening': f['last'] = light('warm gold-white light')
    if f['key'] == 'veil-parts': f['last'] = light('soft white light')
    if f['key'] == 'stairs-down': f['last'] = light('deep blue light')
    if f['key'] == 'stairs-up': f['last'] = light('clear warm daylight')
    if f['still'][0] != '@': add('still__' + f['key'].lower(), f['ar'], 'photo', f['still'], 'First pictures for films', '', 'These are first frames: whole subject, sharp, room to move, nothing cropped, and none of the movement has begun.', 'image', 'rich', f['w'])
for k, w in LIGHT.items(): add(k, '9:16', '', f'nothing but {w}, one soft even field from edge to edge, a little brighter in the middle, no object, no rays, no texture', 'Plain light, last pictures for films', '', '', 'light', 'quiet', 1)
seen = set(); J = [j for j in J if not (j['file'] in seen or seen.add(j['file']))]
# ---- order: wave, then group in the order first met; references after what they refer to
go = {}; [go.setdefault(j['g'], len(go)) for j in J]
FIRST = ['Backgrounds','App identity','Plain light, last pictures for films','First pictures for films','Hours and days','Interface parts','Navigation','Jewel icons, large','Icons','Small icons','Buttons, bars and plates','Element and season skies for backgrounds','Wax and metal seals, empty']
rank = lambda g: FIRST.index(g) if g in FIRST else 100 + go[g]
name = {j['file']: i for i, j in enumerate(J)}
J.sort(key=lambda j: (j['w'], rank(j['g']), 1 if j['ref'] else 0))
order = {j['file']: i for i, j in enumerate(J)}
for j in J:
    if j['ref'] and j['ref'] in order and order[j['ref']] > order[j['file']]: print('reference later', j['file'], j['ref'])
B = [J[i:i + 20] for i in range(0, len(J), 20)]
KIND = {'cutout': 'transparent background', 'vector': 'flat white mark on black', 'texture': 'seamless material', 'light': 'plain light'}
def common(L, k): c = collections.Counter(j[k] for j in L); return c.most_common(1)[0][0] if len(c) == 1 else None
def batch(no, L):
    t = f'\nBATCH {no:03d}  ({len(L)} pictures)\n'; num = 1
    for g in dict.fromkeys((j['g'], j['ar'], j['kind'], j['det'], j['tr'], j['rule']) for j in L):
        G = [j for j in L if (j['g'], j['ar'], j['kind'], j['det'], j['tr'], j['rule']) == g]
        h = [g[0], g[1]] + ([KIND[g[2]]] if g[2] in KIND else []) + ([g[3] + ' detail'] if g[3] != 'maximal' and g[2] not in ('vector','texture','light') else []) + (['tradition: ' + g[4]] if g[4] else [])
        t += '[' + ' | '.join(h) + ']' + (' ' + g[5].rstrip('.') + '.' if g[5] else '') + '\n'
        for j in G: t += f"{num}. {j['file']}" + (f" | {j['med']}" if j['med'] else '') + f" | {j['s']}" + (f" | reference: {j['ref']}" if j['ref'] else '') + '\n'; num += 1
    return t
FB = []
for w in (1, 2, 3): L = [f for f in F if f['w'] == w]; FB += [L[i:i + 20] for i in range(0, len(L), 20)]
def film(i, f):
    fk = ('loop__' if f['kind'] == 'loop' else 'film__') + f['key'].lower(); st = f['still'][1:-4] if f['still'][0] == '@' else 'still__' + f['key'].lower()
    last = st if f['kind'] == 'loop' else f.get('last')
    return (f"{i}. {fk} | {f['ar']} | {f['sec']} seconds | first picture: {st}" + (f" | last picture: {'the same one' if last == st else last}" if last else '') + '\n   ' + ' '.join(f'({a}) {b[0].upper() + b[1:]}.' for a, b in zip('123', f['beats']))
            + f"\n   Camera: {'locked' if f['cam'] == fs['LOCK'] else f['cam'][0].lower() + f['cam'][1:].replace('The camera ', '')}. Stays still: {f['stays'].rstrip('.')}. Sound: {f['snd']}." + (f" Reject if {f['rej']}." if f['rej'] else '') + '\n')
head = open(H + '/master_head.txt').read(); body = ''.join(batch(i + 1, L) for i, L in enumerate(B))
fh = open(H + '/master_films.txt').read(); ff = ''; cr = 0
for i, L in enumerate(FB): ff += f'\nFILM BATCH {i+1:02d}  ({len(L)} films, {10*len(L)} credits)\n' + ''.join(film(a + 1, f) for a, f in enumerate(L))
A = [x for x in R['items'] if x['m'] == 'audio']; aud = open(H + '/master_music.txt').read() + ''.join(f"{i+1}. {x['k'][:-4]} | {x['s']}\n" for i, x in enumerate(A))
rep = {'PICTURES': f'{len(J):,}', 'BATCHES': str(len(B)), 'FILMS': str(len(F)), 'FBATCHES': str(len(FB)), 'W1': str(sum(f['w'] == 1 for f in F)), 'W2': str(sum(f['w'] == 2 for f in F)), 'W3': str(sum(f['w'] == 3 for f in F)), 'LASTFIRST': str(next((i + 1 for i, L in enumerate(B) if any(j['w'] > 1 for j in L)), 0))}
def fill(t):
    for k, v in rep.items(): t = t.replace('{' + k + '}', v)
    assert not re.search(r'\{[A-Z0-9]+\}', t), t; return t
txt = fill(head) + body + fill(fh) + ff + fill(aud)
open(out, 'w').write(txt); json.dump({'pictures': J, 'films': [{k: v for k, v in f.items()} for f in F]}, open(outj, 'w'), ensure_ascii=False)
print(rep, 'chars', len(txt), 'head', len(fill(head)), 'biggest batch', max(len(batch(1, L)) for L in B), collections.Counter(j['w'] for j in J), 'own', n, 'lights', len(LIGHT))
have = {j['file'] for j in J}
for f in F:
    s = f['still'][1:-4] if f['still'][0] == '@' else 'still__' + f['key'].lower(); assert s in have, s
