#!/usr/bin/env python3
"""Regenerate lib-astra / lib-arcana / lib-magus manifests from the three apps' manifests:
same activities, receivers and permissions, without the launcher entry, shortcuts or application attributes.
Run after changing any app manifest:  python3 -I tools/gen_lib_manifests.py"""
import re
for m in ('astra', 'arcana', 'magus'):
    man = open(f'{m}/src/main/AndroidManifest.xml').read()
    man = re.sub(r'<application[^>]*>', '<application>', man, count=1)
    man = re.sub(r'\s*<intent-filter>\s*<action android:name="android.intent.action.MAIN"\s*/>\s*<category android:name="android.intent.category.LAUNCHER"\s*/>\s*</intent-filter>', '', man)
    man = re.sub(r'\s*<meta-data android:name="android.app.shortcuts"[^>]*/>', '', man)
    man = man.replace('<manifest xmlns:android="http://schemas.android.com/apk/res/android">',
        f'<manifest xmlns:android="http://schemas.android.com/apk/res/android">\n  <!-- Library view of the {m} app for Magus Suite: generated from {m}/src/main/AndroidManifest.xml (no launcher, no app attributes). Regenerate with tools/gen_lib_manifests.py. -->', 1)
    assert 'LAUNCHER' not in man, m
    open(f'lib-{m}/src/main/AndroidManifest.xml', 'w').write(man)
print('lib manifests regenerated')
