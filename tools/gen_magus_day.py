#!/usr/bin/env python3
"""Magus practice-page data for native screens (owner choice B2): the per-planet day themes (mantra, mudra, body...),
year themes by profection lord, Firdaria texts and house meanings, read from the C object in magus practice.html."""
import json
s = open('magus/src/main/assets/practice.html').read()
i = s.index('C={') + 2
C, _ = json.JSONDecoder().raw_decode(s[i:])
out = {k: C[k] for k in ('P', 'YEAR', 'FIRD', 'HOUSE') if k in C}
json.dump(out, open('core/build-assets/magus_day.json', 'w'), ensure_ascii=False)
print('magus day data', {k: len(v) for k, v in out.items()}, 'planet keys', list(next(iter(out['P'].values())).keys()))
