"""Full-size pictures for the zoom viewer: every painting, cut piece, plate, medallion, backdrop and museum work at the size it was made, as
/home/claude/ship/artpack/art_hi/<key>.webp, zipped as the art pack the owner adds from the gallery. The small copies stay in assets/art for lists.
usage: python3 tools/gen_art_hi.py <painted dir> <artpack images dir>   (skips files already made)"""
import sys, os, json
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import numpy as np
from PIL import Image
from multiprocessing import Pool
import gen_art_skin as G
P, W = sys.argv[1], sys.argv[2]
OUT = os.environ.get('ART_HI_OUT', '/home/claude/ship/artpack/art_hi/'); os.makedirs(OUT, exist_ok=True); A = 'ui/src/main/assets/art/'   # a separate pack the owner adds on the phone: the APK must stay under the 400 MiB delivery limit
MAX = 2752

def find(name, dirs):
    for d in dirs:
        for e in ('.png', '.jpg', '.jpeg', '.webp'):
            f = os.path.join(d, name + e)
            if os.path.exists(f): return f
def save(im, key, q=84):
    if max(im.size) > MAX: im.thumbnail((MAX, MAX), Image.LANCZOS)
    im.save(OUT + key + '.webp', 'WEBP', quality=q, method=4)
def whole(job):
    src, key = job
    if not os.path.exists(OUT + key + '.webp'): save(Image.open(src).convert('RGB'), key)
    return key
def sheet(name):
    cfg = G.SHEETS[name]; keys = [k for k, _ in cfg['keys']]
    if all(os.path.exists(OUT + k + '.webp') for k in keys): return name
    a = np.asarray(G.rgb(find(name, [P])), float); L = a.max(-1)
    b = np.concatenate([L[:60, :60].ravel(), L[-60:, -60:].ravel(), L[:60, -60:].ravel(), L[-60:, :60].ravel()])
    items = G.find_items(a, sum(cfg['rows']), cfg['rows'], cfg.get('thr', max(30.0, float(np.percentile(b, 99.9)) + 20)), cfg.get('gap', 14), cfg.get('bg_cols', 0), cfg.get('grow', 0))
    assert len(items) == len(keys), name
    if cfg.get('hull'):
        from scipy.spatial import ConvexHull; from PIL import ImageDraw
        for it in items[:cfg['hull']]:
            ys, xs = np.nonzero(it['mask']); pts = np.stack([xs, ys], 1); hm = Image.new('L', (a.shape[1], a.shape[0]), 0)
            ImageDraw.Draw(hm).polygon([tuple(map(float, q)) for q in pts[ConvexHull(pts).vertices]], fill=255); it['mask'] = np.asarray(hm) > 0
    for it, k in zip(items, keys): save(G.cut_piece(a, it, hole_frac=cfg.get('holes', 0.02), tile=cfg.get('tile', False)), k, 90)
    return name
def rnd(job):
    src, key = job
    if not os.path.exists(OUT + key + '.webp'):
        try: im = G.cut_round(np.asarray(G.rgb(src), float), 1800)
        except IndexError: im = Image.open(src).convert('RGB')     # no clear round edge: the whole painting
        save(im, key, 86)
    return key

if __name__ == '__main__':
    p2 = json.load(open(A + 'painted2.json'))['pictures']; man = json.load(open(A + 'manifest.json')); jobs = []; miss = []
    dirs = [os.path.join(P, d) for d in ('batch2', 'batch3', 'great', 'samples3')]
    for k in p2:
        f = find(k, dirs); (jobs.append((f, k)) if f else miss.append(k))
    # museum works: the pack's 1600 px files add next to nothing over the app's 1400 px copies, so only larger ones are taken
    for k in man['works']:
        f = find(k, [W])
        if f and max(Image.open(f).size) > 1800: jobs.append((f, 'work_' + k))
    for k, v in man['plates'].items():
        n = v.get('source') or ('plate_' + k.replace('planet_', '')); f = find(n, [P]) or find('frame_' + k, [P]) or find('plate_' + k.replace('planet_', ''), [P])
        (jobs.append((f, 'plate_' + k if k != 'elements' else 'plate_elements')) if f else miss.append('plate ' + k))
    for k in man['backdrops']:
        if k.startswith('painted_'):
            f = find('back_' + k[8:], [P]); (jobs.append((f, 'back_' + k)) if f else miss.append(k))
    for k in ('plate_tree', 'plate_temple'): jobs.append((find(k, [P]), k))
    rounds = [(find('zodiac_' + z, [P]), 'zodiac_' + z) for z in G.ZODIAC]
    for k in man['medallions']:
        if k.startswith('painted_'):
            n = k[8:]; f = find('med_' + n, [P]) or find('med_' + n, dirs) or find('medallion_' + n, dirs) or find(n, dirs); (rounds.append((f, k)) if f else miss.append(k))
    sheets = [s for s in G.SHEETS if find(s, [P])]
    print('whole', len(jobs), 'round', len(rounds), 'sheets', len(sheets), 'missing', miss, flush=True)
    with Pool(2) as pool:
        for _ in pool.imap_unordered(whole, jobs, 4): pass
        for _ in pool.imap_unordered(rnd, rounds): pass
        for _ in pool.imap_unordered(sheet, sheets): pass
    fs = os.listdir(OUT); json.dump({f[:-5]: list(Image.open(OUT + f).size) for f in sorted(fs) if f.endswith('.webp')}, open(os.path.join(os.path.dirname(OUT.rstrip('/')), 'art_hi.json'), 'w'))
    print('files', len(fs), sum(os.path.getsize(OUT + f) for f in fs) // 1000000, 'MB')
