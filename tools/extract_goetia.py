"""The 72 seals of the Goetia (Mathers/Crowley 1904, public domain; owner's PDF transcription, SOL-0074) + each spirit's description text.
Image order on pdf pp. 14-34 was matched to spirits by reading the name around each seal's rim (contact sheets, 2026-11-23).
Seven spirits have two seals printed (Paimon, Beleth, Leraje, Bathin, Bune, Vual, Seere): kept as variants a/b in printed order.
Usage: extract_goetia.py <pdf> <out_assets_dir> <out_json>"""
import sys, os, io, re, json
import pymupdf
from PIL import Image
pdf, out, js = sys.argv[1:4]
# spirit number for each image in reading order (page, then top to bottom)
SPIRIT_OF_IMAGE = [1,2,3,4,5,6,7,8,9,9,10,11,12,13,13,14,14,15,16,17,18,18,19,20,21,22,23,24,25,26,26,27,28,29,30,31,32,33,34,35,36,37,38,39,40,41,42,43,44,45,46,47,47,48,
                   49,50,51,52,53,54,55,56,57,58,59,60,61,62,63,64,65,66,67,68,69,70,70,71,72]
assert len(SPIRIT_OF_IMAGE) == 79 and sorted(set(SPIRIT_OF_IMAGE)) == list(range(1, 73))
# Independent verification, 2026-11-23 (second pass, enlarged contact sheets + 400-dpi crops of the figure numbers).
# For each image in printed order: (plate figure number as printed, or None if not visible; name read around the rim).
# The assignment rests on the rim name, cross-checked against the spirit headings printed on the same pdf page; image order is not used as evidence.
RIM = [(None,'BAEL'),(None,'AGARES'),(3,'VASSAGO'),(4,'SAMIGINA'),(5,'MARBAS'),(6,'VALEFOR'),(7,'AMON'),(8,'BARBATOS'),(9,'PAIMON'),(10,'PAIMON'),
       (11,'BUER'),(12,'GUSION'),(13,'SITRI'),(14,'BELETH'),(15,'BELETH'),(16,'LERAIE'),(17,'LERAIE'),(18,'ELIGOS'),(19,'ZEPAR'),(20,'BOTIS'),
       (21,'BATHIN'),(22,'BATHIN'),(23,'SALLOS'),(24,'PURSON'),(25,'MARAX'),(26,'IPOS'),(27,'AIM'),(28,'NABERIUS'),(29,'GLASYA-LABOLAS'),(30,'BUNE'),
       (31,'BUNE'),(32,'RONOVE'),(33,'BERITH'),(34,'ASTAROTH'),(35,'FORNEUS'),(36,'FORAS'),(37,'ASMODAY'),(38,'GAAP'),(39,'FURFUR'),(40,'MARCHOSIAS'),
       (41,'STOLAS'),(42,'PHENEX'),(43,'HALPHAS'),(44,'MALPHAS'),(45,'RAUM'),(45,'FOCALOR'),(47,'VEPAR'),(49,'SABNOCK'),(50,'SHAX'),(51,'VINE'),
       (52,'BIFRONS'),(53,'VUAL'),(54,'VUAL'),(55,'HAAGENTI'),(56,'CROCELL'),(57,'FURCAS'),(58,'BALAM'),(59,'ALLOCES'),(60,'CAMIO'),(61,'MURMUR'),
       (62,'OROBAS'),(63,'GREMORY'),(64,'OSE'),(65,'AMY'),(66,'ORIAS'),(67,'VAPULA'),(68,'ZAGAN'),(69,'VALAC'),(70,'ANDRAS'),(71,'HAURES'),
       (72,'ANDREALPHUS'),(73,'CIMEIES'),(74,'AMDUSIAS'),(75,'BELIAL'),(76,'DECARABIA'),(77,'SEERE'),(78,'SEERE'),(79,'DANTALION'),(80,'ANDROMALIUS')]
assert len(RIM) == 79
LOWRES = {1, 14, 56, 59, 60, 65, 68}   # image numbers printed small/low-resolution in the owner's PDF: rim legible but detail coarse
NOTES = {14: 'First Beleth seal is a small low-resolution image; the second (figure 15) is the legible one.',
         46: 'Plate figure number printed as 45 (repeats the previous figure number).',
         48: 'Plate figure number printed as 49; figures 46 and 48 are not printed in this transcription. Assignment rests on the rim name.',
         60: 'Rim reads CAMIO; the text names the spirit Caim.', 73: 'Rim reads CIMEIES; the text has Cimejes or Kimaris.', 69: 'Rim reads VALAC; the text has Volac.',
         49: 'Rim and text read SHAX; the transcription heading prints SHAN.', 16: 'Rim spelling LERAIE.', 17: 'Rim spelling LERAIE.'}

