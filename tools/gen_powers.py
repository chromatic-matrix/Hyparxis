#!/usr/bin/env python3
"""Who answers this need: the books that give one angel, spirit, word or rite for one need, as one list the app can search by need.
Each row is a rite of a reading record, as the record holds it (in-copyright prose restated by the reader, names and words exact, page given).
Nothing is added: a field the record leaves empty stays empty. A rite about suicide or self-harm is left out; a rite whose aim is to poison,
drug or injure is named with its aim, cautions and page, and its preparation is not written out as steps (builder's kept line, told to the owner).
The triad rule of Secret Angel Magick (pp. 19-20, 72) is checked here against all 84 printed triads, not only the book's one example.
The 360 degree angels (THE-0021) are one row each from the record's angel list, with the one method the book gives for all of them; each angel's
sigil page is taken as a picture from the owner's own copy into the private figures pack (never into Git), and the pack's zip is rebuilt.
Usage: gen_powers.py <records dir> <makes.json> <out powers.json> <queue.json> <lib dir> <figures pack dir>"""
import json, sys, os, re, itertools, subprocess, glob, zipfile, datetime
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import harm_rules
rec, makes_path, out, queue, lib, pack = sys.argv[1:7]
Q = {x['id']: x for x in json.load(open(queue))}
BOOKS = ['THE-0027', 'THE-0021', 'THE-0015', 'SOL-0052', 'THE-0005', 'THE-0008', 'THE-0009', 'THE-0024', 'KAB-0018', 'ENO-0026', 'ENO-0014', 'PGM-0015', 'PGM-0027', 'PGM-0009', 'SOL-0036', 'SOL-0053']
def s(x):
    if isinstance(x, (list, tuple)): return '; '.join(s(i) for i in x if s(i))
    if isinstance(x, dict): return '; '.join(f'{k}: {s(v)}' for k, v in x.items() if s(v))
    return re.sub(r'\s+', ' ', str(x if x is not None else '')).strip()
def lst(x):
    if x is None or x == '': return []
    if isinstance(x, str): return [s(x)]
    return [s(i) for i in x if s(i)]
SELF = re.compile(r'suicid|self[- ]harm|kill (?:your|one)self|end (?:your|one\'s) (?:own )?life', re.I)
INJURE = re.compile(r'\bto poison\b|\bpoison(?:ing)? (?:a|an|the|him|her|them|someone|food|drink|his|their)\b|\bto kill\b|cause (?:the )?(?:death|illness|sickness|disease|madness|blindness|miscarriage)\b|make (?:him|her|them|someone|a person|the target|an enemy) (?:ill|sick|mad|blind|die)\b|\bsicken\b|\bdrug (?:him|her|them|someone|a person|the target)\b|strike .{0,20}\b(?:dead|blind|ill)\b', re.I)
WHO = [(re.compile(r'^Omnipotence (\d+): (.*?) \(([^)]*)\)\s*$'), lambda m: ('Collective ' + m.group(1) + ': ' + m.group(3), int(m.group(1)))),
       (re.compile(r'^Genius (\d+): ([^,]+),'), lambda m: (m.group(2).strip(), int(m.group(1)))),
       (re.compile(r'^Mansion (\d+): (.*?) pathworking$'), lambda m: (m.group(2).strip() + ', angel of Moon mansion ' + m.group(1), int(m.group(1)))),
       (re.compile(r'^Master Ritual: (.+)$'), lambda m: (m.group(1).strip(), 0)),
       (re.compile(r'^Pathworking of (.+?) \(angel (\d+) of the 72\)$'), lambda m: (m.group(1).strip(), int(m.group(2)))),
       (re.compile(r'^Ritual (\d+) . (.+)$'), lambda m: ('', int(m.group(1))))]
