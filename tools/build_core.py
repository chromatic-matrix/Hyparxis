import os
"""B0: build core.sqlite (read-only reference DB shared by Arcana Magnum and Astra Operandi)."""
import json, sqlite3, re, sys, os, hashlib, datetime as dt, pandas as pd
sys.path.insert(0,'/home/claude/core/data'); from rituals_catalog import CAT
OUT='/home/claude/core/build/core.sqlite'
if os.path.exists(OUT): os.remove(OUT)
C=json.load(open('/home/claude/fc/practice/content.json'))
db=sqlite3.connect(OUT); x=db.execute
x('PRAGMA foreign_keys=ON')
db.executescript('''
CREATE TABLE meta(key TEXT PRIMARY KEY, value TEXT);
CREATE TABLE source(id TEXT PRIMARY KEY, archive_id TEXT, title TEXT, author TEXT, year INT, rights TEXT, category TEXT, priority REAL, batch TEXT, pages INT);
CREATE TABLE entity(id TEXT PRIMARY KEY, kind TEXT NOT NULL, name TEXT NOT NULL, layer TEXT DEFAULT 'GD', note TEXT);
CREATE TABLE alias(entity_id TEXT REFERENCES entity(id), alias TEXT);
CREATE TABLE link(id INTEGER PRIMARY KEY, a TEXT REFERENCES entity(id), rel TEXT NOT NULL, b TEXT REFERENCES entity(id), layer TEXT DEFAULT 'GD', source_id TEXT, status TEXT DEFAULT 'tradition');
CREATE TABLE attr(entity_id TEXT REFERENCES entity(id), key TEXT, value TEXT, layer TEXT DEFAULT 'GD', source_id TEXT);
CREATE TABLE ritual(id TEXT PRIMARY KEY, name TEXT, family TEXT, layer TEXT, timing TEXT, text_status TEXT, record TEXT);
CREATE TABLE ritual_source(rit TEXT REFERENCES ritual(id), archive_id TEXT, page INT, heading INT, top500 INT);
CREATE TABLE record(id TEXT PRIMARY KEY, kind TEXT, title TEXT, source_id TEXT, body TEXT, label TEXT);
CREATE TABLE mention(entity_id TEXT, archive_id TEXT, page INT);
CREATE TABLE practice(id TEXT PRIMARY KEY, title TEXT, cat TEXT, body TEXT);
CREATE TABLE content(key TEXT PRIMARY KEY, body TEXT);
CREATE TABLE mined(archive_id TEXT, section TEXT, body TEXT);
CREATE TABLE elect_basis(factor TEXT, archive_id TEXT, book TEXT, page TEXT, rule TEXT);
CREATE TABLE hymn(num INT PRIMARY KEY, title TEXT, purpose TEXT, fum_dunn TEXT, fum_taylor TEXT, taylor_title TEXT, taylor_text TEXT, taylor_status TEXT, pages TEXT, planet TEXT, planet_page TEXT);
CREATE TABLE hour_angel(isday INT, num INT, hour_name TEXT, angel TEXT, raw TEXT, page TEXT);
CREATE TABLE hour_hygro(weekday TEXT, num INT, planet TEXT, use TEXT, angel TEXT, demon TEXT, page_use TEXT, page_angel TEXT, historical INT);
CREATE TABLE ritual_version(rit TEXT, mr TEXT, rank INT, note TEXT);
CREATE TABLE tarot(card TEXT PRIMARY KEY, suit TEXT, arcanum INT, design TEXT, up TEXT, rev TEXT, add_up TEXT, add_rev TEXT, pages TEXT);
CREATE TABLE spread(name TEXT, pos INT, label TEXT, meaning TEXT, page TEXT);
CREATE TABLE geo_figure(name TEXT PRIMARY KEY, rows TEXT, seq INT, attrs TEXT);
CREATE TABLE geo_house(house INT, key TEXT, value TEXT, page TEXT);
CREATE TABLE hell_sign(sign TEXT, key TEXT, value TEXT, page TEXT);
CREATE TABLE pentacle(planet TEXT, num INT, title TEXT, mathers TEXT, mastros TEXT, flag TEXT, PRIMARY KEY(planet, num));
CREATE TABLE kamea(planet TEXT PRIMARY KEY, rows TEXT, page TEXT);
CREATE TABLE book_table(archive_id TEXT, tid TEXT, seq INT, title TEXT, page TEXT, book TEXT, cols TEXT, rows TEXT, nrows INT, rights TEXT);
CREATE TABLE t777(rowkey TEXT, rowsort REAL, rowlabel TEXT, col TEXT, colsort INT, coltitle TEXT, value TEXT, page TEXT, flag TEXT);
CREATE TABLE book_outline(archive_id TEXT, level INT, title TEXT, page INT, origin TEXT);
CREATE INDEX i_link_a ON link(a); CREATE INDEX i_link_b ON link(b); CREATE INDEX i_attr ON attr(entity_id); CREATE INDEX i_men ON mention(entity_id); CREATE INDEX i_rs ON ritual_source(rit);
''')
def slug(s): return re.sub(r'[^A-Z0-9]+','-',s.upper()).strip('-')[:40]
def ent(kind,name,layer='GD',note=None):
    i=f'ENT-{kind}-{slug(name)}'; x('INSERT OR IGNORE INTO entity VALUES (?,?,?,?,?)',(i,kind,name,layer,note)); return i
def link(a,rel,b,layer='GD',src=None,status='tradition'): x('INSERT INTO link(a,rel,b,layer,source_id,status) VALUES (?,?,?,?,?,?)',(a,rel,b,layer,src,status))
def attr(e,k,v,layer='GD',src=None): x('INSERT INTO attr VALUES (?,?,?,?,?)',(e,k,str(v),layer,src))
# sources
m=pd.read_pickle('/home/claude/archive/master.pkl'); b=m[m.group=='BOOK']
for r in b.itertuples():
    x('INSERT INTO source VALUES (?,?,?,?,?,?,?,?,?,?)',('SRC-'+r.archive_id.split('ARCHIVE-BOOK-')[1],r.archive_id,r.title,r.author,None if pd.isna(r.year) else int(r.year),r.rights,r.category,r.priority,r.batch,None if pd.isna(r.pages) else int(r.pages)))
# file names and sizes of the owner's own copies, so the phone app can find them in his library folder (no content)
x('CREATE TABLE IF NOT EXISTS source_file(archive_id TEXT PRIMARY KEY, filename TEXT, bytes INT)')
for r in m.itertuples():
    if isinstance(r.filename, str) and str(r.filename).lower().endswith('.pdf'): x('INSERT OR IGNORE INTO source_file VALUES (?,?,?)',(r.archive_id, r.filename, None if pd.isna(r.bytes) else int(r.bytes)))
SRC=lambda aid:'SRC-'+re.sub(r'^ARCHIVE-(BOOK-)?','',aid)
# planets & core correspondences (content.json COR) -- GD default layer; source tags pending (status=tradition)
PL=['Saturn','Jupiter','Mars','Sun','Venus','Mercury','Moon']
P={p:ent('PLA',p) for p in PL}
for i,p in enumerate(PL): attr(P[p],'chaldean_rank',i+1)
for key,rel,kind in [('Divine name','divine_name','NAME'),('Archangel','archangel','ARC'),('Angel of the day','day_angel','ANG'),('Olympic spirit','olympic_spirit','OLY')]:
    for p,v in C['COR'][key].items():
        nm=re.split(r'\s*\(',v)[0].strip(); e=ent(kind,nm); link(P[p],rel,e)
        if '(' in v: attr(e,'note',v)
