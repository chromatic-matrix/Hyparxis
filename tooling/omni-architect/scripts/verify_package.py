#!/usr/bin/env python3
from pathlib import Path
import json,sys,collections
r=Path(__file__).resolve().parent.parent
errors=[]
for rel in ('README.md','CLAUDE.md','AGENTS.md','GEMINI.md','prompts/meta/00_ORCHESTRATOR.md','schemas/source.schema.json','schemas/claim.schema.json','schemas/chart.schema.json','architecture/04_VISUAL_SYSTEM.md','missions/DECISIONS.md'):
 if not (r/rel).is_file():errors.append('MISSING '+rel)
schemas=list((r/'schemas').glob('*.json'))
for p in schemas:
 try:json.loads(p.read_text())
 except Exception as e:errors.append('BAD JSON '+str(p)+': '+str(e))
for p in (r/'missions').rglob('*.json'):
 try:json.loads(p.read_text())
 except Exception as e:errors.append('BAD MISSION JSON '+str(p)+': '+str(e))
for p in (r/'prompts').rglob('*.md'):
 s=p.read_text()
 if len(s)<800:errors.append('PROMPT TOO SHORT '+p.name)
 if not ('##' in s):errors.append('LACKING PROMPT SECTIONS '+p.name)
try:
 import jsonschema
 for p in schemas:jsonschema.Draft202012Validator.check_schema(json.loads(p.read_text()))
 print('JSON Schemas syntax verified by jsonschema package')
except ImportError:print('Optional jsonschema package missing; syntax only')
except Exception as e:errors.append('JSON SCHEMA ERROR '+str(e))
if (r/'data/initial_chart_seed.json').exists():
 d=json.loads((r/'data/initial_chart_seed.json').read_text())
 if any(not 0<=b['longitude_degrees']<360 for b in d['bodies']):errors.append('OUT OF RANGE CHART LONGITUDE')
 if len(d['bodies'])<7:errors.append('TOO FEW CHART BODIES')
 if d['calculation_profile']['house_system'].startswith('Placidus'):errors.append('INVENTED PLACIDUS WHOLE SIGN SOURCE')
 if 'lilith' not in ' '.join(c['parameter'].lower() for c in d['conflicts']):errors.append('MISSING LILITH CONFLICT')
print('Files',len(list(r.rglob('*'))),'prompts',len(list((r/'prompts').rglob('*.md'))),'schemas',len(schemas))
for e in errors:print('FAIL',e)
print('RESULT','PASS' if not errors else 'FAIL');sys.exit(1 if errors else 0)
