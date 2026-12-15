# ASTRA-MAGNUM Ω∞ 3.0: State Reconstruction, Two-App Reconciliation, Gap Matrix and Roadmap
*21 Nov 2026. Answers Part XXII, Actions 1–8. This file is the master link between OMNI-ANDROID (docs 00–11, 19 Nov), OMNI-ARCHIVE (docs 00–06, 21 Nov) and the new directive. Birth data is not stored here.*

## Action 1: Project state (verified, not assumed)
**Status codes:**
- **IT** = implemented and tested
- **IU** = implemented, untested
- **PI** = partial
- **DS** = designed only
- **PR** = proposed
- **MI** = missing

| Component | Where | Status |
|---|---|---|
| Corpus manifest, hashes, classification (1,713 files) | archive/ | **IT** (counts reconciled) |
| Full text + page-level FTS5 index (1,046 books, 138,576 pages) | archive/corpus.db | **IT** |
| Library concordance (368 entities, 133k page hits) | corpus.db `mentions` | **IT** (name match only) |
| Mined records: Agrippa II.22 tables, II.33 mansions; Picatrix III.7 (partial) | archive/mining/records/ | **IT** (arithmetic checked; text paraphrased with pages) |
| Natal engine (Swiss Ephemeris), 3 zodiacs, 9 house systems, dignities, mansions, stars | astro/ | **IT**: matches Astrodienst to 0.3″, Mathers' table to ~1′; Vertex 19°21′ Virgo and Fortune 22°29′ Leo confirm the directive's reference table to within 2′ |
| Almanac engine: phases, void-of-course, mansions, aspects, transits, stars, eclipses, hours, progressions, solar return | almanac/ | **IT**: eclipses and a lunation checked against known dates |
| Daily Codex content layer and 6 ICS calendars | almanac/, outputs | **IU**: content assembled from your library; not yet reviewed by you over a week |
| Correspondence content (planets, phases, 36 decans + Shem + Goetia, Hebrew, 80 practices) | fc/practice/content.json | **IU** (built 15–19 Nov; needs source tags) |
| Magus Core SQLite schema | omni/core | **IT** (19 Nov test) |
| Magus APK v1.0 (WebView), PWA, 4 web tools | fc/, Magus_System_v3.x | **IU**: to be retired into the apps |
| Native Android apps | — | **DS** (OMNI-ANDROID 08); not built |

## Action 2: Requirements from "Claude Input History Overview" that were missing or under-served
| # | Requirement (your words, condensed) | Was | Now |
|---|---|---|---|
| H1 | Daily I Ching hexagram, geomantic figure, Enochian/Greek/Latin letter of the day | Missing | Geomantic figures and Greek vowel **added to the daily brief today**. I Ching has no traditional planetary attribution, so it will be a draw (AO-DIV-2). Enochian letter weekly (exists in the curriculum) |
| H2 | Giordano Bruno memory palaces; visual memory-palace builder | DS (Memory Palace web) | AM-MEM module |
| H3 | Astrocartography for choosing the land | Missing | AO-ACG module (lines plus local space) |
| H4 | Physical-copy buy list; supplier list; budget $200–750/mo | Partly done (v4 list) | AO-GOAL-3 shopping planner tied to the budget |
| H5 | Passive content at work (audiobooks, podcasts, subliminals) | Plan v5 §4 | Sink Mode = AO-AUDIO |
| H6 | Hypersigils, bind runes, rune staves, knot, jar and cord spells | Missing | AM-SPELL library + AO-RIT planner |
| H7 | Multi-year reading plan of 250+ books tied to transits | v4 list (881 titles, phases) | AM-READ engine; reading phases already in the almanac |
| H8 | Lottery / gambling for quick money | Plan v5 logged tickets as workings | **Conflict with ASTRA-MAGNUM X.2, your newer directive:** gambling is never presented as a money strategy. Any ticket can still be logged as an experiment in the Ledger |

## Action 3: Two-app split (reconciled)
The ASTRA-MAGNUM split (knowledge app + daily-operations app) **replaces proposal P-08** (Magus + Magus Temple). Both decisions are yours; the newer directive wins.
- It keeps P-06's best idea: one shared core that owns the data, with the apps reading it.
- The 3D/AR Temple becomes a heavy optional module of App 1 (Atlas), not a third app.

