"""What to know about each picture: core/build-assets/art_about.json, key -> {t title, k kind, s [[heading, [[label, value, source], ...]], ...]}.
Every row is copied from the app's own database or data files (with its source); nothing is written from memory. A key with no facts gets only
what the picture shows and where it comes from.  usage: python3 -I tools/gen_art_about.py <painted dir>"""
import json, re, sqlite3, sys
P = sys.argv[1]; B = 'core/build-assets/'; A = 'ui/src/main/assets/art/'
db = sqlite3.connect(B + 'core.sqlite'); q = lambda s, *a: db.execute(s, a).fetchall()
pics = json.load(open(A + 'painted2.json'))['pictures']; man = json.load(open(A + 'manifest.json'))
prom = {}
for f in ('prompts_batch2.json', 'prompts_batch3.json'):
    d = json.load(open(f'{P}/{f}')); prom.update({e['key']: e for e in (d if isinstance(d, list) else d.values())})
HARM = re.compile(r'harm|discord|destroy|depopulat|enmity|hatred|sickness|curse|bind(?!u)|separat|flee|captiv|siege', re.I)
clean = lambda s: re.sub(r'\s+', ' ', str(s or '')).strip()
cut = lambda s, n=420: s if len(s) <= n else s[:n].rsplit(' ', 1)[0] + ' …'
out = {}

def split_flag(rows):
    ok, bad = [], []
    for r in rows: (bad if ('harmful' in r[0].lower() or '(harmful' in r[1].lower()) else ok).append(r)
    return ok, bad
def dossier(ent, per=10, skip=(), only=None):
    secs, cur = [], {}
    for sec, lab, val, src, kind in q("select section,label,value,source,kind from dossier where entity_id=? order by ord", ent):
        if kind != 'text' or any(x in sec for x in skip) or (only and not any(x in sec for x in only)): continue
        if not clean(val) or lab == 'Glyph': continue
        cur.setdefault(sec, []).append([clean(lab), cut(clean(val)), clean(src)])
    for s, r in cur.items():
        if len(r) > per: r = r[:per] + [['More', f'{len(r) - per} further entries on this subject\'s own page in the Grimoire', '']]
        secs.append([s, r])
    return secs
def attrs(ent):
    r = [[clean(k), cut(clean(v)), 'Golden Dawn and traditional tables in the app'] for k, v in q('select key,value from attr where entity_id=?', ent) if '_' not in k and clean(v)]
    return [['Correspondences', r[:16]]] if r else []
def star(name):
    s = []
    try: beh = json.load(open(B + 'behenian.json'))['stars']
    except Exception: beh = []
    AL = {'alphecca': ['alphecca', 'elpheia'], 'alkaid': ['alkaid', 'benetnash'], 'deneb algedi': ['deneb algedi'], 'algorab': ['algorab', 'gienah'], 'pleiades': ['pleiades', 'alcyone'], 'vega': ['vega', 'wega']}
    names = AL.get(name, [name])
    for b in beh:
        if any(n in b.get('star', '').lower() for n in names):
            r = [['Name in Agrippa', b.get('agrippa_name', ''), 'Agrippa'], ['Place now', b.get('pos2021', ''), 'epoch 2021'], ['Place in Agrippa', b.get('agrippa_pos', ''), 'Agrippa'], ['Nature', b.get('agrippa_nature', ''), 'Agrippa'],
                 ['Stones', b.get('stones', ''), 'Agrippa'], ['Plants', b.get('plants', ''), 'Agrippa']] + [[k, cut(clean(v)), 'Jackson'] for k, v in (b.get('jackson') or {}).items()]
            s.append(['The star and its talisman', [x for x in r if x[1]]]); break
    for n in names:
        f = q('select id,name,other_names,constellation,magnitude,nature,influence,page,book_title from fixed_star where lower(name) like ?', n + '%')
        if f:
            i, nm, ot, con, mag, nat, inf, pg, bk = f[0]; src = f'{bk}, {pg}'
            s.append(['In astrology', [x for x in [['Constellation', con or '', src], ['Magnitude', mag or '', src], ['Other names', clean(ot), src], ['Nature', nat or '', src], ['Influence as printed', clean(inf), src]] if x[1]]])
            pr = [[f'With {p}', clean(t), f'{bk}, {g}'] for p, t, g in q('select point,text,page from fixed_star_planet where star_id=?', i)]
            if pr: s.append(['With the planets (traditional readings, as printed)', pr])
            break
    return s
def angel(name):
    r = q('select name,variants,choir,governs,planet,sign,day,element,direction,heaven,sephirah,purpose,source,page from angel where name=? order by length(coalesce(governs,"")) desc', name)
    if not r: return []
    lab = ['Name and variants', 'Choir', 'Governs', 'Planet', 'Sign', 'Day', 'Element', 'Direction', 'Heaven', 'Sephirah', 'Purpose']
    x = r[0]; src = f'{clean(x[12])}, p. {clean(x[13])}'.strip(', p. ')
    return [['The angel', [[l, cut(clean(v), 700), src] for l, v in zip(lab, x[1:12]) if clean(v) and clean(v) != '[]']]]
