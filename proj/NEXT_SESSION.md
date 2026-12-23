# Next session (written 23 December 2026, night)

State: 1.21.0-beta (versionCode 121).

Built in 1.21:
- Oracle: core/Oracle.kt + suite/OracleScreen.kt (Workshop tool "oracle"); data core/build-assets/oracle.json from tools/flow/gen_oracle.py (392 cards, 8 decks: keys 94, names 72, faces 36, mansions 28, tree 32, figures 16, stones 89 from HRB-0003, runes 25 from NOR-0025). Faces are drawn by the app; a painted card is looked for under the picture key "oracle_<code>" lower case (oracle_k01 ...): the pack tool for the oracle paintings is NOT written yet (match Takeout prompt text "NN. K01 Title" to the code; engrave title on the top plaque; Hebrew roots of A24 are flagged "verify" and must be checked against page images before engraving).
- Prompt files in /home/claude/ship: Hyparxis_Oracle_ALL_KEYS_FLOW_GEMINI.txt and _FREE_SITES.txt (94 cards, 5 batches), Hyparxis_Oracle_FLOW_GEMINI.txt/_FREE_SITES.txt (five decks, 184 cards), Hyparxis_Oracle_STONES_RUNES_*.txt (114 cards), Hyparxis_Oracle_DECK_ARCHITECT.txt.
- Rite designer: core/RiteForge.kt + suite/RiteForgeScreen.kt (tool "forge"): rank planets by their own tables, plan() with parts (aim, power, when with three election windows tested by MoonRules and CriticalDays, matter incl. Cunningham stones, words, seals, each method from the mined rules, natal state, order), sheet(), SYSTEM and FORM for Claude; AskAbout now carries system, form, longest, search, keepAs; RiteStore (filesDir/my_rites.json).
- Square maker: core/Wafq.kt + SquareMakerScreen (tool "squares"); patterns core/build-assets/square_patterns.json from tools/gen_square_patterns.py (32 patterns of PLM-0024; the rule reproduces the book's printed squares, tested).
- core/BookElections.kt (Liber Noctis herb harvest, Raphael's planet day, The Magus petition, income talisman) shown at the foot of Elections; CriticalDays in LifeTimes.kt.
- Workshop: WORKSHOP_GROUPS (seven named groups) and a "Find a tool" box.
- tools/gen_mined_items.py now indexes "design_rules" as rules. Mined: THA-0008 Cord Magic, HRB-0006, HRB-0008 Handbook of Incense, Oils and Candles, THA-0025 Buckland, HRB-0003 Cunningham stones, NOR-0025 Blum.
- Audit: /home/claude/audit/audit_after_121.json.

Next:
1. Oracle paintings pack tool (above) when he has generated them; more decks need tables mined first (plant spirits, angel numbers, palmistry, starseed lore: no book read yet).
2. Rite designer, deeper: use the design_rules by topic directly (knot order and words per knot from THA-0008 pp. 59-60 and Buckland pp. 166-167; candle colour, dressing direction and day-by-day moves from HRB-0006/0008 and Buckland pp. 167-171; Buckland's ritual construction pp. 207-209) as structured steps instead of search hits; purpose-to-colour/herb/oil/incense tables as a lookup; two planets in one rite; add natal transits to the chosen planet at each window; save the chosen window to the calendar; perform the composed rite in the working temple step by step.
3. Makers still to build: engraving bench (print any recorded square, seal, pentacle to scale), lamen and name-square with border names, floor circles at full size (print and AR), recipe scaler with a shelf of what is owned, book of hours.
4. Keep closing the audit (list in proj/RULES_AUDIT_2026-12-23.md); then the 5,200 timing rules.
5. Organise the other halls as the Workshop now is (Archive tools, Grimoire).

Open from before:
2. Open faults from the audit: water triplicity lord differs between Talisman.kt and Dignities.kt; releasing Capricorn 27 or 30; talisman windows admit a peregrine planet; ImageMagic RELATION omits the mother; Moon phase names binned two ways; horary radicality against Lilly.
3. More Claude in the app: journal entry reflection, rite briefing before a working, a morning reading written on opening (switch, off by default), prompt caching for long book payloads (check the API documentation first), voice.
4. Mining: Left about 209 in full, 202 in part, about 80,500 pages. Nuctemeron genii are in REF-0004 (about pdf p. 419) and UNC-0048 (about pdf p. 9): read next. Babylonian Star-lore: build the Mul-Apin rising dates and the month and god tables.
5. If the owner made the second Flow pass: take it the same way.
6. Not tried on a phone: the star button's screen picture (PixelCopy), Claude with a real key, the thirty-year seal search speed, the new Tree, Gemini Nano in the reader.

Owner decisions open: Cunningham's stone-water drinks (show as indirect infusion only?); Blum's order and blank rune beside the traditional Futhark; coercive spells in the four new books stay behind "Show flagged workings"; HRB-0008 counts hours from sunset; Buckland knots 6-9 order; Babylonian risings (place and epoch; show the author's reconstructions or not); vowel-planet-note scheme to default to; Circle of the Sun Egyptian dates where table and arithmetic differ; New Year by 18 July or by Sirius; the five likeness pictures; Tree of Life chapter 16 (sexual alchemy) shown or not; coercive conjurations of GDQ-0427; seal pictures cropped from DRM-0021 pp. 94-105 and THA-0013; Nug-Soth and Illuminati ciphers; the ten books of the last round; Abramelin oil; squares 28/3, 28/4.
