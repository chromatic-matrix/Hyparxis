"""Every line about each tarot card in every mined book -> core/build-assets/tarot_evidence.json. usage: python3 -I tools/gen_tarot_evidence.py <core.sqlite> <records dir> <out.json>
Row: [book index, field, text, page]. Fields: meaning, reversed, image, title, number, letter, planet or sign, element, tree, angel, timing, yes or no, link (another system's thing tied to the card), more.
Nothing is written here that is not in a book; a page is given for every row that has one."""
import sqlite3, sys, json, re, glob, collections
db, recs, out = sys.argv[1:4]; c = sqlite3.connect(db)
auth = {}
for f in glob.glob(recs + '/*.json'):
    try: d = json.load(open(f))
    except Exception: continue
    b = d.get('book') if isinstance(d.get('book'), dict) else d; a = b.get('author') or b.get('authors') or d.get('author') or ''; auth[re.sub(r'(\.v\d+|-P\d+)$', '', f.split('/')[-1][:-5])] = ', '.join(a) if isinstance(a, list) else str(a)
cards = [r[0] for r in c.execute('select card from tarot order by rowid')]; assert len(cards) == 78
ALT = {'Strength (Fortitude)': ['Strength', 'Fortitude', 'Lust'], 'The Last Judgment': ['Judgement', 'Judgment', 'The Last Judgement', 'Last Judgement', 'The Aeon', 'The Judgement'], 'The World': ['The Universe', 'Universe', 'World'], 'The Magician': ['The Magus', 'Magus', 'Magician', 'The Juggler', 'Juggler'], 'Temperance': ['Art'],
       'Wheel of Fortune': ['Fortune', 'The Wheel of Fortune', 'Wheel'], 'Justice': ['Adjustment'], 'The High Priestess': ['The Priestess', 'High Priestess', 'Priestess'], 'The Tower': ['The House of God', 'Tower', 'The Blasted Tower'], 'The Lovers': ['The Lover', 'Lovers'], 'The Hanged Man': ['Hanged Man'], 'The Hierophant': ['The Pope', 'Hierophant']}
COURT = {'Page': ['Page', 'Princess', 'Knave'], 'Knight': ['Knight'], 'Queen': ['Queen'], 'King': ['King', 'Prince']}
SUIT = {'Pentacles': ['Pentacles', 'Disks', 'Coins', 'Discs'], 'Wands': ['Wands'], 'Cups': ['Cups'], 'Swords': ['Swords']}
NUM = {'Ace': '1', 'Two': '2', 'Three': '3', 'Four': '4', 'Five': '5', 'Six': '6', 'Seven': '7', 'Eight': '8', 'Nine': '9', 'Ten': '10'}
def aliases(card):
    m = re.match(r'(\w+) of (\w+)$', card)
    if m and m[2] in SUIT: ranks = COURT.get(m[1]) or [m[1], NUM[m[1]]]; return [f'{r} of {s}' for r in ranks for s in SUIT[m[2]]]
    a = [card] + ALT.get(card, []); return list(dict.fromkeys(a + [x[4:] for x in a if x.startswith('The ')]))
SKIP = re.compile(r'^(card name|card|arcanum|suit|rank|row|column|column title|table|status|list|part|key scale)\s*:', re.I)
books, ix = [], {}
SHORT = {'ARCHIVE-BOOK-DIV-0037': 'Waite, The Pictorial Key to the Tarot', 'ARCHIVE-UPLD-2026E-01': 'Crowley, The Book of Thoth', 'ARCHIVE-UPLD-2026E-03': 'Wen, Thoth Tarot Card Meanings', 'BOOK-T': 'Golden Dawn, Book T', 'GS': 'Tarot of the Golden Serpent, booklet'}
TRAD = {'ARCHIVE-BOOK-DIV-0037': 'Waite', 'ARCHIVE-UPLD-2026E-01': 'Thoth', 'ARCHIVE-UPLD-2026E-03': 'Thoth', 'BOOK-T': 'Golden Dawn', 'GS': 'Golden Serpent', 'ARCHIVE-BOOK-GDQ-0418': 'Golden Dawn, modern', 'ARCHIVE-BOOK-DIV-0033': 'Modern reader', 'ARCHIVE-BOOK-DIV-0014': 'Case (B.O.T.A.)', 'ARCHIVE-BOOK-REF-0009': 'Picard (French)', 'ARCHIVE-BOOK-PLM-0001': 'Decans', 'ARCHIVE-BOOK-DRM-0021': 'Golden Dawn, modern'}
def bk(aid, work=''):
    aid = re.sub(r'(\.v\d+|-P\d+)$', '', aid)
    if aid not in ix:
        a = re.sub(r'\s*\(.*', '', auth.get(aid, '')).strip(); a = '' if re.search(r'compiler|unknown|anon|not stated|AHYH', a, re.I) else a; t = re.sub(r'\s*\(.*', '', work).split(':')[0].strip(); sn = a.split(',')[0].split(' and ')[0].split(' & ')[0].split(';')[0].split(' ')[-1] if a else ''
        ix[aid] = len(books); books.append({'id': aid, 't': SHORT.get(aid) or (f'{sn}, {t}' if sn and len(sn) > 2 and sn.lower() not in t.lower() else t), 'tr': TRAD.get(aid, '')})
    return ix[aid]
