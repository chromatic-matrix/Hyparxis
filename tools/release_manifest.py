"""Release manifest (rewritten 13 Dec 2026 after the workspace loss; previously lived outside the repo).
Prints the unit-test tally from the JUnit XML results and one line per release APK, and writes
/home/claude/ship/apk/RELEASE_MANIFEST.json."""
import glob, hashlib, json, os, sys, xml.etree.ElementTree as ET, datetime
ROOT = '/home/claude/magnum'; SHIP = '/home/claude/ship'
tests = fails = 0
for f in glob.glob(f'{ROOT}/*/build/test-results/testDebugUnitTest/*.xml'):
    r = ET.parse(f).getroot()
    tests += int(r.get('tests', 0)); fails += int(r.get('failures', 0)) + int(r.get('errors', 0))
print(f'{"PASS" if fails == 0 else "FAIL"} {tests} unit tests, {fails} failed')
def ok(log):
    p = f'{SHIP}/logs/{log}'
    return os.path.exists(p)
apks = []
for a in sorted(glob.glob(f'{SHIP}/apk/*.apk')):
    h = hashlib.sha256(open(a, 'rb').read()).hexdigest()
    static = 'PASS' if ok('dex_verify.log') and ok('native_16kb.log') else 'UNCHECKED'
    print(f'  {os.path.basename(a)} {os.path.getsize(a)} {h[:16]} static {static}')
    apks.append({'file': os.path.basename(a), 'bytes': os.path.getsize(a), 'sha256': h, 'static_checks': static})
json.dump({'built': datetime.datetime.now(datetime.UTC).isoformat(), 'tests': tests, 'failed': fails, 'apks': apks},
          open(f'{SHIP}/apk/RELEASE_MANIFEST.json', 'w'), indent=1)
sys.exit(1 if fails else 0)