for p,v in C['COR']['Intelligence / spirit'].items():
    a,s_=[t.strip() for t in v.split('/')][:2]; link(P[p],'intelligence',ent('INT',a)); link(P[p],'spirit',ent('SPI',s_))
for key in ['Incense','Metal','Stones','Colours: King scale / Queen scale / common','Orphic hymn','Psalm','Planetary number','Greek vowel to tone','Candle','Essential oil / anointing','Virtue to practise / vice to watch','Hebrew double letter / path / trump',"Tarot: the planet's trump plus a minor-card set",'Vegetarian foods of the day','Study subjects','Body / organs','Meditation','Breathing exercise']:
    for p,v in C['COR'][key].items(): attr(P[p],key,v)
SEPH={'Saturn':'Binah','Jupiter':'Chesed','Mars':'Geburah','Sun':'Tiphareth','Venus':'Netzach','Mercury':'Hod','Moon':'Yesod'}
QLI={'Saturn':'Satariel','Jupiter':'Gamchicoth','Mars':'Golachab','Sun':'Thagirion','Venus':"A'arab Zaraq",'Mercury':'Samael','Moon':'Gamaliel'}
for p in PL: link(P[p],'sephirah',ent('SEP',SEPH[p])); link(ent('SEP',SEPH[p]),'qliphah',ent('QLI',QLI[p]),layer='GD/777')
for s in ['Kether','Chokmah','Daath','Malkuth']: ent('SEP',s)
# zodiac, decans, shem, goetia
SIGNS=['Aries','Taurus','Gemini','Cancer','Leo','Virgo','Libra','Scorpio','Sagittarius','Capricorn','Aquarius','Pisces']
Z={s:ent('ZOD',s) for s in SIGNS}
for d in C['DEC']:
    de=ent('DEC',f"{d['sign']} {d['dec']}"); link(Z[d['sign']],'decan',de); link(de,'ruler',P[d['ruler']]); attr(de,'tarot',d['card']); attr(de,'start_deg',d['k']*10)
    for k in ('a1','a2'):
        n,nm=d[k]; se=ent('SHM',f'{n:02d} {nm}'); link(de,'shem',se); attr(se,'number',n); attr(se,'quinance_start_tropical_from_0Leo',(120+(n-1)*5)%360)
    link(de,'goetia_day',ent('GOE',d['g1'])); link(de,'goetia_night',ent('GOE',d['g2']))
for h in C['HEB']:
    e=ent('HEB',h['name']); [attr(e,k,h[k]) for k in ('ch','val','mean','attr','path','tarot')]
# mansions (mined)
for r in json.load(open('/home/claude/archive/mining/records/agrippa_II33_mansions.json')):
    e=ent('MAN',f"{r['n']:02d} {r['name'].split(' /')[0]}",layer='Agrippa'); attr(e,'number',r['n'],'Agrippa'); attr(e,'names',r['name'],'Agrippa'); attr(e,'start_deg',r['start_deg'],'Agrippa'); attr(e,'uses',r['uses'],'Agrippa',SRC(r['source'])); attr(e,'page',r['page'],'Agrippa',SRC(r['source']))
for r in json.load(open('/home/claude/archive/mining/records/agrippa_II22_planetary_tables.json')):
    e=P[r['planet']]
    for k in ('square','line','total','material','fortunate','unfortunate','pages'): attr(e,'agrippa_table_'+k,r[k],'Agrippa','SRC-PLM-0040')
# records
for f in [f for f in os.listdir('/home/claude/archive/mining/records') if f.endswith('.json')]:
    j=json.load(open('/home/claude/archive/mining/records/'+f)); rid='REC-'+slug(f[:-5])
    x('INSERT INTO record VALUES (?,?,?,?,?,?)',(rid,'mined',f[:-5],None,json.dumps(j,ensure_ascii=False),'mined record'))
# rituals
full={r['id']:r for r in json.load(open('/home/claude/core/data/rituals_full.json'))}
full['RIT-007']=dict(id='RIT-007',name='Liber Resh vel Helios',words=[C['LIB']['resh']['body']],words_status='TRADITIONAL VERBATIM (PD 1911)')
for rid,name,fam,layer,timing,status,pats in CAT:
    x('INSERT INTO ritual VALUES (?,?,?,?,?,?,?)',(rid,name,fam,layer,timing,status,json.dumps(full.get(rid),ensure_ascii=False) if rid in full else None))
src=sqlite3.connect('/home/claude/archive/corpus.db')
db.commit()
db.executemany('INSERT INTO ritual_source VALUES (?,?,?,?,?)',src.execute('SELECT * FROM ritual_sources').fetchall())
# mentions -> entity ids by name match
names={}
for i,n in db.execute('SELECT id,name FROM entity'): names.setdefault(n.split(' ',1)[-1] if re.match(r'^\d\d ',n) else n,[]).append(i)
rows=src.execute('SELECT entity,archive_id,page FROM mentions').fetchall(); n=0
for e,a,p in rows:
    for i in names.get(e,[]): db.execute('INSERT INTO mention VALUES (?,?,?)',(i,a,p)); n+=1
db.commit()
import glob
REV=json.load(open('/home/claude/archive/mining/reviews.json'))
# --- M2 agent records -> rituals, spirit attributes, mined sections
BINDING="Owner's binding (added by the owner, not part of the source): this working is bound so that no harm is done to any being."
# Owner ruling 6 Dec 2026: every evocation ends with a licence to depart that binds the spirit from doing harm.
LICENSE=("Licence to depart (added at the owner's request; this source gives none here). Words from The Goetia, Mathers/Crowley 1904, public domain (your copy, SOL-0074 pdf p. 47): "
 "\u201cO thou Spirit N., because thou hast diligently answered unto my demands, and hast been very ready and willing to come at my call, I do here license thee to depart unto thy proper place; "
 "without causing harm or danger unto man or beast. Depart, then, I say, and be thou very ready to come at my call, being duly exorcised and conjured by the sacred rites of magic. "
 "I charge thee to withdraw peaceably and quietly, and the peace of God be ever continued between thee and me! Amen!\u201d Do not leave the circle until the spirit is gone; then give thanks, and banish.")
