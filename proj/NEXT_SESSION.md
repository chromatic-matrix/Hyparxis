# Next session (23 December 2026)

**Shipped:** 1.17 (tag v1.17): Abramelin 18-month planner with a list for every day, 255 word squares beside Mathers and Leitch, god-form practice, Reviews tab with the owner's decisions, four books.

**Shipped 23 December: 1.18.** The working temple (`core/WorkingTemple.kt`, `suite/TempleScreen.kt`): five rites performed by hand. Ready sigils (`suite/ReadySigils.kt`, `tools/flow/statements.py`). Three commissions by `tools/flow/gen_works.py`: talismans and sigil plates (442), tools and temples (321), hypersigils (144); registry `/home/claude/ship/flow_works.json` (add it to the flow_pack list).

**Owed when the pictures come:** engrave the true pentacle, seal, square or sigil into every "plain face" (`pentacle__`, `talisman__`, `seal__`, `amulet__` and `hyper__`; `sigil__` plates are already done in the app, face 52 percent). `room__<temple>-<side>` and `tool__play-*` are picked up by the temple by name.

"What you see" (tool `visions`, `suite/Visions.kt`): 645 described visions, each with its source, played one by one with voice, own pace and "Close your eyes". List made by `tools/flow/gen_vision.py`; the same script writes the Flow file `Hyparxis_Flow_VISION_PROMPT.txt` and the registry `/home/claude/ship/flow_vision.json`. Pictures join by file name (`vis__...`, `light__...`) on the angel, Goetia, god-form and Abramelin pages.

**When Flow pictures arrive:** `tools/intake_art.py`, look at every picture, then `tools/flow_pack.py <accepted> /home/claude/ship/flow_master.json,/home/claude/ship/flow_upgrade.json,/home/claude/ship/flow_vision.json <id> "<title>" <version> <out.zip>`.
- `light__*` pictures are on pure black: lay them over the camera (AR) and over other pictures by adding light, never as a rectangle.
- Two hall forms still have no commission line: Osiris (Hierophant) and Aroueris (Past Hierophant); colours are in Regardie, scan pp. 854-855.

**Waiting for the owner:** use of Dehn's Abramelin, Adept Magic, Liber Noctis, Liber Divinationum Speculorum and the six books in progress; the oil recipe (English or German text, scan p. 136); squares 28/3 and 28/4; Dehn or Leitch grid first.

**Repairs noted by a reader:** HGA-0007 squares 24/5, 27/6, 27/14 each hold two squares run together, 30/3 has a stray row; HGA-0002 carries 18 misquotes by Leitch (listed in HGA-0004).

---

