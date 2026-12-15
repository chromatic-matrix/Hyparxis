"""The Psalter, full text: King James Version 1611/1769 (public domain; github.com/aruljohn/Bible-kjv) and the Hebrew of
the Westminster Leningrad Codex 4.20 (public domain; openscriptures/morphhb, words only, morphology not used).
Hebrew verse numbers count the superscription, so they can run one ahead of the English: both kept as printed.
Writes psalms.json to each output dir given."""
import json, sys, re, xml.etree.ElementTree as ET
src = sys.argv[1]
kjv = {int(c['chapter']): [v['text'] for v in c['verses']] for c in json.load(open(src + '/Psalms.json'))['chapters']}
ns = {'o': 'http://www.bibletechnologies.net/2003/OSIS/namespace'}
root = ET.parse(src + '/Ps.xml').getroot(); heb = {}
for v in root.iter('{http://www.bibletechnologies.net/2003/OSIS/namespace}verse'):
    _, c, n = v.get('osisID').split('.')
    words = []
    for el in v:
        tag = el.tag.split('}')[1]
        if tag == 'w': words.append((el.text or '').replace('/', ''))
        elif tag == 'seg' and (el.text or '').strip() in ('׀', '׃', '־', 'פ', 'ס'): 
            t = el.text.strip()
            if t == '־' and words: words[-1] += '־'
            elif t == '׃': words.append('׃')
            elif t == '׀': words.append('׀')
    heb.setdefault(int(c), []).append(re.sub(r'־ ', '־', ' '.join(words)).replace(' ׃', '׃'))
assert len(kjv) == 150 and len(heb) == 150, (len(kjv), len(heb))
assert sum(len(v) for v in kjv.values()) == 2461
out = {'source': 'English: King James Version (public domain). Hebrew: Westminster Leningrad Codex 4.20 (public domain). Hebrew verse numbers include the superscription.',
       'psalms': [{'n': n, 'kjv': kjv[n], 'he': heb[n]} for n in range(1, 151)]}
for d in sys.argv[2:]: json.dump(out, open(d + '/psalms.json', 'w'), ensure_ascii=False)
print('psalms 150 · kjv verses', sum(len(v) for v in kjv.values()), '· hebrew verses', sum(len(v) for v in heb.values()), '·', heb[23][0][:40])
