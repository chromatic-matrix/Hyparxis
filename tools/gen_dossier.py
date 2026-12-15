"""Entity dossiers for Arcana's Grimoire lists (owner request 29 Nov: every listing shows its images and all its
correspondences, prayers and hymns). Adds to core.sqlite (idempotent):
  dossier(entity_id, ord, section, label, value, source, kind)   kind: text | image | ritual | hymn
  hept_day(planet, day, angels, air_king, ministers, wind, perfume, perfume_latin, latin, english, source)
and writes the Heptameron days for Magus (assets/heptameron.json).
Nothing is invented: rows are joined from tables already in the DB (Skinner, Liber 777, Agrippa seals, Arbatel
sigils, Goetia seals, Picatrix decans and mansions, Orphic hymns, mined prayers) plus the Heptameron day texts
(archive/mining/sources/heptameron_days.json: Latin 1559 + Turner English, both public domain).
Usage: gen_dossier.py core.sqlite heptameron_days.json magus_assets_dir"""
import re, sqlite3, json, re, sys, os

db = sqlite3.connect(sys.argv[1]); hept = json.load(open(sys.argv[2])); magus = sys.argv[3]
x = db.execute
x('DROP TABLE IF EXISTS dossier'); x('DROP TABLE IF EXISTS hept_day')
x('CREATE TABLE dossier(entity_id TEXT, ord INT, section TEXT, label TEXT, value TEXT, source TEXT, kind TEXT)')
x('CREATE INDEX i_dossier ON dossier(entity_id)')
x('CREATE TABLE hept_day(planet TEXT PRIMARY KEY, day TEXT, angels TEXT, air_king TEXT, ministers TEXT, wind TEXT, perfume TEXT, perfume_latin TEXT, latin TEXT, english TEXT, source TEXT)')
HSRC = ("Heptameron (attrib. Peter de Abano): Latin of the 1559 Marburg edition and Robert Turner's English (1655/1665), "
        "as transcribed by J. H. Peterson (esotericarchives.com); his bracketed corrections applied. Public-domain texts.")
for d in hept:
    x('INSERT INTO hept_day VALUES (?,?,?,?,?,?,?,?,?,?,?)', (d['planet'], d['day'], d['angels'], d['air_king'], d['ministers'], d['wind'], d['perfume'], d['perfume_latin'], d['latin'], d['english'], HSRC))
os.makedirs(magus, exist_ok=True)
for out in (magus, os.path.dirname(sys.argv[1])): json.dump({'source': HSRC, 'days': hept}, open(os.path.join(out, 'heptameron.json'), 'w'), ensure_ascii=False)

PL = ['Saturn', 'Jupiter', 'Mars', 'Sun', 'Venus', 'Mercury', 'Moon']
PATH = {'Saturn': 32, 'Jupiter': 21, 'Mars': 27, 'Sun': 30, 'Venus': 14, 'Mercury': 12, 'Moon': 13}
SEPN = {'Kether': 1, 'Chokmah': 2, 'Binah': 3, 'Chesed': 4, 'Geburah': 5, 'Tiphareth': 6, 'Netzach': 7, 'Hod': 8, 'Yesod': 9, 'Malkuth': 10}
SIGNS = ['Aries', 'Taurus', 'Gemini', 'Cancer', 'Leo', 'Virgo', 'Libra', 'Scorpio', 'Sagittarius', 'Capricorn', 'Aquarius', 'Pisces']
SIGNPATH = dict(zip(SIGNS, [15, 16, 17, 18, 19, 20, 22, 24, 25, 26, 28, 29]))
PICATRIX = {'Saturn': 'MR-PLM-0027-05', 'Jupiter': 'MR-PLM-0027-07', 'Mars': 'MR-PLM-0027-11', 'Sun': 'MR-PLM-0027-13', 'Venus': 'MR-PLM-0027-15', 'Mercury': 'MR-PLM-0027-17', 'Moon': 'MR-PLM-0027-18'}
HYGRO = dict(zip(PL, ['MR-SOL-0076-0%d' % i for i in range(1, 8)]))
RUDD = {'Sun': 'MR-SOL-0065-03', 'Jupiter': 'MR-SOL-0065-04', 'Venus': 'MR-SOL-0065-05', 'Saturn': 'MR-SOL-0065-06'}
exists = lambda rid: x('SELECT 1 FROM ritual WHERE id=?', (rid,)).fetchone() is not None
seals = {(s['planet'], s['role']): s for s in json.load(open(os.path.join(os.path.dirname(sys.argv[1]), 'seals', 'seals.json')))['seals']}
rows = []
def add(e, sec, label, value, src='', kind='text'):
    if value is None or str(value).strip() == '': return
    rows.append((e, len(rows), sec, label, str(value), src, kind))

