#!/usr/bin/env python3
"""Luck and games of chance (owner request 3 Dec 2026): tables from the Compilation (PLM-0011, p.8, 27-30)
and, when verified, the matching Sixth and Seventh Books of Moses seals from the 1910 public-domain witness."""
import json, os, re
R = '/home/claude/archive/mining/records/agent/'
r = json.load(open(R + 'ARCHIVE-BOOK-PLM-0011.json'))
days, incense, charms = [], [], []
for c in r.get('correspondences', []):
    k = c.get('key', ''); e = c.get('entity', ''); v = c.get('value', '')
    if k == 'lucky day for gambling' and 'no sign' not in e:
        for s in re.split(r',\s*', e): days.append({'sign': s.strip(), 'day': v, 'page': c.get('page')})
    elif 'incense lighting times' in k:
        incense.append({'day': e, 'times': v, 'page': c.get('page')})
    elif 'gambling/luck charm' in k or k in ('gambling luck',):
        charms.append({'item': e, 'use': v, 'page': c.get('page')})
seals = []
w = R + 'ARCHIVE-WIT-67MOSES-1910.json'
if os.path.exists(w):
    W = json.load(open(w))
    if W.get('status') == 'complete':
        for s in W.get('seals', []):
            if s.get('match') in ('yes', 'partial'):
                seals.append({k: s.get(k, '') for k in ('name', 'figure', 'purpose', 'spirit', 'plate_names', 'conjuration_verbatim', 'witness_locator', 'compilation_page', 'match', 'differences')})
doc = {'source': 'Compilation on Spells, Talismans and Orations (Mon San Diego, c.2017), pp. 8, 27-30',
       'seal_source': 'The Sixth and Seventh Books of Moses (de Laurence, Scott & Co., Chicago, 1910; public domain)',
       'evidence': 'folk tradition', 'days': days, 'incense': incense, 'charms': charms, 'seals': seals}
for p in ('core/build-assets/luck_compilation.json', 'magus/src/main/assets/luck_compilation.json'):
    json.dump(doc, open(p, 'w'), ensure_ascii=False, indent=0)
print('luck', len(days), len(incense), len(charms), 'seals', len(seals))