_EVO=re.compile(r'evocat|evoke|conjur(e|ation) of (the )?spirit|call(ing)? (up |forth )?(the |a )?(spirit|demon|daemon|angel|genius|intelligence)|into the triangle|to visible appearance',re.I)
_DEP=re.compile(r'licen[cs]e to depart|licen[cs]e (the|each|him|them|it)|dismiss|depart in peace|go in peace|ite in pace|return to (thy|your) (proper )?place|discharge (the )?spirit',re.I)
# Owner ruling 6 Dec 2026 (second): nothing is simply left out; where a step would poison or injure, the rite shows what the source calls for and a workable substitute.
# A record's own "substitute" (written by the reader for that rite) wins; otherwise the table below supplies one by what the withheld text names. All substitutes are labelled as not from the source.
_SUBS=[(r'blood',"for blood as ink or offering: 'dove's blood' or 'dragon's blood' ritual ink (resin inks, sold ready-made), or red ink consecrated for the purpose; for your own link to the work, your signature or breath on the paper"),
 (r'sacrific|slaughter|behead|kill|slay|immolat',"for an animal sacrifice: an offering of bread, wine, milk, honey, oil or incense, or a figure of the animal in wax, clay or dough offered and then buried or burned; this is the substitution the later grimoire tradition itself makes"),
 (r'\b(bat|swallow|sparrow|dove|hoopoe|cock|hen|chicken|frog|toad|snake|lizard|cat|dog|ram|goat|mole|owl|bee|wasp|ant|fish|bird|creature|animal)\b',"for an animal or animal part: a drawing or small figure of the animal, a feather, shed skin or bone found already shed or dead, or the animal's name written on the talisman; never a living creature"),
 (r'aconite|belladonna|henbane|datura|moonflower|hemlock|mandrake|foxglove|hellebore|oleander|castor|ricin|nux|opium|poppy|harmal|rue seed|savin|baneful herb|flying ointment|ointment',"for a poisonous plant: keep the plant only as a name written or a picture on the altar, and burn or use a safe aromatic of the same planet instead (Saturn: myrrh or cypress; Mars: dragon's blood resin or pepper; Moon: camphor-free jasmine or sandalwood; Venus: rose; Mercury: lavender or mastic; Jupiter: cedar; Sun: frankincense)"),
 (r'mercury|quicksilver|arsenic|orpiment|realgar|lead|cinnabar|vitriol|sulfur|sulphur|antimony',"for a toxic metal or mineral: tin or aluminium foil or silver leaf for quicksilver, yellow ochre for orpiment, red ochre for cinnabar or realgar, a sealed bought specimen kept unopened, or the planetary metal's safe stand-in (pewter for lead); sulphur fumes replaced by asafoetida or burnt bay leaves outdoors"),
 (r'ingest|drink|drunk|eat|eaten|swallow|dose|instil|inhal|eye|nose|skin|anoint|appl',"for anything taken into or put on the body: write the formula on paper and dissolve the ink in a bowl of water that is then poured out at a tree, or carry the paper folded; if something is to be tasted, plain water, honey or rose water over which the words were spoken"),
 (r'homicide|corpse|dead man|grave|skull|human',"for human remains or grave matter: a handful of earth from your own doorstep or a crossroads with a coin left in payment, or a photograph or written name of the dead with their family's blessing")]
def _subst(r):
    w=_txt(r.get('withheld','')) if r.get('withheld') else ''
    own=_txt(r.get('substitute','')) if r.get('substitute') else ''
    if not w and not own: return ''
    if own: return 'Substitute for this rite (suggested, not from the source): '+own
    hits=[t for pat,t in _SUBS if re.search(pat,w,re.I)]
    return 'Suggested substitutes (not from the source): '+('; '.join(hits[:3]) if hits else 'use a symbolic stand-in: the name of the thing written on paper, or its picture, with a safe incense of the same planet')+'.'
def _closing(r):
    head=' '.join(str(r.get(k,'')) for k in ('name','purpose','category'))
    body=json.dumps(r,ensure_ascii=False)
    return LICENSE if _EVO.search(head) and not _DEP.search(body) else ''
_recs=[f for f in sorted(glob.glob('/home/claude/archive/mining/records/agent/*.json')) if '.v3.' not in f and '.part' not in f and not f.endswith('.tmp')]
for f in _recs:
    if os.path.exists(f[:-5]+'.v3.json') and json.load(open(f[:-5]+'.v3.json')).get('status')=='complete': f=f[:-5]+'.v3.json'   # a finished policy-v3 recovery supersedes the original (originals kept)
    d=json.load(open(f)); aid=d['archive_id']; title=d.get('title',''); short=re.sub(r'^ARCHIVE-(BOOK-)?','',aid)
    for k in ('correspondences','names','timing_rules','objects','spells','practices','safety','open_questions'):
        for it in d.get(k,[]): x('INSERT INTO mined VALUES (?,?,?)',(aid,k,json.dumps(it,ensure_ascii=False)))
    for i,r in enumerate(d.get('rituals',[]),1):
        rv=REV.get(f"{aid}::{r['name']}",{}); rid=f'MR-{short}-{i:02d}'; flag=rv.get('ethics_flag',r.get('ethics_flag',''))
        if rv: r['notes']=(r.get('notes','')+' ['+rv.get('review','')+']').strip()
        _txt=lambda v: '; '.join(map(str,v)) if isinstance(v,list) else (v or '')
        _cau=r.get('cautions',[]); _cau=[_cau] if isinstance(_cau,str) and _cau else (_cau or [])
        _prep='; '.join(filter(None,[_txt(r.get('prerequisites')),_txt(r.get('preparation'))]))
        rec=dict(id=rid,name=r['name'],category=r.get('category',''),objective=r.get('purpose',''),source=f"{title} ({d.get('edition_note','')}), pp. {r.get('pages','')}",
                 materials=_txt(r.get('materials','')),preparation=_prep,steps_note=' '.join(filter(None,[r.get('v3_note',''),('Figures (legible parts, see the page): '+_txt(r['figures'])) if r.get('figures') else ''])),timing=r.get('timing',''),setup='',opening='',
                 words=r.get('words',[]),words_status=r.get('words_status',''),steps=r.get('steps',[]),spoken=r.get('spoken',[]),
                 visualization='',closing=_closing(r),followup='',journal='',alternatives=_subst(r),
                 safety=((BINDING+' CAUTION ('+flag+'): '+'; '.join(map(str,_cau) if _cau else ['work with full protection, banishing before and after'])+'. ') if flag else '')
                        +(('The source calls for: '+re.sub(r'^(physical|animal)-harm components?: ?','',_txt(r['withheld']))+'. Use the substitute given under Alternatives. ') if r.get('withheld') else '')+(('Cautions: '+'; '.join(map(str,_cau))+'. ') if _cau and not flag else '')+(('No operative steps recorded yet (pending source-fidelity recovery). ') if flag and not r.get('steps') else '')+r.get('notes',''))
        fam=('Baneful / coercive (cautions)' if flag else 'From your books · '+(r.get('category') or 'other').title())
        x('INSERT INTO ritual VALUES (?,?,?,?,?,?,?)',(rid,r['name'],fam,r.get('tradition',''),r.get('timing','') or 'see source',
            ('verbatim PD' if 'verbatim' in r.get('words_status','') else 'procedure from '+short),json.dumps(rec,ensure_ascii=False)))
        for pg in re.findall(r'\d+',str(r.get('pages','')))[:6]: x('INSERT INTO ritual_source VALUES (?,?,?,?,?)',(rid,aid,int(pg),1,1))
    for n in d.get('names',[]):
        if n.get('kind')=='spirit' and 'Goetia' in n.get('role',''):
            e=f"ENT-GOE-{slug(n['name'])}"
            if db.execute('SELECT 1 FROM entity WHERE id=?',(e,)).fetchone():
                for k in ('number','rank','legions','office','appearance','page'):
                    if n.get(k) not in (None,''): attr(e,k,n[k],'Solomonic','SRC-'+short)
