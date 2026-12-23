"""Every Flow picture the audit left out of the first pack -> a second pack, with exact repeats removed (owner 23 Dec: "just add all of the images ... remove
duplications where there are images that are the exact same ... if it is same image but different variation/alternative then keep it").
usage: python3 -I tools/flow_rest_pack.py <pack id> "<title>" <version> <out.zip>
Three groups: commissioned pictures not chosen first (verdicts.json), tarot repaintings not in the deck (judge/cards*.json), and the other repaintings of the owner's
own pictures. Left out still: films, the owner's uploads, and the five pictures made from his likeness (private). Each picture carries the reviewer's note."""
import sys, os, re, json, shutil, tempfile, subprocess, collections, hashlib
from PIL import Image
import numpy as np
F = '/home/claude/flow2'; pid, title, ver, out = sys.argv[1:5]
art = json.load(open(f'{F}/art.json')); gen = json.load(open(f'{F}/gen.json')); V = {x['n']: x for x in json.load(open(f'{F}/verdicts.json'))}; take = set(json.load(open(f'{F}/selection.json'))['take'].values())
J = {j['file']: j for m in ('flow_master', 'flow_upgrade', 'flow_vision', 'flow_works', 'flow_emblem') for j in json.load(open(f'/home/claude/ship/{m}.json')).get('pictures', [])}
cards = json.load(open(f'{F}/judge/cards.json')); CJ = {x['card']: x for i in (1, 2) for x in json.load(open(f'{F}/judge/cards_{i}.out.json'))}
items = []   # (key, set title, caption, note, file, subject)
for a in art:
    if a['n'] in take: continue
    v = V.get(a['n'], {}); job = a.get('job') or v.get('job') or (a.get('title') or 'picture'); j = J.get(job, {}); fam = job.split('__')[0] if '__' in job else 'tool'
    cap = (job.split('__')[-1].replace('-', ' ').strip(' .').capitalize()) + f" (version {a['n']})"
    note = v.get('why', ''); note = ('Not chosen first: ' if v.get('verdict') != 'refuse' else 'Set aside in the review: ') + note if note else ''
    items.append((f"rest_{re.sub(r'[^a-z0-9]+', '_', job.lower()).strip('_')[:60]}_{a['n']}", j.get('g') or {'hyper': 'Hypersigils', 'up': 'Repainted pieces', 'tool': 'Tools and vestments', 'scene': 'Scenes', 'vis': 'Visions', 'spirit': 'Spirits', 'dragon': 'Dragons', 'hall': 'Halls', 'still': 'Stills'}.get(fam, 'More pictures'), cap, note, a['file'], (j.get('s') or '').split('. Colours:')[0]))
tarot_ids = set()
for card, c in cards.items():
    used = {CJ[card]['first']} | set(CJ[card].get('also') or [])
    for x in c['new']:
        tarot_ids.add(x['id'])
        if x['k'] in used: continue
        items.append((f"rest_tarot_{card}_{x['k'].lower()}", 'Tarot: more versions', card.replace('_', ' ').title() + f" (version {x['k']})", 'Not in the deck: ' + str((CJ[card].get('candidates') or {}).get(x['k'], '')), x['file'], ''))
artids = {a['id'] for a in art}; n_like = 0
for g in gen:
    if g['id'] in artids or g['id'] in tarot_ids or g['type'] != 'IMAGE': continue
    if 'usedLikeness' in g['gi']: n_like += 1; continue
    items.append((f"rest_repaint_{g['id'][:8]}", 'Your pictures, repainted', (g.get('title') or 'Repainting').strip(' .'), '', g['file'], ''))
def dh(im):
    a = np.asarray(im.convert('L').resize((17, 16), Image.LANCZOS)).astype(int); return ((a[:, 1:] > a[:, :-1]).flatten()).tobytes()
T = tempfile.mkdtemp(); [os.makedirs(f'{T}/{d}') for d in ('art_hi', 'art/flow', 'data')]; pics, sets, about, n = {}, {}, {}, collections.Counter(); seen_sha, seen_dh = set(), {}
PART = tuple(int(x) for x in os.environ['PART'].split('/')) if os.environ.get('PART') else None; IDX = {}
ONLY = os.environ.get('ONLY', '')   # 'tarot' or 'rest': the whole is over the 400 MiB a file may have when it is sent, so it goes as two packs
for k, g, cap, note, f, subj in items:
    if (ONLY == 'tarot' and not g.startswith('Tarot')) or (ONLY == 'rest' and g.startswith('Tarot')): continue
    if not os.path.exists(f): n['missing'] += 1; continue
    sha = hashlib.sha256(open(f, 'rb').read()).hexdigest()
    if sha in seen_sha: n['exact repeats removed'] += 1; continue
    seen_sha.add(sha); im = Image.open(f); im = im.convert('RGBA' if im.mode in ('RGBA', 'LA', 'P') else 'RGB'); d = (dh(im), im.size)
    if d in seen_dh: n['exact repeats removed'] += 1; continue
    seen_dh[d] = k
    if PART and (IDX.setdefault(k, len(IDX)) % PART[1]) != PART[0] - 1: continue   # counted after repeats are removed, so no repeat slips into another part; PART=2/3: every third picture, second share, so each part is a small download
    h = im.copy(); h.thumbnail((1800, 1800)); h.save(f'{T}/art_hi/{k}.webp', quality=86, method=4); s = im.copy(); s.thumbnail((720, 720)); s.save(f'{T}/art/flow/{k}.webp', quality=82, method=4)
    sid = 'flowrest_' + re.sub(r'[^a-z]+', '_', g.lower()).strip('_'); sets[sid] = 'More: ' + g if not g.startswith(('Tarot', 'Your')) else g
    pics[k] = dict(path=f'flow/{k}.webp', set=sid, caption=cap, source_work='New picture for Hyparxis', source_page='', stream='', source_line='Made in Google Flow. A new picture, not a historical one.', w=s.width, h=s.height)
    sec = [['Where it comes from', [['Made', 'Google Flow, from the Hyparxis prompts', '']]]]
    if subj: sec.insert(0, ['The picture', [['Asked for', subj[:1].upper() + subj[1:] + '.', '']]])
    if note: sec.append(['From the review', [['Note', note, ''], ['Use', 'For looking and study. Any lettering in it has not been checked against a source.', '']]])
    about[k] = {'t': cap, 'k': g, 's': sec}; n['pictures'] += 1; n[g] += 1
json.dump({'pictures': pics, 'sets': sets}, open(f'{T}/data/painted_add.{pid}.json', 'w'), ensure_ascii=False); json.dump(about, open(f'{T}/data/art_about.{pid}.json', 'w'), ensure_ascii=False)
subprocess.run([sys.executable, '-I', os.path.join(os.path.dirname(os.path.abspath(__file__)), 'make_pack.py'), pid, title, ver, f"{n['pictures']} pictures", out, T], check=True); shutil.rmtree(T); print('likeness left out', n_like, dict(n))
