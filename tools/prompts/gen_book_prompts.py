#!/usr/bin/env python3
"""Picture prompts for everything a book describes that can be pictured. Owner, 24 Dec 2026: "If my huggingface account is out of usage, as we continue
mining and development i need you to always engineer the prompts for all images, assets, and everything that books gives us instructions on how to
create, visualizations, diagrams, materials". One line for each described image, vision, being or made thing of each record, from the book's own words
(the reader's restatement with its page); nothing is added to what the book says is in the picture. Files of 20, each whole in itself, as he asked.
A figure the book PRINTS (sigil, seal, character) is never prompted: its page is shown instead. Writing goes on a piece only where the record holds an
inscription already read against the page; otherwise the line forbids writing.
Usage: gen_book_prompts.py <records dir> <out dir> [book ids...]"""
import json, sys, os, re, glob
rec, out = sys.argv[1:3]; only = set(sys.argv[3:])
HEAD = '''HYPARXIS: PICTURES FROM THE BOOKS  ({title})
For Google Flow, Gemini, ChatGPT or Hugging Face. Paste START HERE once, then the numbered lines (all 20, or a few at a time).
Each line begins with its code; keep the code in the file name of the picture so the app can place it.

START HERE (always active)
You are the sculptor, goldsmith, painter and temple photographer of one private sanctuary. Make each line as ONE picture, upright 4:5, the subject whole and near the middle.
Look: ornate, decorative, sacred, divine, visionary, hyperrealistic and three-dimensional, with the saturated jewel colour of psychedelic sacred art. Statues, shrines, reliefs and talismans as real things in real places: stone with grain and chips, gold worn and warm and never like plastic, bronze with patina, cloth with weave; one main light with deep shadow; maximal exact ornament where the line leaves a surface free; no glow without a source.
Make exactly what the line says and nothing it does not say: every figure, object, number, colour and material named is in the picture, and none is swapped for another. Count heads, limbs, wings and objects before you finish.
Writing: NONE, unless a line ends with INSCRIPTION and gives the exact characters; then carve exactly those characters once, where it says, and no others. Never invent letters, runes, glyphs, seals or signs; where a line says a seal or character is "as printed in the book", leave a plain smooth field for it.
No two pictures share a composition: change the place, the angle, the hour and the light from line to line.

THE LINES
'''
def s(x): return '' if x is None else (x if isinstance(x, str) else '; '.join(map(str, x)) if isinstance(x, list) else json.dumps(x, ensure_ascii=False)).strip()
def tidy(t): return re.sub(r'\s+', ' ', re.sub(r'\((?:pdf|p+\.?)\s*[\d, –-]+\)|\bpdf\s*\d+(?:-\d+)?', '', s(t))).strip(' ;,.')
total = {}
for f in sorted(glob.glob(f'{rec}/ARCHIVE-BOOK-*.json')):
    if re.search(r'\.v\d', f): continue
    b = os.path.basename(f)[13:-5]
    if only and b not in only: continue
    try: d = json.load(open(f))
    except Exception: continue
    lines = []
    def add(kind, name, what, page, extra='', ins='', flag=''):
        what = tidy(what)
        if len(what) < 25: return
        code = f'{b.replace("-", "")}_{kind}{len(lines) + 1:03d}'
        t = f'{code} {tidy(name).upper()[:70]}. {what}.' + (' ' + extra if extra else '')
        t += f' INSCRIPTION, exactly: {ins}' if ins else ' No writing anywhere.'
        lines.append({'code': code, 'kind': kind, 'name': tidy(name), 'page': s(page), 'line': t, 'flag': s(flag)})
    for m in d.get('makes') or []:
        if not isinstance(m, dict): continue
        k = s(m.get('kind')); fig = s(m.get('figure')); printed = bool(s(m.get('figure_page')))
        if k in ('image',) or (k in ('object', 'garment', 'furnishing', 'talisman', 'figure') and not printed):
            mat = tidy(m.get('materials')); col = tidy(m.get('colours')); form = tidy(m.get('size_or_form'))
            extra = ' '.join(x for x in [f'Made of: {mat}.' if mat and not mat.lower().startswith('not stated') else '', f'Colours: {col}.' if col else '', f'Form: {form}.' if form and form.lower() != 'not stated' else ''] if x)
            ok = s(m.get('inscription_check')).lower().startswith(('read', 'checked')) and s(m.get('inscription'))
            add('I' if k == 'image' else 'M', m.get('thing'), fig or s(m.get('thing')), m.get('page'), extra, s(m.get('inscription')) if ok else '', m.get('ethics_flag') or m.get('hazard'))
    for h in (d.get('spirits') or []) + (d.get('heads') or []) + (d.get('angels') or []) + (d.get('beings') or []):
        if not isinstance(h, dict): continue
        look = s(h.get('appearance')) or s(h.get('image_restated')) or s(h.get('magical_image'))
        nm = s(h.get('name') or h.get('name_as_printed'))
        if look and nm: add('B', nm, ('A shrine statue or sacred image for ' + nm + ': ' if len(look) < 90 else '') + look, h.get('page'), ('Its domain: ' + tidy(h.get('domain') or h.get('faculty')) + '.') if s(h.get('domain') or h.get('faculty')) else '')
    for r in d.get('rituals') or []:
        if not isinstance(r, dict): continue
        for v in r.get('visions') or []:
            if isinstance(v, dict) and s(v.get('scene')): add('V', s(r.get('name')) + ', step ' + s(v.get('step')), 'A vision as the rite describes it: ' + s(v.get('scene')), v.get('page'))
    for m in d.get('myths') or []:   # a story's telling as one scene: its turning point, with every figure the telling names
        if isinstance(m, dict) and s(m.get('telling')): add('S', m.get('title'), 'One scene that shows the turning point of this story, as a great sacred painting or temple relief brought to life, with each figure it names: ' + s(m.get('telling')), m.get('pages') or m.get('page'))
    if not lines: continue
    od = f'{out}/{b}'; os.makedirs(od, exist_ok=True)
    for x in glob.glob(f'{od}/*.txt'): os.remove(x)
    title = s(d.get('title'))[:70]
    for i in range(0, len(lines), 20):
        part = lines[i:i + 20]; n = i // 20 + 1
        open(f'{od}/Hyparxis_Prompts_{b}_{n:02d}.txt', 'w').write(HEAD.format(title=title) + '\n\n'.join(f'{j + 1}. {x["line"]}' for j, x in enumerate(part)) + '\n')
    json.dump({'book': b, 'title': s(d.get('title')), 'lines': lines}, open(f'{od}/prompts.json', 'w'), ensure_ascii=False, indent=1)
    total[b] = len(lines)
print(sum(total.values()), 'prompts in', sum((v + 19) // 20 for v in total.values()), 'files;', sorted(total.items(), key=lambda x: -x[1])[:14])
