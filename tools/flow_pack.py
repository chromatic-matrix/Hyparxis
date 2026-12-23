"""Accepted Flow files -> an expansion pack. usage: python3 -I tools/flow_pack.py <accepted folder> <flow_master.json> <pack id> "<title>" <version> <out.zip>
Pictures get the key of their job (spirit__01-bael -> spirit__01_bael), a full-size webp (long side 2048) and a 900 px one; films are copied to film/. A picture whose job
replaces nothing also joins the set its screen reads (tiles, Neteru, Orphic hymns). Nothing the app already holds is overwritten: keys are new."""
import sys, os, re, json, shutil, tempfile, subprocess, collections
from PIL import Image
src, master, pid, title, ver, out = sys.argv[1:7]; J = {j['file']: j for m in master.split(',') for j in json.load(open(m))['pictures']}
OLD = {x['k'][:-4]: x for x in json.load(open('/home/claude/ship/flow_registry.json'))['items']} if os.path.exists('/home/claude/ship/flow_registry.json') else {}
# ---- a new version must fit exactly where the old picture was: same proportions, clear ground where the old one had it, the same window
import glob
import numpy as np
ART = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'ui/src/main/assets/art'); MAN = json.load(open(ART + '/manifest.json'))
def old_file(name):
    k = name[4:].replace('-', '_')
    for g in ('pieces', 'medallions', 'plates'):
        if k.startswith(g + '_'):
            for f in glob.glob(f'{ART}/{g}/*.webp'):
                if os.path.basename(f)[:-5].lower() == k[len(g) + 1:]: return g, f
    f = glob.glob(f'{ART}/painted2/*/{k}.webp'); return ('painted2', f[0]) if f else (None, None)
def magenta(a, tol=70):
    a = a.astype(int); return (abs(a[..., 0] - 255) < tol) & (a[..., 1] < tol) & (abs(a[..., 2] - 255) < tol)
