#!/bin/bash
# Rebuild core.sqlite from the archive + mined records, test it, test the astro engine, and assemble both apps.
set -e
python3 -I /home/claude/core/build_core.py
python3 -I /home/claude/core/test_core.py
cp /home/claude/core/build/core.sqlite /home/claude/magnum/core/build-assets/core.sqlite
cd /home/claude/magnum
gradle -q :core:testDebugUnitTest :astra:assembleDebug :arcana:assembleDebug
cp astra/build/outputs/apk/debug/astra-debug.apk /mnt/user-data/outputs/AstraOperandi-0.2.0.apk
cp arcana/build/outputs/apk/debug/arcana-debug.apk /mnt/user-data/outputs/ArcanaMagnum-0.2.0.apk
echo BUILD OK
