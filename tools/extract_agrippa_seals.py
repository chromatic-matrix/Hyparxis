"""Agrippa, Three Books of Occult Philosophy II.22 (Purdue tr., 2021; owner's copy, private use): the 23 printed seals.
Images are matched to the caption printed directly above them (verified by rendering the pages, 2026-11-23).
Usage: extract_agrippa_seals.py <pdf> <out_dir> [<out_dir2> ...]  -> <out>/seals/<planet>_<role>.webp + seals.json"""
import sys, os, io, re, json
import pymupdf
from PIL import Image
pdf, outs = sys.argv[1], sys.argv[2:]
NAMES = {  # role per planet: (English name, Hebrew, Agrippa's number) — as in Agrippa's tables of names (pdf pp. 334-337)
 ('Saturn','intelligence'):('Agiel','אגיאל',45), ('Saturn','daemon'):('Zazel','זזאל',45),
 ('Jupiter','intelligence'):('Iophiel','יהפיאל',136), ('Jupiter','daemon'):('Hismael','הסמאל',136),
 ('Mars','intelligence'):('Graphiel','גראפיאל',325), ('Mars','daemon'):('Barzabel','ברצבאל',325),
 ('Sun','intelligence'):('Nachiel','נכיאל',111), ('Sun','daemon'):('Sorath','סורת',666),
 ('Venus','intelligence'):('Hagiel','הגיאל',49), ('Venus','daemon'):('Kedemel','קדמאל',175), ('Venus','intelligences'):('Bne Seraphim','בני שרפים',1252),
 ('Mercury','intelligence'):('Tiriel','טיריאל',260), ('Mercury','daemon'):('Taphthartharath','תפתרתרת',2080),
 ('Moon','daemon'):('Hasmodai','חשמודאי',369), ('Moon','daemon of daemons'):('Schedbarschemoth Schartathan','',3321),
 ('Moon','intelligence of intelligences'):('Malcha betharsisim hed beruah schehakim','',3321)}
PL = {'Saturn':'Saturn','Jupiter':'Jupiter','Mars':'Mars','The Sun':'Sun','Venus':'Venus','Mercury':'Mercury','The Moon':'Moon','the Sun':'Sun','the Moon':'Moon'}
d = pymupdf.open(pdf)
cap, seen, out = None, set(), []
start = next(i for i in range(300, 400) if 'SEALS OR CHARACTERS' in d[i].get_text())
for i in range(start, start + 16):
    pg = d[i]; items = []
    for b in pg.get_text('dict')['blocks']:
        if b['type'] == 0: items.append((b['bbox'][1], 'T', ' '.join(s['text'] for l in b['lines'] for s in l['spans']).strip()))
    for info in pg.get_image_info(xrefs=True): items.append((info['bbox'][1], 'I', info))
    for y, k, v in sorted(items, key=lambda x: x[0]):
        if k == 'T':
            m = re.match(r'^(Saturn|Jupiter|Mars|The Sun|Venus|Mercury|The Moon)\.?$|^(Intelligences?|Daemons?|Intelligence of intelligences|Daemon of daemons) of (Saturn|Jupiter|Mars|the Sun|Venus|Mercury|the Moon)', v)
            if m: cap = (PL[m.group(1)], 'seal') if m.group(1) else (PL[m.group(3)], m.group(2).lower().replace('daemons', 'daemon of daemons') if 'daemons' in m.group(2).lower() and 'of' not in m.group(2) else m.group(2).lower())
            if m and m.group(2) and 'of intelligences' in v: cap = (PL[m.group(3)], 'intelligence of intelligences')
            if m and m.group(2) and 'of daemons' in v: cap = (PL[m.group(3)], 'daemon of daemons')
            if m: cap = cap + (re.sub(r'[ .\d]+$', '', v),)
        else:
            x = v['xref']
            if x in seen or v['width'] > 300 or cap is None: continue
            seen.add(x)
            pix = pymupdf.Pixmap(d, x)
            if pix.n - pix.alpha > 3: pix = pymupdf.Pixmap(pymupdf.csRGB, pix)
            im = Image.open(io.BytesIO(pix.tobytes('png'))).convert('RGB')
            planet, role, caption = cap
            fn = f"{planet.lower()}_{role.replace(' ', '_')}.webp"
            nm = NAMES.get((planet, role), (None, '', None))
            out.append({'planet': planet, 'role': role, 'caption': caption, 'file': 'seals/' + fn, 'pdf_page': i + 1,
                        'name': nm[0], 'hebrew': nm[1], 'number': nm[2], 'img': im}); cap = None
assert len(out) == 23, [(o['planet'], o['role']) for o in out]
for o_dir in outs:
    os.makedirs(f'{o_dir}/seals', exist_ok=True)
    for o in out: o['img'].save(f"{o_dir}/{o['file']}", 'WEBP', quality=92)
    json.dump({'source': 'Agrippa, Three Books of Occult Philosophy, Book II ch. 22, tr. Eric Purdue (2021). Owner\'s copy; private use only.',
               'note': 'Agrippa printed totals that the Hebrew as printed does not reach for Bne Seraphim (1252) and the two Moon names (3321); a known discrepancy.',
               'seals': [{k: v for k, v in o.items() if k != 'img'} for o in out]}, open(f'{o_dir}/seals/seals.json', 'w'), ensure_ascii=False, indent=1)
print(len(out), 'seals ->', outs)
