# OMNI-ARCHIVE Ω∞: Phases 0–3 Report
**Access audit · Master corpus inventory (D01) · Classification · Extraction infrastructure (start of D02)**
Run date: 21 Nov 2026 (UTC). Everything below came from code run on the uploaded files. Counts are reproducible from the scripts listed in §8.

> **Coverage statement (Directive 22 / 24).** All 1,126 book files have been **inventoried, hashed, classified and had their text extracted where a text layer exists**. **None of them has been deep-read or mined yet.** Mining (Phases 4–6) starts with batch T01. Nothing in this report claims knowledge drawn from inside a book.

---

## 1. Phase 0: capability and access audit

### 1.1 What I can reach
| Source | Access | Notes |
|---|---|---|
| 11 book zips (Books 1–10 + Final) | **Full** | Unpacked to the workspace by a Python extractor that uses the zip's central-directory names, repairs filenames (cp437 → UTF-8, `#U2019` → ’) and falls back to raw inflate for damaged entries |
| Personal Charts + Files zip (21 Nov) | **Full** | Includes 44 prompt and past-work files. 3 files held unopened by your rule (see §5) |
| Earlier AstrologyCharts and AstrologyCalendars zips (15 Nov) | **Full** | Mostly duplicates of the 21 Nov zip. Unique leftovers are kept |
| Other uploads (19 files) | **Full** | Directives, library inventories, phone app list, notes, Complete Magician's Tables, ChatGPT Soul-Purpose PDF |
| Project docs (12) + Upload Checklist sheet + derived MEGA index (41,327 works) | **Full** | Own work |
| Your wider library (MEGA, phone, Librera) | **Index only** | Known only through the inventories you uploaded. Those files were **not** uploaded, so they are not in this corpus |
| Google Drive connector | Available | Not needed for this corpus. Nothing is sent outward |

### 1.2 Tools verified in the workspace
- **PDF:** poppler (pdfinfo, pdftotext, pdftoppm), qpdf and pypdf.
- **OCR:** Tesseract 5.3.4, with 22 languages including **eng, heb, deu, fra, ita, ara**.
  - **No Greek (grc) or Latin (lat) model yet.** Both can be fetched from GitHub before the Greek and Latin OCR batches.
- **Other formats:**
  - python-docx;
  - an EPUB reader built on zip + OPF;
  - a MOBI unpacker (the `mobi` package, installed today).
- **Search and data:**
  - SQLite with **FTS5** full-text search (working);
  - rapidfuzz for fuzzy title matching;
  - pandas and openpyxl;
  - pyswisseph 2.10.03, used to check chart data.

### 1.3 Limits (stated plainly)
- **Hardware:**
  - 2 CPU cores and 7 GB RAM.
  - About 15 GB of disk left after unpacking: 4.9 GB of books, plus 0.5 GB of text and index.
- **Background jobs don't outlive a reply.** A job left running stops a few minutes after I reply. Long work (OCR) therefore runs in ≤10-minute foreground chunks, one or more per turn.
- **Reading is the real limit, not extraction.** The extracted text is about **40.5 million words**. Code can index, search, count and cross-reference all of it. A careful deep read by me can cover only a slice per session.
  - The plan in §7 therefore has three layers: machine extraction for everything, targeted deep reading for the priority tiers, and search-driven synthesis across the whole corpus.
- **The workspace has no general web access.** Outside verification goes through web search and fetch, and each such source will be labelled VERIFIED FROM EXTERNAL SOURCE.

---

## 2. Phase 1: master corpus inventory (D01)

**1,713 manifest rows.** Each row has:
- an ARCHIVE ID, source, path, type and size;
- a SHA-1 hash, page count and words (sampled estimate *and* actual extracted count);
- the text-layer state, open method, rights class, duplicate/edition grouping, priority, batch and processing state.

| Group | Files | Unique (by hash) | Size |
|---|---:|---:|---:|
| Book folders 1–10 + Final | 1,126 | 1,125 | 4.90 GB |
| Personal Charts + Files (21 Nov) | 308 | 231 | 0.42 GB |
| Earlier chart/calendar zips (15 Nov) | 246 | 245 | 0.24 GB |
| Other uploads | 19 | 18 | 0.17 GB |
| Project docs and artifacts | 14 | 14 | — |

**ID scheme:**
- `ARCHIVE-BOOK-<subject code>-NNNN` for books, for example ARCHIVE-BOOK-PLM-0040 = Agrippa, *Three Books*.
- `ARCHIVE-PER-<type>-NNNN` for personal files.
- `ARCHIVE-SYS-…` for directives and inventories.
- `ARCHIVE-PRJ-…` for project docs.

