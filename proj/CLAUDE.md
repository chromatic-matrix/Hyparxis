# Magus · Astra Operandi · Arcana Magnum — working rules for any AI coding session

Read `AGENTS.md` first: it points to the measured checkpoint (`../eco/Claude_Fable52_20_Credit_Ecosystem/runtime/CHECKPOINT.json`), the open-work list, the instruction ledger and the handoff log (`../archive/proj/CONTINUATION_HANDOFF.md`, or `handoff/CONTINUATION_HANDOFF.md` in the backup zip).

## Owner rules (always)
- Never put the owner's email address, birth data or other private data in commits, public places, or other services.
- Personal trip-report and plant-medicine files stay unopened unless the owner asks.
- Respect the practice: never suggest magick or direct experience isn't real. Label claims by kind (historical, traditional, scholarly, personal).
- Source fidelity policy v3 (archive/mining/policy/SOURCE_FIDELITY_POLICY.md): names, words of power, numbers always exact; public-domain components verbatim in full; in-copyright prose recorded as complete procedures with page anchors and in-app source view of the owner's own file. Real page numbers only.
- Baneful/coercive rites: full record with cautions and the owner's "no harm done" binding (labelled owner addition); dangerous steps, poisons and physical methods recorded in full with hazard flags, cautions and substitutes (owner ruling 13 Dec); builder's limit: preparations meant to poison or injure a person are named, not transcribed. Gambling material: built as tradition-labelled lookups at owner request (3 Dec), not as financial advice.
- Ignore Bardon, *The Practice of Magical Evocation* (ARCHIVE-BOOK-BAR-0007) entirely.
- Correspondence is not identity: keep traditions separate and show disagreements side by side.
- Never fabricate pages, astronomy, sources or test results. Ask before destructive changes, uploads, or sending private material anywhere.

## Engineering
- Gradle: AGP 8.7.3, Kotlin 2.0.21, JDK 17, compileSdk 34. Modules :core :ui :astra :arcana :magus.
- Sign every build with the SAME key (signing/debug.keystore in the backup) or updates will not install over the phone's apps.
- Content DB: core/build_core.py -> core.sqlite (tested by core/test_core.py). Mining records: archive/mining/records/agent/*.json, validated by archive/tools/validate_record.py.
- One testable slice per session; run tests; bump versions; at the end commit, run `python3 -I tools/checkpoint.py`, and add a handoff entry and an INTEGRATION_LEDGER.csv row.
