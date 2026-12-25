#!/usr/bin/env python3
"""stones.json (Amber K, Stone Witchery & Divination: 250 stones, the planetary set, the houses and the year wheel) and symbols.json (Amberstone, The Secret Language of Tarot: 154 painted symbols), restated, from the mining records."""
import json, re
R = '/home/claude/archive/mining/records/agent/ARCHIVE-BOOK-%s.json'; O = 'core/build-assets/'
c = lambda s: re.sub(r'\s*\[cell cut[^\]]*\]', '…', str(s or '')).replace('not given', '').strip(' ;')
d = json.load(open(R % 'DIV-0003')); st = []
for x in d['stones']:
    e = {k: c(x.get(a)) for k, a in (('n', 'stone'), ('c', 'colour'), ('p', 'planet'), ('e', 'element'), ('z', 'sign'), ('g', 'deity'), ('m', 'meaning_in_casting'), ('u', 'magical_use'), ('w', 'care_or_danger'), ('pg', 'page'))}; e['p'] = re.sub(r'\s*\(Appendix A\)', '', e['p']); st.append({k: v for k, v in e.items() if v})
sets = next(t['rows'] for t in d['tables'] if (t.get('name') or t.get('title') or '').startswith('Planetary stone set')); col = next(t['rows'] for t in d['tables'] if (t.get('name') or t.get('title') or '').startswith('Appendix D'))
json.dump({'stones': sorted(st, key=lambda e: e['n'].lower()), 'set': sets, 'colours': [[r[0], c(r[1])] for r in col]}, open(O + 'stones.json', 'w'), ensure_ascii=False, separators=(',', ':'))
s = json.load(open(R % 'DIV-0038'))['symbols']; q = lambda v: v if isinstance(v, str) else ' '.join(v or [])
GEN = re.compile(r'\s*\((general|graphic|sky, no special shape|bare bone|never painted)\)$')
json.dump([{k: v for k, v in {'n': GEN.sub('', x['symbol']), 'm': x['meaning'], 'o': q(x.get('origin_or_story')), 'q': q(x.get('questions')), 'pg': str(x['page'])}.items() if v} for x in s], open(O + 'symbols.json', 'w'), ensure_ascii=False, separators=(',', ':')); print(len(st), 'stones', len(s), 'symbols', [r[0] for r in sets])
