"""Owner's 'Images To Potentially Use' (zip, 30 Nov 2026): web-saved images for private use in the apps.
Indices refer to the sorted file list (contact sheets in work/imgz). Personal chart screenshots (92-107) are left out
(birth data). Writes core/build-assets/owner_images/NNN.webp (max 1100 px) + owner_images.json, and links for gen_dossier."""
import os, sys, json, glob
from PIL import Image
src, dst = sys.argv[1], sys.argv[2]
files = sorted(f for f in glob.glob(src + '/**/*', recursive=True) if os.path.isfile(f))
SKIP = set(range(92, 108))
CAT = {}
def c(cat, *ix):
    for i in ix: CAT[i] = cat
c('Archangel and day-angel seals', 1, 3, 6, 10, 25, 27, 39, 74, 118, 122, 124, 126, 136, 139, 142, 144, 145, 150, 151, 152, 153, 157, 159, 162, 167, 168, 172, 173, 174, 175, 176, 177, 178, 197, 198, 199, 200, 202, 204, 205, 206, 207)
c('Shem ha-Mephorash angels', 14, 21, 30, 38, 90, 165, 180)
c('Seals of the planets and heavens', 5, 8, 9, 23, 36, 51, 70, 71, 76, 79, 88, 89, 108, 109, 113, 114, 115, 119, 127, 129, 131, 133, 143, 155, 156, 158, 169, 170, 171, 179, 203, 213)
c('Enochian', 37, 55, 57, 58, 59, 60, 61, 62, 63, 64, 65, 66, 83, 85, 147, 186, 187, 188, 189, 190, 191, 192, 193, 194)
c('Runes and staves', 0, 4, 11, 18, 20, 31, 34, 35, 42, 43, 49, 163, 166, 181)
c('Alphabets and scripts', 2, 7, 13, 52, 73, 77, 78, 146, 154, 209)
c('Alchemy', 15, 19, 45, 46, 53, 120, 121, 132, 134, 208)
c('Tree of Life and the body', 24, 33, 41, 47, 48, 67, 84, 91, 117, 128, 130, 140, 141, 184, 211)
c('Sacred geometry and wheels', 12, 16, 17, 22, 26, 28, 29, 32, 40, 44, 50, 54, 56, 68, 69, 72, 75, 80, 81, 82, 86, 87, 110, 111, 112, 116, 123, 125, 135, 137, 138, 148, 149, 160, 161, 164, 182, 183, 185, 195, 196, 201, 210, 212)
# certain identifications only (read from the image): entity id -> image index
LINK = {'ENT-ANG-MICHAEL': [122, 173], 'ENT-ANG-RAPHAEL': [126, 157, 153], 'ENT-ANG-GABRIEL': [144, 162, 152], 'ENT-ANG-SAMAEL': [205, 175], 'ENT-ANG-CASSIEL': [142],
        'ENT-ARC-MICHAEL': [173, 118], 'ENT-ARC-RAPHAEL': [157, 153], 'ENT-ARC-GABRIEL': [162, 6, 152],
        'ENT-OLY-BETHOR': [156], 'ENT-GOE-BUNE': [155, 145]}
SHEM = {50: 30, 65: 38, 61: 165, 2: 21, 72: 14}
os.makedirs(dst, exist_ok=True); man = []
for i, f in enumerate(files):
    if i in SKIP: continue
    try:
        im = Image.open(f); im.seek(0); im = im.convert('RGBA' if im.mode in ('RGBA', 'LA', 'P') else 'RGB'); im.thumbnail((1100, 1100))
        out = f'owner_images/{i:03d}.webp'; im.save(os.path.join(os.path.dirname(dst), out), 'WEBP', quality=72, method=4)
        man.append({'n': i, 'file': out, 'category': CAT.get(i, 'Other'), 'title': os.path.splitext(os.path.basename(f))[0][:60]})
    except Exception as e: print('skip', i, f, e)
json.dump({'source': "Owner's image collection (web-saved, private use; rights belong to the artists). Personal screenshots left out.", 'images': man,
           'links': {k: [f'owner_images/{i:03d}.webp' for i in v] for k, v in LINK.items()}, 'shem': {str(k): f'owner_images/{v:03d}.webp' for k, v in SHEM.items()}},
          open(os.path.join(dst, 'owner_images.json'), 'w'), ensure_ascii=False)
print('images', len(man), 'uncategorised', [m['n'] for m in man if m['category'] == 'Other'])
