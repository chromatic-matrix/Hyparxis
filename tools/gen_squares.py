"""Shadrach, Occult Encyclopedia of Magic Squares (PLM-0024): name-valued squares into core.sqlite `square` and Magus assets.
Every grid is re-verified here (rows, columns, both diagonals); failures are kept with ok=0, never corrected."""
import json, sqlite3, sys
rec, db, magus = sys.argv[1:4]
d = json.load(open(rec)); c = sqlite3.connect(db)
c.execute('DROP TABLE IF EXISTS square')
c.execute('CREATE TABLE square(entity TEXT, role TEXT, name_value INT, n INT, element TEXT, planet TEXT, grid TEXT, sum INT, ok INT, note TEXT, page TEXT)')
def ok(g):
    if not g or any(len(r) != len(g) for r in g): return None
    n = len(g); s = sum(g[0]); lines = g + [list(x) for x in zip(*g)] + [[g[i][i] for i in range(n)], [g[i][n-1-i] for i in range(n)]]
    return s if all(sum(l) == s for l in lines) else -1
# Arrangement compared with the traditional planetary squares already in core.sqlite (`kamea`, from Rankine's Planetary Intelligences, SOL-0016):
# each grid is reduced to rank order (1..n*n) and matched against the traditional square of the same size in all 8 orientations.
trad = {}
try:
    for planet, rws, _ in c.execute('SELECT planet, rows, page FROM kamea'):
        g = [[int(v) for v in r.split()] for r in rws.split('/')]; trad[len(g)] = (planet, g)
except sqlite3.OperationalError: pass
TURN = ['turned a quarter-turn clockwise', 'turned a quarter-turn clockwise and mirrored', 'turned a half-turn', 'turned a half-turn and mirrored',
        'turned a quarter-turn anticlockwise', 'turned a quarter-turn anticlockwise and mirrored', 'as traditionally printed', 'mirrored left to right']
def orientations(g):
    out = []; cur = g
    for _ in range(4):
        cur = [list(r) for r in zip(*cur[::-1])]; out.append(cur); out.append([r[::-1] for r in cur])
    return out
def arrangement(g):
    n = len(g)
    if n not in trad: return ''
    flat = sorted(v for r in g for v in r)
    if len(set(flat)) != len(flat): return ''
    idx = {v: i + 1 for i, v in enumerate(flat)}; rk = [[idx[v] for v in r] for r in g]; planet, t = trad[n]
    planet = {'Sun': 'the Sun', 'Moon': 'the Moon'}.get(planet, planet)
    for name, o in zip(TURN, orientations(t)):
        if o == rk: return f"Arrangement: the traditional square of {planet}, {name}"
    return f"Arrangement: not the traditional square of {planet} in any of its 8 orientations (compared by rank order)"
rows = []; bad = 0; arr = {}
for o in d['objects']:
    if o.get('type') != 'magic_square': continue
    g = o.get('grid') or []; s = ok(g)
    if s is None: continue
    bad += s == -1
    a = arrangement(g) if s != -1 else ''
    if a: arr[(len(g), a.split(',')[0][:60])] = arr.get((len(g), a.split(',')[0][:60]), 0) + 1
    note = '; '.join(x for x in [o.get('notes', '') if isinstance(o.get('notes'), str) else '; '.join(o.get('notes') or []),
                                 '' if s == -1 or s == o.get('name_value') else f"sum {s} differs from the heading value {o.get('name_value')}", a] if x)
    rows.append((o.get('entity'), o.get('entity_role', ''), o.get('name_value'), len(g), o.get('element', ''), o.get('planet', ''), json.dumps(g), s if s != -1 else o.get('magic_sum'), int(s != -1), note, str(o.get('page', ''))))
c.executemany('INSERT INTO square VALUES (?,?,?,?,?,?,?,?,?,?,?)', rows); c.commit()
assert len(rows) > 2500, len(rows)
import re
PLR = re.compile(r'(Archangel|Angel|Intelligence|Spirit|Olympic spirit|Planet \(Hebrew name) of (Saturn|Jupiter|Mars|Sun|Venus|Mercury|Moon)')
pl = [r for r in rows if PLR.search(r[1] or '')]
out = [dict(zip(['entity', 'role', 'value', 'n', 'element', 'planet', 'grid', 'sum', 'ok', 'note', 'page'], r)) for r in pl]
for o in out: o['grid'] = json.loads(o['grid'])          # an array in the file (1.28.0 wrote it as text and the Magus card closed the app)
assert out and all(isinstance(o['grid'], list) and isinstance(o['grid'][0], list) for o in out)
json.dump(out, open(magus, 'w'), ensure_ascii=False)
print('arrangement vs traditional squares:', sorted(arr.items()))
print('squares', len(rows), 'failing as printed', bad, 'magus planetary', len(pl))