### 2.1 Book corpus at a glance
- **1,126 files:**
  - 1,095 PDF, 16 EPUB, 9 MHT, 2 MOBI;
  - 1 each of DOC, DOCX, HTML and TXT.
- **150,773 PDF pages.**
- **40.5 M words extracted.** The sampled estimate was 24.7 M; sampling front pages undercounts.

| Zip | Files | Pages | Scans needing OCR |
|---|---:|---:|---:|
| Books 1 | 435 | 17,699 | 13 |
| Books 2 | 48 | 12,189 | 1 |
| Books 3 | 135 | 16,414 | 8 |
| Books 4 | 62 | 13,421 | 7 |
| Books 5 | 62 | 16,361 | 3 |
| Books 6 | 64 | 13,647 | 6 |
| Books 7 | 77 | 16,827 | 6 |
| Books 8 | 75 | 12,983 | 12 |
| Books 9 | 68 | 11,624 | 12 |
| Books 10 | 12 | 4,546 | 4 |
| Books Final | 88 | 15,062 | 6 |

Books 1 is large because it holds two **order-paper sets**:
- **HOMSI/HOGDI grade materials**: 210 files, Neophyte through 5=6.
- **The Golden Dawn Correspondence Course**: 173 lessons.

Together they hold about 1.0 M words. They are grouped as series, not as 383 separate "books".

### 2.2 Readability (multi-method, per your rule)
| State | Files | Meaning |
|---|---:|---|
| Ready for text mining | **1,036** | Good or usable text layer, extracted in full with page breaks |
| Needs OCR first | **82** (12,609 pages) | 78 image-only scans, plus 4 with a text layer too weak to use (under 40 words/page) |
| Unreadable, skipped | **7** | All in HOMSI 5=6: S, S2, R, q, rosesheet, rretac19, rretac29 |
| Exact duplicate, skipped | 1 | Second copy of Devore, *Encyclopedia of Astrology* |

**Four damaged zip entries were recovered** by raw inflate and confirmed with poppler, qpdf and pypdf:
- khemetic.pdf;
- Frater Akenu, *Magickal Curriculum*;
- goetic.pdf;
- Damon Brand, *Wealth Magick*.

**The 7 skipped files** failed five methods: poppler, qpdf, pypdf, zlib/gzip/bz2/xz decompression, and a `%PDF` header scan.
- Their bytes look encrypted (entropy ≈ 8.0 bits/byte, no PDF header).
- The zip copies are intact (CRC passed), so **they were already encrypted or damaged before zipping**.
- A fresh download from the original source is the only fix.

### 2.3 Duplicates, editions and series
- **Exact duplicates.** Two kinds:
  - In the books: Devore, *Encyclopedia of Astrology*, twice.
  - Across uploads: *Complete Magician's Tables* was uploaded loose as well as in Books 6.
  - **248 personal files**, because the 15 Nov chart and calendar zips are mostly repeated inside the 21 Nov zip.
- **Series and volumes (228 files).** Examples:
  - the GD Correspondence Course;
  - the HOMSI grade papers;
  - *Greater Key of Solomon* I–III;
  - *360 Heads of the Earth Zone* 1–4;
  - Mead, *Thrice-Greatest Hermes* I–II;
  - Budge, *Papyrus of Ani* vols;
  - the LIRP angel variants.
- **True edition or format variants (5 files).**
  - *The Goetia of Dr Rudd* exists as both PDF and EPUB.
  - Peterson's full *Lesser Key* overlaps the separate *Ars Nova* and *Ars Almadel* files.
- **Checked and found to be different works.** The fuzzy matcher flagged 11 groups. On inspection, these turned out to be separate books, so they stay separate:
  - Stratton-Kent, *Headless One* and *Goetic Liturgy*;
  - Rankine, *Planetary* and *Elemental Magick*;
  - Townley, *Cube of Space*, and the order paper on the cube;
  - the numbered grade summaries and their order-paper counterparts.

### 2.4 Personal and project files (counts only)
Contents stay out of Project docs by your privacy rule. They live in the downloadable manifest only.
- **Chart and calendar data:** 262 unique files.
  - Chart reports (PDF), ICS transit calendars for 2026–2054, chart images and screenshots.
- **Your own past work, prompts and notes:** 59 unique files.
  - The OS prompts, the Shem file, the planetary tables, ritual and altar design docs, directives, inventories, the phone app list, and your answers and history overview.
- **Held, not opened:** 3. These are the two private text files and a PDF copy of one of them that was inside the 15 Nov zip.

---

## 3. Phase 2: classification

