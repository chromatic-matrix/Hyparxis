"""What the books give for making, consecrating, charging and activating a sigil: core/build-assets/sigil_rite.json.
Everything is copied from the app's database (mined records with pages); public-domain words are verbatim, in-copyright rites are the records'
restated steps. Nothing is written from memory. usage: python3 -I tools/gen_sigil_rite.py"""
import json, sqlite3, re
B = 'core/build-assets/'; db = sqlite3.connect(B + 'core.sqlite'); q = lambda s, *a: db.execute(s, a).fetchall()
def rite(i, kind, short):
    r = q('select name,record,flagged from ritual where id=?', i)
    if not r or r[0][2]: return None
    j = json.loads(r[0][1] or '{}'); src = j.get('source', ''); pages = re.search(r'(pp?\. ?[\d, -]+)$', src)
    title = re.sub(r' \(.*', '', src, count=1, flags=re.S).strip()
    return {'id': i, 'kind': kind, 'name': short, 'record_name': r[0][0], 'source': title + (', ' + pages.group(1) if pages else ''), 'pd': j.get('words_status', '').startswith('verbatim PD'),
            'timing': j.get('timing', ''), 'materials': j.get('materials', ''), 'preparation': j.get('preparation', ''), 'steps': j.get('steps') or [], 'words': j.get('words') or [],
            'words_status': j.get('words_status', ''), 'safety': j.get('safety', '')}
RITES = [('MR-CHA-0010-01', 'activate', 'Four-step gaze, three days'), ('MR-CHA-0004-04', 'activate', 'Living sigil, three sessions (kept, not forgotten)'), ('MR-CHA-0009-03', 'activate', 'Breathe, burn and forget'),
         ('MR-CHA-0001-01', 'activate', 'Draw in the magical state, gaze, walk away'), ('MR-PLM-0015-09', 'consecrate', 'Planetary consecration by the four elements and the hierarchy'),
         ('MR-PLM-0023-10', 'consecrate', 'Elemental consecration under the planet\'s sphere'), ('MR-SOL-0068-10', 'consecrate', 'Key of Solomon: psalms and the Oration'), ('MR-PLM-0032-01', 'consecrate', 'Paper talisman with the Orphic hymn')]
out = {'rites': [x for x in (rite(*r) for r in RITES) if x], 'planets': {}}
NAMES = {'Saturn': ('IHVH ELOHIM', 'The Lord God'), 'Jupiter': ('EL', 'God'), 'Mars': ('ELOHIM GIBOR', 'God the Mighty'), 'Sun': ('IHVH ELOAH VA DAATH', 'The Lord God of Knowledge'),
         'Venus': ('IHVH TZABAOTH', 'The Lord of Hosts'), 'Mercury': ('ELOHIM TZABAOTH', 'God of Hosts'), 'Moon': ('SHADDAI EL CHAI', 'The Almighty Living God')}   # as the app's SacredNames holds them (Liber 777 col. V)
for p in NAMES:
    e = 'ENT-PLA-' + p.upper(); a = dict(q('select key,value from attr where entity_id=?', e)); hier = {}
    for x, rel, y in q("select a,rel,b from link where a=? or b=?", e, e):
        o = y if x == e else x; k = o.split('-')[1]; nm = q('select name from entity where id=?', o)
        if nm and k in ('ARC', 'ANG', 'INT', 'SPI', 'OLY'): hier[{'ARC': 'Archangel', 'ANG': 'Angel of the day', 'INT': 'Intelligence', 'SPI': 'Spirit', 'OLY': 'Olympic spirit'}[k]] = nm[0][0]
    h = q('select num,title,fum_dunn,taylor_title,taylor_text from hymn where planet=?', p); hd = q('select day,angels,perfume,latin,english,source from hept_day where planet=?', p)
    out['planets'][p] = {'divine_name': NAMES[p][0], 'divine_name_english': NAMES[p][1], 'divine_name_source': 'Liber 777 (1909) col. V', 'hierarchy': hier, 'hierarchy_source': 'Golden Dawn and Agrippa attributions as held in the app (correspondence, not identity)',
        'incense': a.get('Incense', ''), 'psalm': a.get('Psalm', ''), 'virtue_vice': a.get('Virtue to practise / vice to watch', ''), 'number': a.get('Planetary number', ''), 'works': a.get('agrippa_table_fortunate', ''), 'works_page': a.get('agrippa_table_pages', ''),
        'hymn': ({'num': h[0][0], 'title': h[0][1], 'incense': h[0][2], 'text': h[0][4], 'source': 'Thomas Taylor, The Mystical Hymns of Orpheus (1792), public domain; pairing after Dunn'} if h else None),
        'heptameron': ({'day': hd[0][0], 'angels': hd[0][1], 'perfume': hd[0][2], 'latin': hd[0][3], 'english': hd[0][4], 'source': hd[0][5]} if hd else None)}
lic = None
for (t,) in q("select text from pd_text where work='ARCHIVE-BOOK-CHA-0014' and text like '%go in peace unto your places%'"):
    m = re.search(r'(In the name of the Father, and of the Son, and of the Holy Ghost, go in peace unto your places; peace be between us and you; be ye ready to come when you are called\.)', re.sub(r'\s+', ' ', t))
    if m: lic = {'text': m.group(1), 'source': 'Francis Barrett, The Magus (1801), Book II Part III (the Heptameron, in Turner\'s English); public domain'}
out['licence'] = lic
json.dump(out, open(B + 'sigil_rite.json', 'w'), ensure_ascii=False, indent=0)
print('rites', [(r['id'], len(r['steps']), len(r['words'])) for r in out['rites']]); print({p: (v['hierarchy'], bool(v['hymn']), bool(v['heptameron'])) for p, v in out['planets'].items()}); print('licence', str(lic)[:500])
