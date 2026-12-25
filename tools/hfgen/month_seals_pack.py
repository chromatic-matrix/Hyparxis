"""Picture pack: the twelve turned-Name seals in gold and the Petzgakotim Venus amulet in copper (Swart, Immediate Magic Part 2)."""
import json, cv2, glob, sys, zipfile, subprocess, numpy as np
from PIL import Image, ImageDraw, ImageFont
sys.path.insert(0, '/home/claude/magnum/tools/hfgen'); import banner_hexagrams as H
src = open('/home/claude/magnum/tools/hfgen/seals1796.py').read(); R, S, CX, CY = H.R, H.S, H.CX, H.CY; exec(src[src.index('def cut('):src.index('C0 = {')])
SQ = ['פצגאכתמ', 'צגפאמכת', 'גפצאתמכ', 'אאא אאא', 'כמתאצפג', 'תכמאפגצ', 'מתכאגצפ']
assert [r[::-1] for r in SQ[::-1]] == SQ   # the book's square is the same turned upside down
def square():
    k = 2; Z = S * k; m = Image.new('L', (Z, Z), 0); d = ImageDraw.Draw(m); a = Z * .66; x0 = (Z - a) / 2; c = a / 7; f = ImageFont.truetype(H.HF, int(c * .74)); ref = d.textbbox((0, 0), 'ה', font=f); my = (ref[1] + ref[3]) / 2
    d.ellipse([Z * .02, Z * .02, Z * .98, Z * .98], outline=255, width=6 * k)
    for i in range(8): d.line([x0 + i * c, x0, x0 + i * c, x0 + a], fill=255, width=4 * k); d.line([x0, x0 + i * c, x0 + a, x0 + i * c], fill=255, width=4 * k)
    for r, row in enumerate(SQ):
        for q, g in enumerate(row):
            if g != ' ': b = d.textbbox((0, 0), g, font=f); d.text((x0 + a - (q + .5) * c - (b[0] + b[2]) / 2, x0 + (r + .5) * c - my), g, font=f, fill=255)
    # the seal, as printed on pdf 353: a bracket open to the left joined by a bar to an upright with a foot to the right
    u = lambda x, y: (x0 + 3 * c + c * x, x0 + 3 * c + c * y); w = 5 * k
    for p, q in (((.14, .2), (.46, .2)), ((.46, .2), (.46, .8)), ((.14, .8), (.46, .8)), ((.46, .5), (.86, .5)), ((.66, .2), (.66, .8)), ((.66, .8), (.86, .8))): d.line([u(*p), u(*q)], fill=255, width=w)
    return np.array(m.resize((S, S), Image.LANCZOS)).astype(np.float32) / 255
hsv = cv2.cvtColor(H.B, cv2.COLOR_BGR2HSV); hsv[..., 0] = np.where(hsv[..., 1] > 40, 9, hsv[..., 0]); hsv[..., 2] = (hsv[..., 2] * .86).astype(np.uint8); copper = cv2.cvtColor(hsv, cv2.COLOR_HSV2BGR)
W = 'Jacobus G. Swart, The Book of Immediate Magic Part 2'; ids = json.loads(sys.argv[1]) if len(sys.argv) > 1 else {}
z = '/home/claude/ship/Hyparxis-pack-month-seals-1.zip'; o = zipfile.ZipFile(z, 'w'); P = {}; A = {}; n = t = 0; items = []
for i, r in enumerate(H.B12): items.append((f'ms_{i+1:02d}', cv2.imread(f'/home/claude/work/banners/{i}.png'), f'Seal of the turned Name for {r[0]}', 238 + i, [['When', f'mornings while the Sun is in {r[0]}', ''], ['In the centre', f'{r[2]}, said {r[3]}', ''], ['Round it', ', '.join(H.S72[i*6:i*6+6]), ''], ['Page', f'pdf {238+i}', '']], 'The gold medal is our choice; the seal and letters are the book\'s.'))
items.append(('ms_13', cut(copper.copy(), square()), 'Petzgakotim, the Venus amulet for love, grace and joy', 354, [['For', 'love, grace, kindness and joy', ''], ['The Name', 'פצגכתם, Petzgakotim', ''], ['The letters', 'Peh Venus, Tzadi Aquarius, Gimel Jupiter, Kaf Sun, Tav Moon, Mem Water; Alef for the One', ''], ['Page', 'pdf 349-354', '']], "Copper, the metal of Venus, is our choice; the square and seal are the book's."))
for k, im, name, pg, rows, note in items:
    b = [('art/flow', cv2.resize(im, (480, 480), interpolation=cv2.INTER_AREA), 84, k), ('art_hi', im, 90, k)] + ([('art_hi', cv2.resize(im, (1024, 1024), interpolation=cv2.INTER_AREA), 88, 'made_' + ids[name])] if name in ids else [])
    for p, x, q, f in b: e = cv2.imencode('.webp', x, [cv2.IMWRITE_WEBP_QUALITY, q])[1].tobytes(); o.writestr(f'{p}/{f}.webp', e); n += 1; t += len(e)
    P[k] = dict(path=f'flow/{k}.webp', set='ms', caption=name, source_work=W, source_page=f'pdf {pg}', stream='', source_line=W, w=480, h=480); A[k] = {'t': name, 'k': 'Seals of the months', 's': [['What it is', rows], ['The picture', [['', note, '']]]]}
o.writestr('data/painted_add.month-seals.json', json.dumps({'pictures': P, 'sets': {'ms': 'Seals of the months, and the Venus amulet (Swart)'}}, ensure_ascii=False)); o.writestr('data/art_about.month-seals.json', json.dumps(A, ensure_ascii=False))
o.writestr('pack.json', json.dumps({'id': 'month-seals', 'title': 'Seals of the months, and the Venus amulet', 'version': '1', 'about': 'Twelve gold seals of the turned Name, one for each sign, and the copper Venus amulet Petzgakotim, with their true letters.', 'files': n + 2, 'bytes': t})); o.close(); subprocess.run([sys.executable, '-I', '/home/claude/magnum/tools/pack_label_first.py', z], check=True)
cv2.imwrite('/tmp/ms13.jpg', items[-1][1][230:1400, 190:1370]); print(n, 'files', len(ids), 'made')
