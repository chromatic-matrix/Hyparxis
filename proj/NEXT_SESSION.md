# State at 1.34 (24 Dec 2026) — read this part first

- UI, his complaint of 24 Dec: fixed tall headers. 1.34 made the scene picture a strip (HeaderScene). NEXT: make TopBar + tab rows scroll away (nested scroll / move TopBar into the list as first item) on all Column-based screens, starting with TestimonialScreen; then the wider UI options he chooses.
- Stele of Revealing sources: /home/claude/treasury/stele_of_revealing_sources.md. No scholarly sign-by-sign text was found online; leads: five Wikimedia Commons SVGs CG_9422_A1, A2_7, A9, B, C (unverified), Zayed, Revue d'egyptologie 20 (1968) 149-152, Munro 1973 cat. 187. Not drawable yet without inventing.

- CORRECTION, do not repeat: the chart screens ALREADY have sect, bounds, decans, lots, profections, releasing, condition, maltreatment, parans, asteroids, firdaria, decennials, directions, returns, horary, synastry (proj/STATE_OF_THE_APP_2026-12-16.md). Doc 73 said otherwise and was wrong; doc 74 corrects it. Read STATE_OF_THE_APP before proposing any feature.
- 1.34: Workshop tool "myths" (suite/MythsScreen.kt, core/Myths.kt, tools/gen_myths.py -> core/build-assets/myths.json, in the DB chain): Today, Stories, Gods and beings, The gods of your chart (Myths.signature; order: sect light, Ascendant lord, planets in places 1/10/7/4, lord of the year; tested on George's Onassis and Picasso). MythRing = the journal test (prefs myth_ring). Tests: core MythsTest, suite New134Test.
- His decisions: layer yes; signature with journal test; weights left to the default (fixed Hellenistic order); astrology first; serpent phylactery Greek restored from the transliteration: yes (make P06 when Hugging Face returns; Greek: ΚΜΗΦΙΣ ΧΦΥΡΙΣ ΙΑΕΩ ΙΑΩ ΑΕΗ ΙΑΩ ΟΩ ΑΙΩΝ ΙΑΕΩΒΑΦΡΕΝΕΜΟΥΝΟΘΙΛΑΡΙΚΡΙΦΙΑΕΥΕΑΙΦΙΡΚΙΡΑΛΙΘΑΝΥΟΜΕΝΕΡΦΑΒΩΕΑΙ, by Betz's letter table from p. 134; note 103 says the copyist's ALITHA should be ALITHO; mark "restored"); Stele of Revealing: draft from his photos, check against a published transcription (the research agent was waiting on a WebFetch permission prompt; see /home/claude/treasury/stele_of_revealing_sources.md if it exists).
- Read and NOT yet in the DB: M24AST-152/151 Lilly Christian Astrology (208 computable rules; a 2007 retyping whose redrawn tables are "personal use only"), M24AST-148 Warnock fixed stars (56 makes with figure pages; 15 star talismans; election rule pdf 18-23), M24AST-167 Baigent Mesopotamia (11 myths), M24AST-073 Nicholson (20 god invocations, 16 myths; 10 rites flagged for adult sexual content: record only until he rules), M24AST-176 Stories in the Stars (44 myths; aspect pairs as god relationships). gen_myths.py will pick their "myths" up on the next chain run.
- Readers' open questions for him: zodiac constellation myths need another source (Hard's Constellation Myths / Hyginus); should myths with rape, suicide or infanticide be marked or softened (suicide clauses are already left out by rule); Nicholson's sexual rites in the app or record only; Lilly's Book Three (nativities) is missing.
- 337-book folder (1Qrwo74i...ZlB): 211 queued as ARCHIVE-BOOK-M24AST/M24MYT/M24MYS-nnn (43,127 pp) in lib/drive_myth_2026-12-24; inventory archive/mining/drive_myth_folder_2026-12-24.json; 120 over 10 MB not fetched (list in the inventory, status too_large).
- Flow Takeout folder 1C6laQ...Ho77H-: 163 files when listed, still filling, names are random ids; prompts probably in Flow/agent_sessions/*.json (0.7 to 4.2 MB, fetchable) and edit_stacks.json (21.8 MB, not fetchable). Inventory: /home/claude/treasury/flow_takeout_inventory.json. Two older extracted copies overlap (folders 1x9iXx...LKkv and 1jFauI...Q9s).
- Disk: 92% used. Delete /tmp/claude-tool-results/*/mcp-Google_Drive-blob-* after each fetch.

