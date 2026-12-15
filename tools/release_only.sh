#!/bin/bash
# Re-run only the release checks and manifest on an already built APK (13 Dec 2026).
set -e; SHIP=/home/claude/ship; LOG=$SHIP/logs; cd /home/claude/magnum
ver() { grep -o 'versionName = "[^"]*"' $1/build.gradle.kts | cut -d'"' -f2; }   # APK names follow the gradle versionName
cp suite/build/outputs/apk/release/suite-release.apk $SHIP/apk/Hyparxis-$(ver suite).apk
# Since 0.23 (7 Dec 2026): the Tarot VerifyError of 0.21/0.22 came from R8 and is invisible to unit tests. Check every release APK's code.
for a in $SHIP/apk/Hyparxis-$(ver suite).apk; do
  python3 -I tools/scan_dex_verify.py "$a" > $LOG/dex_verify.log 2>&1 || { echo "DEX VERIFY FAILED: $a"; cat $LOG/dex_verify.log; exit 1; }
  python3 -I tools/check_16kb.py "$a" > $LOG/native_16kb.log 2>&1 || { echo "16 KB ALIGNMENT FAILED: $a"; cat $LOG/native_16kb.log; exit 1; }; done
cp core/build/daily/*.ics core/build/daily/*.pdf core/build/daily/daily_snapshot_2026*.json $SHIP/daily/
python3 -I tools/verify_outputs.py core/build/daily /home/claude/eco/Claude_Fable52_20_Credit_Ecosystem/contracts/daily_snapshot.schema.json > $LOG/verify_outputs.log 2>&1 || { cat $LOG/verify_outputs.log; exit 1; }
python3 -I tools/release_manifest.py > $LOG/release_manifest.log 2>&1 || { cat $LOG/release_manifest.log; exit 1; }
cat $LOG/release_manifest.log
