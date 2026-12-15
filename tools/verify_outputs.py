"""Checks the daily outputs (rewritten 13 Dec 2026): every daily_snapshot JSON parses and carries the
schema's required top-level keys; the .ics and .pdf files are non-empty. Usage: verify_outputs.py <daily dir> [schema.json]"""
import glob, json, os, sys
d = sys.argv[1]; req = []
if len(sys.argv) > 2 and os.path.exists(sys.argv[2]):
    req = json.load(open(sys.argv[2])).get('required', [])
bad = 0; snaps = glob.glob(f'{d}/daily_snapshot_*.json')
for f in snaps:
    j = json.load(open(f)); miss = [k for k in req if k not in j]
    if miss: print('MISSING KEYS', os.path.basename(f), miss); bad += 1
for f in glob.glob(f'{d}/*.ics') + glob.glob(f'{d}/*.pdf'):
    if os.path.getsize(f) == 0: print('EMPTY', f); bad += 1
print(f'{len(snaps)} snapshots, {bad} problems'); sys.exit(1 if bad or not snaps else 0)