# STATE, 23 December 2026: Hyparxis 1.16.0-beta shipped (tag v1.16)
- New: the deck "Golden Serpent, upgraded" (assets/tarot/gsu, git-ignored, made by tools/gen_upgraded_deck.py), shown first once, versions and the check under each card; "Names of this hour" (core/Testimonial.kt, suite/TestimonialScreen.kt, tools/gen_testimonial.py); ui/Upgrades.kt (better pictures take the old ones' place), painted ring dragons, a wide scene at the head of each tool; 14 more books and papers.
- Health check: database sound (no broken links, no blank names, no duplicate rites); 66 repeated entries and stray "None" cells removed in gen_mined_items.py; three unused functions removed; no tool without a screen; no duplicate tools; one 0.6 MB pair of identical pictures in assets/commons left alone. Tests: 643 in the full run, 642 passed; ritualsSpread failed because the test held on to a list that had been replaced (scroll helper fixed, passes); everyEntityPage failed once in the rerun inside the test tool's own layout call and passed alone. Not checked: the phone.
- Small thing to fix next: on "Names of this hour" the cards are as wide as their text; give the inner Column fillMaxWidth. One theory heading appears twice.
- Check before drawing the Supreme pentagram ritual: arrow direction of the Spirit pentagrams (record GDQ-0426).
- Pictures: OpenRouter used up. Hugging Face free allowance used up after eight pictures; the owner wants the Flow prompts used there too, so continue with FLUX 3 Klein (gr23) when it allows, from ship/flow_upgrade.json, dragons first.
- Waiting for him: 27 book reviews (6 + 7 + 14), whether the cloth photos are his.
- Next: Flow folder when he says it is ready; the Book of Abramelin (Dehn).
- Work only on his message; no automatic continuation.

# STATE, 22 December 2026, night: Hyparxis 1.15.0-beta shipped (tag v1.15)
- New: FlowArt.kt (pictures and films from packs, Living Pictures, 21 Visual Palaces), packs accept `film/*.mp4|webm`, seven more books (374 in all).
- Checks: FlowArtTest and BookPackTest passed, release build, dex, 16 KB and signature checks passed. Not run: the full test suite; nothing checked on the phone.
- Audit of his Flow folder: FLOW_INTAKE_AUDIT_2026-12-22.md. Cards not installed (72 of 78 changed). Do not write prompts that repaint a living painter's cards more closely; offer an original deck instead.
- Waiting for him: 13 book reviews (6 + 7), whether the four cloth photos are his, what to do about the deck.
- Next: when he says the Flow folder is ready, run intake_art.py, look at every picture, flow_pack.py. Then Summa Sacre Magice and the next first-subject books.
- Work only on his message; no automatic continuation.

# Next session (written 22 Dec 2026, after 1.14.0-beta)

- Shipped 1.14: kinds Theory, Worked rules and Chapter by chapter in "In your books"; 31 more books in the database; several packs at once, from the phone or Google Drive; packs can now bring books (`core/BookPacks.kt`, `tools/make_book_pack.py`).
- Google Flow library: FLOW_SYSTEM_2026-12-22.md. When he writes "Flow folder ready", follow its last section.
- Next mining: the eight books at the end of MINING_PLAN_FINAL_2026-12-22.md (838 pages), Sonnet readers, one at a time. New books go out as a pack.
- Waiting for him: the six reviews in the mining plan.
- Next building: tab backgrounds, spirits and genii pictures beside their entries, so Flow art lands in its place; Drive listing inside the app needs an OAuth client from him.
- Not tested on a phone: adding a book pack; choosing packs from Drive.

# Start here (new chat) — written 7 Dec 2026

> 13 Dec 2026: NO automatic continuation (owner ruling). Do not schedule send_later; work only on the owner's message.


Say to Claude: "Continue from the handoff". Claude should read, in this order:
1. /home/claude/archive/proj/NEXT_SESSION.md (this file)
2. /home/claude/archive/proj/decisions/OWNER_RULINGS.md (all owner rulings, including 6-7 Dec: substitutes not withholding, manuscript readings win, Daniel defaults, usage rules)
3. The last three sections of /home/claude/archive/proj/CONTINUATION_HANDOFF.md
4. /home/claude/archive/prompts/PROMPT_AUDIT_2026-12-06.md, section "Gaps ranked" (the build backlog)

## Working rules (owner, 7 Dec)
- Readers: Agent tool with model "sonnet", ONE at a time, brief = mining/READER_BRIEF.md + MINING_PROTOCOL.md; Opus only for hard image/manuscript books.
- Builds: one ./build_three.sh --rebuild-core per round, run in the background in ONE command that also clears */build/intermediates/*/debug once assembleRelease starts; then send the Suite APK.
- Never put local functions or runCatching/Result next to Double math inside Compose list lambdas: R8 made the Tarot VerifyError (0.21-0.22). tools/scan_dex_verify.py now gates every release.
- Reports short. Ask only for irreversible or privacy decisions.

## State
- Apps: Suite 0.25.0-beta / Arcana-Astra 1.27.0 / Magus 1.69.0 (built 7 Dec if the last build finished; otherwise rebuild).
  New in 0.25: whole-chart overview (elements, modes, hemispheres, stelliums, grand trine/T-square/grand cross/yod/kite), square checker (Arabic Languages tab), tarot cards on your chart and today's sky (spread "At a glance"), back stack capped at 40.
- Mined 6-7 Dec: all 18 Arabic uploads (D-01..D-18), Lucidarium, Planetary Magick (Denning), Stellar Magic (Nabarz), Esoteric Astrology (Bailey), Runic Amulets (MacLeod), Occult Encyclopedia of Magic Squares (methods), Runic Astrology (Lister), Natural Health (Keyes).
- Next readers (T1-T2 by queue): AST-0001 Astrology & Shadow Work, AST-0004 Sun Signs and Past Lives, then the CHA-*, ENO-0009/0014 and GDQ sigil/consecration papers (short).
- Open owner questions (defaults in brackets): Magic Squares key-number formula: Quick Guide vs entry tables [entry tables, they reproduce the squares]; Natural Health: show herb amounts [yes for non-toxic]; public figures' charts as test cases [keep as tests only, not shown]; Runic Astrology: two god-ruler lists conflict for 9 runes [show both]; Bailey: tropical assumed [tropical].
- Build backlog next: runic wheel (longitude -> rune, from AST-0007), name-to-square generator (PLM-0024), elements/modes weighting with Keyes's worked examples as tests (AST-0002), Bailey's three rulers and rays per sign (AST-0013), festival calendar, dream journal fields, then audit gaps 1-6.
- 0.25.0-beta built and delivered 7 Dec (commit d94f1de). Release-only rerun recipe: the tail of build_three.sh from '# Release builds' (after a daemon crash, clear */build/intermediates/lint* first).