E = {k: [] for k in cards}; seen = {k: set() for k in cards}
def add(card, b, field, text, page):
    t = re.sub(r'\s+', ' ', str(text or '')).strip(' ;'); t = re.sub(r'\s*notes: Author: ([^.(]+?)(\s*\((?:essay|Essay)[^)]*\))?\.', r' (\1)', t)
    if re.match(r'(not stated|none|n/a)\b', t, re.I): return
    if len(t) < 2 or (b, field, t.lower()[:90]) in seen[card]: return
    seen[card].add((b, field, t.lower()[:90])); E[card].append([b, field, t[:1100], str(page or '')])
for r in c.execute('select card,design,up,rev,add_up,add_rev,pages from tarot').fetchall():
    b = bk('ARCHIVE-BOOK-DIV-0037'); k, de, up, rv, au, ar, pg = r
    for f, t in (('meaning', up), ('meaning', au), ('reversed', rv), ('reversed', ar), ('image', de)): add(k, b, f, t, pg)
cols = [x[1] for x in c.execute('pragma table_info(tarot_alt)')]
for r in c.execute('select * from tarot_alt').fetchall():
    d = dict(zip(cols, r)); k = d['card']
    if k not in E: continue
    b = bk('BOOK-T'); 
    for f, n in (('title', 'gd_title'), ('meaning', 'gd_meaning'), ('image', 'gd_design'), ('tree', 'gd_sephirah'), ('angel', 'gd_angels')): add(k, b, f, d.get(n), d.get('gd_page'))
    b = bk('GS'); add(k, b, 'title', d.get('gs_subtitle'), d.get('gs_page')); add(k, b, 'meaning', d.get('gs_note'), d.get('gs_page'))
    if d.get('thoth'): add(k, bk('ARCHIVE-UPLD-2026E-01'), 'title', d['thoth'], '')
for r in c.execute('select card,source_id,title,number,letter,attribution,dates,design,meaning,divinatory,yes_no,page from tarot_source').fetchall():
    k, sid, ti, nu, le, at, da, de, me, dv, yn, pg = r
    if k in E:
        b = bk(sid)
        for f, t in (('title', ti), ('number', nu), ('letter', le), ('planet or sign', at), ('timing', da), ('image', de), ('meaning', me), ('meaning', 'In divination: ' + dv if dv else ''), ('yes or no', yn)): add(k, b, f, t, pg)
def field(key, name):
    k = key.lower()
    if 'revers' in k: return 'reversed'
    if re.search(r'meaning|divinat|keyword|interpret|message', k): return 'meaning'
    if re.search(r'image|design|picture|descript', k): return 'image'
    if re.search(r'title|golden_dawn', k): return 'title'
    if 'colour' in k or 'color' in k: return 'more'
    if re.search(r'angel|genius', k): return 'angel'
    if re.search(r'gematria|value', k): return 'more'
    if re.search(r'hebrew|letter', k): return 'letter'
    if re.search(r'planet|zodiac|sign|astrolog|decan', k): return 'planet or sign'
    if re.search(r'element', k): return 'element'
    if re.search(r'sephir|path|tree', k): return 'tree'
    if re.search(r'angel|genius', k): return 'angel'
    if re.search(r'number|key no', k): return 'number'
    return 'more'
