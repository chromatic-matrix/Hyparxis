# Feature discovery update, 14 Dec 2026

Sources read: the 13 Dec register (DISCOVERED_FEATURES.md, head and Part 1), the mined records (`/home/claude/archive/mining/records/agent/`, `*.part*` ignored, each `.v3` joined to its base), ROADMAP_2026-12-13.md (tail), AR_OVERLAY_CATALOGUE_2026-12-14.md, and key-word greps of the Kotlin sources under core, ui, astra, arcana, magus and suite.
Notation: `ID#n` = row n (from 0) of that record's `app_features`; `ID ar#n` = row n of its `ar_visuals`. Pages are the record's own page values (pdf = pdf page). Book content is data; no line here tells anyone to perform a rite, and the no-harm clause applies to every rite feature.
Method limit: "built" is judged from file names and key words, not by running the app. Data held only in assets or core.sqlite was not searched, so "no" can mean "not found in Kotlin".

## 1. Counts

- Records scanned: 337 JSON files (9 `.part` files skipped) = 264 books after joining 73 `.v3` re-issues. Records still arrived while I read (SOL-0043 appeared mid-scan; included).
- Records with `app_features`: 25 (ENO-0031, KAB-0015, PGM-0001, -0007, -0008, -0010, -0011, -0013, PLM-DRV-001, -002, SOL-0015, -0035, -0036, -0038, -0040, -0042, -0043, -0050, -0052, -0056, -0062, -0077, -0079, -0080, -0081). One record has `ar_visuals` (PGM-0013). No other record has either field, so no earlier row was missed.
- Feature rows seen: 264 `app_features` + 23 `ar_visuals` = 287. The `.v3` files carry neither field.
- The 13 Dec register cites none of these 25 records (they are newer than its 238). New since the register: 246 of 264 feature rows; 18 restate a register item and are folded in (hour finders PGM-0013#0, SOL-0040#1, SOL-0080#0, SOL-0081#0, PLM-DRV-001#0, PLM-DRV-002#0, PGM-0011#1 = reg #12; Orphic PGM-0001#0, #1 = #28; Olympic SOL-0015#4, SOL-0081#1, SOL-0081#8 = #40; Egyptian days PGM-0011#0, PGM-0008#9, PGM-0013#1 = #49; Atbash KAB-0015#0 = #59; voces PGM-0010#2, #11 = #29).
- Already built: 6 rows fully (KAB-0015#0 and #7 in core/LangTools.kt and Lang.kt; SOL-0040#0 in ui/Workbench.kt SolomonSpiritsScreen; PGM-0011#1 in core/EgyptianDay.kt; SOL-0081#8 in core/OlympicTime.kt; SOL-0080#0 in magus Hours.kt), 69 rows partly, 189 rows not found.
- AR: 23 rows, all PGM-0013; the AR catalogue names only 2 of them (as idea 3) and the AR studio draws none; the studio's circle of art, Heptameron circle, quarters, Tree, kameas and candle cards (suite/ArCircle.kt, core/ArSpace.kt) are the existing base.
- Merged duplicates across books: the 30 entries in section 2 cite 136 rows by number.

## 2. Build next (30 best new features not yet built, ranked)

Each line: name - what the owner gets | records (pages) | data ready | effort | value | built.

1. **Liber Resh sun-station reminders** - dawn, noon, sunset, midnight alerts with the facing direction, the PD adoration text, god-form and sign for that station | SOL-0077#3 (247-249) | yes | S | H | no (no Kotlin file names it; Notify.kt and HourTileService.kt give the hooks)
2. **Per-rite election finder from each book's own rule** - "may I do this rite now / next valid window", rules such as waxing day 2/4/6, Moon sign Taurus/Virgo/Scorpio/Aquarius, Thursday hour, 11 pm-2 am | SOL-0079#1 (130-133, 141-187), SOL-0062#0 (57, 103-115, 129-136), SOL-0050#1 (28-36), SOL-0036#1 (104-142), PGM-0010#9 (132-137), PGM-0010#13 (pdf 195-315), PGM-0007#4 (162-166, 350-355), PLM-DRV-002#1 (6-7), ENO-0031#0 (pdf 82-83, 125), SOL-0035#10 (14, 39, 111, 119) | yes | M | H | partly (core/RitualTiming.kt and Elections.kt score generally; Talisman.kt holds Warnock's rule only)
3. **Back-planner from an elected date** - give the working date, get the purification, fast, circle-making, consecration sessions and daily prayer counts counted back | SOL-0015#7 (54-57, 83, 138-143, 207-209), PGM-0013#7 (196-201), SOL-0081#6 (64-67), PGM-0010#9 (132-137), PGM-0007#4 (162-166) | yes | M | H | no (core/LongOperation.kt only counts forward; register #24 not found built)
4. **Raziel 72-angel paths: images, power search, request composer** - one-line and five-part request, search 382 powers by need, angel images in order, number concordance with collisions flagged | SOL-0052#0 (11-14, 23-95), #1 (23-95), #2 (11, 17-18), #3 (3-4, 24-95), #7 (23-95) | yes | M | H | partly (core/Shem.kt has the quinance only)
5. **More long-operation templates** - Jinn 90-day binding with reset-to-day-1 rule, Khoiak corn mummy day plan, Great Bear 3-day purity then midnight, Bornless 1-4 per day over 1-4 months, five-ritual month ramp | SOL-0036#7 (209-212), PGM-0007#5 (288-291), PGM-0010#3 (65-69), SOL-0077#9 (250-256), SOL-0077#2 (36), SOL-0050#2 (36-39) | yes | S | H | partly (LongOperation.kt has 6 templates: abramelin6, novena, cyprian30, cyprian48, solomon9, lunar)
6. **Step-level hazard and substitute badges with a safe-mode switch** - each rite step shows toxic, animal-harm or fire flags and the book's substitute; baneful rites hidden until unlocked | SOL-0035#11 (throughout), SOL-0050#10 (17-60), SOL-0080#4 (whole), SOL-0081#4 (41-46), SOL-0038#7 (57, 77), SOL-0079#7 (62-185), PGM-0013#5 (237-248), PLM-DRV-002#4 (15-16), PGM-0001#2 (16, 26-136) | yes | M | H | partly (ui/Herbal.kt toxicity marks; core/RitualTaxonomy.kt baneful category)
7. **Aftercare and rest-timer guard** - after a rite start the book's rest timers (24 h to 3 moons), warning-sign checklist and reset rites; 30-day rest for new tools | SOL-0036#6 (14-15, 111, 124, 131, 138), SOL-0077#1 (151-175), SOL-0077#12 (128-137) | yes | S | H | no
8. **Cross-source planetary table comparator** - one table per planet joining angel, intelligence, spirit, metal, ink, incense, stone across books with disagreements flagged, never merged | SOL-0081#5 (52-53, 63-69), PGM-0013#12 (312-339), SOL-0040#5 (54), SOL-0050#4 (27), PLM-DRV-001#8 (4-18), SOL-0015#9 (40-42, 50-53) | yes | M | H | partly (ui/Tongues.kt planet names only)
9. **Name-number toolkit additions** - received spirit name to Hebrew to divine-name match; Abracadabra triangle and isopsephy check; 36 x Yod = 360; Democritus life/death sphere; God-names table | SOL-0015#5 (134-135, 157-159, 177-184, 214-215), SOL-0050#5 (28, 45), SOL-0042#5 (28-29), PGM-0010#7 (140-141), SOL-0038#4 (59), SOL-0077#7 (238-241) | yes | S | M | partly (Lang.kt, LangTools.kt compute values)
10. **Qabalah study cards: seven heavens and palaces, Metatron, Four Worlds, El Adon, breastplate stones** | KAB-0015#9 (345, 351, 364-366), #14 (526-529), #3 (230-231, 279-280, 299-300), #6 (231-233), #8 (320-321) | yes | S | H | partly (core/Tree.kt, Skinner.kt tables, no cards)
11. **Circle gallery with triangle and vessel placement** - 40 circles by source and purpose, triangle 2 ft off and 3 ft over, seasonal outer band, Byzantine and Key circles, tau-cross sizing | SOL-0042#1 (3-68), #3 (26-27), #8 (59), SOL-0015#1 (80-86), PGM-0013#3 (211-225), ENO-0031#5 (pdf 88-89, 111) | partly (many figures "not transcribed" in AR catalogue) | M | H | partly (core/HeptameronCircle.kt, ui/CircleOfArt.kt)
12. **Four Kings and Bishops compass, forty winds, direction hierarchy** - facing-aware compass of rulers, kings, bishops, councillors, winds and Heptameron day wind | SOL-0062#1 (57, 165-174), SOL-0015#6 (19-24, 129-131), #9 (40-42, 50-53), SOL-0042#2 | yes | M | M | no (suite/Workshop.kt shows winds for the day only)
13. **Planetary Gate rites with seal-contemplation timer** - Jupiter and Moon gate players, hymn follow mode, lamen card, talisman-bag checklist | PLM-DRV-001#1 (10-17), #2 (15), #3 (12-13), #4 (18), #7 (16-17), PLM-DRV-002#2 (8-14), #3 (13), #4 (15-16), #7 (13-14) | yes | S | M | partly (ui/RitualPlayer.kt; Orphic hymn table in core/CoreDb.kt)
14. **Spirit-working ledger** - contract clauses, offering schedule with make-up rule, task deadline, session record sheet, identity tests, licence given | SOL-0015#8 (105-113), #11 (132-136), SOL-0052#5 (19), SOL-0035#9 (33-35, 82-86), SOL-0062#7 (144-149, 176-177) | yes | M | M | no (PracticeLog.kt keeps results and follow-ups only)
15. **Planetary talisman and ring workshop with next qualifying moment** - metal, plate, number, figure, constellation, stone, perfume; countdown to the next fitting moment; engraved-gem deck | SOL-0080#1 (29-48), #6 (70-72, 98), SOL-0040#2 (200, 209-213), SOL-0015#3 (58-72, 185-205), SOL-0077#1 (151-175) | yes | M | H | partly (core/Talisman.kt, ui/TalismanScreen.kt)
16. **Egyptian lunar ritual year** - 13 lunar months from the late-July new moon, lunar-day god and letter, Beautiful Feast date, Table 11 unsuitable days | PGM-0007#0 (247-362), #1 (86, 179, 331, 354, 376), PGM-0008#1 (94, 100, 119), PGM-0013#1 (190-195) | yes | M | M | partly (core/EgyptianDay.kt: Heka civil days only)
17. **Book of Gates night watch** - sunset to sunrise divided in 12, gate, guardian and refrain per night hour | PGM-0007#10 (229-246) | partly (prose arrangement) | S | M | no (EgyptianDay.HOUR_GODS is day hours only)
18. **Orphic hymn edition comparison and incense totals** - three editions side by side, incense lines, shopping total with substitutes | PGM-0001#3 (29-136), #2 (16, 26-136), #4 (19-21, 23-136), PLM-DRV-001#2 (15) | yes | S | M | partly (CoreDb hymns: fum_dunn, fum_taylor)
19. **Lucid-dream and incubation routine with dream journal** - pre-sleep checklist, threshold bridge, reality checks, omen lookup | SOL-0043#5 (83-84), PGM-0011#8 (197-199), PGM-0001#9 (113, 133-135, 289-290, 330) | yes | S | M | no (no Kotlin file names it)
20. **Rite-frame auditor and invocation composer** - audit a user-written rite against the five-stage and seven-stage frames; flag missing oath, confession, intermediary, sacrament before licence | SOL-0081#7 (80-93), SOL-0038#6 (52-53), #3 (19, 43), SOL-0052#2 (11) | yes | S | M | partly (core/RitualCompleteness.kt scores library rites only)
21. **Spirit-session script player with role tracks** - conjuror, skryer, scribe, guard; circuit counter; spoken-slot anchors; safety switches | SOL-0015#0 (114-137, 160-176, 216-217), #10 (94-99), ENO-0031#2 (pdf 99-103, 141-145), SOL-0062#2 (26-177), SOL-0038#0 (19-97), SOL-0081#3 (15-18, 49-56) | partly (words PD only in some) | L | M | partly (ui/RitualPlayer.kt)
22. **Egyptian rite builders** - 20-slot general ritual, Opening of the Mouth with daily-service tracker, Great Litany of Ra 75 forms, Heka 9-step player | PGM-0008#2 (194-267), #3 (268-305), #4 (58-80, 83), PGM-0011#2 (122, 153-154, 183-187) | yes | L | M | partly (RitualPlayer.kt generic)
23. **Egyptian deity cards, sau amulet catalogue and offering lookup** | PGM-0011#3 (35-83), #10 (125-129, 189-196), #9 (143-150, 152, 180), PGM-0008#5 (16-17, 29-50, 207-213, 283-287) | yes | M | M | no
24. **PGM formulary toolkit** - GEMF to PGM concordance, recipe-class filter, coded-ingredient decoder, brazier lookup, materia glossary, rite-type explorer | PGM-0010#0 (7-17), #1 (9-17), #8 (146-151), #12 (pdf 177), #14, PGM-0013#13 (337-338), #10 (387-410) | yes | M | M | partly (ui/Workbench.kt voces)
25. **Goal triage and goal-stack planner** - what worries you most, rite order by the book's sequence, mundane actions beside rites | SOL-0079#6 (191-199), SOL-0052#6 (20-21) | yes | S | M | no
26. **Folk-feast calendar overlay** - St John's eve, 26 September, eves of saints, sign-ingress operations | SOL-0050#3 (14, 21, 41, 48-50, 56), SOL-0080#7 (13, 19, 23, 28, 67-68, 81) | yes | S | M | no (ChartLore.kt mentions only)
27. **Evil-eye, house and storm protection, Havdalah player, incantation analyser** | KAB-0015#1 (254-259), #10 (357-359), #11 (393-398), SOL-0050#6 (11-19, 49) | yes | M | M | partly (ui/Praesidium.kt covers REF-0016 only)
28. **Qliphothic gate and demon lookup, dark-rim elders, gateway builder, chant counter** | SOL-0035#0 (15, 23), #8 (56-67), #6 (114-121), #7 (19-22, 81-82), #1 (13-17, 70-73) | yes | M | M | partly (ui/Portals.kt, core/Shem.kt mention Qliphoth)
29. **Jinn and Arabic-formula study suite** - tribe, element and incense matcher, hidden-names deck, sigil gallery, phonetic trainer, tribes atlas | SOL-0036#3 (35-43, 87-90), #4 (61, 63), #8 (50-51, 65, 69-70), #10 (153, 195-197, 219-220), #11, SOL-0040#4 (112-115) | yes | M | M | no
30. **Source-type guard for the library** - fiction/game type excluded from correspondence lookups by default; misfile detector at ingest | SOL-0056#0 (1-3, 43, 263), #1 (263), #2 (9-42, 164-169) | partly | S | L | no (only ThemePacks.kt mentions fiction, unrelated)

## 3. New AR overlays from the books (20 of the 23 ar_visuals rows; all PGM-0013, none built)

Format: what to draw - size - placement | page | exact words in the record. Not taken: ar#16 (beggar statue), ar#19 (Pitys images), ar#21 (bottle seal, duplicate of ar#12).

1. Triangle of Art outside the circle, Primeumaton, Anaphaxeton, Tetragrammaton on its sides, Michael around it - 1 m per side - floor, on the spirit's side | PGM-0013 ar#8 p230-231 | names yes
2. Four-quarter vowel square, A east, EE north, OOOOO earth, YYYYYY air, WWWWWWW sky, glowing in turn - 1.5 m - floor | ar#0 p167-168 | letters yes (HHH/IIII noted as corrected)
3. Four Demon King figures (bear, bird, uraeus, armoured with snakes) - 1 m tall at 3 m - cardinal points | ar#1 p170-175 | no names
4. Byzantine circle 1: pentagram for the boy skryer, double square, double circle, gates | ar#3 p211-213 - 2 m - floor, water pot on stone | Iabaa, Morasa, Mpaoth, Adonai, Sabaoth, Todas, Amath, Tetragrammaton yes
5. Byzantine circle 2: double circle, South entrance, two squares, four braziers, knife at exit | ar#2 p213-214 - 2.5 m - floor | Malea, Anaeliel, Kephares Askoune, Mpakalon, topos didaskalou yes
6. Byzantine circle 3: circle in square, four censers, North pentagram | ar#4 p214-215 - 2 m - floor | Partheon, Ana, Adona, Elion, Aglaa, Tetragrammaton, Ousioukhon yes
7. Key of Solomon three-ring circle with corner pots and north seal; Maphteah circle | ar#5 p216-218 - 2.5 m - floor | partly (Tetragrammaton, "Via Itmon"; ring text not given)
8. Ouroboros circle with a rigid second snake | ar#6 p205-207 - 2 m - floor | no text needed
9. Brass vessel on three legs, Seal of Solomon on its mouth, placed where the triangle would stand | ar#9 p235-236 - 40 cm - floor | no (the 72 names are not in the row)
10. Hygromanteia circle with bottle, coin, magnet, candles, oath book | ar#22 p370 - 3 m - floor | no
11. Treasure circle with sword-drawn line, triangle and exit route | ar#20 p355-356 - 3 m - floor | no
12. Tripod shrine: censer over engraved lamella, laurel Apollo figure, water beaker, character on floor | ar#14 p292 - 1.5 m - floor | no
13. Table of Evocation: small circle, black-handled knife standing in it, two candles, two burners, peeled fruit, canopy | ar#13 p293-294 - 1 m square - table | no
14. Magician figure with sword and leaf-bearing wand | ar#15 p298-299 - life size 1.7 m - around the operator | no
15. Garments and crown: linen with sigils, parchment crown Pantokrator or YHVH, Adonai, El, Elohim | ar#17 p314-317 - life size - around the operator | names yes
16. Solomon's ring bezels (hexagram, pentagram, Greek legend) and Goetia disk at face height | ar#18 p322-324 - 10 cm - held at face | legend not given
17. Hygromanteia lamen: box with ten seals and five pentagrams; 24 circular seals | ar#11 p245 - 20 cm - chest | no
18. Secret Seal of Solomon over a spirit-bottle mouth | ar#12 p263-264 - 8 cm - table | no
19. Ouroboros phylactery with names inside, wing-shaped amulet text | ar#10 p239, 248 - 10 cm - chest or table | no
20. Key and Heptameron: Demon King (for example Varcan Rex, Sunday) in the east of the existing Heptameron floor circle | ar#7 p222-225 - 2 m - floor | partly (the circle itself is built in suite/ArCircle.kt)

Overlay hints from `app_features` for the same studio: direction names Oriens/Meridies/Occidens/Septentrio on the circle (SOL-0042#2), altar layout 2 ft by 1 ft with 6 ft clear space (SOL-0079#5 p109-125), Great Bear "gate" pointer (PGM-0007#3 p17-20, 81), astral temple officer plan (SOL-0077#5 p20, figures 29 and 32).

## 4. Upgrades to things already built (20)

1. PracticeLog / PracticeLogScreen: add a sealed intent page and next-day, week and month comparison (SOL-0077#10 p18, 27-28, 142); 48-hour follow-up (SOL-0036#5 p47, 213-216); a repetition plan fixed at logging (SOL-0052#4 p14, 21).
2. ui/RitualPlayer.kt: breath presets 4-4-8, 6-3-9, 5-3-7 and silence timers (SOL-0036#0 p50-51, 65); role tracks and a seven-circuit counter (SOL-0015#0 p114-137); half-closed-eye seal timer (PLM-DRV-001#7 p16-17).
3. core/LongOperation.kt: missed-day reset (SOL-0036#7 p209-212); "fast starts the day after the planet's day" (SOL-0081#6 p64-67); show the start-rule ambiguity of the Cyprian novena (SOL-0050#0 p21-26, 68-69).
4. core/OlympicTime.kt: add provinces, legions x 490, hierarchy and the 182/196 province discrepancy (SOL-0015#4 p43-50, 154; SOL-0081#1 p40-41, 52-53).
5. ui/HeptameronCircleScreen.kt: add outer-angle names, four pentagons, seasonal band and the ratio drawing (SOL-0042#0 p29-30; SOL-0015#1 p80-86); Demon King in the east (PGM-0013 ar#7 p222-225).
6. core/SquareCheck.kt: show each book's printed square beside the classical one and mark differing cells (SOL-0080#2 p29-48; SOL-0081#2 p10).
7. core/EgyptianDay.kt: add festival, auspice and "no magic" marks (PGM-0011#0 p157-172), Table 11 unsuitable days (PGM-0013#1 p190-195), lunar-day gods (PGM-0007#1 p86, 179).
8. core/EgyptianLunar: schedule the Great Recitation evenings for a list of the beloved dead with alerts (PGM-0008#0 p121, 124, 126).
9. core/Talisman.kt and Elections.kt: add the Moon-sign filter (Taurus, Virgo, Scorpio, Aquarius; Pisces in PGM-0010#9 p132-137) and 14 days x 3 sessions (PGM-0007#4 p162-166); waxing/waning intent filter (PLM-DRV-002#1 p6-7).
10. ui/Scrying.kt: bowl-divination set-up by kind of being (PGM-0007#9 p259-260, 310-316); lamp/vessel run-sheet (PGM-0010#10 pdf 169-273); skryer and scribe drills (SOL-0015#10 p94-99).
11. arcana/Materia.kt: Kyphi versions (PGM-0011#7 p133-142), gnome perfumes by weekday (SOL-0080#3 p53-55), Olympic perfumes with substitutes (SOL-0081#4 p41-46), PGM code names (PGM-0010#8 p146-151).
12. ui/Visions.kt pose library: add dua, nis, henu (PGM-0008#8 p27-43, 100, 206; PGM-0011#5 p111-118) and the heptagram vowel stations (PGM-0007#2 p120-132).
13. suite/ArCircle.kt: triangle two feet off, three feet over (SOL-0042#3 p26-27) as a layer; see section 3.
14. core/Study.kt decks: Great Litany forms (PGM-0008#4 p58-80), god-forms (SOL-0077#6 p242-246), angel image order (SOL-0052#7 p23-95), quarter names per rite (SOL-0077#4 p36-60), numbers and colours (PGM-0011#11 p89-96, 158).
15. core/RitualCompleteness.kt: check oath, confession and intermediary invocation (SOL-0081#7 p80-93) and sacrament before licence (SOL-0038#3 p19, 43).
16. ui/GoetiaConcordance.kt: add the Vassago, Agares, Padiel bond variants (SOL-0062#7 p144-149, 176-177) and the revealing/treasure filter (SOL-0042#4 p50).
17. core/PromptPack.kt and ui/PromptShare.kt: prompt-as-ritual and few-shot builders (SOL-0043#0 p46-70; #3 p71-75, 85-91); rhyme-scheme checker for spells (SOL-0043#1 p64-67).
18. arcana/TarotSession.kt: three-pass card notebook with timed gaze (SOL-0077#11 p183-189).
19. ui/Florilegium.kt: per-hymn incense line, substitute and closing petition in the guided view (PGM-0001#0 p26-136).
20. ui/SpellbookScreen (Spellbook.kt): recipe-class filter with consent warning for baneful classes (PGM-0010#1 p9-17).

## 5. Gaps and weak spots (12)

1. Hazard, substitute and ethics flags exist in many records (SOL-0035#11, SOL-0050#10, SOL-0080#4, SOL-0079#7, PGM-0013#5) but the app shows them per herb and per category, not per rite step.
2. No aftercare: rest timers and reset rites after a working (SOL-0036#6 p14-15, 111; SOL-0077#1 p151-175).
3. No dismissal library: the licence to depart is only checked, not offered (PGM-0013#14 p285-289; SOL-0038#3 p19, 43; SOL-0015#0 p132-136).
4. Rite election is a general score; each book's own "best time" row is not used (SOL-0079#1, SOL-0062#0, SOL-0050#1, SOL-0036#1).
5. Preparation is counted forward only; no purity and fasting back-planner (PGM-0013#7 p196-201; SOL-0015#7 p54-57).
6. No record of spirit relations: contracts, offerings owed, tests of identity (SOL-0015#8, #11; SOL-0052#5; SOL-0062#7).
7. Night hours thin outside the Heptameron: gates, Venus night hours 3 and 10, 11 pm-2 am vigils (PGM-0007#10 p229-246; ENO-0031#0 pdf 82-83; SOL-0062#3 p108, 113-115).
8. No tool inventory and consecration or rest tracker (PGM-0013#11 p290-332; SOL-0077#12 p128-137; PLM-DRV-001#4 p18); no inventory word in the Kotlin sources.
9. Visualisation of the body: tap-a-part maps for gods and currents are missing; Visions covers Golden Dawn poses only (PGM-0007#8 p279-280; PGM-0008#6 p191-193; SOL-0035#3 p46-53).
10. Jewish folk and protective practice thin: evil eye, Havdalah, Tzitzit, seven heavens (KAB-0015#1, #5, #9, #10).
11. Non-Hermetic traditions not at all: jinn and Arabic formula study (SOL-0036, SOL-0040#4), Egyptian deities and amulets (PGM-0011#3, #10).
12. No guard against fiction or game books in correspondence lookups (SOL-0056#2 p9-42, 164-169); the record itself says that content was not recorded.