## Round of 7 Dec (evening): Suite 0.26.0-beta, Arcana/Astra 1.28.0, Magus 1.70.0 — 340 tests, dex check clean
- Arcana home: arcana/Halls.kt (GrimoireHalls: 7 halls with mottoes, finder, lately-opened row, foldable; prefs "arcana_halls"); WheelOfYearCard; tile corner fittings.
- ui: Flourish (engraved rule) in every TopBar and Section. TopBar is taller: list-index-based smoke tests may need the content one item lower.
- core/ChartLore.kt: RunicWheel (Lister), EsotericRulers (Bailey Tab. VI), ChartWeights (Keyes), Festivals. Shown in Runes (Wheel tab) and astra ChartRead.
- Mined on Sonnet (cheap: 2 books 189k tokens; 10 short books 138k): AST-0001, AST-0004, CHA-0001/3/5/7/8/9, ENO-0009/0014, GDQ-0033/0034. The ten short ones are NOT in the 0.26 database yet (next rebuild).
- Notes: GDQ-0034 is catalogued "Jupiter" but is a Venus rite; GDQ-0033/34 Hebrew decoded from a symbol font: spot-check. AST-0004 Pisces zone 2 starts 29 Feb: treat 1 Mar as day one in common years.
- NOT done yet from the owner's list: Magus and Astra homes are still flat lists (give them halls too); remove the home shelf/tile duplicates (Pentacles, Goetia, Olympic appear in both); audit gaps 1-6 (catalogue rites, names table, evidence labels, regimen, stages 0-9, operation log); dream journal fields; chart wheel drawing; name-to-square generator; past-life zones and shadow-work practices screens; sigil designer.