# --- election factors -> supporting rules in the owner's books (Astra Elect tab 'Why'). Guard words must appear in the rule.
BASIS={'HOUR':[('PLM-0010',7,'Planetary hours'),('PLM-0010',8,'hours')],
 'DAY':[('PLM-0010',5,'Planetary days'),('GDQ-0423',5,'day and hour'),('GDQ-0423',7,'day and hour')],
 'PHASE':[('GDQ-0422',24,'Waxing Moon'),('PLM-0010',20,'Waxing Moon'),('GDQ-0422',13,'waxing')],
 'VOID':[('PLM-0010',24,'void of course')],
 'MOON_RAYS':[('GDQ-0422',7,"Sun's rays"),('PLM-0010',21,'under the rays')],
 'VIA_COMBUSTA':[('GDQ-0422',10,'Via Combusta'),('PLM-0040',2,'via combusta')],
 'MOON_DIGNITY':[('PLM-0040',2,'domicile, exaltation')],
 'PLANET_DIGNITY':[('GDQ-0423',2,'dignities'),('PLM-0040',0,'domicile, exaltation'),('PLM-0010',13,'Dignities')],
 'RETRO':[('PLM-0010',15,'retrogradation'),('GDQ-0423',4,'retrograde'),('GDQ-0422',41,'retrograde')],
 'PLANET_BEAMS':[('PLM-0010',16,"Sun's rays")],
 'SECT':[('PLM-0010',3,'Sect'),('GDQ-0423',23,'nocturnal planets')]}
for fac,refs in BASIS.items():
    for short,i,guard in refs:
        _f=f'/home/claude/archive/mining/records/agent/ARCHIVE-BOOK-{short}.json'
        if not os.path.exists(_f): continue
        _d=json.load(open(_f)); _r=_d['timing_rules'][i]
        assert guard.lower() in _r['rule'].lower(), f'elect_basis {fac}: {short}#{i} no longer says {guard!r}'
        x('INSERT INTO elect_basis VALUES (?,?,?,?,?)',(fac,_d['archive_id'],_d.get('title',''),str(_r.get('page','')),_r['rule']))
# --- Orphic Hymns (Dunn 2018 numbering; Thomas Taylor 1792 text verbatim, public domain). Planet from Dunn's Sephirothic table p.49.
_oh='/home/claude/archive/mining/records/agent/ARCHIVE-BOOK-PGM-0026.json'
if os.path.exists(_oh):
    _d=json.load(open(_oh)); _pl={}
    for c in _d['correspondences']:
        mm=re.match(r'\w+ \((Saturn|Jupiter|Mars|Sol|Venus|Mercury|Moon)\)',c.get('entity','')) if c.get('key')=='Orphic hymn' else None
        if mm: _pl[int(c['value'].split()[0])]=('Sun' if mm.group(1)=='Sol' else mm.group(1), c['page'])
    for r in _d['rituals']:
        mm=re.match(r'Orphic Hymn (\d+): (.*)',r['name'])
        if not mm: continue
        n=int(mm.group(1)); fm=r.get('materials','')
        fd=re.search(r'Fumigation \(Dunn\): ([^;]*)',fm); ft=r.get('taylor_fumigation') or (re.search(r'Taylor: (.*)',fm).group(1) if 'Taylor:' in fm else '')
        x('INSERT INTO hymn VALUES (?,?,?,?,?,?,?,?,?,?,?)',(n,mm.group(2),r.get('purpose',''),fd.group(1).strip() if fd else '',ft,r.get('taylor_title',''),
            r.get('taylor_text','') or '',r.get('taylor_status',''),str(r.get('pages','')),_pl.get(n,('',''))[0],_pl.get(n,('',''))[1]))
# --- Ars Paulina: the 24 angels of the hours (Henson, Complete Lemegeton, SOL-0064). Text spelling first; table/OCR variants kept in raw.
_lm='/home/claude/archive/mining/records/agent/ARCHIVE-BOOK-SOL-0064.json'
if os.path.exists(_lm):
    for c in json.load(open(_lm))['correspondences']:
        mm=re.match(r'Ars Paulina hour (\d+) of the (day|night)$',c.get('entity',''))
        if not mm or c.get('key')!='hour name / ruling angel': continue
        hn,ang=[v.strip() for v in c['value'].split(' / ',1)]
        hn='' if hn.startswith('(not printed') else re.sub(r'\s*\(.*?\)','',hn).strip()
        ang=re.sub(r'\s*\(.*?\)','',ang).strip()
        x('INSERT INTO hour_angel VALUES (?,?,?,?,?,?)',(1 if mm.group(2)=='day' else 0,int(mm.group(1)),hn,ang,c['value'],str(c.get('page',''))))
# --- Hygromanteia (Marathakis 2011, SOL-0076), Monacensis 70: 168 hours of the week, planet + use + angel + demon
_hy='/home/claude/archive/mining/records/agent/ARCHIVE-BOOK-SOL-0076.json'
if os.path.exists(_hy):
    _H={}
    for c in json.load(open(_hy))['correspondences']:
        mm=re.match(r'(\w+day) hour (\d+)$',c.get('entity',''))
        if not mm: continue
        h=_H.setdefault((mm.group(1),int(mm.group(2))),{})
        if c['key'].startswith('planet of hour'):
            pl,_,use=c['value'].partition(':'); h['planet']=pl.strip(); h['use']=use.strip(); h['pu']=str(c.get('page',''))
        elif c['key'].startswith('angel / demon'):
            ma=re.match(r'angel (.*?); demon (.*)',c['value']); h['angel'],h['demon']=(ma.group(1),ma.group(2)) if ma else (c['value'],''); h['pa']=str(c.get('page',''))
    for (wd,n),h in _H.items():
        hist=1 if 'historical' in h.get('use','').lower() else 0
        x('INSERT INTO hour_hygro VALUES (?,?,?,?,?,?,?,?,?)',(wd,n,h.get('planet',''),re.sub(r'\s*\(historical only\)','',h.get('use','')),h.get('angel',''),h.get('demon',''),h.get('pu',''),h.get('pa',''),hist))
# --- catalogue ritual -> full versions in the owner's books (curated, checked in test_core)
for _rit,_vs in json.load(open('/home/claude/core/data/ritual_versions.json')).items():
    if _rit.startswith('_'): continue
    for _i,(_mr,_note) in enumerate(_vs): x('INSERT INTO ritual_version VALUES (?,?,?,?)',(_rit,_mr,_i,_note))
# --- Waite, Pictorial Key to the Tarot (DIV-0037, 1910/11, public domain: verbatim). 78 cards + the Celtic method.
_wt='/home/claude/archive/mining/records/agent/ARCHIVE-BOOK-DIV-0037.json'
if os.path.exists(_wt):
    _d=json.load(open(_wt)); _C={}
    _ORD={'Ace':1,'Two':2,'Three':3,'Four':4,'Five':5,'Six':6,'Seven':7,'Eight':8,'Nine':9,'Ten':10,'Page':11,'Knight':12,'Queen':13,'King':14}
    for c in _d['correspondences']:
        if not c.get('card'): continue
        h=_C.setdefault(c['card'],{'suit':c.get('suit',''),'arc':c.get('arcanum',''),'pages':set()}); k=c['key']; h['pages'].add(str(c.get('page','')))
        f=('design' if k.startswith('design') else 'up' if k.startswith('divinatory meaning upright') else 'rev' if k.startswith('divinatory meaning reversed')
           else 'add_up' if k.startswith('additional meaning upright') else 'add_rev' if k.startswith('additional meaning reversed') else None)
        if f: h[f]=(h.get(f,'')+'\n\n'+c['value']).strip()
    for card,h in _C.items():
        suit=h['suit'] or 'Major Arcana'
        arc=int(h['arc']) if str(h['arc']).isdigit() else (_ORD.get(card.split(' of ')[0],0)+{'Wands':100,'Cups':200,'Swords':300,'Pentacles':400}.get(suit,0))
        x('INSERT INTO tarot VALUES (?,?,?,?,?,?,?,?,?)',(card,suit,arc,h.get('design',''),h.get('up',''),h.get('rev',''),h.get('add_up',''),h.get('add_rev',''),', '.join(sorted(h['pages'],key=lambda v:int(re.sub(r'\D','',v) or 0)))))
    _cel=next(p for p in _d['practices'] if p['name'].startswith('An Ancient Celtic'))
    for i,st in enumerate([s_ for s_ in _cel['steps'] if re.match(r'\d+(st|nd|rd|th)[ :]',s_)],1):
        _names=re.findall(r'\d+\. (.*?)(?= \d+\. |$)', _cel.get('notes','').split('p.120):',1)[-1])
        lab,_,mean=st.partition(' - '); x('INSERT INTO spread VALUES (?,?,?,?,?)',('Celtic',i,(_names[i-1].strip(' .') if len(_names)==10 else lab),mean.strip(),_cel['page']))
