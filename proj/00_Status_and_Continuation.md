# OMNI-ARCHIVE Ω∞: Status and Continuation
*Recovery document (Directive §21). Read this first when resuming.*
Last updated: 21 Nov 2026 (UTC), after the fifth block (Ritual Library and core.sqlite).

## Where things stand
- **Phases 0, 1 and 2 are done** (first pass).
- **Phase 3:** text and index are done; OCR is paused at 9 books.
- **Mining:**
  - **M1 (machine: outlines, concordance, ritual locator)** is done for the top 500.
  - **M2 (deep records)** is done for 4 sources: Agrippa II.22, Agrippa II.33, Picatrix III.7 (partial), the Goetia 1904 Preliminary Invocation.
  - Only cite a book's contents as reviewed where an M2 record exists.
- **Build:** B0 shared core started; the major app build is gated at 500 mined texts (his decision, 21 Nov).

## Corpus totals (verified by code)
- **1,713 manifest rows:**
  - 1,126 book files;
  - 554 personal chart/calendar rows (262 unique, plus duplicates across the two upload rounds);
  - 19 other uploads;
  - 14 project items.
- **Book files by state:**

  | State | Files |
  |---|---:|
  | Mineable | 1,036 |
  | Needs OCR (12,609 pages) | 82 |
  | Unreadable (HOMSI 5=6, encrypted at source) | 7 |
  | Duplicate | 1 |

- **Extracted text:**
  - 40.5 M words;
  - 137,029 indexed pages in `archive/corpus.db` (FTS5 table `pages(archive_id, page, text)`).

## Workspace layout (rebuild if the session was reset)
| Path | What |
|---|---|
| `/home/claude/lib/Books_*` | Unpacked books (from `tools/extract.py`) |
| `/home/claude/incoming/charts`, `/home/claude/pers` | Personal zips, unpacked |
| `/home/claude/archive/manifest_raw.json` → `books.pkl` → `master.pkl` | Manifest pipeline (`manifest.py` → `classify.py` → `build_all.py` → `batches.py`, plus the manual duplicate fixes logged in 01 §2.3) |
| `/home/claude/archive/text/<ARCHIVE-ID>.txt` | Full text; `\f` = page break |
| `/home/claude/archive/corpus.db` | Page-level FTS5 index |
| `/home/claude/archive/OMNI-ARCHIVE_Master_Manifest.xlsx` | Downloadable manifest (`build_xlsx.py`) |

**If the workspace is gone:**
1. Re-upload the zips.
2. Rerun these in order:
   1. `extract.py`
   2. `manifest.py`
   3. `classify.py`
   4. `build_all.py`
   5. `batches.py`
   6. `extract_text.py`
3. Reapply the duplicate fixes listed in 01 §2.3.

The IDs are deterministic: they come from category and title order.

## Done on 21 Nov (third session block)
- **Library concordance (Phase 4, locate).**
  - 368 entities: angels, spirits, Shem, Goetia, names, mansions, stars, sephiroth, qliphoth, materia.
  - 133,324 page hits, stored in the `mentions` table of `corpus.db`.
- **T01 book cards.** Outline/TOC plus top entities for all 50 books, in `archive/mining/T01_cards.json`. 38 have bookmarks; the rest use headings found in the text.
- **First mined record: Agrippa II.33, the 28 lunar mansions.**
  - Names, start degrees, and uses paraphrased, with PDF pages.
  - Source: ARCHIVE-BOOK-PLM-0040, the Purdue translation.
  - Saved to `archive/mining/records/agrippa_II33_mansions.json`. It feeds the daily mansion line.
- **OCR started.**
  - grc and lat models installed (`/home/claude/tessdata`).
  - Runs resumably via `tools/ocr.py O01,O02`; `ocr_log.json` records progress and confidence flags.
- **Daily Codex layer** (`almanac/codex.py`). Adds:
  - six time slots;
  - the statement of intent;
  - decan, Shem, Goetia, Olympic spirit, Tree/Qliphah, tarot, rune;
  - progressions and the solar return;
  - mansion uses;
  - 28 New and Full Moon rituals.

  See 05 for the spec and feature register.

## 21 Nov (fourth block): ASTRA-MAGNUM directive received
- **Decision:** modern GD Shem counting (tropical, from 0° Leo).
- **Answers and design rules** written to 06 (Tree ascent/descent, Chaldean order, alchemy, the order of self-initiation).
- **State reconstruction, two-app split, gap matrix and roadmap** written to 07. The new two-app split replaces P-08.
- **Mined records added** (archive/mining/records/):
  - agrippa_II22_planetary_tables.json (7 tables, arithmetic verified);
  - picatrix_III7_planetary_rites.json (partial).
- **Daily brief now adds:** Lapidus alchemical operation of the month, geomantic figures of the day ruler, Greek vowel.
- **Your instruction:** mine the highest-value books first (no OCR focus), then build the apps; the apps are the top priority.