def ents(kind): return x('SELECT id,name FROM entity WHERE kind=?', (kind,)).fetchall()
def planet_of(eid):
    r = x("SELECT a.name FROM link l JOIN entity a ON a.id=l.a WHERE l.b=? AND a.kind='PLA'", (eid,)).fetchone()
    if r: return r[0]
    r = x("SELECT p.name FROM link l JOIN entity p ON p.id=l.a JOIN link l2 ON l2.b=l.b WHERE l2.a=? AND l2.rel='qliphah' AND p.kind='PLA' AND l.rel='sephirah'", (eid,)).fetchone()
    if r: return r[0]
    r = x("SELECT b.name FROM link l JOIN entity b ON b.id=l.b WHERE l.a=? AND b.kind='PLA'", (eid,)).fetchone()
    return r[0] if r else None

def skinner(e, like, sec='Skinner, Complete Magician\'s Tables', cols=None, limit=80):
    q = x("SELECT tbl,title,col,value,book_page FROM skinner WHERE entity LIKE ? ORDER BY tbl, col", (like,)).fetchall()
    n = 0
    for tbl, title, col, val, bp in q:
        if cols and not re.search(cols, (col or '') + ' ' + (title or ''), re.I): continue
        add(e, sec, f'{tbl} {col}', val, f'Skinner {tbl} ({title}), p.{bp}'); n += 1
        if n >= limit: break
def t777(e, key, cols=None, limit=60):
    n = 0
    for col, title, val, page in x("SELECT col,coltitle,value,page FROM t777 WHERE rowkey=? ORDER BY colsort", (str(key),)):
        if cols and not re.search(cols, title or '', re.I): continue
        add(e, 'Liber 777 (Crowley, 1909)', f'{col}. {title}', val, f'Liber 777 col. {col}, p.{page}'); n += 1
        if n >= limit: break
def seal(e, p, role, label):
    s = seals.get((p, role))
    if s: add(e, 'Images', label, s['file'], "Agrippa II.22 (tr. Purdue 2021), owner's copy, private use", 'image')
def prayers(e, p, heading='Prayers and hymns of the planet'):
    h = x("SELECT num,title FROM hymn WHERE planet=?", (p,)).fetchone()
    if h: add(e, heading, 'Orphic hymn', f'{h[0]}|{h[1]}', 'Taylor 1792, Dunn pairing', 'hymn')
    for lbl, rid in [('Picatrix prayer', PICATRIX.get(p)), ('Hygromanteia prayer (Harleianus 5596)', HYGRO.get(p)), ('Heptameron day conjuration (Rudd)', RUDD.get(p)),
                     ('Planetary archangel invocation', 'RIT-182')]:
        if rid and exists(rid):
            nm = x('SELECT name FROM ritual WHERE id=?', (rid,)).fetchone()[0]; add(e, heading, lbl, f'{rid}|{nm}', '', 'ritual')