### 3.1 Method
- **Primary subject**, from the first signal that applies:
  1. **Your MEGA index category.** 867 books matched by title key: 660 exact and 207 fuzzy (≥92 and same author).
  2. **Order-paper folder rule** (383 files).
  3. **Subject-keyword lexicon** on title and author (127 files).
  4. **Keywords in the first pages** (32 files).
- **Labels (multi-label).** These hold every subject that the title, author or first pages point to. One book can carry several.
- **Unclassified (59).** These books have cryptic names and no matching signal. They get classified when their text is read, in batch order.
- *Label: TECHNICAL INFERENCE.* The categories inherit some quirks from the MEGA index. For example, the Greer/Warnock *Picatrix* sits under Golden Dawn rather than Planetary Magic. Labels still carry the right subject, and the primary category will be corrected during mining.

### 3.2 Books by primary subject
| Subject | Files | Pages | Words | Scans |
|---|---:|---:|---:|---:|
| Golden Dawn & Hermetic Qabalah (incl. 383 order papers) | 465 | 22,283 | 4.37 M* | 15 |
| Solomonic grimoires & evocation | 91 | 14,358 | 2.38 M* | 6 |
| Unclassified (to be read) | 59 | 12,428 | 1.37 M* | 15 |
| Thaumaturgy & wealth magic | 42 | 5,788 | 0.92 M* | 2 |
| Planetary & astrological magic | 41 | 9,247 | 1.37 M* | 1 |
| Tarot & divination (incl. geomancy) | 40 | 9,831 | 1.16 M* | 3 |
| Norse & runes | 33 | 3,867 | 0.66 M* | 3 |
| Enochian | 32 | 6,375 | 0.84 M* | 4 |
| Theurgy & angel magic | 28 | 5,738 | 0.67 M* | 1 |
| PGM, Greek & Egyptian | 28 | 6,493 | 1.06 M* | 1 |
| Meditation, breath & yoga | 27 | 7,390 | 1.01 M* | 3 |
| Dream & astral | 26 | 4,245 | 0.74 M* | 2 |
| Alchemy | 20 | 4,170 | 0.70 M* | 1 |
| Kabbalah, Hebrew & Latin | 19 | 4,710 | 0.87 M* | 1 |
| Traditional astrology | 18 | 5,625 | 1.00 M* | 2 |
| Reference & correspondences | 17 | 6,785 | 1.62 M* | 0 |
| Voice & sacred languages · Herbalism & materia | 15 · 15 | | | |
| Chaos/sigils 14 · Tantra/Taoist 13 · Wicca 12 · Tech/AI 11 · LHP 10 · Bardon 9 · Pantheons 7 · Abramelin/HGA 7 · Business/tie-dye 6 · Psychic 5 · History 4 · Diet 3 · Subconscious 3 · Hekate 2 · Memory arts 1 · Homestead 1 · Jung 1 · Unrelated 1 | | | | |

\*Sampled estimates. Actual per-book counts are in the manifest's `words_actual` column.

### 3.3 Rights classes (Directive 18.1)
*Label: TECHNICAL INFERENCE.* This is a first guess from filenames, years and authors, to be confirmed per book during mining.

| Class | Files | Handling |
|---|---:|---|
| Unknown, treated as reference-only | 628 | Summaries, structured data, page references, short quotes |
| Order papers (private study use) | 383 | Same as reference-only. Never republished |
| Modern / in copyright | 91 | Reference-only |
| Possibly public domain (old author; edition unknown) | 22 | Checked per edition. A modern translation is in copyright even if the original text is old |
| Likely public domain (pre-1929) | 2 | Full use allowed |

The default is deliberately cautious. Most books with old authors here are modern translations or editions. Two examples:
- Tyson's Agrippa;
- Greer and Warnock's Picatrix.

---

## 4. Phase 3: extraction infrastructure (started)
- **Full text extracted for all 1,036 mineable books plus the 2 MOBIs**: 1,040 text files, with page breaks kept so every later citation can carry a page number.
- **Page-level search index** (SQLite FTS5): **137,029 pages** across 1,040 books.
  - Smoke test (hits / books containing the term):

    | Search term | Hits | Books |
    |---|---:|---:|
    | "Agiel" | 132 | 65 |
    | "Bartzabel" | 100 | 46 |
    | "Taphthartharath" | 111 | 44 |
    | "lunar mansion" | 125 | 18 |

  - This is what lets cross-document synthesis (Phase 6) draw on the whole corpus instead of only what I've read.