# --- Greer, The Art and Practice of Geomancy (DIV-0035, in copyright: paraphrased facts). 16 figures + house meanings.
_gm='/home/claude/archive/mining/records/agent/ARCHIVE-BOOK-DIV-0035.json'
if os.path.exists(_gm):
    _F={}
    for c in json.load(open(_gm))['correspondences']:
        fig=c.get('figure'); mh=re.match(r'House (\d+)$',c['entity'])
        if mh: x('INSERT INTO geo_house VALUES (?,?,?,?)',(int(mh.group(1)),c['key'],c['value'],str(c.get('page',''))))
        if not fig: continue
        h=_F.setdefault(fig,{'rows':None,'seq':99,'attrs':[]})
        if c.get('column')=='dots' and c.get('rows'): h['rows']='-'.join(map(str,c['rows']))
        elif c.get('column')=='sequence': h['seq']=int(c['value'])
        elif c.get('column') not in ('binary','points'): h['attrs'].append([c['key'],c['value'],str(c.get('page',''))])
    for n,h in _F.items(): x('INSERT INTO geo_figure VALUES (?,?,?,?)',(n,h['rows'],h['seq'],json.dumps(h['attrs'],ensure_ascii=False)))
# --- Brennan, Hellenistic Astrology (AST-0018): per-sign tables (releasing years p582, Egyptian bounds p304, triplicity lords p294)
_hb='/home/claude/archive/mining/records/agent/ARCHIVE-BOOK-AST-0018.json'
if os.path.exists(_hb):
    for c in json.load(open(_hb))['correspondences']:
        if c['entity'] in ('Aries','Taurus','Gemini','Cancer','Leo','Virgo','Libra','Scorpio','Sagittarius','Capricorn','Aquarius','Pisces'):
            x('INSERT INTO hell_sign VALUES (?,?,?,?)',(c['entity'],c['key'],c['value'],str(c.get('page',''))))
# --- The 44 Solomonic pentacles: Mathers' Key of Solomon (SOL-0068 via SOL-0033, 1889, public domain) beside Mastros, Sorcery of Solomon (SOL-0007, paraphrase)
_P={}
_k='/home/claude/archive/mining/records/agent/ARCHIVE-BOOK-SOL-0068.json'
if os.path.exists(_k):
    for o in json.load(open(_k))['objects']:
        if o.get('type')=='pentacle' and o.get('planet') and o.get('number'): _P.setdefault((o['planet'],int(o['number'])),{})['mathers']=o
_m='/home/claude/archive/mining/records/agent/ARCHIVE-BOOK-SOL-0007.json'
if os.path.exists(_m):
    for o in json.load(open(_m))['objects']:
        if o.get('type')!='pentacle' or not o.get('planet'): continue
        n=o.get('mathers_number') or int(re.match(r'\w+ (\d+)',o['name']).group(1)); _P.setdefault((o['planet'],int(n)),{})['mastros']=o
for (pl,n),v in sorted(_P.items()):
    ms=v.get('mastros',{}); title=(ms.get('name','').split(': ',1)[-1] if ms else '') or v.get('mathers',{}).get('name','')
    x('INSERT INTO pentacle VALUES (?,?,?,?,?,?)',(pl,n,title,json.dumps(v.get('mathers')) if v.get('mathers') else None,json.dumps(ms) if ms else None,ms.get('ethics_flag') or v.get('mathers',{}).get('ethics_flag') or ''))
# --- planetary kameas (rows from Rankine, Conjuring the Planetary Intelligences, SOL-0016; numbers are facts)
_kr='/home/claude/archive/mining/records/agent/ARCHIVE-BOOK-SOL-0016.json'
if os.path.exists(_kr):
    for c in json.load(open(_kr))['correspondences']:
        if c.get('key','').startswith('kamea (magic square) rows'): x('INSERT OR REPLACE INTO kamea VALUES (?,?,?)',(c['entity'],c['value'],str(c.get('page',''))))
# Correction (21 Dec 2026): the Mercury square as recorded from Rankine p. 40 is not a magic square. Rows 3 and 4 have two pairs of cells
# exchanged: row 3 reads 41 23 22 44 48 19 18 45 and row 4 reads 32 34 35 29 25 38 39 28. Every row and column still sums to 260, but the
# anti-diagonal (top right to bottom left) sums to 257, and it passes through row 4, column 5 (25 where 28 belongs). Whether the printed
# page or the transcription carries the slip has not been re-read here. The traditional square (Agrippa, Three Books of Occult Philosophy
# II.22, the table of Mercury) has 45 and 48 in row 3, columns 5 and 8, and 28 and 25 in row 4, columns 5 and 8; the two pairs are swapped
# back to it below. The correction is applied only when the recorded rows are exactly the faulty ones, so a fixed record is left alone.
_MERCURY_FAULTY = {2: [41,23,22,44,48,19,18,45], 3: [32,34,35,29,25,38,39,28]}
_MERCURY_AGRIPPA = {2: [41,23,22,44,45,19,18,48], 3: [32,34,35,29,28,38,39,25]}
_mr = db.execute("SELECT rows FROM kamea WHERE planet='Mercury'").fetchone()
if _mr:
    _g = [[int(v) for v in r.split()] for r in _mr[0].split('/')]
    if all(_g[i] == v for i, v in _MERCURY_FAULTY.items()):
        for i, v in _MERCURY_AGRIPPA.items(): _g[i] = v
        x("UPDATE kamea SET rows=? WHERE planet='Mercury'", (' / '.join(' '.join(str(v) for v in r) for r in _g),))
        print('kamea: Mercury rows 3-4 corrected to the traditional Agrippa square (cells r3c5 48->45, r3c8 45->48, r4c5 25->28, r4c8 28->25)')
# Generator-time check: all seven kameas are true magic squares (numbers 1..n*n once each; every row, column and both diagonals sum to the
# constant: Saturn 15, Jupiter 34, Mars 65, Sun 111, Venus 175, Mercury 260, Moon 369). The build stops if any is not.
_KAMEA_CONST = {'Saturn': (3, 15), 'Jupiter': (4, 34), 'Mars': (5, 65), 'Sun': (6, 111), 'Venus': (7, 175), 'Mercury': (8, 260), 'Moon': (9, 369)}
_kr_rows = dict(db.execute('SELECT planet, rows FROM kamea').fetchall())
if os.path.exists(_kr):
    assert set(_kr_rows) == set(_KAMEA_CONST), ('kamea: planets', sorted(_kr_rows))
