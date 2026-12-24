#!/usr/bin/env python3
"""Audit of all 360 sigils of The 360 Angels of Power (ARCHIVE-BOOK-THE-0021): does the line figure on each page say the Hebrew name printed above it?

Each figure is the name traced on the Rose of 22 letters, a small ring at the first letter and a foot bar at the last, fitted to the lower triangle.
The rose is the one Echols prints in Ritual, p. 172 (record THE-0017, read from the page image), which is also what these 360 figures follow:
  outer ring, counter-clockwise from the top: Heh Vav Zayin Cheth Teth Yod Lamed Nun Samekh Ayin Tzaddi Qoph
  middle ring, counter-clockwise from just left of the top: Peh Resh Beth Daleth Gimel Tav Kaph
  inner ring: Aleph at the top, Mem lower left, Shin lower right
For each page the name's path on that rose is laid over the printed figure with the best single scale and shift, and the mean gap between the two
(both ways, in pixels of the 624-pixel-wide printed image) is the score. A page whose figure is its name scores about 1; a page whose figure is another
name scores several times that. Usage: audit_the0021_sigils.py <record.json> <queue.json> <lib dir> <out.json>"""
import json, sys, os, io, math
import numpy as np, fitz
from PIL import Image
from scipy import ndimage as ndi
from scipy.optimize import minimize
rec, queue, lib, out = sys.argv[1:5]
d = json.load(open(rec)); A = d['angels']; q = [x for x in json.load(open(queue)) if x['id'] == 'ARCHIVE-BOOK-THE-0021'][0]; doc = fitz.open(os.path.join(lib, q['path']))
R2, R3 = float(os.environ.get('ROSE_R2', 0.676)), float(os.environ.get('ROSE_R3', 0.382))
def at(deg, r): a = math.radians(deg); return np.array([-math.sin(a) * r, -math.cos(a) * r])     # degrees counter-clockwise from the top; y runs down
ROSE = {}
for i, c in enumerate('הוזחטילנסעצק'): ROSE[c] = at(30 * i, 1.0)
for i, c in enumerate(os.environ.get('ROSE_MIDDLE', 'פרבדגתכ')): ROSE[c] = at(180 / 7 + i * 360 / 7, R2)
ROSE['א'] = at(0, R3); ROSE['מ'] = at(120, R3); ROSE['ש'] = at(240, R3)
FIN = {'ך': 'כ', 'ם': 'מ', 'ן': 'נ', 'ף': 'פ', 'ץ': 'צ'}
K = 2; W, H = 624 * K, 476 * K
import cv2
mask = np.zeros((H, W), np.uint8); cv2.fillPoly(mask, [(np.array([(225.7, 280.9), (350.3, 280.9), (288, 389.5)]) * K).round().astype(np.int32)], 1)
def ink_of(page):
    im = Image.open(io.BytesIO(doc.extract_image(doc[page - 1].get_images(full=True)[0][0])['image'])).convert('L').resize((W, H), Image.LANCZOS)
    g = (np.array(im) < 128) & (mask > 0); lab, n = ndi.label(g)
    if n == 0: return None
    return lab == (1 + int(np.argmax(ndi.sum(g, lab, range(1, n + 1)))))
def samples(V, step=1.5):
    out = [V[0]]
    for a, b in zip(V, V[1:]):
        n = max(1, int(np.hypot(*(b - a)) / step)); out += [a + (b - a) * t / n for t in range(1, n + 1)]
    return np.array(out)