## Audit of 7 Dec 2026 (AUDITOR-PRIME + OMNIAUDIT prompts)
Report is in the Project docs: claude/omni-android/12_Audit_2026-12-07.md (21 findings F-01..F-21, patch order at the end). Next build round starts with patches 1-5: -dontoptimize in proguard-suite.pro; lock the Magus WebView to file:///android_asset/; halls own their tiles; keys on user-record lists; rememberSaveable for inputs and the Arcana stack. Owner questions: keep the three standalone apps or Suite only? Is Play ever intended?
- 0.27.0-beta: audit patches F-01, F-03, F-02-stopgap applied and shipped; ten short sigil books now in the database. Remaining audit patches: F-14, F-13, F-02 (saveable), F-04, F-05, F-11, F-15, F-06, F-09/10, F-07/08, F-12, F-16.
- 0.28.0-beta (7 Dec): ui/PastLife.kt + tools/gen_pastlife.py (asset pastlife.json); audit F-11 (partial), F-13 (journal), F-14 (test) done. Mined on Sonnet: CHA-0004, CHA-0010, CHA-0011, GDQ-0267, GDQ-0276 (CHA-0010/11/GDQ-0267/0276 land in the DB at the next rebuild). Next: F-02 saveable state, F-04 birth data out of source, F-05 repo/CI (owner must create the repo), F-06 async loading, F-09/10 tokens; Magus and Astra homes get halls.
- 0.29.0-beta: F-02 mostly done (182 simple states saveable; the Arcana back stack itself is not). Mined: GDQ-0035, PLM-0031, PLM-0028, UNC-0013, TEC-0010, TAN-0003 (land in the DB at the next rebuild). THE-0005 (Angelic Sigils, 325 pp) still to do; give it a reader on its own.
- 0.30.0-beta: F-15 signs/Chaldean dedup (22 copies -> net.magnum.core.SIGNS/CHALDEAN); F-09 text 9/10sp->11, 11sp->12 in 77 files; Arcana home: TodayFold groups daily cards (home items now: TopBar 0, shelf 1, crash 2, Today 3, halls 4). THE-0005 mined (in DB next rebuild).
- 0.31.0-beta: ui Soft/Warn tokens (34 literals); Arcana RESTORABLE map restores the top argument-free screen after process death. Remaining colour literals ~250 (mostly drawings and named palettes, intentional).

## Round 0.32.0-beta (8 Dec 2026), commit ec958e5
- The Suite shell was rebuilt with five destinations: Today, Cosmos (Astra), Grimoire (Arcana), Workshop (the ui tools) and Archive (search, rooms and settings). The nav bar is the engraved SacredNavBar. Area.of() maps the old SKY/LIBRARY/PRACTICE/SEARCH names.
- New ui/Sacred.kt holds GuillocheBand, EngravedDivider, bezel/BezelMedallion, PlanetSeal, Folio, EnamelCard, ToolEmblem, CelestialInstrument, SevenRealmsStrip and ChapterHero. All the geometry is in core/Instrument.kt and tested in InstrumentTest.
- Today shows the instrument (rising degree at the left, the dial of unequal hours, the Moon phase, the planets) with a planet inspector sheet, three medallions, Continue cards and Folios.
- APK-03 fixed in magus_theme.js and covered by tools/test_magus_theme.py.
- Only the Suite is built now. 346 tests pass and the dex check passes.
- REF-0001 (776½) is mined: 66 tables, 1,741 rows. It is not yet in core.sqlite, so rebuild with --rebuild-core next round. Open owner question: is Liber Israfel public domain?
- The FMHY registry is at proj/research/TOOL_REGISTRY_2026-12-07.md.
- Next round:
  - Correspondence comparison view over REF-0001 and the 777/Skinner tables, with source columns.
  - Archive source viewer (RIGHTS-02).
  - Rights registry table (RIGHTS-01).
  - APK-01: TFLite 16 KB alignment.
  - APK-08: duplicate commons.
  - Rename once the owner chooses a name.

## Round 0.33.0-beta (8 Dec 2026)
- Tables of the books: the core book_table holds 524 tables. Archive → Tables compares a Key Scale row across all sources.
- The Cosmos has an Observatory with a time scrubber, built on computeSky.
- The planet inspector links to Liber 777 and the comparison.
- LiteRT 1.4.0 replaced TFLite. Native libraries are 16 KB-aligned, and tools/check_16kb.py is now a release gate (APK-01 closed statically).
- ThemeContrastTest passes for all 13 packs.
- The web pages' features are native (see research/WEB_PAGES_FEATURE_MATRIX.md for what is still open). WebImport copies the pages' storage on first start.
- 350 tests pass.
- REF-0005 (Cunningham) reader was running at handoff: check its record, then run --rebuild-core.

