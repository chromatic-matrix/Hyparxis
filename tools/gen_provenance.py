"""When each idea or technique first appears, and who is said to have taken it from whom: from Campion, A History of Western Astrology vol. I (record M24AST-250).
A borrowing claim keeps its status as the record gives it (attested, the author's judgment, disputed, rejected). Usage: gen_provenance.py <records dir> <out json>"""
import json, re, sys
rec, out = sys.argv[1:3]; d = json.load(open(f'{rec}/ARCHIVE-BOOK-M24AST-250.json'))
def s(v): return re.sub(r'\s+', ' ', str(v or '')).strip()
THEMES = [('Omens and sky-watching', r'omen|enuma|eclipse|notch|calendar|solstice|megalith|stonehenge|alignment'), ('The zodiac and the signs', r'zodiac|sign|constellation|mul\.?apin|ecliptic'), ('Planets and the week', r'planet|week|venus tablet|chaldean order|day'),
    ('Horoscopes and houses', r'horoscop|birth chart|nativity|house|ascendant|lot|exaltation|dignit|aspect'), ('Decans and Egypt', r'decan|egypt|sothis|sirius|hermes|hermetic'), ('The soul and the spheres', r'soul|sphere|ascent|descent|plato|timaeus|mithra|gnostic|fate'),
    ('Astral magic and medicine', r'magic|amulet|papyri|talisman|ritual|medicine|melothesia|incantation'), ('Philosophy and critics', r'stoic|aristotle|ptolemy|cicero|carneades|sceptic|augustine|christian|church')]
def themes(t): return [n for n, rx in THEMES if re.search(rx, t, re.I)] or ['Other']
def year(w):
    """A number to sort by: negative for BCE. Only for ordering the river; the printed wording is what is shown."""
    w = s(w).lower().replace(',', ''); m = re.search(r'(\d+)(?:st|nd|rd|th)? (?:century|cent\.?)\s*(bce|bc|ce|ad)?', w)
    if m: c = int(m.group(1)); return -(c * 100 - 50) if (m.group(2) or ('bce' if 'bce' in w or ' bc' in w else '')).startswith('b') else c * 100 - 50
    W = {'first': 1, 'second': 2, 'third': 3, 'fourth': 4, 'fifth': 5, 'sixth': 6, 'seventh': 7, 'eighth': 8, 'ninth': 9, 'tenth': 10}
    m = re.search(r'(first|second|third|fourth|fifth|sixth|seventh|eighth|ninth|tenth) (millennium|century)', w)
    if m: span = 1000 if m.group(2) == 'millennium' else 100; v = W[m.group(1)] * span - span // 2; return -v if re.search(r'\bbce?\b', w) else v
    m = re.search(r'(\d+)\s*(?:-|–|to)?\s*\d*\s*(bce|bc|ce|ad)?', w)
    if not m: return None
    n = int(m.group(1)); era = m.group(2) or ('bce' if re.search(r'\bbce?\b', w) else 'ce'); return -n if era.startswith('b') else n
tl = [{'when': s(x.get('when')), 'where': s(x.get('where')), 'what': s(x.get('what')), 'src': s(x.get('source_named')), 'pg': s(x.get('page')), 'y': year(x.get('when')), 'th': themes(s(x.get('what')))} for x in d.get('timeline') or [] if isinstance(x, dict) and s(x.get('what'))]
last = -400000
for x in tl:   # a date the reckoner cannot read keeps its place in the book's own order
    if x['y'] is None: x['y'] = last + 0.5
    last = x['y']
tl.sort(key=lambda x: x['y'])
bo = [{'claim': s(x.get('claim')), 'status': s(x.get('status')), 'who': s(x.get('scholars')), 'pg': s(x.get('page')), 'th': themes(s(x.get('claim')))} for x in d.get('borrowings') or [] if isinstance(x, dict) and s(x.get('claim'))]
json.dump({'book': 'Nicholas Campion, A History of Western Astrology, vol. I: The Ancient World', 'themes': [n for n, _ in THEMES] + ['Other'], 'timeline': tl, 'borrowings': bo}, open(out, 'w'), ensure_ascii=False, separators=(',', ':'))
import collections; print(len(tl), 'moments', len(bo), 'claims', collections.Counter(t for x in tl for t in x['th']).most_common(9)); print([(x['when'], x['y']) for x in tl[:4] + tl[-3:]])
