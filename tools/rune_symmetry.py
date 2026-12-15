"""Which runes look the same upside down? Decided from the glyph shapes themselves (Noto Sans Runic, the font the app draws with):
each glyph is rendered, cropped to its ink, turned a half-turn and compared (intersection over union of the ink).
A stave that looks the same either way up cannot lie "reversed" when drawn from the bag. Prints the result; core/Runes.kt carries it,
and RunesTest checks the two agree."""
import sys
from PIL import Image, ImageDraw, ImageFont, ImageFilter
font = ImageFont.truetype(sys.argv[1] if len(sys.argv) > 1 else 'ui/src/main/res/font/noto_runic.ttf', 220)
ELDER = [("Fehu",0x16A0),("Uruz",0x16A2),("Thurisaz",0x16A6),("Ansuz",0x16A8),("Raidho",0x16B1),("Kenaz",0x16B2),("Gebo",0x16B7),("Wunjo",0x16B9),
 ("Hagalaz",0x16BA),("Naudhiz",0x16BE),("Isa",0x16C1),("Jera",0x16C3),("Eihwaz",0x16C7),("Perthro",0x16C8),("Elhaz",0x16C9),("Sowilo",0x16CA),
 ("Tiwaz",0x16CF),("Berkano",0x16D2),("Ehwaz",0x16D6),("Mannaz",0x16D7),("Laguz",0x16DA),("Ingwaz",0x16DC),("Dagaz",0x16DE),("Othala",0x16DF)]
def iou(cp):
    im = Image.new('L', (400, 400), 0); ImageDraw.Draw(im).text((90, 60), chr(cp), font=font, fill=255)
    box = im.getbbox(); g = im.crop(box).filter(ImageFilter.MaxFilter(5)).point(lambda v: 255 if v > 96 else 0)
    r = g.rotate(180)
    a = g.load(); b = r.load(); inter = union = 0
    for y in range(g.size[1]):
        for x in range(g.size[0]):
            p, q = a[x, y] > 0, b[x, y] > 0
            inter += p and q; union += p or q
    return inter / union
res = [(n, round(iou(cp), 3)) for n, cp in ELDER]
for n, v in res: print(f"{n:9s} {v:5.3f} {'same either way up' if v >= 0.8 else ''}")
print("SYMMETRIC", [n for n, v in res if v >= 0.8])