- **OCR test.** One page took about 1 second.
  - At that rate, OCR for all 12,609 pages takes about 1.5–2 hours in total, run in 10-minute chunks.
  - **Finding:** at least one "scan" is a handwritten manuscript: *Raphael's Ancient Manuscript of Talismanic Magic*. Tesseract produces garbage on it.
  - Manuscripts like this will be flagged by OCR confidence and read page-by-page as images instead.
- **Provenance rule from here on:** every extracted fact carries archive ID + page + evidence label.

---

## 5. Privacy and integrity notes
- Birth data and chart contents are **not** in any Project doc. They stay in your downloadable manifest and in workspace files only.
- The two private text files (and the PDF copy of one) were **hashed and listed but not opened**.
- The order papers are treated as private study material and never quoted at length.
- **Known parsing errors still in the manifest.** A few title/author pairs are swapped. For example:
  - Rankine & d'Este, *Practical Planetary Magick*;
  - Stratton-Kent, *The Headless One* and *Goetic Liturgy*.

  A few cryptic order-paper names show a generic metadata title ("title page"). These get fixed during mining.

## 6. Phase checklist
| Phase | State |
|---|---|
| 0 Access audit | ✅ Done |
| 1 Master manifest | ✅ Done (1,713 rows) |
| 2 Classification, duplicates and editions | ✅ First pass done. Refined during mining |
| 3 Extraction infrastructure | 🔶 Text and index done. OCR queue (82 files) and image catalogue pending |
| 4–6 Mining, deep extraction, synthesis | ⏳ Next: batch T01 |
| 7–15 | ⏳ Not started |

## 7. How the rest runs
1. **OCR chunks** O01–O14, about 600 pages each, ordered by value.
   - Fetch the Greek and Latin models first.
   - Hand-read the manuscripts as images.
2. **Mining batches** T01–T21, 50 books each, highest value first. Each batch produces:
   - a per-book extraction record (scope, structure, key practices, correspondences, unique contributions, page references);
   - correspondence rows for the knowledge graph (source, page, tradition, status);
   - cross-reference hits found by searching the index.
3. **Personal batches:**
   - P01: chart data, reconciled into one verified dataset;
   - P02: your past work and prompts, mined for decisions and specs, with the AI-generated errors flagged (the Shem term errors are already logged).
4. **Batch checkpoints.** After each batch: the status/continuation doc is updated, and the manifest `processing_state` changes to MINED.

**Batch T01** holds the 50 highest-value books by your MEGA scores. It includes:
- **Evocation and ritual practice:** Bardon, *Practice of Magical Evocation* and *Initiation into Hermetics*; Regardie, *The Golden Dawn* (7th ed.); Denning & Phillips, *Mysteria Magica*; Griffin, *Ritual Magic Manual*.
- **Planetary and talismanic magic:** Dykes, *Astrological Magic*; Regardie and Farrell on talismans; Rankine, *Conjuring Planetary Intelligences*; Greer & Warnock, *Picatrix* (both volumes); Agrippa, *Three Books*; Greer, *Occult Philosophy Workbook*; Jackson, *Celestial Magic*; Miller, *Advanced Planetary Magic*.
- **Solomonic and grimoire studies:** Peterson's *Lesser Key*; Skinner & Rankine, *Goetia of Dr Rudd*; Sofer, *Solomonic Magic*; Stratton-Kent, *Geosophia II* and *Testament of Cyprian II*; Mastros, *Sorcery of Solomon*; Leitch, *Secrets of the Magickal Grimoires*, *Angelical Language* vol 1 and *Abramelin's Word Squares*.
- **Tarot, geomancy and divination:** Case, Greer, Waite and McCarthy on tarot; Greer on geomancy.
- **Theurgy, Qabalah and astrology:** Kupperman, *Living Theurgy*; Greer, *Paths of Wisdom*; Brennan, *Hellenistic Astrology*.
- **Practical magic and wealth:** Miller's *Elements of Spellcrafting*, *Consorting with Spirits* and *Financial Sorcery*; and others.
- **Reference:** Skinner, *Complete Magician's Tables*.

## 8. Reproducibility
Scripts live in the workspace `archive/tools/`:
- **Inventory and classification:**
  - extract.py: clean unzip with recovery;
  - manifest.py: per-file probes;
  - classify.py: subject, rights, editions, priority;
  - build_all.py: personal and project rows.
- **Text and outputs:**
  - extract_text.py: full text + FTS5;
  - batches.py;
  - build_xlsx.py.

The full manifest, including personal rows, is the downloadable workbook `OMNI-ARCHIVE_Master_Manifest.xlsx`. It is kept out of the Project because the personal rows are private. A book-only CSV export (`02_Book_Manifest.csv`) sits in the workspace.