def heptameron(e, p):
    d = x('SELECT day,angels,air_king,ministers,wind,perfume,perfume_latin FROM hept_day WHERE planet=?', (p,)).fetchone()
    if not d: return
    sec = f'Heptameron: {d[0]}'
    add(e, sec, 'Angels of the day', d[1], 'Heptameron'); add(e, sec, 'King of the air', d[2], 'Heptameron'); add(e, sec, 'His ministers', d[3], 'Heptameron')
    add(e, sec, 'Wind', d[4], 'Heptameron'); add(e, sec, 'Perfume', f'{d[5]} ({d[6]})', 'Heptameron')
    add(e, sec, 'Day conjuration', 'Open Daily devotions for the Latin and English text', 'Heptameron')

# planets
# Crowhurst, Stellas Daemonum (AST-0016): his Liber Officiorum Spirituum spirits matched to the 72 by the aliases he lists
import unicodedata
def _fold(a): return unicodedata.normalize('NFKD', a).encode('ascii', 'ignore').decode().strip().lower()
_goe = {_fold(n): eid for eid, n in ents('GOE')}
_sp, _tm = {}, {}
for (body,) in x("SELECT body FROM mined WHERE archive_id='ARCHIVE-BOOK-AST-0016' AND section='correspondences' AND body LIKE '%Spirit: %'"):
    o = json.loads(body)
    if o.get('entity', '').startswith('Spirit: '): _sp.setdefault(o['entity'][8:], []).append(o)
for (body,) in x("SELECT body FROM mined WHERE archive_id='ARCHIVE-BOOK-AST-0016' AND section='timing_rules'"):
    o = json.loads(body); a = o.get('applies_to', '')
    if a.startswith('evocation/work with '): _tm.setdefault(a[20:].strip(), []).append(o)
_crow = 0
for n, _rs in _sp.items():
    al = [n] + re.split(r'[,;/]| or ', next((r['value'] for r in _rs if r['key'] == 'aliases (as listed)'), ''))
    hit = next((_goe[_fold(re.sub(r'\(.*?\)', '', a))] for a in al if _fold(re.sub(r'\(.*?\)', '', a)) in _goe), None)
    if not hit: continue
    _crow += 1; sec = f'Crowhurst, Stellas Daemonum: as "{n}" (paraphrase)'
    for r in _rs: add(hit, sec, r['key'], r['value'], f"p. {r.get('page', '')}")
    for t in _tm.get(n, []): add(hit, sec, 'timing (Crowhurst)', t['rule'], f"p. {t.get('page', '')}")
print('crowhurst spirits matched', _crow)
for eid, n in ents('OLY'):
    for (body,) in x("SELECT body FROM mined WHERE archive_id='ARCHIVE-BOOK-PLM-0015' AND section='correspondences' AND body LIKE ?", ('%' + n + ' (Olympic%',)):
        o = json.loads(body)
        if o.get('entity', '').startswith(n + ' (Olympic'): add(eid, "Rankine & d'Este, Practical Planetary Magick (paraphrase)", o['key'].replace('_', ' '), o['value'], str(o.get('page', '')))
for eid, p in ents('PLA'):
    seal(e := eid, p, 'seal', f'Seal of {p}')
    for k in range(1, 8):
        f = f'pentacles/{p.lower()}_{k}.webp'
        if os.path.exists(os.path.join(os.path.dirname(sys.argv[1]), f)): add(e, 'Images', f'Pentacle {k} of {p} (Key of Solomon, Mathers)', f, 'Mathers 1889 plates (PD)', 'image')
    prayers(e, p); heptameron(e, p)
    dn = {'Sun': 'Sol', 'Moon': 'Luna'}.get(p, p)
    for (body,) in x("SELECT body FROM mined WHERE archive_id='ARCHIVE-BOOK-PLM-0004' AND section='correspondences' AND body LIKE ?", ('%"' + dn + '"%',)):
        o = json.loads(body)
        if o.get('entity') == dn: add(e, 'Denning & Phillips, Planetary Magick (Aurum Solis; paraphrase)', o['key'].replace('_', ' '), o['value'], str(o.get('page', '')))
    for (body,) in x("SELECT body FROM mined WHERE archive_id='ARCHIVE-BOOK-PLM-0015' AND section='correspondences' AND body LIKE ?", ('%' + p + '%',)):
        o = json.loads(body)
        if o.get('entity') in (p, dn, 'Planet: ' + p, p + ' (planet)'): add(e, 'Rankine & d\'Este, Practical Planetary Magick (source per item; paraphrase)', o['key'].replace('_', ' '), o['value'], str(o.get('page', '')))
    skinner(e, f'{p} (path%'); skinner(e, f'%day ({p})'); t777(e, PATH[p])
    k = x('SELECT rows,page FROM kamea WHERE planet=?', (p,)).fetchone()
    if k: add(e, 'Magic square (kamea)', f'Square of {p}', k[0], f'p.{k[1]}')
