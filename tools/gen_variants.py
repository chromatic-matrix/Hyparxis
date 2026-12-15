#!/usr/bin/env python3
"""Verified source disagreements shown both ways (owner ruling 3 Dec 2026): archive/mining/verification/*_contradictions.json."""
import json, glob, os
out = []
for f in sorted(glob.glob('/home/claude/archive/mining/verification/*_contradictions.json')):
    book = os.path.basename(f).split('_')[0]
    for x in json.load(open(f)):
        if x.get('verified') in (True, 'true', 'partly'):
            bv = x.get('both_versions') or {}
            out.append({'book': book, 'claim': x.get('claim', ''), 'verified': str(x.get('verified')).lower(), 'pages': x.get('book_pages', ''),
                        'version_a': bv.get('version_a', ''), 'version_b': bv.get('version_b', ''),
                        'witness': x.get('witness', '') if isinstance(x.get('witness'), str) else json.dumps(x.get('witness'), ensure_ascii=False),
                        'recommendation': x.get('recommendation', '')})
for p in ('core/build-assets/source_variants.json', 'magus/src/main/assets/source_variants.json'):
    json.dump({'variants': out}, open(p, 'w'), ensure_ascii=False, indent=0)
print('variants', len(out))