mk = json.load(open(makes_path))['makes']; by_book = {}
for m in mk: by_book.setdefault(m['book'], []).append(m)
def make_for(book, who, title):
    """The book's own figure for this rite: a figure row of the same book whose name carries the rite's own name (the spirit's, or the title's)."""
    keys = [k for k in [re.sub(r', angel of.*| \(.*', '', who).split(': ')[-1].strip(), title.split(': ')[-1].strip()] if len(k) >= 4]
    for k in keys:
        hit = [m for m in by_book.get(book, []) if m.get('pic') and re.search(r'(?<![A-Za-z])' + re.escape(k) + r'(?![A-Za-z])', m['thing'], re.I)]
        if len(hit) == 1: return hit[0]['id']
        hit2 = [m for m in hit if re.search(r'sigil|seal|talisman', m['thing'], re.I)]
        if len(hit2) == 1: return hit2[0]['id']
    return ''
books, rows, left_out, named_only, methods = [], [], 0, 0, {}
for b in BOOKS:
    p = f'{rec}/ARCHIVE-BOOK-{b}.json'
    if not os.path.exists(p): print('not mined yet, left out:', b); continue
    d = json.load(open(p))
    if not str(d.get('status', '')).startswith('complete'): print('not complete, left out:', b, d.get('status')); continue
    n0 = len(rows)
    angels = (d.get('angels') or []) if b == 'THE-0021' else []
    if angels:   # one row for each angel of a degree; the method is the book's one rite, the same for all (its own row follows below)
        meth = (d.get('rituals') or [{}])[0]; pdf = os.path.join(lib, Q['ARCHIVE-BOOK-' + b]['path']); os.makedirs(f'{pack}/art_hi', exist_ok=True)
        assert [a['number'] for a in angels] == list(range(1, 361)) and angels[0]['name'] == 'Biel' and (angels[0]['sign'], angels[0]['degree']) == ('Aries', 1)   # the book's worked call, pp. 38, 42
        methods[b] = {'when': s(meth.get('timing')), 'need': s(meth.get('materials')), 'prep': s(meth.get('preparation')), 'steps': lst(meth.get('steps')), 'words': lst(meth.get('words')), 'spoken': s(meth.get('spoken'))}
        for a in angels:
            sp = a.get('sigil_page'); pic = ''; pic2 = ''
            if sp and os.path.exists(pdf):
                pic = f'art_hi/make_{b.replace("-", "_")}_p{int(sp)}.webp'; dst = f'{pack}/{pic}'
                if not os.path.exists(dst):
                    tmp = dst[:-5]; r = subprocess.run(['pdftoppm', '-f', str(sp), '-l', str(sp), '-scale-to', '1300', '-jpeg', '-jpegopt', 'quality=90', '-singlefile', pdf, tmp], capture_output=True)
                    if r.returncode == 0 and os.path.exists(tmp + '.jpg'):
                        from PIL import Image
                        Image.open(tmp + '.jpg').convert('RGB').save(dst, 'WEBP', quality=78, method=4); os.remove(tmp + '.jpg')
                    else: pic = ''
            if a.get('correction') and pic and os.path.exists(f'{pack}/art_hi/make_{b.replace("-", "_")}_p{int(sp)}c.webp'):   # a misprinted sigil put right from the book's own printing (tools/repairs/fix_the0021_sigils.py); the print is kept
                pic2 = pic; pic = f'art_hi/make_{b.replace("-", "_")}_p{int(sp)}c.webp'
            alt = f'art_hi/make_{b.replace("-", "_")}_p{int(sp)}alt.webp' if a.get('figure_note') and sp and os.path.exists(f'{pack}/art_hi/make_{b.replace("-", "_")}_p{int(sp)}alt.webp') else ''
            caut = '; '.join(x for x in [s(a.get('cautions')), s(a.get('sigil_warning')), s(a.get('extra_instruction'))] if x)
            img = s(a.get('image_restated'))
            rows.append({'id': f'{b}#a{a["number"]}', 'b': b, 't': f'{a["name"]}, angel of {a["sign"]} {a["degree"]}', 'who': a['name'], 'n': a['number'],
                         'p': [x.strip() for x in re.split(r';\s*(?![^()]*\))', s(a.get('powers'))) if x.strip()], 'cat': 'invoking', 'pg': f'{a["page"]}-{sp}' if sp else s(a.get('page')),
                         'when': '', 'need': '', 'prep': '', 'steps': [], 'm': b,
                         'words': [f'{a["name"]}: {s(a.get("pronunciation"))}' + (f'   {s(a.get("hebrew_on_sigil"))}' if s(a.get('hebrew_check')).startswith(('read', 'corrected')) and s(a.get('hebrew_on_sigil')) else '')],
                         'spoken': '', 'why': '', 'caut': caut, 'flag': s(a.get('ethics_flag')), 'held': s(a.get('image_note')), 'sub': '', 'close': '', 'named': False, 'make': '', 'pic': pic, 'pic2': pic2, 'fix': s(a.get('correction')), 'alt': alt, 'altn': s(a.get('figure_note')),
                         'note': ('The image the book gives for this degree, restated: ' + img) if img else ''})
    for i, r in enumerate(d.get('rituals') or []):
        if not isinstance(r, dict): continue
        title = s(r.get('name')); purpose = s(r.get('purpose') or r.get('objective')); steps = lst(r.get('steps')); cat = s(r.get('category'))
        if not title or SELF.search(title + ' ' + purpose + ' ' + ' '.join(steps)): left_out += 1; continue
        who, num = '', 0
        for rx, f in WHO:
            m = rx.match(title)
            if m: who, num = f(m); break
        powers = [x.strip() for x in re.split(r';\s*(?![^()]*\))', re.sub(r'^(?:Invoke the angel of mansion \d+ for:|contact \S+ through Raziel and make a request within this angel\'s powers:)\s*', '', purpose)) if x.strip()]
        flag = s(r.get('ethics_flag')); hz = s(r.get('hazard'))
        if not flag and harm_rules.is_harmful(purpose, ' '.join(steps), cat): flag = 'marked by the app\'s one harm rule: the aim is to harm, bind or compel a person'
        injure = bool(INJURE.search(title + ' ' + purpose)) or bool(hz and INJURE.search(hz))
        if injure: named_only += 1
        rows.append({'id': f'{b}#{i}', 'b': b, 't': title, 'who': who, 'n': num, 'p': powers, 'cat': cat, 'pg': s(r.get('pages') or r.get('page')), 'when': s(r.get('timing')), 'need': s(r.get('materials')),
                     'prep': '' if injure else s(r.get('preparation')), 'steps': [] if injure else steps, 'words': lst(r.get('words')), 'spoken': '' if injure else s(r.get('spoken')), 'why': s(r.get('why')),
                     'caut': '; '.join(x for x in [s(r.get('cautions')), ('hazard: ' + hz) if hz else ''] if x), 'flag': flag, 'held': s(r.get('withheld')), 'sub': s(r.get('substitute')), 'close': s(r.get('closing')),
                     'named': injure, 'make': make_for(b, who, title)})
    books.append({'id': b, 'title': s(d.get('title')), 'author': s(d.get('author')), 'n': len(rows) - n0, 'pd': bool(d.get('public_domain'))})