def score(word, ink, dist_to_ink, ink_pts):
    L = [FIN.get(c, c) for c in word]
    if os.environ.get('ONCE'): L = list(dict.fromkeys(L))        # the book's practice: a letter already used is not visited again
    if any(c not in ROSE for c in L) or len(L) < 2: return None, None
    M = np.array([ROSE[c] for c in L]); ys, xs = np.nonzero(ink); lo = np.array([xs.min(), ys.min()], float); hi = np.array([xs.max(), ys.max()], float)
    mlo, mhi = M.min(0), M.max(0); span = np.maximum(mhi - mlo, 1e-6); best = None
    for s0 in {float(((hi - lo) / span).min()), float(((hi - lo) / span).max()), float(np.hypot(*(hi - lo)) / np.hypot(*span))}:
        t0 = (lo + hi) / 2 - s0 * (mlo + mhi) / 2
        def cost(p):
            if not 20 < p[0] < 400: return 1e6                       # a scale outside any figure that fits the triangle
            V = p[0] * M + p[1:3]; S = samples(V); xi = np.clip(S[:, 0].round().astype(int), 0, W - 1); yi = np.clip(S[:, 1].round().astype(int), 0, H - 1)
            a = dist_to_ink[yi, xi].mean()                                   # the name's path lies on printed ink
            dd = np.full(len(ink_pts), 1e9)
            for u, v in zip(V, V[1:]):                                     # distance from each printed point to the nearest stroke of the path
                w = v - u; l2 = float(w @ w)
                if l2 < 1e-9: dd = np.minimum(dd, np.hypot(*(ink_pts - u).T)); continue
                t = np.clip(((ink_pts - u) @ w) / l2, 0, 1); dd = np.minimum(dd, np.hypot(*(ink_pts - (u + t[:, None] * w)).T))
            b = np.clip(dd - 4.5 * K, 0, None).mean()                      # printed ink lies on the path (ring and foot bar allowed for)
            return a + b
        r = minimize(cost, [s0, t0[0], t0[1]], method='Nelder-Mead', options={'xatol': 0.2, 'fatol': 0.01, 'maxiter': 300})
        if best is None or r.fun < best[0]: best = (r.fun, [round(float(v), 2) for v in r.x])
    return round(float(best[0]) / K, 2), best[1]
rows = []; lo_n, hi_n = [int(x) for x in os.environ.get('RANGE', '1-360').split('-')]
for a in A:
    if not lo_n <= a['number'] <= hi_n: continue
    if os.environ.get('ONLY') and str(a['number']) not in os.environ['ONLY'].split(','): continue
    ink = ink_of(a['sigil_page'])
    if ink is None: rows.append({'n': a['number'], 'name': a['name'], 'score': None}); continue
    dist = ndi.distance_transform_edt(~ink); ys, xs = np.nonzero(ink); idx = np.random.RandomState(1).choice(len(xs), min(len(xs), 300), replace=False); pts = np.stack([xs[idx], ys[idx]], 1).astype(float)
    r = {'n': a['number'], 'name': a['name'], 'sign': a['sign'], 'degree': a['degree'], 'page': a['sigil_page'], 'hebrew': a['hebrew_on_sigil']}; r['score'], r['fit'] = score(a['hebrew_on_sigil'], ink, dist, pts)
    if os.environ.get('DECODE'):   # what else could the figure be saying: the name with letters already used left out, one letter dropped, or one letter changed
        w = a['hebrew_on_sigil']; seen = []; [seen.append(c) for c in w if FIN.get(c, c) not in [FIN.get(x, x) for x in seen]]; cands = {''.join(seen): 'letters already used are not visited again'}
        for i in range(len(w)): cands.setdefault(w[:i] + w[i + 1:], f'without letter {i + 1}')
        if os.environ.get('DECODE') == 'deep':
            for i in range(len(w)):
                for c in ROSE: cands.setdefault(w[:i] + c + w[i + 1:], f'letter {i + 1} as {c}')
        cands.pop(w, None); best = sorted(((score(x, ink, dist, pts)[0], x, why) for x, why in cands.items() if len(x) >= 2), key=lambda t: (t[0] is None, t[0]))[:3]
        r['decode'] = [[b[0], b[1], b[2]] for b in best]
    if a.get('hebrew_printed'): r['printed'] = a['hebrew_printed']; r['score_printed'] = score(a['hebrew_printed'], ink, dist, pts)[0]
    rows.append(r)
json.dump(rows, open(out, 'w'), ensure_ascii=False, indent=0)
sc = sorted(r['score'] for r in rows if r['score'] is not None); print('pages scored', len(sc), 'median', sc[len(sc) // 2], '90%', sc[int(len(sc) * .9)], 'max', sc[-1], '| not scored', sum(r['score'] is None for r in rows))
for r in sorted([r for r in rows if r['score'] is not None], key=lambda r: -r['score'])[:int(os.environ.get('SHOW', 25))]: print(' ', r['score'], r['name'], r['sign'], r['degree'], 'p', r['page'], r['hebrew'], ('printed ' + r['printed'] + ' ' + str(r['score_printed'])) if r.get('printed') else '')
