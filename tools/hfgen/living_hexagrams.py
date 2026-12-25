"""Swart, The Book of Immediate Magic Part 1, ch. 4 'Becoming a Living Kamea': personal hexagrams, letters read on the page images and checked against the verse. Writes the record, the gold amulets and their pack."""
import json, cv2, glob, math, zipfile, subprocess, sys, numpy as np
from PIL import Image, ImageDraw, ImageFont
H = [('YaToTzi and TzoYaT','יתצצית','Two triads of the Forty-two Letter Name, the second and the last','Protection, popularity, health and recovery','252'),
 ('Taftafyah','טפטפיה','A Name of God that is also an angel\'s; Exodus 23:20 said first','Special protection','260'),
 ('Triple Yod','ייייייֵ'[:6],'First letters of the blessing in Numbers 6:24-26; the 22nd of the seventy-two Names','Against the evil eye, harmful spirits, human ill will and injury','272'),
 ('The counsel of Ahithophel','וצלאעא','First letters of 2 Samuel 17:14','To annul evil intentions','273'),
 ('Hear my prayer','ישתועת','First letters of Psalm 102:2, as the author sets them','To call for divine help; also written against epileptic fits (beside a doctor\'s care, never in place of it)','284'),
 ('Rifot T\'vel','רפתלול','From Proverbs 3:8; the Name is also said as a chant','Health and return to full strength','290'),
 ('Who heals all your ills','הלתתלה','First letters of three words of Psalm 103:3, forward and back','Healing in general','291'),
 ('Length of days','איבבאו','First letters of Proverbs 3:16, with the fifth letter changed to Alef in the book','Healing, and respect, honour and a good livelihood','291-292'),
 ('Elem','עלממלע','The 4th of the seventy-two Names, forward and back','Learning and memory','294'),
 ('Pai','פאייאפ','First letters of three words of Psalm 145:16, forward and back','Livelihood','296'),
 ('Chatach','חתככתח','Last letters of the same three words of Psalm 145:16, forward and back','Livelihood and plenty','296'),
 ('Tree by the waters','וכשעפמ','First letters of Psalm 1:3','Success in all one does','298')]
H = [(a, ''.join(c for c in b if 'א' <= c <= 'ת'), c, d, e) for a, b, c, d, e in H]; assert all(len(h[1]) == 6 for h in H), [(h[0], len(h[1])) for h in H]
WAY = ['Draw golden light into the head from the endless source above, or from the still centre within.','Trace the upper triangle in gold on the front of the body: from the middle of the forehead down to the left at navel height, across to the right, and back up to the forehead.','Trace the lower triangle from a point by the right shoulder in the same flow, and close it.','Set the six letters in the points: top, upper right, upper left, lower right, lower left, foot.','See Shadai in golden light in the centre, at the heart.','Hold the purpose with full intention, and say the Name.']
R = 440; S = 2 * R; CX, CY = 780, 812; B = cv2.imread(glob.glob('/home/claude/work/free/raw/*4041b91c.png')[0]); HF = '/home/claude/grimoire/fonts/NotoSerifHebrew-Bold.ttf'; W = 'Jacobus G. Swart, The Book of Immediate Magic Part 1'
sys.argv = ['', '', '', '/tmp']; 
def mask(L):
    k = 2; Z = S * k; m = Image.new('L', (Z, Z), 0); d = ImageDraw.Draw(m); c = Z / 2; r = c * .95; P = [(c + r * math.sin(i * math.pi / 3), c - r * math.cos(i * math.pi / 3)) for i in range(6)]
    for t in ((0, 2, 4), (1, 3, 5)): d.line([P[t[0]], P[t[1]], P[t[2]], P[t[0]], P[t[1]]], fill=255, width=8 * k, joint='curve')
    f = ImageFont.truetype(HF, 92 * k); q = r * .70
    for a, g in zip((0, 60, 300, 120, 240, 180), L): b = d.textbbox((0, 0), g, font=f); d.text((c + q * math.sin(math.radians(a)) - (b[0] + b[2]) / 2, c - q * math.cos(math.radians(a)) - ((b[1] + b[3]) / 2 if g != 'י' else (b[1] + b[3]) / 2)), g, font=f, fill=255)
    f = ImageFont.truetype(HF, 170 * k); w = [d.textlength(g, font=f) for g in 'שדי']; x = c + sum(w) / 2; b = d.textbbox((0, 0), 'ד', font=f)
    for g, v in zip('שדי', w): x -= v; d.text((x, c - (b[1] + b[3]) / 2), g, font=f, fill=255)
    return np.array(m.resize((S, S), Image.LANCZOS)).astype(np.float32) / 255