# angels, archangels, intelligences, spirits, Olympic, divine names
for kind, role, rx in [('ARC', 'seal', r'archangel|angel'), ('ANG', 'seal', r'angel|day'), ('INT', 'intelligence', r'intelligen'), ('SPI', 'daemon', r'spirit|daemon'),
                       ('OLY', None, r'olympic|spirit'), ('NAME', 'seal', r'god|divine|name')]:
    for eid, n in ents(kind):
        p = planet_of(eid)
        if not p: continue
        add(eid, 'Planet', 'Planet' + (' (Golden Dawn sephirotic attribution)' if kind == 'ARC' else ''), p, 'Golden Dawn / Agrippa attribution (correspondence, not identity)')
        if kind == 'OLY':
            o = x('SELECT file,provinces,char_source FROM olympic WHERE planet=?', (p,)).fetchone()
            if o: add(eid, 'Images', f'Character of {n} (Arbatel)', o[0], o[2] or 'Arbatel 1575', 'image'); add(eid, 'Arbatel', 'Provinces', o[1], 'Arbatel Aph. 17')
            skinner(eid, f'Olympic spirit %({p})')
        elif kind == 'INT':
            seal(eid, p, 'intelligence', f'Seal of {n}') if (p, 'intelligence') in seals else None
            seal(eid, p, 'intelligence_of_intelligences', f'Seal of {n}')
            seal(eid, p, 'intelligences', f'Seal of {n}')
        elif kind == 'SPI':
            seal(eid, p, 'daemon', f'Seal of {n}'); seal(eid, p, 'daemon_of_daemons', f'Seal of {n} (daemon of daemons)')
        else:
            seal(eid, p, 'seal', f'Seal of {p} (planet of this {"name" if kind == "NAME" else "angel"})')
        skinner(eid, f'{p} (path%', cols=rx, limit=25)
        t777(eid, SEPN.get(x("SELECT s.name FROM link l JOIN entity s ON s.id=l.b WHERE l.a=? AND l.rel='sephirah'", (f'ENT-PLA-{p.upper()}',)).fetchone()[0]), cols=rx, limit=12)
        if kind == 'ANG': heptameron(eid, p)
        if kind == 'ARC':   # the Heptameron's day angel of the same name, if any (its day can differ from the Golden Dawn planet above)
            a = x("SELECT p.name FROM entity g JOIN link l ON l.b=g.id JOIN entity p ON p.id=l.a WHERE g.kind='ANG' AND g.name=? AND p.kind='PLA'", (n,)).fetchone()
            if a: heptameron(eid, a[0])
        prayers(eid, p)
# sephiroth and qliphoth
for eid, n in ents('SEP'):
    if n in SEPN: skinner(eid, f'Sephirah {SEPN[n]} {n}%'); t777(eid, SEPN[n])
    p = planet_of(eid)
    if p: add(eid, 'Planet', 'Planet', p, 'Golden Dawn'); prayers(eid, p)
for eid, n in ents('QLI'):
    p = planet_of(eid)
    s = x("SELECT s.name FROM link l JOIN entity s ON s.id=l.a WHERE l.b=? AND l.rel='qliphah'", (eid,)).fetchone()
    if s: add(eid, 'Tree of Life', 'Shadow of the Sephirah', s[0], 'Liber 777 / Golden Dawn'); t777(eid, SEPN.get(s[0], 0), cols=r'qliph|demon|shell|evil|averse', limit=12)
    if p: add(eid, 'Planet', 'Planet', p, 'Golden Dawn')
