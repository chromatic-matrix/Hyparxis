# NEXT SESSION (written at 1.26.1, 23 Dec 2026 evening)

## What 1.26 added
- Shadow work (Workshop, Daily practice): `tools/gen_shadow.py` -> `shadow_work.json`; `core/ShadowWork.kt`; `suite/ShadowWorkScreen.kt` (+ `ShadowJournal`, file `shadow_journal.json` on the phone). The books' safeguards are shown first and must be read once; the app's one own line (crisis) is marked as the app's. 228 prompts, 30-day course (Knight pp. 179-182), 21 spreads, 104 exercises and rites, 63 ideas.
- The Treasury (Workshop, Galleries): `tools/treasury/intake.py` + `proj/treasury/checked.json` -> `treasury.json` and `treasury/` (git-ignored); `suite/TreasuryScreen.kt`. 38 pieces: T01-T20 and 18 of M01-M20. M05 and M07 held (marks that look like hieroglyphs).
- Prompt batches 2-6 written by `tools/treasury/gen_treasury_more.py`: 2 pyramids/megaliths/Egypt (M), 3 temples of the world (N), 4 furnishings/tools/apothecary (F), 5 twenty gods of Egypt (E, names and attributions from Clark Table 1), 6 things of the papyri (S; S01-S03 carry inscriptions read from the page images of his Betz, file pp. 161 and 127).
- Mined: GDQ-0413 Greer, The Earth Mysteries Workbook (68 sites, ley test pp. 70-71, alignment method pp. 76-77); PGM-0016 the papyri collection EPUB (111 spells, 58 objects, 39 with printed inscriptions; OCR spellings must be checked against Betz before use).

## Next, in order
0. FIRST: slim the app (owner's instruction, see OWNER_RULINGS "app size, packs, Drive"). 1.26.1 is 399.7 MiB, at the 400 MiB chat limit. Move tarot/gsu, art/painted2, tarot/gs, art/gallery and the rest to packs; all readers through Packs.open with a plain line when a picture is absent; test every hall with no packs. Intake now takes a fourth argument (pack folder) and writes Hyparxis-pack-treasury-1.zip.
1. Take in what he makes next: batch 2 second versions as alternates (Drive folder Batch_02..., the newer of the two), batches 3-6 as they come. For S01-S03 and F16 read every letter against the manifest before listing in checked.json. For E-pieces confirm there is no writing at all.
2. Remake lines for M05 and M07 are in the 1.26 report ("fix 5", "fix 7").
3. Offline Earth module (astrocartography, local space, calendrics), separate and off by default; Greer's ley test and alignment watch belong there. The book gives no formula for solstice or standstill azimuths: use the app's own astronomy and say so.
4. Shadow work v2: readiness questionnaire with outcomes (Knight pp. 41-43), monthly review at the new Moon (Mistica p. 50), spreads drawn in the app with his decks.
5. Steles: Stele of Jeu full text is in copyright in Betz (names only in the app); Stele of Revealing needs a facsimile source in his Crowley books; Emerald Tablet needs a sourced text.
6. Older open items: Goetia from DuQuette; Greater Magickal Angels and Angel Wealth Magic as courses; Hod's God-name decision; hieroglyph source decision.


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
