#!/usr/bin/env python3
"""Writes the project checkpoint (ASTRA OMNI-GENESIS section 13 schema) from the real state on disk.

Measured here, never typed: repository, branch, commit, dirty files, app versions, unit-test count of the
last full build, APK names/sizes/SHA-256/signing certificate, release gates G0-G8, coverage states, disk.
Hand-written fields (tasks, decisions, blockers, next actions, reader cursors) come from the task graph
and from runtime/CHECKPOINT_NOTES.json, so the two kinds of statement stay apart.
Usage: python3 -I tools/checkpoint.py            (writes runtime/CHECKPOINT.json and prints a short summary)
"""
import json, os, re, subprocess, sys, datetime, shutil, hashlib, glob

REPO = '/home/claude/magnum'
RUN = '/home/claude/eco/Claude_Fable52_20_Credit_Ecosystem/runtime'
SHIP = '/home/claude/ship'
BT = '/opt/android/sdk/build-tools/34.0.0'

def sh(*a, cwd=REPO):
    try: return subprocess.run(a, cwd=cwd, capture_output=True, text=True, timeout=120).stdout.strip()
    except Exception as e: return ''

def versions():
    out = {}
    for m in ('magus', 'astra', 'arcana'):
        s = open(f'{REPO}/{m}/build.gradle.kts').read()
        out[m] = {'package': re.search(r'applicationId = "([^"]+)"', s).group(1), 'version': re.search(r'versionName = "([^"]+)"', s).group(1),
                  'version_code': int(re.search(r'versionCode = (\d+)', s).group(1))}
    return out

def last_build():
    """The last full build, from the release manifest that build_three.sh writes at its end."""
    p = SHIP + '/RELEASE_MANIFEST.json'
    if not os.path.exists(p): return {'command': './build_three.sh --rebuild-core', 'manifest': p, 'log_mtime_utc': None, 'unit_tests_passed': None, 'unit_tests_failed': None, 'gradle_result': None}
    d = json.load(open(p)); u = d.get('unit_tests', {})
    return {'command': './build_three.sh --rebuild-core', 'manifest': p, 'log': SHIP + '/logs/build_three.log',
            'log_mtime_utc': datetime.datetime.fromisoformat(d['generated']).astimezone(datetime.timezone.utc).strftime('%Y-%m-%dT%H:%M:%SZ'),
            'unit_tests_passed': u.get('total', 0) - u.get('failed', 0), 'unit_tests_failed': u.get('failed'), 'suites': u.get('suites', []),
            'gradle_result': 'BUILD SUCCESSFUL' if 'BUILD SUCCESSFUL' in open(SHIP + '/logs/build_three.log', errors='replace').read() else None,
            'core_sqlite_sha256': d.get('core_sqlite_sha256'), 'manifest_result': d.get('result')}

def artifacts(vs):
    names = {'magus': 'Magus', 'astra': 'AstraOperandi', 'arcana': 'ArcanaMagnum'}; out = []
    for m, v in vs.items():
        f = f"{SHIP}/apk/{names[m]}-{v['version']}-debug.apk"
        if not os.path.exists(f): out.append({'file': f, 'present': False}); continue
        cert = re.search(r'SHA-256 digest: ([0-9a-f]+)', sh(BT + '/apksigner', 'verify', '--print-certs', f))
        badge = sh(BT + '/aapt2', 'dump', 'badging', f).split('\n')[0]
        out.append({'file': f, 'present': True, 'bytes': os.path.getsize(f), 'sha256': hashlib.sha256(open(f, 'rb').read()).hexdigest(),
                    'package': v['package'], 'version': v['version'], 'version_code': v['version_code'],
                    'badging_matches': f"name='{v['package']}'" in badge and f"versionName='{v['version']}'" in badge,
                    'signing_certificate_sha256': cert.group(1) if cert else None, 'channel': 'debug-signed APK, sideload'})
    return out

notes = json.load(open(RUN + '/CHECKPOINT_NOTES.json')) if os.path.exists(RUN + '/CHECKPOINT_NOTES.json') else {}
tasks = json.load(open(RUN + '/TASK_GRAPH.json'))['tasks'] if os.path.exists(RUN + '/TASK_GRAPH.json') else []
cov = json.load(open(RUN + '/COVERAGE_SUMMARY.json')) if os.path.exists(RUN + '/COVERAGE_SUMMARY.json') else {}
vs = versions(); build = last_build(); arts = artifacts(vs)
commit = sh('git', 'rev-parse', '--short', 'HEAD'); dirty = [l for l in sh('git', 'status', '--short').split('\n') if l]
head_time = sh('git', 'log', '-1', '--format=%cI')
built_after_commit = None
if build['log_mtime_utc'] and head_time:
    # true when no tracked source file is newer than the build: the build ran on exactly the committed tree
    newest = max((os.path.getmtime(os.path.join(REPO, f)) for f in sh('git', 'ls-files').split('\n') if f and os.path.exists(os.path.join(REPO, f))), default=0)
    built_after_commit = datetime.datetime.fromtimestamp(newest, datetime.timezone.utc).strftime('%Y-%m-%dT%H:%M:%SZ') <= build['log_mtime_utc']