DROP = {'ARCHIVE-BOOK-DIV-0037', 'ARCHIVE-UPLD-2026E-01'}                      # their full texts are already above
rows = c.execute("select b.archive_id,b.work,i.name,i.text,i.page from mined_item i join mined_book b on b.book=i.book where i.kind='correspondence' and (i.name like '%of %' or i.name like '%arot%' or i.text like '%arot%' or i.text like '% of Wands%' or i.text like '% of Cups%' or i.text like '% of Swords%' or i.text like '% of Pentacles%' or i.text like '% of Disks%')").fetchall()
al = {k: aliases(k) for k in cards}; minor = {k for k in cards if re.search(r' of (Wands|Cups|Swords|Pentacles)$', k)}
nameix = collections.defaultdict(list)
for k in cards:
    for a in al[k]: nameix[a.lower()].append(k)
rx = {k: re.compile(r'(?<![\w-])(' + '|'.join(re.escape(a) for a in sorted((x for x in al[k] if k in minor or len(x) > 4 and x not in ('Fortune', 'World', 'Wheel', 'Tower', 'Lovers')), key=len, reverse=True)) + r')(?![\w-])') for k in cards}
n = 0
for aid, work, name, text, page in rows:
    a0 = re.sub(r'(\.v\d+|-P\d+)$', '', aid); nm = re.sub(r'^(Tarot( trump| key| card)?|Minor arcanum|Major arcanum|Trump|Atu|Key)\s*[:\d]*\s*', '', name or '').strip(); isT = nm != (name or '').strip()
    core = re.sub(r'\s*(\(|- |: ).*$', '', nm).strip(); lines = [l for l in (text or '').split('\n') if l.strip() and not SKIP.match(l.strip())]; body = ' '.join(lines)
    hit = [k for k in nameix.get(core.lower(), []) if k in minor or isT or 'arot' in (text or '')]
    if hit and body:
        if a0 in DROP: continue
        key, _, val = body.partition(': '); key, val = (key, val) if val and len(key) < 90 else ('', body)
        for k in hit: add(k, bk(aid, work), field(key, nm), ('' if core.lower() in (k.lower(), 'strength', 'judgement', 'judgment') else f'(as {core}) ') + (f'{key}: ' if key and field(key, nm) == 'more' else '') + val, page); n += 1
        continue
    if a0 in DROP or not body or len(body) > 420 or 'arot' not in (text or '') + (name or '') and not re.search(r' of (Wands|Cups|Swords|Pentacles|Disks)', body): continue
    ks = [k for k in cards if rx[k].search(body)]
    if 1 <= len(ks) <= 3:
        for k in ks: add(k, bk(aid, work), 'link', f'{name}: {body}', page); n += 1
