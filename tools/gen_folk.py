"""Old lore from Grimm's Teutonic Mythology, vols 1-4 (Stallybrass; public domain): superstitions, charms, customs, herb and stone lore.
Owner, 24 Dec 2026: "lore only". Everything here is what the book reports people believed or did; nothing is offered as a reading or a remedy.
Usage: gen_folk.py <records dir> <out json>"""
import json, re, sys
rec, out = sys.argv[1:3]
VOL = {'M24MYT-284': 'Grimm, Teutonic Mythology vol. 1', 'M24MYT-288': 'Grimm, Teutonic Mythology vol. 2', 'M24MYT-280': 'Grimm, Teutonic Mythology vol. 3', 'M24MYT-301': 'Grimm, Teutonic Mythology vol. 4'}
FLAGS = {'A': 'animal cruelty or killing', 'S': 'sacrifice', 'C': 'curse or harm to persons', 'M': 'medicinal or ingestion hazard', 'H': 'ingestion harm', 'K': 'child hazard', 'X': 'adult', 'D': 'death or human remains', 'P': 'preparation withheld'}
# Fixed feasts named in the lore: (label, month, day from, month, day to, words that mark a row as belonging to it)
SEASONS = [('Christmas Eve and Christmas', 12, 24, 12, 26, r'christmas|yule|christ-?night|holy night|christ eve'), ('The Twelve Nights', 12, 25, 1, 6, r'twelve nights|twelves|twelfth|zwolften|between christmas and'),
    ('New Year', 12, 31, 1, 1, r'new[- ]year|sylvester|silvester'), ('Epiphany, Twelfth Day', 1, 5, 1, 6, r'epiphany|twelfth[- ]day|three kings|berhta|perchta'), ('Candlemas', 2, 1, 2, 2, r'candlemas'),
    ('Walburga and May Day', 4, 30, 5, 1, r'walburg|walpurg|may[- ]day|first of may|may eve'), ('St John, Midsummer', 6, 23, 6, 24, r"st\.? john|midsummer|john's (day|eve|night)|johannis"),
    ('Michaelmas', 9, 28, 9, 29, r'michaelmas|st\.? michael'), ('All Saints and All Souls', 10, 31, 11, 2, r'all[- ]saints|all[- ]souls|hallow'), ('Martinmas', 11, 10, 11, 11, r'martinmas|st\.? martin'),
    ('St Andrew', 11, 29, 11, 30, r'st\.? andrew|andrew.s (eve|night|day)'), ('St Thomas', 12, 20, 12, 21, r'st\.? thomas|thomas.s (eve|night|day)')]
def s(v): return re.sub(r'\s+', ' ', str(v or '')).strip()
def lst(v): return [s(x) for x in v] if isinstance(v, list) else ([s(v)] if s(v) else [])
def season(text): return [i for i, x in enumerate(SEASONS) if re.search(x[5], text, re.I)]
sup, charms, herbs, customs = [], [], [], []
for b, title in VOL.items():
    try: d = json.load(open(f'{rec}/ARCHIVE-BOOK-{b}.json'))
    except Exception: continue
    for t in d.get('tables') or []:
        if not isinstance(t, dict) or not re.search(r'superstition', s(t.get('name') or t.get('title')), re.I): continue
        src = re.sub(r'^Superstitions?\s*[A-Z]?\.?\d*:?\s*', '', s(t.get('name') or t.get('title')))
        for r in t.get('rows') or []:
            if not isinstance(r, list) or len(r) < 3 or not s(r[2]): continue
            fl = [FLAGS[c] for c in s(r[3]) if c in FLAGS] if len(r) > 3 else []
            sup.append({'no': s(r[0]), 'pg': s(r[1]), 't': s(r[2]), 'src': src, 'fl': fl, 'b': b, 'se': season(s(r[2]))})
    for k in ('spells', 'rituals'):
        for x in d.get(k) or []:
            if not isinstance(x, dict) or not s(x.get('name')): continue
            words = lst(x.get('spoken') or x.get('words')); steps = lst(x.get('steps'))
            flag = '; '.join(v for v in [s(x.get('ethics_flag')), s(x.get('hazard')), s(x.get('flag'))] if v and v.lower() not in ('none', 'false', '[]'))
            charms.append({'n': s(x['name']), 'for': s(x.get('purpose_category') or x.get('purpose') or x.get('category')), 'w': words, 'st': steps, 'tm': s(x.get('timing')), 'pg': s(x.get('page') or x.get('pages')), 'b': b, 'fl': flag,
                           'ws': s(x.get('words_status')), 'se': season(s(x.get('name')) + ' ' + s(x.get('timing')) + ' ' + ' '.join(steps))})
    for x in d.get('herbs_stones') or []:
        if isinstance(x, dict) and s(x.get('name')): herbs.append({'n': s(x['name']), 'k': s(x.get('kind')), 'o': s(x.get('other_names')), 't': s(x.get('beliefs')), 'pg': s(x.get('page') or x.get('pages')), 'b': b, 'fl': s(x.get('hazard') or x.get('flag'))})
    for x in d.get('customs') or []:
        if isinstance(x, dict) and s(x.get('name')): customs.append({'n': s(x['name']), 'k': s(x.get('type')), 't': s(x.get('account')), 'pg': s(x.get('page') or x.get('pages')), 'b': b, 'fl': s(x.get('ethics_flag') or x.get('flag') or x.get('hazard')), 'se': season(s(x.get('name')) + ' ' + s(x.get('account')))})
json.dump({'books': VOL, 'seasons': [list(x[:5]) for x in SEASONS], 'superstitions': sup, 'charms': charms, 'herbs': herbs, 'customs': customs}, open(out, 'w'), ensure_ascii=False, separators=(',', ':'))
import collections
print(len(sup), 'superstitions', len(charms), 'charms', len(herbs), 'herbs and stones', len(customs), 'customs; by season:', collections.Counter(SEASONS[i][0] for r in sup + charms + customs for i in r['se']).most_common(13))
