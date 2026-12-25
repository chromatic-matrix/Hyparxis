#!/bin/bash
# Reproducible build of the three apps from source, with tests, logs, hashes and a release manifest.
# Usage: ./build_three.sh [--rebuild-core]   (rebuild-core regenerates core.sqlite from the archive first)
set -e
SHIP=/home/claude/ship; OUT=/mnt/user-data/outputs; LOG=$SHIP/logs; mkdir -p $LOG $SHIP/apk $SHIP/daily
python3 -I tools/asset_ledger.py /home/claude/ship > $LOG/asset_ledger.log 2>&1 || { echo "ASSET LEDGER: SOMETHING WAS LOST"; cat $LOG/asset_ledger.log; exit 1; }; cat $LOG/asset_ledger.log
python3 -I tools/gen_pack_registry.py /home/claude/ship core/build-assets/packs_known.json > $LOG/pack_registry.log 2>&1 || { cat $LOG/pack_registry.log; exit 1; }
gradle --stop > /dev/null 2>&1; gradle :suite:assembleRelease > $LOG/build_suite.log 2>&1 || { tail -30 $LOG/build_suite.log; exit 1; }
ver() { grep -o 'versionName = "[^"]*"' $1/build.gradle.kts | cut -d'"' -f2; }   # APK names follow the gradle versionName
mkdir -p $SHIP/apk/previous; rm -f $SHIP/apk/previous/*.apk; for f in $SHIP/apk/*.apk; do [ -e "$f" ] || continue; mv "$f" $SHIP/apk/previous/; done
# Since 1.2.0 the shipped APKs are release builds (R8-shrunk, same signing key); debug builds stay in build/ as a fallback.
cp suite/build/outputs/apk/release/suite-release.apk $SHIP/apk/Hyparxis-$(ver suite).apk
# Since 0.23 (7 Dec 2026): the Tarot VerifyError of 0.21/0.22 came from R8 and is invisible to unit tests. Check every release APK's code.
for a in $SHIP/apk/Hyparxis-$(ver suite).apk; do
  python3 -I tools/scan_dex_verify.py "$a" > $LOG/dex_verify.log 2>&1 || { echo "DEX VERIFY FAILED: $a"; cat $LOG/dex_verify.log; exit 1; }
  python3 -I tools/check_16kb.py "$a" > $LOG/native_16kb.log 2>&1 || { echo "16 KB ALIGNMENT FAILED: $a"; cat $LOG/native_16kb.log; exit 1; }; done
cp core/build/daily/*.ics core/build/daily/*.pdf core/build/daily/daily_snapshot_2026*.json $SHIP/daily/
python3 -I tools/verify_outputs.py core/build/daily /home/claude/eco/Claude_Fable52_20_Credit_Ecosystem/contracts/daily_snapshot.schema.json > $LOG/verify_outputs.log 2>&1 || { cat $LOG/verify_outputs.log; exit 1; }
python3 -I tools/release_manifest.py > $LOG/release_manifest.log 2>&1 || { cat $LOG/release_manifest.log; exit 1; }
cat $LOG/release_manifest.log