# zodiac
for eid, n in ents('ZOD'):
    add(eid, 'Sign', 'Glyph', '♈♉♊♋♌♍♎♏♐♑♒♓'[SIGNS.index(n)] + '︎', '')
    skinner(eid, f'{n} (path%'); t777(eid, SIGNPATH[n])
# hebrew letters
for eid, n in ents('HEB'):
    skinner(eid, f"Hebrew letter {({'Heh': 'He', 'Tav': 'Tau'}).get(n, n)}%", limit=60)
    pth = x("SELECT value FROM attr WHERE entity_id=? AND key='path'", (eid,)).fetchone()
    if pth and pth[0].isdigit(): t777(eid, int(pth[0]))
# goetia
for eid, n in ents('GOE'):
    num = x("SELECT value FROM attr WHERE entity_id=? AND key='number'", (eid,)).fetchone() or x("SELECT n FROM goetia WHERE lower(name)=lower(?)", (n,)).fetchone()
    if not num: continue
    g = x('SELECT seals,text FROM goetia WHERE n=?', (int(num[0]),)).fetchone()
    if g:
        for s in json.loads(g[0] or '[]'): add(eid, 'Images', f'Seal of {n}' + (f" ({s['variant']})" if s.get('variant') else ''), s['file'], 'Goetia, Mathers/Crowley 1904 (PD)', 'image')
        add(eid, 'Goetia (1904)', 'Description', g[1], 'Mathers/Crowley 1904 (PD)')
    skinner(eid, f'Goetia spirit {int(num[0])} %')
    for r in x("SELECT col,value,book_page FROM skinner WHERE list='goetia_72' AND row=?", (num[0],)): add(eid, 'Skinner, Complete Magician\'s Tables', r[0], r[1], f'Skinner, p.{r[2]}')
# shem
for eid, n in ents('SHM'):
    num = x("SELECT value FROM attr WHERE entity_id=? AND key='number'", (eid,)).fetchone()
    if num:
        for r in x("SELECT tbl,col,value,book_page FROM skinner WHERE list='shem_ha_mephorash_72' AND row=? ORDER BY tbl,col", (num[0],)): add(eid, 'Skinner, Complete Magician\'s Tables', f'{r[0]} {r[1]}', r[2], f'Skinner {r[0]}, p.{r[3]}')
        g = x("SELECT b.name FROM link l JOIN entity a ON a.id=l.a JOIN link l2 ON l2.a=l.a JOIN entity b ON b.id=l2.b WHERE l.b=? AND l.rel='shem' AND l2.rel IN ('goetia_day','goetia_night')", (eid,)).fetchall()
        for (gn,) in g: add(eid, 'Paired in the decan', 'Goetic spirit of the same decan', gn, 'Golden Dawn decan scheme')
# decans
for eid, n in ents('DEC'):
    sign, rn = n.split(' '); k = ['I', 'II', 'III'].index(rn) + 1
    add(eid, 'Sign', 'Glyph', '♈♉♊♋♌♍♎♏♐♑♒♓'[SIGNS.index(sign)] + '︎', '')
    for key, val, page in x('SELECT key,value,page FROM decan_face WHERE sign=? AND n=?', (sign, k)): add(eid, 'Picatrix (Attrell & Porreca 2019)', key, val, f'p.{page}')
    r = x("SELECT b.name FROM link l JOIN entity b ON b.id=l.b WHERE l.a=? AND l.rel='ruler'", (eid,)).fetchone()
    if r: add(eid, 'Planet', 'Ruler (Chaldean order)', r[0], 'Golden Dawn'); prayers(eid, r[0], 'Prayers and hymns of the ruler')
    for (body,) in x("SELECT body FROM mined WHERE archive_id='ARCHIVE-BOOK-PLM-0001' AND section='correspondences' AND body LIKE ?", ('%"Decan ' + n + '"%',)):
        o = json.loads(body)
        if o.get('entity') == 'Decan ' + n: add(eid, 'Coppock, 36 Faces (paraphrase)', o['key'].replace('_', ' '), o['value'], f"p. {o.get('page', '')}")
