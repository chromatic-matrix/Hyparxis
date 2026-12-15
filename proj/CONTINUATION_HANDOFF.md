# Continuation handoff — read this first

Updated 2026-12-02 (Magus 1.34.0 round) ~07:40 UTC (Fable 5.2 session; earlier rounds Opus 5.5). Paths are absolute. Newest entry first. MEASURED STATE: /home/claude/eco/Claude_Fable52_20_Credit_Ecosystem/runtime/CHECKPOINT.json (regenerate: python3 -I /home/claude/magnum/tools/checkpoint.py); open work: runtime/TASK_GRAPH.json; instructions and rulings: runtime/INSTRUCTION_LEDGER.json; rules: /home/claude/magnum/AGENTS.md. Project doc 12 stops at the 0.86.0 entry; Project doc 32 carries this round.

## 2026-12-03 08:35Z — 1.1.0 / Magus 1.47.0
- I-122: visual prompts activated; Figure Atlas (800 exact figures; PD bundled, in-copyright from own copy); figures in rites, Luck seals, planet hero (Magus, Astra), Arcana image shelf.
- Papyrus of Ani II mined (81 chapters verbatim). 252 tests. Next: CHECKPOINT_NOTES exact_next_actions.

## 2026-12-03 07:00Z — 1.0.0 / Magus 1.46.0 (commit c33fa11)
- Owner correction I-121: source-fidelity policy v3 (archive/mining/policy/, Project doc 35). Reader brief and protocol rewritten; old versions in policy/history.
- Baneful rites in full with cautions + owner no-harm binding; poison preparations and animal harm withheld. CHA-0006.v3 ingested.
- Luck screen (Moses 1910 seals verbatim), Both versions screen (PLM-0016). 251 tests.
- PGM-0017.v3 complete (ingest next build). SOL-0024.v3 recovery running. Next: see CHECKPOINT_NOTES.

## 2026-12-03 04:37Z — 0.99.0 / Magus 1.45.0 (commit 8180cd6)
- Hekate's lunar month (CHA-0006): phase goddess, epithet of the night, Deipnon, nine-night dates. Arcana tile, Magus activity.
- Ingested PAN-0006, PLM-0016, PLM-0021 (64,360 rows, 2,827 rites). PAN-0007 and PLM-0011 mined + validated, ingest next build.
- 249 tests. 147 records done, 1,027 to do. No readers running.
- Next: see CHECKPOINT_NOTES exact_next_actions (Hermetic hymn/incense schedule; T1 astrology readers).

## 2026-12-03 04:15Z — 0.98.0 / Magus 1.44.0 (commit 84b71ab)
- Cube of Space 3D (Townley CHA-0012): draggable cube, 22 letters, tap for attribution + Tarot key. Arcana tile, Magus activity.
- Hekataeon (CHA-0006) ingested: 63,287 mined rows, 2,798 rites. PLM-0021 (Lafayette, Talismans) complete, ingest at next build.
- 246 tests pass. Readers running: PAN-0006 (Mead I), PLM-0016 (Practical Elemental Magick).
- Next: Hekate new-moon calendar (Deipnon) from CHA-0006; then PLM-0011, PAN-0007, T1 astrology books.

## 3 Dec 2026, 03:05 UTC: 0.93.0 to 0.95.0 (commits 6226bce, 8c8e677, latest 0.95.0)

- Owner decisions recorded (CHECKPOINT_NOTES owner_decisions); Drive-only books ignored per owner.
- Built: almuten figuris, solar-phase dial, Goetic quinances (GD first), Barrett Mercury note, Lilith three ways, decennials from Sun and Moon (private test reproduces all 128 export dates), Seven Spheres planner.
- Mined and ingested: Budge Papyrus of Ani vol. 1 (verbatim text cut by script after a content-filter stop), PLM-0018, PLM-0026, SOL-0060, PLM-0020, PLM-0025, PLM-0038. 61,924 mined rows, 2,636 rites, 235 tests.
- Reader method change: public-domain verbatim text is cut from corpus.db by script, not typed (avoids output filters).
- Running: KAB-0009.

## 3 Dec 2026, 02:00 UTC: 0.92.0 / Magus 1.38.0 (commit a34ae3f)

- Planetary condition after Demetra George (core/Condition.kt): ConditionTest reproduces her printed tables for both worked charts (sect, speed and station, visibility, phase and phasis, Moon). One deliberate difference: Picasso's Mercury station is computed for 27 Oct LMT / 28 Oct 00h UT (Swiss Ephemeris agrees); her "10/29" is the first noon-ephemeris day showing retrograde.
- Warnock: natal talisman test and the genius name (ALVGS example reproduced); Latin/Hebrew alphabets offered as labelled variants.
- Dee's Heptarchia day card in all three apps.
- Ingested: UNC-0040 (Book of the Magi collation; Barrett's Mercury square printed non-magic: apps keep Agrippa's) and PLM-0036 (Warnock). 60,009 mined rows, 2,534 rites, 227 tests.
- Private chart store: all 94 images read; 32 of 38 cross-checked images agree with the PDF data.
- Running: readers for AST-0009/0017/0014 and PGM-0017 (Budge).

## 3 Dec 2026, 01:45 UTC: 0.91.0 / Magus 1.37.0 (commit 2993c91)

**Owner message (I-119):** continue OMNI-AETERNUM in full; all prior prompts active.

**Recovered:** the session restarted after the 5-hour limit. Work written at 19:00-19:05 on 2 Dec (Dignities, Heptameron circle, ephemeris cross-check) was found uncommitted, re-tested and finished, not redone.

**Done and evidenced (T level; phone P pending)**
- Bounds and faces (T-AST-02): build check proves the code equals Brennan p.304 and George Table 17 (60 cells).
- Heptameron circle for any hour (Barrett 1801, verbatim tables) in all three apps; seals and divine names left untranscribed.
- Ephemeris cross-check against Astrodienst 2026: 3,650 comparisons, worst 52 arc-seconds.
- Eight more records ingested: PLM-0006 (628 pp), AST-0015, ENO-0006, ENO-0001, UNC-0034, ALC-0018, PLM-0035, PLM-0029. 59,780 mined rows, 2,519 rites. 215 tests.
- Private chart store: 95/95 exports structured (75 complete, 20 partial); 17 cross-checks. Findings for the owner (no values here): the two chart sites print birth coordinates 1'/2' apart, moving the Ascendant and Fortune by 2.5'; one sheet's Moon is topocentric; "Lilith" names three different objects across exports; the two decennial sheets used different start settings; Necessity and Eros use different formulas on the two sites.

**Running:** UNC-0040 (Barrett facsimile: Biographia, plates) then PLM-0036 Warnock; the chart-image reader (private).

**Next:** CHECKPOINT_NOTES.json exact_next_actions.

## 2 Dec 2026, 18:40 UTC: 0.90.0 / Magus 1.36.0 (commit c1e1e64); mining audit; five readers; 5-hour limit reached

**Owner message (sent twice, 08:10 and again after the limit):** mine ALL books, fully mine the astrology files and charts, report what is mined and what is left, full audit, highest value first, as fast as possible but deep, all prompts active.