order = ['title', 'number', 'letter', 'planet or sign', 'element', 'tree', 'angel', 'timing', 'meaning', 'reversed', 'yes or no', 'image', 'link', 'more']
for k in cards: E[k].sort(key=lambda r: (order.index(r[1]), r[0]))
# ---- where the books give different facts for the same thing (letters, signs and planets, numbers, elements, titles); values are read from the rows, nothing is decided here
SIG = ['Aries', 'Taurus', 'Gemini', 'Cancer', 'Leo', 'Virgo', 'Libra', 'Scorpio', 'Sagittarius', 'Capricorn', 'Aquarius', 'Pisces']; PLA = ['Saturn', 'Jupiter', 'Mars', 'Sun', 'Venus', 'Mercury', 'Moon']
LET = {'Aleph': 'Aleph', 'Beth': 'Beth', 'Gimel': 'Gimel', 'Daleth': 'Daleth', 'He': 'Heh', 'Heh': 'Heh', 'Hé': 'Heh', 'Vau': 'Vav', 'Vav': 'Vav', 'Zain': 'Zayin', 'Zayin': 'Zayin', 'Cheth': 'Cheth', 'Chet': 'Cheth', 'Teth': 'Teth', 'Yod': 'Yod', 'Kaph': 'Kaph', 'Caph': 'Kaph', 'Lamed': 'Lamed', 'Mem': 'Mem', 'Nun': 'Nun', 'Samekh': 'Samekh', 'Samech': 'Samekh', 'Ayin': 'Ayin', 'Ain': 'Ayin', 'Pe': 'Peh', 'Peh': 'Peh', 'Tzaddi': 'Tzaddi', 'Tzaddei': 'Tzaddi', 'Qoph': 'Qoph', 'Resh': 'Resh', 'Shin': 'Shin', 'Sheen': 'Shin', 'Tau': 'Tav', 'Tav': 'Tav'}
ROM = {'I': 1, 'V': 5, 'X': 10}
def rom(x): v = [ROM[ch] for ch in x]; return str(sum(-a if i + 1 < len(v) and a < v[i + 1] else a for i, a in enumerate(v)))
def facts(k, r):
    b, f, t, p = r; major = k not in minor; o = []
    if major and (f == 'letter' or (f == 'link' and re.search(r'letter|\bPath\b|Key Scale', t[:60]))):
        m = re.search(r'\b(' + '|'.join(sorted(LET, key=len, reverse=True)) + r')\b', t[:70]); 
        if m: o.append(('Hebrew letter', LET[m[1]]))
    if major and f in ('number', 'link', 'title'):
        m = re.search(r'\b(\d{1,2}|[IVX]{1,5})[ ,.:-]{1,3}(?:the )?(?:' + '|'.join(re.escape(a) for a in al[k]) + r')\b', t) or (re.match(r'(?:Atu )?(\d{1,2}|[IVX]{1,5})\b(?!:)', t) if f == 'number' else None)
        if m: o.append(('Number', m[1] if m[1].isdigit() else rom(m[1])))
    if major and (f == 'planet or sign' and len(t) < 160 or f == 'link' and re.match('(' + '|'.join(SIG + PLA) + r')\b(?! (I|II|III)\b)', t)):
        m = re.match(r'(?:\(as [^)]*\) )?(?:the )?(?:Air|Water|Fire|Earth|Spirit|' + '|'.join(SIG + PLA) + r')\b', t); 
        if m: o.append(('Sign, planet or element', m[0].split(') ')[-1].replace('the ', '')))
    if k in minor and not re.match(r'(Page|Knight|Queen|King|Ace)', k) and f in ('planet or sign', 'timing', 'link', 'title'):
        m = re.search(r'\b(' + '|'.join(PLA) + r') in (' + '|'.join(SIG) + r')\b', t)
        if m: o.append(('Decan', f'{m[1]} in {m[2]}'))
    if re.match(r'(Page|Knight|Queen|King)', k) and f in ('planet or sign', 'element', 'tree', 'meaning', 'more'):
        m = re.search(r'\b(Fire|Water|Air|Earth)(?:y part)? of (Fire|Water|Air|Earth)\b', t)
        if m: o.append(('Part of the element', f'{m[1]} of {m[2]}'))
        elif re.match(r'(Airy|Fiery|Watery|Earthy) part of', t): o.append(('Part of the element', {'Ai': 'Air', 'Fi': 'Fire', 'Wa': 'Water', 'Ea': 'Earth'}[t[:2]] + ' of ' + t.split()[3].strip('(,')))
        m = re.search(r'\(as (\w+) of', t)
    return o
D = {}
for k in cards:
    g = collections.OrderedDict()
    for i, r in enumerate(E[k]):
        for w, v in facts(k, r): g.setdefault(w, collections.OrderedDict()).setdefault(v, []).append(i)
    D[k] = [[w, [[v, ii] for v, ii in vs.items()]] for w, vs in g.items() if len(vs) > 1]
json.dump({'books': books, 'cards': E, 'differ': D}, open(out, 'w'), ensure_ascii=False, separators=(',', ':'))
cnt = [len(v) for v in E.values()]; nb = [len({r[0] for r in v}) for v in E.values()]; print(sum(bool(v) for v in D.values()), 'cards with a difference;', len(books), 'books', sum(cnt), 'rows; per card', min(cnt), max(cnt), 'books per card', min(nb), max(nb))
if __name__ == '__main__' and len(sys.argv) > 4:
    for k in sys.argv[4:]:
        print('\n==', k, json.dumps(D[k], ensure_ascii=False)[:600])
        for b, f, t, p in E[k]: print(f'  [{books[b]["t"][:46]}] {f}: {t[:150]} | {p[:20]}')
