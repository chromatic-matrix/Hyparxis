"""Swart, Immediate Magic Part 2, ch. 8 (pdf 226-254): the twelve Banner hexagrams, one for each sign. Six Names of the 72 round the turned Tetragrammaton. Read on the page images 25 Dec 2026. Cuts them in the blank gold medal."""
import json, cv2, glob, math, zipfile, subprocess, sys, numpy as np
from PIL import Image, ImageDraw, ImageFont
N72 = 'והו ילי סיט עלם מהש ללה אכא כהת הזי אלד לאו ההע יזל מבה הרי הקם לאו כלי לוו פהל נלך ייי מלה חהו נתה האא ירת שאה ריי אום לכב ושר יחו להח כוק מנד אני חעם רהע ייז ההה מיך וול ילה סאל ערי עשל מיה והו דני החש עמם ננא נית מבה פוי נמם ייל הרח מצר ומב יהה ענו מחי דמב מנק איע חבו ראה יבם היי מום'.split()
S72 = "Vehu Yeli Sit Elem Mahash Lelah Acha Kahet Hezi Elad Lav Hahah Yezel Mebah Hari Hakem Lav Keli Lov Pahal Nelach Yeyay Melah Chaho Netah Ha'ah Yeret Sha'ah Riyi Om Lekav Vesher Yichu L'hach Kevek Menad Ani Cha'am Reho Yeyiz Hahah Mich Veval Yelah Se'al Ari Eshal Mih Vehu Dani Hachash Omem Nena Nit Mivah Poi Nemem Yeyil Harach Metzer Umab Yahah Anu Machi Dameb Menak Iya Chavu Ra'ah Yabam Hayi Mum".split()
assert len(N72) == 72 == len(S72)
B12 = [('Aries','Mars','יהוה','Yihavoha','אהיה',"YI-HA-V'-HA  E-H'-YE-H'","YI-E-HA-H'-V'-YE-HA-H'",'Psalm 96:11','Let the heavens be glad, and let the earth rejoice','Exodus 3:13'),
 ('Taurus','Venus','יההו',"Yihahav'",'אההי',"YI-HA-HA-V'  I-HA-HA-Y'","YI-I-HA-HA-HA-HA-V'-Y'",'Jeremiah 9:23','that he glories in this, that he understands and knows',''),
 ('Gemini','Mercury','יוהה',"Y'vuhaha",'איהה',"Y'-U-HA-HA  '-YU-HA-HA","Y'-'-U-YU-HA-HA-HA-HA",'Exodus 26:19-20','two tenons; and for the second side of the tabernacle',''),
 ('Cancer','Moon','הוהי','Havuhayi','היהא','HE-U-HE-YI  HE-YU-HE-I','HE-HE-U-YU-HE-HE-YI-I','Esther 5:13','all this avails me nothing','Exodus 4:3'),
 ('Leo','Sun','הויה','Havuyiha','היאה','HA-U-YI-HA  HA-YU-I-HA','HA-HA-U-YU-YI-I-HA-HA','Deuteronomy 27:9','Keep silence, and hear, O Israel, this day',''),
 ('Virgo','Mercury','ההיו','Hohayivo','ההאי','HO-HA-YI-O  HO-HA-I-YO','HO-HO-HA-HA-YI-I-O-YO','Genesis 49:11',"his foal, and his ass's colt to the choice vine",'the same verse'),
 ('Libra','Venus','והיה','Vuhayeiho','יהאה','U-HA-YEI-HO  YU-HA-EI-HO','U-YU-HA-HA-YEI-EI-HO-HO','Genesis 12:15','and the princes of Pharaoh saw her','the same verse'),
 ('Scorpio','Mars','וההי',"Vuhahay'",'יההא',"U-HA-HA-Y'  YU-HA-HA-'","U-YU-HA-HA-HA-HA-Y'-'",'Deuteronomy 26:15-16','and honey; this day YHVH',''),
 ('Sagittarius','Jupiter','ויהה','Vayohaha','יאהה','VA-YO-HA-HA  YA-O-HA-HA','VA-YA-YO-O-HA-HA-HA-HA','Genesis 50:11','And when the people of the land, the Canaanites, saw',''),
 ('Capricorn','Saturn','היהו','Hayihavo','האהי','HA-YI-HA-O  HA-I-HA-YO','HA-HA-YI-I-HA-HA-O-YO','Psalm 34:4','to YHVH with me, and let us exalt his name together','the same verse'),
 ('Aquarius','Saturn','היוה',"Hay'v'hu",'האיה',"HA-Y'-V'-HU  HA-'-Y'-HU","HA-HA-Y'-'-V'-Y'-HU-HU",'Leviticus 27:33','if he change it, then both it and its exchange shall be holy',''),
 ('Pisces','Jupiter','ההוי','Hahevuyi','ההיא','HA-HE-VU-YI  HA-HE-YU-I','HA-HA-HE-HE-VU-YU-YI-I','Deuteronomy 6:25','And it shall be righteousness to us','the same verse')]