## Round 0.34.0-beta (8 Dec 2026)
- Correspondence graph (from the attr planet table): Workshop → Correspondence graph.
- Timeline gained Moon ingresses and void of course.
- Today gained Coming up (timeline) and the programme day (program_days.json made by gen_program_days.py from DAYS in practice.html).
- Guided ritual reader: beads and a source badge.
- REF-0005 (Cunningham) is complete, and core is rebuilt: 494 tables, 7,941 rows across 13 books after exclusions. The "524" given last round was the count before exclusions.
- 351 tests pass.
- Owner questions:
  - Should the folk-name cross-reference and bibliography of REF-0005 be tabulated?
  - Is Liber Israfel public domain?
  - Which app name?
- Next: transits, time lords and star windows in the timeline; a native herbal view (filter by planet, element and power over the Cunningham table); work-vs-free analytics; the rename.

## Round 0.35.0-beta (8 Dec 2026)
- Herbal: Workshop → Herbal, built on the REF-0005 Plant entries table and the book's health codes.
- Natal transits in the timeline (Sun, Mars, Jupiter and Saturn to the natal points, by the day).
- Work-vs-free analytics: program_days.json now carries a work flag.
- REF-0005 now has 14 tables: the folk names cross-reference (1,410 rows) and the bibliography (161 rows) were added.
- Owner ruling: Liber Israfel (1912) is public domain.
- 352 tests pass.
- Still waiting for the owner to choose an app name.

## Round 0.36.0-beta (8 Dec 2026)
- The app is renamed Hyparxis.
- The armillary sphere is now drawn as a 2D canvas (ArmillaryGeometry). Filament and the glb were removed, and the APK is 150 MB.
- Art:
  - PLANET_METAL (Agrippa I.24-30).
  - bezel() now has granulation and cloisonné.
  - Modifier.damask on the hero bands.
  - A ring of Hebrew planet names around the instrument (HEBREW_PLANET, GD spellings).
- BottomTabs is now a slim chapter strip.
- Florilegium (20 divisions plus hymns, built on CoreDb.ritualsMatching) is in the Workshop.
- Herbal.level() reads Cunningham's codes (G = safe).
- ScreenshotTest writes real Robolectric native renders to /home/claude/ship/screens. Review the contact sheet every round.
- 353 tests pass.
- Art program from the owner, NOT yet done:
  - Draco (dragon or ouroboros relief)
  - Egyptian, Coptic and Thoth inscriptions (need authenticated sources)
  - Portae Angelicae (four gateways)
  - Custodes
  - Corona Stellarum
  - planetary kingdoms (Throni, Hortus, Bestiarium, Gemmarium)
  - Musica Sphaerarum
  - Chronographia

## Rounds 0.37 and 0.38 (8 Dec 2026)
- Septem Regna (ui/SeptemRegna.kt) shows each planet's throne, gems, garden, beasts, metal and perfumes, music and hours. Sources: Liber 777 (planet path row), the attr planet table, Cunningham and Greer.
- ouroboros() is drawn from geometry. The Today inspector opens a planet's realm.
- REF-0008 (Greer, Natural Magic) is mined: 183 entries and 14 tables. Core now holds 510 tables (9,848 rows) from 14 books.
- build_core accepts a table's "name" key as its title.
- 353 tests pass.
- Art still open: Portae Angelicae, Custodes, Corona Stellarum, Egyptian inscriptions (needs authenticated sources), Musica Sphaerarum audio.

## 2026-12-08 — Hyparxis 0.40 shipped (commit 1d5d0f9, 358 tests)
- RitualTiming (core): per-rite score 0-100 + label (Excellent/Good/Fair/Wait), reasons; "✦ Best now" in Rituals; "Timing now" Folio on each rite with best 3 hours over 7 days; "Best rites now" on Today.
- SourcePagesInline: rite "The full words, as printed" renders the owner's own linked PDF at the cited pages (link per book from rite page or Archive → My library).
- The 144 (Moone 2021): 72 enns on Goetia pages, 72 Shem seals + psalm verses on Shem pages, Today, Recitations.
- Heptameron circle names fixed.
- Next: Portae Angelicae, Custodes, Corona Stellarum, Musica Sphaerarum tones, time lords/star windows in Timeline, mining REF-0012/0016.

