#!/usr/bin/env python3
"""Psalm uses from Salomo Baal-Shem, Qabalistic Magic (Destiny 2011; record KAB-0009, paraphrased). Uses the record flags as
coercive or aimed at another person keep only their purpose: the method is withheld. Usage: gen_baalshem_psalms.py <record> <out.json>..."""
import json, sys, re
rec = json.load(open(sys.argv[1], encoding='utf-8')); assert rec['archive_id'] == 'ARCHIVE-BOOK-KAB-0009'
clean = lambda s: re.sub(r'\s+', ' ', str(s or '')).strip()
uses = []
for u in rec['psalm_uses']:
    flagged = bool(u.get('ethics_flag'))
    uses.append({'psalm': int(u['psalm']), 'purpose': clean(u['purpose']), 'holy_name': clean(u.get('holy_name')), 'name_letters_from': clean(u.get('name_letters_from')),
                 'procedure': '' if flagged else clean(u['procedure']), 'historical_only': flagged, 'page': clean(u.get('page'))})
assert len({u['psalm'] for u in uses}) == 150, len({u['psalm'] for u in uses})
out = {'source': 'Salomo Baal-Shem, Qabalistic Magic (2011), paraphrased', 'record': rec['archive_id'], 'uses': uses}
for o in sys.argv[2:]: json.dump(out, open(o, 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
print('baal-shem psalms:', len(uses), 'uses for 150 psalms;', sum(u['historical_only'] for u in uses), 'withheld')
