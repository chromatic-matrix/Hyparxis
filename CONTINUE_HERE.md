# Hyparxis — continue development anywhere

Checkpoint: **Hyparxis 0.41.0-beta**, 8 December 2026. 360 unit tests pass, release checks pass. Git commit `17d0142`.
Formerly MagusSuite / Arcana Magnum / Astra Operandi / Magus. It is a private Android app (package `net.magnum.suite`).

## The four packages

| File | What it holds | Needed for |
|---|---|---|
| `Hyparxis-1-source` | The full Git history (`hyparxis.bundle`) and a plain copy of every source file. Also the content-database build scripts (`core-db/`), the project docs, rulings and prompts (`proj/`), and this guide. | Reading and editing the code, and any LLM or IDE work |
| `Hyparxis-2-private-assets` | Everything Git deliberately leaves out: the built content database (`core.sqlite`), seals, tarot plates, fonts and scripts cut from your books, your media, your test birth profile, and **your app signing key**. | Building an APK that installs over the one on your phone |
| `Hyparxis-3-mining-archive` | The book-mining records (one JSON per book), the reader briefs and protocol, the validator and tools, and the extracted figures. | Continuing to mine books and regenerating the content database |
| `Hyparxis-4-corpus` | `corpus.db`, the page-by-page text of your library (about 0.5 GB of text). | Mining more books without re-running OCR. Optional. |

**Keep package 2 private.** It holds the signing key (`signing/`). Without that key you cannot sign an update that installs over the current app; Android would make you uninstall it first, and the app's data would be lost. Don't upload it to a public repo or share it. Your books themselves (`/home/claude/lib`, 5.3 GB) are not included, because you already have them.

## Fast path: build the APK from source on your own computer

1. Install JDK 17, the Android SDK (platform 34, build-tools 34), and Gradle 8.14 (or let Android Studio provide them). Kotlin 2.0.21 is pulled in by Gradle.
2. Unzip package 1, then: `git clone hyparxis.bundle hyparxis && cd hyparxis`.
3. Unzip package 2 and copy its folders into the clone, at the same relative paths (they are laid out that way). This places `core/build-assets/`, `arcana/src/main/assets/tarot/`, `signing/`, and the rest.
4. Write `local.properties` with `sdk.dir=/path/to/Android/sdk`.
5. Run `gradle :suite:assembleRelease` (the project has no Gradle wrapper; Android Studio can also open the folder and build the `suite` module). The APK lands in `suite/build/outputs/apk/release/`.
6. Tests: `gradle testDebugUnitTest`. Robolectric runs on the JVM, so no phone is needed.

The full pipeline is `build_three.sh [--rebuild-core]`. It also regenerates seals, tarot plates and the database from your books and the mining archive. It expects these paths: `/home/claude/lib` (books), `/home/claude/archive` (package 3 and 4 contents) and `/home/claude/core` (package 1 `core-db/`). Edit the paths at the top if your layout differs.

## Layout of the code

- `core/` holds the engine and data. It has no UI.
  - `AstroEngine.kt` and `Instrument.kt` cover the sky.
  - `RitualTiming.kt` holds the rite scores.
  - `CoreDb.kt` reads the content database.
  - `PracticeData.kt` covers habits, palaces and the timeline.
- `ui/` holds shared Compose UI.
  - `Sacred.kt` has the bezels, damask, guilloché and celestial instrument.
  - `Portals.kt` has the lancet doorways, sigil chips and Book of Correspondences emblems.
  - `Observatory.kt`, `RitualBrowser.kt`, `The144.kt`, `SeptemRegna.kt`, `BookTables.kt` and `MyLibrary.kt` are the other main screens.
- `arcana/` is the Grimoire area (correspondences, Goetia, tarot, rites). `astra/` is the Cosmos area (hours, Moon, elections, natal). `magus/` holds the observatory assets.
- `suite/` is the app itself.
  - `SuiteActivity.kt` holds the five areas: Today, Cosmos, Grimoire, Workshop, Archive.
  - The other files are `TodayScreen.kt`, `Workshop.kt` and `SearchScreen.kt`.
- `tools/` holds the Python generators and checks. Run them with `python3 -I`. `tools/check_16kb.py` is the release gate.
- `proj/NEXT_SESSION.md` is the running log and to-do list. `proj/decisions/OWNER_RULINGS.md` holds every ruling you have made.

## Rules the project follows (give these to any new assistant)

- The app is private and for personal study only. Material from in-copyright books appears as extracted facts, tables, page references, and your own PDF pages rendered in place. It is never transcribed prose. Public-domain texts appear in full.
- Never fabricate pages, sources, seals, sigil geometry, pronunciations, astronomy or test results. Correspondence ≠ identity. Label the epistemic status of every claim.
- Your birth data lives in the app and in package 2 only. It never goes in Git or in shared docs.
- Every evocation carries a licence to depart with a no-harm binding. Only physical-harm specifics (poison doses, injuring methods) are withheld, and substitutes are given.
- Ask before destructive changes. No force-push, no history rewrite.
- Mining: one book at a time, following `mining/READER_BRIEF.md` and `MINING_PROTOCOL.md`, validated with `tools/validate_record.py`.

## Starting a new chat (Claude, Google AI Studio or another LLM)

Attach or upload `CONTINUE_HERE.md`, `proj/NEXT_SESSION.md` and `proj/decisions/OWNER_RULINGS.md`. Then say:

> "This is my Android app Hyparxis (Kotlin, Jetpack Compose, Gradle). Read CONTINUE_HERE.md, NEXT_SESSION.md and OWNER_RULINGS.md first. Restore from the git bundle in package 1 and the private assets in package 2. Continue from the open items at the end of NEXT_SESSION.md. Follow the rules in CONTINUE_HERE.md."

In a new Claude chat with a workspace:

- Upload all four zips (package 4 only if you will mine).
- Ask it to restore them to `/home/claude/magnum`, `/home/claude/core` and `/home/claude/archive` as described above.
- Ask it to run `./build_three.sh` to confirm it builds before changing anything.

## What 0.41 added

- **Doorways and chips:** lancet-arch doorways and sigil chips replace the plain text links in Cosmos and on the Moon tab. The natal action buttons no longer break.
- **Grimoire emblems:**
  - Every section of the Book of Correspondences now has a true emblem.
  - The Shem and Goetia lists show The 144's seals.
  - Decans and lunar mansions get dials, and Hebrew letters get bezels.
  - Lists are in traditional order: Goetia by number, the alphabet in order, and the decans from Aries.
- **Deduplication:**
  - There is one observatory, on Today, with "Travel in time". It is removed from Cosmos.
  - The Grimoire no longer repeats tiles that live in the Workshop, Archive or Cosmos.
- **Mining:** the Mesopotamian gods, demons and symbols tables (Black and Green) were mined into the book tables.