for _pl, _rows in _kr_rows.items():
    _n, _k = _KAMEA_CONST[_pl]; _g = [[int(v) for v in r.split()] for r in _rows.split('/')]
    assert len(_g) == _n and all(len(r) == _n for r in _g), (_pl, 'kamea shape')
    assert sorted(v for r in _g for v in r) == list(range(1, _n * _n + 1)), (_pl, 'kamea numbers 1..n*n')
    assert all(sum(r) == _k for r in _g), (_pl, 'kamea row sums', [sum(r) for r in _g])
    assert all(sum(_g[i][j] for i in range(_n)) == _k for j in range(_n)), (_pl, 'kamea column sums')
    assert sum(_g[i][i] for i in range(_n)) == _k and sum(_g[i][_n - 1 - i] for i in range(_n)) == _k, (_pl, 'kamea diagonals',
        sum(_g[i][i] for i in range(_n)), sum(_g[i][_n - 1 - i] for i in range(_n)))
# --- Tarot layers: Golden Serpent images/summaries (paraphrase), Golden Dawn Book T (DIV-0004, public domain, verbatim), Thoth titles.
x('CREATE TABLE IF NOT EXISTS tarot_alt(card TEXT PRIMARY KEY, image TEXT, gs_name TEXT, gs_subtitle TEXT, gs_page INT, gs_note TEXT, gd_title TEXT, gd_meaning TEXT, gd_design TEXT, gd_sephirah TEXT, gd_angels TEXT, gd_text TEXT, gd_page TEXT, thoth TEXT)')
_ta='/home/claude/magnum/core/data/tarot_alt.json'
if os.path.exists(_ta):
    _K=['card','image','gs_name','gs_subtitle','gs_page','gs_note','gd_title','gd_meaning','gd_design','gd_sephirah','gd_angels','gd_text','gd_page','thoth']
    for o in json.load(open(_ta)): x('INSERT INTO tarot_alt VALUES ('+','.join('?'*len(_K))+')',tuple(o[k] for k in _K))
# --- Tree of Life notes from Greer (GDQ-0303) and Cicero (GDQ-0355): node 1-10 Sephiroth, 11-32 paths, 0 Daath. Paraphrased in the records.
x('CREATE TABLE IF NOT EXISTS tree_note(node INT, source TEXT, archive_id TEXT, key TEXT, value TEXT, page TEXT)')
_SEPH=['Kether','Chokmah','Binah','Chesed','Geburah','Tiphareth','Netzach','Hod','Yesod','Malkuth']
for _aid,_src in [('ARCHIVE-BOOK-GDQ-0303','Greer, Paths of Wisdom'),('ARCHIVE-BOOK-GDQ-0355','Cicero, Skrying on the Tree of Life')]:
    _f=f'/home/claude/archive/mining/records/agent/{_aid}.json'
    if not os.path.exists(_f): continue
    for c in json.load(open(_f)).get('correspondences',[]):
        e=c.get('entity',''); m=re.match(r'\s*Path (\d+)\b',e)
        if m: node=int(m.group(1))
        elif e.strip().startswith('Daath'): node=0
        else:
            node=next((i+1 for i,n in enumerate(_SEPH) if re.match(rf'\s*{n}\b',e)),None)
        if node is None or not (0<=node<=32): continue
        x('INSERT INTO tree_note VALUES (?,?,?,?,?,?)',(node,_src,_aid,c.get('key',''),str(c.get('value','')),str(c.get('page',''))))
# --- Liber 963, The Treasure-House of Images (1910, public domain, verbatim): one chapter per sign + Unification.
x('CREATE TABLE IF NOT EXISTS treasure(sign TEXT PRIMARY KEY, title TEXT, heading TEXT, verses TEXT, closing TEXT, colours TEXT, pages TEXT)')
_tf='/home/claude/archive/mining/records/agent/ARCHIVE-UPLD-2026B-01.json'
if os.path.exists(_tf):
    for h in json.load(open(_tf)).get('hymns',[]):
        x('INSERT OR REPLACE INTO treasure VALUES (?,?,?,?,?,?,?)',(h.get('sign',''),h.get('chapter_title',''),h.get('invocation_heading',''),json.dumps([v['text'] for v in sorted(h.get('verses',[]),key=lambda v:v['n'])],ensure_ascii=False),h.get('closing_doxology',''),h.get('fig2_colours',''),str(h.get('pages',''))))
# (the equal-value word index is built at the very end, after every table is filled: see build_word_index below)
# --- Skinner, The Complete Magician's Tables (2006, in copyright: tabular facts cell by cell, prose cut/paraphrased by the reader).
x('CREATE TABLE IF NOT EXISTS skinner(tbl TEXT, title TEXT, row TEXT, entity TEXT, col TEXT, value TEXT, pdf_page TEXT, book_page TEXT, status TEXT, list TEXT, part TEXT)')
for _p in ['','-P2','-P3','-P4','-P5','-P6','-P7','-P8','-P9','-P10','-P11','-P12','-P13','-P14','-P15'] + [f'-P{i}' for i in range(16, 41)]:
    _f=f'/home/claude/archive/mining/records/agent/ARCHIVE-BOOK-REF-0004{_p}.json'
    if not os.path.exists(_f): continue
    for c in json.load(open(_f)).get('correspondences',[]):
        t=c.get('table',''); ct=c.get('column_title','') or ''
        title=ct.split(' - ')[0] if ' - ' in ct else ct
        pdf=str(c.get('pdf_page') or c.get('page') or ''); book=str(c.get('book_page') or (int(pdf)+2 if pdf.isdigit() else ''))
        x('INSERT INTO skinner VALUES (?,?,?,?,?,?,?,?,?,?,?)',(t,title,str(c.get('row','')),c.get('entity',''),c.get('key',''),str(c.get('value','')),pdf,book,c.get('status',''),c.get('list',''),_p or '-P1'))
x('CREATE INDEX IF NOT EXISTS ix_skinner_tbl ON skinner(tbl)')
# --- Lunar mansions: Picatrix (Attrell & Porreca 2019, PLM-0027) and Jackson, Celestial Magic (PLM-0012); paraphrased in the records.
x('CREATE TABLE IF NOT EXISTS mansion(n INT, source TEXT, key TEXT, value TEXT, page TEXT, status TEXT)')
for _aid,_src in [('ARCHIVE-BOOK-PLM-0027','Picatrix'),('ARCHIVE-BOOK-PLM-0012','Jackson')]:
    _f=f'/home/claude/archive/mining/records/agent/{_aid}.json'
    if not os.path.exists(_f): continue
    for c in json.load(open(_f)).get('correspondences',[]):
        m=re.match(r'\s*Mansion (\d+)\b',c.get('entity',''))
        if m and 1<=int(m.group(1))<=28:
            x('INSERT INTO mansion VALUES (?,?,?,?,?,?)',(int(m.group(1)),_src,c.get('key',''),str(c.get('value','')),str(c.get('page','')),c.get('status','')))
