#!/usr/bin/env python3
"""What the books give that can be shown, and what the app shows of it. Owner, 24 Dec 2026: "What else do the books tell us that we havent created images
and assets for?" Counts only what the mined records hold; nothing is guessed.
Usage: visual_ledger.py <records dir> <makes.json> <powers.json> <out .md>"""
import json, sys, glob, re, os
from collections import Counter
rec, makes, powers, out = sys.argv[1:5]
mk = json.load(open(makes))['makes']; pw = json.load(open(powers))
VIS = re.compile(r"\b(visuali[sz]e|imagine|picture (?:a|the|your)|see yourself|in your mind|mind's eye|envision)\b", re.I)
by = Counter(); nopic = Counter(); ins = 0
for m in mk:
    by[m.get('kind') or '?'] += 1
    if not m.get('pic'): nopic[m.get('kind') or '?'] += 1; ins += bool(m.get('inscription'))
vis = Counter(); rites = 0; images = 0
for f in sorted(glob.glob(f'{rec}/*.json')):
    if re.search(r'\.v\d', f): continue
    try: d = json.load(open(f))
    except Exception: continue
    b = os.path.basename(f)[13:-5]
    for r in d.get('rituals') or []:
        if isinstance(r, dict):
            k = sum(1 for s in (r.get('steps') or []) if isinstance(s, str) and VIS.search(s)); vis[b] += k; rites += k > 0
    for h in (d.get('spirits') or []) + (d.get('heads') or []):
        if isinstance(h, dict) and (h.get('magical_image') or h.get('appearance') or h.get('image_restated')): images += 1
    for a in d.get('angels') or []:
        if isinstance(a, dict) and a.get('image_restated'): images += 1
figs = sum(len(r.get('figs') or []) for r in pw['rows']) + sum(len(m.get('figs') or []) for m in pw['methods'].values())
L = ['# What the books give that can be shown', '', f'Made by tools/audit/visual_ledger.py from {len(glob.glob(rec + "/*.json"))} records.', '',
     '## Shown now', f'- Things to make, with the book\'s own drawing: {sum(1 for m in mk if m.get("pic"))} of {len(mk)}.', f'- Figures a rite points to by page, now on the rite\'s page and in its step player: {figs}.',
     f'- Rites with a sigil or seal page of their own: {sum(1 for r in pw["rows"] if r.get("pic"))}.', '', '## Not shown yet',
     f'- Things to make that have no picture: {sum(nopic.values())} ({", ".join(f"{k} {v}" for k, v in nopic.most_common())}). {ins} of them carry an inscription that must be read against the page before any picture enters.',
     f'- Steps that ask you to see something in the mind: {sum(vis.values())}, in {rites} rites of {sum(1 for v in vis.values() if v)} books. Most: ' + ', '.join(f'{b} {n}' for b, n in vis.most_common(10)) + '.',
     f'- Beings whose look a book describes in words (an image for a degree, a head, a spirit): {images}.', '',
     '## The three ways a picture is made', '1. The book prints it (sigil, seal, pentacle, square, diagram): the page of his own copy, never redrawn.',
     '2. The book gives a rule (a square, a wheel, a table, a sigil traced on a rose): drawn by the app from the rule, tested against the book\'s own example.',
     '3. The book describes it in words (a vision, a figure, a tool, a robe, a temple): made on Hugging Face from those words and marked as pictured from the words. Writing on it only when read letter by letter against the source.']
open(out, 'w').write('\n'.join(L) + '\n'); print('\n'.join(L[4:12]))
