"""Second set from Swart, Immediate Magic Part 1, ch. 4: ten more hexagrams, the love hexagram by the book's stated rule, the word square and the two Taftafyah plates. Letters read on enlarged page images."""
import json, cv2, zipfile, subprocess, sys, numpy as np
from PIL import Image, ImageDraw, ImageFont
src = open('/home/claude/magnum/tools/hfgen/living_hexagrams.py').read(); a = src.index('H = [('); b = src.index('H = [(a,'); w0 = src.index('WAY = ['); 
import glob, math
exec(src[w0:src.index("z = '/home/claude/ship")])
H2 = [('Metatron','מטטרון','The six letters of the archangel\'s name','Special and unique protection','262','The interlaced triangles are called his symbol.'),
 ('I wait for your salvation','לקילסי','First letters of Genesis 49:18 in Hebrew and in the Aramaic Targum','Divine help and protection against harmful forces','269','Close by saying the six word orders of the verse in a low voice.'),
 ('Isaac dwelt in Gerar','ויבביו','First letters of three words of Genesis 26:6, forward and back','Against slander and gossip','271','Close with the Name Tzurtak; Shadai Tzurtak is then the key word.'),
 ('Like stubble before the wind','אשככלר','First letters of Psalm 83:14','Protection of yourself and those you love in war or unrest','275',''),
 ('Peace to all that is yours','ולכאלש','From 1 Samuel 25:6','To bring peace, first within and then around you','276-277','Not meant to be worn without end: change it as your need changes.'),
 ('Yabka','יבקקבי','First letters of Psalm 20:10, forward and back','Immediate support in a time of crisis','283',''),
 ('I am the one who heals you','אירריא','First letters of three words of Exodus 15:26, forward and back','To keep good health','289','A prayer beside a doctor\'s care, not in place of it.'),
 ('Remember the word','זדלעאי','First letters of Psalm 119:49','Learning, study and research','293',''),
 ('The preparations of the heart','לריוימ','Taken in the main from Proverbs 16:1','A strong memory; the author says he has used it himself','294-295',''),
 ('Ohav, love','אהבבהא','The three letters of the word for love, forward and back','To open yourself to love','299','The drawing falls on a page missing from your copy: the letters are placed by the rule the book states. The book also gives a call to sway one named person; that is the book\'s, not advised here.')]
S6 = ['לישועתך קויתי יהוה','לישועתך יהוה קויתי','קויתי לישועתך יהוה','קויתי יהוה לישועתך','יהוה לישועתך קויתי','יהוה קויתי לישועתך']
P1 = ['טפטפיה',' אגלא ','  יה  ','  וה  ',' אלגא ','היפטפט']; P2 = ['ט    ה','פא  אי','טגיהלפ','פלוהגט','יא  אפ','ה    ט']
def words(L):
    k = 2; Z = S * k; m = Image.new('L', (Z, Z), 0); d = ImageDraw.Draw(m); f = ImageFont.truetype(HF, 66 * k); h = 88 * k; y0 = Z / 2 - 3 * h; W_ = 600 * k
    d.rectangle([Z / 2 - W_ / 2 - 16 * k, y0 - 8 * k, Z / 2 + W_ / 2 + 16 * k, y0 + 6 * h + 8 * k], outline=255, width=6 * k)
    for r, t in enumerate(L):
        n = sum(d.textlength(g, font=f) for g in t if g != ' '); gap = (W_ - 20 * k - n) / 2 if (W_ - 20 * k - n) / 2 < 60 * k else 60 * k; tot = n + 2 * gap; x = Z / 2 + tot / 2; sc = y0 + r * h + h / 2; bb = d.textbbox((0, 0), 'ה', font=f)
        assert tot <= W_, (tot, W_)
        for g in t:
            if g == ' ': x -= gap; continue
            x -= d.textlength(g, font=f); d.text((x, sc - (bb[1] + bb[3]) / 2), g, font=f, fill=255)
    return np.array(m.resize((S, S), Image.LANCZOS)).astype(np.float32) / 255
def plate(L):
    k = 2; Z = S * k; m = Image.new('L', (Z, Z), 0); d = ImageDraw.Draw(m); q = 92 * k; f = ImageFont.truetype(HF, 64 * k); o = Z / 2 - 3 * q
    for r, t in enumerate(L):
        for j, g in enumerate(t):   # first letter at the right
            if g == ' ': continue
            x = o + (5 - j) * q; y = o + r * q; d.rectangle([x, y, x + q, y + q], outline=255, width=5 * k); bb = d.textbbox((0, 0), g, font=f); d.text((x + q / 2 - (bb[0] + bb[2]) / 2, y + q / 2 - (bb[1] + bb[3]) / 2), g, font=f, fill=255)
    return np.array(m.resize((S, S), Image.LANCZOS)).astype(np.float32) / 255
ITEMS = [(n, mask(l), use, s_, pg, nt, ' '.join(l) + ' (top, upper right, upper left, lower right, lower left, foot)') for n, l, s_, use, pg, nt in H2]
ITEMS += [('Word square of Genesis 49:18', words(S6), 'Against harmful forces, worn when most open to them, as at night', 'The three words in their six orders', '270', 'The book has it on clean parchment, tied to the left forearm; Genesis 28:12 is said seven times after. Gold is our choice.', ' / '.join(S6)),
 ('Taftafyah and Agala\'a, first plate', plate(P1), 'To trace and pronounce for protection', 'Taftafyah and Agala\'a woven round the Name', '264-265', 'The first of two patterns of one practice: traced across the rows.', ' / '.join(x.strip() for x in P1)),
 ('Taftafyah and Agala\'a, second plate', plate(P2), 'To trace and pronounce for protection', 'The same letters turned upright', '265', 'The second pattern: traced down on the right, then the Name in the middle, then up on the left; closed with Baruch Shem.', ' / '.join(P2))]
