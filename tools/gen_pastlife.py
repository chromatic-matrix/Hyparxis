"""Sun Signs and Past Lives (Bernie Ashman, 2001; ARCHIVE-BOOK-AST-0004): the 36 zones, each with its zone ruler, energy field, formula,
named past-life patterns and their remedies, restated by the reader. Usage: python3 -I tools/gen_pastlife.py <record.json> <out.json> [<out2.json>]"""
import json, os, re, sys
r = json.load(open(sys.argv[1]))
rule = next(c for c in r['computable_rules'] if c.get('table') and 'Past-life lookup' in c.get('name', ''))
cor = {}
for c in r['correspondences']: cor.setdefault(c.get('entity', ''), {})[c.get('key', '')] = (c.get('value', ''), str(c.get('page', '')))
zones = []
for row in rule['table']:
    name = row['sun_zone']; h = row['zone_header']
    m = re.match(r'(\d+)/(\d+)-(\d+)/(\d+)', h); assert m, h
    def g(k): x = re.search(k + r'\s*([^;]+)', h); return x.group(1).strip() if x else ''
    pats = []
    for p in row['past_life_patterns']:
        pv, pp = cor.get(name, {}).get('past-life pattern: ' + p, ('', '')); rv, rp = cor.get(name, {}).get('illumination (remedy): ' + p, ('', ''))
        pats.append({'name': p, 'pattern': pv, 'remedy': rv, 'page': pp or rp})
    extra = {k: cor.get(name, {}).get(k, ('', ''))[0] for k in ('current life scan', 'past-life key themes', 'roadmap to empowerment')}
    zones.append({'zone': name, 'from': [int(m.group(1)), int(m.group(2))], 'to': [int(m.group(3)), int(m.group(4))], 'ruler': g('zone sign ruler'),
                  'field': g('energy field'), 'formula': g('formula:'), 'element': g('element'), 'patterns': pats, **{k.replace(' ', '_').replace('-', '_'): v for k, v in extra.items()}})
assert len(zones) == 36 and all(len(z['patterns']) >= 3 for z in zones), 'zone table incomplete'
out = {'source': 'Bernie Ashman, Sun Signs and Past Lives (Llewellyn, 2001), restated; the author\'s teaching', 'note': 'Zones by birth date as the book prints them; in common years read 29 February as 1 March.', 'zones': zones}
for o in sys.argv[2:]: os.makedirs(os.path.dirname(o), exist_ok=True); json.dump(out, open(o, 'w'), ensure_ascii=False, separators=(',', ':'))
print('past-life zones:', len(zones), 'patterns:', sum(len(z['patterns']) for z in zones), 'with text:', sum(1 for z in zones for p in z['patterns'] if p['pattern']))
