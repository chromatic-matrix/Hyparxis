# Audit register: Hyparxis 1.06, 21 December 2026

This is a read-only audit. No source file was changed and gradle was not run. The evidence comes from reading the code, querying `core/build-assets/core.sqlite` (built 2026-12-21 06:41), reading the 420 record files in `archive/mining/records/agent`, and looking at 22 screenshots in `ship/screens`. The scripts used are in `/tmp/audit_tools` (`states.py`, `records.py`, `consumers.py`, `surface2.py`, `kinds.py`, `features.py`).

**Severity:**
- **blocker**: breaks an owner ruling, or could crash or ship broken without anyone knowing.
- **major**: a visible fault or a large loss of value.
- **minor**: small and contained.
- **polish**: finish and wording.

**Effort:** S is under 1 hour, M is half a day, L is a day or more.

Defect numbers (D-nn) are also used in `proj/WHERE_EVERYTHING_IS_2026-12-21.md`.

---

## Summary counts

| Section | Items |
|---|---|
| 1 Unreachable or orphaned | 9 |
| 2 Mined content not surfaced | 9 defects, plus tables (30 books, 38 feature themes) |
| 3 Redundancy and duplication | 16 |
| 4 Likely bugs | 16, plus 2 notes with no defect (D-74, D-75) |
| 5 Consistency and polish | 15 |
| 6 Outdated | 5 |
| 7 Tests | 5 new (D-01 is listed again here) |
| **Total defects** | **75** (blocker 3, major 25, minor 33, polish 14) |

---

## 1. Unreachable or orphaned features

| ID | Finding | Evidence | Sev | Eff | Fix |
|---|---|---|---|---|---|
| D-25 | Seven Cosmos overlays are drawn when their switch is on, but nothing in the suite ever turns the switch on: Amulets, Concordance, My library, Scrying, Angel squares, Full texts, Heptameron circle. These are leftovers from the standalone Astra app. | `astra/MainActivity.kt:84,88,90-94,100` are the readers. `states.py` finds 0 openers for `AmuletState`, `ConcordState`, `LibState`, `ScryState`, `SquaresState`, `TextsState`, and `CircleState.open` | minor | S | Delete the seven `if (XState.open…)` branches and the state objects at `astra/MainActivity.kt:712-718`. The same screens are reachable in the Grimoire and Workshop. |
| D-26 | `Screen.Home` is declared but has no handler. If it ever gets pushed, the `else -> {}` branch draws an empty screen. | `arcana/MainActivity.kt:57` and `:270` | polish | S | Remove it. |
| D-06 | The command palette knows only one tool from 1.02 onward (Plate composer). Ars Sacra, Geometry lab, Sacred architecture, Angels and Kemet cannot be reached by typing. | `suite/Palette.kt:44-61` | major | S | Add five `PaletteItem` entries that set `WorkshopState.tool`. Better: build the entries from `WORKSHOP_TOOLS`, `PRACTICE_TOOLS` and `ARCHIVE_ROOMS` so new tools can never be missed. |
| D-60 | Candle and Phone check / fault reports can only be reached through the palette. No tile or menu leads to them. | `suite/SuiteActivity.kt:126-127` read the switches. The only openers are `Palette.kt:54-55` | minor | S | Add Candle to Workshop → PRACTICE, and Phone check to Archive → Settings (a "Phone check" row). |
| D-27 | The shipped app carries 25 old Magus wrapper activities (Scry, Amulet, Daniel … Recitation) and the Magus MainActivity. They duplicate suite screens, and the only way in is the old web pages. | `lib-magus/src/main/AndroidManifest.xml`; `magus/.../TextsActivity.kt:9-123`; Workshop tool "practice" at `suite/Workshop.kt:149-153` | minor | M | Move what the old pages still do (habits analytics, results ledger) into native screens. Then drop the "Original practice pages" tool and the wrapper activities from the lib-magus manifest. |
| D-24 | The Workshop tile "Original practice pages" says it is "kept until every feature is native". It opens a WebView observatory and a second activity, which looks and behaves differently from the rest of the app. | `suite/Workshop.kt:110,149-153` | minor | M | Same fix as D-27. Meanwhile move the tile to the bottom of Archive, labelled "Legacy". |
| D-56 | Settings opens from three places. The Grimoire copy hides the Notifications section, so the same screen looks different depending on how you arrived. | `arcana/MainActivity.kt:205` uses `SettingsScreen(false…)`; `SearchScreen.kt:52` and `astra/MainActivity.kt:81` use `true` | minor | S | Point all three entry points at Archive → Settings, with one switch. |
| D-61 | Workshop: the six tools from 1.03 to 1.06 are tiles 18 to 23 of 30. Each arched tile is about 400 px tall, so they sit about 12 screen-heights down. This is the main reason the owner sees little change. | `suite/Workshop.kt:89-111`; screenshot 02_workshop | major | S | Add a "New" row of compact chips at the top of the Workshop hall and of Today. Or split MAKING into "Sacred art" (plate, Ars Sacra, geometry, architecture) and "Instruments". |
| D-62 | Grimoire hall: about 50 tiles in one list item, so lazy loading cannot help it. The 1.02 Golden Serpent text is hidden three levels down inside Tarot. | `arcana/MainActivity.kt:312-323` | minor | M | Split into grouped `items()` and add a "New in this version" strip. |

---

## 2. Mined content not surfaced

### 2a. How each kind of record data reaches the app
These counts use the canonical copy per book (the `.v3` file when it is complete), giving 338 books. BAR-0007 is excluded by rule.

| Kind | Books | Items in records | Where it lands | Visible as |
|---|---|---|---|---|
| rituals | 277 | 10,066 | `ritual` 10,128 + `ritual_source` (build_core) | Structured rite pages (good) |
| names | 297 | 34,439 | `mined` 34,439 | Only as raw search "NOTE" hits |
| correspondences | 319 | 88,496 | `mined` 88,496 (some also reach placement_reading 2,685, angel_corr, as_edge) | Mostly raw search hits |
| objects | 230 | 9,213 | `mined` | Raw search hits |
| spells | 88 | 7,768 | `mined`; REF-0010 also in Formularium; part reaches daily_practice / psalm_use | Partly structured |
| practices | 235 | 3,222 | `mined` + daily_practice (12,702 rows, built from rituals, practices, spoken and spells) | Structured (good) |
| timing_rules | 287 | 4,547 | `mined`; placement_reading; abramelin | Mostly raw hits; not used for electing rites |
| computable_rules | 117 | 1,398 | book_table "Computable rules" | A table only; nothing computed from it |
| tables | 81 | 1,148 | book_table (1,488 parts, about 100 doubled, D-10) | Structured |
| safety | 312 | 2,265 | `mined` | Raw hits only; not attached to the rite page |
| disagreements | 205 | 2,453 | gen_placement_readings only; the Variants screen shows **4** | Effectively invisible (D-08) |
| source_texts | 37 | 189 | **no generator reads it** | Invisible |
| spoken | 36 | 989 | daily_practice, source_pair, build_core | Partly |
| articles | 53 | 1,271 | book_table | Table |
| ar_visuals | 30 | 669 | **none** | Invisible |
| squares | 12 | 145 | **none** (kameas come from a separate table) | Invisible |
| materia | 17 | 1,027 | **none** (the Herbal uses REF-0005 by its own route) | Invisible |
| app_features | 99 | 865 | **none** (ideas, not content) | n/a |
| open_questions | 333 | 2,447 | `mined` | Reader's internal notes leak into Search (D-48) |