| Layer | Contents |
|---|---|
| **Shared core** (Kotlin library modules + data files) | `core.sqlite` (read-only reference: entities, correspondences, sources, mined records, concordance); `user.db` (SQLCipher: profile, Ledger, journal, habits, progress); astro service (Swiss Ephemeris via NDK, with test vectors from the Python almanac); Daily Codex generator; calendar/reminder engine; AI service (local Gemma 4 E2B + optional cloud); search (FTS5); stable IDs (ARCHIVE-, ENT-, SRC-, RIT-, LES-) |
| **App 1: Arcana Magnum** (grimoire, academy, library) | Grimoire entries; spirit and angel pages; Knowledge Atlas (2D maps, 3D graph, Tree of Life; heavy 3D as a dynamic feature module); Academy curriculum and self-initiation tracker; Reader with citations; AI teacher; sigil/talisman/kamea workshop (design side); memory palace; specialised modules (GD, Agrippa, Heptameron, Picatrix, Solomonic, PGM, Enochian, Shem, Olympic, Orphic, Hermetica, Neoplatonism, Qabalah, 777, Tarot, Alchemy, Hekate, angelology, comparative myth) |
| **App 2: Astra Operandi** (daily operations) | Today dashboard (the Daily Codex); hours, Moon and void tracking; transits, progressions and returns; elections; ritual planner and Live-Update rite runner; six-slot routine and habit tracker; Ledger; goals and money planner; calendar/ICS and reminders; Sink Mode audio; widgets |

**Cross-app contract:**
- App 2 asks for a grimoire entry by `ENT-` ID, and App 1 opens it.
- App 1 schedules a lesson, and App 2's calendar receives a `LES-` event.
- Both read `core.sqlite` through a signature-protected ContentProvider.
- Both apps are signed with one key.

**Names:** provisional. Alternatives:
- *Clavis Magnum* / *Kairos*
- *Liber Lucis* / *Hora Magica*
- *The Codex* / *The Almanac*

Your current titles are fine as code names.

## Action 4: Gap matrix (by directive part)
**Priority:** **P0** = foundation, **P1** = first build wave, **P2** = second wave.

| Part | Requirement | Status | Missing / to do | Depends on | P |
|---|---|---|---|---|---|
| II.A | Grimoire entries with the 12 fields | Content exists, not structured into the 12 fields | Entry schema; fill from mined records + content.json; source tags | Mining T01–T02, core | P0 |
| II.B–C | Academy and self-initiation levels | Plan v5 grades + 52-wk reading + doc 06 | Levels/milestones/assessments as data; competency vs initiation flags | Cicero mined | P1 |
| II.D | 20 specialised modules | Sources located (concordance, cards) | Deep records per module | Mining | P1–P2 |
| II.E | Knowledge Atlas | DS (OccultAtlas spec) | Graph build from core; Tree view | Core | P1 |
| II.F | AI teacher with citations | FTS index exists | RAG service; refuse uncited claims; quiz/SRS | Core + model | P1 |
| III.1–2 | Natal engine, all systems + interpretation | Calc IT; interpretation templates only | Heliocentric, harmonic, lunar returns, midpoints, dispositor chains, configurations | — | P1 |
| III.3 | Forecasting (applying/separating, orbs, hierarchy) | Exact-time events IT | Orb windows, applying/separating flags, importance score, ZR, primary directions | — | P1 |
| III.3 | Asteroids / comets with importance filter | Main 4 + Chiron | On-device MPC/JPL element fetch; importance rules | Network permission | P2 |
| III.4 | Planetary hours with DST and local solar day | IT (Python) | Port + independent test vectors | Core | P0 |
| III.5 | Lunar system incl. 27 nakshatras, Arabic vs Western mansions | 28 Agrippa tropical/sidereal | Nakshatra layer; Picatrix mansions + images as a separate system | Mining Picatrix IV | P1 |
| III.6 | Void-of-course with definition and last aspect | IT (trad + modern) | Show last aspect + definition in the UI | — | P0 |
| III.7 | Decan walk with selectable frameworks | GD data IT | Picatrix/Agrippa decan images as alternative frameworks | Mining | P1 |
| IV | Daily correspondence engine, relevance-filtered | Codex IT (fills every field) | Relevance filter: show only factors that are active | — | P1 |
| V | Exact-instruction rituals (16 fields), source vs original labelled | Practice library (80) | Restructure into 16 fields; original/historical flags | Mining GD/Regardie | P1 |
| VI | Ritual planner, elections ranked, talismans, sigils, names repository | Elections MI; talisman data partly mined | Election scorer; kamea arrays verified from source; sigil SVG engine | Agrippa II.22 kameas | P1 |
| VII | Curriculum tracker, weekly/monthly reviews | Reading phases in the almanac | Progress state; review generators | user.db | P1 |
| VIII | Typed language system (12 types) | Templates exist | Type tags; generator rules; never misattribute | — | P1 |
| IX | Body, breath, herbal, nutrition with evidence levels and cautions | Plan v5 body program; daily foods | Materia DB with evidence and interactions; spine limits enforced | Mining herbals | P2 |
| X | Goals with practical + symbolic plans | Money goals known | Goal schema and Ledger links; no-gambling rule | — | P1 |
| XI | Dashboard | DS | Build | Core + Codex | P0 |
| XII | Calendar, reminders, limits, quiet hours | ICS IT | CalendarContract sync, AlarmManager exact alarms, WorkManager, notification budget | — | P0 |
| XIII | Astronomy vs symbolic visualisation kept separate | DS | 2D wheel (Compose Canvas); 3D sky (Filament/SceneView) | — | P2 |
| XIV | Settings | Partly specified (03, 05) | Settings schema | — | P0 |
| XV | Shared IDs and contracts | Archive IDs IT | ENT/SRC/RIT/LES ID registry | — | P0 |
| XVI | Android stack | Researched 19 Nov (docs 04, 07, 08) | Toolchain in workspace; first APK | — | P0 |
| XIX.4 | Acceptance criteria | — | In the roadmap below | — | P0 |