# --- Skinner-first source comparison: Skinner cells that print a Liber 777 column, matched to the 777 cell (same column, same row).
def build_xsource():
    def roman(n):
        o=''
        for a,r in [(100,'C'),(90,'XC'),(50,'L'),(40,'XL'),(10,'X'),(9,'IX'),(5,'V'),(4,'IV'),(1,'I')]:
            while n>=a: o+=r; n-=a
        return o
    def toks(v):
        v=v.lower().replace('final',' ')
        v=re.sub(r'(?<![\w])i\.', ' intelligence ', v)
        v=re.sub(r'\b(\d+)(st|nd|rd|th)\b',r'\1',v); v=re.sub(r'\b(st|nd|rd|th)\b',' ',v)
        return set(re.findall(r'[\w\u0590-\u05ff\u0370-\u03ff]+',v))-{'or','and','the','of'}
    x('CREATE TABLE IF NOT EXISTS xsource(tbl TEXT, row TEXT, col777 TEXT, coltitle TEXT, skinner TEXT, skinner_page TEXT, liber777 TEXT, liber777_page TEXT, agreement TEXT)')
    for _p in ['','-P2','-P3','-P4','-P5','-P6','-P7','-P8','-P9','-P10','-P11','-P12','-P13','-P14','-P15'] + [f'-P{i}' for i in range(16, 41)]:
        _f=f'/home/claude/archive/mining/records/agent/ARCHIVE-BOOK-REF-0004{_p}.json'
        if not os.path.exists(_f): continue
        for c in json.load(open(_f)).get('correspondences',[]):
            lc=str(c.get('liber777_column','')).strip()
            if not lc.isdigit(): continue
            col=roman(int(lc)); r=db.execute('SELECT value, page, coltitle FROM t777 WHERE col=? AND rowkey=?',(col,str(c.get('row','')))).fetchone()
            if not r: continue
            a,b=toks(str(c.get('value',''))),toks(r[0] or '')
            j=len(a&b)/len(a|b) if a and b else 0
            agr='same' if j==1 else 'close' if j>=0.5 else 'differs'
            x('INSERT INTO xsource VALUES (?,?,?,?,?,?,?,?,?)',(c.get('table',''),str(c.get('row','')),col,r[2] or '',str(c.get('value','')),str(c.get('book_page','')),r[0] or '',str(r[1] or ''),agr))
# --- The Goetia (Mathers/Crowley 1904, public domain): 72 spirits, description text verbatim, printed seals (core/build-assets/goetia).
x('CREATE TABLE IF NOT EXISTS goetia(n INT PRIMARY KEY, name TEXT, text TEXT, seals TEXT)')
_gf='/home/claude/magnum/core/data/goetia.json'
if os.path.exists(_gf):
    for g in json.load(open(_gf))['spirits']:
        x('INSERT INTO goetia VALUES (?,?,?,?)',(g['n'],g['name'],g['text'],json.dumps(g['seals'])))
# --- Picatrix decan faces (Attrell & Porreca 2019, PLM-0027; paraphrased in the record) -> decan_face(sign, n, key, value, page)
x('CREATE TABLE IF NOT EXISTS decan_face(sign TEXT, n INT, key TEXT, value TEXT, page TEXT)')
_pf='/home/claude/archive/mining/records/agent/ARCHIVE-BOOK-PLM-0027.json'
if os.path.exists(_pf):
    for c in json.load(open(_pf)).get('correspondences',[]):
        m=re.match(r'Decan (\w+) ([123])$', c.get('entity',''))
        if m: x('INSERT INTO decan_face VALUES (?,?,?,?,?)',(m.group(1),int(m.group(2)),c.get('key',''),str(c.get('value','')),str(c.get('page',''))))
# --- Olympic spirits (Arbatel 1575 characters, Turner 1655 text; public domain) -> olympic
x('CREATE TABLE IF NOT EXISTS olympic(name TEXT PRIMARY KEY, planet TEXT, provinces INT, file TEXT, text TEXT, char_source TEXT, text_source TEXT, variant_note TEXT)')
_of='/home/claude/magnum/core/data/olympic.json'
if os.path.exists(_of):
    for o in json.load(open(_of))['spirits']:
        x('INSERT INTO olympic VALUES (?,?,?,?,?,?,?,?)',(o['name'],o['planet'],o['provinces'],o['file'],o['text'],o['char_source'],o['text_source'],o['variant_note']))
# --- Owner's own master prompts (archive/prompts/templates) -> prompt_template, filled with live data by core PromptPack
x('CREATE TABLE IF NOT EXISTS prompt_template(id TEXT PRIMARY KEY, title TEXT, source TEXT, used_by TEXT, body TEXT)')
_pt='/home/claude/archive/prompts/templates'
if os.path.exists(_pt+'/index.json'):
    for t in json.load(open(_pt+'/index.json'))['templates']:
        x('INSERT INTO prompt_template VALUES (?,?,?,?,?)',(t['id'],t['title'],t['source'],t['used_by'],open(_pt+'/'+t['file']).read()))
# --- Liber 777 tables (1909 edition, public domain) -> t777 for the row/column browser
def roman(r):
    v=dict(I=1,V=5,X=10,L=50,C=100,D=500,M=1000); t=0
    for a,b in zip(r,r[1:]+' '): t+= -v[a] if b in v and v[b]>v[a] else v[a]
    return t
_777='/home/claude/archive/mining/records/agent/ARCHIVE-BOOK-REF-0002.json'
if os.path.exists(_777):
    for c in json.load(open(_777))['correspondences']:
        rk=str(c.get('row','')); m=re.match(r'(\d+)( bis)?',rk); rs=(int(m.group(1))+(0.5 if m.group(2) else 0)) if m else 999
        col=str(c.get('column','')); cs=roman(col) if re.fullmatch('[IVXLCDM]+',col) else 9999
        x('INSERT INTO t777 VALUES (?,?,?,?,?,?,?,?,?)',(rk,rs,c.get('entity',''),col,cs,c.get('column_title',''),c.get('value',''),str(c.get('page','')),
            '; '.join(v for v in (c.get('hebrew_status',''),c.get('extraction','')) if v)))
for f in sorted(glob.glob('/home/claude/archive/mining/T*_cards.json')):
    for c in json.load(open(f)):
        for lv,t,pg in c['outline']: x('INSERT INTO book_outline VALUES (?,?,?,?,?)',(c['id'],lv,t[:200],pg,c['outline_source']))
