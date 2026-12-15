"""Generate Magus's Abramelin regimen asset from the mined Mathers record (HGA-0007, public domain 1898/1900). Deterministic."""
import json, sys
src = '/home/claude/archive/mining/records/agent/ARCHIVE-BOOK-HGA-0007.json'
d = json.load(open(src)); R = d['rituals']
assert d.get('public_domain') is True
keep = lambda r: {k: r.get(k, '') for k in ('name', 'pages', 'timing', 'materials', 'preparation', 'steps', 'notes')}
pick = lambda prefix: keep(next(r for r in R if r['name'].startswith(prefix)))
out = {'source': f"{d.get('title', '')}; {d.get('edition_note', '')}".strip('; '), 'archive_id': d['archive_id'],
       'overview': pick('Abramelin Operation, overview'),
       'phases': [pick('Abramelin preparation, Phase 1'), pick('Abramelin preparation, Phase 2'), pick('Abramelin preparation, Phase 3')],
       'oratory': pick('Selection and preparation of the Oratory'), 'vestments': pick('Preparation of the Vestments'),
       'consecration': pick('Consecration of the Oratory'), 'invocation': pick('Invocation of the Holy Guardian Angel'),
       'convocation': [pick('Convocation of the Spirits, Day 1'), pick('Convocation of the Spirits, Day 2'), pick('Convocation of the Spirits, Day 3')],
       'license': pick('License to Depart'),
       'rules': [{'rule': t['rule'], 'page': t.get('page', '')} for t in d['timing_rules']],
       'open_questions': [q for q in d.get('open_questions', []) if any(k in q.lower() for k in ('moon', 'abstinen', 'child', 'florin', 'day'))]}
json.dump(out, open(sys.argv[1], 'w'), ensure_ascii=False, indent=0)
print('abramelin.json:', sum(len(p['steps']) for p in out['phases']), 'phase steps,', len(out['rules']), 'rules')
