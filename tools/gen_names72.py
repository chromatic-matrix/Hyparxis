"""How each of the owner's books spells the seventy-two angels of the Name: the research file (archive/mining/names72_variants.json, 24 Dec 2026) made into an app asset.
Bardon's Practice of Magical Evocation (BAR-0007) is left out by the owner's standing rule. Usage: gen_names72.py <mining dir> <out json>"""
import json, collections, sys
src, out = sys.argv[1:3]; V = json.load(open(f'{src}/names72_variants.json')); T = json.load(open(f'{src}/book_titles.json'))
def title(b): return (T.get(b) or T.get('ARCHIVE-BOOK-' + b) or next((s.get('title') for s in V['sources'] if s['book'] == b), b)).split(':')[0][:60]
rows = []
for a in V['angels']:
    by = collections.OrderedDict()
    for s in a['spellings']:
        if s['book'].startswith('BAR-0007'): continue
        w = title(s['book']) + ' p. ' + str(s['page']) + ((' (its own number ' + str(s['source_number']) + ')') if s.get('source_number') else '')
        if w not in by.setdefault(s['spelling'], []): by[s['spelling']].append(w)
    rows.append({'n': a['n'], 'app': a['app'], 'root': a.get('root', ''), 'sp': [{'s': k, 'in': v[:4], 'more': max(0, len(v) - 4)} for k, v in by.items()]})
json.dump({'angels': rows, 'notes': [x for x in V['notes'] if 'BAR-0007' not in x], 'sources': len([s for s in V['sources'] if not s['book'].startswith('BAR-0007')])}, open(out, 'w'), ensure_ascii=False, separators=(',', ':'))
print(len(rows), 'angels', sum(len(r['sp']) for r in rows), 'spellings')