Of 164 top-level record keys, 145 are read by no script. Together they hold 18,321 items (`consumers.py`). The largest are the Enochian dictionary angelic→English (2,849) and English→angelic (1,096), `quran_references` (787), `index_rows` (538), `text_corrections` (450), `bd_chapter_catalogue` (416), `passages` (356), `spirit_links` (356), `cross_references` (348), `inscriptions` (297) and `word_squares` (255).

Records with no trace at all in the app: 2. One is BAR-0007, which is correct by rule. The other is the witness file `ARCHIVE-WIT-67MOSES-1910`. 18 more records appear only as raw search notes.

### 2b. Defects
| ID | Finding | Evidence | Sev | Eff | Fix |
|---|---|---|---|---|---|
| D-07 | 152,397 mined items (88k correspondences, 34k names, 9k objects, 7.7k spells, 4.5k timing rules) are stored as JSON text blobs. They appear only as search hits titled with the section name ("correspondences") and a 200-character snippet that may contain JSON (screenshot 43). There is no per-book, per-entity or per-planet view. | `mined(archive_id, section, body)`; `CoreDb.kt:172`; 43_search_tables.png | major | L | Normalise `mined` into typed tables (`corr(subject, attribute, value, book, page)`, `name(name, kind, script, book, page)`). Show them as an "In your books" panel on every entity, planet, sign and spirit page, grouped by book and never merged, as the rules require. |
| D-08 | The owner's standing rule is "show disagreements side by side". The records hold 2,453 disagreements from 205 books, but "Both versions" / Variants shows 4. Only verified items in `verification/*_contradictions.json` are read. | `tools/gen_variants.py:5`; `core/build-assets/source_variants.json` has `variants: 4` | major | M | Generate variants from record `disagreements` as well, labelled "as recorded by the reader, not verified". Filter by book and topic, and link each to the entity or rite it concerns. |
| D-09 | Robson's three sets of 28 lunar mansions (Arabic, Hindu, Chinese, 84 rows) are silently dropped. The generator loops over a dict as if it were a list and inserts nothing. | `tools/gen_fixed_stars.py:138-139`; the record's `mansions` is a dict with `arabic`, `hindu` and `chinese` lists of 28 each; table `fixed_star_mansion` has 0 rows | major | S | Iterate `d['mansions'][k]` for each of the three sets, adding a `system` column. Show them in Lunar mansions as a third source. |
| D-63 | `source_texts` (189 public-domain verbatim passages in 37 books) is read by nothing. | `consumers.py` | major | S | Add them to `pd_text` (Library of texts) and to the rite page "Source text" fold. |
| D-64 | `ar_visuals` (669 overlay ideas from 30 books, the owner's "mine the books for more overlay visuals") is read by nothing. | `consumers.py` | minor | M | Export them to an `ar_catalogue` table and list them in AR studio → Lab → "From the books" as a backlog. |
| D-65 | `materia` (1,027 entries in 17 books) and `squares` (145 in 12 books, including Abramelin word squares HGA-0002 with 255 objects) are read by nothing. | `consumers.py` | minor | M | Add materia to the Herbal and Materia screens as "Other books". Add squares to Magic squares, by book. |
| D-66 | The Enochian dictionaries (ENO-0028: 2,849 + 1,096 entries; ENO-0002: 812) have no lexicon screen. | ENO-0028 is named nowhere in code; `consumers.py` | major | M | Add an Enochian lexicon under Grimoire → Languages: word, gematria, Calls it appears in, source. |
| D-67 | Most of `safety` (2,265 cautions) is not attached to the rite it belongs to. It is only searchable. | `mined` section `safety`; the rite page reads only `record.safety` for rites with a record | minor | M | Join by archive_id and page and show "Cautions from this book" on the rite page. |
| D-48 | The reader's internal `open_questions` (2,447) surface in Search as "NOTE" hits. | `CoreDb.kt:172` has no section filter | minor | S | Add `AND section NOT IN ('open_questions')` to the search query. |

### 2c. The 30 mined books with the most content not visible anywhere except raw search
"Items" counts all list items in the record. "Struct" counts rows in structured tables (rites, practices, readings, psalm uses, tables). Books that already have their own screen are excluded: Skinner (REF-0004), Liber 777, Cunningham, Illes Spirits and 5,000 Spells, Occult Sciences, Hanegraaff, Mesopotamia, The 144 and Abramelin.

| # | Book (id) | Items / struct | Should feed |
|---|---|---|---|
| 1 | Complete Enochian Dictionary (ENO-0028) | 5,054 / 46 | New Enochian lexicon (D-66) |
| 2 | Shem angels and Goetia demons (SOL-0078) | 2,641 / 22 | Goetia spirit page; Angels; Shem of the day |
| 3 | Ars Theurgia Goetia, Nottingham (SOL-0022) | 2,392 / 53 | Spirit directory "Theurgia" section; Goetia concordance |
| 4 | Lucidarium (UPLD-2026D-02) | 2,325 / 15 | Spirit/names directory; Words of power |
| 5 | Goetia illustrated with pathworkings (SOL-0027) | 2,110 / 93 | Goetia spirit page "Pathworking" fold |
| 6 | Mudih al-Tariq (UPLD-2026D-08) | 1,617 / 102 | Daily practice course; Sufi stages |
| 7 | Stellas Daemonum (AST-0016) | 1,486 / 142 | Ars Sacra Decans; fixed-star daemons |
| 8 | Golden Dawn Journal I: Divination (GDQ-0418) | 1,278 / 31 | Tarot and Geomancy card pages |
| 9 | Witch's Master Grimoire (SOL-0089) | 1,202 / 113 | Formularium; Herbal recipes |
| 10 | Planetary Magick (PLM-0004) | 1,206 / 116 | Septem Regna; planet pages |
| 11 | New Dictionary of Astrology (AST-0015) | 1,175 / 61 | Astrology lexicon |
| 12 | Complete Lemegeton (SOL-0064) | 1,166 / 9 | Goetia concordance; Theurgia, Pauline and Almadel spirits |
| 13 | Art and Practice of Geomancy, Greer (DIV-0035) | 1,106 / 11 | Geomancy figure pages |
| 14 | Hygromanteia (SOL-0076) | 1,100 / 46 | Hours tab: hour angels and demons |
| 15 | Guide to Natural Health (AST-0002) | 1,094 / 51 | Herbal by planet; body correspondences |
| 16 | Goetia Pathworking (SOL-0026) | 1,088 / 14 | Goetia spirit page |
| 17 | Abramelin's Word Squares (HGA-0002) | 1,059 / 2 | Magic squares → Abramelin (D-65) |
| 18 | Athena's Advanced Enochian (ENO-0004) | 1,050 / 75 | Enochian lexicon; Calls |
| 19 | Enochian Magic, Practical Manual (ENO-0011) | 986 / 95 | Enochian Calls and tablets screen |
| 20 | Book of Runic Astrology (AST-0007) | 903 / 35 | Runes; Extended chart |
| 21 | Learning Tarot Essentials (DIV-0014) | 847 / 17 | Tarot card pages |
| 22 | Angelical Language II (ENO-0002) | 826 / 3 | Enochian lexicon |
| 23 | Goetia of Dr Rudd (SOL-0065) | 826 / 20 | Goetia and Shem pairs |
| 24 | Book of Thoth (UPLD-2026E-01) | 816 / 31 | Tarot card pages ("Crowley" fold) |
| 25 | Futhark (NOR-0008) | 788 / 30 | Runes |
| 26 | Secrets of Magical Seals (SOL-0055) | 628 / 22 | Seal gallery; Amulets |
| 27 | De Quindecim Stellis (PLM-0017) | 624 / 7 | Behenian stars |
| 28 | Pictorial Key to the Tarot (DIV-0037) | 579 / 5 | Tarot card pages ("Waite" fold) |
| 29 | Goetic Words of Power (SOL-0031) | 517 / 8 | Words of power; Goetia |
| 30 | Identifying Planetary Triggers (PLM-0003) | 483 / 8 | Forecast and Transits |

These came close but did not make the list: John Dee's Five Books (ENO-0022), Enochian Vision Magick (ENO-0016), Northern Magic (NOR-0017), Inventorie of Demons (SOL-0009) and Raziel's Paths (SOL-0052).

### 2d. App ideas mined from the books (`app_features`)
There are 865 ideas from 99 books. I grouped them by keyword (`features.py`). The grouping is approximate, because one idea can fall into several themes and 58 fit none. The 38 themes are listed by how many books propose them, which is the best measure of how often they recur. All the themes found are listed, so there are fewer than 40.

| Books | Theme | In the app? |
|---|---|---|
| 69 | Journal / magical diary / result tracker | Built (practice journal, divination journal, ledger) |
| 59 | Prayer / hymn / invocation library | Built (Florilegium, Recitation, Psalms, Orphic) |
| 58 | Herb / incense / oil / materia finder | Partial (Herbal is Cunningham only; materia not read, D-65) |
| 58 | Flashcards / quiz / study | Built (Study) |
| 56 | Correspondence lookup / cross-reference | Partial (tables yes; mined correspondences only as raw hits, D-07) |
| 52 | Image / figure gallery | Built (Figure Atlas) |
| 50 | Angel / spirit / deity directory | Built, but scattered across 6 screens (D-29) |
| 48 | Mantra / chant counter | Built (Counter, Recitation) |
| 48 | Circle / temple layout / AR overlay | Built (AR studio, Circle of art) |
| 47 | Safety / caution / aftercare | Partial (Aftercare; cautions not joined to rites, D-67) |
| 44 | Ritual player / guided rite | Built |
| 42 | Recipe / formula builder (incense, oils, inks) | Absent |
| 42 | Audio / tones / music | Built (Audio studio) |
| 41 | Comparison / disagreement viewer | Partial (only 4 variants, D-08) |
| 37 | Numerology / number tools | Partial (gematria) |
| 33 | Transits / progressions / returns | Built |
| 31 | Fixed stars / Behenian | Built |
| 30 | Body practice / posture / mudra / qigong | Built (Daily practice) |
| 29 | Talisman / seal / sigil builder | Built, as 6 overlapping makers (D-20) |
| 29 | Divine names / gematria / letter tools | Built (Languages) |
| 29 | Divination tool | Built |
| 28 | Spell finder by purpose | Built (Formularium) |
| 27 | Dream / omen interpretation | Partial (Dream journal; Daniel) |
| 27 | Elemental / tattva tools | Partial |
| 26 | Moon phase / void tracker | Built |
| 25 | Calendar / feast days / festivals | Partial (Kemet, Hekate, wheel of the year; no saints or liturgical calendar) |
| 24 | Course / curriculum / progress gates | Partial (courses per book; no gated grades) |
| 24 | Glossary / dictionary / pronunciation | Partial (no pronunciation audio; no Enochian lexicon) |
| 23 | Breath / pranayama pacer | Partial (breath items; no visual pacer) |
| 22 | Enochian tools (tablets, Calls, Aethyrs) | Partial (Calls as rites; no tablet explorer) |
| 21 | Planetary hour timer and alerts | Built |
| 21 | Pathworking / guided visualisation | Partial (AR Vision tab) |
| 16 | Electional calculator | Built |
| 15 | Affirmation / autosuggestion composer | Partial (no composer; phase 6 not built) |
| 12 | Natal placements reading | Built |
| 10 | Decans / faces | Built (Ars Sacra decans) |
| 7 | Tree of Life explorer | Built |
| 3 | Lunar mansion operations | Built |

The largest gaps by demand are: the recipe / formula builder (42 books), a joined correspondence view (D-07), the disagreement viewer (D-08), a breath pacer, an affirmation composer, and an Enochian tablet explorer.

---

## 3. Redundancy and duplication

| ID | Finding | Evidence | Sev | Eff | Fix |
|---|---|---|---|---|---|
| D-20 | Talisman and seal makers overlap. "Talisman designer" (Workshop) and "Talisman election" (Grimoire, Cosmos) are **the same `TalismanScreen`** under two names. Separate sigil and seal makers also exist: Magic squares (kamea sigils), Statement sigil, Intent studio sigils, the Plate composer's seal tracer, Talismans for your chart, Amulets. | `Workshop.kt:73,129`; `arcana/MainActivity.kt:250`; `astra/MainActivity.kt:93,519` | major | M | Make one "Talisman and seal studio" with tabs: Square and sigil · Statement sigil · Election · For your chart · Plate. Old tiles open the matching tab. |
| D-21 | There are three psalm tools on two data sets. The Psalter (Grimoire, `PsalmUses.kt`, reading `swart_psalm_uses.json` and `baalshem_psalm_uses.json`) duplicates Psalms (the `psalm_use` table, which already holds Swart and Baal-Shem). The roadmap says Psalms "replaces the old Arcana psalm finder", but the Psalter tile remains. Psalm verses also appear in The 144 and the Plate composer. | `arcana/MainActivity.kt:251` `PsalterScreen(back){ PsalmUses(n) }`; `core/build-assets/swart_psalm_uses.json` (360 KB) | major | M | Keep the Psalter only as the full text reader, and have its "uses" fold call the Psalms screen. Drop the two JSON files. |
| D-23 | There are two Orphic hymn screens with conflicting edition labels. "Orphic hymns · Taylor 1792" (the `hymn` table, via Dunn) and "Orphic hymns: two translations · Taylor 1824" (`paired_text`). | `arcana/MainActivity.kt:317,323`; strings "Taylor 1792" vs "Taylor 1824" | major | M | Make one Orphic screen. The hymn page shows Taylor (state which edition the text is from), Mastros and Dunn's uses together. Hymn of the day links to it. |
| D-22 | Rituals appear as a tab in both Grimoire and Cosmos, with the same `RitualList`. | `arcana/MainActivity.kt:285`; `astra/MainActivity.kt:121` | minor | S | Replace the Cosmos tab with "Rites for this hour" (the timing score), which is distinct. |
| D-28 | There are three ornament systems and about 14 look settings that overlap: `Ornaments.kt` ("Decoration" chips), `OrnamentKit.kt` (Decorative touches + Density), `Illumination.kt` (Illuminated pages, Background, Reduce). On top of those sit Theme pack, Theme (planet), Palette, Universe, Effects, Card material, Title face, Typeface and Night colours. The owner cannot tell which control does what. | `SettingsScreen.kt:171-251` | major | M | Replace with one "Look" screen: Theme pack (with a live preview) → Ornament level (one slider: Plain / Classic / Rich / Maximal, which drives decoration, illumination and background) → Advanced (fold). Remove the old `Ornaments.kt` "Decoration" chips or make them presets of the kit. |
| D-29 | Angels and spirits are spread across six screens that do not link to each other: Angels (Webster, 672), Encyclopedia of Spirits (Illes, 1,360), Angel squares (Shadrach), Solomon's spirits, the Shem/The 144 pairs, and Goetia with its concordance. | `Workshop.kt:78`; `arcana/MainActivity.kt:323` | major | M | Add a shared "same name elsewhere" panel on each page (using the concordance table), and one "Spirits and angels" hub. |
| D-68 | Decans and mansions each have several sources with no cross-link. Decans: `decan_face` (180), `as_decan` (180), the Today DecanDial, the DEC kind. Mansions: `mansion` (546), `mansions_buni.json`, the dropped Robson sets (D-09). | core.sqlite tables | minor | M | Show one decan page and one mansion page with all sources side by side. |
| D-10 | About 100 book tables are stored twice. `build_core.py` reads every `*.json`, including `.v3` and `.part` files, for tables, while its rite loader picks one canonical file. | `tools/build_core.py:402` vs `:137-139`; query found 98 (book, title) groups duplicated | minor | S | Reuse the canonical-file selection at `:137` for the table loop. |
| D-57 | The same psalm data is held twice (JSON files and the table). | see D-21 | minor | S | Covered by D-21. |
| D-58 | `behenian.json` is copied to three places by the build. | `build_three.sh:89` | polish | S | Write it once into build-assets. |
| D-46 | `tools/build_core.py` is a byte-for-byte copy of `/home/claude/core/build_core.py`. The build runs the outside copy, and only with `--rebuild-core`. CLAUDE.md names a third path (`core/build_core.py`) that does not exist. | `cmp` shows SAME; `build_three.sh:20-22` | minor | S | Keep one copy inside the repo, call it from `build_three.sh`, and fix CLAUDE.md. |
| D-47 | `gen_sacred_architecture.py` and `gen_concordance.py` are not run by the build ("run by hand"). The Sacred architecture pages will go stale silently. | `tools/gen_sacred_architecture.py:6`; diff of `tools/gen_*` vs `build_three.sh` | minor | S | Wire both into `build_three.sh`, guarded by `[ -d … ]` as for Ars Sacra. |
| D-69 | Old app modules still build. arcana (32 MB of assets), astra and magus (81 MB) remain full application modules with their own version codes (arcana 1.33, magus 1.75). The suite uses them through lib-* source links. | `arcana/build.gradle.kts:5`, `magus/build.gradle.kts:5` | minor | L | Turn :arcana, :astra and :magus into plain source folders used only by lib-*, or merge them into lib-*. Keep the tests. This halves build time. |
| D-70 | Assets that nothing references: `ninedoors.json` (36 KB), `ls_export.html`, `tts_shim.js`, `licenses/`. These are small. The large assets (figures 47 MB, commons 17 MB, owner_images 14 MB, ar 14 MB, meaning 13 MB, core.sqlite.gzdb 29 MB) are all referenced. | grep over `*.kt`, `*.html`, `*.js` | polish | S | Check `licenses/` is linked from Settings (the font licence text says "licences in assets/licenses"). Remove ninedoors.json if magus no longer loads it. |
| D-45 | Stale documents. `STATE_OF_THE_APP_2026-12-16.md` stops at 1.01, although CLAUDE.md requires it to be kept current. CLAUDE.md lists compileSdk 34, modules ":core :ui :astra :arcana :magus" (missing :suite and :lib-*) and a wrong build_core path. The What's-new notes stop at 1.00 (D-05). | file headings; `Recents.kt:114` | major | S | Update all three at the end of every round. Add a test asserting that a What's-new note exists for `versionName`. |
| D-71 | Spellings are mixed. "Colour" and "colour" appear in 288 user strings and "COLOR" in 58 (mostly constants). "licence" and "license" are both used: "license to depart" in the Florilegium keywords, "licence to depart" elsewhere. | grep | polish | S | Use British spelling in user strings and keep both only as search keywords. |

---

## 4. Likely bugs (from reading the code)

| ID | Finding | Evidence | Sev | Eff | Fix |
|---|---|---|---|---|---|
| D-01 | No screen from 1.03 to 1.06 has ever been rendered in a test. Suite tests were not run for 1.04, 1.05 or 1.06. A crash on opening Ars Sacra, the Plate composer, the Geometry lab, Sacred architecture, Angels or Kemet would go unnoticed until the phone. | ROADMAP 1.04 "SUITE TESTS WERE NOT RUN"; 1.05/1.06 "full tests NOT run"; no test names these screens (grep) | **blocker** | M | Add one shot step per tool to `NewScreensShotTest` (open, wait, shot, Back), and run the suite module once before the next release. |
| D-02 | The "Show flagged workings" ruling is broken on Today. "Best rites now" ranks every rite except `historical` ones. The `ritual` table has no flagged column. Rites such as "THEREBROMON: vengeance sigil on an exploiter's property" and "Medea Rite 1: … binding a lover's heart" can be recommended. | `suite/TodayScreen.kt:163-169`; `ritual` columns `id,name,family,layer,timing,text_status,record` | **blocker** | M | Carry `flagged` and `flag_reason` into `ritual` (reuse the gen_daily_practice harm rules plus the record's flags). Exclude flagged rites from Best rites, Today's practice and Programme. In Rituals lists, put them behind the same switch with the warning. |
| D-03 | The Formularium (Illes, 4,706 spells), the Rituals list and Search show harmful or compelling workings with no switch and no warning. 184 mined spells mention curse, revenge or enemy. | `ui/Spellbook.kt:63`; `ui/RitualBrowser.kt`; `CoreDb.kt:163-190`; query on `mined` | major | M | Use the same flag helper as D-02. Formularium and Rituals get the switch. Search shows a "flagged" badge and the warning before opening. |
| D-19 | 36 evocation or conjuration rites have no licence to depart anywhere in their data. The completeness meter marks it "missing", but the player does not add one. | query on `ritual` (name or family contains evocation/conjur, record lacks licen/depart/dismiss); `RitualCompleteness.kt:35` | major | S | When a rite is an evocation and has no licence, the player appends a clearly labelled "Licence to depart (the app's standard closing, not in this source)" step, using the owner's "no harm" binding wording already in `The144.kt:55`. |
| D-11 | On the light theme, Illuminated parchment, fixed dark colours are left behind. The Workshop and Archive heroes paint `Lapis→Night` behind `Ink` titles. Ink is dark on parchment, so the text is dark on dark. Today's header draws "Hour of X" in `Color.White` over a gradient that ends in parchment. The bottom bar starts from fixed `Obsidian`. The Praesidium, Formularium, Spirits and Armillary heroes use fixed dark gradients. There are 510 `Color(0xFF…)` literals and 90 `Color.White` uses in the UI modules. | `suite/Workshop.kt:65`; `suite/TodayScreen.kt:273`; `suite/SuiteActivity.kt:168`; `ui/Praesidium.kt:54`; `ui/Spellbook.kt:87`; `ui/SpiritFinder.kt:86`; `ui/Armillary.kt:74` | major | M | Make Lapis and Obsidian theme-derived (`ThemeState.pack`). Change `Color.White` text to `Ink` or `onAccent`. Add a parchment pass to the shot test (Today, Workshop, Archive, one TopBar screen). |
| D-12 | Choosing any theme pack resets the Background field to that pack's choice (or "stars"), wiping the owner's own choice. The card text says "Every one of them can still be changed below afterwards", but does not warn that it resets. | `ui/SettingsScreen.kt:290` | minor | S | Only set the field if the owner has never chosen one (store a "chosen" flag, as `ReaderArt.illuminatedChoice` does). Otherwise keep it. |
| D-13 | Database and asset reads run on the main thread during composition. About 165 `remember { core.… / assets.open … }` calls. The most-used one is the rite page: five queries in composition (`core.ritual`, `ritualVersions`, `ritualParents`, sibling versions, `ritualSources`). Others: Sacred architecture parses its JSON in composition; the PdLibrary search runs `core.search(q)` on every keystroke. | `ui/Ui.kt:177-184`; `suite/SacredArchitecture.kt:129`; `ui/PdLibrary.kt:74`; `ui/Concordance.kt:49` | major | M | Move them into `produceState { withContext(IO) … }` with a loading state, starting with the rite page, PdLibrary search and Concordance search (debounced). |
| D-14 | `MagnumTheme` is nested: suite → Cosmos and suite → Grimoire. Each level draws its own `CosmicBackdrop` (nebula and stars), so Cosmos and Grimoire draw the animated backdrop twice. That costs battery and heat, which the owner asked to watch. | `suite/SuiteActivity.kt:105`; `astra/MainActivity.kt:76`; `arcana/MainActivity.kt:185`; `ui/Ui.kt:99-101` | major | S | Add a `LocalBackdropDrawn` flag. Inner `MagnumTheme` calls set the accent only and skip the backdrop. |
| D-15 | The Geometry lab loses your place. The chosen construction, step and parameters use `remember`. Leaving the Workshop and returning, or the process being killed, sends you back to the list. The list has no kept scroll. This repeats the owner's 20 Dec complaint ("no save state"). | `suite/GeometryLab.kt:125,155-160` | minor | S | Use `rememberSaveable` for `sel`, `cur` and `values` (as a string map), and `rememberKeptListState()` on the list. (Rotation is not the cause: `SuiteActivity` handles orientation itself, manifest line 15.) |
| D-16 | Sacred architecture has the same problem: the topic uses `remember`, the list has no kept scroll, and the JSON is parsed on the main thread. Ars Sacra keeps its tab but reloads its lists each time. | `suite/SacredArchitecture.kt:129-130`; `suite/ArsSacra.kt:87-88,210,246,284` | minor | S | Same pattern as D-15. |
| D-17 | Daily-practice ids are made from the steps text. Any correction to a step text orphans favourites, logs and course marks. This was owed since 1.01 and is still open. | `tools/gen_daily_practice.py:651-652` | major | S | Build the id from `aid + section + item index or name`. Add a one-time id-migration map (old id → new id) in the generator, read by `DailyPracticeStore`. |
| D-18 | Records mined after the last `--rebuild-core` never reach the `ritual`, `entity` and `mined` tables, because ordinary builds do not run build_core. (It was rebuilt 21 Dec 06:41, so this is fine today, but nothing enforces it.) | `build_three.sh:20-22` | minor | S | Have `build_three.sh` rebuild core whenever any record file is newer than `core.sqlite`. |
| D-50 | The rite page returns a blank screen with no message when the id is unknown, for example from an old favourite or a kept stack after a rebuild. | `ui/Ui.kt:177` `?: return` | minor | S | Show "This rite is no longer in the library (it may have been merged)" with Back and a search for its name. |
| D-51 | `WhatsNewSheet` writes to the store inside composition. | `ui/QualityOfLife.kt:206` | polish | S | Move the write into a `LaunchedEffect`. |
| D-72 | Global search runs `LIKE '%term%'` over 152k JSON rows and 10k rites, with no full-text index. It will be slow on the phone as the archive grows. | `CoreDb.kt:163-190` | minor | M | Build an FTS5 table at build time (`mined_fts`, `ritual_fts`). |
| D-73 | Some lists render every item at once instead of lazily. The Grimoire hall is one `item {}` of about 50 tiles; the Geometry lab draws its rows with `forEach` inside a Section; Ars Sacra Symbols groups use `forEach` inside items. No unbounded list over a database table was found. | `arcana/MainActivity.kt:312`; `GeometryLab.kt:140-143`; `ArsSacra.kt:156-175` | polish | S | Use `items()`. |
| D-74 | Source and script labels: Hebrew, Theban, Enochian and Greek are shown with sources in the screens I checked (Septem Regna, Psalms, Orphic, Goetia). I did not check every new screen (Ars Sacra triads, Kemet Egyptian, Angels) for a source line on scripts. | screenshots 10, n_psalm_91, n_orphic_8 | — | — | Not fully checked. |
| D-75 | Force-unwraps and crash-prone casts are low. SettingsScreen has 4 `!!`; the new screens have none. `TodayScreen` uses `openOutputStream(uri)!!` inside `runCatching`, which is safe. | grep | — | — | No action. |

---

## 5. Consistency and professional polish

| ID | Finding | Evidence | Sev | Eff | Fix |
|---|---|---|---|---|---|
| D-05 | The What's-new box has notes only up to 1.00, and the How-to guide mentions none of the 1.02 to 1.06 tools. The owner was never told about Ars Sacra, the Plate composer, Geometry, Architecture, Angels, Kemet or the themes. | `core/Recents.kt:90-114`; `ui/Guide.kt` (0 matches for each) | **blocker** (it hides the work) | S | Add notes for 1.01 to 1.06, each with a "Show me" button that opens the tool. Add guide entries. Add the test from D-45. |
| D-04 | Search does not cover the newer tables: daily_practice (12,702), psalm_use (1,993), angel (672), kemet_*, as_motif (2,149), fixed_star, placement_reading, paired_text. Searching "Raphael" or "Thoth" misses Angels and Kemet. | `CoreDb.kt:163-190` touches only `attr`, `entity`, `mined`, `pd_text`, `ritual`; plus glossary, book rows, meaning and figures in `SearchScreen.kt:80-86` | major | M | Add one search provider per table, each with its own result heading and a tap target that opens the tool at that item. |
| D-32 | Search results look raw. Note hits are titled with the section name ("correspondences"), the snippet can end in JSON (`…Moon.",`), table hits are titled "7" or "14", and the book is not named. | screenshot 43_search_tables | major | S | Title = the subject (first value). Subtitle = book short title and page. Strip JSON punctuation. Name table hits by the table title. |
| D-30 | Mesopotamia's source line reads "…(1992), p. pages on each row". Because `maxLines = 2`, the rights text is cut off and the badge touches the screen edge. | `ui/Mesopotamia.kt:132`; `ui/BookTables.kt:86`; screenshot 06 | minor | S | Pass `""` for the page and add "pages on each row" to the rights. Remove `maxLines` or allow 3. Add horizontal padding. |
| D-31 | Tile titles break mid-word and descriptions are cut off: "TREASURE-HOUS / E", "Symbols, beasts, protectors: Black", "Real planet positions, turn and", "LUCK AND GAMES OF". | screenshot 24_book_of_correspondences | minor | S | Let titles shrink to fit or wrap on word boundaries (`softWrap` plus a smaller size on overflow). Allow 3 description lines or shorten the copy. |
| D-33 | Developer text is shown to the owner: "(proj/ARS_SACRA_DATA_FORENSICS_2026-12-21.md, section 3)", "records in data/geometry_constructions.json", "TXT LINES 2754-2772; 2798-2822 …". | `suite/GeometryLab.kt:137,142`; screenshot n_orphic_8 | minor | S | Replace with plain words ("rated by the lab's own check"). Show internal line ranges only under a "Source detail" fold, and keep the pdf page in front. |
| D-36 | The Orphic planet line reads "Sun (by the deity's name in the title; deity named the Sun (mapping by name, not stated by Taylor))". The same idea is said twice, with nested brackets. The hymn subtitle is "The sun" in lower case. | screenshot n_orphic_8 | polish | S | "Sun: matched by the deity's name; Taylor does not say." Use title case for subtitles. |
| D-37 | Every Daily practice item repeats "The book names no day, Moon or hour for it; it comes up in turn (no item is in the sets of two days running)". | screenshot n_daily_morning | polish | S | Show it once above the set. Per item, say only when a time is given. |
| D-34 | Clock formats are mixed. 44 formatters use "h:mm a" and 11 use "HH:mm". Hekate shows "20:25" and Candle "Mon 05:04", while Today shows "12:25 AM". | grep `ofPattern`; screenshots g_hekate, n_candle | polish | S | One `Fmt.time()` that follows the phone's 24-hour setting. |
| D-35 | The planetary hour is named three ways: "Hour of Moon" (Today), "Moon hour" (Cosmos), "Hour of the Moon" (elsewhere). | screenshots 01, 08 | polish | S | Use "Hour of the Moon" / "Hour of Saturn" everywhere. |
| D-38 | Bright star dots in the backdrop sit behind body text and read as stray punctuation ("Do·uay", "pdf p. 182·"), especially in Psalms, Hekate and Daily practice. | screenshots n_psalm_91, g_psalter, n_daily_* | minor | S | Dim and blur stars under text blocks (a scrim behind `BookFont` text), or default the backdrop to Lattice under reading screens. |
| D-39 | Screen headers are inconsistent. Candle and Phone check use a plain title with a "Close" text button instead of `TopBar` with a back arrow and ornament. Hekate's "TONIGHT" card draws its inner frame only to the content width, so the corner pieces sit mid-card. The Goetia seal sits on a white square with a cream disc peeking out behind it. | screenshots n_candle_pillar, n_desk, g_hekate, g_spirit1 | polish | S | Use `TopBar` everywhere. Use `fillMaxWidth` on the inner frame. Clip the seal plate to the disc. |
| D-52 | Screens with no empty, loading or error state: Ars Sacra lists show nothing while loading (`loaded` flag, but no message on failure); the Geometry lab shows nothing if `build()` fails (`runCatching … getOrNull`); the rite page is blank (D-50). Sacred architecture does have an error message. | `ArsSacra.kt:87-88`; `GeometryLab.kt:151` | minor | S | Add OuroborosLoader, "Nothing found" and a "Could not draw this figure: reason" line. |
| D-40 | Accessibility. None of the 67 Canvas instruments has a semantics description (the dial, dragons, plates, geometry). There are 199 `clickable` modifiers without a role. 57 text runs are at 10–11 sp. Contrast is audited per theme pack (good), but fixed colours escape it (D-11). The bottom bar has roles and descriptions (good). | grep counts | minor | M | Add `semantics { contentDescription = … }` to instrument canvases (state "Hour of Mars, 40% through"). Add `role = Role.Button` to clickables. Use a 12 sp minimum. |
| D-76 | Number of controls: 17 theme packs, of which "Illuminated Grimoire" and "Illuminated parchment" sound alike; the pack "Temple of Kemet" and the Kemet tool share a name. | `core/ThemePacks.kt`; `ui/SacredThemes.kt` | polish | S | Rename the parchment pack "Parchment (light)". Group the packs under Dark / Light / Sacred art. |

---

## 6. Outdated

The owner wants the newest stable versions of everything (QUIZ 15 Dec). The device runs API 37 (per the caller). I did not look up current release numbers online. The versions below date from late 2024 and should each be checked against the official release notes before upgrading.

| ID | Finding | Evidence | Sev | Eff | Fix |
|---|---|---|---|---|---|
| D-42 | The SDK levels are behind. Every module uses `compileSdk = 34` except suite (35). `targetSdk = 34`. buildTools are 34.0.0. AGP is 8.7.3, Kotlin 2.0.21, the Compose BOM 2024.10.01, activity-compose 1.9.3, core-ktx 1.13.1 and Robolectric 4.13. | `build.gradle.kts:2-5`; `suite/build.gradle.kts:6-7`; `ui/build.gradle.kts:3,12,16`; `lib-*/build.gradle.kts` | major | L | Make the upgrade its own round: AGP, Gradle and Kotlin first; then the Compose BOM; then compileSdk and targetSdk to the device level, handling the behaviour changes for that level (edge-to-edge, foreground service types, exact alarms, predictive back). Run the full tests. Phone check on the S24. |
| D-44 | `-Xskip-metadata-version-check` is set in suite because ML Kit GenAI is built with a newer Kotlin. This hides a real version mismatch that can fail at runtime. | `suite/build.gradle.kts:17` | major | S | Remove it once Kotlin is upgraded (D-42). |
| D-43 | Deprecated APIs the compiler will warn about on a newer BOM: 19 `Divider(` (use HorizontalDivider), 19 enum `.values()` (use `entries`, for example `SettingsScreen.kt:208`), 7 `ScrollableTabRow` and 11 `TabRow` (Primary/Secondary variants), 4 `LocalClipboardManager`, 1 `onBackPressed`, 1 `Handler()`, and 16 raw `Thread { }` calls (use coroutines). | grep counts | minor | M | Fix them during the D-42 round. |
| D-77 | The standalone app modules still declare their own `targetSdk 34` and version names (arcana 1.33.0, magus 1.75.0) that no longer ship. | `arcana/build.gradle.kts:5`, `magus/build.gradle.kts:5` | polish | S | See D-69. |
| D-78 | `buildToolsVersion = "34.0.0"` is pinned in every module. | all `build.gradle.kts` | polish | S | Remove the pin and let AGP choose. |

---

## 7. Tests

| ID | Finding | Evidence | Sev | Eff | Fix |
|---|---|---|---|---|---|
| D-01 | (See section 4.) No smoke or shot test for Ars Sacra, Plate composer (logic tests only: PlateGeometry, PlateMicrography, PlateSeal, PlateTiles), Geometry lab (logic test only), Sacred architecture, Angels or Kemet (core tests AngelsTest and KemetTest only), Continue card, Golden Serpent card text, the four sacred themes rendered, Illuminated pages, Favourites. | `suite/src/test` list; grep | blocker | M | See D-01. |
| D-41 | Shot steps that silently do not navigate, so each saves an identical picture: 43_search_tables = 44_search_glossary (203,991 bytes each); 35 = 36 (praesidium); 11_circle = 12_circle_b; n_lore_top = n_lore_scrolled. `06_grimoire` shows Mesopotamia, not the Grimoire hall (the kept stack leaks in). `n_extended` captured only the loading spinner. `n_daily_pictures` times out every run. The Favourites shot fails. | file sizes in `ship/screens`; `n_daily_pictures.ERROR.txt` | major | S | After each step, assert a node unique to the target screen (`waitFor("…")`) before taking the shot, and fail the test otherwise. Clear `ArcanaNav.stack` before the Grimoire shot. Wait for "Reading your chart…" to disappear. |
| D-79 | Flaky tests recorded in the roadmap, with causes: `SuiteSmokeTest.searchGlossaryTablesAndTiming` (0.82; a lazy list fed from a background thread, fixed 0.85); `DoorsScreenshotTest` "LayoutNode should be attached" (0.84; cause not found); `ScreenshotTest` (overlays left open by NewScreensShotTest, fixed 1.01); `ArcanaSmokeTest.orphicHymnsSideBySide` (1.02, fails first try, cause not found); magus `scryingSitting` and arcana `ritualsSpread` (1.03, cause not found); arcana first search result below the fold (1.04, fixed). The common causes are global singleton state (`SuiteNav`, `ArcanaNav.stack`, `*State.open`, kept stores) surviving between test classes, and fixed `Thread.sleep` waits. | ROADMAP 0.82, 0.84, 1.01–1.04 | major | M | Add a `@Before` that calls `SuiteNav.reset()`, clears `ArcanaNav.stack`, resets every `*State.open` and wipes the Kept prefs. Replace sleeps with `waitUntil` on a node. |
| D-80 | No test checks that every tool id in `WORKSHOP_TOOLS`, `PRACTICE_TOOLS` and `ARCHIVE_ROOMS` has a `when` branch. The `else` silently closes the tool. | `Workshop.kt:154`; `SearchScreen.kt:53` | minor | S | Add a unit test that opens each id and asserts a TopBar title. |
| D-81 | No test checks that a What's-new note exists for the current `versionName`. | `Recents.kt` | minor | S | See D-45. |
| D-82 | No parchment (light theme) render test. | — | minor | S | See D-11. |

---

## 8. The 25 highest-value improvements, ranked

| # | Improvement | What the owner gets | Defects |
|---|---|---|---|
| 1 | A "New in this version" strip on Today and at the top of the Workshop; What's-new notes 1.01–1.06 with "Show me" buttons; guide entries | He finally sees the six new tools and the themes | D-05, D-61, D-06 |
| 2 | Flag harmful rites in the `ritual` table and respect the switch everywhere (Best rites, Rituals, Formularium, Search) | The 16 Dec ruling actually holds; Today never offers a curse | D-02, D-03 |
| 3 | Render-test the six new tools and run the suite tests | No surprise crash on the phone | D-01, D-41 |
| 4 | An "In your books" panel on every planet, sign, spirit, angel, herb and decan page, from the 152k mined items, grouped by book | The mined library becomes visible where it matters | D-07 |
| 5 | Search covers Daily practice, Psalms, Angels, Kemet, Ars Sacra, fixed stars and placements, with clean, book-named results | Anything mined can be found | D-04, D-32, D-48 |
| 6 | Make the parchment theme fully legible and draw the backdrop once | A true light "illuminated manuscript" look that works, and cooler, longer battery | D-11, D-14 |
| 7 | One "Look" screen with a single Ornament level slider | Switching on the sacred-art look takes one tap | D-28, D-12, D-76 |
| 8 | Disagreements viewer fed by the 2,453 recorded disagreements | Traditions side by side, as the rules require | D-08 |
| 9 | Enochian lexicon (ENO-0028, ENO-0002, ENO-0004) linked to the Calls | A full angelic dictionary in the app | D-66 |
| 10 | One spirits-and-angels hub that cross-links Webster, Illes, Goetia and its concordance, Shem/The 144, Theurgia (SOL-0022), Lemegeton (SOL-0064) and Lucidarium | One place for every being, with all sources | D-29 |
| 11 | One Talisman and seal studio (squares, sigils, election, natal, plate) | Fewer overlapping tools; a clear making path | D-20 |
| 12 | Merge the psalm and Orphic duplicates | One Psalms and one Orphic screen, with clear editions | D-21, D-23 |
| 13 | Move rite-page and search reads off the main thread; add FTS search | Faster, smoother pages | D-13, D-72 |
| 14 | Stable daily-practice ids with a migration map | Favourites and course marks survive every improvement | D-17 |
| 15 | Robson's mansions imported and shown with Picatrix and the Buni sets | Three more mansion systems | D-09, D-68 |
| 16 | Standard licence-to-depart step for evocations lacking one | Every evocation ends safely | D-19 |
| 17 | Recipe and formula builder (incense, oils, inks) from materia (1,027) and spells; the most-requested missing idea (42 books) | A practical making tool from his own books | §2d, D-65 |
| 18 | Public-domain `source_texts` (189) into Library of texts and the rite page | More verbatim primary text | D-63 |
| 19 | Geometry lab, Sacred architecture and Ars Sacra keep their place | No more starting over | D-15, D-16 |
| 20 | Fix visible text faults (Mesopotamia source, truncated tiles, developer paths, Orphic planet line, repeated filler, clock formats, hour naming) | A professionally edited feel | D-30, D-31, D-33–D-37 |
| 21 | Toolchain upgrade round (AGP, Kotlin, Compose, SDK to the device level) | Meets "newest versions"; removes the Kotlin mismatch flag | D-42–D-44 |
| 22 | Test isolation (reset global state) and assertive shot steps | Trustworthy green builds; real screenshots | D-79, D-41 |
| 23 | Remove remnants (dead Cosmos overlays, Screen.Home, legacy Magus activities, the Rituals tab in Cosmos) | A smaller, clearer app | D-25–D-27, D-22 |
| 24 | AR overlay backlog from the 669 `ar_visuals` | A mined list of new AR scenes to build | D-64 |
| 25 | Accessibility pass (instrument descriptions, roles, 12 sp minimum) | Easier reading in candlelight and ritual mode | D-40 |

### Proposed order for the next four rounds (about four items each; blockers first)

**Round 1 (1.07): visibility and safety**
1. D-05 What's-new 1.01–1.06 with "Show me" buttons, guide entries, plus a test for a current note.
2. D-61 / D-06 "New" strip on Today and the Workshop; palette entries generated from the tool lists.
3. D-02 / D-03 Flag column on `ritual`; switch and warning in Best rites, Rituals, Formularium and Search.
4. D-01 / D-41 Shot steps for the six new tools, assertive waits, and a full suite test run before shipping.

**Round 2 (1.08): look that works**
1. D-11 / D-14 Theme-derived Lapis, Obsidian and white; backdrop drawn once; a parchment shot pass.
2. D-28 / D-12 / D-76 One Look screen with an Ornament level slider; pack choice no longer resets the background.
3. D-30, D-31, D-33–D-39 Text and visual polish batch.
4. D-15 / D-16 / D-50 / D-52 Kept place, loading and empty states for the new tools and the rite page.

**Round 3 (1.09): the mined library made visible**
1. D-04 / D-32 / D-48 / D-72 Search over all tables, clean results, FTS.
2. D-07 (first slice) "In your books" panel on planet, sign and spirit pages from `mined` correspondences and names.
3. D-08 Disagreements viewer from record disagreements.
4. D-09 / D-63 / D-10 Robson mansions, PD source texts, de-duplicated tables.

**Round 4 (1.10): consolidation and toolchain**
1. D-21 / D-23 / D-22 / D-25–D-27 Merge the psalm and Orphic screens; remove remnants.
2. D-20 / D-29 Talisman and seal studio; spirits hub (first slice).
3. D-17 / D-19 Stable practice ids with migration; standard licence to depart.
4. D-42 / D-43 / D-44 Toolchain upgrade with a full test run and a phone check.

---

## Not checked
- Anything on a real phone or emulator. Gradle was not run, so compiler warnings are inferred from API names, not read from a build log.
- The inside of the six new Workshop tools beyond their state and loading code. Their visual quality is unknown, because no shot exists.
- Widgets, the Quick Settings tile, notifications, the lock-screen hour, backup and restore, Ask your books (cloud path), and AR internals beyond the routes.
- Source labelling of scripts in Ars Sacra, Kemet and Angels (D-74).
- Whether each "harm word" match is a true harmful working. D-02 lists two certain examples; the 280 regex matches include false hits such as "Hexagram".
- The current latest versions of AGP, Kotlin and Compose (not looked up).
- Anything under `private/`, which was not opened.
