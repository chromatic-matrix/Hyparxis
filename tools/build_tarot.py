"""Tarot of the Golden Serpent images + Golden Dawn (Book T) and Thoth layers for Arcana.
Usage: build_tarot.py <gs_dir> <corpus.db> <tgs_sections.json> <notes.json> <assets_out> <json_out>
Book T (DIV-0037 sibling DIV-0004) is a Golden Dawn document (Mathers, 1890s): public domain, kept verbatim.
Golden Serpent booklet: in copyright -> only our paraphrase (notes.json) + page numbers. Images: the user's own copies, private app."""
import sys, os, re, json, sqlite3, shutil
from PIL import Image
gs_dir, corpus, secs, notes, aout, jout = sys.argv[1:7]
SUITS = ['Wands', 'Cups', 'Swords', 'Pentacles']
NUMW = ['Ace','Two','Three','Four','Five','Six','Seven','Eight','Nine','Ten']
MAJ = ['The Fool','The Magician','The High Priestess','The Empress','The Emperor','The Hierophant','The Lovers','The Chariot',
       'Strength (Fortitude)','The Hermit','Wheel of Fortune','Justice','The Hanged Man','Death','Temperance','The Devil','The Tower',
       'The Star','The Moon','The Sun','The Last Judgment','The World']
ROM = ['0','i','ii','iii','iv','v','vi','vii','viii','ix','x','xi','xii','xiii','xiv','xv','xvi','xvii','xviii','xix','xx','xxi']
COURT = {'king': 'Knight', 'queen': 'Queen', 'prince': 'King', 'princess': 'Page'}   # Book T equivalence
def slug(card): return re.sub(r'[^a-z0-9]+', '_', card.lower()).strip('_')
# ---------- images
os.makedirs(f'{aout}/gs', exist_ok=True)
img = {}
for f in sorted(os.listdir(gs_dir)):
    if not f.endswith('.jpg') or '(1)' in f: continue
    stem = f.split('_by_stalkinghyena')[0].replace('_copy', '')
    t = stem.split('_')
    if t[0] in ROM: card = MAJ[ROM.index(t[0])]
    else:
        t = [w for w in t if w != 'the']
        if t[0] in COURT: card = f"{COURT[t[0]]} of {t[-1].title()}"
        else: card = f"{t[0].title()} of {t[-1].title()}"
    assert card not in img, (card, f)
    out = f'{aout}/gs/{slug(card)}.webp'
    im = Image.open(os.path.join(gs_dir, f)).convert('RGB'); im.save(out, 'WEBP', quality=84, method=6)
    img[card] = f'tarot/gs/{slug(card)}.webp'
assert len(img) == 78, len(img)
pdf = next(f for f in os.listdir(gs_dir) if f.endswith('.pdf')); shutil.copy(os.path.join(gs_dir, pdf), f'{aout}/gs_booklet.pdf')
# ---------- Book T
c = sqlite3.connect(corpus)
pages = c.execute("select page,text from pages where archive_id='ARCHIVE-BOOK-DIV-0004' order by page").fetchall()
lines = []
for p, t in pages:
    for l in t.split('\n'):
        if re.match(r'^(http://www\.private|\d\d/\d\d/\d{4}$|Book T$|Page \d+ of 26$)', l.strip()): continue
        lines.append((p, l))
HEB = [("a'a", 'ע'), ('Sh', 'ש'), ('Ch', 'ח'), ('Tz', 'צ'), ('Th', 'ת'), ('A', 'א'), ('B', 'ב'), ('G', 'ג'), ('D', 'ד'), ('H', 'ה'), ('V', 'ו'),
       ('Z', 'ז'), ('T', 'ט'), ('Y', 'י'), ('K', 'כ'), ('L', 'ל'), ('M', 'מ'), ('N', 'נ'), ('S', 'ס'), ('P', 'פ'), ('Q', 'ק'), ('R', 'ר')]
def heb(m):
    w, out = m.group(1), ''
    while w:
        for a, b in HEB:
            if w.startswith(a): out += b; w = w[len(a):]; break
        else: out += w[0]; w = w[1:]
    return out
def clean(s):
    s = s.replace('GR:Alpha', 'Α').replace('GR:Omega', 'Ω'); s = re.sub(r'HB:([A-Za-z\']+)', heb, s); s = re.sub(r'\s+', ' ', s).replace(' --- ', ' — ').replace('---', '—')
    return s.strip()
