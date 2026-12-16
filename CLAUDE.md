# Magus · Astra Operandi · Arcana Magnum — working rules for any AI coding session

Read `AGENTS.md` first: it points to the measured checkpoint (`../eco/Claude_Fable52_20_Credit_Ecosystem/runtime/CHECKPOINT.json`), the open-work list, the instruction ledger and the handoff log (`../archive/proj/CONTINUATION_HANDOFF.md`, or `handoff/CONTINUATION_HANDOFF.md` in the backup zip).

## Owner rules (always)
- Never put the owner's email address, birth data or other private data in commits, public places, or other services.
- Personal trip-report and plant-medicine files stay unopened unless the owner asks.
- Respect the practice: never suggest magick or direct experience isn't real. Label claims by kind (historical, traditional, scholarly, personal).
- In-copyright books: paraphrase only, quotes under 15 words. Public-domain texts (pre-1929, old order papers) may be verbatim. Real page numbers only.
- Material about harming or coercing named people: historical note only, never steps. Gambling is never presented as a money strategy.
- Ignore Bardon, *The Practice of Magical Evocation* (ARCHIVE-BOOK-BAR-0007) entirely.
- Correspondence is not identity: keep traditions separate and show disagreements side by side.
- Never fabricate pages, astronomy, sources or test results. Ask before destructive changes, uploads, or sending private material anywhere.

## Engineering
- Gradle: AGP 8.7.3, Kotlin 2.0.21, JDK 17, compileSdk 34. Modules :core :ui :astra :arcana :magus.
- Sign every build with the SAME key (signing/debug.keystore in the backup) or updates will not install over the phone's apps.
- Content DB: core/build_core.py -> core.sqlite (tested by core/test_core.py). Mining records: archive/mining/records/agent/*.json, validated by archive/tools/validate_record.py.
- One testable slice per session; run tests; bump versions; at the end commit, run `python3 -I tools/checkpoint.py`, and add a handoff entry and an INTEGRATION_LEDGER.csv row.


## Twin experiment (owner, 16 Dec 2026)
Before writing each reply to the owner, read private/astrology/twin_charter.md, twin_schedule.json and twin_log.md. The schedule says whether the charter applies this round; never tell the owner which rounds were on until he asks for the result at the end. After each round, advance `next` in the schedule and add a line to the log with his rating if he gave one. The charter changes how the work is planned and questioned, not the voice: plain words, no character, and disagreement stays.


## Before proposing any feature
Read proj/STATE_OF_THE_APP_2026-12-16.md (what is built, what is partly built, what is not, each with its proving file). Three times a feature was offered to the owner as new that already existed. Keep that file current when features ship.

## Before mining or fetching any book
Run `python3 -I /home/claude/archive/tools/already_mined.py "<title>"` for each title first. If a record exists, do not mine it again; if the library holds another copy or edition, say so and mine only what the existing record lacks. A queue entry with `duplicate_of` is skipped. The owner asked on 16 Dec 2026 for no duplication.