d = pymupdf.open(pdf)
imgs = []
for i in range(13, 34):
    for x in sorted(d[i].get_image_info(xrefs=True), key=lambda v: v['bbox'][1]): imgs.append((i + 1, x['xref']))
assert len(imgs) == 79, len(imgs)
os.makedirs(f'{out}/goetia', exist_ok=True)
seals = {}
for (page, xref), n in zip(imgs, SPIRIT_OF_IMAGE):
    pix = pymupdf.Pixmap(d, xref)
    if pix.n - pix.alpha > 3 or pix.n == 1: pix = pymupdf.Pixmap(pymupdf.csRGB, pix)
    im = Image.open(io.BytesIO(pix.tobytes('png'))).convert('L')
    v = 'a' if n not in seals else 'b'
    fn = f'goetia/{n:02d}{"" if v == "a" else "b"}.webp'
    im.save(f'{out}/{fn}', 'WEBP', quality=90)
    k = len(sum(seals.values(), [])) + 1                         # 1-based image number in printed order
    fig, rim = RIM[k - 1]
    seals.setdefault(n, []).append({'file': fn, 'pdf_page': page, 'px': im.size[0], 'image': k, 'plate_fig': fig, 'rim': rim,
                                    'variant': None, 'lowres': k in LOWRES, 'note': NOTES.get(k, '')})
# descriptions: "(N.) NAME. - text" up to the next spirit
text = '\n'.join(d[i].get_text() for i in range(13, 34))
text = re.sub(r'\n\d{1,2}\n', '\n', text)                      # stray footnote numbers on their own line
parts = re.split(r'\((\d{1,2})\.?\)\s+', text)
spirits = {}
for k in range(1, len(parts) - 1, 2):
    n = int(parts[k]); body = re.sub(r'\s+', ' ', parts[k + 1]).strip()
    if n in spirits or not 1 <= n <= 72: continue
    m = re.match(r'([A-Z][A-Za-z ,\-’\'\.]+?)\.?\s*[-—–]+\s*(.*)', body)
    name, desc = (m.group(1).strip().rstrip(','), m.group(2)) if m else (body.split('.')[0], body)
    desc = re.split(r'\s(?:THE HEXAGRAM|OBSERVATIONS|THE MAGICAL CIRCLE)', desc)[0]
    name = name.title().replace(' Or ', ' or ')
    FIX = {25: 'Glasya-Labolas', 44: 'Shax', 64: 'Haures, or Hauras, or Havres, or Flauros'}   # 25: hyphen split; 44: transcription prints SHAN, rim and text read Shax; 64: run-on
    if n in FIX:
        if n == 25: desc = re.sub(r'^-?\s*Labolas\.?\s*[-—–]*\s*', '', desc, flags=re.I)
        if n == 64: desc = body[body.find('The Sixty'):]
        name = FIX[n]
    spirits[n] = {'n': n, 'name': name, 'text': desc.strip(), 'seals': seals.get(n, [])}
assert len(spirits) == 72, sorted(set(range(1, 73)) - set(spirits))
norm = lambda t: re.sub(r'[^A-Z]', '', t.upper())
ALIAS = {'LERAIE': 'LERAJE', 'CAMIO': 'CAIM', 'CIMEIES': 'CIMEJES', 'VALAC': 'VOLAC', 'SAMIGINA': 'SAMIGINA'}
heads = {i + 1: {int(m) for m in re.findall(r'\((\d{1,2})\.?\)', d[i].get_text())} for i in range(13, 34)}
for n, sp in spirits.items():
    names = norm(sp['name'] + ' ' + sp['text'][:160])
    for j, v in enumerate(sp['seals']):
        v['variant'] = None if len(sp['seals']) == 1 else 'ab'[j]
        r = norm(ALIAS.get(v['rim'], v['rim']))
        v['rim_matches_text'] = r in names or norm(v['rim']) in names
        v['same_page_heading'] = n in heads[v['pdf_page']] or (v['pdf_page'] - 1 in heads and n in heads[v['pdf_page'] - 1])
        assert v['rim_matches_text'], (n, v['rim'], sp['name'])
        assert v['same_page_heading'], (n, v['pdf_page'])
json.dump({'source': 'The Goetia, tr. S. L. MacGregor Mathers, ed. Aleister Crowley (1904; public domain). Owner\'s PDF transcription (SOL-0074), pdf pp. 14-34. '
                     'Seals matched by the name read on each rim and cross-checked against the spirit headings on the same page (verified 2026-11-23); image order was not used as evidence. '
                     'Seven spirits have two printed seals (a/b in printed order; no attribution of which is older or preferred). Plate figure numbers are irregular in this transcription (45 repeated; 46 and 48 not printed).', 'spirits': [spirits[n] for n in range(1, 73)]},
          open(js, 'w'), ensure_ascii=False, indent=1)
print(len(spirits), 'spirits,', sum(len(v) for v in seals.values()), 'seals')
