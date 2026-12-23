"""Painted oracle cards -> an expansion pack the Oracle screen shows in place of its drawn faces.
usage: python3 -I tools/oracle_pack.py <folder> <pack id> "<title>" <version> <out.zip>
<folder> is searched whole. A picture's card is found, in this order: from the Flow or Gemini export's "<name>_metadata.json" beside it (the prompt or the title holds
the line's code, "07. K07 Aries 30 ..."), or from the file's own name (K07.png, k07 (2).jpg, N12-b.webp). The first picture of a card becomes its face (picture key
oracle_k07); further ones are kept as versions (oracle_k07_2 ...) in a set of their own. Exact repeats are dropped. Pictures whose card cannot be told are listed and left out.
Nothing is written on the pictures here: the app sets the card's name over the top plaque from oracle.json."""
import sys, os, re, json, hashlib, shutil, tempfile, subprocess, collections
from PIL import Image
src, pid, title, ver, out = sys.argv[1:6]; ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
cards = {}; D = json.load(open(os.path.join(ROOT, 'core/build-assets/oracle.json'))); CODE = {'keys': 'K', 'names': 'N', 'faces': 'F', 'mansions': 'M', 'tree': 'T', 'figures': 'G', 'stones': 'S', 'runes': 'R'}
for c in D['cards']: cards[f"{CODE[c['deck']]}{c['n']:02d}"] = c
RX = re.compile(r'(?<![A-Za-z0-9])([KNFMTGSR])[ _-]?(\d{2})(?!\d)', re.I)
def code_in(text, strict):
    """The card code in a prompt: the one that follows a batch number ("07. K07 "), else, in a file name, any code."""
    m = re.search(r'\b\d{1,2}\.\s*([KNFMTGSR])(\d{2})\b', text or '', re.I) or (None if strict else RX.search(text or ''))
    if not m: return None
    k = m.group(1).upper() + m.group(2); return k if k in cards else None
found = collections.defaultdict(list); unknown = []; seen = set(); n = collections.Counter(); files = []
for dp, _, fs in os.walk(src):
    for f in sorted(fs):
        if not f.lower().endswith(('.png', '.jpg', '.jpeg', '.webp')): continue
        p = os.path.join(dp, f); k = None; stem = os.path.splitext(f)[0]
        for meta in (os.path.join(dp, stem + '_metadata.json'), p + '.json', os.path.join(dp, stem + '.json')):
            if os.path.exists(meta):
                try: m = json.load(open(meta)); k = code_in(str((m.get('generationInputs') or {}).get('prompt') or m.get('prompt') or ''), True) or code_in(str(m.get('mediaTitle') or m.get('title') or ''), False)
                except Exception: pass
                if k: break
        files.append((k or code_in(stem, False), p))
for k, p in sorted(files, key=lambda x: (x[0] is None, x[0] or '', x[1])):   # a picture whose card is known is taken before an unnamed copy of it
    sha = hashlib.sha256(open(p, 'rb').read()).hexdigest()
    if sha in seen: n['exact repeats dropped'] += 1; continue
    seen.add(sha); (found[k] if k else unknown).append(p)
T = tempfile.mkdtemp(); [os.makedirs(f'{T}/{d}') for d in ('art_hi', 'art/flow', 'data')]; pics, sets, about = {}, {}, {}
for k, ps in sorted(found.items()):
    c = cards[k]
    for i, p in enumerate(ps):
        key = f"oracle_{k.lower()}" + ('' if i == 0 else f"_{i + 1}"); im = Image.open(p); im = im.convert('RGB')
        h = im.copy(); h.thumbnail((1800, 1800)); h.save(f'{T}/art_hi/{key}.webp', quality=88, method=4); s = im.copy(); s.thumbnail((720, 720)); s.save(f'{T}/art/flow/{key}.webp', quality=84, method=4)
        sid = 'oracle_' + c['deck'] + ('' if i == 0 else '_more'); sets[sid] = 'Oracle: ' + D['decks'][c['deck']] + ('' if i == 0 else ', more versions')
        pics[key] = dict(path=f'flow/{key}.webp', set=sid, caption=f"{c['title']} ({k})" + ('' if i == 0 else f", version {i + 1}"), source_work='New picture for Hyparxis', source_page='', stream='', source_line='Painted from the Hyparxis oracle prompts. A new picture, not a historical one.', w=s.width, h=s.height)
        about[key] = {'t': c['title'], 'k': D['decks'][c['deck']], 's': [['What this card holds', [[f[0], f[1], f[2]] for f in c['fields'][:14]]], ['The picture', [['Asked for', c['scene'], ''], ['Use', 'Any writing in the picture was not asked for and has not been checked; the card\'s true names are the lines above.', '']]]]}
        n['faces' if i == 0 else 'further versions'] += 1
json.dump({'pictures': pics, 'sets': sets}, open(f'{T}/data/painted_add.{pid}.json', 'w'), ensure_ascii=False); json.dump(about, open(f'{T}/data/art_about.{pid}.json', 'w'), ensure_ascii=False)
missing = sorted(set(cards) - set(found)); by = collections.Counter(k[0] for k in found)
print(dict(n), 'cards painted by deck', dict(by), '| not told apart:', len(unknown), [os.path.basename(u) for u in unknown[:8]], '| cards still without a painting:', len(missing))
if not pics: shutil.rmtree(T); sys.exit('no card found in any picture')
subprocess.run([sys.executable, '-I', os.path.join(ROOT, 'tools/make_pack.py'), pid, title, ver, f"{n['faces']} oracle cards", out, T], check=True); shutil.rmtree(T)