# The triad rule: three of the nine Angels, sorted by the book's list order; the Collective's number is the triad's place among the 84 in dictionary order.
col = sorted([r for r in rows if r['b'] == 'THE-0027' and r['who'].startswith('Collective ')], key=lambda r: r['n']); triad = None
if col:
    assert [r['n'] for r in col] == list(range(1, 85)), [r['n'] for r in col][:10]
    tri = [[x.strip() for x in r['who'].split(': ', 1)[1].split(',')] for r in col]; assert all(len(t) == 3 for t in tri)
    order = tri[0] + [t[2] for t in tri[1:7]]; assert len(set(order)) == 9, order
    for n, combo in enumerate(itertools.combinations(order, 3), 1): assert list(combo) == tri[n - 1], (n, combo, tri[n - 1])   # all 84 as printed
    assert tri[0] == ['Elubatel', 'Ebuhuel', 'Atuesuel']   # the book's own example: these three are Collective 1 (pp. 59, 72)
    triad = {'book': 'THE-0027', 'page': '19-20, 72', 'angels': order, 'ids': [r['id'] for r in col]}
# The 360 heads of the Earth Zone (Talerman's four volumes, UNC-0004 to 0007; owner, 24 Dec 2026: "Yes read them"). One row for each head, from each
# volume's own entry: what it teaches, its colour, candles, the things for the triangle, the offering, the names for the circle, and its seal page.
# The conjurations are located by page, not copied. Bardon's Practice of Magical Evocation itself is not used. Two readers wrote two shapes of record.
SIGNS = ['Aries', 'Taurus', 'Gemini', 'Cancer', 'Leo', 'Virgo', 'Libra', 'Scorpio', 'Sagittarius', 'Capricorn', 'Aquarius', 'Pisces']
TOXIC_H = re.compile(r'\b(mandrake|peyote|aconite|monkshood|henbane|belladonna|datura|hemlock|foxglove|lead|mercury|cinnabar|arsenic|blood)\b', re.I)
heads = {}
for b in ['UNC-0004', 'UNC-0005', 'UNC-0006', 'UNC-0007']:
    p = f'{rec}/ARCHIVE-BOOK-{b}.json'
    if not os.path.exists(p): print('not mined yet, left out:', b); continue
    d = json.load(open(p)); hs = d.get('spirits') or d.get('heads') or []; n0 = len(rows); nfa = json.dumps(d.get('not_for_apps') or [], ensure_ascii=False)
    meth = (d.get('rituals') or [{}])[0]; pdf = os.path.join(lib, Q['ARCHIVE-BOOK-' + b]['path']); os.makedirs(f'{pack}/art_hi', exist_ok=True)
    methods[b] = {'when': s(meth.get('timing')), 'need': '; '.join(lst(meth.get('materials'))), 'prep': s(meth.get('preparation')), 'steps': lst(meth.get('steps')), 'words': [], 'spoken': ''}
    rf = {}
    for r in d.get('rituals') or []:
        m = re.search(r'\(head (\d+)\)', s(r.get('name'))) if isinstance(r, dict) else None
        if m and s(r.get('ethics_flag')): rf[int(m.group(1))] = s(r.get('ethics_flag'))
    for h in hs:
        n = int(h['number']); name = s(h.get('name') or h.get('name_as_printed')); sign = s(h['sign']); dg = int(h['degree'])
        assert n == 30 * SIGNS.index(sign) + dg, (b, n, sign, dg)   # the book's rule: one head to a degree, thirty to a sign (vol. 1 p. 14)
        seal = h.get('seal') or h.get('sigil') or {}; sp = seal.get('page') if isinstance(seal, dict) else None
        if isinstance(seal, dict) and seal.get('printed') is False: sp = None
        pic = ''
        if sp and os.path.exists(pdf):
            pic = f'art_hi/make_{b.replace("-", "_")}_p{int(sp)}.webp'; dst = f'{pack}/{pic}'
            if not os.path.exists(dst):
                tmp = dst[:-5]; r = subprocess.run(['pdftoppm', '-f', str(sp), '-l', str(sp), '-scale-to', '1300', '-jpeg', '-jpegopt', 'quality=90', '-singlefile', pdf, tmp], capture_output=True)
                if r.returncode == 0 and os.path.exists(tmp + '.jpg'):
                    from PIL import Image
                    Image.open(tmp + '.jpg').convert('RGB').save(dst, 'WEBP', quality=78, method=4); os.remove(tmp + '.jpg')
                else: pic = ''
        tri = h.get('triangle'); tri = [s(v) for v in tri.values()] if isinstance(tri, dict) else lst(tri); tri = [t.strip().rstrip(';.').strip() for t in tri]
        names = lst(h.get('divine_names') or h.get('divine_and_angelic_names'))
        need = [x for x in ['Colour of the space: ' + s(h.get('colour') or h.get('space_colour')) if s(h.get('colour') or h.get('space_colour')) else '', 'Candles: ' + s(h.get('candles') or h.get('candles_as_printed')) if s(h.get('candles') or h.get('candles_as_printed')) else '',
                            'Offering: ' + s(h.get('offering')) if s(h.get('offering')) else ''] + ['In the triangle: ' + t for t in tri if t] if x]
        conj = h.get('conjuration'); cpage = s(conj.get('page')) if isinstance(conj, dict) else ''
        caut = s(h.get('cautions')); allt = ' '.join(tri) + ' ' + s(h.get('offering'))
        tox = sorted({m.group(1).lower() for m in TOXIC_H.finditer(allt)})
        if tox: caut = (caut + ' ' if caut else '') + 'The list for the triangle names ' + ', '.join(tox) + ': for display only, never to be eaten, drunk, burned or handled bare; use a picture or a safe stand-in.'
        flag = s(h.get('ethics_flag')) or rf.get(n, '')
        teach = [x.strip() for x in re.split(r';\s*(?![^()]*\))', s(h.get('teaches'))) if x.strip()]
        note = ' '.join(x for x in ['Faculty: ' + s(h.get('faculty')) + '.' if s(h.get('faculty')) else '', 'How the book says to approach it: ' + s(h.get('how_to_work') or h.get('how_to_call')) if s(h.get('how_to_work') or h.get('how_to_call')) else '',
                                    'Things to do with it: ' + s(h.get('activities') or h.get('further_activities')) if s(h.get('activities') or h.get('further_activities')) else '',
                                    'Its image: ' + s(h.get('magical_image')) + '.' if s(h.get('magical_image')) else '', 'Kin: ' + s(h.get('similar') or h.get('similar_spirits')) if s(h.get('similar') or h.get('similar_spirits')) else '',
                                    f'Its conjuration is on p. {cpage} of the volume.' if cpage else 'Its conjuration is in its entry in the volume.'] if x)
        NOT = re.compile(r'suicid|self-harm|self harm', re.I)   # never offered (rulings): such clauses are left out of every field of the app; they stay in the record's not_for_apps
        teach = [x for x in teach if not NOT.search(x)]; note = ' '.join(x for x in re.split(r'(?<=[.;])\s+', note) if not NOT.search(x)); caut = ' '.join(x for x in re.split(r'(?<=[.;])\s+', caut) if not NOT.search(x))
        if NOT.search(s(h.get('faculty'))): h = dict(h, faculty='')
        rows.append({'id': f'{b}#h{n}', 'b': b, 't': f'{name}, head of {sign} {dg}', 'who': name, 'n': n, 'p': ([s(h.get('faculty'))] if s(h.get('faculty')) else []) + teach, 'cat': 'evocation', 'pg': s(h.get('pages') if not isinstance(h.get('pages'), list) else f'{h["pages"][0]}-{h["pages"][-1]}') or s(h.get('page')),
                     'when': '', 'need': '; '.join(need), 'prep': '', 'steps': [], 'm': b, 'words': (['Names for the circle: ' + ', '.join(names)] if names else []), 'spoken': '', 'why': '', 'caut': caut, 'flag': flag, 'held': '', 'sub': '', 'close': '',
                     'named': False, 'make': '', 'pic': pic, 'pic2': '', 'fix': '', 'alt': '', 'altn': '', 'note': note})
        heads[n] = f'{b}#h{n}'
    books.append({'id': b, 'title': s(d.get('title')), 'author': s(d.get('author')), 'n': len(rows) - n0, 'pd': bool(d.get('public_domain'))})
