"""The Flow jobs whose pictures did not pass the audit, asked for again with the fault named. usage: python3 -I gen_second_pass.py <art.json> <verdicts.json> <selection.json> <jobs.json> <out.txt>"""
import json, re, sys, collections
A = {r['n']: r for r in json.load(open(sys.argv[1]))}; V = json.load(open(sys.argv[2])); S = json.load(open(sys.argv[3])); J = json.load(open(sys.argv[4]))
jb = lambda n: A[n]['job'] or A[n]['title']; have = {jb(n) for n in S['take'].values()}; bad = collections.defaultdict(list)
for x in V:
    if jb(x['n']) not in have and jb(x['n']) in J: bad[jb(x['n'])].append(x)
hy = collections.defaultdict(set)
for j in have:
    m = re.match(r'hyper__(.+)-(\d)-', j)
    if m: hy[m[1]].add(m[2])
def keep(j):
    if j.startswith(('up__', 'own', 'identity', 'light')): return False
    m = re.match(r'hyper__(.+)-(\d)-', j); return not m or len(hy[m[1]]) >= 3
ORD = ['tool__play', 'vis', 'ui', 'tool', 'spirit', 'hekate', 'dragon', 'hyper', 'palace', 'phase', 'hymn', 'practice', 'planet', 'genius', 'house', 'tile', 'state', 'still', 'scene']
L = sorted((j for j in bad if keep(j)), key=lambda j: (next((i for i, o in enumerate(ORD) if j.startswith(o)), 99), j))
def fault(j):
    w = min(bad[j], key=lambda x: -x['score'])['why']; w = re.split(r'(?<=[a-z\)])[.;] ', w)[0].strip(' .'); w = re.sub(r'\s*\(?\b(?:from |of |than |n ?)?(?<![-\w])\d{3,4}\b\)?', '', w); return w[:190]
head = open('/home/claude/magnum/tools/flow/second_head.txt').read(); PAIR = {'tool__play-candle-lit': 'tool__play-candle-unlit', 'tool__play-censer-lit': 'tool__play-censer-cold', 'tool__play-cup-full': 'tool__play-cup-empty'}
for a, b in PAIR.items():
    if a in L: L.insert(L.index(a), b)
B = [L[i:i + 20] for i in range(0, len(L), 20)]; o = head.replace('{N}', str(len(L))).replace('{B}', str(len(B)))
for n, b in enumerate(B, 1):
    o += f'\nBATCH R{n:02d}  ({len(b)})\n'
    for i, j in enumerate(b, 1):
        k = J[j].get('kind'); k = '' if k in (None, 'picture', 'image') else ' | ' + k; o += f"{i}. {j} [{J[j].get('ar', '1:1')}{k}] {J[j]['s'].rstrip('.')}. {'MAKE THIS ONE FIRST. The next lines that say the same are edits of this very picture: change only what they name' if j in PAIR.values() else 'LAST TIME IT FAILED BECAUSE: ' + fault(j)}.\n"
open(sys.argv[5], 'w').write(o); print(len(L), len(B), collections.Counter(j.split('__')[0] for j in L), len(o))