for s, _, a, _, b, *_r in B12: assert sorted(a) == sorted('יהוה') and sorted(b) == sorted('אהיה') and [c == 'ה' for c in a] == [c == 'ה' for c in b], s
WAY = ['Said once each morning while the Sun is in the sign, after your morning prayer.', 'Say the first verse. Then, seeing the letters in light, say the turned YHVH and the turned Ehyeh side by side.', "Go on: Tzva'ot Elohei Yisra'el, Elohim Chayim u'Melech Olam, El Shadai, El Rachum v'Chanun, Ram v'Nisa, Shochen ad Marom, v'Kadosh.", 'See the eight letters woven into one Name and say it.', 'Trace a hexagram in golden light on the front of the body and circle its six points from the top, going to the left.', 'Set the six Names in the points: top, upper right, upper left, lower right, lower left, foot.', 'Say the second verse where the book gives one. End with the turned YHVH shining, without vowels, in the heart, and Baruch Shem.']
R = 440; S = 2 * R; CX, CY = 780, 812; B = cv2.imread(glob.glob('/home/claude/work/free/raw/*4041b91c.png')[0]); HF = '/home/claude/grimoire/fonts/NotoSerifHebrew-Bold.ttf'
def word(d, w, x, y, f):
    b = d.textbbox((0, 0), 'ה', font=f); W = [d.textlength(g, font=f) for g in w]; X = x + sum(W) / 2
    for g, v in zip(w, W): X -= v; d.text((X, y - (b[1] + b[3]) / 2), g, font=f, fill=255)
def mask(six, mid):
    k = 2; Z = S * k; m = Image.new('L', (Z, Z), 0); d = ImageDraw.Draw(m); c = Z / 2; r = c * .97; P = [(c + r * math.sin(i * math.pi / 3), c - r * math.cos(i * math.pi / 3)) for i in range(6)]
    d.ellipse([c - r, c - r, c + r, c + r], outline=255, width=6 * k)
    for t in ((0, 2, 4), (1, 3, 5)): d.line([P[t[0]], P[t[1]], P[t[2]], P[t[0]], P[t[1]]], fill=255, width=7 * k, joint='curve')
    q = r * .672; f = ImageFont.truetype(HF, 62 * k)
    for a, w in zip((0, 60, 300, 120, 240, 180), six): word(d, w, c + q * math.sin(math.radians(a)), c - q * math.cos(math.radians(a)), f)
    word(d, mid, c, c, ImageFont.truetype(HF, 128 * k)); return np.array(m.resize((S, S), Image.LANCZOS)).astype(np.float32) / 255
if __name__ == '__main__':
    src = open('/home/claude/magnum/tools/hfgen/seals1796.py').read(); exec(src[src.index('def cut('):src.index('C0 = {')])
    T = []; out = '/home/claude/magnum/suite/src/main/assets/banners'; import os; os.makedirs(out, exist_ok=True); rows = []; os.makedirs('/home/claude/work/banners', exist_ok=True)
    for i, (sg, pl, y, yv, e, pair, one, v1, v1t, v2) in enumerate(B12):
        im = cut(B.copy(), mask(N72[i * 6:i * 6 + 6], y)); cr = im[812 - 560:812 + 560, 780 - 560:780 + 560]; cv2.imwrite(f'/home/claude/work/banners/{i}.png', im); cv2.imwrite(f'{out}/{i}.webp', cv2.resize(cr, (560, 560), interpolation=cv2.INTER_AREA), [cv2.IMWRITE_WEBP_QUALITY, 82]); T.append(cv2.resize(cr, (420, 420), interpolation=cv2.INTER_AREA))
        rows.append(dict(sign=sg, planet=pl, yhvh=y, say=yv, ehyeh=e, pair=pair, one=one, verse=v1, verse_en=v1t, verse2=v2, six=N72[i * 6:i * 6 + 6], sixsay=S72[i * 6:i * 6 + 6], page=238 + i))
    json.dump(dict(way=WAY, signs=rows), open('/home/claude/magnum/core/build-assets/banners.json', 'w'), ensure_ascii=False); cv2.imwrite('/tmp/bn.jpg', np.vstack([np.hstack(T[:4]), np.hstack(T[4:8]), np.hstack(T[8:])]))