# mansions
for eid, n in ents('MAN'):
    num = x("SELECT value FROM attr WHERE entity_id=? AND key='number'", (eid,)).fetchone()
    if num:
        for src, key, val, page in x('SELECT source,key,value,page FROM mansion WHERE n=? ORDER BY source', (int(num[0]),)):
            if 'harmful' in (key or '').lower(): continue   # historical-only uses stay on the Astra mansions screen with their flag
            add(eid, src, key, val, f'p.{page}')
# owner's image collection: certain identifications only (tools/import_owner_images.py)
oi = os.path.join(os.path.dirname(sys.argv[1]), 'owner_images', 'owner_images.json')
if os.path.exists(oi):
    j = json.load(open(oi)); OSRC = "Your image collection (web-saved; private use)"
    for e, fs in j['links'].items():
        for f in fs: add(e, 'Images', 'From your image collection', f, OSRC, 'image')
    for num, f in j['shem'].items():
        r = x("SELECT entity_id FROM attr WHERE key='number' AND value=? AND entity_id LIKE 'ENT-SHM-%'", (num,)).fetchone()
        if r: add(r[0], 'Images', 'From your image collection', f, OSRC, 'image')
x('DELETE FROM dossier'); db.executemany('INSERT INTO dossier VALUES (?,?,?,?,?,?,?)', rows); db.commit()
by = {}
for (e, *_r) in rows: by[e] = by.get(e, 0) + 1
print('dossier rows', len(rows), 'entities', len(by), 'images', sum(1 for r in rows if r[6] == 'image'), 'prayers', sum(1 for r in rows if r[6] in ('ritual', 'hymn')))
empty = [r for r in x('SELECT id FROM entity') if r[0] not in by]
print('entities without a dossier', len(empty), [e[0] for e in empty][:15])
# owner's 30 Nov uploads (Swart): registered so My library can open his own copies at cited pages
import glob as _g
SW = {'Part_1': ('ARCHIVE-UPLD-2026C-01', 'The Book of Magical Psalms, Part 1'), 'Part_2': ('ARCHIVE-UPLD-2026C-02', 'The Book of Magical Psalms, Part 2'), 'Part_3': ('ARCHIVE-UPLD-2026C-03', 'The Book of Magical Psalms, Part 3'),
      'Self_Creation': ('ARCHIVE-UPLD-2026C-04', 'The Book of Self Creation'), 'Immediate_Magic_-_Part_2': ('ARCHIVE-UPLD-2026C-05', 'The Book of Immediate Magic, Part 2'),
      'immediate_magic_4': ('ARCHIVE-UPLD-2026C-06', 'The Book of Immediate Magic, Part 4'), 'Sacred_Names': ('ARCHIVE-UPLD-2026C-07', 'The Book of Sacred Names'), 'Seals___Amulets': ('ARCHIVE-UPLD-2026C-08', 'The Book of Seals and Amulets')}
for f in _g.glob('/home/claude/lib/uploads_2026-11-30_swart/*.pdf'):
    for k, (aid, t) in SW.items():
        if k in f:
            fn = os.path.basename(f); fn = re.sub(r'^[0-9a-f]{8}-', '', fn)   # name as the owner has it (upload prefix removed)
            x('INSERT OR REPLACE INTO source_file VALUES (?,?,?)', (aid, fn, os.path.getsize(f)))
            x('INSERT OR REPLACE INTO source(id,archive_id,title,author,rights,category) VALUES (?,?,?,?,?,?)', ('SRC-' + aid.split('ARCHIVE-')[1], aid, t, 'Jacobus G. Swart', 'in copyright; owner copy', 'Kabbalah / practical'))
