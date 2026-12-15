# ASTRA OMNI-GENESIS Ω∞: reconciliation with the real state (2 Dec 2026)

The owner's directive (58,363 bytes, SHA-256 `c1a161ad…0fff95`) was received on 2 Dec 2026 as an additive coordination layer over every earlier prompt. This page records, section by section, what already exists, what was done in the session that received it, and what is next. Nothing here is a plan without evidence: each line names a file, a test or a count.

Verbatim copy of the directive: workspace `archive/proj/31_ASTRA_OMNI_GENESIS_Omega_Infinity_Master_Prompt_2026-12-02.md`.

## Where the live state is kept (workspace paths)

| What | File | How it is made |
|---|---|---|
| Measured checkpoint (section 13 schema): commit, versions, tests, APK hashes, signing certificate, gates G0–G8 | `eco/…/runtime/CHECKPOINT.json` | `python3 -I magnum/tools/checkpoint.py` (never typed) |
| Open work, stable ids, explicit states | `eco/…/runtime/TASK_GRAPH.json` | hand-kept |
| Decisions, blockers, reader cursors, owner actions | `eco/…/runtime/CHECKPOINT_NOTES.json` | hand-kept |
| Every owner instruction, order of authority, conflict rulings | `eco/…/runtime/INSTRUCTION_LEDGER.json` | `python3 -I archive/tools/instruction_ledger.py` |
| State of each of 1,745 sources | `eco/…/runtime/CORPUS_COVERAGE.csv`, `COVERAGE_SUMMARY.json` | `python3 -I archive/tools/coverage_states.py` |
| Narrative log, newest first | `archive/proj/CONTINUATION_HANDOFF.md` (Project doc 12) | each round |
| Cross-agent rules | `magnum/AGENTS.md`, `magnum/CLAUDE.md` | short, pointers only |

`STATE.md` and `TASKS.md` (21–22 Nov) are marked superseded and kept.

## Section by section

**§1 Constitution.** In force already through the owner's standing rules (privacy, copyright, no fabrication, no harm to named people, ask before destructive or paid actions). Order of authority and seven conflict rulings are written down in the instruction ledger (C-01 copyright against "use the full material"; C-02 widgets optional; C-03 one reader at a time; C-04 stopped readers are restarted; C-05 engine natal block over figures typed in old prompts; C-06 no remote repository until private constants leave tracked source; C-07 no paid usage).

**§2 Instruction recovery.** 19 instruction files (14 Nov – 2 Dec) with locator, size, hash and date, and 11 chat instructions, are in the ledger; the 44-file prompt folder stays in `archive/prompts/PROMPT_REGISTER.md`. The Hermetic Prompt Compiler v0.1 (`magnum/tools/hpc`) exists with one spec (deck importer); it was not extended this session.

**§3 Source of truth.** One local git repository, `/home/claude/magnum`, branch `main`, no remote. The build is reproducible on this machine with `./build_three.sh --rebuild-core`; no second environment has been tried.

**§4 Control plane.** Done this session: checkpoint generator, task graph, instruction ledger, coverage states in the directive's vocabulary, AGENTS.md. Existing registries were extended, not duplicated.

**§5 Source excavation.** Counted on disk on 2 Dec: 1,745 sources; 140,670 pages in the page index; 111 deep-mining records (110 finished ones pass validation, after the validator learned to honour a ritual's own public-domain marking; Geosophia II is in progress). States at the end of the session: implemented 109, partial 21 (19 are chart files), extracted 1,020, blocked (scan without text) 62, discovered 271, inaccessible 7, superseded 251, deferred 4. 1,038 queue entries have no deep-mining record yet. The app database holds 50,972 mined rows and 2,209 rites. This session: Swart, *Book of Seals & Amulets* finished and integrated; Schrödter, *Commentaries on Agrippa* finished (restarted on the owner's instruction); Stratton-Kent, *Geosophia II* started.

**§6 Charts and calculation.** None of the nine file names listed in the directive is in the workspace. Nearest on file: `TraditionalNatalRegiomontanus.PDF`, `TraditionalNatalWholeSignTopocentric.PDF`, `ParansAllNamedStars.pdf`, `NatalChartParans.pdf`; there is no Placidus or Porphyry chart and no TransitCalendar file. Chart files: 42 read into the private chart store, 19 partly, 77 not yet read, 81 duplicates. The engine has Ascendant and Midheaven (within 0.3° of the chart on file) and whole-sign places; other house systems are the next engine task (T-AST-01). The old Moon-screen crash and empty Elect screen: every Astra tab is opened on the real assets in tests and must fill the screen; no phone report since the fix.

**§7 Capability map.** Added this session, in all three apps: scrying (mirror, crystal, tattva doors); Hebrew amulets, seals and squares. In Arcana: divination cast by the querent's own hand (tarot pack kept between readings, coins or yarrow, sand tray, rune bag), and the Celtic cross laid out with every card named. Widgets were kept working and not extended (§7.7).

**§8 Phone performance.** Not measured: no device here. Tests run on the JVM.

**§9 Releases and gates.** For Magus 1.32.0 and Astra/Arcana 0.86.0: G0 met (local repository), G1 met on this machine, G2 self-reviewed only, G3 met (171 tests), G4 met, G5 met (one debug certificate on all three, `620be814…6477fe`, same keystore since the first build), G6 met, **G7 pending** (only the owner's phone can give it), G8 pending. No CI and no remote: none is linked and the repository may not be published.

**§10 Agents and cost.** One reader agent at a time. No paid usage was started. Readers stop at the plan's usage limits and are shown as stopped when a new message arrives; a stopped reader needs a new one, which the brief now handles by saving every 8–10 pages.

**§11–12 Task graph and verification.** `TASK_GRAPH.json` holds the open items with states and evidence. Independent verification this session: every number square in Swart re-added by a second program and again in a test; planetary squares compared with the app's own in eight orientations; casting odds tested statistically.

**§13 Checkpoint.** `CHECKPOINT.json`, regenerated at the end of each round.

## Owner-reported faults handled in this session

| Report | Finding | State |
|---|---|---|
| Magus keeps crashing | A card read a grid stored as text; fixed in 1.29.1/1.30.0; every screen is now started in tests | test level; phone check pending |
| Daily tarot card always reversed | Not reproduced in the old code (2,069 of 4,000 deals reversed; 23 of 60 presses in the screen). The draw was rebuilt as a real shuffle of a kept pack; the card's way up is written beside it with a receipt | test level; phone check pending |
| Opening a card in a reading and pressing Back lost the reading; cards not named | Cause found: Arcana keeps only the top screen alive. The reading now lives outside its screen and is saved on the phone; cards are named on the table; a touched card opens over the reading. Same fault fixed for geomancy and the Opening of the Key | test level; phone check pending |

## Found while reviewing the code, not yet fixed

- **T-UX-01** Astra discards a tab's results while a sub-screen is open over it (same fault class as the tarot report).
- **T-CTL-05** Natal constants sit in tracked source (`core/Natal.kt`, a caption in Astra). Harmless while the repository is local; must move to an ignored file before any remote.
- **T-AMU-02** Swart's scan lacks 82 pages (figures); about two dozen amulets are recorded from prose alone.
- **T-ENV-01** Disk: under 4 GB free.

## Next, in order

1. Integrate Schrödter and Geosophia II as their records validate.
2. T-UX-01, with a test that reproduces it first.
3. T-AST-01 house systems (equal, Porphyry, Regiomontanus, Placidus) checked against the charts on file.
4. Queue: SOL-0044, AST-0014, AST-0015 (paraphrase only), then the 77 unread chart files.
