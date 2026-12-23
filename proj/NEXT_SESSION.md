# Next session (written 23 December 2026, late night)

State: 1.24.0-beta (versionCode 124).

Rulings of this round (proj/decisions/OWNER_RULINGS.md, newest entry): flagged workings ON by default and named by the designer; Leitch first for Angelic pronunciation, then Laycock; a book's personal-use limit is met inside this app.

Built in 1.24:
- Call reader in the Angelic word finder: the nineteen Calls in Leitch's, Laycock's and Vinci's text; tap a word to look it up; Leitch's Keys are interlinear (his English under each word); Aethyr name set into Key 30.
- Leitch's lexicon read in full (records/side/ARCHIVE-BOOK-ENO-0002.lexicon.json: 2,651 rows, 2,282 pronunciations, 19 Keys). Laycock's dictionary proofread against the page images (records/side/ARCHIVE-BOOK-ENO-0029.proofed.json: 255 corrections). Side files live in records/side so the book build never takes them for books; tools/gen_angelic_words.py reads them.
- BookElections.gain (The Magus p. 155) with a 45-day search, BookElections.business (Thabit pp. 31-32), MansionDhikr (Manba' pp. 658-671) under The Moon by the books. tools/gen_mansion_dhikr.py in the chain.
- RiteFlags/DailyPracticeStore: show_flagged defaults to true. RiteRules.markedFor: "Kept apart" lines in each method of the designer.
- Mined (840 pages): THE-0023 Greater Magickal Angels, SOL-0070 Key to Solomon's Key, ENO-0007 DeSalvo, ENO-0005 Enochian Entities, SOL-0082 Tarot of Necromancy.
- Audit: /home/claude/audit/audit_after_124.json.

Next:
1. Brand's 49 Enochian rites as a paced course WITH the sigil pages cut from the owner's copy (he confirmed personal use covers the app); same for The Greater Magickal Angels (48 angels, 11-day Master Ritual) and Angel Wealth Magic. Pictures from his books stay out of Git and Project docs.
2. Goetia from DuQuette's record: spirit finder by office, the conjuration ladder in the ritual player (fire stages with the book's text and a caution), rank rules for day, metal and hour.
3. Angelic: Leitch's 51 sub-entries that print a different reading from their main entry are shown with a note; decide whether to speak the Calls (Read aloud) from Leitch's readings; second spot check of the Laycock proof.
4. Flagged figures told apart in the large viewer; lamen and name-square at true size; floor circles.
5. Audit: #698 Liber Lunae squares; the 5,200 timing rules.
6. Queue next: THE-0001 "144", SOL-0032, SOL-0001; Peterson's Lesser Key (SOL-0071) is another edition of a text already mined from Henson: read only its variants and notes.

Open from before:
2. Open faults from the audit: water triplicity lord differs between Talisman.kt and Dignities.kt; releasing Capricorn 27 or 30; talisman windows admit a peregrine planet; ImageMagic RELATION omits the mother; Moon phase names binned two ways; horary radicality against Lilly.
3. More Claude in the app: journal entry reflection, rite briefing before a working, a morning reading written on opening (switch, off by default), prompt caching for long book payloads (check the API documentation first), voice.
4. Mining: Left about 209 in full, 202 in part, about 80,500 pages. Nuctemeron genii are in REF-0004 (about pdf p. 419) and UNC-0048 (about pdf p. 9): read next. Babylonian Star-lore: build the Mul-Apin rising dates and the month and god tables.
5. If the owner made the second Flow pass: take it the same way.
6. Not tried on a phone: the star button's screen picture (PixelCopy), Claude with a real key, the thirty-year seal search speed, the new Tree, Gemini Nano in the reader.

Owner decisions open: default Angelic pronunciation (Laycock's Dee-based, Golden Dawn, or Vinci's) if the app is ever to speak the Calls; whether Hessle's reading of the Holy Guardian Angel is shown as one view labelled as his (done so by default); Tyson's solar banner text conflicts with its figure; Abbe Julio prints John 1 in a modern copyrighted wording (use the King James or the Latin?); Cunningham's stone-water drinks (show as indirect infusion only?); Blum's order and blank rune beside the traditional Futhark; coercive spells in the four new books stay behind "Show flagged workings"; HRB-0008 counts hours from sunset; Buckland knots 6-9 order; Babylonian risings (place and epoch; show the author's reconstructions or not); vowel-planet-note scheme to default to; Circle of the Sun Egyptian dates where table and arithmetic differ; New Year by 18 July or by Sirius; the five likeness pictures; Tree of Life chapter 16 (sexual alchemy) shown or not; coercive conjurations of GDQ-0427; seal pictures cropped from DRM-0021 pp. 94-105 and THA-0013; Nug-Soth and Illuminati ciphers; the ten books of the last round; Abramelin oil; squares 28/3, 28/4.