headtab = {'book': 'UNC-0004', 'page': 'vol. 1 p. 14', 'signs': SIGNS, 'ids': [heads[i] for i in range(1, 361)]} if len(heads) == 360 else None
if headtab: assert rows[[r['id'] for r in rows].index(heads[79])]['who'].startswith('Debam')   # the book's own example: 19 Gemini is Debam (vol. 1 p. 14)
print('heads of the Earth Zone:', len(heads))
deg = [r['id'] for r in rows if r['b'] == 'THE-0021' and '#a' in r['id']]
degrees = {'book': 'THE-0021', 'page': '27-28, 42', 'signs': ['Aries', 'Taurus', 'Gemini', 'Cancer', 'Leo', 'Virgo', 'Libra', 'Scorpio', 'Sagittarius', 'Capricorn', 'Aquarius', 'Pisces'], 'ids': deg} if len(deg) == 360 else None
# Owner, 24 Dec 2026: "See where it says stare at the activation sigil, but you didnt put the activation sigil in the app?" Wherever a step, a list of
# things to have ready or a preparation points to a figure of the book by its page (a sigil, seal, pentacle, square, circle, image...), that page of his
# own copy goes into the figures pack and the rite shows it where it is called for. A page reference that names no figure is left as a reference.
FIGW = re.compile(r'\b(sigils?|seals?|pentacles?|talismans?|figures?|diagrams?|squares?|images?|circles?|drawings?|illustrat\w+|amulets?|characters?|symbols?|pictures?|glyphs?|kameas?|lamens?|triangles?|plates?)\b', re.I)
FIGR = re.compile(r'([^.;:]{0,90})\(?\bpdf\s*(?:pp?\.?\s*)?(\d+)(?:\s*[-–]\s*(\d+))?\)?')
def figs_of(b, o):
    pdf = os.path.join(lib, Q['ARCHIVE-BOOK-' + b]['path']) if 'ARCHIVE-BOOK-' + b in Q else ''; got = []; seen = set()
    for t in [o.get('need', ''), o.get('prep', '')] + list(o.get('steps', [])) + list(o.get('words', [])):
        for x in FIGR.finditer(t or ''):
            if not FIGW.search(x.group(1)) or re.search(r'\bno\b[^.]{0,40}$|not needed|is needed \($', x.group(1)): continue
            for pg in range(int(x.group(2)), min(int(x.group(3) or x.group(2)), int(x.group(2)) + 2) + 1):
                if pg in seen or len(got) >= 6 or not os.path.exists(pdf): continue
                pic = f'art_hi/make_{b.replace("-", "_")}_p{pg}.webp'; dst = f'{pack}/{pic}'
                if not os.path.exists(dst):
                    tmp = dst[:-5]; r = subprocess.run(['pdftoppm', '-f', str(pg), '-l', str(pg), '-scale-to', '1300', '-jpeg', '-jpegopt', 'quality=90', '-singlefile', pdf, tmp], capture_output=True)
                    if r.returncode != 0 or not os.path.exists(tmp + '.jpg'): continue
                    from PIL import Image
                    Image.open(tmp + '.jpg').convert('RGB').save(dst, 'WEBP', quality=78, method=4); os.remove(tmp + '.jpg')
                cap = re.sub(r'\s+', ' ', x.group(1)).strip(' (,'); cap = cap[0].upper() + cap[1:] if cap else 'The figure'
                seen.add(pg); got.append([pg, pic, cap])
    return got