# After 1.33, not yet released (24 Dec 2026, later) — read first

- Awaiting his decisions on Project doc 73 (mythology, mysticism, storytelling layer, the mythic signature, 100 books): do not build the layer before he answers. Six questions are at the end of the doc.
- Read since 1.33 and NOT yet in the DB or app: GDQ-0424 Picatrix Liber Rubeus (312 pp; 194 images described, 177 timing rules, 152 makes with figure pages; 93 rituals flagged), PAN-0001 Greek and Roman mythology (301 pp, public domain Berens; 200 myths, 608 beings, 76 engravings), NOR-0014 Norse Mythology A to Z (143 pp; 51 myths, 217 beings). The two myth records carry top-level "myths" and "beings". Spot-checks passed (12 of 12, 11 of 12, 12 of 12), but the myth reader lengthened some tellings from notes without rereading: check a telling against its page before it is shown or read aloud.
- Treasury P04 and P05 (Betz's own figures for the Stele of Aphrodite and the serpent phylactery) are placed and committed; they ship with the next build. Treasury now 245.
- READER_BRIEF has 4e (figure pages, visions, appearance) and 4f (myths). Older records lack these: a backfill pass is needed for the most-used books.
- Hugging Face Pro allowance renews about 05:30-07:00 UTC 25 Dec. First jobs then: G03 and G10 with drapery, the held pieces, Picatrix images (194), heads' magical images.
- Flow Takeout (7,552 files) not yet finished on his side. Zips over 10 MB cannot be fetched; ask for the pictures as single files in a Drive folder plus the Takeout's JSON. Plan: list by name and size first, drop exact duplicates without downloading, then fetch the oracle deck first.
- Technical astrology in the library is one manual (PLM-0006, Demetra George). Unused in the chart screens: sect, bounds, decans, lots, master of the nativity, profections, releasing.

# State at 1.33 (24 Dec 2026) — read this part first

- 1.33: Cancer 9 and Pisces 12 follow their figures (owner's ruling); 360 heads of the Earth Zone (UNC-0004..0007) in Who answers this need, beside the degree angels (powers.json `heads`); every figure a rite points to by page is on the rite's page and in its step player (`figs`, 201); Making Bench shows a picture made from the book's words for a thing with no drawing (pack made-from-the-books, art_hi/made_<id>.webp); Treasury 243 pieces (batch 12 Orphic, code O, 67; batch 13 steles of the Headless rite, code P, 3 with Greek read letter by letter; 44 more of batches 4, 7, 10, 11); upgraded letters E and N (pack letters-e-n).
- Hugging Face: the flux_3_image_klein tool writes Greek capitals correctly when the prompt gives each line in quotes (three for three). Hebrew and hieroglyphs not yet tried. Content filter refuses nude figures: ask for drapery. Pro ZeroGPU quota ran out at about 07:00 UTC 24 Dec after roughly 250 pictures; it renews daily. Run one or two picture agents, not three.
- Held back, to remake: O15 (letter-like marks), M05, M07, R13, R18, F10, F14, F15 (draw the Tree in code), G03 and G10 (filter: add drapery), G08, G12, G16, V07, V13, the 7 rune pieces of batch 11, T21/T22 (Hebrew), THE-0026#2, THE-0026#12 and 11 weak makes (see /home/claude/treasury/hf/makes/log.json).
- Stele of Revealing: not made. It needs the hieroglyphs sign by sign from a facsimile or a published transcription; none is in the library. Other steles of the papyri (Aphrodite, Aion, the Hidden Stele) need a Greek text; the library has only translations. The Greek of PGM V used for batch 13 came from the Harvard CSWR page "Stele of Ieu" (Preisendanz's text).
- Owner, 24 Dec: "For every single thing in the app ... where a book give instructions for a visualization, a sigil, a seal, a pentacle, a talisman, an amulet, an image, a diagram ... put those items with the corresponding and relevant rituals". The plan and the counts are in proj/VISUAL_LEDGER.md (tools/audit/visual_ledger.py). Next lanes: (1) the same page-figure linking for the Grimoire rites in the DB, the Making Bench steps, courses and the Rite Designer; readers must record figure pages for every rite (add to READER_BRIEF); (2) 360 "magical images" of the heads and the 360 degree images of THE-0021 as pictures; (3) visualisation steps (2,454) as pictures shown at the step; (4) diagrams by rule drawn in code (Tree of Life hanging, circles, the THE-0018 layout).
- New books from his Drive folder 10Vn5...b2eY: 17 queued as ARCHIVE-BOOK-D24-001..017 (2,979 pp) in lib/drive_books_2026-12-24; his Lifelong Reading Plan v4 is at archive/mining/Lifelong_Reading_Plan_v4.pdf (881 titles: use it to order the mining queue). Six files are over the connector's 10 MB limit and were not fetched: Qaos Qabalah, Ars Angelorum, Pandemonium, Geoffrey James Angel Magic, Draconian Ritual Book, Conjure Codex III. 51 others of the folder are in the library and unread; list in archive/mining/drive_folder_2026-12-24.json.
- Open questions from the Earth Zone readers: seals of heads 98, 127, 274 not printed; 140 and 146 print the same seal; header names vs conjuration names differ in places (the app shows the header's).

# NEXT SESSION (written at 1.32, 24 Dec 2026)

## State
- Shipped 1.32.0-beta (versionCode 133). Read the last two sections of proj/decisions/OWNER_RULINGS.md first.
- Drive checked up to about 02:00 UTC 24 Dec 2026: nothing new. Oracle deck from Flow still to come; prompt batch 11 (code V) is with him.
- 1.32: the rose of letters follows the printed arrangement (core/RoseCross.kt: Layout.PRINTED default, Layout.FIRST kept; latin() = Echols' rose in English letters; sigil(onlyOnce)). Telesmatic image has the arrangement chips and Each petal once; the sigil bench has "Place the kept letters by Echols' rose". RoseCrossTest checks the app's rose against four sigils printed in The 360 Angels of Power and Echols' word "magick".
- Full audit of the 360 sigils done (tools/audit/audit_the0021_sigils.py; run it in parts with RANGE=a-b, it is memory-hungry; ONCE=1 applies the once-only rule; DECODE=1 or deep tests what else a figure says). Results: archive/mining/audits/THE-0021_sigil_audit.json.
- Waiting for his ruling: Cancer 9 (Athiel or Aphiel) and Pisces 12 (Gobiel, figure without the Vav); the 360 Heads of the Earth Zone volumes (read or leave out); Android OAuth client for the Drive link.
- Mined this round: ALC-0020 The True and Invisible Rosicrucian Order (339 pp; 260 gematria entries, 22 tables, vault of C.R.C. measures; several bad sums flagged), SOL-0075 The Luopan Handbook, KAB-0011 Sepher Yetzirah magic, SOL-0028 Goetic Divination, SOL-0049 The Poison Path Grimoire (see its record's withheld notes: preparations meant to poison are named, not written as steps). SOL-0066 The Goetia of Dr Rudd: the file named in the queue is missing from /home/claude/lib (ask him to re-add it to Drive).
- Not built yet: Rosicrucian gematria workbench and vault model (ALC-0020), luopan rings (SOL-0075), Sepher Yetzirah letter meditations (KAB-0011), Goetic divination (SOL-0028); earlier backlog: Key of Abramelin squares and 72-angel wheel (compare with what is already in the app first), mansion pathworking with today's mansion (THE-0009), Almadel calendar (SOL-0073), 17-breath pacer (KAB-0006), goal chain (THE-0021).

# NEXT SESSION (written at 1.31, 24 Dec 2026)

## State
- Shipped 1.31.0-beta (versionCode 132). Newest rulings at the end of proj/decisions/OWNER_RULINGS.md: misprinted sigils fixed from the book's own printing; degree angels by the tropical zodiac, ordinal degrees.
- Drive checked up to about 01:00 UTC 24 Dec 2026: nothing new. Oracle deck from Flow still to come. Prompt batch 11 (Gods of the North, code V) is with him.
- 1.31: The 360 Angels of Power, Aries 27 and Gemini 19 sigils corrected (tools/repairs/fix_the0021_sigils.py; pictures make_THE_0021_p95c / p201c in the private figures pack; printed pages kept as printedPic). "The angels of your chart" and "The sky now" in Who answers this need, Angel of a degree (Powers.Degrees.at). "Begin, step by step" for unmarked rites (Powers.Data.playerSteps).
- The sigil figures of THE-0021 are Rose-of-22-letters traces of the Hebrew name (ring at the first letter, foot bar at the last, fitted to the triangle). The tracer and fit were scratch work in /tmp (not kept); the method is written in the repair script's header and OWNER_RULINGS. 86 figures tested and agree; figures with crossing lines are untested.
- Mined this round: HGA-0006 The Key of Abramelin (501 pp, OCR; 79 squares, 302 makes, 291 figure pages) and ENO-0019 (3 pp). Left about 760 titles, about 71,400 pages. The reader's caveats for HGA-0006: sigils not described part by part; quoted Mathers/psalm text has OCR noise (proof before showing as exact); 13 squares do not mirror as printed (compare with Mathers HGA-0004 and Leitch HGA-0002, already mined); no Square 14; angel date chain breaks at pp. 113/114 and 120/121 (compute from the ephemeris instead).
- Not built yet: HGA-0006's 72-angel degree wheel with psalms (compare with the Shem angels already in the app before building: no duplication), its square library (compare with the existing Abramelin squares from gen_abramelin.py), six-moon tracker (the app has "The eighteen months"; the six-moon form is Mathers'). Still open from earlier rounds: five-step call player (THE-0024), mansion pathworking with today's mansion (THE-0009), Almadel calendar (SOL-0073), 17-breath pacer (KAB-0006), talisman-script encoder (SOL-0053), goal chain (THE-0021 pp. 30-31).
- Question waiting for him: the "360 Heads of the Earth Zone" volumes (UNC-0004 to 0007) are another author's books on the spirits of Bardon's Practice of Magical Evocation, which he ruled out entirely. Read them or leave them out? Do not mine them until he answers.
- Still needs him: Android OAuth client for the Drive link.

# NEXT SESSION (written at 1.30, 24 Dec 2026)

## State
- Shipped 1.30.0-beta (versionCode 131). Rulings: proj/decisions/OWNER_RULINGS.md, newest first (picture chooser; nothing lost in slimming).
- Drive checked up to about 00:10 UTC 24 Dec 2026: nothing new since the 37 pictures placed in 1.29. Oracle deck from Flow still to come (tools/oracle_pack.py).
- 1.30 new: Workshop tool "Who answers this need" (tools/gen_powers.py -> powers.json; core/Powers.kt; suite/PowersScreen.kt): 1,290 rites of 16 books ranked by need; "Angel of a degree" (The 360 Angels of Power, THE-0021, all 360 with sigil pages in the private figures pack); "Three of nine" (Secret Angel Magick, rule checked against all 84 printed triads). Square maker: Arabic abjad input; verse square by the key (Red Magick pp. 96, 100-101; 14,294 comes out cell for cell as printed p. 100; a remainder is reported, not placed, since the book does not place it).
- Record repair: REF-0017 (Encyclopedia of Spirits) had four entries joined to the one before (Thoth to Thor, Hypnos to Hyotoko, Nkisi to Njuzu, Hvashang to Hutash). Repaired from the pages by tools/repairs/fix_ref0017_merged.py. If REF-0017 is ever re-read by script, run the repair again and look for other joins (a cell with " | " in the origin column is the sign).
- Prompt batch 11 written and sent: Gods of the North (code V, 20 pieces; seven carry one rune as the inscription: V02 Thurisaz, V06 Teiwaz, V08 Sowilo, V11 Hagalaz, V12 Laguz, V15 Nauthiz, V17 Laguz). Intake group 'V' added. Check each rune against core/Runes.kt before admitting.
- Mined this round: THE-0021 (774 pp), spot-checked 17 of 360 against the pages: all right. Left about 762 titles, about 71,900 pages. Next: The Key of Abramelin (HGA-0006, 501 pp), then 360 Heads of the Earth Zone vols 1-4.
- Open for him: (1) THE-0021 gives no dates, zodiac or degree convention; an "angels of my chart" list needs his choice of zodiac (his astrology settings) and whether degree 1 is 0°00'-0°59'. (2) Two sigils in THE-0021 print another angel's Hebrew name (Aries 27, Gemini 19): shown with a caution. (3) Still needs his Android OAuth client for the Drive link.
- Not built yet from the last two rounds: five-step call player (THE-0024), mansion pathworking player with today's mansion (THE-0009), Almadel calendar (SOL-0073), 17-breath pacer (KAB-0006), talisman-script encoder (SOL-0053 p. 98, needs the two alphabets traced), goal chain (THE-0021 pp. 30-31), LaVey pronunciations as comparison (ENO-0013).

# NEXT SESSION (written at 1.29, 23 Dec 2026 night)

## State
- Shipped 1.29.0-beta (versionCode 130). Read proj/decisions/OWNER_RULINGS.md last three sections first: nothing lost in slimming (tools/asset_ledger.py before every release), and the picture chooser ruling (new versions are the rule; his single choices stand over it).
- Drive checked for new pictures up to about 22:39 UTC 23 Dec 2026 (search createdTime after that). Treasury: 129 pieces placed.
- He is making the full oracle deck in Flow and will upload it: take in with tools/oracle_pack.py (place by code AND name).
- 1.29 new: Choose your pictures (Archive), per-picture choice and per-version removal, missing-pack notice at start, 16 packs listed in Settings (tools/gen_pack_registry.py), Rune tides (Hours and letters of the days).
- Mined this round (862 pages, in the DB): THE-0027, PGM-0005, SOL-0006, SOL-0073, KAB-0006, PGM-0028, ENO-0010, ENO-0013, SOL-0053, THE-0009, THE-0024. Left about 763 titles, about 72,600 pages. Next: The 360 Angels of Power (774 pp), The Key of Abramelin (501 pp).
- Not built from these yet: power finder for the 168 spirits (THE-0027), 4x4 verse-square calculator and talisman-script encoder (SOL-0053 pp. 96-101; several printed squares are misprinted: test first), five-step call player (THE-0024), lunar-angel chooser (THE-0009), Almadel calendar (SOL-0073), 17-breath pacer (KAB-0006), LaVey pronunciations as comparison (ENO-0013).
- Open for him: SOL-0053 flagged rites (92) follow the standing rule (shown, kept apart from players); Hargrove's seals (THE-0009) forbid copying: figures stay in the private book-figures pack only; misprinted squares in SOL-0053: show corrected beside print unless he says otherwise.
- Still needs him: Android OAuth client for the Google Drive link (package net.magnum.suite, the SHA-1 in the earlier section, scope drive.file).

# NEXT SESSION (written at 1.28, 23 Dec 2026 late night)

## Start of every round
Check Drive for everything created since the last check (last check: 23 Dec 2026 22:07 UTC). His Gemini pictures land in folder "Hyparxis_Backup_2026-12-23" (id 15Uw36pJ7o55AN43TgiaCuzzdvnL_FtQx) and its batch folders. Code letters are shared between the oracle decks (K N F M T G S R) and the Treasury batches (T M N F E S R A X G): place by code AND name. `tools/treasury/intake.py` now refuses a file whose name does not name its piece; oracle cards go through `tools/oracle_pack.py`.

## What 1.28 added
- Hours and letters of the days (Workshop, Powers and names): `tools/gen_day_tables.py` -> `day_tables.json`; `core/DayTables.kt`; `suite/DayTablesScreen.kt`. The Key of Solomon's 24 hours (rows 5 and 12 corrected, by his choice), the seven day letters with squares (rule vs print), casting a number.
- Elections: `BookElections.foundation`, `marriage` (Treasure of Alexander pp. 53, 32), `firstRing` (Summa Sacre Magice pp. 108-110), shown in astra/BookRules.kt.
- Treasury: 19 Egyptian statues (E01-E19; E20 Anpu not made yet) taken in: 92 pieces. Oracle: ten cards of the 72 Names (N01-N10) as pack `Hyparxis-pack-oracle-names-1.zip`.
- Making Bench: 1,189 things from 14 books after the Lesser Key (Peterson, 680 makes, 213 variants), Rituals to Travel, Ritual (Echols), Karlsson.
- Prompt batch 10: twenty Greek gods, each with its Orphic hymn's fumigation (code G).
- Audit: /home/claude/audit/audit_after_128.json (built 530, partly 456, not 724, not computable 136).
- THE-0018: one entry (a suicide story) moved out of `rituals` into `not_for_apps` in the record: never offered.

## Next, in order
0. Google Drive link (needs his Android OAuth client; details in OWNER_RULINGS).
1. More slimming (gallery, figures, commons, ar, my_talismans, owner_images, meaning, tarot/gs). Target under 200 MB. App is 300 MB.
2. Build the not-built content, family by family, from audit_after_128.json joined to rules_all.json. ALWAYS test a rule against the book's own printed example before building; three rules this round turned out not computable as printed. Largest families: names numbers letters (128), natal chart (94), talismans seals squares (84), divination method (67), rite counts and timers (61).
3. From the new books: Goetia browser from Peterson's edition with the 213 variants beside Henson's; Pauline Art hour seals; 360-degree genius finder; pentacle typesetter from SOL-0033; 144 pair lookup; angel finder (THE-0015); alchemy stages (THE-0013); Rose Cross sigil generator (THE-0017); Qliphotic tree map (SOL-0051).
4. Score inscription trials X01-X10 when they come back. Take in batches 3, 4, 6, 7, 9, 10 and batch 2's second versions as they appear.
5. Offline Earth module; shadow work v2; older items in OPEN_LEDGER.


---
(earlier notes follow)

# Next session (written 23 December 2026, night)

State: 1.25.0-beta (versionCode 125).

Built in 1.25:
- The forty-nine rites (Workshop, Rites): tools/gen_brand_rites.py -> core/build-assets/brand_rites.json and brand_sigils/r01..r49.webp (pictures from the owner's own copy; build-assets is not in Git), core BrandRites, suite BrandRitesScreen; pacing by the book (3 least, 7 rule, 11 rest); ritual player; sigil opens large and prints to size. In the rebuild chain.
- Claude set-up (suite Assistant, AskScreen keys section): Assistant.test, explain (plain-word refusals), cost/spent/budget with PRICES as read 23 Dec 2026, model "claude-fable-5-2" added. Guide page "Setting up Claude".
- Treasury: tools/treasury/gen_treasury.py + treasury_head.txt -> ship/Hyparxis_Treasury_Batch_01.txt and proj/treasury/treasury_batch_01.json (20 pieces, 12 with inscriptions checked against the page). No pictures yet.
- Mined (673 pages): PSY-0001 The Esoteric Carl Jung, DIV-0008 Dark Shadow, Golden Shadow, DIV-0012 Hieroglyphic Words of Power.

Next, in the agreed order:
1. Treasury intake: tools/treasury/intake.py to place returned pictures by code, check each inscription against the manifest by eye, engrave by code where a generator got it wrong (Cardo has Greek and Hebrew), build a pack and a Treasury gallery with the source-based description of each piece. Try Hugging Face again when the daily quota is back (FLUX klein takes layout boxes, so an inscription field can be fixed in place). Batches 2+: the 72 Shem angels, planets, Egyptian, Greek and Norse gods, fixed stars, steles and tablets, papyri, sacred sites, shaman's tools, furnishings, apothecary. Link the other Flow pictures to their subjects so each subject shows all its alternates.
2. Shadow work (records PSY-0001, DIV-0008; AST-0001 already mined): Knight's readiness questions and stop signs as the gate (pp. 28-29, 41-44); shadow journal (Mistica p. 50) with a monthly lunar review; the 30-day prompt course (Knight pp. 179-182); 21 spreads; shadow and golden-shadow card browser; all keyed to his chart. The app adds its own crisis line, labelled as the app's.
3. Earth module, offline first: astrocartography and local space from the natal chart, calendrics. Separate, optional, off by default.
4. Goetia from DuQuette (finder, ladder, rank rules); The Greater Magickal Angels and Angel Wealth Magic as courses with their sigils from his copies.
5. Egyptian inscriptions: choose the grammar and sign list first (his library has Gardiner cited only in bibliographies; check the queue for an Egyptian grammar).

Open from before:
2. Open faults from the audit: water triplicity lord differs between Talisman.kt and Dignities.kt; releasing Capricorn 27 or 30; talisman windows admit a peregrine planet; ImageMagic RELATION omits the mother; Moon phase names binned two ways; horary radicality against Lilly.
3. More Claude in the app: journal entry reflection, rite briefing before a working, a morning reading written on opening (switch, off by default), prompt caching for long book payloads (check the API documentation first), voice.
4. Mining: Left about 209 in full, 202 in part, about 80,500 pages. Nuctemeron genii are in REF-0004 (about pdf p. 419) and UNC-0048 (about pdf p. 9): read next. Babylonian Star-lore: build the Mul-Apin rising dates and the month and god tables.
5. If the owner made the second Flow pass: take it the same way.
6. Not tried on a phone: the star button's screen picture (PixelCopy), Claude with a real key, the thirty-year seal search speed, the new Tree, Gemini Nano in the reader.

Owner decisions open: the God-name of Hod as his 777 prints it or in the usual form; which grammar and sign list authorises hieroglyphic inscriptions; Knight's book forbids use for AI training (the app only restates it and may send passages to Claude when he asks a question: allow or keep it out of the Ask feature?); default Angelic pronunciation (Laycock's Dee-based, Golden Dawn, or Vinci's) if the app is ever to speak the Calls; whether Hessle's reading of the Holy Guardian Angel is shown as one view labelled as his (done so by default); Tyson's solar banner text conflicts with its figure; Abbe Julio prints John 1 in a modern copyrighted wording (use the King James or the Latin?); Cunningham's stone-water drinks (show as indirect infusion only?); Blum's order and blank rune beside the traditional Futhark; coercive spells in the four new books stay behind "Show flagged workings"; HRB-0008 counts hours from sunset; Buckland knots 6-9 order; Babylonian risings (place and epoch; show the author's reconstructions or not); vowel-planet-note scheme to default to; Circle of the Sun Egyptian dates where table and arithmetic differ; New Year by 18 July or by Sirius; the five likeness pictures; Tree of Life chapter 16 (sexual alchemy) shown or not; coercive conjurations of GDQ-0427; seal pictures cropped from DRM-0021 pp. 94-105 and THA-0013; Nug-Soth and Illuminati ciphers; the ten books of the last round; Abramelin oil; squares 28/3, 28/4.
