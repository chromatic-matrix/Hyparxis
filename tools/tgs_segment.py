"""Split the Tarot of the Golden Serpent booklet (user's copy) into one section per card.
Output: work/tarot/tgs_sections.json  {waite_name: {gs, page, subtitle, text}}"""
import re, json, sys
src, out = sys.argv[1], sys.argv[2]
L = open(src).read().split('\n')
MAJ = ['The Fool','The Magician','The High Priestess','The Empress','The Emperor','The Hierophant','The Lovers','The Chariot',
       'Strength (Fortitude)','The Hermit','Wheel of Fortune','Justice','The Hanged Man','Death','Temperance','The Devil','The Tower',
       'The Star','The Moon','The Sun','The Last Judgment','The World']
ROM = ['0','I','II','III','IV','V','VI','VII','VIII','IX','X','XI','XII','XIII','XIV','XV','XVI','XVII','XVIII','XIX','XX','XXI']
NUM = {'2':'Two','3':'Three','4':'Four','5':'Five','6':'Six','7':'Seven','8':'Eight','9':'Nine','10':'Ten'}
# Book T / Golden Serpent court -> Waite court (Book T: the mounted King is the Waite Knight; Prince = Waite King; Princess = Page)
starts = []  # (line, waite, gs)
for i, l in enumerate(L):
    s = l.strip()
    m = re.fullmatch(r'(0|[IVXL]+) (THE .+|STRENGTH|JUSTICE|DEATH|TEMPERANCE)', s)
    if m and m.group(1) in ROM and i < 700:
        k = ROM.index(m.group(1)); starts.append((i, MAJ[k], ROM[k] + ' ' + m.group(2).title())); continue
    m = re.fullmatch(r'THE ACE OF (WANDS|CUPS|SWORDS|PENTACLES)', s)
    if m: starts.append((i, f'Ace of {m.group(1).title()}', s.title())); continue
    m = re.fullmatch(r'(\d+) OF (WANDS|CUPS|SWORDS|PENTACLES)', s)
    if m: starts.append((i, f'{NUM[m.group(1)]} of {m.group(2).title()}', s.title())); continue
    m = re.fullmatch(r'(KING|QUEEN|PRINCE|PRINCESS) OF (WANDS|CUPS|SWORDS|PENTACLES)', s)
    if m and i > 1600: starts.append((i, None, s.title()))
def find(txt): return next(i for i, l in enumerate(L) if txt in l)
extra = [(find('The Hermit is in Plato’s Cave'), 'The Hermit', 'IX The Hermit'),
         (find('“The Hand of God”'), 'Two of Wands', '2 Of Wands'),
         (find('“The Flower of Fire”'), 'Three of Wands', '3 Of Wands'),
         (find('“The Triad”'), 'Three of Pentacles', '3 Of Pentacles'),
         (find('The King holds his Pentacle which'), None, 'King Of Pentacles')]
stops = [find('ADDITIONAL NOTES ON THE ACES'), find('THE COURT CARDS'), find('THE MINOR ARCANA')]
starts = sorted(starts + extra)
res = {}
for n, (i, w, gs) in enumerate(starts):
    j = min([x for x in [s[0] for s in starts[n+1:]] + stops if x > i] + [len(L)])
    body = [l for l in L[i+1:j] if not l.startswith('<<<P')] if w != 'The Hermit' and gs != 'King Of Pentacles' and not gs.startswith(('2 Of Wands','3 Of')) else [l for l in L[i:j] if not l.startswith('<<<P')]
    page = max(int(m.group(1)) for k, l in enumerate(L[:i+1]) if (m := re.match(r'<<<P(\d+)>>>', l)))
    text = re.sub(r'\s+', ' ', ' '.join(body)).strip()
    sub = re.match(r'^“([^”]{2,60})”', text)
    gsn = gs.replace(' Of ', ' of ').replace('Judgment', 'Judgment')
    if w is None:  # court
        rank, suit = gs.split(' Of ')
        w = {'King': 'Knight', 'Queen': 'Queen', 'Prince': 'King', 'Princess': 'Page'}[rank] + ' of ' + suit.title()
    res[w] = {'gs': gsn, 'page': page, 'subtitle': sub.group(1).strip(' .') if sub else '', 'text': text}
json.dump(res, open(out, 'w'), indent=1, ensure_ascii=False)
print(len(res), sorted(set(MAJ) - set(res)))
