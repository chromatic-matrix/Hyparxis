"""The base patterns of the Occult Encyclopedia of Magic Squares (PLM-0024): for each order 3-10 and each element, the square of ranks 1..n*n as printed.
usage: python3 -I tools/gen_square_patterns.py <record PLM-0024> <out json>. Each pattern is checked: every line sums alike, and the n largest ranks stand once in
every row, every column and both diagonals (the property the book's remainder rule rests on, pp. 10-11, 14, 19-20, 41); a pattern that fails is left out and named."""
import sys, json
d = json.load(open(sys.argv[1]))['base_patterns']['patterns']; out = {}; bad = []
for k, v in d.items():
    g = v['grid']; n = len(g); M = n * (n * n + 1) // 2; big = n * (n - 1)
    lines = [list(r) for r in g] + [[g[i][j] for i in range(n)] for j in range(n)] + [[g[i][i] for i in range(n)], [g[i][n - 1 - i] for i in range(n)]]
    ok = sorted(x for r in g for x in r) == list(range(1, n * n + 1)) and all(sum(l) == M for l in lines); spread = all(sum(x > big for x in l) == 1 for l in lines)
    if not ok: bad.append(k); continue
    out[k] = {'grid': g, 'remainder': spread, 'matching': v.get('squares_matching'), 'of': v.get('of_squares')}
json.dump(out, open(sys.argv[2], 'w')); print(len(out), 'patterns;', sum(1 for v in out.values() if v['remainder']), 'take a remainder; left out:', bad)
