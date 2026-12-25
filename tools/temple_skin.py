"""The temple interface: five Hugging Face halls and six carved stone medallions into the art skin. Safe to run again. Usage: temple_skin.py <dir of raw pngs>"""
import cv2, glob, json, sys, os, numpy as np
A = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'ui/src/main/assets/art/'); R = sys.argv[1]; F = lambda h: glob.glob(f'{R}/*{h}.png')[0]; m = json.load(open(A + 'manifest.json'))
C = dict(maker='', date='25 Dec 2026', culture='', medium='', museum='', url='', licence='Made for this app with FLUX 3 Image Klein on Hugging Face, 25 Dec 2026; no lettering', painted=True)
H = dict(today=('2a0e4f5e', 'Hall of the Sun'), cosmos=('c016ef5c', 'Temple of the stars'), grimoire=('8cbf1f8d', 'The buried library'), workshop=('54612ac2', 'The stone workshop'), archive=('f8995d07', 'Chamber of the pyramid'))
for a, (h, t) in H.items():
    im = cv2.imread(F(h)); g = im.astype(np.float32) / 255; b = cv2.GaussianBlur(cv2.cvtColor(im, cv2.COLOR_BGR2GRAY), (0, 0), 12).astype(np.float32) / 255; hi = float(np.percentile(b, 97))
    k = min(1., .46 / hi); g = g * k; lum = b * k; keep = 1 - .25 * np.clip((lum - .3) / .3, 0, 1); g = g * keep[..., None]   # bright marble is brought down so that words on it stay clear
    cv2.imwrite(f'{A}backdrops/temple_{a}.webp', np.clip(g * 255, 0, 255).astype(np.uint8), [cv2.IMWRITE_WEBP_QUALITY, 84])
    s = .50 if a == 'cosmos' else .34; top = float(np.percentile(cv2.GaussianBlur((g * (1 - s)).mean(2), (0, 0), 12), 98)); L = ((top + .055) / 1.055) ** 2.4; con = (.80 + .05) / (L + .05)
    m['backdrops'][f'temple_{a}'] = dict(path=f'backdrops/temple_{a}.webp', image=f'temple_{a}', contrast=round(con, 2), scrim=s, source='', title=t, **C); print(a, 'contrast of words', round(con, 1))
g = cv2.imread(F('e3d7d843'))
for i, (key, t) in enumerate([('sun_horizon', 'Sun on red granite'), ('armillary', 'Armillary sphere on lapis'), ('book', 'Open book on porphyry'), ('pentagram', 'Star on malachite'), ('temple', 'Temple front on marble'), ('crescent_star', 'Moon on onyx')]):
    x0, y0 = i % 3 * 512, i // 3 * 512; c = g[y0:y0 + 512, x0:x0 + 512]; q = cv2.GaussianBlur(cv2.cvtColor(c, cv2.COLOR_BGR2GRAY), (0, 0), 2) > 38; ys, xs = np.where(q); cx, cy = (xs.min() + xs.max()) / 2, (ys.min() + ys.max()) / 2; r = max(xs.max() - xs.min(), ys.max() - ys.min()) / 2
    k = 124 / r; T = np.float32([[k, 0, 128 - cx * k], [0, k, 128 - cy * k]]); o = cv2.warpAffine(c, T, (256, 256), flags=cv2.INTER_AREA); yy, xx = np.mgrid[:256, :256]; al = np.clip(124.5 - np.hypot(xx - 128, yy - 128), 0, 1) * 255
    cv2.imwrite(f'{A}pieces/stone_{key}.webp', np.dstack([o, al.astype(np.uint8)]), [cv2.IMWRITE_WEBP_QUALITY, 90]); m['pieces'][key].update(path=f'pieces/stone_{key}.webp', title=t, **C)
json.dump(m, open(A + 'manifest.json', 'w'), ensure_ascii=False)