## 2026-12-08 — Hyparxis 0.41 (commit 17d0142, 360 tests)
- Portals.kt: lancet doorways (PortalGallery/PortalDoor, walking light, haptic, flash) and SigilChips replace text links (Cosmos Moon tab, chart workings, natal chips, rites for now, Grimoire connections, Today links).
- Book of Correspondences: KindEmblem per kind; Shem/Goetia rows use The 144 seals in bezels; DecanDial, MansionDial, Hebrew bezels, PlanetSeal; CoreDb.entitiesInOrder (traditional order); arcana://kind/<KIND> deep link.
- Dedup: ObservatoryHero on Today (Travel in time) replaces Cosmos ObservatoryCard; Grimoire halls hide ELSEWHERE tiles (Workshop/Archive/Cosmos homes).
- Mined REF-0012 Black & Green Mesopotamia: 17 tables (core now 529 tables, 16 books).
- Backup: 4 download zips (source+bundle, private assets+signing key, mining archive, corpus) + Drive folder "Hyparxis backup 2026-12-08 (v0.41)" holding CONTINUE_HERE.md, code-only zip, signing key zip, mining parts 01-04 (Drive upload limit ~4 MB per file; large assets download-only).
- Next: Mesopotamian symbols as a Grimoire room; Corona Stellarum; Custodes; doorway style for Workshop/Archive tiles; mine REF-0016 Praesidium, REF-0013.

## 2026-12-08 — Hyparxis 0.42 (363 tests; CHECKPOINT.json + SHA256SUMS in proj/)
- Almuten figuris now adds day (7) and hour (6) rulers via Natal.birthRulers() at the stored birth place. Test profile updated (private/).
- New rooms: Praesidium (Workshop, REF-0016 tables + RitualTiming scores), Occult Glossary (Archive, REF-0013, 301 headwords), Gods of Mesopotamia (Grimoire hall "The Ancient Temples"), Corona Stellarum (Cosmos header), Workshop/Archive tiles are doorways.
- build_core.py: list cells joined with "; ", dict rows follow column order.
- Disk: ~4 GB free; build needs it. Backup staging dirs removed (zips delivered earlier).