# Coppock's planet-in-face guidance for Magus (current hour planet in the Sun's decan), paraphrased, from the mined record
cop = {}
for (body,) in x("SELECT body FROM mined WHERE archive_id='ARCHIVE-BOOK-PLM-0001' AND section='correspondences'"):
    o = json.loads(body); e = o.get('entity', '')
    if e.startswith('Decan ') and (o['key'].startswith('magic_') or o['key'] in ('title', 'face_title', 'coppock_title', 'theme')): cop.setdefault(e[6:], {})[o['key']] = o['value'] + ' (p. ' + str(o.get('page', '')) + ')'
json.dump(cop, open(os.path.join(magus, 'coppock_decans.json'), 'w'), ensure_ascii=False)
burj = {}
for (body,) in x("SELECT body FROM mined WHERE archive_id='ARCHIVE-BOOK-PLM-0034' AND section='correspondences' AND body LIKE '%New Moon in %'"):
    o = json.loads(body)
    if o.get('entity', '').startswith('New Moon in '): burj[o['entity'][12:]] = o['value'] + ' (Nabarz, Stellar Magic, pdf p. ' + str(o.get('page', '')) + ')'
json.dump(burj, open(os.path.join(magus, 'burj_nameh.json'), 'w'), ensure_ascii=False)
# Vercanus training rotation for Magus (AST-0008 Wennergren, Ars Vercanus; paraphrased steps)
_ver = [json.loads(b) for (b,) in x("SELECT body FROM mined WHERE archive_id='ARCHIVE-BOOK-AST-0008' AND section='practices'")]
_keep = ('Core Training', 'Energy Casting Training', 'Etheric Perception (Perceptio', 'Expanded Awareness', 'Energy Cultivation', 'Volitional Consciousness', 'Expanded Perception', 'Defense - Fortifying', 'Using Chant')
_rot = [{'name': v['name'], 'steps': v.get('steps', []), 'page': str(v.get('page', ''))} for v in _ver if v.get('name', '').startswith(_keep)]
json.dump({'source': 'Vasilios and Lynn Wennergren, Ars Vercanus (2014), paraphrased', 'practices': _rot}, open(os.path.join(magus, 'vercanus.json'), 'w'), ensure_ascii=False)
print('vercanus rotation', len(_rot))
# psalm of each planet for Magus (no DB there); Swart psalm uses for Arcana when mined
json.dump({p: (x("SELECT value FROM attr WHERE entity_id=? AND key='Psalm'", (f'ENT-PLA-{p.upper()}',)).fetchone() or [''])[0] for p in PL}, open(os.path.join(magus, 'planet_psalms.json'), 'w'))
su = '/home/claude/archive/mining/sources/swart_psalm_uses.json'
if os.path.exists(su): import shutil; shutil.copy(su, os.path.join(os.path.dirname(sys.argv[1]), 'swart_psalm_uses.json'))
# library concordance (tools/gen_concordance.py, cached): term -> books and pages, no book text
cj = '/home/claude/archive/mining/derived/concordance.json'
x('DROP TABLE IF EXISTS concord'); x('CREATE TABLE concord(term TEXT, archive_id TEXT, pages TEXT, hits INT)')
if os.path.exists(cj):
    db.executemany('INSERT INTO concord VALUES (?,?,?,?)', [(t, a, ','.join(map(str, ps)), n) for t, l in json.load(open(cj))['terms'].items() for a, ps, n in l])
    x('CREATE INDEX i_concord ON concord(term COLLATE NOCASE)'); db.commit()
    print('concordance terms', x('SELECT COUNT(DISTINCT term) FROM concord').fetchone()[0])
# guards: the build fails if the joins silently break
assert len(rows) > 5000, 'dossier too small'
assert x('SELECT COUNT(*) FROM hept_day WHERE length(latin)>300 AND length(english)>300').fetchone()[0] == 7, 'Heptameron days incomplete'
assert all(os.path.exists(os.path.join(os.path.dirname(sys.argv[1]), r[4])) for r in rows if r[6] == 'image'), 'missing image file'
print('guards ok')
