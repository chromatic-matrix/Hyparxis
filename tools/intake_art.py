"""Checks a folder of pictures handed over for the app (see proj/FLOW_PROMPT_PACK_2026-12-21.md, section 8).
usage: python3 -I tools/intake_art.py <folder> [<accepted dir>]
Names: <set>__<key>__<variant>.(png|jpg|jpeg|webp).  Writes intake_report.json in the folder; copies accepted files when a second path is given.
Refuses (never fixes silently): bad name, unknown set, short side under 1024 px, exact duplicate, near-duplicate of another file in the folder,
'-socket' in the variant with no flat black round field found, a lettered piece (.txt beside it) left for a human proof-read."""
import sys, os, re, json, hashlib, shutil
import numpy as np
from PIL import Image
SETS = {'decan', 'mansion', 'planet', 'trump', 'hall', 'scarab', 'muse', 'frame', 'icon', 'star', 'god', 'angel', 'sephirah', 'talisman', 'amulet', 'misc'}
NAME = re.compile(r'^([a-z]+)__([a-z0-9-]+)__([a-z0-9-]+)\.(png|jpe?g|webp)$')

def dhash(im):
    g = np.asarray(im.convert('L').resize((17, 16)), dtype=np.int16); return (g[:, 1:] > g[:, :-1]).flatten()

def has_socket(im):
    import cv2
    g = np.asarray(im.convert('RGB')).max(axis=2); H, W = g.shape
    n, _, st, _ = cv2.connectedComponentsWithStats((g < 40).astype(np.uint8), 8)
    for i in range(1, n):
        x, y, w, h, ar = st[i]
        if ar < W * H * 0.004 or x <= 2 or y <= 2 or x + w >= W - 2 or y + h >= H - 2: continue
        if ar / (np.pi * (max(w, h) / 2) ** 2) > 0.88 and min(w, h) / max(w, h) > 0.92: return True
    return False

def main(folder, out=None):
    rep, seen, hashes = [], {}, []
    for root, _, files in os.walk(folder):
        for f in sorted(files):
            if f.lower().endswith('.txt') or f == 'intake_report.json': continue
            p = os.path.join(root, f); r = {'file': os.path.relpath(p, folder), 'ok': False, 'why': []}; rep.append(r)
            m = NAME.match(f)
            if not m: r['why'].append('name is not <set>__<key>__<variant>.png in lower case'); continue
            if m.group(1) not in SETS: r['why'].append('unknown set "%s"' % m.group(1)); continue
            try: im = Image.open(p); im.load()
            except Exception as e: r['why'].append('cannot open: %s' % type(e).__name__); continue
            r.update(set=m.group(1), key=m.group(2), variant=m.group(3), w=im.width, h=im.height)
            if min(im.size) < 1024: r['why'].append('short side under 1024 px')
            h = hashlib.sha256(open(p, 'rb').read()).hexdigest()
            if h in seen: r['why'].append('exact duplicate of ' + seen[h])
            seen.setdefault(h, r['file'])
            d = dhash(im)
            for other, od in hashes:
                if int((d != od).sum()) <= 10: r['why'].append('nearly the same picture as ' + other); break
            hashes.append((r['file'], d))
            if 'socket' in m.group(3) and not has_socket(im): r['why'].append('no flat black round socket found')
            r['lettered'] = os.path.exists(os.path.splitext(p)[0] + '.txt')
            r['ok'] = not r['why']
            if r['ok'] and r['lettered']: r['note'] = 'accepted for proof-reading: every word is read against the .txt before use'
            if r['ok'] and out: os.makedirs(os.path.join(out, r['set']), exist_ok=True); shutil.copy(p, os.path.join(out, r['set'], f))
    json.dump(rep, open(os.path.join(folder, 'intake_report.json'), 'w'), indent=1)
    ok = sum(r['ok'] for r in rep); print('accepted', ok, 'refused', len(rep) - ok)
    for r in rep:
        if not r['ok']: print(' REFUSED', r['file'], '::', '; '.join(r['why']))
    return rep

if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2] if len(sys.argv) > 2 else None)
