#!/usr/bin/env python3
"""Everything the mined books tell the reader to MAKE (owner ruling 23 Dec 2026; reader brief 4d): one list for the app's Making Bench, and the book's own drawing of
each thing, cut from the owner's copy, for a picture pack (private: never in Git). Rows are as the records hold them; nothing is added.
Usage: gen_makes.py <records dir> <queue json> <lib dir> <out makes.json> <pack dir>"""
import json, sys, os, re, glob, subprocess
rec, queue, lib, out, pack = sys.argv[1:6]
TOXIC = re.compile(r'datura|belladonna|nightshade|henbane|aconit|monkshood|wolfsbane|hemlock|mandrake|mandragora|foxglove|digitalis|amanita|fly agaric|brugmansia|oleander|hellebore|toloache|thorn ?apple|jimson|\byew\b|baneful berr|poison', re.I)
PREP = re.compile(r'ointment|unguent|salve|\boils?\b|tincture|extract|\btea\b|brew|potion|infus|decoct|\bink\b|bottle|incense|smok|elixir|\bwine\b|powder|philtre|draught', re.I); os.makedirs(f'{pack}/art_hi', exist_ok=True)
Q = {b['id']: b for b in json.load(open(queue))}
def s(x): return re.sub(r'\s+', ' ', str(x if x is not None else '')).strip()
def clean(v): v = s(v); return '' if v.lower() in ('not stated', 'none stated', 'none', 'n/a', 'none given') else v
def steps(v):
    if isinstance(v, list): return [re.sub(r'^\d+[.)]\s*', '', s(x)) for x in v if s(x)]
    v = clean(v); parts = [p.strip() for p in re.split(r'(?:(?<=\.)\s+|^)(?=\d+[.)]\s)', v) if p.strip()]
    return [re.sub(r'^\d+[.)]\s*', '', p) for p in parts] if len(parts) > 1 else ([v] if v else [])
rows, figs, books = [], 0, {}
for f in sorted(glob.glob(f'{rec}/ARCHIVE-BOOK-*.json')):
    m = re.match(r'ARCHIVE-BOOK-([A-Z0-9]+-\d+)\.json$', os.path.basename(f))
    if not m: continue
    d = json.load(open(f)); mk = d.get('makes') or []
    if not mk: continue
    bid = m.group(1); aid = 'ARCHIVE-BOOK-' + bid; title = s(d.get('title')) or s(Q.get(aid, {}).get('title')); books[bid] = title
    pdf = os.path.join(lib, Q[aid]['path']) if aid in Q else ''
    book_safety = [clean(t) for t in (d.get('safety') or []) if isinstance(t, str) and clean(t)]
    for n, x in enumerate(mk, 1):
        fp = re.search(r'\d+', s(x.get('figure_page'))); pic = ''
        if fp and pdf.lower().endswith('.pdf') and os.path.exists(pdf):
            pic = f'art_hi/make_{bid.replace("-", "_")}_p{int(fp.group())}.webp'; dst = f'{pack}/{pic}'
            if not os.path.exists(dst):
                tmp = dst[:-5]; r = subprocess.run(['pdftoppm', '-f', fp.group(), '-l', fp.group(), '-scale-to', '1500', '-jpeg', '-jpegopt', 'quality=90', '-singlefile', pdf, tmp], capture_output=True)
                if r.returncode == 0 and os.path.exists(tmp + '.jpg'):
                    from PIL import Image
                    Image.open(tmp + '.jpg').convert('RGB').save(dst, 'WEBP', quality=80, method=4); os.remove(tmp + '.jpg')
                else: pic = ''
            if pic: figs += 1
        chk = s(x.get('inscription_check')); ins = clean(x.get('inscription'))
        sure = bool(ins) and chk.lower().startswith('read from page image') and not re.search(r'tentative|crude|doubt|uncertain|\?', chk + ' ' + s(x.get('inscription_certainty')) + ' ' + ins, re.I)
        hz = x.get('hazard'); hz = ', '.join(clean(h) for h in hz if clean(h)) if isinstance(hz, list) else clean(hz)
        flag = '; '.join(t for t in [clean(x.get('ethics_flag')), ('hazard: ' + hz) if hz else '', clean(x.get('cautions'))] if t)
        prep = ' '.join([s(x.get('thing')), s(x.get('kind')), clean(x.get('materials'))])
        kind0 = s(x.get('kind')).lower(); thing0 = s(x.get('thing'))
        toxic = kind0 not in ('figure', 'layout', 'chart', 'table', 'inscription') and bool((TOXIC.search(prep + ' ' + ' '.join(steps(x.get('how_made')))) and PREP.search(prep))
                    or (bid == 'SOL-0049' and (kind0 == 'mixture' or PREP.search(thing0))))   # something to put on, take in or burn, made with a poisonous plant; every mixture of The Poison Path Grimoire is one
        if toxic: flag = '; '.join(t for t in [flag, 'hazard: made with a poisonous plant, which can harm through the skin, by mouth or as smoke. Shown so that you know what the book says; it is not offered step by step'] + book_safety[:2] if t)
        rows.append({'id': f'{bid}#{n}', 'book': bid, 'thing': s(x.get('thing')), 'kind': s(x.get('kind')) or 'object', 'materials': clean(x.get('materials')), 'form': clean(x.get('size_or_form')), 'colours': clean(x.get('colours')),
                     'figure': clean(x.get('figure')), 'inscription': ins, 'script': clean(x.get('inscription_script')), 'check': chk, 'sure': sure, 'when': clean(x.get('made_when')), 'how': steps(x.get('how_made')),
                     'consecration': steps(x.get('consecration')), 'use': clean(x.get('used_for')), 'rule': clean(x.get('rule_to_compute')), 'substitute': clean(x.get('substitute')), 'page': s(x.get('page')), 'pic': pic, 'flag': flag, 'apart': toxic or bool(re.search(r'baneful|coercive', clean(x.get('ethics_flag')), re.I))})
json.dump({'books': books, 'makes': rows}, open(out, 'w'), ensure_ascii=False)
import zipfile, datetime
files = sorted(glob.glob(f'{pack}/art_hi/make_*.webp')); total = sum(os.path.getsize(f) for f in files); zp = os.path.abspath(f'{pack}/../Hyparxis-pack-book-figures-1.zip')
with zipfile.ZipFile(zp, 'w', zipfile.ZIP_STORED) as z:
    z.writestr('pack.json', json.dumps({'id': 'book-figures', 'title': 'The books\' own figures', 'version': datetime.date.today().isoformat(), 'about': f'{len(files)} pages from your own copies: the drawing each book gives for the things it tells you to make. For your own use.', 'files': len(files), 'bytes': total}))
    for f in files: z.write(f, 'art_hi/' + os.path.basename(f))
import collections
print(len(rows), 'things to make from', len(books), 'books;', dict(collections.Counter(r['kind'] for r in rows).most_common(12)), ';', sum(r['sure'] for r in rows), 'with a checked inscription;', len(files), 'figure pages,', total // 1048576, 'MB ->', zp, ';', sum(bool(r['flag']) for r in rows), 'marked')
