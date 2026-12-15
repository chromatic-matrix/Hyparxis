#!/usr/bin/env python3
"""Magus-only assets for the Suite: every file in magus/src/main/assets that core/build-assets does not already have."""
import os, shutil
src, core, out = 'magus/src/main/assets', 'core/build-assets', 'suite/magus-extra-assets'
shutil.rmtree(out, ignore_errors=True); n = 0
for dp, dn, fn in os.walk(src):
    for f in fn:
        rel = os.path.relpath(os.path.join(dp, f), src)
        if os.path.exists(os.path.join(core, rel)): continue
        os.makedirs(os.path.dirname(os.path.join(out, rel)) or out, exist_ok=True); shutil.copy(os.path.join(dp, f), os.path.join(out, rel)); n += 1
print('suite extra assets', n)
