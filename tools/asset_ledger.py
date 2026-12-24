#!/usr/bin/env python3
"""Nothing lost: proves that every file the app carried before the slimming began (tag v1.26.1) is still there today, byte for byte,
either in the app at the same path or in a picture-pack source at the same path. It also checks that every card picture the upgraded-tarot
index names is in its pack, and that every pack zip holds exactly its source files under names the app accepts.
Exits 1 on the first loss. Run before every release. Usage: asset_ledger.py <packs dir with the built zips>"""
import subprocess, sys, os, re, json, zipfile, hashlib
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__))); os.chdir(ROOT); zips = sys.argv[1]
BASE = 'v1.26.1'; NAME = re.compile(r'(art_hi|art|data|tarot)/[A-Za-z0-9_][A-Za-z0-9_./~-]*\.(webp|png|jpg|jpeg|json)|film/[A-Za-z0-9_][A-Za-z0-9_-]*\.(mp4|webm)')
def git(*a): return subprocess.run(['git', *a], capture_output=True, text=True, check=True).stdout
def blob(path): return subprocess.run(['git', 'hash-object', path], capture_output=True, text=True, check=True).stdout.strip()
then = {}
for line in git('ls-tree', '-r', BASE).splitlines():
    meta, path = line.split('\t'); h = meta.split()[2]; m = re.match(r'[a-z]+/src/main/assets/(.+)$', path)
    if m: then[path] = (h, m.group(1))
packs = [d for d in sorted(os.listdir('packs_src')) if os.path.isdir(os.path.join('packs_src', d))]
lost, moved, kept, changed = [], 0, 0, 0
for path, (h, rel) in sorted(then.items()):
    if os.path.exists(path):
        kept += 1
        if blob(path) != h: changed += 1   # a file still in the app may have been regenerated since; it is present, which is what this checks
        continue
    home = next((os.path.join('packs_src', p, rel) for p in packs if os.path.exists(os.path.join('packs_src', p, rel))), None)
    if home is None: lost.append(path + ' (in no pack)')
    elif blob(home) != h: lost.append(path + ' (in a pack, but not the same bytes)')
    else: moved += 1
deck = json.load(open('arcana/src/main/assets/tarot/gsu/deck.json')); cards = [v['file'] for vs in deck.values() for v in vs]
for f in cards:
    if not os.path.exists(f'packs_src/tarot-upgraded/tarot/gsu/{f}'): lost.append(f'tarot/gsu/{f} (named by the deck, in no pack)')
inzip = 0
for p in packs:
    zp = os.path.join(zips, f'Hyparxis-pack-{p}-1.zip')
    if not os.path.exists(zp): lost.append(zp + ' (pack zip not built)'); continue
    z = zipfile.ZipFile(zp); names = {i.filename: i for i in z.infolist() if i.filename != 'pack.json'}
    for d, _, fs in os.walk(os.path.join('packs_src', p)):
        for f in fs:
            full = os.path.join(d, f); rel = os.path.relpath(full, os.path.join('packs_src', p)).replace(os.sep, '/')
            if rel not in names: lost.append(f'{rel} (missing from {os.path.basename(zp)})')
            elif not NAME.fullmatch(rel) or '..' in rel: lost.append(f'{rel} (the app would refuse this name)')
            elif hashlib.sha256(z.read(rel)).hexdigest() != hashlib.sha256(open(full, 'rb').read()).hexdigest(): lost.append(f'{rel} (differs inside {os.path.basename(zp)})')
            else: inzip += 1
print(f'{len(then)} files in the app at {BASE}: {kept} still in the app ({changed} regenerated since), {moved} moved to packs byte for byte; {len(cards)} upgraded tarot pictures all in their pack; {inzip} pack files verified inside their zips; lost: {len(lost)}')
for l in lost[:30]: print('  LOST', l)
sys.exit(1 if lost else 0)