## 21 Nov (fifth block): your decisions and the start of build B0
- **Decisions:**
  - **App names kept:** Arcana Magnum and Astra Operandi.
  - **Build rule:** the major app build starts after **at least the 500 highest-value texts** are mined. The shared core may be built now, modularly, with modules added as mining continues in parallel.
- **Mining level M1 done for the top 500 (T01–T10):**
  - book cards: 288 with outlines, 7,945 outline entries;
  - library concordance;
  - ritual locator (62 rituals, 19,785 source pages; 365 of the top 500 contain at least one ritual).
- **Mining level M2** (deep records) continues; see 08 for the ritual records.
- **Ritual Library** (doc 08):
  - 62-entry catalogue;
  - 16-field schema;
  - 10 full records: QC, LBRP, LIRP, Analysis of the Keyword, LBRH, LIRH, Rose Cross, Middle Pillar, the Bornless Ritual (verbatim 1904), Liber Resh.
- **Build B0, core:** `/home/claude/core/build_core.py` → `core.sqlite` (7 MB):
  - 309 entities, 272 links, 672 attributes;
  - 62 rituals and 19,785 ritual-source pages;
  - 76k mention links, 80 practices, 1,126 sources, 7,945 outline rows.

  `test_core.py`: **13/13 checks pass**. These include the Chaldean decan order, Vehuiah at 0° Leo, Agrippa's line sums and the Bornless text.

## 21 Nov (sixth block): building started; parallel mining
- **His decision:** start building now, modular; keep mining core texts per category in parallel, as fast and deep as possible.
- **Apps v0.1.0** (Arcana Magnum, Astra Operandi):
  - built in `/home/claude/magnum`; rebuild with `build_all.sh`;
  - engine tests 7/7, core checks 13/13 (see 09);
  - **not yet run on a device.**
- **Parallel M2 mining** with AI readers, per `archive/mining/MINING_PROTOCOL.md`; output in `archive/mining/records/agent/`.
  - Done: SOL-0074, SOL-0037.
  - Running/queued: see 09.
  - Keep about 3 readers at a time: 7 at once hit the 5-hour usage limit.

## Next operations, in order
0. **Mining M2 across the top 500**, ritual and correspondence sources first: RL-V1–V3, GD papers, Key of Solomon, Goetia 1904, Arbatel, Heptameron, Agrippa kameas.
   - In parallel: B0 continues with the astro-service port, test vectors from the Python almanac, and the user.db schema.
   - Major app build: after the 500-text mining threshold (definition of "mined" pending your confirmation).
   - OCR stays paused.
1. **Continue OCR.**
   - 9 books done: 7 good, at 90–95% mean confidence; 1,711 pages indexed.
   - 2 flagged to read as images: *Raphael's Ancient Manuscript* (handwritten) and *Papyrus of Ani* vol. 3 (plates).
   - **73 files remain (10,761 pages)**, relabelled O01–O12.
   - Run `python3 -I tools/ocr.py O01,O02` in roughly 10-minute foreground chunks, then `tools/index_ocr.py`.
2. **T01 mining.** 50 books; the list is in 01 §7 and in the manifest. Each book gets:
   - an extraction record;
   - correspondence rows (source, page, tradition, status);
   - search-index cross-checks.

   After the batch, set `processing_state = MINED` and update this doc.
3. **P01 chart reconciliation.** Settled 21 Nov:
   - **true Lilith**;
   - **tropical + Regiomontanus** by default, with Whole Sign, Placidus and Topocentric side by side;
   - **Golden Dawn sidereal (Regulus = 0° Leo)** as the sidereal layer.

   See `03_Astrology_Engine_Settings.md`.

   **Daily almanac built 21 Nov** for 23 Nov 2026 – 31 Dec 2027: a workbook plus 4 ICS calendars (see 04). The generator is in workspace `almanac/`. Open items:
   - comets and extra asteroids;
   - parans;
   - ranked elections;
   - draconic transits.
4. **P02 past-work mining.** The Shem term errors are already logged:
   - Moon at 23° Cancer is in Jupiter's term;
   - Mercury at 21° Aquarius is in Mars's term;
   - Mars at 28° Capricorn is in Mars's own term.

## Standing rules carried forward
- Birth data and chart contents stay out of Project docs.
- The two private text files stay unopened unless he asks.
- Rights handling. He confirmed on 21 Nov that all apps are for **private personal use only**: nothing will be sold, shared or published.
  - **His device, his files:** the apps may index, search and display the full text of his own copies locally. Scripts run on his phone or PC, so the text never passes through Claude's outputs.
  - **Extraction into the knowledge base:** complete structured data with source and page (correspondences, names, tables, attributions, ritual structure in Claude's own words).
  - **Claude's own outputs** (chat, Project docs, artifacts): summaries, structured data, page references, quotes under 15 words. No long passages from in-copyright books.
  - **Verified public-domain editions:** full use anywhere.
- Every claim carries an evidence label (§22.4).
- Correspondence ≠ identity.
- Never suggest that magick or a direct personal experience isn't real.
- Ask before big software builds.
- Never put his email into any external service or scheduled-task prompt.