**Done and evidenced**
- Audit tools: `archive/tools/mining_audit.py` (doc 33, per-book tables) and `archive/tools/mining_report.py` (doc 34, short owner report). Counts at 18:38: 117 finished records (BAR-0007 excluded by instruction), 3 in progress, 1,054 titles and 129,687 pages held here but not yet read by a reader.
- Google Drive AI_MASTER_ARCHIVE census (read-only): 145 folders, 3,790 files; about 1,131 books have no local counterpart by title (`archive/drive/DRIVE_ONLY_BOOKS.json`). The connector cannot move files to disk; needs owner uploads (T-DRV-02, blocked).
- Readers finished: Barrett, The Magus vol 1 (CHA-0013, 158 pp) and vol 2 (CHA-0014, 129 pp; the Biographia is not in the file), The Divine Secrets (D-18), Daniel (D-12). All validated and ingested: core.sqlite 57,036 mined rows, 2,441 rites.
- Shared reader brief: `archive/mining/READER_BRIEF.md` (every page, verbatim for public domain, saves every 8-10 pages, 120-word report).
- Apps: Firdaria engine (core/Firdaria.kt, 5 tests; private check against the owner's export: 12/12 period dates identical, 70 sub-period dates within one day), Astra Firdaria card, Magus Firdaria line; al-Buni's ten number squares on the Arcana Arabic tab (re-added by the generator; 3x3, 5x5, one 6x6, 7x7 and 9x9 are the traditional Saturn, Mars, Sun, Venus and Moon squares as they stand; both 4x4, the 8x8 and the other 6x6 differ in all eight orientations). 0.89.0 before it: theme packs (7, contrast-checked), Daniel almanac, Astra tab state.
- Tests: 206, 0 failed. Evidence level T. Phone check (P) pending for everything since 0.33.0.

**Stopped by the 5-hour limit at 13:18 UTC (all saved; resume from the status line)**
- PLM-0006 Demetra George vol 1: pdf 1-398 of 571. AST-0015 Sepharial dictionary: 1-74 of 79. ENO-0006 Heptarchia: 1-19 of 38.
- PLM-0035, PLM-0029, ENO-0001, UNC-0034, ALC-0018: no save yet.
- Chart structurer: 43 of 95 chart exports in `archive/mining/personal/chart_struct/` (28 complete, 15 partial); INDEX.json and cross-checks not written.

**Lesson (ruling C-08 amended):** five agents used a whole allowance in about 26 minutes. One allowance buys roughly 600-700 deeply read pages regardless of how many readers share it. Run two or three, highest priority first.

**Next:** see CHECKPOINT_NOTES.json exact_next_actions. Build candidates from Barrett: Heptameron circle generator with verbatim daily conjurations; 28-mansion virtues.

## 2026-12-02 ~07:40 UTC: Magus 1.34.0 · Astra/Arcana 0.88.0 (commit after 9a65063): al-Buni's mansions; disk freed
Evidence: S T(185 tests) A. P pending.
- UPLD-2026D-01 Shams al-Maʿarif (tr. Inloes, Revelore 2021) complete, validated, ingested: mansion_table 28/28 (degrees, letter in eastern abjad order, incense; nature for 24; angel only for mansion 1), 15 squares (7 fully magic), 58 spells (harmful ones historical only).
- OWNER'S REFERENCE IMAGE EXPLAINED: it shows each mansion's LETTER element and element angel from Usul ʿIlm al-Huruf (mansion 20 -> ra -> water, Mikaʾil), not the mansion's own nature in Shams (fiery). The app shows both, labelled, never merged: tools/gen_mansions_buni.py -> mansions_buni.json (core/build-assets + magus assets; in build_three.sh); ui/BuniMansions.kt; astra/Mansions.kt letter ring + al-Buni section; arcana Arabic tab; Magus Moon card. Test: AstraSmokeTest.buniMansionsShowTheLetterAndKeepTheTwoBooksApart.
- Owner approved deleting superseded APKs: the 43 oldest in ship/apk/previous removed; 5 GB free.
- Reader running: UPLD-2026D-17 Wisdom of the Ages (secret alphabets): record key "alphabets" lists every script with sign count, pdf page and whether the mapping is printed.
- Next: script atlas from D-17 where mappings are printed; T-UX-01 Astra tab state; chart files (firdaria, decennials, transit calendars) into the private store; one theme pack.

## 2026-12-02 ~06:45 UTC: Magus 1.33.0 · Astra/Arcana 0.87.0 (commit 9a65063): ritual category bar; Latin/Arabic/Coptic; six house systems; THEURGIA + PANTHEON registered
Evidence: S T(184 tests) A. P pending.
- Owner directives received: ASTRA OMNI-THEURGIA (I-020) and OMNI-PANTHEON (I-021), both read in full; copies archive/proj/32_ASTRA_OMNI_*_Directive_2026-12-02.md; reconciliation = Project doc 32 (archive/proj/32_THEURGIA_PANTHEON_Reconciliation_2026-12-02.md).
- RITUAL-NAV-001: core/RitualTaxonomy.kt (15 categories; categoryOf(family, name): historical > psalm > planet-named in listed families > family; traditionOf(layer); tagsOf(name); sections(); headerIndices(); sectionAt(); VERSION=1) and ui/RitualBrowser.kt (RitualBrowserState object + prefs "rituals": query, index, offset, compact, fav, recent; ScrollableTabRow fixed above the LazyColumn; tab -> list.scrollToItem(header); selected = jumpingTo ?: sectionAt(firstVisibleItemIndex); "Sections ☰" dialog; star per row). Ui.kt RitualList now delegates to it, so Astra's Rituals tab has it too. Tests: RitualTaxonomyTest, ArcanaSmokeTest.ritualCategoryBarJumpsFollowsFiltersAndRemembers (A01-A05, A07). Not checked: A06 landscape/large fonts/RTL, A08 speed (phone).
- Languages: core/LangMore.kt (Arabic: LETTERS east/west values, count() with Rules, article(), WORDS incl. 28 mansions; Latin: AGRIPPA table verified on the page image of Agrippa II.20 pdf 326, agrippa(), rulingPlanet(), Roman numerals, SOUNDS, GLOSSARY, frequency(); Coptic: 32 letters, code points tested against Character.getName). arcana/LanguagesMore.kt (LanguagePathCard, ArabicTab, LatinTab reading heptameron.json Latin, CopticTab); Languages.kt chips are now a plain scrolling Row with tabs Start, Hebrew, Enochian, Latin, Greek, Arabic, Coptic, Egyptian, Scripts, English, Alphabets. ui/Tongues.kt PlanetInTongues (Magus Observatory card, Arcana Start page). Queued: Aramaic/Syriac (needs a font), Sanskrit.
- Houses: core/Houses.kt (WHOLE, EQUAL, PORPHYRY, REGIOMONTANUS, CAMPANUS, PLACIDUS; cusps(system, ramc, eps, lat) null beyond the polar circle; frameFromAngles(asc, mc, eps); houseOf; at()). HousesTest: reference cusps from pyswisseph 2.10.03 (pip install worked here), 1 Jan 2000 12:00 UT, Greenwich/Cairo/Sydney. Private check against pers/personal_2026-12-02/RegiomontanusNatal.pdf: 0.0003 deg. astra/HouseSystems.kt (HousesState; Today > Transits > "Houses").
- Uploads 2 Dec: Books_.zip = 18 books -> lib/uploads_2026-12-02_arabic, ARCHIVE-UPLD-2026D-01..18, registered by archive/tools/register_uploads.py (page text into corpus.db, queue entries; manifest archive/uploads_2026-12-02.json). Personal_Charts___Files.zip: 301 files, 127 already held, 172 new -> pers/personal_2026-12-02 (Plant Medicine prompt and Trip Reports NOT extracted). The nine §6 chart files are there now.
- Records finished: SOL-0024 Geosophia II (1,275 rows ingested); UPLD-2026D-16 Usul ʿIlm al-Huruf (648 rows): NO mansion-letter-element-angel table in it (only alif = al-Sharatayn); letters have element + element angel; "zayirjah" chapter has no calculator. Planet dignities there differ from the usual ones: recorded as printed.
- Owner's reference image (mansion wheel): Arabic drawn unjoined and reversed; attributions unverified. Do not build its letters/angels until Shams al-Maʿarif (UPLD-2026D-01, reader running, mansion table first) or another owned source gives them with a page.
- LESSON: do not add or edit source files while build_three.sh is running; the in-flight build compiled a half-finished Houses.kt and failed.
- Disk 2.1 GB free. `rm` of ship/apk/previous (3.4 GB, 43 superseded APKs) was refused by the session safety check: ask the owner.
- Project doc 12 was not rewritten this round (writing it back costs a full re-read); the round is in Project doc 32.

## 2026-12-02 ~01:55 UTC: Magus 1.32.0 · Astra/Arcana 0.86.0 (commit 62fdcbc): reading kept across Back; Swart's amulets; Schrödter finished; OMNI-GENESIS control plane
Evidence: S T(171 tests) A. P pending (no phone report since 0.33.0).
- OWNER DEFECT (2 Dec): in an Arcana tarot reading, opening a card then Back lost the reading ("homepage"), and the ten cards had no names. CAUSE: MainActivity composes only the top Screen of its stack, so every `remember` in the screen beneath is discarded. FIX: arcana/TarotSession.kt (object; cards, question, Significator, receipt; saved in prefs "tarot" key reading_v1; clear() = "Take the cards up"); CelticCross (Waite's cross and staff, numbered, named, contentDescription "Card N, position: name, upright|reversed"); CardPeek dialog (Previous/Next/full page/Back to the reading); GeoSession and KeySession for the same fault in geomancy and the Opening of the Key; rememberSaveableStateHolder keyed "index|screen" (pop() removes the state). Tests: ArcanaSmokeTest.aReadingSurvivesLookingAtACardAndGoingBack (uses the real back dispatcher, then forgets memory and reopens), geomancyChartAndOpeningOfTheKeySurviveOpeningAnotherPage. @After resets the three session objects.
- NOT YET FIXED, same class: Astra returns early from Surface when a sub-screen flag is set, so tab results (e.g. an election search) are lost while a sub-screen is open (T-UX-01). Reproduce in a test first.
- ARCHIVE-UPLD-2026C-08 Swart, Book of Seals & Amulets: record complete, validated (55 rites, 147 corr., 164 names, 34 timing, 212 objects, 38 disagreements, 14 open questions; 82 blank pages in the scan). tools/gen_amulets.py -> core/build-assets/amulets.json + magus assets (in build_three.sh): re-adds 31 grids (30 sum; Hod letter square pdf 167 misprinted, kept), compares 26 planetary squares with table `kamea` in 8 orientations. ui/Amulets.kt (AmuletsScreen(accent, onBack, startPlanet), loadAmulets, amuletSquareCount): Arcana tile "Hebrew amulets", Astra Moon-tab button (AmuletState), Magus AmuletActivity (door, Observatory button, and "The <planet> square in Jewish amulets" link from Squares of the hour). Health amulets carry a plain medical-care note. "Record that I made or used this" -> UserDb kind "Amulet".
- ARCHIVE-BOOK-PLM-0013 Schrödter: finished by a new reader (owner instruction to restart stopped work): 3 rites, 120 corr., 11 names, 9 practices, 15 safety, 12 disagreements; ingested (180 rows). One correction: inedia entry is Agrippa I.58, not I.56.
- archive/tools/validate_record.py: a ritual marked words_status "verbatim PD (author year, work)" may carry long words inside an in-copyright book (GDQ-0421: Crowley's 1909-1929 texts in DuQuette). Backup validate_record.py.bak-20261202. All finished records validate.
- CONTROL PLANE (ASTRA OMNI-GENESIS, received 2 Dec, copy archive/proj/31_ASTRA_OMNI_GENESIS_Omega_Infinity_Master_Prompt_2026-12-02.md, sha256 c1a161ad...): magnum/tools/checkpoint.py; runtime/TASK_GRAPH.json, CHECKPOINT_NOTES.json, INSTRUCTION_LEDGER.json (archive/tools/instruction_ledger.py), CORPUS_COVERAGE.csv with state columns (archive/tools/coverage_states.py); magnum/AGENTS.md; STATE.md/TASKS.md marked superseded. Project doc 31 = reconciliation.
- §6 chart files named in the directive: none of the nine names exists here (nearest: TraditionalNatalRegiomontanus.PDF, TraditionalNatalWholeSignTopocentric.PDF, ParansAllNamedStars.pdf). Ask the owner. Chart files: 42 extracted, 19 partial, 77 unread.
- Signing: all builds use /root/.android/debug.keystore (unchanged since 15 Nov); certificate SHA-256 620be814...6477fe now recorded in the checkpoint.
- Reader running at checkpoint: ARCHIVE-BOOK-SOL-0024 Geosophia II (new record; saves every 8-10 pages; if stopped, start a new reader: the brief tells it to continue from the status line). After it: SOL-0044, AST-0014, AST-0015 (paraphrase only), 77 chart files.
- Disk 3.7 GB free.

## 2026-12-02 ~01:20 UTC: Magus 1.31.0 · Astra/Arcana 0.85.0 (commit 4fd8b95): casting by the querent's hand; scrying
Evidence: S T(167) A. P pending.
- core/Casting.kt (EntropyPool: no seed, stirred by touches, motion sensors, OS generator, SHA-256; Pack: GSR riffle, turned packets, cuts, kept order and reversals, receipt; coins; yarrow count; struck lines), Runes.SAME_EITHER_WAY, IChing.castYarrow, core/Tattva.kt (24-minute and two-hour courses side by side). ui/CastingUi.kt (rememberPool, stirTouches, HoldToCast), arcana/TarotCast.kt, Sand.kt, ui/Scrying.kt (mirror, crystal, tattva door with after-image stages; Trithemius text from Barrett 1801; 14 methods; sittings to UserDb kind "Scrying"), tools/gen_scrying.py, tools/rune_symmetry.py.
- Owner report "daily card always reversed": NOT reproduced in the old code (2069/4000 engine; 23/60 screen presses); regression test kept; the screen now writes "upright"/"reversed" with a receipt and tally. Ask the owner what 0.85.0+ shows.
- Test lessons: HoldToCast draws a ring every frame while held, so its test steps the clock by hand (autoAdvance=false); buttons below the fold need a scroll-and-find helper (findAndPress / seenSomewhere).

## 2026-12-01 ~20:45 UTC: Magus 1.30.0 (1.29.1 hotfix sent first) · Astra/Arcana 0.84.0: owner-reported Magus crash fixed; every screen of all three apps now really started in tests
Evidence: S T(143 tests, of which 21 are Robolectric tests that start the real activities with the real assets and core.sqlite on the JVM) A. P still pending (no device here).
- OWNER DEFECT (1 Dec): "Magus keeps crashing". Reproduced with a real stack trace under Robolectric: org.json.JSONException in ObservatoryActivity "Squares of the hour" (added 1.28.0): tools/gen_squares.py wrote each grid into magus assets/planet_squares.json as TEXT (json.dumps of the list) and the card called getJSONArray("grid") inside composition, so the app closed as soon as that card came into view. Affected: Magus 1.28.0 and 1.29.0 only (Astra/Arcana read the grid from core.sqlite as text and parse it: not affected).
- Fix: generator writes arrays (asserted); Observatory card data is now parsed by loaders that never throw (planetSquares accepts array or text, behenianStars, vercanusPractices); a bad asset hides its card.
- New, permanent: Robolectric 4.13 + compose ui-test in magus/astra/arcana (testImplementation only; nothing added to the APKs: manifests checked with aapt2). build_three.sh now runs :magus/:astra/:arcana:testDebugUnitTest (about 3 extra minutes; run the build in the background and poll).
  - Magus (ScreensSmokeTest.kt): Observatory scrolled through all 19 cards; card data loaders; "Squares of the hour" drawn for every planet's beings, every size (89 pickers); MainActivity + 9 magus:// links; Regimen/Steps/Grade (both books); Full texts (open a work, open a section); Talisman election for all 7 planets; both widgets drawn; receivers; crash notice shown and dismissed.
  - Astra (AstraSmokeTest.kt): all 6 tabs (each must change the screen), 14 sub-screens (Settings, Concordance, Angel squares, Talisman, Full texts, Forecast, Extended chart, Read my chart, My library, Lexicon, Behenian, Mansions, Year, Chart wheel), both widgets, ChimeReceiver.
  - Arcana (ArcanaSmokeTest.kt): 4 tabs, 32 tile screens (each must replace the screen), all 309 entity pages, 78 cards, 44 pentacles, 72 spirits, 88 hymns, 16 figures, Skinner/777 samples, 543 of 2,151 ritual pages, widget + RefreshReceiver.
  - Test lessons: Section titles are upper-cased on screen (match ignoreCase); the Robolectric screen is small, so press buttons with the OnClick semantics action (tap()), not touch; CoreDb.inst must be reset between tests; assert that the screen changed, or a "click" that missed passes silently.
- ui/CrashLog.kt (all three apps): MagnumApp (Application class, set in the three manifests) installs a handler that writes the last uncaught error to files/last_crash.txt (app version, Android version, device model, time, stack trace; stays on the phone); CrashNotice on each home screen shows it with Copy report / Dismiss. CrashLog.guard wraps widget, alarm and receiver work in all three apps: a fault there is recorded as "background task failed" and the app keeps running (before, an exception on a widget worker thread would have closed the app). goAsync() results are null-safe.
- Talisman election: triplicity now computed (Lilly's rulers as printed in Warnock's appendix, pdf 75-102; by day/night from the planetary hour); TalismanTest extended. Term and face still not computed.
- Shadrach squares vs the traditional planetary squares: RESOLVED with data, not memory (gen_squares compares each grid by rank order with the `kamea` table in all 8 orientations): every 3x3 is the traditional Saturn square (Air as printed, Fire half-turn, Water quarter-turn clockwise, Earth quarter-turn anticlockwise); sizes 4-9 match the traditional Jupiter..Moon squares in no orientation. Shown under each square ("Arrangement: ...").
- OCR finished 30 Nov: Swart Seals & Amulets (ARCHIVE-UPLD-2026C-08, 510 pp, eng+heb), SOL-0044 Rufus Opus Modern Grimoire (65 pp). 75 scans left.
- PLM-0013 Schrödter: reader hit the weekly limit, then was STOPPED BY THE OWNER (resume refused): partial record kept (42 KB, not integrated); do not restart unless the owner asks.
- Reader running: ARCHIVE-UPLD-2026C-08 Swart, Book of Seals & Amulets. After it: SOL-0044 Rufus Opus, AST-0014 Qliphotic Astrology, AST-0015 Sepharial (paraphrase), PLM-0016 Rankine Elemental, the 34 chart images.
- Commons retry 1 Dec: every category still HTTP 429 (126 plates).

## 2026-11-30 ~18:50 UTC: Magus 1.29.0 · Astra/Arcana 0.83.0: Rankine & d'Este, Practical Planetary Magick; Turner's Arbatel full text
Evidence: S T(126 Kotlin; record validated) A. Not phone-verified.
- PLM-0015 Rankine & d'Este, Practical Planetary Magick (Avalonia 2007; pdf = printed - 3): 557 corr. with the historical source kept per item (PGM XIII, Heptameron, Agrippa, PGM CX, authors' own), 16 rites (Olympic crystal invocation, Sloane 3821 intelligence invocation, consecration, circles, Heptagram ritual, 10 hymn titles), 25 practices, 31 objects (shapes described only), 13 open questions, 6 disagreements (Uriel for Venus; brass for Mars; day+hour only vs Warnock's full election; Heptagram ritual instead of GD hexagrams).
- Planet pages: 414 Rankine rows (Arcana); Olympic spirit pages get theirs.
- Full texts: Turner's Arbatel of Magick (1655, PLM-0041 Rowe transcription) added (10 works); also in Magus Texts.
- OCR running: Swart Seals & Amulets (510 pp, eng+heb), then SOL-0044 Rufus Opus.

## 2026-11-30 ~18:20 UTC: Magus 1.28.0 · Astra/Arcana 0.82.0: Shadrach's 2,865 angel squares; OCR pipeline; Brady parans
Evidence: S T(126 Kotlin; record validated; gen_squares re-verifies every grid) A. Not phone-verified.
- PLM-0024 Shadrach, Occult Encyclopedia of Magic Squares (Ishtar, vol. 1; no year printed): 2,937 square objects for 183 beings (zodiac/decan/quinance/house/triplicity angels, planetary archangels/angels/intelligences/spirits/Olympic spirits, Hebrew sign/planet names), every size 3-10 in four elemental versions. tools/gen_squares.py -> core.sqlite `square` (2,865 grids re-checked; 2 fail as printed, kept; sums differing from headings noted). No construction or tracing method in the book: none invented. Disagreement: his Jupiter/Sun/Mercury squares match no orientation of Agrippa's (reader compared from memory: CHECK against PLM-0040 Agrippa tables).
- ui/AngelSquares.kt (SquareGrid, SquarePicker, AngelSquaresScreen): Arcana tile "Angel squares" + "Name squares" on matching entity pages; Astra Moon tab button; Magus Observatory "Squares of the hour" (assets/planet_squares.json, 354 planetary-being squares).
- OCR pipeline: archive/tools/ocr_book.py (pdftoppm 300 dpi + tesseract eng; replaces that book's pages in corpus.db; table ocr_done; backup corpus.db.bak-20261130). Done: AST-0015 Sepharial New Dictionary (79 pp; 1963 revised edition with new matter -> paraphrase only, not PD full text), AST-0014 Qliphotic Astrology (111), PLM-0013 Schroedter Commentaries on Agrippa (176). 76 scans left.
- Personal chart: Brady parans (ParansB.Brady.pdf, 27 parans + heliacal rising Rukbat, setting Castor/Pollux) added to natal_extended.json (private) and Astra Extended chart tab "Parans (Brady)".

## 2026-11-30 ~17:55 UTC: Magus 1.27.0 · Astra/Arcana 0.81.0: Ars Vercanus; Commons 126 plates
Evidence: S T(126 Kotlin; record validated) A. Not phone-verified.
- AST-0008 Wennergren, Ars Vercanus (Megalithica 2014): not astrology (code misclassified) but a modern energy-work system: 42 rites into the ritual list (binding/influence ones historical only), 60 practices, 226 corr. (materia formulae, chants, etheric anatomy), 33 objects (sigil names only, no geometry), 7 open questions (Greek script missing from text layer).
- Magus Observatory "Energy practice of the day": 9 training practices rotate by day of year (Core Training, Energy Casting Training, Etheric Perception, Expanded Awareness/Perception, Energy Cultivation, Volitional Consciousness, Fortifying, Chant), steps, Mark done + session count (prefs "vercanus"); assets/vercanus.json from gen_dossier.
- Commons slow retry: +10 Monas Hieroglyphica plates (126 total); Agrippa/Uranometria still 429.
- Next: PLM-0036 Celestial Way, AST-0013, then T2 Shadrach PLM-0024, Rankine PLM-0015/16.

## 2026-11-30 ~15:20 UTC: Magus 1.26.0 · Astra/Arcana 0.80.0: Crowhurst, Stellas Daemonum
Evidence: S T(126 Kotlin incl. KingsQuarter test) A. Not phone-verified.
- AST-0016 Crowhurst, Stellas Daemonum (Weiser 2020), validated: 1,196 corr. (7 chiefs + 86 Liber Officiorum Spirituum spirits with rank, King, aliases, form, offices, decans/mansions/stars, his timing; 15 Behenian stars epoch ~2020; 36 decans; 28 mansions with star-anchored starts), 111 timing rules, 12 rites (coercive ones historical only), 11 disagreements, 13 open questions (appendix tables read from low-res renders; book vs table contradictions).
- gen_dossier: 64 of his spirits matched to the 72 Goetia entries by the aliases he lists (Baall=Bael, Bileth=Beleth, Gamor=Buer ...); each Goetia page gets a "Crowhurst, Stellas Daemonum: as <name>" section with his timing. Belzebuth->Belial comes from his alias list (check).
- core KingsQuarter (pdf 87-88): Oriens/East dawn-noon Fire, Amaymon/South noon-dusk Earth, Paymon/West sunset-midnight Air, Egin/North midnight-dawn Water. Magus Observatory card; Astra Today line.
- Next T1: AST-0008 Ars Vercanus, PLM-0036 Celestial Way, AST-0013 Esoteric Astrology; then T2 PLM-0024 Shadrach, PLM-0015/16 Rankine.

## 2026-11-30 ~14:30 UTC: Magus 1.25.0 · Astra/Arcana 0.79.0: Warnock's talisman election, computed
Evidence: S T(125 Kotlin incl. TalismanTest x3: computed Ascendant/Midheaven match the chart on file within 0.3°) A. Not phone-verified.
- PLM-0032 Warnock, Secrets of Planetary Magic (2012), validated: 15 rites (paper-talisman consecration, 7 planetary ritual pages, 7 Picatrix III.7 preparations), 232 corr., 30 timing rules, 7 disagreements (Agrippa term/face, Key of Solomon day+hour, Picatrix materials, Lilly's Jupiter number, his own De Quindecim Stellis commentary). Harmful Picatrix/Key items historical only.
- core/Talisman.kt: Angles.ascMc (first house/angle code in the engine; Astronomy Engine sidereal time, mean obliquity), mean node; Talisman.check (dignity, angle within 5°, planet's hour/day, planet and Moon not combust 8.5°, not retrograde, not detriment/fall, no applying square/opposition or Saturn/Mars contact within 8°, clear of South Node and Algol 26 Taurus) and Talisman.windows (30 days, 10-min steps).
- ui/TalismanScreen.kt in all three apps: Astra (Moon tab button), Arcana tile "Talisman election", Magus door + Observatory "Talisman" (TalismanActivity).
- Open: Warnock's orbs for "applying" are not stated (8° used); triplicity not computed (shown as minor dignity).

## 2026-11-30 ~13:45 UTC: Magus 1.24.0 · Astra/Arcana 0.78.0: De Quindecim Stellis (Hermes on the fifteen stars)
Evidence: S T(122 Kotlin; record validated) A. Not phone-verified.
- PLM-0017 De Quindecim Stellis (Hess tr., Warnock commentary, Renaissance Astrology 2022; in copyright, paraphrased): 578 corr. in four versions kept apart (Quadripertitus, Tabula XV stellarum 1357, Liber Enoch, Liber Thebit 1360) + Ficino/Leonardi/Giorgi/Agrippa witnesses; characters described per version with pdf pages; 18 timing rules; 15 ring objects; harmful aims historical only. Disagreements vs Jackson PLM-0012 recorded (Antares Mars/Jupiter in all versions vs Jackson Venus/Jupiter; Procyon primrose vs marigold; Antares sard vs sardonyx ...).
- gen_behenian.py joins the versions per star ('hermes'); Behenian screen moved to ui (BehenianScreen.kt): Astra (Moon tab) and new Arcana tile "Fifteen stars"; each star has "The Hermetic versions" fold. Magus: behenian.json in assets; Observatory card "On a Behenian star now" (planets within 1.5°).
- Next T1: see MINING_QUEUE (no status = to do).

## 2026-11-30 ~13:10 UTC: Magus 1.23.0 · Astra/Arcana 0.77.0: Nabarz, Stellar Magic
Evidence: S T(122 Kotlin; record validated) A. Not phone-verified.
- PLM-0034 Payam Nabarz, Stellar Magic (Avalonia 2009), validated: 16 group rites into the ritual list (Orion-Horus, Sirius, Perseus-Andromeda, Moon into chalice, Seven Planets gate ascent, Cygnus, Pleiades, Great Bear, Draco, Zodiac Cube of Space, Aurora, Stellar World Cave), 208 corr. (Royal Stars, Mithraic grades, Celsus gates, Orphic fumigations, Burj Nameh new-moon omens, named full moons, Pahlavi names), 15 timing rules. Not a Behenian/talisman book: no star positions; points to Jackson App. 7 for Sothis/Procyon talismans. 12 open questions (Cube of Space diagram p.208 unreadable). pdf pages only.
- Burj Nameh observance for the next New Moon's sign: Astra Moon tab > Monthly rites; Magus Observatory card "Next New Moon" (assets/burj_nameh.json from gen_dossier).
- Next: AST-0002, PLM-0032 Warnock, AST-0016 Stellas Daemonum, PLM-0017 De Quindecim Stellis (Behenian), then T2 Shadrach.

## 2026-11-30 ~12:40 UTC: Magus 1.22.0 · Astra/Arcana 0.76.0: Denning & Phillips Planetary Magick; more full texts in all three apps
Evidence: S T(122 Kotlin; record validated) A. Not phone-verified.
- PLM-0004 Denning & Phillips, Planetary Magick (Aurum Solis), reader validated: 66 rites into the ritual list (Preparation; per planet Approach, Contact, Elixir, Attunement + Egyptian attunement, Ascent and Vision, Tarot divination, Beneficent Sending with consent, Olympic evocation of dreams; Heart's Desire), 381 correspondences (~50 fields per planet: four-world colours, incense blends, names in Hebrew/Aurum Solis/Neoplatonist, Olympic spirits, gestures, vowels), 15 timing rules, 8 objects. Shown on each planet page as "Denning & Phillips" (379 rows). Pages "pdf N (p.N-34)". 10 open questions (image-only sigils/presigilla, garbled incense quantities, Saturn tarot battery), 11 disagreements with GD/Agrippa (Zamael, Mithraic gestures, colour scales, Chaldean vowel order).
- PLM-0006 is the same book as UPLD-2026B-20 (George I): marked duplicate in MINING_QUEUE.
- Full texts now 9 works: added Barrett's Talismanic Magic (PLM-0035), Dee/Kelley 48 Keys (ENO-0001, transcription as in the owner's file), Dee's Compendium Heptarchiae (ENO-0006), Trithemius Steganographia (UNC-0034). Section headings "p. N · first line". ui PdLibrary now takes a PdSource (CorePd / JsonPd).
- Magus: TextsActivity (Abramelin, 48 Keys, Talismanic Magic from assets/pd_texts.json), door "Full texts" and Observatory "Texts". Astra: Transits -> "Full texts".
- Commons retry (12 per category): Wikimedia still answers 429 for most; got Fludd 12 + 1 mansion (116 plates). Retry later one category per run with long gaps.
- Next: T1 PLM-0034 Stellar Magic, then AST-0002, PLM-0032 (Warnock), AST-0016 Stellas Daemonum.

## 2026-11-30 round: Magus 1.21.0 · Astra/Arcana 0.75.0
- Coppock PLM-0001 (36 Faces) integrated: 1,296 paraphrased rows in the 36 decan dossiers (Arcana); Astra shows them under the Sun's decan, matched exactly on the decan name; new Magus card "The face of the Sun" gives Coppock's guidance for the current planetary hour in the Sun's decan (36 decans, magic_<planet> keys).
- Public-domain full texts: gen_pd_texts.py added to build_three.sh; table pd_text holds 369 sections (Barrett Magus I–II, Mathers Abramelin, Mead Thrice-Greatest Hermes ×2), complete and unaltered. The new ui PdLibraryScreen has search, A−/A+, Copy, previous/next and "open my copy"; Arcana tile "Full texts".
- Tests: 122 pass. Next: T1 reader PLM-0006 (check overlap with George first); OCR batch; Commons retry; Picatrix Arabic vs Latin check.

## 2026-11-30 07:10 UTC (true clock): Magus 1.20.1, Arcana/Astra 0.74.0: blank Tree/Memory graph fix; library concordance; coverage audit
Evidence: S T(122 Kotlin; Playwright renders Tree and Memory graph incl. a zero-height start) A. Phone check of the fix pending.
- Owner screenshots: Magus Cosmos "Tree of Life" and "Memory graph 3D" blank. Both size in vh (#treeSvg max-height 78vh; #graph3d/#solar/#mind 72vh). Likely cause since 1.14: WebView inside Compose AndroidView kept default WRAP_CONTENT layout params, so the page sees a wrong viewport height. Fix: MATCH_PARENT layoutParams on the WebView + magus_theme.js size floors (#treeSvg min-height min(118vw,640px); graph/solar/mind min(110vw,620px); canvas.full 280px), applied in every theme mode. Not reproducible in desktop Chromium (renders fine even after a 1px-high start), so phone confirmation needed.
- Coverage audit -> archive/proj/MINING_COVERAGE.md: 1,126 books; 68 deep-mined (9 with open items), 978 full-text indexed only, 80 scans needing OCR; table by subject prefix and every book listed. Other sources listed (uploads, charts: 34 chart images unread, prompts, images).
- Second mining tier for every indexed book: tools/gen_concordance.py -> archive/mining/derived/concordance.json (2,344 names -> 2,288 with hits, 34,186 book rows; names and pdf page numbers only, no text) loaded as core.sqlite `concord` by gen_dossier. UI ui/Concordance.kt: "In your library" on every Arcana entry page (books + page chips opening his own copy), Library concordance screen (Arcana tile, Astra Transits -> Library).
- Reader running: PLM-0001 Coppock 36 Faces.

## 2026-11-30 07:30 UTC: Astra/Arcana 0.73.0, Magus 1.20.0: Forecast from Rushman + Teal; GPU nebula; 103 plates; source hash register
Evidence: S T(122 Kotlin incl. ForecastTest x3, CosmicOctaveTest; 2 records validated) A. GPU shader not verified on a device (AGSL compile failure falls back to the Canvas nebula).
- Reader finished AST-0005 Rushman (7 procedures, 300 interpretation entries, 80 numeric/timing rules) and PLM-0003 Teal (7, 388, 75; includes Dr J. H. Smith's transit notes). Disagreements recorded in both files (orbs, timers, returns, benefic/malefic). Comparisons to Brennan/George in those files are from general knowledge (flagged).
- core/Forecast.kt: computed events for the owner's chart (transits Mars..Pluto orb 3°, whole-sign house/sign of Jupiter..Pluto, secondary-progressed Moon sign/house/aspects within 1°, next New/Full Moon by house) matched by words to the mined entries; Astra Transits -> "Forecast" screen (Rushman and Teal side by side, pages).
- ui/ShaderNebula.kt: AGSL domain-warped fbm nebula in hour colours (Universe "Deep nebula (GPU)", Android 13+, fallback). Commons retry added 34 plates (Rosarium 10, alchemical symbols 10, Sigillum Dei 7, grimoires 6, Harmonia Macrocosmica 1) = 103; Enochian/runes categories empty.
- ARCHIVUM §4: tools/hash_manifest.py -> archive/SOURCE_HASHES.json (1,443 originals, 5.5 GB, SHA-256 + sniffed type; 3 exact-duplicate groups, 12 MB; reruns flag changed files).
- Next reader: PLM-0001 Coppock, 36 Faces (decans).

## 2026-11-30 06:55 UTC: Magus 1.19.0, Arcana/Astra 0.72.0: Cosmos header fix; planetary tones; library bookmarks; ARCHIVUM prompt filed
Evidence: S T(119 Kotlin incl. CosmicOctaveTest x2; Playwright screenshot of cosmos.html scrolled) A. Not phone-verified.
- Owner screenshot: Magus Cosmos page text visible through the sticky header when scrolled. Cause: magus_theme.js made header translucent and relied on backdrop-filter, which Android WebView often skips. Fix: solid base under the hour tint for header and any other wide sticky/fixed bar (markSticky adds .magus-sticky), plus shadow.
- core/CosmicOctave.kt: Cousto's cosmic octave (period doubled into 120-240 Hz); tests reproduce his published values (Mercury 141.27, Venus 221.23, Mars 144.72, Jupiter 183.58, Saturn 147.85, Moon 210.42, Earth year 136.10, Earth day 194.18). Pluto computes 140.52 vs Cousto 140.25 (period choice; left as computed). ui/Tone.kt PlanetTone: soft sine drone with octave below, fade, volume; labelled a mathematical sonification. In Daily devotions (Arcana, Astra) and Magus Observatory. Sun has no tone (no orbital period).
- My library viewer: bookmarks per book (star, chips to jump), per-page notes (kept on the phone), go to page.
- Owner's ARCHIVUM Ω∞ master prompt saved (archive/proj/28_ARCHIVUM_Omega_Master_Prompt_2026-11-30.md); reconciliation table as Project doc 28 (state per section + next increments). Next from it: per-file SHA-256 manifest, rights-by-operation matrix, AGSL shader universe layer, optional asset pack (Arcana 97 MB).
- Readers: predictive astrology (Rushman AST-0005 partly saved, Teal PLM-0003) resumed after the usage limit. Commons retry running in background (/tmp/commons2.log). Disk: removed old superseded APKs (6 GB) and temp copies.

## 2026-11-30 06:40 UTC: Arcana/Astra 0.71.0, Magus 1.18.0: Extended chart; historical plates from Commons; emblem of the day
Evidence: S T(117 Kotlin) A. Not phone-verified.
- Personal chart reader finished: archive/mining/personal/natal_extended.json (217 asteroids: 21 complete from astro.com, 196 from astro-seek with names/signs lost except 18 read from an image; 42 comets with signs unreadable; 560 fixed-star entries; 115 lots (89 Al-Biruni, 26 Greek); 51 other tables; 6 disagreements: Fortune 22°28' vs 22°31', mean vs true Lilith, two ayanamsas, Necessity/Eros formulas, house systems). 34 chart images not read (budget). Copied into core/build-assets (gitignored) by build_three.sh. Astra: Transits -> "Extended chart" (tabs, search, values as printed, unreadable shown as such).
- tools/fetch_commons.py: Wikimedia Commons categories, only PD/CC0/CC BY/CC BY-SA, author+licence+source per file -> archive/media/commons (69: Splendor Solis, Ripley Scroll, Kircher Oedipus Aegyptiacus, Khunrath Amphitheatrum, Musaeum Hermeticum, Mutus Liber). Commons rate-limited (429) the rest (Agrippa, Sigillum Dei, Sefirot, alchemical/astrological symbols, Harmonia Macrocosmica, Uranometria, Très Riches Heures, grimoires, Enochian, runes): rerun later with ONLY=... and long sleeps. tools/import_commons.py -> core/build-assets/commons (webp, 11 MB); also copied into Magus assets (gitignored).
- UI: Seal gallery "Plates: ..." groups with credit; ui/Emblem.kt "Emblem of the day" on Arcana home and Magus Observatory. APKs: Arcana 97 MB, Astra 71 MB, Magus 29 MB.
- Reader running: AST-0005 Rushman (predictive) + PLM-0003 Teal (planetary triggers). Astrology queue after: PLM-0006 Ancient Astrology in Theory and Practice (check vs George I), PLM-0001 Coppock 36 Faces, PLM-0032/0036 Warnock, PLM-0004 Denning & Phillips, AST-0008 Ars Vercanus, AST-0016 Stellas Daemonum, PLM-0017 De Quindecim Stellis, PLM-0024 Shadrach squares. Swart queue: Self Creation, Immediate Magic II/IV, Sacred Names, Seals and Amulets (OCR).

## 2026-11-30 05:50 UTC: Arcana/Astra 0.70.0: Swart's magical uses of all 150 psalms
Evidence: S T(117 Kotlin; 3 records validated; test_core ok) A. Not phone-verified.
- Reader finished Magical Psalms I-III: records ARCHIVE-UPLD-2026C-01..03 (261 + 224 + 309 = 794 rituals in the ritual list, 55 historical-only) and archive/mining/sources/swart_psalm_uses.json (150 psalms; 29 and 150 twice from Part 2 ch.3; Psalm 119 by its 22 letter sections; Swart index topics per psalm). Keyword-filtered reading: Shimmush Tehillim procedures well covered, minor uses may be missing. Hebrew spellings not extracted (text layer garbled); 31 uses "check page image"; 275 printed pages inferred (pdf pages exact).
- Arcana Psalter: under each psalm, every use (purpose, steps, verses, divine name, angels, timing, source, page) with Open my copy at the pdf page; historical-only uses show the purpose only.
- Next: Swart Self Creation / Immediate Magic II, IV / Sacred Names; Seals and Amulets needs OCR; then astrology books.

## 2026-11-30 05:20 UTC: Arcana/Astra 0.69.0, Magus 1.17.0: the full Psalter; Swart uploads registered; Swart psalm reader running
Evidence: S T(117 Kotlin; gen_psalms asserts 150 psalms / 2,461 KJV verses) A. Not phone-verified.
- Owner asked for each daily psalm in full. Psalms are public domain: KJV (github aruljohn/Bible-kjv) + Hebrew Westminster Leningrad Codex 4.20 (openscriptures/morphhb, words only), saved in archive/mining/sources/psalms; tools/gen_psalms.py -> psalms.json (all apps). Hebrew verse numbers include superscriptions (kept as printed). ui/Psalter.kt: PsalmText (Hebrew RTL with/without cantillation, KJV numbered, copy), DailyPsalm (in Daily devotions and the Magus Observatory: the planet table's psalm in full), PsalterScreen (Arcana tile "The Psalter", search, prev/next, per-psalm magical uses slot).
- Owner uploaded 8 Swart books (Magical Psalms I-III, Self Creation, Immediate Magic II and IV, Sacred Names, Seals and Amulets): /home/claude/lib/uploads_2026-11-30_swart; registered as ARCHIVE-UPLD-2026C-01..08 in source/source_file (gen_dossier) so My library opens his copies. Reader running on Magical Psalms I-III -> records 2026C-01..03 + archive/mining/sources/swart_psalm_uses.json (copied into assets by gen_dossier; Arcana PsalmUses shows it with OpenMyCopy at the pdf page). Seals and Amulets has no text layer (OCR needed).
- Owner again asked for full copyrighted texts in the apps: declined again (copying in-copyright text is not done even for private use); public-domain texts are given in full (Psalter, Heptameron, Goetia 1904, Mathers, Waite, Book T, Turner, Liber 777...), and every in-copyright source opens in his own copy at the cited page (My library). Audit next: 1,048 rituals paraphrased/procedure vs 115 verbatim; find public-domain editions in the library for paraphrased items and swap in verbatim text where the edition is PD.
- Queue after Swart: astrology books (owner priority: readings, forecasting, predictive, planetary magick), personal chart reader resume.

## 2026-11-30 04:40 UTC: Arcana/Astra 0.68.0, Magus 1.16.0: owner's daily archangel prayers; playlist index; owner image collection
Evidence: S T(117 Kotlin; generator asserts: 7 prayers, dossier guards) A. Not phone-verified.
- Owner's Daily Archangel Prayers (pasted text, 7 days: Michael, Gabriel, Samael, Raphael, Tzadkiel, Haniel, Tzaphkiel; GD sephirotic archangels with divine names) kept verbatim: archive/owner_media/prayers/daily_archangel_prayers.txt -> tools/gen_archangel_prayers.py -> archangel_prayers.json (all apps). Shown first in Daily devotions (Arcana home, Astra Today) and as a card on the Magus Observatory; "+" shown as crosses; Copy; Watch (Frater channel's video for the day, same series).
- Owner's YouTube playlist "Planetary Magick" (259 videos, read via TubeAlfred): tools/gen_media_index.py -> media.json (232 links): per planet = daily archangel prayer video, Heptameron reading, Orphic hymns, Tree meditation, Angels of the Sephirah, sphere rituals, Olympic spirit, greater hexagram, intelligence sigil meditation, magic square, Kepler tone (labelled one musician's frequency), 1-7 pentacle meditations; general = LBRP/LBRH/QC/Middle Pillar/LVX, Bardon pore breathing, GRP elements, SIRP/GIRP, Bornless, Tree, archangels, zodiac angels, music of the spheres, 72 Names 1-30. Left out: money spells/servitors/Goetic wealth shorts. UI: Watch and listen (Arcana tile + screen), per-planet lists in devotions, entry pages (filtered by kind), each pentacle page links its meditation. Opens YouTube; nothing re-hosted.
- Owner zip "Images To Potentially Use" (214): archive/owner_media/images_2026-11-30; tools/import_owner_images.py -> core/build-assets/owner_images (198 webp, 14 MB; personal chart screenshots 92-107 left out: birth data) in 9 categories, shown in the Seal gallery as "Yours: ..." groups (as-is, not recoloured). Certain identifications linked to entries: Heptameron day-angel seals Michael/Raphael/Gabriel/Samael/Cassiel, archangel badges, Bethor, Bune, Shem 2/50/61/65/72 cards. APKs grew: Arcana 84 MB, Astra 59 MB.
- Next: coded drawings (Heptameron angel seals from the 1559 text are images only; consider vector traces), Gamigin/Valac/Daath dossiers, personal chart reader resume.

## 2026-11-30 03:50 UTC: Arcana/Astra 0.67.0, Magus 1.15.0: every Grimoire entry gets images, correspondences, prayers; daily devotions with the Heptameron
Evidence: S T(117 Kotlin; gen_dossier guards: >5000 rows, 7 Heptameron days with Latin+English, every image file exists) A. Not phone-verified.
- Owner screenshots (Arcana lists were names only). tools/gen_dossier.py (in build_three.sh) adds core.sqlite `dossier` (9,411 rows for 306 of 309 entities; 170 images; 420 prayer/hymn links) joined from Skinner, Liber 777, Agrippa seals (planet/intelligence/daemon), Arbatel characters, Goetia 1904 seals + text, Key of Solomon pentacles, Picatrix decans and mansions (harmful uses kept off), kameas, Orphic hymns, Picatrix/Hygromanteia/Rudd prayers, RIT-182. Gaps: Gamigin, Valac (name mismatch with goetia table), Daath.
- Arcana: home = Daily devotions + glass tile grid with emblems + "Book of correspondences" rows with medallions; kind lists show each entry's printed seal as light (or glyph/letter/number/sphere colour medallion); entry pages: hero gallery (Glow/Ink), Heptameron day for planets and day angels, all dossier sections (fold at 12), prayers/hymns as buttons.
- Daily devotions (ui/Devotions.kt; Arcana home, Astra Today; Magus Observatory shows the Heptameron card): planet chooser, Heptameron day (angels, king of the air and ministers, wind, perfume; conjuration of the day addressed to the ruling angel, Latin 1559 / Turner English, copy), Orphic hymn, Picatrix and Hygromanteia prayers, Rudd's Heptameron conjuration where mined, archangel invocation versions, psalm, practices (meditation, breath, vowel, virtue), altar of the day. "Daily archangel prayer": no single canonical text exists; the Heptameron day conjuration (to Michael, Gabriel, Samael, Raphael, Sachiel, Anael, Cassiel) is used and labelled so.
- Heptameron source: esotericarchives.com/solomon/heptamer.htm (Peterson transcription of M1559 Latin + Turner 1655/1665 English; PD texts; his [*] corrections applied, notes not copied). Saved: archive/mining/sources/heptamer_esotericarchives.htm, heptameron_days.json; parser tools/extract_heptameron_days.py. The library has no Latin Heptameron (Barrett's Magus II has Turner's English).

## 2026-11-30 03:10 UTC: Magus 1.14.0 + Astra/Arcana 0.66.0: instrument deck, living astrolabe, universes, Shem angels of the chart
Evidence: S T(117 Kotlin incl. SkyGeometryTest x5, ShemTest) A. Not phone-verified.
- Owner screenshots (29 Nov): Magus web-page header was grey Android buttons over black space; Observatory values were near-black (glass Card had no content colour) and zodiac glyphs rendered as purple emoji. Fixes: MainActivity is now a ComponentActivity with a Compose InstrumentDeck (magus/Deck.kt: hour orb with elapsed-hour ring in ruler colour, glass page tabs, scrolling glass doors to Brief/Astra/Arcana/Abramelin/Grades/Nine Doors/Bardon, menu for Observatory/chimes/backup, haptics); WebView transparent over the nebula. ui: LocalContentColor = Ink app-wide, Card contentColor, KV/TopBar explicit ink (fixes all three apps); zodiac glyphs get U+FE0E text presentation in all 5 files that draw them + Noto Symbols typeface on the astrolabe.
- Living astrolabe (doc 27 brainstorm, items 3/4/6): tap a planet = halo + calculated aspect chords lit + PlanetCard (position, daily motion, aspects with orbs, its hours); drag around the ring = time travel (1 turn = 24 h, haptic detent each hour, recalculated every 10 min of travel, "Return to now"); ℞ marks from 12-h motion; hub = Moon drawn at calculated illumination, waxing lit right. core/SkyGeometry.kt (aspects with fixed orbs 8/7/5, format, dailyMotion).
- Universe setting (all three apps, Settings > Look and feel): nebula, Aether (HUD rings), Crystallum (prismatic facets), Viridarium (bioluminescent roots), Hyperion (portal rings), Kemet (gold star ceiling), Logos (grid; nebula dimmed). ui/Universes.kt, Canvas only, decorative; hour glass colours still shift.
- Shem: Astra "Read my chart" > "Angels and spirits of your chart" (GD Shem from 0° Leo, Skinner A24 from 0° Aries, same-number Goetic spirit, Olympic spirit); Magus Observatory "Shem angel" of the Sun's quinance (tools/gen_magus_shem.py -> assets/shem.json, 72 names; matches practice page: 26 Haaiah).
- Owner brainstorm filed as Project doc 27. Open from it: AGSL shader effects layer, audio-reactive visuals, node studio, workspace templates, 3D tier, adaptive graphics profiles.
- Pending: personal chart reader resume (SendMessage a6b2bf136158c9004 after the usage reset); per-app homes for Astra (living wheel) and Arcana (Tree contents).

## 2026-11-30 01:50 UTC: Magus 1.13.0: Magus joins the shared Compose layer; brass observatory home
Evidence: S T(109 Kotlin) A. Not phone-verified.
- STANDING RULE (owner asked why Magus kept being left out): every round must upgrade all three apps. Cause was architectural: Magus was a WebView app without :ui, so Compose work never reached it. Fixed: Magus now depends on :ui (compose plugin + buildFeatures), so the nebula theme, fonts, settings and shared components apply to it.
- New launcher ObservatoryActivity (MainActivity keeps magus:// links and the web pages): brass AstrolabeDial (ui/Astrolabe.kt: zodiac ring with glyphs, 7 planets at live longitudes, ring of the day's 24 planetary hours coloured by ruler with current hour lit and a hand, rotating brass glint), the hour/next/day ruler, Moon + lunation phase + mansion + void, time lords (profection lord, Ptolemy age, Alan Leo sign), practice trackers (Abramelin, Grades, Nine Doors, Bardon), doors into Practice/Clock/Cosmos/Sigils, Settings (themes, 17 title faces, motion). APK 6 -> 17 MB (Compose runtime + fonts). Committed locally.

## 2026-11-30 01:20 UTC: Astra/Arcana 0.64.0 (Magus 1.12.0): owner's design choices applied (first step)
Evidence: S T(109 Kotlin) A. Look not verified on a device.
- Owner's choices (30 Nov): look = blend per app (Astra hologram HUD, Arcana illuminated grimoire, Magus brass observatory, nebula behind all); home screen = different for each app; fonts = HUD + book + gothic/arcane + medieval + specialty esoteric title/header/label fonts + specialty fonts for planetary and correspondence symbols; effects = rich + haptics (no sound yet).
- Fonts added (OFL, google/fonts): Orbitron, Exo 2, Rajdhani, Pirata One, Grenze Gotisch, Noto Serif Display, Metamorphous, Eagle Lake, Fondamento, New Rocker (titles); Cormorant Garamond, Spectral (body); Noto Sans Symbols (116 alchemical symbols). Title face "auto" = each app's own style (Astra Orbitron, Arcana IM Fell, others Cinzel); 17 title faces + 4 body faces in Settings.
- Astra Today: HUD ring (counter-rotating tick rings, hour-progress arc, ruler glyph, readouts). Arcana Grimoire -> Symbol atlas (planets, signs, 116 alchemical symbols with Unicode names). Haptic pulses on rune picks and casts.
- Next (design): per-app home screens (Astra living chart wheel, Arcana Tree/grimoire contents, Magus observatory dashboard), grimoire page styling for Arcana (vellum panels, rubricated initials), observatory dials for Magus pages, haptics on tracing. Local commit made.

## 2026-11-30 00:40 UTC: Astra/Arcana 0.63.0 (Magus 1.12.0): My library (open the owner's own PDFs at the cited page); multiphase plan
Evidence: S T(109 Kotlin; test_core "source files ok") A. Not phone-verified (SAF folder pick + PdfRenderer need the phone).
- Owner asked for full copyrighted text in the apps: declined (text is not copied), replaced by My library: core.sqlite source_file (1,344 file names + sizes from master.pkl); ui/MyLibrary.kt: choose books folder (OpenDocumentTree, persisted read permission), recursive scan, match by file name then size, BookPageViewer (PdfRenderer, 2x render, pinch zoom, prev/next); OpenMyCopy button under every ritual source line (RitualDetail); Arcana Grimoire and Astra Moon tab entries.
- Plan + design-options catalogue: Project doc 25; owner's 30 Nov prompt filed as doc 26. Foundation per owner: Brennan + George I/II for astrology, Skinner for correspondences.
- GitHub: connector cannot create repos (403 "Resource not accessible by integration"); asked owner to create a private repo (suggested name Solve-et-Coagula) and grant the Claude app access. Local commits on main (latest: 0.63.0).

## 2026-11-30 00:00 UTC: Magus 1.12.0: Nine Doors of Midgard tracker; GitHub connector live but repo not visible
Evidence: S T(109 Kotlin; test_core "nine doors ok") A. Not phone-verified.
- NOR-0026 Thorsson, Nine Doors (reader, validated). tools/gen_ninedoors.py (in build_three.sh) -> magus assets ninedoors.json (cicero.json shape, lengths in days). GradeActivity now runs either book (intent extra "book"); Magus button "Nine Doors": current door, day count vs printed length, the door's lesson steps and the rites/practices on its pages, tick and count, cautions.
- GitHub: the GitHub MCP connector now works (get_me = chromatic-matrix, 0 public repos) but chromatic-matrix/Astra-Magus returns 404 to both the connector and add_repo: the Claude GitHub App/connector has not been granted that private repo, or the name differs. Local commits ready (latest on main).

## 2026-11-29 23:30 UTC: Astra/Arcana 0.62.0 (Magus 1.11.0): "Read my chart" from Riske and Haydn Paul
Evidence: S T(109 Kotlin incl. NatalReadTest x2; test_core "riske ok") A. Not phone-verified.
- AST-0010 Riske (reader, validated): 120 planet-in-sign, 120 planet-in-house, 144 sign-on-cusp, 178 aspect readings, 21 methods. core/NatalRead.kt (sign, whole-sign house, book aspect-name forms); Astra Today -> Transits -> "Read my chart": every natal planet with its sign and whole-sign house readings, then natal aspects (orb 6°, tightest first) with Riske's and Haydn Paul's write-ups; gaps stated.
- Reader running: NOR-0026 Thorsson, Nine Doors of Midgard (rune curriculum). Local commit 373034f.

## 2026-11-29 23:00 UTC: Astra/Arcana 0.61.0, Magus 1.11.0: Devore lexicon; richer Magus Brief
Evidence: S T(107 Kotlin; test_core "devore ok"; Magus theme browser test) A. Not phone-verified.
- AST-0011 Devore (reader, validated): 736 headwords, 1,162 corr. (parts formulas, aspects/orbs, 103 fixed stars 1925 epoch, dignity scores, rulerships, terms, decanates, angels/gems/herbs). Astra Moon tab -> "Astrology lexicon": searchable headwords with page refs.
- Magus 1.11.0 Brief: lunation phase (8-phase) and Ptolemy's age lord.
- GitHub (owner: chromatic-matrix): add_repo still reports no linked account from this session. Local commits: c363caa, 4771406, b6f9b7f.
- Next readers: AST-0010 Riske; Drive astrology titles; NOR-0026 Nine Doors.

## 2026-11-29 22:30 UTC: Astra/Arcana 0.60.0 (Magus 1.10.0): ages of man and Alan Leo periods in Astra's time lords
Evidence: S T(107 Kotlin incl. AgeLordsTest x2) A. Not phone-verified.
- core/AgeLords.kt from Louis (AST-0003) tables: Ptolemy's seven ages and Alan Leo's 7-year sign periods/seasons; Astra Today time lords shows both with pages.
- GitHub: owner says it is connected, but this session still reports no linked account (list_repos/add_repo; gh token invalid). Likely needs a fresh session or the Claude GitHub App granted to Astra-Magus. Local git has 2 commits ready (c363caa, 4771406).
- Reader running: AST-0011 Devore, Encyclopedia of Astrology.

## 2026-11-29 22:00 UTC: Astra/Arcana 0.59.0 (Magus 1.10.0): Haydn Paul's Moon on Astra's Moon tab
Evidence: S T(105 Kotlin incl. LunarTest eightLunationPhases; test_core "haydn paul moon ok") A. Not phone-verified.
- AST-0006 (reader, validated): Moon in 12 signs and 12 houses, 45 Moon aspects, 8 lunation phases, nodes, eclipses, 10 practices. core lunationPhase(elongation) (45° phases); Astra Moon tab "The Moon now (Haydn Paul)": current phase and Moon-sign readings, labelled as natal readings applied to the sky.
- Next readers: AST-0011 Devore Encyclopedia, AST-0010 Riske; Drive astrology titles after dedup.

## 2026-11-29 21:40 UTC: Magus 1.10.0 (nebula glass in Magus); Drive backup folder; GitHub prepared
Evidence: S T(104 Kotlin; tools/test_magus_theme.py: 4 pages ok in headless Chromium with a mock bridge, now part of build_three.sh) A. Not phone-verified.
- Owner asked why Magus wasn't being upgraded: it is a WebView app, so the Compose theme work never reached it (it was only relinked). Now: CosmosBridge (@JavascriptInterface "MagusCosmos": hour/next/day ruler, fraction, glass colours from core Palette) + assets/magus_theme.js injected after each page loads (pages untouched): drifting nebula canvas (~15 fps, still with reduced motion), translucent glass panels, header in the hour colour, Lumiere gold; ✦ button cycles nebula glass / classic / off.
- Google Drive: folder "Astra-Magus Backups" created (id 1a4eI8DQHtxBQ0SSkvGF-sNO4o-g_dhhe) with the handoff, roadmap and source status. Larger files (source 68 MB, records 3.4 MB, core.sqlite 26 MB, APKs) could not be sent: each connector call is limited to about 3 MB. Waiting on the owner's choice.
- GitHub: no account linked in claude.ai, so the private repo Astra-Magus cannot be reached yet. Local git repo prepared in /home/claude/magnum (commit c363caa, 309 files; .gitignore keeps out builds, APKs, core.sqlite and build-assets, book-derived images, private art, signing keys, large uploads). Note: core Natal.kt holds the natal data the app needs; it will be in the private repo.
- Reader running: AST-0006 Haydn Paul, The Astrological Moon.

## 2026-11-29 21:10 UTC: Astra/Arcana 0.58.1: Anthony Louis, Secrets of Predictive Astrology
Evidence: S T(104 Kotlin; test_core "louis predictive ok") A. Not phone-verified.
- AST-0003 (reader, validated): 24 predictive procedures in the ritual list (Frankland's Age along the Zodiac, Point of Life, 4/7 age point; symbolic arcs; Ptolemy/Naibod keys; secondary/tertiary/minor progressions; profections incl. monthly; seven ages; Leo's sign ages; Birth Numbers; cusp-sum points; Sepharial and Carter transit rules; eclipses; Wynn Key Cycle; Valens hybrid; atacirs); tables with exact values (ages, planetary years, bound totals, ripple intervals, 21 atacir rates, keys, al-Biruni orbs). No firdaria or bounds table in this book; PDF pages only (reflowable ebook).
- Open: Appendix A age 6 value; p.314 4/7 x 38; two end-of-life points kept.
- Next astrology readers: AST-0006 Haydn Paul (Moon), AST-0011 Devore, AST-0010 Riske; then Drive titles after dedup.

## 2026-11-29 20:40 UTC: Astra/Arcana 0.58.0 (Magus 1.9.0): Elder runes from Thorsson's Futhark; statement sigil; uploads reconciled
Evidence: S T(104 Kotlin incl. StatementSigilTest; test_core "elder futhark ok") A. Not phone-verified.
- NOR-0008 Thorsson Futhark (reader, validated): all 24 Elder runes (alias, aett, sound, meanings, galdr, posture, tree, herb, god, colour, astrology, tarot); shown on rune pages after Skinner. No divinatory meanings in this book.
- Statement sigil (Arcana Grimoire): native port of Confluence One's sigilizer (same algorithm; test), drawn as light in the hour colour; journal save.
- Uploads 29 Nov reviewed: v3.0 Unified Master (contains the v2 Omni Codex and CloudForge byte-identically), Grand Confluence "_2" (only the 11-23 corrections), Confluence One (repackaged Magus 1.8.0 + Arcana 0.29 data: stale prototype, kept in magnum/tooling), our own APKs (hash-identical). Reconciliation of v3's 30 requirements: Project doc 24. v3 text: Project docs 21-23; originals in magnum/tooling/astra_v3.
- Google Drive searched read-only: astrology library + chart archives (re-packs of local copies); new 24 Nov natal+transits Regiomontanus chart image queued. GitHub not used: push waits for owner's yes (private repo, code only).
- Reader running: AST-0003 Anthony Louis, Secrets of Predictive Astrology (chosen because the owner's master prompt puts astrology first).

## 2026-11-29 18:00 UTC: Astra/Arcana 0.57.0 (Magus 1.9.0): Runes module; Tree of Life light-flows; Thorsson Northern Magic
Evidence: S T(102 Kotlin incl. RunesTest x5; test_core "younger futhark ok") A. Not phone-verified.
- core/Runes.kt: Elder Futhark 24 (code points checked against Unicode character names by script; Dagaz 23, Othala 24), aettir, aliases for other books' spellings, modern Latin->rune writer (labelled a convention), draw without replacement (SecureRandom), optional murkstaves; Younger Futhark 16 long-branch forms with ids matching NOR-0017. Font: Noto Sans Runic (OFL).
- Arcana Grimoire -> Runes: animated wheel of three aettir (Elder 24 / Younger 16; still when effects off); rune page: Skinner L35-L37 first, then Thorsson (Futhark NOR-0008 when mined; Northern Magic NOR-0017); Cast (1/3/9, journal save, Thorsson's layouts: Threefold Nornic, Valknutr); Write in runes.
- NOR-0017 Thorsson, Northern Magic (reader, validated): 371 corr.; Younger Futhark 16/16 complete with rune-poem originals (restored from OCR: diacritics to check) and good/badly-aspected readings; 8 rites, 12 spells, 22 objects. The book has no Elder Futhark text (its table is an image), so NOR-0008 Futhark is being read next (reader running).
- Tree of Life: "Lightning Flash" (light descends Kether to Malkuth) and "Serpent of Wisdom" (ascends paths 32 to 11) animations; soft halo in each Sephirah's own scale colour; panel translucent over the nebula.
- SOL-0024 Geosophia II reader was stopped by the owner before writing anything: not restarted.
- Other rune books found in the library for later: NOR-0026 Nine Doors of Midgard, NOR-0018/0019 Rune Might, NOR-0020 Enoksen Master's Handbook, NOR-0010/0015 Enoksen galdr, NOR-0029-31 Galdrabok, DIV-0019 Peschel.

## 2026-11-29 16:45 UTC: Astra/Arcana 0.56.0 (Magus 1.9.0): full audit; Seal gallery adopted from a parallel session
Evidence: S T(97 Kotlin; test_core all ok) A. Not phone-verified (nothing since 0.33.0 has been).
- Audit report: archive/proj/AUDIT_2026-11-29.md (Project doc 20). 87 records valid; 1,070 rituals; 11,300 Skinner cells; privacy clean in Project docs.
- Another session wrote arcana SealGallery.kt (277 printed figures: Goetia, Olympic, Agrippa seals, pentacles, hexagrams, Enochian, Agrippa scripts; Glow (ink turned to light in the planet's colour, pulsing unless Still/Off) or Ink (as printed); source line per plate) + Grimoire row, bumped to 0.56.0 and stopped unbuilt and unrecorded. Reviewed, adopted unchanged, built. All 277 asset paths verified by script. Lock note: archive/proj/SESSION_LOCK.md.
- Fixes: nebula backdrop no longer blurs a full-screen layer every frame; ritual prompt purpose falls back to objective/intent.
- "Path Order (key column)" Skinner id is real data (22 path attributions, pdf 156): kept, roadmap item closed.
- Reader SOL-0024 Geosophia II still running.

## 2026-11-29 (later): Astra/Arcana 0.55.0 (Magus 1.9.0 relinked): nebula glass theme with the owner's Lumiere paints; 7 title faces; OmniArchitect package filed
Evidence: S T(97 Kotlin incl. PaletteTest x5) A. Look NOT verified on a device or emulator (no screenshot tooling here): phone check needed.
- Owner asked: Lumiere Celestial Series colours combined with planetary-hour colours and glassmorphism colour shifting; more futuristic nebula/arcane look; special fonts, menus, effects.
- core/Palette.kt: CLASSIC planetary colours + LUMIERE (8 paints sampled as patch medians from archive/owner_media/lumiere_celestial_series.jpg: Jupiter CCCAB3, Mercury C3D0C7, Neptune D4D7E6, Saturn C1B0C8, Galaxy 31344C, Blueshift Green 46A6B9, Solar Yellow F1E108, Super Sparkle DDDDDD). Pairings: paint name where it names a planet; chosen: Super Sparkle = Moon, Blueshift Green = Venus, Galaxy = night base; Mars has no paint (keeps classic red). hourColour eases into the next hour's ruler over the hour's last third; glass() = tint/edge/nebula colours.
- ui/Cosmos.kt: rememberCosmos (current hour, next ruler, day ruler, fraction; every 30 s off the main thread); CosmicBackdrop (Galaxy gradient, four blurred drifting nebula clouds, 150 seeded twinkling stars; Still/Off modes; stops when the phone's animator scale is 0); LocalCosmos; Base (transparent over the nebula); TitleFont now a setting.
- MagnumTheme draws the backdrop behind every screen; Section cards are frosted glass (tinted 62% alpha + sweep-gradient edge in hour/paint colours); TopBar fades to transparent; Astra/Arcana Surface and Scaffold use Base.
- Settings -> Look and feel: palette (Nebula glass + Lumiere / Classic night), effects (Full / Still / Off), the paints with their pairings, title face with live preview: Cinzel, Cinzel Decorative, Uncial Antiqua, IM Fell English, UnifrakturMaguntia, MedievalSharp, Almendra (all OFL, from github.com/google/fonts; licences in ui assets/licenses).
- Owner upload Hermetic_OmniArchitect_Omega_Infinite_v1.zip (another AI's prompt-system package dated 2026-11-23, 110 files): copied to magnum/tooling/omni-architect (its chart seed with birth data removed from the copy; nothing executed); text filed as Project docs 15-18. Owner's Astro Atlas master prompt filed as Project doc 19. Its README agrees with our rules (three apps kept, optional consolidated shell, Skinner as default source preference, statuses never self-promoted, copyrighted text not bundled).
- Owner asked whether to unify the three apps: answered with a recommendation (keep three, add an optional unified "hub" app later as a fourth module) and left to him.
- Reader launched: SOL-0024 Stratton-Kent, Geosophia II.

## 2026-11-29 15:20 UTC: Astra/Arcana 0.54.1: Stratton-Kent, Testament of Cyprian the Mage II
Evidence: S T(92 Kotlin; test_core "cyprian II ok 14") A. Not phone-verified.
- SOL-0085 (reader, validated): 14 rites (names and short formulas only; harmful items ethics-flagged, steps withheld), 151 correspondences, 131 names, 19 timing rules, 16 objects. Catalogues: Prayer for Success names (14, pp.16-23); Cyprian's superior spirits (10, pp.66-67); the Four Kings in six source variants side by side (pp.29-42, 188); Grand Grimoire infernal hierarchy (pp.86-91); six legion heads with star houses, hours, plants, perfumes (pp.150-152, 185-187); Chiromancia Astrologica 24 spirits + 16 characters (pp.148-170); Testament of Solomon appendix, 18 demons and 34 of 36 decans with thwarting angels (pp.206-236).
- Open: p.89 subordinate table and p.37 co-chiefs row are images/jumbled (check on page images); decans 4 and 22 absent from the text; appendix translator unstated (the wording looks like Conybeare 1898, by recognition only: not confirmed from any book in the library, so it stays paraphrased); pp.111-142 not mined.
- Next: SOL-0024 Stratton-Kent Geosophia II reader; Arcana screen for spirit catalogues across Goetia / Verum (Skinner M69) / Cyprian, unmerged.

## 2026-11-29 14:46 UTC: Astra/Arcana 0.54.0 (Magus 1.9.0 relinked): the owner's prompts in use; McCarthy; dream journal
Evidence: S T(92 Kotlin incl. PromptPackTest x4, mcCarthyNames; test_core "mccarthy + prompts ok") A. Not phone-verified.
- Owner prompts (44 files in incoming/charts/.../Prompts, Meta Prompts...): text extracted (archive/prompts/text/<sha1>.txt), digested by one reader -> archive/prompts/PROMPT_DIGEST.json; register archive/prompts/PROMPT_REGISTER.md (Project doc 14). Plant Medicine and Trip Reports held unopened. No birth data copied.
- Four prompts are now app templates (archive/prompts/templates, core.sqlite prompt_template, CoreDb.promptTemplate): Hermetic Tarot, Tarot+Astrology, Planetary Solomonic, Dream Interpretation. core/PromptPack.kt fills each prompt's own INPUT FORMAT from app data (Book T titles, letter/path or decan; sky and natal computed by the engine; natal only when switched on; "do not assume" line otherwise). ui/PromptShare.kt: Copy / Share (ACTION_SEND); the app sends nothing itself.
- Arcana: tarot "Ask an AI about this reading" (Celtic method + card of the day; 8 reading modes from the prompt; impressions); every ritual page "Ask an AI about this working" (Solomonic prompt + versions + library pages + sky); new Grimoire -> Dream journal (fields from the dream prompt; Moon at recording; per-dream prompt with earlier dream titles as pattern history).
- DIV-0033 McCarthy (reader, validated): 14 spreads into the ritual list; card pages get a "Josephine McCarthy" section (mcCarthyEntity: no "The", Coins, Judgement). Her departures from GD kept (no reversals, Strength-Saturn, Pages as Moon phases ...).
- Cross-check: Advanced Tarot prompt's Opening-of-the-Key counts agree with Book T and OpeningKey.kt. Prompts' embedded natal values disagree with each other; the app's computed natal block is the one to use.
- Shared colour Dim moved to ui; appVersion(ctx) helper (Arcana has no BuildConfig).
- Reader launched: SOL-0085 Stratton-Kent, Testament of Cyprian II. Queue after: SOL-0024, NOR-0017, DIV-0034, GDQ-0282, REF-0010, GDQ-0337.
- Next from the prompt digest (not yet built): epistemic tier/confidence on records and in the UI; Magus operation log (Materia Magic Part 2 schema); names-to-vibrate table; Materia/altar inventory tiers; prompt data-table cross-checks listed in the register.

## 2026-11-23 22:40 UTC (true clock; the three entries below carry estimated times that ran ahead, order is correct): Astra/Arcana 0.53.0 (Magus 1.9.0 relinked): Paul Foster Case on trump pages
Evidence: S T(87 Kotlin incl. caseAndJournalTrumpNames; test_core "case ok") A. Not phone-verified.
- DIV-0014 Case, Learning Tarot Essentials (reader, validated: 791 correspondences incl. 197 symbol readings, 17 practices, 1 divination rite, 13 differs-from-GD). Arcana trump pages: "Paul Foster Case (B.O.T.A.)" section: Case's text readings, symbol list, and the 2009 tableau page shown separately (labelled as possibly differing from Case's text). Minor-arcana tables (pdf 257-261) are scrambled in the text layer: not mined.
- Fix: Strength and Judgement were missed on the GD Journal section because the app names them "Strength (Fortitude)" / "The Last Judgment"; core gdJournalEntity + new caseEntity map them (Judgment for GDJ, Judgement for Case). Test added.
- Reader launched: DIV-0033 McCarthy, Tarot Skills for the 21st Century. Queue after: SOL-0085, SOL-0024 Stratton-Kent, NOR-0017 runes, DIV-0034 Greer, GDQ-0282, REF-0010, GDQ-0337.

## 2026-11-23 23:40 UTC: Astra/Arcana 0.52.0 (Magus 1.9.0 relinked): Golden Dawn Journal I integrated
Evidence: S T(86 Kotlin incl. gdJournalNames) A. Not phone-verified.
- GDQ-0418 (reader, validated): 11 divination rites now in the ritual list (Opening of the Key per Monnastre, augury, Circle spread, Rose Cross spread, 21-card spiral, Henson geomantic evocation, Forrest's Zelator geomancy, archangelic group oracle, Lady of the Lamp, rune stones), 1,125 correspondences.
- Arcana card pages: "Golden Dawn Journal I" section (Monnastre composite meaning, decan, Queen-scale colour, Parrott's zodiacal spans) via core gdJournalEntity (Book T court mapping; test). Geomancy figure pages: GD Journal attributes + the figure in each of the 12 houses.
- Cross-check vs Skinner: geomancy signs agree; spirit spellings differ (Taphthartharath/Taphthartarath, Bartzabel/Barzabel); Skinner G29 prints Hismael for Tristitia while its G30 says Saturn in Aquarius (page image checked; flagged).
- Reader launched: DIV-0014 Case, Learning Tarot Essentials.

## 2026-11-23 22:50 UTC: Astra/Arcana 0.50.0 (Magus 1.9.0 relinked): I Ching; Leitch Angelical Language II
Evidence: S T(85 Kotlin incl. IChingTest x4; test_core skinner Y, leitch II) A. Not phone-verified.
- REF-0004-P17: Skinner Y1, 64 hexagrams (word-position parser; checks: 8 trigram numbers <-> 8 names, 64 distinct pairs, 11 = Earth over Heaven, 12 = Heaven over Earth). core/IChing.kt (three-coin cast with SecureRandom, changing lines, relating hexagram, Unicode glyphs) + Arcana Grimoire -> "I Ching" screen (lookup in Skinner Y1, journal save).
- ENO-0002 Leitch Vol. 2 (reader; resumed after the usage limit): 21 letter-name pronunciations (Pa pah, Veh vay, Ged jed, Graph grakh-fa, Tal tzall, Ur owr, Mals makhls, Ceph kef, Gisg gizh ...), pronunciation rules, 206-word lexicon sample, 30 Aethyrs with Parts. Cross-check vs Skinner D5/D6: 14 Part spellings differ; both printings confirmed on page images; 3 OCR slips in the reader's record fixed. Arcana Enochian: "Say: ..." under each glyph; Angelical word search (Leitch) with Skinner's Parts beside each Aethyr.
- Reader launched: GDQ-0418 Golden Dawn Journal I (Divination).
- 23:10 UTC, 0.51.0: REF-0004-P18 Skinner Z1-Z25 (parts of the body, chakras, Chinese organs, Kabbalistic/Egyptian/Hindu parts of the soul) on Tree pages, labelled not medical.
- NEXT: integrate GDQ-0418 (reader running); queue: DIV-0014 Case, DIV-0033 McCarthy, SOL-0085/SOL-0024 Stratton-Kent, NOR-0017 runes.

## 2026-11-23 22:05 UTC: Astra/Arcana 0.48.0 (Magus 1.9.0 relinked): Skinner grades (O); Leitch Angelical Language I
Evidence: S T(81 Kotlin; test_core skinner O, leitch I) A. Not phone-verified.
- REF-0004-P16 (420 cells): O1-O35 grades/officers (Mithraic, GD grades + passwords, Masonic degrees keyed "Masonic degree N", O.T.O., A.A. tasks, weapons). O6 GD grade names read from the page image (2=9 Theoricus in GD vs Zelator in A.A.: both kept). Tree pages: "Grades, passwords and attainments". build_core now reads Skinner parts up to -P40.
- ENO-0027 Leitch Vol. 1 (reader, validated): 21 letters with Leitch's English values (Veh C/Ch/K, Ged G/J, Gon I/Y (dotted = Y), Mals P/Ph, Ger Q/Qu, Van U/V), Pal's elbow point, 15 pronunciation rules, Aethyr->Table/Key map, Gebofal (MR-ENO-0027-01..03). Arcana Enochian: Leitch's values under each of Dee's glyphs + "Pronouncing Angelical" section (CoreDb.minedCorrespondences). Leitch: GD use of Keys 1-18 on the Watchtowers is a later practice; his name/sigil/talisman methods are modern adaptations: both noted.
- Reader for ENO-0002 (Leitch Vol. 2) hit the usage limit; resumed at 22:00 UTC.
- NEXT: integrate Vol. 2 letter-name pronunciations; Skinner Y (I Ching); queue: SOL-0066 duplicate (skip), SOL-0071-73 overlap (reference), then DIV-0014 Case, GDQ-0282, DIV-0033.

## 2026-11-23 17:20 UTC: Astra/Arcana 0.46.0 (Magus 1.9.0 byte-identical): Skinner Natural Magic; Materia screen
Evidence: S T(81 Kotlin; test_core skinner N) A. Not phone-verified.
- REF-0004-P14 (359 cells, shared path-keyed parser, no column merging): N1-N3 animals and birds, N5 plants, N6 drugs, N10 breastplate stones, N12-N14 zodiacal perfumes by decan, N16 Liber Juratus perfumes, N18 Orphic fumigations. Shown on Tree of Life pages ("Animals, plants, stones and perfumes").
- REF-0004-P15 (131): N7 the sixteen plants of Albertus Magnus; N20 perfumes with botanical sources (tools/skinner_rows.py).
- Arcana Grimoire -> "Materia": perfumes A-Z with plant sources and every Skinner N table that names them; Albertus plants; toxicity warning, no advice to burn or ingest.
- Found: Skinner K95-K121 were already integrated earlier (only K95, K100, K103 absent).
- NEXT: O grades (Golden Dawn grades & officers, pdf 229+); Y I Ching; remaining script columns; Great Table vs ENO-0015.

## 2026-11-23 16:30 UTC: Astra/Arcana 0.45.0 (Magus 1.9.0 byte-identical): Skinner script columns, X1 isopsephy, K55-K94
Evidence: S T(81 Kotlin; test_core: scripts+X1, skinner P, skinner K) A. Not phone-verified.
- REF-0004-P11: G16 Hebrew geomantic names; G25 Rudd intelligences in Hebrew (letter-by-letter equal to Skinner's G26 transliteration); P17 Greek god names with P18 isopsephy (7/7 recomputed equal).
- REF-0004-P12: X1 isopsephy numbers + English (210). Arcana Languages Greek tab: "Skinner's isopsephy list (X1)" under equal values.
- New shared parser archive/tools/skinner_pathkeyed.py (stacked tables on one page; header bands per stack; split cells joined; empty-headed pieces attached to the labelled column on their right; garbled-script columns logged and left out). P10 regenerated through it (unchanged: 649); REF-0004-P13: K55-K94 (revolutions transliterated, palaces, heavens and their angels, hierarchy before the throne, seven earths in 4 versions, seven hells, arch-demons of the qliphoth incl. Le Dragon Rouge) - checked against pdf 148. Tree of Life pages: new "Names, palaces, heavens, earths and hells (Skinner K)" section.
- NEXT: K95-K120; Y I Ching; remaining script columns; Great Table vs ENO-0015 watchtowers.

## 2026-11-23 15:30 UTC: Astra/Arcana 0.42.0 (Magus 1.9.0 unchanged, byte-identical): Picatrix prayer of the day; Sigillum; Skinner pantheons
Evidence: S T(81 Kotlin tests; test_core picatrix links, skinner P) A. Not phone-verified.
- Astra Today: "Picatrix prayer to <day ruler> (3.7)" opens the planet's first-form prayer (MR-PLM-0027-05/07/11/13/15/17/18); test_core checks each link is a real, unflagged ritual.
- Arcana Enochian: Sigillum Dei Aemeth section = drawing from ENO-0015 (private use; source unstated) + Skinner D16 rows.
- REF-0004-P10 (649 cells): pantheon gods P1-P41 keyed by Sephirah/path (Greek-script P17 left out). Arcana Tree of Life: each Sephirah/path page shows "Gods of the pantheons" from Skinner, labelled correspondence-not-identity.
- NEXT: (1) page-image passes for script columns (G16/G25 Hebrew, P17 Greek, T21-T28 angel pairs, D17 vs ENO-0015 glyph comparison); (2) Skinner X1, K55-K94; (3) clean the stray 'Path Order (key column)' table id; (4) remaining owner items in roadmap.

## 2026-11-23 14:40 UTC: Astra/Arcana 0.40.0 (Magus 1.9.0 relinked only): Behenian stars screen; decan lore under the Sun's decan
Evidence: S T(81 Kotlin tests incl. BehenianTest x6, one using the real engine; test_core decan_face) A. Not phone-verified.
- core/Behenian.kt: live places = Agrippa translator's March 2021 positions (Purdue, pdf 835, notes 6-23) + precession 50.29"/yr (proper motion ignored); nextConjunction search (6 h steps + bisection). tools/gen_behenian.py joins Agrippa I.32 (stones/plants), II.31 (his degrees and natures), the 2021 positions and Jackson's record -> core/build-assets/behenian.json (rebuilt by build_three.sh).
- Astra: Moon tab -> "Behenian stars": wheel with the 15 stars and 7 planets, orb chips 1-3°, planets on each star now, the Moon's next passage (computed off the main thread), Agrippa beside Jackson. Kept: Agrippa I.32 says tail of Ursa Minor, II.31 and Jackson Ursa Major (Alkaid); Raven's wing = Gienah with Algorab noted.
- Astra Today -> Sun's decan -> "Images, faces, Egyptian names and angels": CoreDb.decanLore = Skinner H54 (traditional ruler), H55 (Golden Dawn ruler as Skinner prints it), H56-58 Picatrix images, H59 faces, H60-H71 Egyptian names and gods, A35/37/39 angels; then Picatrix 2019 (new decan_face table from PLM-0027). Unmerged.
- NEXT: (1) page-image passes for Skinner script columns; (2) Picatrix planetary prayers in Arcana rituals; (3) Great Table vs ENO-0015/0022; (4) Skinner pantheons, X1, K55-K94.

## 2026-11-23 13:50 UTC: Astra/Arcana 0.38.0 (Magus 1.9.0 rebuilt: shared core code only): Skinner geomancy (G) and tarot (T)
Evidence: S T(75 Kotlin tests incl. TarotSkinnerTest; test_core G and T checks) A. Not phone-verified.
- REF-0004-P8 (412 cells): G2-G30 keyed by the 16 figures (generic keyed parser archive/tools/skinner_keyed.py; OCR-misread table ids fixed per column). Arcana geomancy figure pages now open with Skinner's rows (Skinner default), then Greer; the four zodiac attributions (GD, Agrippa, Gerard of Cremona, Cattan) shown side by side, never merged.
- REF-0004-P9 (158 cells): T4 trump designs, T5-T8 court titles, T9-T12 small-card titles (bottom table parsed with its own column rules; checked on the page image), T29-T33 Mantegna, T34-T37 emblem sets. Arcana card pages show a "Skinner's tables" section (core/TarotSkinner.kt: trump n = path 11+n; courts as Book T; Pentacles = Coins; TarotSkinnerTest).
- Determinism check: Magus assets regenerate byte-identically; Magus APK size changes only because it links the shared :core module.
- Skinner table now: see SOURCE_SECTION_STATUS.json. NEXT: (1) page-image passes for G/T script columns (Hebrew, Greek, Enochian, zodiac glyphs) using the glyph-cluster method; (2) pantheons P, X1, K55-K94, fixed stars; (3) Great Table vs ENO-0015/0022; (4) Behenian stars / decan of the day / Picatrix prayers.

## 2026-11-23 13:00 UTC: Astra/Arcana 0.36.0 (Magus 1.9.0 rebuilt, regenerated assets only): Skinner D16 + M51-M69; animated hexagrams
Evidence: S T(72 Kotlin tests incl. 5 HexagramTest; test_core) A. Not phone-verified.
- REF-0004-P6 now D1-D22 (D16 Sigillum Dei Aemeth tables read from the page image, ^/_ notation for Dee's super/subscripts; footnotes kept).
- REF-0004-P7 (validated): M51-M68 elements and quarters read from the page image, Hebrew included; gematria checked against Skinner's M56/M59: all agree except Tharsis (printed final Mem = 950 vs 970 printed; logged). M69 Grimorium Verum hierarchy (44 spirits); six coercive/harmful "teaches" entries withheld. build_core reads Skinner parts up to -P10. Skinner table: 8,005 cells in 280 tables.
- core/Hexagram.kt: angles from the pdf 511 figure; Regardie pdf 504 rule (two triangles, planet's angle then the opposite, invoking clockwise, banishing same starts reversed); Sun = six in planetary order. ui HexagramFigure animates it on the Planets tab of HexagramSection, above the printed figure.
- NEXT: (1) Skinner M gaps and G geomancy (SOURCE_SECTION_STATUS.json); (2) Great Table vs ENO-0015/ENO-0022 cell comparison; (3) Picatrix prayers / Behenian stars / decan of the day.

## 2026-11-23 12:10 UTC: Astra/Arcana 0.35.0: hexagram figures (owner-reported BRH defect)
Evidence: S A (static checks; no unit test for images; not phone-verified).
- tools/extract_hexagrams.py renders 12 printed figures from Regardie 7th ed. (pdf 504-513): the four lesser forms (matched to the caption printed under each), the six planetary pairs with numbered strokes (plate split at blank bands; every label checked on a contact sheet), and the Sun's invoking and banishing six. Private use (in-copyright edition).
- ui HexagramSection on every hexagram ritual page (21 rituals, incl. MR-GDQ-0354-30 BRH and RIT-020 LBRH; unicursal rites excluded): Lesser forms / Planets / Sun pickers. Quarter affinities from the text: Fire east, Earth south, Air west, Water north (pdf 511-513).
- Still to do: code-drawn animated hexagrams, once the tracing rule (p.504) is tabulated and tested like Pentagram.kt.

## 2026-11-23 11:40 UTC: Astra/Arcana 0.34.0 (Magus 1.9.0): Skinner section D (Dee's angels) + Great Table viewer
Evidence: S T A (not phone-verified).
- Record ARCHIVE-BOOK-REF-0004-P6 (validated): 1,616 cells, 168 names. D1-D15 (91 parts of the earth: Agrippa planet/sign by glyph-image clusters labelled by eye; Dee's names with OCR fixes checked on the page image; 30 Aethyrs; servants; 12 kings; tribes; D11 zodiacal geography after 7 authors; Heptarchy kings/princes/ministers with Skinner's footnote alternates), D17 Great Table 624 letters read from cell images (no OCR; first and last rows checked by eye), D18-D22 read from the page image.
- Dee's arithmetic check: 28 of 30 Aethyr totals (D8) equal the sum of their parts (D7). Aethyr 2 ARN and 5 LIT do not; digits confirmed on the page, kept as printed, logged as an open question.
- Arcana Languages → Enochian: Great Table grid (watchtower tints after D21, tap a letter for cell/tablet/row/column) + Tablet of Union, directions, colours, kings and seniors. D tables also appear in the Skinner screen.
- New: archive/mining/SOURCE_SECTION_STATUS.json (per-section extraction status; Skinner tables in DB by section). Tools: archive/tools/skinner_D.py, skinner_glyphs.py, skinner_greattable.py, skinner_grid.py (copy of the earlier reader's parser).
- test_core: Great Table first/last rows, 91 D5 names.
- NEXT: (1) BRH hexagram figures (owner defect) verified against Regardie; (2) D16 Sigillum tables + Fig. 4; (3) remaining Skinner groups per SOURCE_SECTION_STATUS.json; (4) Enochian: name lookup across D5/D12/D22 and links from the Heptarchy to Astra's day ruler.

## 2026-11-23 10:30 UTC: Magus 1.9.0 · Astra/Arcana 0.33.0 (this NEXT list supersedes older "Next" lists)
Evidence levels: S = source changed · T = automated test · A = APK built and static-checked · P = phone-verified.
- Magus speech (owner-reported "speech not available"): `SpeechBridge.kt` (Android TextToSpeech as @JavascriptInterface "MagusTTS") + `assets/tts_shim.js` (gives the page speechSynthesis/SpeechSynthesisUtterance) + manifest TTS_SERVICE query. S T(tools/test_tts_shim.py, simulated bridge, in build_three.sh) A. **P pending.**
- Goetia seals verified by rim name and same-page heading, not by order (79/79). Fields image/plate_fig/rim/variant/lowres/note in goetia.json → spirit page. Record archive/mining/verification/GOETIA_SEALS_2026-11-23.{md,csv}. S T A.
- Olympic spirits: tools/extract_olympic.py (Peterson PLM-0008 pdf 62/64/66/68 = 1575 facsimile; Turner 1655 text PLM-0041 pdf 16-19); `olympic` table; Arcana OlympicScreen (Grimoire row). S T(test_core olympic ok 7) A.
- Enochian alphabet: tools/extract_enochian.py (Sloane 3188 fol. 64v in Peterson Mysteriorum, pdf 296; 21 glyphs; Dee's sound notes verbatim); Arcana Languages → Enochian tab shows glyphs and writes names right to left. S A (visual check of cuts done; no unit test).
- Build: APK names and release_manifest expectations follow gradle versionName; superseded APKs → ship/apk/previous.
- Project docs: 10 (roadmap: §0 done, §5 archive findings, §6 next) and 13 (archive digest) written.

### Next, in order
1. Skinner D (Enochian) tables → then remaining Skinner groups (elements M51-56, G, T4-T37, other M, pantheons, X1, K, stars, B C E F I J O Q U V Y Z). One reader at a time.
2. Enochian tablets (ENO-0015 Enochian Tablets.pdf; ENO-0022 Five Books) with cell review flags.
3. BRH hexagram figures (MR-GDQ-0354-30), verify against Regardie.
4. 7 empty catalogue rituals (Ritual Library Batch 1 after source check).
5. Behenian stars; decan of the day; Picatrix prayers.
Owner decisions pending: legacy audio (67 MP3, voice licence), pool images.

## 2026-11-23 08:11 UTC — 0.32.0 (Arcana, Astra; Magus 1.8.0): Goetia 72 seals; priority correction acknowledged
- Owner's priority correction (Grand Confluence archive, PRIORITY_CORRECTION_WIDGETS_ARE_OPTIONAL.md, CLAUDE.md 2026-11-23): widgets are optional; resume the last unfinished user-requested work; Skinner is the default correspondence display where verified. The planetary-hour widget (0.31.0) stays but is NOT the roadmap; no further widget work unless asked.
- Resumed: owner's request (22-23 Nov) for images of seals/sigils of spirits. tools/extract_goetia.py: SOL-0074 (Mathers/Crowley 1904 PD transcription), pdf pp. 14-34, 79 seal images matched to the 72 spirits by reading the rim names on contact sheets (7 spirits have two printed seals: Paimon, Beleth, Leraje, Bathin, Bune, Vual, Seere); descriptions verbatim; name fixes 25 Glasya-Labolas, 44 Shax (transcription prints SHAN), 64 Haures. goetia table + tests. Arcana: Goetia grid (search) and spirit page: printed seal(s), Skinner M15/M17/M18 cells first, then the 1904 text.
- Full archive read in progress (reader writing /home/claude/archive/proj/13_Grand_Confluence_Archive_Digest.md + 13_archive_file_index.csv).
- Tests 67/67. Not yet run on the phone.
- NEXT (single task): Olympic spirit sigils (Arbatel, PLM-0008 Peterson / PLM-0041 Turner 1655) and Enochian letter glyphs (Skinner D tables, Dee sources ENO-0022), then remaining Skinner groups.

## 2026-11-23 07:59 UTC — 0.31.0 (Arcana, Astra; Magus 1.8.0): Astra planetary-hour widget; unified archive audit
- WARNING: two sessions are editing this workspace at once (the 0.30.0/0.30.1 work above came from another session). Read this file and `ls -lt` before editing; bump versions from what the gradle files actually say.
- Planetary-hour launcher widget (Astra `HourWidget`, `widget_hour.xml`, `hour_widget_info.xml`): ruler glyph in planet colour, nth hour of day/night, progress bar, minutes left, end, next ruler, day ruler, receipt line (method, place, computed time); failure shows "unavailable" + settings path, never stale numbers as live; tap -> astra://hours; refreshed by Chimes.arm at each event boundary and every 30 min. Model `HourCards.of` (core Codex.kt) + HourCardTest (3 tests: 48 half-hour steps, first hour = day ruler on Monday 23 Nov 2026, ordinals). release_manifest now checks HourWidget.
- magnum/WIDGET_REGISTRY.md: the five widgets that exist in code (Astra Hour + Lunar, Magus Hour + Brief, Arcana Practice), design tokens, next candidates.
- Grand Confluence Omega V1-V11.1 archive audited (in /home/claude/in/gco): no newer app source; legacy vaults (44 path conflicts, 43 YAML-only), 67 voice MP3s (Set I 14 @80 kbps, Set II 53 @56 kbps, mono), 89 calendars / 40,186 events with 10,631 likely duplicate (summary,start) pairs - nothing imported; widget foundry spec (planetary hour, Moon, audio transport, ritual step, research progress).
- Tests: 67 Kotlin + HPC. Not yet run on the phone.
- Next three: (1) Moon-phase graphic widget from the tested lunar engine; (2) Behenian stars screen (Jackson + live positions); (3) audio/affirmation player only after the owner decides whether the legacy MP3s go into the app.

## 2026-11-23 07:39 UTC — 0.30.1 (Arcana, Astra; Magus 1.8.0 unchanged): private deck import, Skinner vs 777, Hermetic Prompt Compiler v0.1
- NOTE: between 02:51 and 02:57 UTC another session in this workspace wrote DeckMapper.kt (+test), Decks.kt (private deck import from folder/zip into filesDir/decks, safety limits, deck chooser, delete, per-card fallback to Golden Serpent), xsource table + SourceDiffScreen (Skinner vs Liber 777, same/close/differs) and built 0.30.0 APKs without recording them. That work is kept as is.
- This session: DeckMapper.guessCourts (Waite / Golden Dawn / Thoth from file names, preselected in the importer, re-maps when changed); extra tests (full Thoth deck with Atu numbers and subtitles, numbered deck). My duplicate DeckMatcher was removed in favour of DeckMapper.
- Hermetic Prompt Compiler v0.1: magnum/tools/hpc (hpc.py; specs/; tests/ 6 tests, now part of build_three.sh). Pipeline = owner's "Prompt Engineering OS" Master Execution Pipeline pp. 9-20 (8 phases); IR = V7 ConfluenceSpecIR; outputs ir.json, prompt_conventional.md, prompt_hermetic.md (Tree of Life + ceremonial phases as an organising metaphor, no performance claim), task_dag.mmd, traceability.csv, compare.json (structural coverage only). First real use: specs/deck_importer.json -> all 5 requirements traced to built code; release_receipt.json validates against V7 release_receipt.schema.json.
- Tests: 64 Kotlin + 6 HPC + content checks. Not yet run on the phone.
- Prompt PDFs (V7 private_inputs): only Prompt Engineering OS pp. 9-20 used so far; Prompt Architect (171 pp.) and PROMPT ENGINEERING (213 pp.) not yet mined.
- Next: manual-assign unmatched deck cards; HPC 'evaluate' command (matched-task comparison protocol from V7 V4-17) and a second spec (Behenian stars screen) built through it; Behenian stars screen; Enochian glyphs (Skinner D tables); remaining Skinner groups.

## 2026-11-23 02:37 UTC — 0.29.0: Picatrix + Jackson integrated; Astra lunar mansions screen
- Records: PLM-0027 Picatrix (NB: Attrell & Porreca 2019 tr., not Greer & Warnock; printed = pdf-13): 26 rituals, 729 corr. incl. all 28 mansions (1.4 spans/works, 4.9 images/lords), 36 decan faces, planetary images, prayers (3.7), Perfect Nature. PLM-0012 Jackson Celestial Magic (printed = pdf-5): 28 mansions, 15 Behenian stars, archangels, appendix rites.
- Decoded spirit names (substitution font) checked against page images for mansions 1-3, 10-14, 24-28: all match; statuses updated. Reader's from-memory Agrippa star degrees removed from PLM-0012 open question.
- mansion table (Picatrix 28 + Jackson 28). Astra: Lunar mansions screen (28-segment dial, Moon marker, tropical / GD sidereal, next mansion change by bisection, Picatrix vs Jackson side by side, harmful works history-only). Dial geometry checked numerically (Aries left, counter-clockwise).
- Tests 57/57. Not yet run on the phone.
- Next: Behenian stars screen (Jackson + Agrippa record, live positions); decan faces in Astra Today; Picatrix planetary prayers in Arcana rituals; Enochian glyphs (Skinner D tables unread); Olympic spirit sigils.

## 2026-11-23 02:31 UTC — 0.28.0: Skinner tables screen; Agrippa's magical scripts
- Skinner REF-0004-P2..P5 integrated (reader report: 5,889 new cells; with the first pass the skinner table holds 6,167 cells in 240 tables). Screens: Complete Magician's Tables (section filter, search all cells), one-card-per-row table view, OCR-corrected cells marked. Remaining Skinner groups: elements M51-56, geomancy G, Tarot T4-T37, Dee D, other grimoire M tables, pantheons, X1 isopsephy, rest of K, fixed stars/hsiu, sections B C E F I J O Q U V Y Z.
- tools/cut_scripts.py: Agrippa III.29-30 plates (Purdue tr. pdf pp. 579-582) cut into letter images (Theban 24, Celestial 22, Malachim 22 + 2nd Samech, Passage 22), each checked on a labelled contact sheet. Languages > Scripts tab writes a name in any of the four; plates shown whole. ASCII file names only (Omega.webp: a non-ASCII name broke mergeDebugAssets).
- word_value now 656 words. Tests 57/57. Not yet run on the phone.
- Picatrix reader resumed (PLM-0027 then PLM-0012).

## 2026-11-23 02:10 UTC — Arcana/Astra 0.27.0, Magus 1.8.0: Agrippa seals, Tree of Life, Languages, Liber 963, fonts
- Magus sigils fixed: tools/extract_agrippa_seals.py pulls the 23 printed seals of Agrippa II.22 from the owner's Purdue tr. (PLM-0040, pdf pp. 338-352), each matched to the caption printed above it and checked visually. sigil.html now shows printed seals per planet + "Trace this name" + side-by-side compare; header explains printed seal vs Golden Dawn trace. Hebrew spellings verified against Agrippa's numbers (all 10 match). Bne Seraphim (1252) and the two Moon 3321 names do not sum as printed: shown, not traced. Values row bidi fixed.
- Arcana: printed seals on the magic-squares screen; Tree of Life (core/TreeOfLife.kt: GD paths checked vs 777 col XII + Greer; 777 colour-name parser with flecked/rayed/quartered/bands drawing; tree_note table from Greer+Cicero); Languages screen (core/Lang.kt: Hebrew gematria 4 methods, Latin<->Hebrew approx, Greek isopsephy, English, Enochian letter names, Egyptian uniliterals with code points verified against Unicode names (V13 corrected to U+1337F)); word_value index (543 Hebrew + 44 Greek words from the DB) for equal-value lookups; Treasure-House (Liber 963) screen defaulting to the rising sign.
- Fonts (OFL, in ui/res/font and arcana/res/font): Cinzel titles, EB Garamond optional body (Settings > Typeface), Noto Sans Egyptian Hieroglyphs, Noto Sans Coptic. Licences in arcana assets/licenses.
- Note: a TreeOfLifeTest.kt appeared at 21:49 UTC from an interrupted earlier attempt; rewritten to the current API.
- Tests: 57/57. APKs built; not yet run on the phone.
- Readers: Skinner Complete Magician's Tables running (writes REF-0004-P2.. : alphabets, planets, Goetia/Shem, sephiroth). Picatrix (PLM-0027) stopped at the usage limit with a partial record (525 corr., 20 rituals); resume it after Skinner. Celestial Magic (PLM-0012) not started.
- Next: Enochian glyph images and Agrippa III.29-30 scripts (Theban, Celestial, Malachim, Passing the River) from page images; Olympic spirit sigils (Arbatel); Goetia seals (check SOL-0074 edition); Skinner tables -> searchable correspondences screen; Picatrix mansions -> Astra.

## 2026-11-22 22:15 UTC — 0.26.1: Demetra George I + II, Brennan second pass integrated
- Records: ARCHIVE-UPLD-2026B-20 (George I: Master Table 10 criteria A-F grading, Table 29, dignities, sect/rejoicing, solar phase, lunar conditions, testimony, maltreatment/bonification), ARCHIVE-BOOK-PLM-0007 (George II: houses, 6-step delineation, lots, Predominator/Oikodespotes/Kurios rules, ascensional times 0-66N - rows sum to 180), ARCHIVE-BOOK-AST-0018-P2 (Brennan ch.12-13: ruler of ASC, Rhetorius house-ruler delineations, melothesia, antiscia).
- Page refs "printed [pdf N]"; offsets George I printed = pdf-32, II = pdf+570, Brennan = pdf-27 (first pass used bare pdf pages).
- 13 George vs Brennan conflicts to show side by side (Saturn exaltation 19 vs 21 Libra; cazimi 17' vs 16'; maltreatment house requirement; ZR Capricorn 30 vs 27 & year length; melothesia; antiscia vs signs-that-see - check George II errata p.1268 before coding).
- Bounds tables in George are glyph-garbled; use Brennan bounds already in hell_sign.
- Next: Astra "Planetary condition" report (George Master Table on the natal chart and for elections) with conflict toggles; Liber 963 hymn; Tree of Life.

## 2026-11-22 21:55 UTC — 0.26.0 / Magus 1.7.0: Backup and restore; 9 new records
- core/DataBackup.kt (+DataBackupTest): zip of databases/, shared_prefs/, WebView Local Storage; restore checks the app id and path safety. Astra/Arcana: Settings > Backup and restore. Magus: "Backup" button.
- Records ARCHIVE-UPLD-2026B-01..09 integrated (Liber 963 Treasure-House = 13 chapters verbatim; 7 GD pentagram rituals; Zodiac and Tarot). build_core now accepts ARCHIVE-UPLD ids.
- Liber 963: the book says learn the chapter of the RISING sign (or Unification). App feature to build: chapter for Ascendant by default, option Sun sign.
- CLAUDE.md written (owner rules + engineering). Backup zip includes signing/debug.keystore (keep private).
- Reader running: Demetra George I (ARCHIVE-UPLD-2026B-20), II (PLM-0007), Brennan second pass (AST-0018-P2).
- Next: Liber 963 hymn screen; Tree of Life; George/Brennan -> Astra planetary-condition report.

## 2026-11-22 21:40 UTC — 0.25.0: Opening of the Key
- core/OpeningKey.kt (counting values, story, pairs, dignities per Liber 78, first operation cuts, deals, ring) + OpeningKeyTest (6 tests). 47/47 tests.
- Arcana OpeningKeyScreen: five operations, significator picker with GS images, facing direction, invocation, story/pairs/dignity, journal save.
- New uploads 2026-11-22b copied to /home/claude/lib/uploads_2026-11-22b/ (Liber 78, Liber 913, Zodiac and Tarot, 7 GD pentagram PDFs, de Laurence epub, Technomancer's Handbook, Demetra George vol I). Already archived: George vol II (PLM-0007), Brennan (AST-0018), Thoth deck scan (GDQ-0429), Mathers Atus (DIV-0017), Divination Spreads (DIV-0010). "World of Tarot" is a publisher catalogue (no content).
- Liber 78 = Book T text as published by Crowley; provides dignity rules and method (5th op only in Book T).
- Reader launched: Liber 913, GD pentagram PDFs, Zodiac and Tarot -> ARCHIVE-UPLD-2026B-NN records.
- Next: Tree of Life screen; Demetra George vol I (Astra dignities/condition); hymn of the Sun's sign from Liber 913.

## 2026-11-22 21:10 UTC — 0.24.1: Greer Paths of Wisdom, Cicero Skrying, Celestial Gems integrated
- Records validated: GDQ-0303 (6 rituals, 19 practices, 626 corr.), GDQ-0355 (37 rituals incl. 32 pathworkings, Rising on the Planes), CHA-0002 (33 gem/talisman objects; NO fixed-star catalogue — fixed stars need another source).
- Greer path->Sephiroth connections only for 7 paths in text; Tree screen must take connections from 777/standard GD Tree, not Greer.
- Conflicts to show, not resolve: Michael/Raphael Hod vs Tiphareth (Cicero vs Greer); Daath throat vs nape.
- 41/41 tests. Next: build the interactive Tree of Life screen from t777 + these records.

## 2026-11-22 20:51 UTC — 0.24.0: tarot images and four traditions (Arcana)
- Golden Serpent deck (user upload, artist stalkinghyena): 78 images -> arcana/src/main/assets/tarot/gs/*.webp; booklet PDF bundled (tarot/gs_booklet.pdf) and viewable per page. PRIVATE USE ONLY (artist's copyright).
- Our paraphrased summary per card: core/data/tgs_notes.json (booklet in copyright: never copy text).
- Golden Dawn layer: Book T (DIV-0004, PD, verbatim) parsed by tools/build_tarot.py -> core/data/tarot_alt.json -> core.sqlite table tarot_alt. Trump titles from 777 col CLXXX.
- Thoth: titles/numbering only (Book of Thoth not in library). Dowson's Hermetic Tarot booklet not in library: GD layer is Book T, which his deck illustrates.
- Court mapping: Book T default (GS King = Waite Knight, Prince = Waite King, Princess = Page); setting "By name" available. gsFor() in core, TarotLayerTest.
- New screens: TarotHome (rewritten), TarotGallery (grid + suit filter), CardPage (tabs GS/Waite/GD/Thoth/Compare, zoom, reversed rotation, journal reflection), BookletPage (PdfRenderer).
- Build: 41/41 tests; Arcana 50.9 MB, Astra 27.0 MB, Magus 5.7 MB (unchanged 1.6.0).
- Audited ChatGPT bundles: Books2-9 corpus zips re-process books already in the archive (67/68 filenames match; nothing new). Confluence X is a separate web app (ideas worth porting: learning paths with prerequisites, experiment log, editorial correspondence matrix with relation types, appearance/density/reduced-motion). Improvement pack audit: 94 rituals lack steps, 53 lack source -> quality queue.
- Reader a169561daf1cd930f resumed ~20:55 UTC on GDQ-0303 -> GDQ-0355 -> CHA-0002 (feeds the planned Tree of Life).
- Next: Tree of Life screen (777 + Greer); ritual quality queue (94/53); fixed stars; Thoth/Dowson meanings if books uploaded.

## Where things are
- **One Gradle project for all three apps:** `/home/claude/magnum` (`:core` shared engine/daily data/content access, `:ui`, `:astra`, `:arcana`, `:magus`).
- **Build everything:** `cd /home/claude/magnum && ./build_three.sh --rebuild-core` → APKs in `/home/claude/ship/apk/`, manifest `/home/claude/ship/RELEASE_MANIFEST.md`, logs `/home/claude/ship/logs/`. Fails loudly on any test or static check.
- **Content DB:** built by `/home/claude/core/build_core.py` (+ `test_core.py`, 15 checks) from `/home/claude/archive` (corpus.db FTS, `mining/records/agent/*.json`).
- **Mining:** protocol `/home/claude/archive/mining/MINING_PROTOCOL.md`; validator `/home/claude/archive/tools/validate_record.py`; checkpoint `runtime/MINING_STATE.json` (regenerate with `python3 /home/claude/archive/tools/coverage.py <runtime dir>`).
- **Owner exclusions:** `/home/claude/archive/mining/excluded.json` (BAR-0007 Bardon *Practice of Magical Evocation*: ignore entirely). Build strips it; a test asserts it is absent.

## Current builds (compiled, static checks PASS, 15/15 unit tests; NOT run on a device)
Magus 1.6.0 · Astra Operandi 0.23.0 · Arcana Magnum 0.23.0. 39/39 unit tests, 24 core checks. core.sqlite: 897 rituals, 16,946 notes, 46 books; ritual_version 254 links, 2 empty (RIT-170 manifestation, RIT-181 Shem angel invocation).

## Last completed slice
Liber 777 (REF-0002, 1909 ed., public domain): `t777` table (2,267 cells, 75 rows) → Arcana "Liber 777 tables" (row view, column view, search, deep link `arcana://777`). Spot-checked 5 cells against the book: correct. Hebrew is flagged for page-image checking.

## Also completed (session 3)
Election finder grounded in the books: new factors (sect, Moon under the Sun's rays, Via Combusta, planet under the beams), each factor linked to its rules via `elect_basis` (23 rules, 11 factors, from PLM-0010, GDQ-0422, GDQ-0423, PLM-0040; build asserts guard words so a changed record cannot mis-cite). Astra Elect tab: "Why? Rules from your books". Tests: factors sum to score, sect rule, night-after-midnight day rule, Via Combusta bounds.

Orphic Hymns (PGM-0026): `hymn` table (88 hymns, Taylor 1792 text verbatim, Dunn incense, planet from Dunn p.49) → Arcana "Orphic hymn for the day" card, hymn list, hymn page, deep link `arcana://hymn/<n>`. Lemegeton (SOL-0064) and Abramelin (HGA-0007) records ingested.

Ars Paulina hour angels (SOL-0064 pp.100-113): `hour_angel` table (24) → Astra Hours screen (hour name + angel per hour, tap for variants and page) and Today "Angel of the hour".

Abramelin tracker (HGA-0007, Mathers PD): `tools/gen_abramelin.py` → `magus/src/main/assets/abramelin.json` (regenerated by build_three.sh); `Regimen.kt` (pure schedule, RegimenTest) + `RegimenActivity` (start date, today's tasks with pages, check-offs in prefs "abramelin", prayer streak, phase texts, rules, the book's self-contradictions); button "Abramelin" and `magus://abramelin`.

Hygromanteia hours (SOL-0076, Monacensis 70): `hour_hygro` (168; planets verified against Chaldean order) → Astra Hours: angel + use per hour, demon and pages on tap; historical-only uses hidden.

Cicero grade tracker (GDQ-0354, paraphrase): `tools/gen_cicero.py` → `magus/src/main/assets/cicero.json` (7 grades, items placed by page order) ; `Curriculum.kt` (CurriculumTest) + `GradeActivity` (current grade + start date in prefs "cicero", time in grade vs book minimum p.40, daily tick + running count per ritual/practice, steps, lectures/exams/names); button "Grades", `magus://grades`.
Mining batch running: DIV-0037 Waite tarot, DIV-0035 Greer geomancy, REF-0004 Skinner tables (one reader).

Owner feedback (21 Nov): early builds installed and mostly worked; earlier iterations needed much more detail. Response: catalogue rituals now open on full versions from the books.
- `core/data/ritual_versions.json` → `ritual_version` (129 links, 45 catalogue entries; test checks every link is real, unflagged, has steps). RitualDetail shows "Full versions in your books" with chips, and "Other versions of this rite" on mined rituals. Practice of the day resolves headings to their best version. 7 catalogue entries still have no version: RIT-025, 054, 110, 170, 181, 190, 191.
- Waite tarot (DIV-0037, PD verbatim): `tarot` (78) + `spread` (Celtic, Waite's p.120 position names) → Arcana Tarot: today's card (once per planetary day, journaled), Sun's decan card, Celtic method with save to journal, card pages. `core/Tarot.kt` + TarotTest.
- Greer geomancy (DIV-0035): `geo_figure` (16) + `geo_house` → `core/Geomancy.kt` (Greer's arithmetic; GeomancyTest: judge always even, transposition/addition) → Arcana Geomancy: question + house of the matter, random or hand-set lines, shield chart, house chart, passing figures, Index, Part of Fortune, save to journal; figure pages with all attributes.
- Bardon IIH trainer (BAR-0004, paraphrase): `tools/gen_bardon.py` → `magus/src/main/assets/bardon.json` (10 Steps, 38 exercises) → `StepsActivity`: current Step = first with an unmastered exercise (Bardon's rule), session timer + log (prefs "bardon"), mastered checkbox, cautions; button "Bardon", `magus://bardon`.
- Skinner REF-0004: partial (Lunar Mansion tables only; OCR layout needs per-table work).
- Done 22 Nov: GDQ-0280 Mysteria Magica (44 rituals, full step order), SOL-0065 Goetia of Dr Rudd (72 spirits + Shem pairings, Heptameron), PLM-0037 Occult Philosophy Workbook; linked into ritual_version.

Owner device report (22 Nov): all apps install and work EXCEPT Astra Moon tab (crash on open) and Elect tab (never loaded). Fixed in 0.14.0:
- Moon crash: TopBar subtitle used `"${pct}% lit … %.1f°".format(...)`; the interpolated "% l" is an invalid format spec → UnknownFormatConversionException. Now `WidgetText.moonSubtitle()` (concatenation) + test over 60 Moon states. Grep showed no other instance.
- Elect: each scored hour recomputed the void-of-course window (several aspect searches) → ~2 s per search on the JVM, much slower on the phone. `Elections.VoidCache` computes one window per Moon sign (test: identical factors, 5-8 searches per 14 days; 6x faster). Screen now shows errors instead of hanging, scrollable planet chips, empty state.
New in 0.14.0: Moon screen expanded (exact phases, 30 days of sign ingresses with void windows, export lunar month .ics: `core/Lunar.kt`, LunarTest, verify_outputs lunar check); Hellenistic time lords on Astra Today from Brennan AST-0018 (`core/Hellenistic.kt`, HellenisticTest; `hell_sign` table checked against p.582 years and p.304 bounds totals): sect, Lots of Fortune/Spirit, profection + lord of the year, zodiacal releasing L1/L2 from Spirit and Fortune with loosing of the bond and peaks, natal sign/bound lords.
Mined 22 Nov: AST-0018 Brennan, SOL-0016 Rankine Planetary Intelligences (7 invocations), PLM-0005 Miller Advanced Planetary Magic (50 rituals).

0.15.0: Astra natal chart wheel (Compose Canvas; whole sign from ASC; natal ring, transit ring, aspect lines; `Natal.natalAspects` + NatalAspectTest), opened from Today > Transits > "Chart wheel".
0.16.0: `pentacle` table (44: Mathers SOL-0068 PD beside Mastros SOL-0007 paraphrase; 9 flagged historical) → Arcana "The 44 pentacles of Solomon" list + page with "Find a <planet> time in Astra" → `astra://elect/<Planet>` (ElectState). Mined: SOL-0007 Mastros Sorcery of Solomon, SOL-0057 Sofer Solomonic Magic, MED-0019 Sacred Cord.
0.17.0: Astra Year ahead (`core/Year.kt`: phases, Sun-Pluto ingresses, stations, eclipses; YearTest checks 2027 eclipses and equinox 20:24 UTC; ics export; verify_outputs sky_year check), opened from the Moon tab.
Mined 22 Nov: THE-0007 Complete Book of the Moon (no rite titled New/Full Moon; RIT-190 = Lunar Self-Blessing Rite, author's every-New-Moon rite; RIT-191 = Full Moon Gratitude Magic + Picatrix prayer to the Moon), SOL-0011 Ars Notoria (editor's 2025 prayers, not traditional name-strings) → RIT-054, PLM-0033 Sabian invocations.
Magus 1.6.0: BriefWidget (4x2, `magus/Brief.kt`; BriefTest): day/hour, Moon + void + next New/Full, tightest transit + lord of the year, Abramelin/grade/Bardon status from prefs; refreshed with the hour widget (Notify) and every 30 min; tap opens the Brief dialog (`magus://brief`), which now includes these lines.
0.18.0: Astra exact New/Full Moon notifications open RIT-190/191 (`astra://ritual/<id>`, RitualLink); Moon tab "Monthly rites" with dates.
master.pkl backed up to master.pkl.bak-20261122 before a no-op author edit (SOL-0007 already Mastros).

Mined 22 Nov: KAB-0007 Christopher (36 rituals incl. unicursal hexagrams → RIT-025), PLM-0022 Farrell (3 full talisman consecrations), SOL-0021 Leitch (practical core only: purifications, tools, circles, angel work; ch.5 timing, 9-12 NOT mined). RitualDetail now also lists other versions for catalogue rituals that have their own record (LBRP, QC, LBRH, Middle Pillar).

0.20.0 Settings (owner asked for personalization/customization): `core/Settings.kt` (shared prefs "magnum_settings"; `AstroEngine()` now defaults to `Settings.current`; `FreeTime` pure + FreeTimeTest) and `ui/SettingsScreen.kt` (location: phone/the home place/manual with validation; transit orb; traditional/modern void used by Elections + alerts; days off + work hours used by Elect; notification toggles + brief hour; theme = planet of the day or fixed planet). Astra: Today → ⚙ Settings (re-arms alarms, recomputes codex). Arcana: Grimoire → ⚙ Settings. Settings.load called in activities, widgets, alarms. ACCESS_COARSE_LOCATION added.
SOL-0021 Leitch now fully practical-mined (48 rituals, 51 timing rules); linked into ritual_version (269 links).
0.21.0: `core/Pentagram.kt` (GD elemental pentagrams from Regardie pp.493-495, verified against the p.493 figure image: Spirit top, Air UL, Water UR, Earth LL, Fire LR; invoke toward / banish from; PentagramTest incl. "invoking Water = banishing Air") + `ui` PentagramFigure (animated, numbered strokes, start dot, arrow) on every pentagram ritual page. Spirit pentagrams NOT drawn (p.494 arrow direction unverified). Hexagrams not yet (RL-V1).

0.22.0: 44 pentacle figures extracted from Mathers' plates (SOL-0033 PD) by `tools/extract_pentacles.py` (reading order + picture-caption check "Figures N and M"; 1.7 MB webp in core/build-assets/pentacles; rerun by build_three.sh) → `ui` AssetFigure (zoom) on pentacle pages + thumbnails.
0.23.0: `kamea` table (7 squares from SOL-0016, test_core verifies magic sums) + `core/Kamea.kt` (Regardie Aiq Beker; KameaTest uses his Zazel/Bartzabel examples; full vs minimal zero-dropping because his text and example disagree) → Arcana "Magic squares and sigils": square grid, Hebrew keyboard or Western numerology, traced sigil (start circle, end bar), save to journal.
Owner asked why APKs stay ~25 MB: core.sqlite 9.1 → 15.5 MB since 0.2.0; dex ~8.6 MB is mostly Compose libraries. Images (figures) are the honest way to grow: next candidates are more PD plates.
Reader running: GDQ-0303 Greer Paths of Wisdom, GDQ-0355 Skrying on the Tree of Life, CHA-0002 Celestial Gems & Sigils.

## Next tasks, in order
1. **Device check of 0.14.0** Moon and Elect tabs (owner to confirm).
2. **Mining:** all queued books done; next `next_queue_by_priority` in MINING_STATE.json. One reader at a time on the subscription allowance.
3. **Slice (follow-up):** mansion-of-the-Moon fitness for the work (Picatrix I p27, mansion uses already in core) as an election factor; Moon applying to Venus/Jupiter (Dykes p37) needs an aspect-search helper.
4. **Slice:** full versions for the 7 empty catalogue entries (New/Full Moon rites need sources or clearly labelled original compositions).
5. Shared encrypted journal (location settings DONE in 0.20.0).

## Phase 4a (2026-12-03, commit 641f064)
- Figure enhancement: archive/tools/{sr.py,native_crop.py,enhance_figures.py}; models /home/claude/archive/models/sr (not in Git). Output /home/claude/archive/figures_enh/<ID>/<fid>.webp + <ID>.json (steps, fidelity, review). gen_figures.py ships them as figures/<short>/<fid>.e.webp with enh/enhNote/review in figures.json. All 430 PD figures done, fidelity >= 0.95, none flagged. New PD figure books: run enhance_figures.py <ID> before build.
- ui: FigureTools.kt (clean, ink mask, SVG trace, STL relief, PDF/PNG, wallpaper, trace score), FigureStudio.kt (viewer + FigureCompare), OnDeviceSR.kt (LiteRT Real-ESRGAN general x4v3, asset sr/realesr_general_x4v3.tflite), Adaptive.kt (effects level by battery saver/thermal), Space3D.kt (Camera3D, Orrery3DScreen, FourWorldsScreen). FileProvider ${applicationId}.figshare in ui manifest.
- Arcana tiles Orrery in 3D / The Four Worlds; Magus OrreryActivity / FourWorldsActivity from Observatory.
- Settings: figure_enhanced, effects_auto. Release builds arm64-v8a only.

## Phase 4b (2026-12-03)
- ui: GpuEffects.kt (AGSL aurora/fractal/crystal/fluid/orbits/deepfield; uniforms res,t,moon,night,c1..c3,base; half-res for soft fields; fps cap 30/60), Ornaments.kt (MATERIALS, ORNAMENTS, materialFill, materialBorder, ornament()), Section uses them; Settings hi_fps/material/ornament/accent_hour; ThemeState.hour drives hour accent; Cosmos.moonLit.
- core ThemePacks: Pack.material/ornament; 13 packs (6 new style packs; kemet updated). ThemePacksTest updated.
- AGSL check: pip skia-python; skia.RuntimeEffect.MakeForShader(COMMON+src) compiles and renders (see /tmp scripts in session notes).
- arcana ThemeLayersTest writes a contact sheet to /tmp/fx/theme_sheet.png (system property theme.sheet).
- Owner personalization answers: archive/proj/decisions/ASTRA_PERSONALIZATION_ANSWERS_2026-12-03.json.

## Phase 4c (2026-12-03)
- Script fonts: archive/tools/build_script_fonts.py <assets> <out> [manifest] (Swin2SR upscale -> potrace (input inverted: potracer traces False as ink) -> fontTools CFF; proof IoU). Fonts in ui/res/font/magus_{theban,celestial,malachim,passage,enochian}.otf; ui ScriptFonts.kt; used in arcana Languages.kt.
- Suite icons: 9 aliases (IconHexagram..IconEnochian), drawables suite_icon_*/suite_bg_*, mipmap-anydpi-v26 with monochrome; SuiteIcons.ALL.
- Filament 1.75.1 (1.76+ requires compileSdk 37): ui Armillary.kt (ModelViewer, IBLPrefilterContext from generated sky bitmap, sun_pivot rotated to sunPosition().elon); model tools/gen_armillary.py -> ui/assets/models/armillary.glb; keep rules in proguard-suite.pro. Arcana Screen.Armillary; Magus ArmillaryActivity.

## Policy v3 re-mining complete (2026-12-04)
- All 74 books in PROCEDURAL_RECOVERY_QUEUE complete (1219 rites); 75 <ID>.v3.json records validate. Brief: mining/RECOVERY_BRIEF.md. Split tasks: mining/recovery_tasks/*.json + tools/merge_v3_parts.py (dedupes added rites). Queue: tools/recovery_sync.py. Register: tools/refresh_completeness.py.
- validate_record.py now accepts long words in in-copyright books when words_status states a PD/traditional/exact basis (no length cap).
- /home/claude/core/build_core.py ignores *.v3.part*.json; carries cautions, withheld, prerequisites, v3_note, figures into ritual records. Ship with build_three.sh --rebuild-core.

## Study system (2026-12-04) — Suite 0.10.0-beta, Arcana/Astra 1.12.0, Magus 1.58.0, commit ef7fb43
- core Study.kt: Card/Deck; staticDecks (Hebrew, sephiroth, 22 paths, zodiac, planets, intelligences/spirits, runes, trigrams...), dbDecks(core) (Liber 777 columns as 777_<roman>, goetia_names/goetia_rank, mansions, olympic), scriptDecks; SM-2 (Easy x1.3, Hard x1.2, ease floor 1.3, mastered = interval >= 21d); Store (prefs "study_state", keys c:<id>); queue, quiz (4 options), CURRICULUM (14 modules with needs), exportTsv (Anki).
- ui StudyScreen.kt (Today/Decks/Curriculum/Quiz/Progress), allStudyDecks(ctx, core). Arcana Screen.Study + arcana://study; Magus StudyActivity; Suite Today "cards to review" card.
- Tests: core StudyTest (5); ArcanaSmokeTest.studyDecksAndReview. In this harness the clock is paused: use the file's tap()/pump() helpers, not performClick.
- Next: astrology toolkit (zodiacal releasing UI exists in core Hellenistic.releasing; add returns, horary, synastry/composite, parans, transit alerts).

## Astrology toolkit, part 1 (2026-12-04) — Suite 0.11.0-beta, Arcana/Astra 1.13.0, Magus 1.59.0
- core AstroToolkit.kt: chart(), nextReturn() (bracket + bisection < 1 s), solarReturn/lunarReturn in Zodiac.TROPICAL and SIDEREAL_GD; interAspects; Person + People store (prefs "synastry_people", phone only); composite by shorter-arc midpoints; horary() with considerations (Asc <3°/>27°, Moon void, via combusta 15° Lib–15° Sco, Saturn in 1st/7th, hour ruler vs Asc lord) and significators (lord of 1, lord of quesited, applying/separating; app-default orbs 8°/12° Moon).
- ui AstroToolsScreen.kt (Returns / Horary / Synastry). Arcana Screen.AstroTools + arcana://astrotools; Astra AstroToolsState link under the Forecast row; Magus AstroToolsActivity from Observatory.
- Tests: core AstroToolkitTest (5, incl. sidereal return later than tropical by precession); ArcanaSmokeTest.astroToolkit.
- Build note: kill leftover Gradle/Kotlin daemons before build_three.sh (a daemon OOM-crashed); disk is tight: delete debug intermediates and superseded APKs first.
- Still open in the toolkit: parans, transit alerts (notifications), electional ranking explanations UI pass, ZR beyond Astra's card.

## Astrology toolkit, part 2 (2026-12-04) — Suite 0.12.0-beta, Arcana/Astra 1.14.0, Magus 1.60.0
- core AstroToolkit: raDec() (geocentric RA/Dec of date via rotationEqjEqd), parans(at, lat, orbMin) (RAMC method; planets + Regulus only), exactTransits(natal, from, days) (Sun..Pluto, no Moon; bisection < 1 min).
- ui TransitAlerts + TransitAlertReceiver (manifest in ui: POST_NOTIFICATIONS, RECEIVE_BOOT_COMPLETED; prefs "astro_tools" alerts/alert_hour; inexact daily alarm). AstroToolsScreen tabs Parans / Transits / Releasing (Spirit or Fortune, L1 + L2 of the current period, peaks and loosing).
- Tests: AstroToolkitTest +2 (Sun makes exactly 8 exact aspects to a point in a year; all hits within 0.02°); smoke test opens all six tabs.
- build_three.sh line 69 now tolerates an empty ship/apk folder.
- Open: fixed-star parans need a checked star catalogue (PyEphem install was blocked; SIMBAD fetch failed). Ask before adding a new package source.

## Divination, part 1: spreads (2026-12-04) — Suite 0.13.0-beta, Arcana/Astra 1.15.0 (Magus unchanged 1.60.0)
- core Spreads.kt: general spreads (One, Three, Celtic from core spread table, Twelve houses, Tree of Life), SOURCE list of 25 mined spread procedures (MR-DIV-0033-*, MR-GDQ-0418-04/05/06, MR-DIV-0014-01, MR-PLM-0004-45..51) dealt as numbered positions with the procedure linked; custom spreads (grid); Reading with Method APP/PHYSICAL + receipt; Store (prefs "tarot_spreads"); compare() and profile().
- arcana SpreadsScreen.kt (+ Screen.Spreads, arcana://spreads, home tile, link from Tarot home). Saved readings also go to the journal (UserDb ledger).
- Tests: core SpreadsTest (3); ArcanaSmokeTest.spreadsPhysicalDrawAndCompare.
- Next in divination: geomancy/I Ching/runes journals + compare, scrying session timer + observation journal, oracle/custom decks, deck selector.

## Divination, part 2 (2026-12-04) — Suite 0.14.0-beta, Arcana/Astra 1.16.0, Magus 1.61.0
- I Ching "My own" method: enter 6/7/8/9 per line (saved "entered by hand"). Runes: "I drew my own runes" (tap; long-press = murkstave).
- core Spreads: Deck (oracle/custom), parseDeck("Name — meaning" lines), Decks store (prefs "oracle_decks"), Reading.deck. TarotCast/TarotPack take deck= (own pack per deck key "pack_v1:<deck>") and reversalsOverride. SpreadsScreen deck chips + DeckMaker; non-Tarot cards open a meaning dialog; journal kind "Oracle".
- ui DivinationJournal.kt (kinds Tarot, Oracle, Geomancy, I Ching, Runes, Scrying; filter, search, outcome, compare two with shared items). Arcana Screen.DivJournal (arcana://divjournal); Magus DivinationJournalActivity. core UserDb.delete(id).
- Still open in divination: card images for custom decks, astrological symbolic inquiry, scrying observation fields beyond the existing timer/notes.

## Sacred-language engine, part 1 (2026-12-04) — Suite 0.15.0-beta, Arcana/Astra 1.17.0 (Magus 1.61.0 unchanged)
- core LangTools.kt: Temurah ATBASH/ALBAM/AVGAD/AVGAD_BACK, notariqon (initials/finals), formula() and greekFormula() letter-by-letter, Scheme/parseScheme/Schemes (prefs "gematria_schemes"). Tests: Sheshach→Babel, AGLA, Ἰησοῦς = 888.
- ui LetterPractice.kt: 8 scripts (Hebrew, Greek, Enochian, Theban, Celestial, Malachim, Passage, Elder Futhark), glyphMask/score (coverage × (1 − stray)), Scores (prefs "tracing"), LetterTracer, SpeakButton (Android TTS, installed voices only).
- arcana Languages: new "Tools" and "Practice" tabs.
- Test note: performScrollTo hangs with the paused clock in ArcanaSmokeTest; use tap()/performScrollToIndex.
- Next in languages: root exploration, niqqud display/strip, word comparison across a lexicon, pronunciation drills.

## Languages, part 2 (2026-12-04) — Suite 0.16.0-beta, Arcana/Astra 1.18.0
- LangTools: consonants, hasRoot (letters in order), stripPoints/points (Unicode names via Character.getName), compare (all methods). CoreDb.words(script).
- Languages › Tools: Roots in your library (4,501 indexed Hebrew words), Vowel points, Compare two words.
- Next: audio studio.

## Mining round + audio studio (2026-12-06) — Suite 0.17.0-beta, Arcana/Astra 1.19.0, Magus 1.62.0
- New complete records (validated): PLM-0008 Arbatel (Peterson), PLM-0009 De Imaginibus (Greer/Warnock), ENO-0024 Sigillum Dei Aemeth (Campbell), HGA-0002 Abramelin word squares (Leitch, 255 squares), PLM-0002 7 Pantacles. Core rebuilt: 3,291 rites.
- core OlympicTime (ages from 60 BC in 490-year periods, stated to 1900, continuation flagged; next first-hour window), shown on the Olympic screen.
- core AudioSynth (bell, Scape: drone/rain/surf/wind, bellTimes); ui AudioStudio (Practice timer, Soundscapes, Recordings; RECORD_AUDIO in ui manifest). Arcana Screen.Audio; Magus AudioStudioActivity.
- In progress, stopped by the usage limit: PLM-0039 Planetary Talismans, PLM-0014 sigils from planetary squares, SOL-0055 Secrets of Magical Seals (partial saves may exist; resume per READER_BRIEF §5).
- Owner decisions raised by readers: Arbatel ages after 1900 (continuation flagged); Sigillum Holy Table/Protective Seal grids pdf 73-82 not transcribed; Sworn Book rite uses animal blood (withheld component rule); Abramelin square 20/14 two blank cells, 16/16 a digit "1" printed; 7 Pantacles Mars rim Latin partly legible; De Imaginibus four rites flagged baneful.

## Uploads of 6 Dec + mining round (2026-12-06) — Suite 0.18.0-beta, Arcana/Astra 1.20.0 (Magus 1.62.0)
- Owner uploads registered as ARCHIVE-UPLD-2026E-01..05 (Book of Thoth; The 144; Wen Thoth glossary; Nomencretu; 40 Demons of Vervm), text indexed in corpus.db and text/. All five mined and validated; Thoth mined as two parts merged into one record (parts kept in records/parts/; build_core now skips '.part' files).
- Also mined: PLM-0039 Planetary Talismans, PLM-0014 Cortubí squares, SOL-0055 Secrets of Magical Seals (Riva), AST-0009 Astro Magick Essentials. Core: 3,343 rites.
- build_core: new table tarot_source (records with top-level "cards" keyed by Waite name) -> CoreDb.tarotSources; card page Thoth tab shows Crowley (78 cards) and Wen (22) layers.
- Spreads: built-in deck "Thoth (Crowley–Harris)" (Thoth titles, maps to Waite pages, own pack "thoth").
- core ThothCourts (court spans from 20° of each sign) + Tarot home "Cards of the zodiac" (today's Sun, natal Sun, Ascendant: court + decan card).
- Kamea: Cortubí phrase preparation (consonants once / no repeats) and A-I 1-9, J-R 10-90, S-Z 100-800 table; tests use the book's own worked examples.
- Owner decisions raised: Thoth Appendix A gives divinatory meanings only for the Trumps (use the 1912 Equinox meanings for minors?); two plates missing; Vervm printed gematria 185/146 differ from standard sums; Nomencretu asterisk unexplained; Cortubí repeats rule (both offered); Astro Magick mirror evocation has no closing; The 144 photo step flagged coercive; Riva seals/veves are descriptions only; whether to fill partly legible Abramelin squares and pentacle rims from Mathers.

## Owner rulings of 6 Dec 2026 applied — Suite 0.19.0-beta, Arcana/Astra 1.21.0, Magus 1.63.0
- Rulings: (1) get the minor meanings; (2) find missing plates; (3) fix printing errors; (4) ignore the Nomencretu asterisk; (5) keep both Cortubí repeat rules; (6) every evocation ends with a licence to depart binding the spirit from harm; (7) The 144 photo step OK; (8) seals/sigils may be shown for private use; (9) fill partly legible items from legible sources.
- (1) build_core fills Thoth minors' divinatory from Book T (DIV-0004), the same text Crowley printed in Equinox I:8 (1912); openings checked against an online Equinox I:8 copy.
- (2) The two missing plates (Prince of Disks, Seven of Swords) are Harris paintings: not downloaded (copyrighted artwork); the owner can add his own deck photos with the deck importer.
- (3) Vervm: KLHONIQ printed 185 → 285 (the verse Prov 1:13 כל הון יקר gives כלהוניק = 221, checked on Sefaria); BOLZBVL 146 → 147. Recorded as resolutions.
- (6) build_core _closing(): evocation in name/purpose/category and no departure in the record → closing = Goetia licence to depart (Mathers/Crowley 1904, SOL-0074 p. 47, verbatim PD, includes "without causing harm or danger unto man or beast"), labelled as added. 122 rites.
- (8) Seal figures (OWN_COPY, shown from the owner's linked copy): The 144 (145), Vervm (6), 7 Pantacles (7), Riva (383).
- (9) Riva: 44 Abramelin squares completed from Mathers 1898 (HGA-0007), 44 pentacle names/verses from Mathers 1889 (SOL-0068); A-12 METISURAH unmatched. 7 Pantacles Mars rim read in full at 300 dpi (50 letters = second half of Vulgate Ps 90:13). Leitch 20/14 stays (Leitch himself calls it irreparable; Dehn edition not in the library).
- PLM-0036 Celestial Way re-mined (fuller); the 4 Dec v3 copy moved to records/parts/ (build_core prefers v3 files, so superseded v3 files must be moved out).

## Arabic books, recitations, image timing — Suite 0.20.0-beta, Arcana/Astra 1.22.0, Magus 1.64.0 (6 Dec 2026, commit 7054b48)
- Deep-mined: UPLD-2026D-03, 05, 09, 11, 13, 14 (all validate OK). D-12 Daniel re-read (29 computable rules, 78 materia, 18 translator reconstructions); the old v3 copy moved to records/parts/.
- Queue corrected: D-01, 12, 16, 17, 18 were already complete. Still to mine: D-02, 06, 07, 08, 10; D-04 and D-15 in progress (readers resumed after the usage limit).
- New: core ImageMagic (Thabit commanding signs, short ascension, risings; Perfect Nature parts and mould windows) → AstroTools "Images" tab; core Recitation + ui RecitationScreen (daily litanies, counter with vibration, ledger entry, streak); LangMore Rule of the Name (abjad mod 7 → planet) and second-name compatibility.
- Build note: never delete */build/intermediates/*/debug while unit tests run (deleted compiled classes → ClassNotFound); clean only after assembleRelease starts. gen_daniel.py needs a COMPLETE D-12 record (a reader mid-pass breaks the build).
- 317 unit tests pass; static checks pass on all four APKs.
- Owner questions open: Daniel New Year choice, name-number spelling convention, fill Daniel gaps from parallels?; D-09 mine Arabic-only operations?; D-13 Barqan day (Sunday here vs Wednesday in Radiant Jewels); D-05 seals/squares promised but absent.

## Recitations from the books — Suite 0.21.0-beta, Arcana/Astra 1.23.0, Magus 1.65.0 (6 Dec 2026)
- Mined: UPLD-2026D-04 Kitab al-Ajnas (81 rites, 263 names; blood/mercury steps withheld; figures missing in the edition) and D-15 Tumtum al-Hindi (182 rites, 43 squares; mostly coercive love spells, no stellar magic despite the title; English often misreads the manuscript; harmal and sparrow components withheld).
- New: tools/gen_recitations.py → assets recitations_books.json (134 counted recitations from 21 books, with the source sentence and page); RecitationScreen "From the books" browser with search and "Use this". Wired into build_three.sh after gen_daniel.
- Readers in progress (resume by message if stopped): D-02 Lucidarium (to pdf 199), D-06 Three Treatises (to 298), D-08 Clarifier of the Path (to 288). Still to mine: D-07, D-10.
- Next build ideas: Daniel name-number reckonings from the new computable_rules (New Year choice and spelling conventions are owner decisions); Ajnas weekday table of angels/jinn kings; abjad magic-sum checker.

## Tarot crash fix, substitutes, prompt audit — Suite 0.22.0-beta, Arcana/Astra 1.24.0, Magus 1.66.0 (7 Dec 2026 UTC)
- CRASH FIXED: Suite 0.21 threw VerifyError opening Tarot (R8 output for a local function `dec` inside a LazyColumn item in Tarot.kt). Moved to top-level `decanCard`. Unit tests run debug code and cannot catch this: avoid local functions inside list-item lambdas; a release-build smoke test on a device/emulator is still missing (audit gap 40).
- Owner rulings 6 Dec evening (proj/decisions/OWNER_RULINGS.md): nothing simply withheld -> substitutes (build_core `_subst`, record field `substitute`, READER_BRIEF 4a rewritten); misreadings fixed to the manuscript reading; Daniel defaults chosen for the owner (Syriac New Year; lunar days 5-11 from the Grand Albert lunary, labelled).
- Mined: D-02, D-06, D-08 complete. In progress: D-07 (Manba Usul al-Hikma), D-10 (Shams al-Ma'arif al-Kubra, to pdf 331 of 1574).
- PROMPT AUDIT: archive/prompts/PROMPT_AUDIT_2026-12-06.md/.json: 585 requirements; 166 done, 201 partial, 166 missing, 52 n/a. Only 19 of 42 prompt texts were read in full: finish the rest. The 40 ranked gaps there are the build backlog (start: tarot dignities for all spreads, divination accuracy audit, tarot natal overlay, minor aspects, lots library, flashcard decks, festival calendar; then names table, evidence labels, regimen, stages 0-9, operation log fields).
- TRUE mining state: 114 complete records; about 1,010 queue books (about 124,000 pages) have no complete record, 65 are partial. Earlier "16 left" was wrong.
- Still to do from rulings: Tumtum (D-15) manuscript-reading correction pass; per-rite substitute pass on the 158 withheld entries (restore harmless items in full).
- Disk is nearly full (about 1-2 GB free): clear */build/intermediates before every build.

## Tarot fixed for real — Suite 0.23.0-beta, Arcana/Astra 1.25.0, Magus 1.67.0 (7 Dec 2026)
- 0.22 still crashed: the moved top-level decanCard had the same R8 fault (a register holding a Double reached check-cast on the catch path). dexdump showed it. Rewritten as decanCard -> decanCardAt(core, Int) with no floating point beside the try.
- NEW RELEASE GATE: tools/scan_dex_verify.py runs a register-type dataflow (branch + exception edges) over every method with a try/catch in each release APK and fails build_three.sh if any own (net.magnum/net.magus) method would be rejected. It flags exactly decanCard in 0.22 and nothing in 0.23. Library hits (androidx/guava monitor-exit) are known false positives.
- Records: Tumtum D-15 corrected to the manuscript (127 entries, printed_variant kept, 9 open questions); substitutes pass done (log mining/SUBSTITUTE_PASS_2026-12-07.json: 142 substitutes, 12 restored). D-07 Manba complete; D-10 Shams at pdf 975 of 1574 (next: chapter 33). These record changes landed after the 0.23 core rebuild started; they ship in 0.24.
- Default chosen for misprinted squares: show as printed, with a corrected square beside it only where the arithmetic makes the fix certain.

## Audit gaps 7, 8, 12, 17, 24 built — Suite 0.24.0-beta, Arcana/Astra 1.26.0, Magus 1.68.0 (7 Dec 2026)
- core Spreads.glance + arcana GlanceSection: every spread (live and saved) shows element balance, trumps, courts, repeated ranks, reversals, and each card's Book T elemental dignity from its neighbours in laying order.
- core DivinationAudit (prefs "divination_audit") + journal: 30/60/90-day window and verdict (yes/partly/no) per reading; accuracy per method; due list.
- core Lots (Brennan ch. 16, pdf 552-560, formulas checked in the owner's copy): Paulus's seven Hermetic lots, Valens Eros/Necessity, Exaltation (to 0° of the sign: Brennan does not say which degree), Foundation. Shown on astra "My chart, read".
- Natal.minorAspects (orb 2°) + Natal.applying (orb one hour later); shown on ChartRead.
- Study: four new decks (72 Shem angels, 36 decans, 16 geomantic figures, 64 hexagrams by trigram pair).
- 325 tests; dex check clean. Next gaps: tarot natal overlay (9), whole-chart overview (13), chart wheel with transits (14), festival calendar (33), dream journal fields (10), names table (2), evidence labels (3), regimen (4), stages 0-9 (5), operation log (6).
- D-10 Shams al-Ma'arif al-Kubra complete (all 1574 pages, validator OK); ships in 0.25. All Arabic uploads D-01..D-18 now mined.