src = open('/home/claude/magnum/tools/hfgen/seals1796.py').read(); exec(src[src.index('def cut('):src.index('C0 = {')])
z = '/home/claude/ship/Hyparxis-pack-living-hexagrams-1.zip'; o = zipfile.ZipFile(z, 'w'); P = {}; A = {}; n = t = 0; T = []
for i, (a, L, src_, use, pg) in enumerate(H, 1):
    im = cut(B.copy(), mask(L)); k = f'lh_{i:02d}'; T.append(cv2.resize(im[250:1310, 250:1310], (300, 300), interpolation=cv2.INTER_AREA))
    for p, x, q in (('art/flow', cv2.resize(im, (480, 480), interpolation=cv2.INTER_AREA), 84), ('art_hi', im, 90)): b = cv2.imencode('.webp', x, [cv2.IMWRITE_WEBP_QUALITY, q])[1].tobytes(); o.writestr(f'{p}/{k}.webp', b); n += 1; t += len(b)
    P[k] = dict(path=f'flow/{k}.webp', set='lh', caption=a, source_work=W, source_page=pg, stream='', source_line=W, w=480, h=480)
    A[k] = {'t': a, 'k': 'Living amulets: the personal hexagrams', 's': [['What it is', [['For', use, ''], ['The six letters', ' '.join(L) + ' (first letter at the top, then upper right, upper left, lower right, lower left, foot)', ''], ['In the centre', 'שדי, Shadai', ''], ['Where the letters come from', src_, ''], ['Page', 'pdf ' + pg, '']]], ['How it is worn in light', [[f'{j}', x, ''] for j, x in enumerate(WAY, 1)]], ['The picture', [['', 'The book traces this in golden light on the body; the gold medal is our choice. The letters are cut from the checked record.', '']]]]}
o.writestr('data/painted_add.living-hexagrams.json', json.dumps({'pictures': P, 'sets': {'lh': 'Living amulets: the personal hexagrams (Swart)'}}, ensure_ascii=False)); o.writestr('data/art_about.living-hexagrams.json', json.dumps(A, ensure_ascii=False))
o.writestr('pack.json', json.dumps({'id': 'living-hexagrams', 'title': 'Living amulets: twelve personal hexagrams', 'version': '1', 'about': 'Twelve gold hexagram amulets from Swart with their true Hebrew letters, their uses and how each is traced in light.', 'files': n + 2, 'bytes': t})); o.close(); subprocess.run([sys.executable, '-I', '/home/claude/magnum/tools/pack_label_first.py', z], check=True)
cv2.imwrite('/tmp/lh.jpg', np.vstack([np.hstack(T[:6]), np.hstack(T[6:])]))
json.dump(dict(archive_id='ARCHIVE-BOOK-UPL13-004', title='The Book of Immediate Magic Part 1', author='Jacobus G. Swart', public_domain=False, pd_reason='in copyright; own words', status='partial: ch. 4 hexagrams on pdf 247-254, 258-273, 284, 290-298 read; the rest of the 425 pages is still to be read', summary='Practical Kabbalah: breath, sacred names, and the personal hexagram amulets traced in light on the body.', app_modules=['amulets', 'making bench', 'practice'],
  makes=[dict(kind='amulet', thing=f'Living hexagram: {a}', materials='golden light on the body; gold in our picture', size_or_form='', colours='gold', figure='A hexagram with one letter in each point and Shadai in the centre', inscription=' '.join(L) + ' / שדי', inscription_check='read on the page image and checked against its source', made_when='', how_made=WAY, consecration='', used_for=u, rule_to_compute='first letter top, then upper right, upper left, lower right, lower left, foot', page='pdf ' + pg) for a, L, s_, u, pg in H]
   + [dict(kind='amulet', thing='Word square of Genesis 49:18', materials='clean parchment', size_or_form='', colours='', figure='The three words Lishu\'atcha kiviti YHVH in their six orders, one under another, in a frame', inscription='from the page', inscription_check='not copied here', made_when='', how_made=['Load your personal hexagram first.', 'Write the square and tie it to the left forearm.', 'Say Genesis 28:12 seven times.'], consecration='', used_for='Worn when most open to harm, as at night in sleep', rule_to_compute='', page='pdf 270')],
  rituals=[dict(name='Tracing the living hexagram', category='amulet', purpose='To wear a Name as a seal of light', tradition='Practical Kabbalah, after a Moroccan manuscript', pages='pdf 247-249', timing='none stated', steps=WAY, source='ARCHIVE-BOOK-UPL13-004')], spells=[], names=[], correspondences=[], practices=[], theory=[], definitions=[], timing_rules=[], computable_rules=[]), open('/home/claude/archive/mining/records/agent/ARCHIVE-BOOK-UPL13-004.json', 'w'), ensure_ascii=False, indent=1)