## Action 5: Research notes for the missing pieces
These reuse the 19 Nov research (docs 04, 07, 08) unless marked otherwise.
- **Ephemeris.** Swiss Ephemeris compiled through the NDK.
  - The AGPL licence is no obstacle for private, unpublished use. R-04 now applies only if you ever publish.
  - The Python almanac becomes the **test oracle**: the app must reproduce its event times within 1 minute.
- **Search.** SQLite FTS5 through a bundled SQLite (requery/sqlite-android). Android's built-in SQLite may not include FTS5, so this needs testing on the S24.
- **Calendar.** Write events into the Android calendar through CalendarContract, plus ICS export.
- **Alarms and background work.** Exact alarms (AlarmManager `setExactAndAllowWhileIdle`) for planetary-hour chimes; WorkManager for the nightly Codex build.
- **Records.** user.db encrypted with SQLCipher. Personal records never go to a free cloud AI tier (D-07).

## Action 6: The next phase (dependency-aware)
1. **Phase M (now): mine Tier A for app data.** No OCR detours.
   - T01–T02: the 100 highest-value books.
   - Each yields structured records with pages: correspondences, rituals in the 16 fields, names, tables, timings, materials.
   - The rest of the library stays machine-mined (concordance, cards) until needed.
   - Realistic pace: **5–8 deep records per session**, so Tier A takes about 12–18 sessions.
   - Mining runs in parallel with the build from step 2 onward.
2. **Phase B0: shared core.**
   - core.sqlite builder (records + content + concordance → entity registry with stable IDs);
   - astro service port and test vectors;
   - user.db schema;
   - Android toolchain in the workspace.
   - *Acceptance:* the hours, void and lunation vectors match the Python oracle; core builds reproducibly.
3. **Phase B1: Astra Operandi v0.1.**
   - Today dashboard (the Codex), hours ring, Moon/void banner, six slots with check-off, Ledger entry, ICS/CalendarContract, widgets.
   - *Acceptance:* a week of correct days on your S24, verified against the almanac.
4. **Phase B2: Arcana Magnum v0.1.**
   - Grimoire entries from the mined records, spirit pages, Tree of Life, search with citations, the Reader link to your PDFs by page.
5. **Phase B3:** elections, ritual planner, talisman/sigil workshop, curriculum tracker, AI teacher.
6. **Phase B4:** Atlas 3D, sky visualisation, materia DB, astrocartography, audio and Sink Mode.

## Action 7: Decisions
- **Integrated now** (straightforward, consistent with your choices):
  - modern GD Shem counting;
  - two-app split per ASTRA-MAGNUM, with the shared core;
  - Swiss Ephemeris allowed for private use;
  - no-gambling rule;
  - typed language system;
  - competency ≠ initiation.
- **Needs your approval:**
  - **(a) Start B0 after T01–T02 are mined, or after T01 only.** Recommended: after T01, with mining continuing alongside.
  - **(b) App names.**

## Action 8: Continuity
- 00_Status is updated with this phase.
- Next action: mine T01 deep records, starting with:
  - Regardie, *The Golden Dawn* (hexagram rituals, Rose Cross, consecration);
  - Agrippa II (kameas, seals);
  - the Heptameron (not yet located in the uploads; check the Peterson editions);
  - Picatrix III–IV (finish);
  - Kupperman, Bardon IIH and PME;
  - Dykes, Skinner's *Tables*.
