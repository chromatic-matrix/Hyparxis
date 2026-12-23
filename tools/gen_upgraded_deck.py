"""Builds the bundled deck "Golden Serpent, upgraded" (assets/tarot/gsu) from the owner's own upgraded card pictures (private; git-ignored).
Picks: the first file of a card is shown by default, the others are kept as versions. Pictures that were squeezed sideways get their true width back (ratio measured with matching points)."""
import json, glob, os
from PIL import Image
R = '/home/claude/archive/owner_media/flow_in'; OUT = 'arcana/src/main/assets/tarot/gsu'; os.makedirs(OUT, exist_ok=True)
SQUEEZE = dict(nine_of_swords=.745, the_empress=.773, eight_of_wands=.776, the_star=.75, page_of_swords=.875, the_emperor=.745, ace_of_pentacles=.808, king_of_wands=.848, knight_of_cups=.826, two_of_cups=.796,
    ace_of_swords=.745, nine_of_cups=.81, queen_of_wands=.928, eight_of_swords=.745, four_of_pentacles=.89, page_of_pentacles=.747, the_devil=.808, the_sun=.814, five_of_wands=.745, six_of_wands=.803, king_of_pentacles=.83)
ALT = dict(eight_of_swords=('278a3f66', .752), six_of_pentacles=('0c2c186d', 1), two_of_pentacles=('1c1616b9', 1), queen_of_pentacles=('0bfbf419', .846), ten_of_pentacles=('2a60d668', .793), the_moon=('2809d7f2', 1),
    the_high_priestess=('53c30b2e', 1), nine_of_wands=('28c56912', 1), nine_of_swords=('20c3ddc8', .771), king_of_swords=('10c3ae82', 1), ten_of_cups=('4202b7cb', 1), five_of_wands=('4c4f7d82', .781), six_of_wands=('3d54ea23', 1), page_of_wands=('372f815e', 1))
SECOND = {'two_of_pentacles', 'queen_of_pentacles', 'five_of_wands'}          # here the first upgrade is the better one
cards = json.load(open(f'{R}/cards/index.json'))['cards']; assert len(cards) == 78
notes = {x['card']: x for i in (1, 2, 3) for x in json.load(open(f'{R}/cards/result_{i}.json'))}
def put(src, dst, ratio):
    im = Image.open(src).convert('RGB')
    if ratio < .97: im = im.resize((round(im.width / ratio), im.height), Image.LANCZOS)
    im.save(f'{OUT}/{dst}', quality=90, method=6)
j = {}
for c in cards:
    up = (f'{R}/cards/{c}__upgraded.jpg', SQUEEZE.get(c, 1), 'first'); v = [up]
    if c in ALT:
        a = (glob.glob(f'{R}/raw/**/{ALT[c][0]}*', recursive=True)[0], ALT[c][1], 'second'); v = [up, a] if c in SECOND else [a, up]
    n = notes[c]; files = []
    for k, (src, r, which) in enumerate(v):
        f = c + ('' if k == 0 else f'~{k + 1}') + '.webp'; put(src, f, r)
        t = lambda x: x if isinstance(x, str) else '; '.join(map(str, x or []))
        files.append({'file': f, 'note': ('Lettering: ' + t(n['lettering']) + '\nAdded writing: ' + t(n['added_text']) + '\nCounts, before and after: ' + t(n['counts'])) if which == 'first' else ''})
    j[c] = files
json.dump(j, open(f'{OUT}/deck.json', 'w'), ensure_ascii=False)
print(len(j), 'cards', sum(map(len, j.values())), 'pictures', sum(os.path.getsize(p) for p in glob.glob(OUT + '/*')) // 1048576, 'MB')