def neter(names):
    for n in names:
        r = q('select name,family,principle,function,role,epithets,correspondences,dekans,page from kemet_deity where lower(name)=lower(?)', n)
        if not r: continue
        nm, fam, pr, fn, role, ep, co, dk, pg = r[0]; src = 'Clark, The Sacred Magic of Ancient Egypt'
        rows = [[l, clean(v), f'{src}, p. {pg}'] for l, v in (('Name', nm), ('Family', fam), ('Principle', pr), ('Function', fn)) if clean(v)]
        def js(x):
            try: return json.loads(x or '[]')
            except Exception: return []
        rows += [['Epithet', clean(e['text']), f"{src}, p. {e.get('page', '')}"] for e in js(ep)]
        cr = [[clean(e['text']).split(':', 1)[0] if ':' in e['text'] else '', clean(e['text']).split(':', 1)[-1].strip(), f"{src}, p. {e.get('page', '')}"] for e in js(co) if not re.search(r': (family|principle|function)', e['text']) and 'Table 1 ' not in e['text']]
        return [['The Neter', rows]] + ([['Correspondences and offices', cr[:18]]] if cr else [])
    return []
SIGNS = ['aries', 'taurus', 'gemini', 'cancer', 'leo', 'virgo', 'libra', 'scorpio', 'sagittarius', 'capricorn', 'aquarius', 'pisces']
SEPH = ['KETHER', 'CHOKMAH', 'BINAH', 'CHESED', 'GEBURAH', 'TIPHARETH', 'NETZACH', 'HOD', 'YESOD', 'MALKUTH']
def facts(key, p):
    st = p.get('set', '')
    if st == 'decans':
        sg, n = p['sign'].lower(), p['n']; s = []
        r = [[f'{a}' + (f' · {nm}' if nm else ''), clean(img), src] for a, nm, img, src in q("select stream,name,image,source from as_decan where lower(sign)=? and decan_no=? and image<>'' order by ord", sg, n)]
        if r: s.append(['How each tradition pictures this face', r])
        r = [[a, clean(x), src.split(';')[0]] for a, x, src in q("select stream,ruler,source from as_decan where lower(sign)=? and decan_no=? and ruler<>'' order by ord", sg, n)]
        if r: s.append(['Who rules it', r])
        return s + dossier(f"ENT-DEC-{sg.upper()}-{'I' * n}", 14, skip=('Sign', 'Planet', 'Paired', 'Prayers'))
    if st == 'mansions':
        s, bad = [], []; by = {}
        for so, k, v, pg in q('select source,key,value,page from mansion where n=? order by rowid', p['n']): by.setdefault(so, []).append([clean(k), clean(v), f'{so}, p. {pg}' if pg else so])
        for so, r in by.items():
            ok, b = split_flag(r); bad += b
            if ok: s.append([f'Mansion {p["n"]} in {so}', ok])
        if bad: s.append(['Flagged: harmful uses, given so you know them', bad])
        return s
    if st == 'planet_images' or key.startswith(('planet_', 'painted_', 'great_')):
        pl = (p.get('planet') or key.split('_')[1]).upper(); e = f'ENT-PLA-{pl}'
        return attrs(e) + dossier(e, 12, skip=('Images', 'Magic square', 'Prayers')) if q('select 1 from entity where id=?', e) else []
    if st == 'sephiroth':
        n = p['n']; by = {}
        for so, k, v, pg in q('select source,key,value,page from tree_note where node=?', n): by.setdefault(so, []).append([clean(k), cut(clean(v)), f'{so}, p. {pg}'])
        return [[f'In {so}', r[:14]] for so, r in by.items()] + attrs('ENT-SEP-' + SEPH[n - 1]) + dossier('ENT-SEP-' + SEPH[n - 1], 16)
    if st == 'neteru': return neter([p.get('name', ''), key[6:]])
    if st == 'orphic':
        r = q('select title,purpose,fum_dunn,fum_taylor,planet,planet_page,taylor_title,taylor_text,pages from hymn where num=?', p['n'])
        if not r: return []
        t, pu, fd, ft, pl, pp, tt, tx, pg = r[0]
        return [['The hymn', [x for x in [['Hymn', f'{p["n"]}. {t}', f'p. {pg}'], ['For', clean(pu), 'Dunn'], ['Incense', clean(fd), 'Dunn'], ['Incense as Taylor prints it', clean(ft), 'Taylor'], ['Planet', clean(pl), f'p. {pp}' if pp else '']] if x[1]]],
                ['The words (Thomas Taylor, public domain)', [['', tx.strip(), 'Taylor']]]] if tx else []
    if st == 'behenian': return star(key[5:].replace('_', ' '))
    if st == 'archangels':
        n = key.split('_')[1].capitalize(); e = f'ENT-ANG-{n.upper()}'
        return angel(n) + dossier(e, 14)
    if st == 'hekate_month':
        h = json.load(open(B + 'hekate_epithets.json')); n = key.split('_')[1].upper()
        return [['The epithet', [['Night of the Moon', str(e['night']), h['source']], ['Name', e['name'].title(), h['source']], ['Meaning', e['meaning'], h['source']]]] for e in h['epithets'] if e['name'].replace(' ', '')[:9] == n[:9]]
    if st == 'mesopotamian':
        n = key[5:]; alt = {'inana': ['Inana', 'Ištar'], 'utu': ['Utu', 'Šamaš'], 'nergal': ['Nergal'], 'nabu': ['Nabû', 'Nabu'], 'imdugud': ['Imdugud', 'Anzû']}.get(n, [n.capitalize()]); rows = []
        for tt, pg, cols, rj in q("select title,page,cols,rows from book_table where archive_id='ARCHIVE-BOOK-REF-0012' order by seq"):
            try: cs, rs = json.loads(cols), json.loads(rj)
            except Exception: continue
            for r in rs:
                c = [clean(x) for x in (r.values() if isinstance(r, dict) else r)]
                if c and any(re.search(r'(?<!\w)' + re.escape(a) + r'(?!\w)', c[0]) for a in alt):
                    rows.append([clean(tt), cut('; '.join(f'{h}: {v}' for h, v in zip(cs, c) if v and v != '-'), 600), f'Black and Green, Gods, Demons and Symbols of Ancient Mesopotamia, p. {pg}'])
        return [['In Black and Green', rows[:14]]] if rows else []
    return []

