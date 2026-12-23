#!/usr/bin/env python3
"""The Papyrus of Ani, plate by plate, from the owner's copy of Budge's 1913 facsimile (vol. 3; public domain). These are the real papyrus with its real writing:
nothing is generated and nothing is redrawn. Reads the record's table of plates, pdf pages and chapters; renders each plate page; writes a manifest the Treasury
intake places like any other batch (entries carry 'own_file'). Usage: gen_ani_plates.py <record json> <pdf> <work dir> <proj/treasury>"""
import json, sys, os, re, subprocess
rec, pdf, work, man = sys.argv[1:5]; os.makedirs(work, exist_ok=True)
d = json.load(open(rec)); rows = next(t for t in d['tables'] if t['name'].startswith('Plates'))['rows']; out = []
for r in rows:
    m = re.match(r'Plate (\d+) \| pdf (\d+) \| chapters: (.*)$', r.strip())
    if not m: continue
    n, page, ch = int(m.group(1)), int(m.group(2)), m.group(3).strip()
    f = f'{work}/A{n:02d}_Papyrus_of_Ani_plate_{n}.jpg'
    if not os.path.exists(f):
        subprocess.run(['pdftoppm', '-f', str(page), '-l', str(page), '-scale-to', '2800', '-jpeg', '-jpegopt', 'quality=92', '-singlefile', pdf, f[:-4]], check=True)
    out.append({'code': f'A{n:02d}', 'title': f'The Papyrus of Ani, plate {n}', 'inscription': '', 'own_file': f, 'facts': {},
                'shows': 'What the plate carries, by Budge\'s numbering: ' + (('chapter ' + ch) if re.match(r'\d', ch) else ch) + '.',
                'source': f'E. A. Wallis Budge, The Papyrus of Ani: A Reproduction in Facsimile (1913), vol. 3, plate {n} (page {page} of your file). A facsimile of the papyrus itself, in the public domain: the writing is the scribe\'s own, not a redrawing.'})
json.dump(out, open(f'{man}/treasury_batch_90.json', 'w'), ensure_ascii=False, indent=1); print(len(out), 'plates;', sum(os.path.getsize(x['own_file']) for x in out) // 1048576, 'MB rendered')