for k,v in C['LIB'].items(): x('INSERT INTO practice VALUES (?,?,?,?)',('PRC-'+slug(k),v['title'],v['cat'],v['body']))
for k in ['P','PHASE','ELEM','SIGN_MONTH','HOUSE','YEAR','SEASON']: x('INSERT INTO content VALUES (?,?)',(k,json.dumps(C[k],ensure_ascii=False)))
x('INSERT INTO meta VALUES (?,?)',('schema','core-0.1')); x('INSERT INTO meta VALUES (?,?)',('built',dt.datetime.now(dt.timezone.utc).isoformat())); x('INSERT INTO meta VALUES (?,?)',('default_layer','GD'))
db.commit()
# --- Tables extracted by the book readers (all records): kept per book, cell for cell, with page and source; never merged
# across books. Rights note per Appendix 06: correspondence tables are extracted facts shown for private study with source and page.
for f in sorted(glob.glob('/home/claude/archive/mining/records/agent/*.json')):
    try: r=json.load(open(f))
    except Exception: continue
    ts=r.get('tables') or []
    if not isinstance(ts,list): continue
    # some reference records keep their lists at the top level (articles, persons, movements): expose them as tables too
    for key,title in (('articles','Articles'),('persons','Persons'),('movements','Movements and currents'),('spells','Spells'),('materials_index','Materials index'),('categories','Categories'),('computable_rules','Computable rules'),('open_questions','Open questions'),('spirits','Spirits')):
        v=r.get(key)
        if isinstance(v,list) and v and isinstance(v[0],dict) and not any((t.get('title') or t.get('name'))==title for t in ts if isinstance(t,dict)):
            keys=[]; [keys.append(k) for d in v if isinstance(d,dict) for k in d if k not in keys]
            ts=ts+[{'title':title,'columns':keys,'rows':v}]
    aid=r.get('archive_id') or os.path.basename(f)[:-5]; book=(r.get('title') or aid)[:200]
    rights='public domain' if r.get('public_domain') else 'extracted facts, private study'
    for i,t in enumerate(ts):
        if not isinstance(t,dict) or not t.get('rows'): continue
        rows=[[('; '.join(map(str,c)) if isinstance(c,list) else ('; '.join(f'{k}: {w}' for k,w in c.items()) if isinstance(c,dict) else str(c))) if c is not None else '' for c in (row if isinstance(row,list) else [row.get(k) for k in (t.get('cols') or t.get('columns') or list(row.keys()))] if isinstance(row,dict) else [row])] for row in t['rows']]
        cols=[str(c) for c in (t.get('cols') or t.get('columns') or [])]
        # Android reads one cell through a ~2 MB cursor window: store big tables in parts (seq = i*1000+part); CoreDb.bookTables joins them again
        parts=[]; cur=[]; size=0
        for row in rows:
            n=len(json.dumps(row,ensure_ascii=False).encode())
            if cur and size+n>700_000: parts.append(cur); cur=[]; size=0
            cur.append(row); size+=n
        parts.append(cur)
        for k,part in enumerate(parts):
            x('INSERT INTO book_table VALUES (?,?,?,?,?,?,?,?,?,?)',(aid,str(t.get('id') or i),i*1000+k,str(t.get('title') or t.get('name') or f'Table {i+1}')[:300],str(t.get('page','')),book,
                json.dumps(cols,ensure_ascii=False),json.dumps(part,ensure_ascii=False),len(part),rights))
db.commit()
# --- owner exclusions: remove every trace of excluded books from the app database
EXCL=[k for k in json.load(open('/home/claude/archive/mining/excluded.json')) if not k.startswith('_')]
for aid in EXCL:
    short=re.sub(r'^ARCHIVE-(BOOK-)?','',aid)
    db.execute("DELETE FROM ritual_source WHERE rit LIKE ?",(f'MR-{short}-%',)); db.execute("DELETE FROM ritual WHERE id LIKE ?",(f'MR-{short}-%',))
    for t in ('mined','mention','ritual_source','book_outline','source','book_table'): db.execute(f'DELETE FROM {t} WHERE archive_id=?',(aid,))
db.commit()
for t in ['book_outline','source','entity','link','attr','ritual','ritual_source','record','mention','practice']: print(t, db.execute(f'select count(*) from {t}').fetchone()[0])
# --- Equal-value index: every Hebrew and Greek word found anywhere in the content database, with its number value.
def build_word_index():
    import unicodedata
    HV=dict(zip('אבגדהוזחטיכלמנסעפצקרשת',[1,2,3,4,5,6,7,8,9,10,20,30,40,50,60,70,80,90,100,200,300,400]))
    HV.update({'ך':20,'ם':40,'ן':50,'ף':80,'ץ':90})
    GV={}
    for u,l,v in zip('ΑΒΓΔΕϚΖΗΘΙΚΛΜΝΞΟΠϘΡΣΤΥΦΧΨΩϠ','αβγδεϛζηθικλμνξοπϙρστυφχψωϡ',[1,2,3,4,5,6,7,8,9,10,20,30,40,50,60,70,80,90,100,200,300,400,500,600,700,800,900]): GV[u]=v; GV[l]=v
    GV.update({'ς':200,'Ϝ':6,'ϝ':6})
    x('CREATE TABLE IF NOT EXISTS word_value(script TEXT, word TEXT, value INT, refs TEXT, n INT, PRIMARY KEY(script, word))')
    found={}
    tabs=[r[0] for r in db.execute("SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE '%fts%' AND name NOT IN ('word_value','meta')")]
    for t in tabs:
        cols=[r[1] for r in db.execute(f'PRAGMA table_info({t})') if (r[2] or '').upper() in ('TEXT','')]
        for c in cols:
            for (v,) in db.execute(f'SELECT {c} FROM {t} WHERE {c} IS NOT NULL'):
                if not isinstance(v,str): continue
                for w in re.findall(r'[\u05D0-\u05EA]{2,}',v):
                    k=('he',w); e=found.setdefault(k,[sum(HV[ch] for ch in w),set(),0]); e[1].add(f'{t}.{c}'); e[2]+=1
                for w in re.findall(r'[\u0370-\u03FF\u1F00-\u1FFF]{3,}',v):
                    g=''.join(ch for ch in unicodedata.normalize('NFD',w) if unicodedata.category(ch)!='Mn')
                    if not g: continue
                    k=('el',g.lower()); e=found.setdefault(k,[sum(GV.get(ch,0) for ch in g),set(),0]); e[1].add(f'{t}.{c}'); e[2]+=1
    for (sc,w),(val,refs,n) in found.items():
        if val>0: x('INSERT OR REPLACE INTO word_value VALUES (?,?,?,?,?)',(sc,w,val,', '.join(sorted(refs)[:4]),n))
    x('CREATE INDEX IF NOT EXISTS ix_word_value ON word_value(value)')
# --- Per-card Tarot layers from mined books (records with a top-level "cards" list keyed by the Waite name)
x('CREATE TABLE IF NOT EXISTS tarot_source(card TEXT, source_id TEXT, source TEXT, title TEXT, number TEXT, letter TEXT, attribution TEXT, dates TEXT, design TEXT, meaning TEXT, divinatory TEXT, yes_no TEXT, page TEXT)')
for f in _recs:
    try: d=json.load(open(f))
    except Exception: continue
    for c in d.get('cards',[]) or []:
        w=(c.get('waite_name') or '').strip()
        if not w: continue
        _s=lambda k: c.get(k) if isinstance(c.get(k),str) else ('; '.join(map(str,c.get(k))) if isinstance(c.get(k),list) else ('' if c.get(k) is None else str(c.get(k))))
        if d['archive_id']=='ARCHIVE-UPLD-2026E-01' and ('gives none for this card' in _s('divinatory') or not _s('divinatory')):
            _g=db.execute('SELECT gd_meaning FROM tarot_alt WHERE card=?',(w,)).fetchone()
            if _g and _g[0]: c['divinatory']='Book T, as Crowley printed it in The Equinox I:8 (1912), public domain: '+_g[0]+(' ('+_s('divinatory').split('Book\'s single-word title keyword: ')[-1] if 'keyword' in _s('divinatory') else '')+(')' if 'keyword' in _s('divinatory') else '')
        x('INSERT INTO tarot_source VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)',(w,d['archive_id'],(d.get('title') or '')+(' — '+d['author'] if d.get('author') else ''),_s('thoth_title'),_s('number'),_s('hebrew_letter'),_s('attribution'),_s('dates'),_s('design'),_s('meaning'),_s('divinatory'),_s('yes_no'),_s('page')))
build_xsource()
build_word_index()
db.commit()
db.execute('VACUUM'); db.close(); 
print('size MB',round(os.path.getsize(OUT)/1e6,1))
