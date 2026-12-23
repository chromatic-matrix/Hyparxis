# NEXT SESSION (written at 1.27, 23 Dec 2026 night)

## What 1.27 added
- App size: the upgraded tarot (tarot/gsu, 230 pictures) and the painted pictures (all sets but tiles and practice headers) moved to `packs_src/` and ship as picture packs built by `tools/make_asset_packs.py`. `Packs.has` + filters: `Decks.upgraded` and the painted index list only what is on the phone. `Packs.NAME` now takes `tarot/` and `~`. `AssetImages`, `Tarot.rememberAsset`, `ArCircle.asset` read through `Packs.open`.
- The Making Bench (Workshop, Make): `tools/gen_makes.py` -> `makes.json` + pack `book-figures` (the books' own drawings, private); `core/Makes.kt` (with `prompt`), `suite/MakesScreen.kt`. 420 things from 10 books. Reader brief 4d makes every future book feed it.
- The Papyrus of Ani: 35 facsimile plates from his Budge vol. 3 (`tools/treasury/gen_ani_plates.py`, manifest batch 90, `own_file` entries) in the Treasury; full size in the Treasury pack.
- Claude and API keys: own page in the Archive (`ApiKeysScreen`, `ApiKeysSection`).
- New127Test: every tool and room opens; keys page; pack pictures listed only when present; Making Bench.
- Prompt files: batch 8 inscription trials (X01-X10, five methods, references zip of four Ani plates), batch 9 Hod in both spellings (T21, T22).
- Mined: THE-0001, THE-0015, THE-0026, THE-0013, THE-0020, SOL-0032, SOL-0033, SOL-0034, SOL-0030, SOL-0001 (876 pages).

## Next, in order
0. Google Drive link (see OWNER_RULINGS "keys page, Drive link"): AuthorizationClient, scope drive.file, one folder, fetch on demand with a clearable cache. He must first make the Android OAuth client (package and SHA-1 are in the ruling).
1. More slimming: art/gallery (18 MB, needs a fall-back to the tile), figures (44 MB), commons, ar, my_talismans, owner_images, meaning, tarot/gs. Target under 200 MB.
2. Score the inscription trials when X01-X10 come back (overlay on the source plate; count signs changed). The winning method becomes the rule; else lay the real writing in by code.
3. Take in what he makes: batch 2 second versions as alternates, batches 3-7, 9; T21/T22 letter check.
4. From this round's books: pentacle typesetter that sets the Hebrew rings from the record (SOL-0033); planetary hour and angel calculator (SOL-0032; Table 2 rows 5 and 12 are misprinted in the source, p. 11: needs his decision); 144 pair lookup and seal gazing (THE-0001: is the existing "144" tool the same book?); angel finder and sigils (THE-0015); alchemy stage and colour tracker and the 32 signs (THE-0013); dawn and dusk hymn reminder (THE-0020).
5. Offline Earth module; shadow work v2; older open items (see OPEN_LEDGER).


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