tests_ok = build['unit_tests_failed'] == 0 and (build['unit_tests_passed'] or 0) > 0
apks_ok = bool(arts) and all(a.get('present') and a.get('badging_matches') for a in arts)
certs = {a.get('signing_certificate_sha256') for a in arts if a.get('present')}
device = notes.get('device_validation', {'status': 'pending', 'note': 'no report from the owner\'s phone for these versions'})
gates = {
    'G0_authoritative_source': {'state': 'met' if commit else 'not met', 'evidence': f'local git repository {REPO}, commit {commit}; no remote configured'},
    'G1_baseline_reproducible': {'state': 'met' if build['gradle_result'] == 'BUILD SUCCESSFUL' else 'not met', 'evidence': build['command'] + ' from a clean checkout of generated assets; same machine only (no second environment tried)'},
    'G2_implementation_review': {'state': 'self-reviewed', 'evidence': 'reviewed by the same session that wrote it; no independent reviewer'},
    'G3_tests_passed': {'state': 'met' if tests_ok else 'not met', 'evidence': f"{build['unit_tests_passed']} JVM and Robolectric tests, {build['unit_tests_failed']} failed ({build['log']})"},
    'G4_native_build_verified': {'state': 'met' if apks_ok else 'not met', 'evidence': 'aapt2 badging matches package and version for each APK'},
    'G5_signing_identity_verified': {'state': 'met' if len(certs) == 1 and None not in certs else 'not met', 'evidence': 'one debug certificate on all three: ' + ', '.join(sorted(c or '?' for c in certs))},
    'G6_artifact_available': {'state': 'met' if apks_ok else 'not met', 'evidence': 'APKs in ' + SHIP + '/apk and sent to the owner in the conversation'},
    'G7_real_device_verified': {'state': 'pending' if device.get('status') != 'verified' else 'met', 'evidence': device.get('note', '')},
    'G8_release_approval': {'state': 'pending', 'evidence': 'owner decision; private sideload builds only'},
}
st = lambda *s: [t['id'] for t in tasks if t.get('state') in s]
cp = {
    'checkpoint_version': 1,
    'project': 'Magus / Astra Operandi / Arcana Magnum (Ceremonial Magick Study Tools)',
    'timestamp_utc': datetime.datetime.now(datetime.timezone.utc).strftime('%Y-%m-%dT%H:%M:%SZ'),
    'repository': REPO + ' (local only; no remote)', 'branch': sh('git', 'branch', '--show-current') or None, 'commit': commit or None,
    'uncommitted_files': dirty,
    'apps': vs,
    'active_task_ids': st('in_progress', 'partial'),
    'completed_this_session': notes.get('completed_this_session', []),
    'modified_files': sh('git', 'show', '--stat', '--format=', 'HEAD').split('\n')[:-1] if commit else [],
    'source_cursors': notes.get('source_cursors', {}),
    'coverage': cov,
    'research_evidence_ids': notes.get('research_evidence_ids', []),
    'validation_runs': [dict(build, no_tracked_file_newer_than_this_build=built_after_commit)] + notes.get('validation_runs', []),
    'release_artifacts': arts,
    'release_gates': gates,
    'device_validation': device,
    'known_regressions': notes.get('known_regressions', []),
    'blockers': notes.get('blockers', []),
    'required_owner_actions': notes.get('required_owner_actions', []),
    'decisions': notes.get('decisions', []),
    'remaining_ready_task_ids': st('queued'),
    'next_task_id': notes.get('next_task_id'),
    'exact_next_actions': notes.get('exact_next_actions', []),
    'rollback_reference': notes.get('rollback_reference') or (sh('git', 'rev-parse', '--short', 'HEAD~1') + ' (previous commit)'),
    'usage_observed': notes.get('usage_observed', {}),
    'environment': {'disk_free_gb': round(shutil.disk_usage('/home').free / 1e9, 1), 'toolchain': 'JDK 17, Gradle (offline), AGP 8.7.3, Kotlin 2.0.21, compileSdk 34'},
}
os.makedirs(RUN, exist_ok=True); tmp = RUN + '/CHECKPOINT.json.tmp'
json.dump(cp, open(tmp, 'w'), indent=1, ensure_ascii=False); os.replace(tmp, RUN + '/CHECKPOINT.json')
print(cp['timestamp_utc'], 'commit', commit, 'dirty', len(dirty), '| tests', build['unit_tests_passed'], '| gates', {k[:2]: v['state'] for k, v in gates.items()})
