"""Extract the 44 pentacle figures (Figures 11-54) from Mathers' Key of Solomon plates (SOL-0033, public domain) into app assets.
Deterministic: images in reading order (page, then top-to-bottom, left-to-right); every caption number on each page is checked."""
import pymupdf, re, sys, os, io
from PIL import Image
src, out = sys.argv[1], sys.argv[2]
os.makedirs(out, exist_ok=True)
ORDER = [('Saturn', 7), ('Jupiter', 7), ('Mars', 7), ('Sun', 7), ('Venus', 5), ('Mercury', 5), ('Moon', 6)]
names = [(p, n) for p, k in ORDER for n in range(1, k + 1)]
d = pymupdf.open(src); fig = 11; done = []
for pi in range(1, d.page_count):
    page = d[pi]; figs_here = [int(x) for l in page.get_text().split('\n') if re.match(r'^\s*Figures? \d+( and \d+)?\.?\s*$', l.strip()) for x in re.findall(r'\d+', l)]
    ims = sorted(page.get_images(full=True), key=lambda x: (round(page.get_image_bbox(x).y0 / 40), page.get_image_bbox(x).x0))
    for im in ims:
        if fig > 54: break
        assert fig in figs_here, f'page {pi + 1}: image would be Figure {fig} but the picture captions say {figs_here}'
        pil = Image.open(io.BytesIO(d.extract_image(im[0])['image'])).convert('L')
        pil.thumbnail((640, 640))
        planet, n = names[fig - 11]; path = f'{out}/{planet.lower()}_{n}.webp'
        pil.save(path, 'WEBP', quality=82); done.append((fig, planet, n, pi + 1, os.path.getsize(path))); fig += 1
assert fig == 55, f'only {fig - 11} pentacles extracted'
print(len(done), 'pentacles,', sum(x[4] for x in done) // 1024, 'KB'); print(done[:3], done[-2:])