heads = [(i, m) for i, (p, l) in enumerate(lines) if (m := re.match(r'^([IVXL]+)\. (.+)$', l.strip()))]
bt = {}
def norm(n):
    n = re.sub(r' or (Torches|Pikes|Spears|Chalices|Coins|Disks|Swords|Cups|Clubs)$', '', n.strip().rstrip('.')).replace(' or Chalices', '').replace('Chalices', 'Cups').replace('Disks or Pentacles','Pentacles').replace('Knave', 'Page')
    return n
end_small = next(i for i, (p, l) in enumerate(lines) if l.startswith('Brief Meanings of Twenty-Two Keys'))
for k, (i, m) in enumerate(heads):
    roman = m.group(1); title = m.group(2).strip()
    if roman in ('I','II','III','IV') and 'ROOT' not in title.upper(): continue
    j = heads[k+1][0] if k + 1 < len(heads) else end_small
    j = min(j, end_small) if i < end_small else j
    nxt = next(q for q in range(i+1, j) if lines[q][1].strip())
    card = norm(lines[nxt][1])
    if not re.match(r'^(Ace|Two|Three|Four|Five|Six|Seven|Eight|Nine|Ten|Page|Knight|Queen|King) of (Wands|Cups|Swords|Pentacles)$', card): continue
    body = clean(' '.join(l for p, l in lines[nxt+1:j]))
    mth = re.search(r'Throne of the Ace of \w+\.', body)
    if mth: body = body[:mth.end()]
    if card.startswith('Ace'): body = body.split(' The Sixteen, or Royal, Cards')[0]
    pg = sorted({p for p, l in lines[i:j]})
    if card in bt: continue
    meaning, seph, angels = body, '', ''
    ms = re.search(r'(Kether|Chokmah|Binah|Chesed|Geburah|Tiphareth|Netzach|Hod|Yesod|Malkuth) of ([^\s.]+)(?: \(([^)]*)\)\.?|\. ([^.]*(?:\.[^.]*?)?)(?= Herein| Therein| The Angels| Ruled))', body)
    if ms:
        seph = ms.group(0); angels = body[ms.end():].strip(); pre = body[:ms.start()].strip()
        md = list(re.finditer(r'[^.]*\b(Decan|Decante|Decanate|symbols|[Aa]bove and below|(Saturn|Jupiter|Mars|Sun|Venus|Mercury|Moon) and (Aries|Taurus|Gemini|Cancer|Leo|Virgo|Libra|Scorpio|Sagittarius|Capricorn|Aquarius|Pisces))\b[^.]*\.', pre))
        meaning = pre[md[-1].end():].strip() if md else pre
        design = pre[:md[-1].end()].strip() if md else ''
    else:
        design = ''
        # courts / aces: traits sentences
        mt = re.search(r'([^.]*—[^.]*\.)(.*?)(If ill dignified[^.]*\.)?', body)
        meaning = ''
        if card.startswith('Ace'):
            ma = re.search(r'It (symbolizes|symbolises|represents) .*$', body); meaning = ma.group(0).split(' The Sixteen')[0] if ma else ''
        else:
            sents = re.split(r'(?<=[.:])\s+(?=[A-Z])', body)
            VIS = r'\b(wears?|holds?|bears?|beneath|crest|attire|hair|figure|chariot|throne|hand|drawn|seated|feet|mantle|armour|wings?|sword|sickle|clouds|altar|horse|steed|rider|helmet|crown|cup|wand|pentacle|sceptre|orb|Feet|Weight|mixture|face)\b'
            ri = next((k for k, x in enumerate(sents) if re.search(r'\b[Rr]ules (from|the|a|over)\b', x)), len(sents))
            k = ri
            while k > 0 and not re.search(VIS, sents[k-1]): k -= 1
            keep = sents[k:ri]
            meaning = ' '.join(keep)
    bt[card] = {'title': title.rstrip('.').replace('THE ', 'The ').title() if title.isupper() else title.rstrip('.'), 'meaning': meaning, 'design': design,
                'sephirah': seph, 'angels': angels, 'text': body, 'page': ', '.join(map(str, pg))}