kinds = {'decans': 'Decan image', 'mansions': 'Lunar mansion image', 'planet_images': 'Planetary image', 'sephiroth': 'Image of a Sephirah', 'neteru': 'Neter', 'orphic': 'Orphic shrine', 'tiles': 'Tool picture',
         'practice_headers': 'Practice picture', 'extras': 'Plate', 'behenian': 'Behenian star talisman image', 'archangels': 'Archangel', 'hekate_month': 'Hekate', 'mesopotamian': 'God of Mesopotamia', 'great': 'Great plate'}
import os
wk = open('suite/src/main/kotlin/net/magnum/suite/Workshop.kt').read(); tools = {a: (b, c) for a, b, c in re.findall(r'Tool\("([^"]+)",\s*"([^"]+)",\s*"((?:[^"\\]|\\.)*)"', wk)}
for k, p in pics.items():
    e = prom.get(k, {}); s = []
    w = re.sub(r'^(paraphrase[^:]*|as recorded[^:]*):\s*', '', clean(e.get('source_words')))
    see = [['Shown', p['caption'], '']] + ([['Painted from these words', w, clean(p.get('source_work')) + (', ' + clean(p.get('source_page')) if p.get('source_page') else '')]] if w and p['set'] not in ('tiles', 'practice_headers') else [])
    if p['set'] == 'tiles' and k[5:] in tools: see += [['Opens', tools[k[5:]][0], ''], ['What it does', tools[k[5:]][1], '']]
    if clean(e.get('note')) and p['set'] not in ('tiles', 'practice_headers'): see.append(['Note', clean(e['note']), ''])
    s.append(['What you are looking at', see]); s += facts(k, p)
    out[k] = {'t': p.get('name') or p['caption'].rstrip('.'), 'k': kinds.get(p['set'], ''), 's': s}
for k, p in man['pieces'].items():
    c = p['category']; s = []; t = p['title']
    if c == 'zodiac': n = k[7:].upper(); s = attrs('ENT-ZOD-' + n) + dossier('ENT-ZOD-' + n, 18)
    elif c == 'deities': s = neter(man['deity_names'].get(k, []))
    elif c == 'scarabs':
        r = [[clean(l), cut(clean(d.split('\n')[0]), 500), clean(t0)] for l, t0, d in q("select label,tradition,description from as_motif where lower(label) like '%scarab%'")]
        s = [['The scarab in the sources', r]] if r else []
    else: continue
    if s: out[k] = {'t': t, 'k': man['piece_categories'].get(c, ''), 's': s}
for k in ('Saturn', 'Jupiter', 'Mars', 'Sun', 'Venus', 'Mercury', 'Moon'):
    f = facts('painted_' + k.lower(), {}); out['painted_' + k.lower()] = {'t': k, 'k': 'Planet', 's': f}; out['plate_planet_' + k.lower()] = {'t': k + ' plate', 'k': 'Planetary plate', 's': f}
json.dump(out, open(B + 'art_about.json', 'w'), ensure_ascii=False, separators=(',', ':'))
from collections import Counter
thin = Counter(pics[k]['set'] for k in pics if len(out[k]['s']) < 2); print('pictures', len(out), 'KB', os.path.getsize(B + 'art_about.json') // 1000, 'without extra facts', dict(thin), [k for k in pics if len(out[k]['s']) < 2 and pics[k]['set'] not in ('tiles', 'practice_headers', 'extras')])