nfig = 0
for k, m in methods.items(): m['figs'] = figs_of(k, m); nfig += len(m['figs'])
for r in rows:
    if r.get('named'): continue
    f = figs_of(r['b'], r)
    if f: r['figs'] = [x for x in f if x[1] != r.get('pic')]; nfig += len(r['figs'])
print('figures a rite points to, now shown with it:', nfig)
files = sorted(glob.glob(f'{pack}/art_hi/make_*.webp')); total = sum(os.path.getsize(f) for f in files); zp = os.path.abspath(f'{pack}/../Hyparxis-pack-book-figures-1.zip')
with zipfile.ZipFile(zp, 'w', zipfile.ZIP_STORED) as z:   # the same pack gen_makes.py writes, now with the angels' sigil pages
    z.writestr('pack.json', json.dumps({'id': 'book-figures', 'title': 'The books\' own figures', 'version': datetime.date.today().isoformat(), 'about': f'{len(files)} pages from your own copies: the drawing each book gives for the things it tells you to make, and the sigil of each angel. For your own use.', 'files': len(files), 'bytes': total}))
    for f in files: z.write(f, 'art_hi/' + os.path.basename(f))
print('figures pack', len(files), 'pages', total // 1048576, 'MB')
json.dump({'books': books, 'rows': rows, 'triad': triad, 'degrees': degrees, 'heads': headtab, 'methods': methods}, open(out, 'w'), ensure_ascii=False, separators=(',', ':'))
print('books', [(b['id'], b['n']) for b in books]); print('rows', len(rows), 'degree angels', len(deg), 'flagged', sum(1 for r in rows if r['flag']), 'named only', named_only, 'left out', left_out, 'with figure', sum(1 for r in rows if r['make']), 'triad', bool(triad), os.path.getsize(out) // 1024, 'KB')