z = '/home/claude/ship/Hyparxis-pack-living-amulets-2-1.zip'; o = zipfile.ZipFile(z, 'w'); P = {}; A = {}; n = t = 0; T = []; pid = 'living-amulets-2'
for i, (nm, mk, use, sr, pg, nt, le) in enumerate(ITEMS, 1):
    im = cut(B.copy(), mk); k = f'la_{i:02d}'; T.append(cv2.resize(im[250:1310, 250:1310], (330, 330), interpolation=cv2.INTER_AREA))
    for p, x, q in (('art/flow', cv2.resize(im, (480, 480), interpolation=cv2.INTER_AREA), 84), ('art_hi', im, 90)): b_ = cv2.imencode('.webp', x, [cv2.IMWRITE_WEBP_QUALITY, q])[1].tobytes(); o.writestr(f'{p}/{k}.webp', b_); n += 1; t += len(b_)
    P[k] = dict(path=f'flow/{k}.webp', set='lh', caption=nm, source_work=W, source_page=pg, stream='', source_line=W, w=480, h=480)
    s = [['What it is', [[x, y, ''] for x, y in (('For', use), ('The letters', le), ('Where they come from', sr), ('Page', 'pdf ' + pg), ('Note', nt)) if y]]]
    if i <= 10: s.append(['How it is worn in light', [[str(j), x, ''] for j, x in enumerate(WAY, 1)]])
    A[k] = {'t': nm, 'k': 'Living amulets (Swart)', 's': s + [['The picture', [['', 'The gold medal is our choice. The letters are cut from the checked record.', '']]]]}
o.writestr(f'data/painted_add.{pid}.json', json.dumps({'pictures': P, 'sets': {'lh': 'Living amulets: the personal hexagrams (Swart)'}}, ensure_ascii=False)); o.writestr(f'data/art_about.{pid}.json', json.dumps(A, ensure_ascii=False))
o.writestr('pack.json', json.dumps({'id': pid, 'title': 'Living amulets, second set', 'version': '1', 'about': 'Ten more hexagrams, a word square and the two Taftafyah plates from Swart, cut in gold with their true letters.', 'files': n + 2, 'bytes': t})); o.close(); subprocess.run([sys.executable, '-I', '/home/claude/magnum/tools/pack_label_first.py', z], check=True)
while len(T) % 5: T.append(T[0] * 0)
cv2.imwrite('/tmp/la.jpg', np.vstack([np.hstack(T[k:k + 5]) for k in range(0, len(T), 5)]))
R = '/home/claude/archive/mining/records/agent/ARCHIVE-BOOK-UPL13-004.json'; d = json.load(open(R)); have = {m['thing'] for m in d['makes']}
for i, (nm, mk, use, sr, pg, nt, le) in enumerate(ITEMS, 1):
    th = ('Living hexagram: ' if i <= 10 else '') + nm
    if th not in have: d['makes'].append(dict(kind='amulet', thing=th, materials='golden light on the body; gold in our picture' if i <= 10 else ('clean parchment' if i == 11 else 'traced in light'), size_or_form='', colours='gold', figure=sr, inscription=le, inscription_check='read on the enlarged page image' if i != 10 else 'placed by the stated rule; drawing page missing from the copy', made_when='', how_made=WAY if i <= 10 else [nt], consecration='', used_for=use, rule_to_compute='', page='pdf ' + pg))
d['makes'] = [m for m in d['makes'] if not (m['thing'] == 'Word square of Genesis 49:18' and m['inscription'] == 'from the page')]
if not any('Yohach' in m['thing'] for m in d['makes']): d['makes'].append(dict(kind='image', thing='Yohach and Kalach, the two guardian angels', materials='not stated; seen in the mind', size_or_form='two great heroic figures', colours='', figure='Two large heroic figures clothed in all kinds of arms, Yohach at your right hand and Kalach at your left', inscription='', inscription_check='', made_when='', how_made=['See them one on each side of you. The author warns against seeking them for self-importance.'], consecration='', used_for='Escort and protection on every road; the Names are the last letters of Psalm 91:11', rule_to_compute='', page='pdf 302-303'))
d['status'] = 'partial: ch. 4 (pdf 247-303) read for its seals and figures; chs. 1-3 and 5 still to be read. The copy lacks some printed pages.'; d['spells'] = [dict(name='Salt in the evil eye', purpose_category='protection', method='salt, words, hand sign', timing='when needed', steps=['See the ill will before you as a great grey foggy eye.', 'Throw salt into it and say Melach ba\'eina bisha.', 'Lock the thumbs, shake the clasped hands at it and say Kuzu b\'mochsaz kuzu.', 'Part the hands, say Shadai, then K\'ra Satan with the fig sign.'], page='pdf 253-254')]
json.dump(d, open(R, 'w'), ensure_ascii=False, indent=1); print(len(d['makes']), 'makes in the record')
