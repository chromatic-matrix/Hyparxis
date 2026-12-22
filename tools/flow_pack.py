"""Accepted Flow files -> an expansion pack. usage: python3 -I tools/flow_pack.py <accepted folder> <flow_master.json> <pack id> "<title>" <version> <out.zip>
Pictures get the key of their job (spirit__01-bael -> spirit__01_bael), a full-size webp (long side 2048) and a 900 px one; films are copied to film/. A picture whose job
replaces nothing also joins the set its screen reads (tiles, Neteru, Orphic hymns). Nothing the app already holds is overwritten: keys are new."""
import sys, os, re, json, shutil, tempfile, subprocess, collections
from PIL import Image
src, master, pid, title, ver, out = sys.argv[1:7]; J = {j['file']: j for j in json.load(open(master))['pictures']}
OLD = {x['k'][:-4]: x for x in json.load(open('/home/claude/ship/flow_registry.json'))['items']} if os.path.exists('/home/claude/ship/flow_registry.json') else {}
T = tempfile.mkdtemp(); [os.makedirs(f'{T}/{d}') for d in ('art_hi', 'art/flow', 'data', 'film')]; pics, sets, about, n = {}, {}, {}, collections.Counter()
for r, _, fs in os.walk(src):
    for f in sorted(fs):
        b, e = os.path.splitext(f); name = re.sub(r'__v\d+$', '', b); p = os.path.join(r, f)
        if e in ('.mp4', '.webm'): shutil.copy(p, f'{T}/film/{name}{e}'); n['films'] += 1; continue
        if e not in ('.png', '.jpg', '.jpeg', '.webp'): continue
        k = name.replace('-', '_'); k = k.replace('tile__', 'tile_', 1) if k.startswith('tile__') else k; im = Image.open(p); im = im.convert('RGBA' if im.mode in ('RGBA', 'LA', 'P') else 'RGB'); j = J.get(name, {}); o = OLD.get(name, {})
        h = im.copy(); h.thumbnail((2048, 2048)); h.save(f'{T}/art_hi/{k}.webp', quality=88, method=5); s = im.copy(); s.thumbnail((900, 900)); s.save(f'{T}/art/flow/{k}.webp', quality=84, method=5)
        g = j.get('g') or o.get('c') or 'Pictures'; sid = 'flow_' + re.sub(r'[^a-z]+', '_', g.lower()).strip('_'); st = name.split('__')[0]
        cap = o.get('t') or name.split('__')[-1].replace('-', ' ').capitalize(); subj = (j.get('s') or o.get('s') or '').split('. Colours:')[0]
        rec = dict(path=f'flow/{k}.webp', set=sid, caption=cap, source_work=o.get('src') or 'New picture for Hyparxis', source_page='', stream='', source_line=f"Made in Google Flow. {('After ' + o['src'].rstrip('.') + '.') if o.get('src') else 'A new picture, not a historical one.'}", w=s.width, h=s.height)
        if st == 'god' and '__neter-' in name: rec.update(set='neteru', name=cap)
        if name.startswith('hymn__orphic-'): rec.update(set='orphic', n=int(re.match(r'hymn__orphic-(\d+)', name).group(1)))
        if st == 'tile': rec.update(set='tiles', tool=name.split('__')[1])
        pics[k] = rec; sets[sid] = g; n['pictures'] += 1
        about[k] = {'t': cap, 'k': g, 's': [['The picture', [['Shows', subj[:1].upper() + subj[1:] + '.', '']]], ['Where it comes from', [['Made', 'Google Flow, from the Hyparxis master prompt', ''], ['Based on', o.get('src') or 'an original idea, no historical claim', '']]]]}
json.dump({'pictures': pics, 'sets': sets}, open(f'{T}/data/painted_add.{pid}.json', 'w'), ensure_ascii=False); json.dump(about, open(f'{T}/data/art_about.{pid}.json', 'w'), ensure_ascii=False)
subprocess.run([sys.executable, '-I', os.path.join(os.path.dirname(os.path.abspath(__file__)), 'make_pack.py'), pid, title, ver, f"{n['pictures']} pictures and {n['films']} films", out, T], check=True); shutil.rmtree(T); print(dict(n), sets)