# brief meanings of the 22 keys (map by content for 8/11)
blk = ' '.join(l for p, l in lines[end_small+1:end_small+60])
blk = re.sub(r'\s+', ' ', blk)
tp = sorted({p for p, l in lines[end_small:end_small+60]})
seq = re.split(r'(?<![\d.])(\d{1,2})\. ', ' ' + blk.split('Princes and Queens shew')[0])
items = {int(seq[k]): seq[k+1].strip() for k in range(1, len(seq) - 1, 2)}
# the scan lists 14-18 as five bare numbers then five meanings
if not items.get(14):
    tail = items.get(18, ''); parts = re.split(r'(?<=\.)\s+(?=[A-Z])', tail)
for n in range(22):
    if n not in items or not items[n]: pass
brief = {}
raw = blk.split('Princes and Queens shew')[0]
m = re.search(r'14\. 15\. 16\. 17\. 18\. (.*?) 19\. ', raw)
if m:
    five = re.split(r'(?<=[.)])\s+(?=(?:Materiality|Ambition|Hope|Dissatisfaction))', m.group(1))
    for n, t in zip(range(14, 19), five): items[n] = t.strip()
for n in range(22):
    card = {8: 'Justice', 11: 'Strength (Fortitude)'}.get(n, MAJ[n])
    t = items.get(n, '').strip()
    if n == 8 and 'justice' not in t.lower(): raise SystemExit('Book T key 8 text unexpected: ' + t)
    brief[card] = {'meaning': clean(t), 'page': ', '.join(map(str, tp))}
# 777 trump titles (CLXXX) and suit titles (CXXXIII-CXXXVI) come from core.sqlite at app time; here only Thoth names.
THOTH_MAJ = ['The Fool','The Magus','The Priestess','The Empress','The Emperor','The Hierophant','The Lovers','The Chariot','Lust','The Hermit',
             'Fortune','Adjustment','The Hanged Man','Death','Art','The Devil','The Tower','The Star','The Moon','The Sun','The Aeon','The Universe']
THOTH_NUM = {8: 'XI', 11: 'VIII'}
THOTH_SMALL = {'Wands': ['Dominion','Virtue','Completion','Strife','Victory','Valour','Swiftness','Strength','Oppression'],
               'Cups': ['Love','Abundance','Luxury','Disappointment','Pleasure','Debauch','Indolence','Happiness','Satiety'],
               'Swords': ['Peace','Sorrow','Truce','Defeat','Science','Futility','Interference','Cruelty','Ruin'],
               'Pentacles': ['Change','Works','Power','Worry','Success','Failure','Prudence','Gain','Wealth']}
TCOURT = {'Knight': 'Knight', 'Queen': 'Queen', 'King': 'Prince', 'Page': 'Princess'}
def thoth(card):
    if card in MAJ:
        n = MAJ.index(card); r = ROM[n].upper(); r = THOTH_NUM.get(n, r)
        return f"{r} {THOTH_MAJ[n]}"
    rank, suit = card.split(' of '); ts = 'Disks' if suit == 'Pentacles' else suit
    if rank == 'Ace': return f'Ace of {ts}'
    if rank in TCOURT: return f'{TCOURT[rank]} of {ts}'
    return f'{rank} of {ts} — {THOTH_SMALL[suit][NUMW.index(rank) - 1]}'
sec = json.load(open(secs)); nt = json.load(open(notes))
deck = MAJ + [f'{r} of {s}' for s in SUITS for r in NUMW + ['Page', 'Knight', 'Queen', 'King']]
out = []
for card in deck:
    s = sec[card]
    g = bt.get(card) or {}
    b = brief.get(card)
    out.append({'card': card, 'image': img[card], 'gs_name': s['gs'], 'gs_subtitle': s['subtitle'], 'gs_page': s['page'], 'gs_note': nt[card],
                'gd_title': g.get('title', ''), 'gd_meaning': (b or g).get('meaning', ''), 'gd_design': g.get('design', ''), 'gd_sephirah': g.get('sephirah', ''),
                'gd_angels': g.get('angels', ''), 'gd_text': g.get('text', ''), 'gd_page': (b or g).get('page', ''), 'thoth': thoth(card)})
missing = [o['card'] for o in out if not o['gd_meaning']]
json.dump(out, open(jout, 'w'), indent=1, ensure_ascii=False)
print(len(out), 'cards; Book T sections', len(bt), '; missing GD meaning:', missing)