## 2026-12-08 — Hyparxis 0.43 (367 tests)
- Encyclopedia of Spirits (Grimoire, Choir of Spirits; arcana://spirits): REF-0017 Illes, 1,360 entries' labelled fields; filters planet/element/today/by need (appendix); see-also chips. Record covers fields only, not entry prose (reader flag).
- Queen Scale: Hebrew letters (paths 11-32) and Sephiroth (1-10) as enamel medallions from Liber 777 col. XVI via TreeOfLife.swatch; scaleMedallion() in Portals.kt.
- Search: rites/names first, then glossary, books' tables (12), then "Close in meaning"; readableDetail() cleans raw JSON in mined notes.
- Florilegium divisions are doorways; rites show timing badges; Protectio links to Praesidium.

## 2026-12-08 — Hyparxis 0.44 (369 tests)
- SacredCalligraphy.kt: SacredNames (777 col. V rows 3-9; row 8 stored misspelled, drawn as צבאות; Theban transliteration), textAlong/microLine/microRing, MicrographiaStar (realm hero), RosariumPlanetarum (Divine names list), InscriptionBand (ChapterHero, realm), CoronaHymnorum (realm folio: name, Orphic hymn Taylor, Heptameron, psalm).
- Illes REF-0017: "summary (own words)" for all 1,360 rows (four Sonnet passes A-D, E-K, L-R, S-Z); shown on spirit cards and searchable.
- Septem Regna keyed by start planet (Today's "Its realm" now opens the right realm).

## 2026-12-08 — Hyparxis 0.45 and 0.46
- 0.45: English gloss beside every decorative inscription (InscriptionBand caption, Rosarium "What it says", realm star note, instrument rim names, KindRow emblem gloss, Latin mottos "Latin · English", wordmark ὕπαρξις). Queen scale for zodiac (paths 15-29). Dictionary of Esotericism (Archive, REF-0006 Hanegraaff, 356 articles; build_core reads top-level articles/persons/movements lists as tables).
- 0.46: Draco.kt dracoOuroboros(): seven-colour (owner's circle palette) or planet dragon; scales, belly, crest, Theban cartouches (SOL … VENVS), head with horns/eye/teeth/frill/barbels, collar. Used in Septem Regna hero and round the Rosarium (Divine names).
- Owner shared three floor-cloth circle designs (uploads 49db51bc, c00ca071, 1f65a075) as work in progress; style reference only so far.

## 2026-12-08 — Hyparxis 0.47 (374 tests)
- MiningProgress.kt + tools/gen_mining_status.py (wired into build_three): Archive room "The Library's Ledger": 111/1,079 queue books mined.
- Hanegraaff REF-0006 full readings for Magic I-V, Hermetic Literature I/III/IV, Golden Dawn, Agrippa, Astrology I-V, Ficino, Jewish Influences III and V (long_summary, key_points, read_depth "full"); shown with a "Read in full" filter.
- AUTO-CONTINUE: owner asked for continuous development; a send_later message resumes this session ~45 min after each turn; every turn must schedule the next. Owner can say "stop".

## 13 Dec 2026: environment lost and restored from Google Drive
- The cloud workspace was replaced: repo, library, corpus.db, build assets, Android SDK, Gradle caches and every post-0.51 change were gone.
- Restored: source at 0.51 (code-only 0.47 zip + files recovered from the 0.47-0.51 git bundles; fresh git history), all 311 mining records as of 0.51, briefs and tools. Lost after 0.51 (to redo): REF-0010/0011/0009 repairs, SOL-0046, SOL-0091, SOL-0041, PGM-0004 partial.
- Main storage: Google Drive folder "Hyparxis project (main storage)" (id 18zaqjqU21k4wDsmX1k2Z72YUshdFigmd). Restore point "2026-12-13 restore point (0.51)" holds tgz parts < 3.5 MB each (the connector downloads at most 10 MB per file). ALWAYS back up in parts < 10 MB.
- Not restorable through the connector (over 10 MB): Hyparxis-1-source / 2-private-assets / 3-mining-archive / 4-corpus zips from 8 Dec (113-240 MB). The APK build needs 1 and 2 (build-assets, images, fonts, signing key) plus the Android SDK; awaiting the owner.
- Books: read from the owner's Drive per PDF (READER_BRIEF section 2); pymupdf installed.
- Owner ruling 13 Dec: completeness (READER_BRIEF 4a) — everything recorded in full with hazard/cautions/substitute; builder's limit: poison-for-a-person preparations not transcribed.

## 13 Dec 2026 (afternoon): full restore complete, Suite 0.52.0-beta built (377 tests pass)
- Owner attached the four 8 Dec backups and the book zips. Restored: source (newer files kept), private assets, mining archive figures, corpus.db, library (/home/claude/lib; 2,290 files, 1,262 unique). Re-created inputs: /home/claude/fc/practice/content.json (from MagusVault v3.2 practice_content.json), /home/claude/archive/master.pkl (rebuilt from the old core.sqlite source/source_file tables), lib/tarot_gs, lib/uploads/Moone 144, /home/claude/eco, potion-base-8M model, Android SDK at /opt/android-sdk (+ /opt/android/sdk link), signing/.
- build_three: owner-media steps skip when their source folder is gone (restored assets kept); release helpers now live in tools/ (release_manifest.py, verify_outputs.py, release_only.sh); one automatic retry of the unit-test tasks (Compose/Robolectric concurrency flake); Gradle runs online (no --offline) until the cache is warm.
- Library dedupe: archive/tools/library_inventory.py -> archive/LIBRARY_INVENTORY.json. 26 genuinely new books queued as ARCHIVE-BOOK-UPL13-001..026 (UPL13-023 Book of Thoth already mined as UPLD-2026E-01). Corrupt in the uploads (re-upload needed): khemetic.pdf, Frater Akenu - Magickal Curriculum.pdf, goetic.pdf, wealth magick Damon brand.pdf.
- Mined since restore under the 13 Dec completeness rule: REF-0010/0011/0009 passes, SOL-0046, SOL-0091, SOL-0041; PGM-0004 reader running.