def clear_ground(im):
    """Takes away a flat ground that touches the edge (magenta, or whatever one colour the corners share). None when the ground is not flat."""
    import cv2
    a = np.asarray(im.convert('RGB')).copy(); H, W = a.shape[:2]; c = np.array([a[2, 2], a[2, W - 3], a[H - 3, 2], a[H - 3, W - 3]]).astype(int)
    if (c.max(0) - c.min(0)).max() > 24: return None
    m = np.zeros((H + 2, W + 2), np.uint8)
    for x, y in [(0, 0), (W - 1, 0), (0, H - 1), (W - 1, H - 1), (W // 2, 0), (W // 2, H - 1), (0, H // 2), (W - 1, H // 2)]:
        if m[y + 1, x + 1] == 0 and abs(a[y, x].astype(int) - c[0]).max() < 30: cv2.floodFill(a, m, (x, y), (0, 0, 0), (14,) * 3, (14,) * 3, 4 | cv2.FLOODFILL_MASK_ONLY | (255 << 8))
    g = m[1:-1, 1:-1] > 0; g |= magenta(np.asarray(im.convert('RGB')), 60) if magenta(c[:1][None].astype(np.uint8)).any() else False
    al = cv2.GaussianBlur((~g * 255).astype(np.uint8), (3, 3), 0); al = np.where(g, 0, al); o = im.convert('RGBA'); o.putalpha(Image.fromarray(al.astype(np.uint8))); return o
def fit(im, w, h, cover):
    r = (max if cover else min)(w / im.width, h / im.height); q = im.resize((max(1, round(im.width * r)), max(1, round(im.height * r))), Image.LANCZOS)
    o = Image.new(q.mode, (w, h), (0,) * len(q.getbands())); o.paste(q, ((w - q.width) // 2, (h - q.height) // 2)); return o
def stand_in(im, name):
    if name.startswith('dragon__ring'):
        o = im if im.mode == 'RGBA' and im.getextrema()[3][0] < 10 else clear_ground(im)
        if o is None: return None, 'no clear ground round the ring'
        a = np.asarray(o)[..., 3]; H, W = a.shape
        if a[H // 2, W // 2] > 20:                                    # the middle is a ground of its own colour
            b = np.asarray(im.convert('RGB')).astype(int); import cv2; m = np.zeros((H + 2, W + 2), np.uint8); cv2.floodFill(np.asarray(im.convert('RGB')).copy(), m, (W // 2, H // 2), (0, 0, 0), (14,) * 3, (14,) * 3, 4 | cv2.FLOODFILL_MASK_ONLY | (255 << 8))
            a = np.where(m[1:-1, 1:-1] > 0, 0, a); o.putalpha(Image.fromarray(a.astype(np.uint8)))
        if (np.asarray(o)[H // 2 - H // 20:H // 2 + H // 20, W // 2 - W // 20:W // 2 + W // 20, 3] > 20).any(): return None, 'the middle of the ring is not empty'
        x0, y0, x1, y1 = o.getbbox(); s = max(x1 - x0, y1 - y0); q = o.crop((x0, y0, x1, y1)); S = round(s / .93); c = Image.new('RGBA', (S, S)); c.paste(q, ((S - q.width) // 2, (S - q.height) // 2)); return c, ''
    g, f = old_file(name)
    if f is None: return None, 'no old picture of this name'
    old = Image.open(f); r = old.width / old.height; L = 1600; w, h = (L, round(L / r)) if r > 1 else (round(L * r), L)
    if g == 'plates':
        hole = MAN['plates'][os.path.basename(f)[:-5]]['hole']; a = np.asarray(im.convert('RGB')); m = magenta(a)
        if im.mode == 'RGBA' and not m.any(): m = np.asarray(im)[..., 3] < 30
        if m.mean() < .05: return None, 'no magenta opening found'
        ys, xs = np.where(m); x0, x1 = np.percentile(xs, [.2, 99.8]); y0, y1 = np.percentile(ys, [.2, 99.8]); sx = (hole[2] - hole[0]) * w / (x1 - x0); sy = (hole[3] - hole[1]) * h / (y1 - y0)
        if max(sx / sy, sy / sx) > 1.35: return None, 'the opening has the wrong proportions'
        import cv2; M = np.float32([[sx, 0, hole[0] * w - x0 * sx], [0, sy, hole[1] * h - y0 * sy]]); q = cv2.warpAffine(a, M, (w, h), flags=cv2.INTER_AREA, borderMode=cv2.BORDER_REFLECT); mm = cv2.dilate(cv2.warpAffine((m * 255).astype(np.uint8), M, (w, h)), np.ones((5, 5), np.uint8))
        return Image.fromarray(np.dstack([q, 255 - mm])), ''
    clear = old.mode in ('RGBA', 'LA') and old.convert('RGBA').getextrema()[3][0] < 10
    if not clear: return fit(im.convert('RGB'), w, h, True), ''
    o = im if im.mode == 'RGBA' and im.getextrema()[3][0] < 10 else clear_ground(im)
    if o is None: return None, 'no clear or flat ground to cut'
    b = o.getbbox(); 
    if not b: return None, 'empty'
    ob = old.convert('RGBA').getbbox(); q = o.crop(b); bw, bh = round((ob[2] - ob[0]) / old.width * w), round((ob[3] - ob[1]) / old.height * h); q = fit(q, bw, bh, False)
    c = Image.new('RGBA', (w, h)); c.paste(q, (round(ob[0] / old.width * w), round(ob[1] / old.height * h))); return c, ''
T = tempfile.mkdtemp(); [os.makedirs(f'{T}/{d}') for d in ('art_hi', 'art/flow', 'data', 'film')]; pics, sets, about, n = {}, {}, {}, collections.Counter()
for r, _, fs in os.walk(src):
    for f in sorted(fs):
        b, e = os.path.splitext(f); name = re.sub(r'__v\d+$', '', b); p = os.path.join(r, f)
        if e in ('.mp4', '.webm'): shutil.copy(p, f'{T}/film/{name}{e}'); n['films'] += 1; continue
        if e not in ('.png', '.jpg', '.jpeg', '.webp'): continue
        k = name.replace('-', '_'); k = k.replace('tile__', 'tile_', 1) if k.startswith('tile__') else k; im = Image.open(p); im = im.convert('RGBA' if im.mode in ('RGBA', 'LA', 'P') else 'RGB'); alt = name.endswith('-alt'); name = name[:-4] if alt else name; j = J.get(name, {}); o = OLD.get(name, {})
        if name.startswith('up__') or name.startswith('dragon__ring'):
            im, why = stand_in(im, name)
            if im is None: print('LEFT OUT', name, why); n['left out'] += 1; continue
        h = im.copy(); h.thumbnail((2048, 2048)); h.save(f'{T}/art_hi/{k}.webp', quality=88, method=5); s = im.copy(); s.thumbnail((900, 900)); s.save(f'{T}/art/flow/{k}.webp', quality=84, method=5)
        g = j.get('g') or o.get('c') or 'Pictures'; sid = 'flow_' + re.sub(r'[^a-z]+', '_', g.lower()).strip('_'); st = name.split('__')[0]
        cap = o.get('t') or name.split('__')[-1].replace('-', ' ').capitalize(); cap += ' (another version)' if alt else ''; subj = (j.get('s') or o.get('s') or '').split('. Colours:')[0]
        rec = dict(path=f'flow/{k}.webp', set=sid, caption=cap, source_work=o.get('src') or 'New picture for Hyparxis', source_page='', stream='', source_line=f"Made in Google Flow. {('After ' + o['src'].rstrip('.') + '.') if o.get('src') else 'A new picture, not a historical one.'}", w=s.width, h=s.height)
        if st == 'god' and '__neter-' in name: rec.update(set='neteru', name=cap)
        if name.startswith('hymn__orphic-'): rec.update(set='orphic', n=int(re.match(r'hymn__orphic-(\d+)', name).group(1)))
        if st == 'tile': rec.update(set='tiles', tool=name.split('__')[1])
        pics[k] = rec; sets[sid] = g; n['pictures'] += 1
        about[k] = {'t': cap, 'k': g, 's': [['The picture', [['Shows', subj[:1].upper() + subj[1:] + '.', '']]], ['Where it comes from', [['Made', 'Google Flow, from the Hyparxis master prompt', ''], ['Based on', o.get('src') or 'an original idea, no historical claim', '']]]]}
json.dump({'pictures': pics, 'sets': sets}, open(f'{T}/data/painted_add.{pid}.json', 'w'), ensure_ascii=False); json.dump(about, open(f'{T}/data/art_about.{pid}.json', 'w'), ensure_ascii=False)
if os.environ.get('PLAIN_FACES'): shutil.copy(os.environ['PLAIN_FACES'], f'{T}/data/plain_faces.json')      # where the empty round face of a plate lies: [centre x, centre y, radius] as parts of the width
subprocess.run([sys.executable, '-I', os.path.join(os.path.dirname(os.path.abspath(__file__)), 'make_pack.py'), pid, title, ver, f"{n['pictures']} pictures and {n['films']} films", out, T], check=True); shutil.rmtree(T); print(dict(n), sets)
