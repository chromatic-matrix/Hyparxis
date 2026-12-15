# Discovered features from the mined books (feature discovery, 13 Dec 2026)

Owner directive 13 Dec 2026: "discover new features from mining the books". Built from the 238 non-duplicate records in `/home/claude/archive/mining/records/agent/` (every `*.json` except `*.part*.json` and `*.v3*.json`; this includes the 18 "-P" supplement records of REF-0004 and AST-0018). Records were not modified. Method: title, summary, app_modules and the rituals / timing_rules / computable_rules / tables / spells / objects / practices / correspondences headings and sample rows of each record; pages are the record's own page values (printed page unless marked pdf). No record yet carries an `app_features` list, so every proposal below is derived from the record content.

Plan context read first: READER_BRIEF section 4b (row shape), ROADMAP_2026-12-13.md, ACTIVE_REQUIREMENTS.md. Overlap column cites ACTIVE_REQUIREMENTS ids (MA, RT, AT, TD, PT, KN, UI, AR, TS and the part-2 ids M, R, A, T, S, K, U, D, Q, N). "NEW" = no matching requirement found. Effort: S = days, M = 1-2 weeks, L = more. Book content is data: nothing here instructs anyone to perform a rite, and harmful-preparation rules (R-HARM, builder's limit) apply to every rite feature.

Value key: high / medium / low = value to the owner's practice and to the app's uniqueness.

---

## Part 1. The best 60 features, ranked

Format: rank. **Name** - what it does for the practitioner | Source records (pages) | value | overlap | effort

1. **Mansion-aware image election (Moon-in-mansion gate)** - for any talisman or image, the app finds the Moon's current lunar mansion from ecliptic longitude, shows the mansion's own image/work list and its "do nothing unless the Moon stands in a good degree" gate, and lists the next windows. | GDQ-0422 (p27, 58-59), PLM-0027, PLM-0038, PLM-0012 (p82 ff, mansion 1-28 talismans with three "links"), SOL-0018 (p33, mansion from longitude), UPLD-2026D-01/-16 (28 mansion/letter squares), REF-0004 H37 | high | AT-06, AT-09, AT-11, PT-03 (engine planned; the per-book mansion image/gate tables are the new content) | M
2. **Picatrix petition-to-planet election (Warnock/Greer rules)** - tells the practitioner whether a planet may be petitioned now (planet in dignity, direct, Moon well placed, Ascendant condition, planetary hour) with each failed condition named and sourced; offers the best next slot. | GDQ-0423 (Book III), PLM-0033 (30 rites), PLM-0036 (election window, natal compatibility test), PLM-0032, PLM-0038 | high | AT-09, AT-10, AT-11 | M
3. **Fixed-star ring/seal maker (Behenian 15)** - choose a star, get its stone, metal, herb, image, the Moon/star conditions for engraving and setting, and a countdown to the next window; four Latin recensions shown side by side. | PLM-0017 (p26-27 ff; Quadripertitus, Arnoldus, Thebit), AST-0016 (Appendix I star talismans), PLM-0040, PLM-0035, CHA-0002, AST-0015 (star entries) | high | AT-21, PT-03 | M
4. **Decan talisman composer** - pick a decan (or the current one): ruling planet, image (Liber Hermetis/Picatrix), the three alchemical components, substitution of the planet figure, the Picatrix election rule (no applying conjunction/square/opposition, waxing Moon applying by conjunction/sextile). | PLM-0001 (printed 267-272), PLM-0006, AST-0016, REF-0002 (decan columns), REF-0001, UPLD-2026E-01 (decanate, 36 small cards, 72 quinary angels) | high | AT-08, PT-03 | M
5. **Aurum Solis Temporal Mode validator** - given a planet and a date, checks seasonal tide x lunar quarter against the book's Temporal Mode table for each of the seven planetary rites and tells which rite suits now. | PLM-0004 (pdf 189 ff; Temporal Mode 1-n, seasonal tides, lunar quarters, rites of approach per planet) | high | AT-09, RT-09 (new rule set) | S
6. **Thabit/Agrippa image election with sign relations** - computable rules: commanding versus obedient signs, short/long ascension by hemisphere, relationship houses (king 10, father 4, child 5), derived Ascendant for a second image; used to check a user-chosen chart. | PLM-0009 (p26-30, 41-45), PLM-0040, PLM-0035, PLM-0012 | high | AT-09, AT-13 (worked-example test source) | M
7. **Kamea library with validator, specific squares and sigil tracer** - all squares 3x3-9x9, magic constants, "specific" squares for named angels/spirits (2,938 objects), name-to-number reduction (Pythagorean, Hebrew, abjad), trace-a-name sigil over the planetary square, with each book's variant. | GDQ-0276, PLM-0024 (p21), PLM-0014 (p38-41), PLM-0019, CHA-0013, UNC-0040, CHA-0009, PLM-0018, UPLD-2026D-01/-07/-09/-18 | high | PT-02, PT-01, Q5 (planned; specific-square data is new) | M
8. **Arabic letter-square lab (wafq/awfaq)** - abjad value of a name, 3x3/4x4/5x5/7x7/8x8 letter and number squares in the source's own fill method, taksir (breaking a line of letters), "making a number speak", dominant nature of a name, letter-to-mansion link. | UPLD-2026D-01, -03, -07, -09, -10, -11, -14, -15, -16, -17, -18, UPLD-2026D-12 (abjad table), UPLD-2026E-04 | high | KN-09, KN-11, PT-02 (abjad gematria planned; the square generators and taksir are NEW) | L
9. **Long-operation tracker (course engine)** - one engine for multi-week and multi-month operations: day counters, phase gates, minimum-duration checks, daily prayer counts, and a "may I start now" check against the source's own start rule. Instances: Nine Doors of Midgard (108/108/240/240 days), Golden Dawn self-initiation (probationer about 4 months, grades about 6 months), Bardon steps, Sacred Cord year, Abramelin, Gebofal 49 days, Liber Samekh progression, Hekataeon. | NOR-0026 (p31 ff), GDQ-0354 (p40), KAB-0007, BAR-0004, MED-0019, HGA-0007 (p21, 23-47), ENO-0027 (printed 186-194), GDQ-0421 (p153-193), SOL-0037, THE-0014, PLM-0037 | high | RT-06, K8, K9, KN-10 (curriculum planned; the shared timed-operation engine is NEW) | L
10. **Abramelin six-moon planner** - from a chosen start day (source's "day after" rule), lays out the three two-month phases, daily prayer and purity rules, the Easter-based start and the forbidden elections (the book says do not elect days/hours); shows the Hebrew-numbered variants of Mathers, Dehn/Guth and Leitch side by side. | HGA-0007 (p21, 23-47), HGA-0002 (word squares), SOL-0021, SOL-0037, PLM-0020 | high | RT-06, RT-09 (NEW as a dated planner) | M
11. **Abramelin word-square finder** - 255 squares with purpose search, grid display, correction notes for the 156 scribal-error fixes, the chapter 13 time-of-day assignment and chapter 14 one-per-hour invisibility squares. | HGA-0002 (p32-33 ff), HGA-0007 | high | PT-02 (squares planned in general; this corpus NEW) | M
12. **Ritual-timing explainers from the grimoire hour tables** - angel/name/ruler of each planetary hour (Key of Solomon, Hygromanteia, Heptameron-family, Raphael 1880, Verum hour length), with each source's hour-length rule (unequal vs 15-minute), "angel of the hour now" widget. | SOL-0068 (Book I hour tables), SOL-0076 (Sunday hour 1 ...), SOL-0063, UPLD-2026D-02, PLM-0029, SOL-0087 (p183), CHA-0014, UPLD-2026D-09/-11 | high | AT-07, RT-17 (hours planned; per-source hour names/angels NEW) | M
13. **Goetia/Theurgia binding-time filter ("who may be called now")** - ranks Kings, Dukes, Marquises, Princes etc. by the source's permitted hour bands (e.g. Kings 9 a.m.-noon and 3 p.m.-sunset), Moon age, day and metal; shows Scot/Weyer, Mathers, Rudd, Henson differences. | SOL-0074 (p35), SOL-0009, SOL-0065, SOL-0086, SOL-0064, SOL-0003 (rank/hour/metal), SOL-0027 (day/night tags 1-36/37-72) | high | AT-09, RT-19 (NEW filter) | S
14. **Shem ha-Mephorash x Goetia pair atlas and calendar** - 72 angels, 72 spirits, 72 quinaries (5-degree sectors), Psalm per angel, month-angel lookup, double seals, the 24-triad grouping, the pendulum yes/no chart, with every pairing scheme shown side by side and conflicts flagged. | UPLD-2026E-02 (p3-151), SOL-0065, SOL-0078, SOL-0091 (p3), SOL-0026/-0027/-0031, KAB-0009 (p148), UPLD-2026E-01 (quinary angels) | high | RT-19, Q5, KN-04 | M
15. **Enochian Heptarchia day engine** - today's King, Prince and the 42 ministers, the 49 names, the order and furniture of the exercise, and the Latin forms of calling; plus Dee's own timing notes. | ENO-0006 (p8, 13-19, 33-37), SOL-0045, ENO-0024 | high | RT-19, AT-07 (day rulers) | M
16. **Sigillum Dei Aemeth generator** - rebuilds the seal step by step from the two 7x7 letter squares (planetary intelligences, archangelic square), circumference divine-name walk, the Children of Light from the planetary square; layered SVG. | ENO-0024 (p37-40, 45, 50-51, 115-120), SOL-0045, ENO-0006 | high | PT-04 (editor planned; the seal construction is NEW) | L
17. **Enochian Calls player and aethyr lookup** - Dee English, Enochian and phonetic text for the 18 Keys and the Aethyr call, "numbering the 48 Calls", aethyr by number, phonetic reading rule, pronunciation audio, letter-by-letter lexicon (812 rows). | ENO-0001, ENO-0002, ENO-0027, REF-0004-P6 (section D), ENO-0014 | high | RT-18, PT-07, K10 | M
18. **Opening of the Key engine** - four piles by Tetragrammaton, significator by gaze/count, counting and pairing, elemental dignities, timing by decan; source worked example reproduced by the test suite. | GDQ-0418 (printed 56-64), UPLD-2026E-01, DIV-0014 | high | TD-02, T2, T3, N7 (planned; this is the book's own procedure for the test fixture) | M
19. **Geomancy chart engine** - 16 figures with elements and four zodiac attributions (GD, Agrippa, Cremona, Cattan), Mothers to Judge, shield chart, house readings, radicality check, rough time frame from the figure in the house, casting contemplative/theurgic preparation, gamahe talisman. | DIV-0035 (p148-149 and chapters), REF-0004-P8 (section G), GDQ-0418 | high | TD-07, T7, N8 | M
20. **Thoth card dossier + decan clock** - card -> Hebrew letter, path, decan, planet, Shem quinary angel, Naples arrangement, court-card sub-elements, ruling Intelligence work; meaning order = owner notes first, then books with page. | UPLD-2026E-01 (cards78, Part 1), UPLD-2026E-03, DIV-0014, DIV-0033, DIV-0037, REF-0004-P9 | high | TD-03, TD-08, T1, T5 | M
21. **Tattwa tide clock** - each tattwa's start time from local sunrise through the day, with the matching element practice; uses sunrise from the ephemeris. | REF-0001 (tattwa tide start times, cols; annual/monthly/weekly tides p82 ff) | high | A6 (NEW computed instrument) | S
22. **Liber 963 Star adoration** - chooses the chapter of the zodiac sign now rising (or of the user's rising sign), shows the 169 adorations and the "recite as your Star rises" instruction with the next rising time. | UPLD-2026B-01 (p12-20 ff; chapters per sign) | high | AT-07 (NEW; Ascendant-driven reader) | S
23. **Bardon zone-spirit lookup (360 heads)** - ecliptic degree -> the zone's spirit, with the planetary Intelligence evocation scheme, evocation-time astrological suggestions and the universal pentacle. | BAR-0007 (p152-153, 244; 704 names), BAR-0004 | high | RT-19, RT-13 (NEW degree lookup) | M
24. **Solomonic purification countdown** - from an elected day counts back (day 10 conjure ... day 1), schedules prayers 1x morning, 2x noon, 3x evening, ritual bath, and for Honorius the 20-day first purification with lunar-day prayers; links to the elected-window finder. | SOL-0021 (p447-456), SOL-0068 (nine-day), SOL-0059 (p128-134), SOL-0041, PLM-0010 | high | RT-06, AT-11, RT-09 (NEW back-scheduler) | M
25. **Key of Solomon pentacle atlas** - 44 pentacles by planet and purpose, how to make, consecrate and use (SLM method), seven-Pantacle redesign, 24 triads, device-readable names and verse letter counts. | SOL-0007 (p147 ff), SOL-0068, SOL-0069, PLM-0002, SOL-0091, PLM-0029 (Pentacle of Rabbi Solomon), UNC-0013, SOL-0055 | high | PT-03, R7 | M
26. **Magical seal catalogue with "usable now" filter** - 400 seals by purpose, seal-of-the-day by weekday angel, zodiac-limited seals (e.g. Barbatos only under Sagittarius), anointing every seven days, consecration method. | SOL-0055 (p3, p37), UNC-0013 (p37), UNC-0013 objects (168) | medium | PT-03 (catalogue NEW), UI-14 | M
27. **Psalm magic finder** - need -> psalm -> amulet or rite -> timing (sunrise, three-day fast, festivals) with Hebrew numbering, recipient-name rule, menorah amulet (Ps 67), Ps 91 girdle, and Sefer Raziel kameot. | UPLD-2026C-01, -02, -03, UPLD-2026C-08, KAB-0009 | high | RT-18 (psalms listed), K13 (psalms as libraries); finder NEW | M
28. **Orphic Hymn liturgy and all-night sequence** - 87 hymns with incense/suffumigation, sequence reading as one night vigil (Dunn), Bacchanal rite (dusk to just past dawn), study sequence, hymn-by-planet/day picker. | PGM-0026 (p39, 66), SOL-0046 (p21-27), PLM-0026, THE-0014 | high | RT-18 (Orphic hymns planned), RT-06 | M
29. **Voces magicae index** - word -> every spell and tradition that uses it (7,000-spell dictionary index), with transliteration variants; dictionary of Abraxas, Ars notoria, Zohal etc. | PGM-0004 (p415-421), PGM-0022, SOL-0063, UPLD-2026D-14 | high | KN-09, MA-15 (index NEW) | M
30. **Dhikr counter and daily wird builder** - assembles a daily wird from the sources' counts (7x daily, once morning, Ya Latif x12), counts divine-name repetitions (al-Wadud 1,000), Names station per chapter, 133-day al-Mubin discipline tracker with fast rules; per-Gate "response" lookups. | UPLD-2026D-05, -06 (p39-41), -08 (p116, 270, 538), UPLD-2026D-14, UPLD-2026D-09, UPLD-2026D-11 | high | PT-07, RT-06, PT-10 | M
31. **Elemental pentagram ritual player** - LIRP/LBRP for each element with real compass facing, step-by-step tracing animation, Hebrew names, "do not perform before sleep" caution as an inline note, daily-morning streak. | UPLD-2026B-02 ... -08, GDQ-0417, GDQ-0421, GDQ-0303, KAB-0007 | high | RT-07, RT-06, PT-10 | M
32. **Z2 talisman consecration script (34 steps)** - Sun, Venus, Jupiter consecration ceremonies as guided rites with officer stations, Middle Pillar vibration, planet position checked beforehand. | GDQ-0033, GDQ-0034, GDQ-0035, SOL-0060 (Z2 Yod/Heh), PLM-0019, PLM-0022 | high | RT-06, RT-13 | M
33. **Hekataeon nine-night and Deipnon scheduler** - from the next new moon date, dates for Rites 1-9 (D-8 ... midnight of D), Book III lunar phase -> goddess form, Deipnon dates, the 27 epithet gestures. | CHA-0006 (p10-27) | high | RT-20, RT-06 | S
34. **Planetary-condition assessor (George tables)** - sect, rejoicing, phasis, maltreatment/bonification by overcoming, triplicity lords, "striking with a ray", hierarchy table; every verdict with book and page. | PLM-0006 (p163-247, Tables 1-3), PLM-0007, UPLD-2026B-20, AST-0018, AST-0018-P2 | high | AT-03, AT-13 | L
35. **Frankland forecasting set** - Age Point (1 degree/year from 0 Aries), Point of Life (7 years per sign, 4 2/7 degrees per year), 4/7 degree direction, solar returns by these measures, orb "one year either side". | AST-0003 (p177, 97-98, 189-191, 406-409), AST-0005, PLM-0003 | high | AT-04 (time-lord set planned; Frankland measures NEW) | M
36. **Esoteric rulers and rays in the chart** - three rulers and rays per sign, Moon substitution, master sign and ray tables, ninefold influences, Great Invocation. | AST-0013 (p56-61, 71-72, 393-394) | medium | AT-27 (planned layer), KN-04 | M
37. **Runic astrology and rune lots** - ecliptic longitude -> Sunna/Manni/Jord rune (24-rune halves of the signs), runic year from 21 June, rune of a birth date, rune attunement journal; Thorsson rune-risting, galdr and the Eight times of day. | AST-0007 (p60-64), NOR-0008, NOR-0017 (p104-107), NOR-0026, NOR-0021 | high | AT-27 (runic wheel layer), TD-07 (runes planned) | M
38. **Critical-days calculator** - illness/event critical days at each 45 degrees of the Moon from the natal Moon (and 90 degree steps), Galen's Moon-surgery avoidance by body part, Keyes four-element medicine. | AST-0015 (p9), AST-0011 (p11), AST-0002 (p21), AST-0010 | medium | AT-06 (NEW rule) | S
39. **Arabic Parts (lots) with source formulas** - Fortuna, Commerce, Love, etc. from deVore and Sepharial, shown beside Hellenistic lots with day/night reversal. | AST-0011 (p11), AST-0015, PLM-0006 | medium | AT-03 (lots planned; formula comparison NEW) | S
40. **Olympic spirit workbench (Arbatel)** - age ruler of the current 490-year era, day/hour of evocation, seals, 49 aphorisms as a study course, Seal of Secrets index, journal of an Olympic sequence (Aratron, Bethor, Phaleg, Och, Hagith, Ophiel, Phul). | PLM-0008 (p60-61), PLM-0041, PLM-0025, PLM-0020, PLM-0015, CHA-0005, CHA-0003, CHA-0008, SOL-0016 | medium | RT-19, RT-13 | M
41. **Servitor builder** - Vision / Conception / Gestation / Birth / Feeding stages with fasting and call timers, servitor lifetime rule (one week, one month or till task done), sigil pairing. | CHA-0007 (p46-52, 58), GDQ-0267 (p40), CHA-0011 | medium | RT-13 (NEW module) | M
42. **Statement-of-intent and spell-planning wizard** - 21 keys of spellcraft, skillful statement of intent, Two Week Planetary Challenge tracker (every other day from a Monday), debt-killing seven-step strategy with the mundane-action companion, spirit-feast scheduler. | THA-0031 (p126-129), THA-0010, THA-0007, THA-0023 | high | PT-06, R3, R4, S1 (partly) | M
43. **Sigil method workshop with step display** - reverse countdown (Argento), letter meshing, pictorial, mantric, Belief Sculpting (15-30 min), digital vector copy; "111 sigils" gaze-rite chooser with 3-day schedule; 11-sigil weekday rules. | CHA-0001, CHA-0004, CHA-0009, CHA-0010 (p22-33), GDQ-0267, CHA-0011 | medium | PT-01, S1 | M
44. **Fumigation and perfume composer** - planet or purpose -> ingredients (Agrippa/Barrett), sandalwood luck-incense by weekday, hazard flags and substitutes; ties to the owned-materials inventory. | PLM-0040, PLM-0035, CHA-0013 (planet perfumes), PLM-0011, REF-0004-P14/-P15, SOL-0089 | high | RT-12, K11, KN-08 | M
45. **Herb and spell finder with safety grid** - Cunningham's plants by planet/element/gender/use, Illes 5,000-spell index by need, candle colour system and burn time by colour, Pat Kirven oils and incenses; every poison/legal flag shown. | REF-0005 (p360-364 planet index), REF-0007, REF-0010, SOL-0010, SOL-0089 (p51), SOL-0089, REF-0008 | high | KN-08, K11, R12 | L
46. **Spagyric harvest and lab companion** - harvest season by plant part (barks autumn/early spring, roots autumn, seeds/flowers when ripe), Soxhlet and maceration walk-throughs, "lesser circulation" stages; study mode, no hazard hidden. | ALC-0005 (p14 ff), ALC-0018 (11 plates), REF-0008 | medium | KN-07, K14 | M
47. **Dream incubation and true-dream toolkit** - bay-leaf charm, She'elat Halom (asking a dream), Agrippa/Barrett "true dream" ritual, trident eight-point contact, dream recall training; ties to the dream journal and timers. | SOL-0007, PLM-0013, CHA-0013, CHA-0014, PLM-0020, CHA-0010 | high | KN-06, K3, N13 | M
48. **Hermetic prayer clock and orientation** - dawn/evening Poemandrist and Therapeut prayers, direction of prayer, Hymn of Rebirth timing near sunset, 24 hours consecrated, ascent through seven zones as a guided meditation with the vices shed at each zone. | PAN-0007 (p4 and commentary), PAN-0006, THE-0014, GDQ-0371 | medium | RT-18, RT-06 | M
49. **Egyptian festival and day-quality calendar** - epagomenal days, festival days by Egyptian month/day (17 Hathor, 26 Thoth), unsuitable days for magic, lunar-day divination table, Senut daily rite with time of day. | PGM-0017 (p67), PGM-0018, PGM-0021, PGM-0022 (p87-88), PAN-0006 | medium | RT-20, AT-17 (calendar planned) | M
50. **Mesopotamian symbol and calendar reference** - symbol -> deity, beasts of the gods, zodiac months with Gregorian ranges, Akitu schedule, Namburbu/Shurpu/Maglu study cards; Sumerian logogram lookup. | REF-0012 (p190), REF-0014, REF-0006 | medium | KN-04, K10 | M
51. **Constitution-of-man comparator** - Theosophical seven principles, GD, Egyptian, Kabbalistic and other soul divisions side by side, with Z-section body zones, chakra and organ links. | REF-0013 (p15, 24, 72), REF-0004-P18 (section Z), UPLD-2026E-01 | medium | KN-02, KN-04 (NEW comparator) | S
52. **Cube of Space explorer** - 22 letters placed on faces, edges, centre; edge-to-face and opposite-edge rules; path along currents; rotation view and meditation. | CHA-0012 (p33-35, 42), PLM-0034 (Rite to the Zodiac, p203-220) | medium | KN-03, UI-10 | M
53. **777 / 776 1/2 key-scale engine** - 36-line Key Scale with column picker, weekday planet rule, "Five Preliminaries", Liber O method; compares Crowley and Eshelman column by column. | REF-0001, REF-0002, REF-0004, REF-0004-P5/-P10/-P13 | high | MA-08, KN-01, KN-02 | M
54. **Correspondence flash-card deck generator (about 500 cards)** - cards drawn from Skinner/777/776 1/2 tables; each card keeps source and page; Anki export. | REF-0001, REF-0002, REF-0004 and supplements, PLM-0015 | high | S4, N5 | M
55. **I Ching caster with yarrow probabilities** - 64 hexagrams with trigrams, Wade-Giles/Pinyin names and meanings; character dictionary lookup for texts. | REF-0004-P17 (Y1), REF-0003 (p74) | medium | TD-07 | M
56. **Steganographia message encoder** - choose the quarter-facing spirit, the sign as key selector, red/black marks, the prepared sheet; the "circle of the quarters" figure; a study of secret writing, not a spirit rite. | UNC-0034 (p10-11, tables 18) | low | NEW | M
57. **Daoist hand-seal and star-step trainer** - hand-seal library (Thunder Block, Binding Collar ...), Twelve Earthly Branch two-hour periods, Dou Mu birthday, three filters of speech, breath incantation; animated feet-steps. | TAN-0003 (p73-79 and chapters), PLM-0031 | medium | PT-10, UI-09 (NEW tradition) | M
58. **Personal Angel set calculator and 52-week program** - seven personal Angels from birth date, birth month and sign (private profile only), weekly program with Now and Destination journals. | REF-0011 (p24 and sections 1-3) | medium | K9 (NEW), D2 (private profile) | M
59. **Hebrew practical-Kabbalah toolkit** - Atbash, month-angel lookup, Seven Lights kavvanah, segullah timing (Tuesday, Thursday noon), path-jumping on day 3 of the lunar month, Sefer Raziel kameot. | KAB-0009 (p148 and chapters), UPLD-2026C-08 | medium | KN-09, RT-18 | M
60. **Weekly pathworking planner on the Tree** - one path per week ascending from Malkuth, path card and Tarot trump memorisation, Rose of 22 petals tracing, sigils traced on kameas with Aiq Beker. | GDQ-0355, GDQ-0303, GDQ-0354, GDQ-0417, KAB-0007 | medium | RT-06, KN-03 | S

(Ranking logic: first by value to timing and election accuracy, then to guided-rite use, then to originality against ACTIVE_REQUIREMENTS. The ten with the best ratio of value to effort are 5, 13, 21, 22, 24, 33, 38, 39, 51, 60.)

---

## Part 2. Per book: id, title, features (1-5 each)

Abbreviations: PD = prefix `ARCHIVE-BOOK-` omitted. Items marked `(supp)` are supplement records of a parent book.

### ALC, alchemy
- ALC-0005 Alchemist's Handbook (Albertus): spagyric harvest calendar by plant part; guided Soxhlet vs maceration study steps; rectification of spirit of wine stage tracker; planet-to-herb table.
- ALC-0018 Pictorial Symbols of Alchemy (Waite): 11-plate emblem study with hotspots and quiz; emblem-to-stage map; symbol dictionary for the King/stone entries.

### AST, astrology
- AST-0001 Astrology & Shadow Work: element/modality counter; stellium test; aspect detector with the book's orbs; house-to-sign shadow prompts; Saturn return / Uranus opposition / nodal return markers.
- AST-0002 Natural Health (Keyes): four-element temperament profile; Moon-in-sign rituals (12); Galen/Paracelsus body-part table with surgery-avoidance; spellwork ten-step method; element chi-raising practices.
- AST-0003 Predictive Astrology (Louis/Frankland): Age Point, Point of Life, solar returns by Frankland measures; Ptolemy seven ages; year-orb window.
- AST-0004 Sun Signs and Past Lives: 36-zone lookup from birth date (private profile); zone ruler and element/energy field; zone pattern practice.
- AST-0005 Art of Predictive Astrology (Rushman): four-step forecasting wizard; progressed Moon analysis; cycle sizes and applying-strength rule; response-profile by element emphasis.
- AST-0006 Astrological Moon: lunation personality types (eight 45-degree phases); natal-Moon meditation by sign/aspect; Full Moon meditation cycle; waxing/waning workings.
- AST-0007 Runic Astrology: birth-date and longitude to rune; runic year start; Sunna/Manni rituals with timing; attunement journal.
- AST-0008 Ars Vercanus: etheric perception training log; sigil of healing/perception makes; circle casting; talisman three-stage timing.
- AST-0009 Astro Magick Essentials: weekday ruler and Chaldean-order heptagram; magickal-name derivation; Saturn/Jupiter square constructions (author's vs traditional); passive scrying timer.
- AST-0010 Llewellyn Complete Book of Astrology: chart synthesis reading order; Mercury retrograde shadow periods; void-of-course rule; hemisphere/quadrant emphasis.
- AST-0011 Encyclopedia (deVore): Arabic Parts formula list; dignity point scores; planetary-hour election rules; critical days of illness.
- AST-0013 Esoteric Astrology (Bailey): rulers-and-rays table; Moon substitution; Great Invocation reader; Taurean self-test practice.
- AST-0014 Qliphothic Astrology: planetary hour method 2; Contact Your Planet ritual template; Qliphoth-planet map (opt-in); sign emblems for scrying.
- AST-0015 New Dictionary (Sepharial): fixed-star entries; election rules (waxing Moon above horizon); critical days at 45 degrees; antiscion and abscission tests.
- AST-0016 Stellas Daemonum: spirit election for the present moment (Crowhurst); Behenian star talismans; spirit timing by Moon sign; decan-spirit map.
- AST-0017 Inner Zodiac (Tsarion): Taroscopic crosswalk; Saturn return and rites-of-passage markers; daily divination mirror practice.
- AST-0018 Hellenistic Astrology (Brennan): sect test; planetary sect membership; sign/ruler/whole-sign house functions; Valens-based timing.
- AST-0018-P2 (supp): chart ruler (lord of the Hour-Marker) assessment; house-ruler delineation; Valens 2.4 malefic-beholding rules.

### BAR, Bardon
- BAR-0004 Initiation into Hermetics: Step I-X exercise tracker with duration checks; element-by-element akasha practices; water/mirror/rod objects makers; talisman loading guide.
- BAR-0007 Practical Evocation: 360-degree zone spirit lookup; Venus/planet intelligence evocation checklist; seven wand-charging modes; space impregnation censer symbol.

### CHA, chaos and sigil
- CHA-0001 11 Sigils: weekday-conditional sigil chooser; 28-day or until-success timers; relaxation checklist; desire clarity exercise.
- CHA-0002 Celestial Gems & Sigils: planet-by-stone lapidary with engraved images; Warnock basic election; consecration of stones; lunar talismans waxing rule.
- CHA-0003 Defense Sigils: four-enemies classifier; Aratron/Phaleg/Samael day-time table; talisman-making and empowerment guide; breath counting 100 to 0.
- CHA-0004 Digital Sigil Magic: letter/pictorial/mantric sigil methods; Belief Sculpting 15-30 minute timer; screen-reminder scheduler; vectorising a hand-drawn sigil.
- CHA-0005 Empowered Chaos Magick: seven Olympic seals with purpose lists; seal viewer; "which spirit for which task".
- CHA-0006 Hekataeon: nine-night scheduler; Deipnon scheduler; lunar-phase-to-goddess; epithet gesture trainer; oracle (stone drawing with retry rule).
- CHA-0007 Magickal Servitors: staged servitor builder with timers; statement-order template; group servitor notes.
- CHA-0008 Money & Success Sigils: Jupiter wealth rite sequence; spirit day/time table (Bethor Thursday, Och Sunday dawn); talisman metals.
- CHA-0009 Sigils for Magic (Argento): witches pyramid planner; reverse countdown sigil; tide-conditional rule (ebb banish, flood draw); square and breath counting practices.
- CHA-0010 111 Sigils: purpose lookup of 111 sigils; four-step gaze timer; 3-day schedule and exam/interview special schedules; Emergency Magick.
- CHA-0011 Art of Memetics: egregore types; meme models; observation exercises; personality quiz tracker.
- CHA-0012 Cube of Space: letter-to-Cube position; edge/face/currents; sealing of six directions; concentration exercise on a symbol.
- CHA-0013 The Magus Book I (Barrett): planetary square constants; planets-to-names; perfumes of the seven planets; Scale of Unity viewer; sympathetic cures list.
- CHA-0014 The Magus Book II (Barrett): Trithemian planetary ages; right and averse tables of commutations; 72 angels; true-dream oracle; consecration general form.

### DIV, divination
- DIV-0014 Learning Tarot Essentials (Case): 0 + 3x7 Major Arcana table; "three cards a day" study planner; daily affirmations 0-10; Key 6 autosuggestion.
- DIV-0033 Tarot Skills (McCarthy): 78-word vocabulary; yes/no and Tree of Life spreads; "always state a time frame" prompt; deck care routine.
- DIV-0035 Geomancy (Greer): full geomantic engine and shield chart; time-frame rule; gamahe talisman builder; preparation methods.
- DIV-0037 Pictorial Key (Waite): RWS card descriptions with page; Celtic ten-card method; 35-card alternative; "what may befall" rule.

### ENO, Enochian
- ENO-0001 48 Calls: three-version Call reader; aethyr by number; phonetic rule; numbering of 48 Calls.
- ENO-0002 Angelical Language Vol II: lexicon search (812 rows); letter table (Pa and others); grammar and compounding explorer.
- ENO-0006 Compendium Heptarchiae: day King/Prince and ministers; table of 49 names; Dee's Ring and Lamyne figures; order and furniture of the exercise.
- ENO-0009 Enoch's Book of Sigils: 43-sigil divination deck; nine-sigil past/present/future spread; consecration (Rameel and Kokabel).
- ENO-0014 Enochian Sigils (Sulfuraz): 16-group sigil scanner; 3-7 day repeat operation; name vibration x3; request-wording rules.
- ENO-0024 Sigillum Dei Aemeth (Campbell): seal construction; Children of Light; circumference name walk; scrying protocol (conjurer/scryer/scribe).
- ENO-0027 Angelical Language Vol I: Gebofal 49-day tracker with 9-day purification; psalter-keys reading; finding an angel's name from a horoscope; Enochian Sabbath (Monday).

### GDQ, Golden Dawn and related
- GDQ-0033 Sun talisman consecration: guided 34-step ceremony; officer stations; Middle Pillar vibration.
- GDQ-0034 Venus talisman (Venusian Bowl of Desire): 34-step guided rite; Hathor/Bornless invocations; rending-of-veil closing.
- GDQ-0035 Jupiter talisman consecration: guided rite; "ascertain Jupiter's position beforehand" timing check; Middle Pillar formula.
- GDQ-0267 Liber Azag: servitor lifetime rule; desire statement and letter-mesh sigils; Nine Chambers; dream recall mantra.
- GDQ-0276 MagickForSquares: Moon-sign-conditioned invocation times; planetary square sigil from a Hebrew name; mantra square.
- GDQ-0280 Mysteria Magica (Aurum Solis): Calyx and Wards of Power (Hebrew/Greek); rhythmic breath; consecration timings of Tessera/Wand/Sword; Topaz lamen.
- GDQ-0303 Paths of Wisdom (Greer): Cabalistic Cross, LRP, Middle Pillar; noon and solar/lunar etheric charging windows; Tree drawing with compass; daily recollection.
- GDQ-0354 Self-Initiation into GD tradition: probationer/grade schedule; Thme meditations by month; officer lamens; Bringing Down the Light frequency.
- GDQ-0355 Skrying on the Tree of Life: weekly pathworking ascending; Middle Pillar on parts of the soul; Aiq Beker sigils on kameas; testing visions with planetary letters.
- GDQ-0371 Chaldean Oracles: theurgic ascent meditation; topic-arranged oracle reader; barbarous-name rite study.
- GDQ-0417 Golden Dawn (Regardie): grade ceremonies; knowledge lectures quiz; Rose Cross lamen; elemental weapons; fourfold breath.
- GDQ-0418 GD Journal Book I Divination: Opening of the Key; six-week tarot study plan; ceremonial augury with bird directions; divination journal template.
- GDQ-0421 Magick of Aleister Crowley (DuQuette): Liber O; Liber Samekh progression (once daily one moon, then twice); twelve pentagrams; Pantacle of Nuit meditation.
- GDQ-0422 Picatrix Books 1-2: mansion election; image maker; harmful-image notice flag; quadrivium study path.
- GDQ-0423 Picatrix Books 3-4: planet petition election; Prayer to Saturn (two forms); mansion images; visions in sleep.

### HGA
- HGA-0002 Abramelin word squares: 255-square finder; error-correction notes; time-of-day squares; construction rules.
- HGA-0007 Abramelin: six-moon planner; operation calendar; objects list (lamen, veils, milon); word squares index.

### KAB
- KAB-0007 Kabbalah, Magic and Great Work (Lyam Thomas Christopher): grade course tracker; pore-breathing practices by chakra; planetary invocations by day; Middle Pillar.
- KAB-0009 Qabbalistic Magic (Baal-Shem): Atbash; month-angel lookup; segullah timing; Psalm menorah amulets; Merkavah vision.

### MED
- MED-0019 Sacred Cord Meditations: cord bead model; weekly program; standard session method (open, meditate, close).

### NOR, Norse and runes
- NOR-0008 Futhark: 24-rune dossier with phonetic/esoteric data; Hammer Rite; rune-round exercises; waxing/waning timing.
- NOR-0017 Northern Magic: rune-casting rite; risting; bind-rune builder; eight Norse times of day.
- NOR-0021 Runic Amulets: five-part amulet formula; inscription corpus search; SATOR and word squares; historical charm timing.
- NOR-0026 Nine Doors of Midgard: day-count tracker for Doors I-IV; vocalic breathing; thought-watching; waxing/full Moon rule for Utiseta.

### PAN
- PAN-0006 Thrice-Greatest Hermes I: Hermes invocations; 24 hours consecrated; epagomenal-day deity; amulet ring of the Good Daimon.
- PAN-0007 Thrice-Greatest Hermes II: Poimandres ascent as guided rite; Hymn of Rebirth sunset timing; birth-moment daimon note; prayer orientation.

### PGM
- PGM-0004 Dictionary of Ancient Magic Words: magic-word index; caracteres viewer; cross-reference to spells.
- PGM-0017 Book of the Dead Vol I (Budge): chapter/vignette finder; epagomenal days; festival dates; Pyramid text readings.
- PGM-0018 Book of the Dead Vol II: Plate-by-plate chapter reader; hymns to Ra and Osiris; heart scarab; boats of Ra.
- PGM-0021 Ancient Egyptian Prayerbook: Senut daily rite; setting up and purifying; calendar of prayers.
- PGM-0022 Greek Magical Papyri (Betz): lunar-day divination table; Egyptian unsuitable days; Moon-in-sign operation; Mithras Liturgy and heptagram vowel practice.
- PGM-0026 Orphic Hymns (Dunn): 87 hymns with fumigations; all-night vigil order; hymn katadesmos; lectio reading.

### PLM, planetary and talismanic
- PLM-0001 36 Faces (Coppock): decan dossier and talisman composer; Picatrix election; decan study guide.
- PLM-0002 7 Pantacles: seven pantacle viewer; consecration; name reduction and versicle letter count; mantra meditations.
- PLM-0003 Planetary Triggers (Teal): progressed chart reading procedure; tight orbs 1 and 1.5; horary/diurnal charts; priority order.
- PLM-0004 Planetary Magick (Denning/Phillips): Temporal Mode validator; planetary rites per planet; lamen colours; Ptolemaic formula.
- PLM-0005 Advanced Planetary Magic (Miller): 49 Calls; Heptasphere; vowel schemes; Two Week Challenge; daily seal shrine.
- PLM-0006 Ancient Astrology Vol I (George): planetary condition assessor; Tables 1-3; decan amulet; bounds/terms.
- PLM-0007 Ancient Astrology Vol II: house classification; profection and ZR use; six-step planet-and-house delineation; Fortune timing.
- PLM-0008 Arbatel (Peterson): Olympic age ruler by year; evocation slot; 49 aphorisms; Seal of Secrets.
- PLM-0009 Astral High Magic (Thabit): commanding/obedient sign rules; image election; short/long ascension; second-image Ascendant.
- PLM-0010 Astrological Magic (Dykes): consecration of salt, water, incense; five-minute daily devotion; levels of alignment; ritual journal.
- PLM-0011 Luck compilation (San Diego): luck incense hours by weekday; lucky gambling day by sign; mojo bag recipes; Seal of Fortune.
- PLM-0012 Celestial Magic (Jackson): 28 mansion talismans and three links; mansion consecration; lunar-sidereal scrying; do-not-work conjunct rule.
- PLM-0013 Schroedter Commentaries: Agrippa parallels; dream incubation; first overheard voice oracle; stellar invocation composer.
- PLM-0014 Sigils with Planetary Squares (Cortubi): number-sequence tracer; letter reduction; add-on symbols; planet-day timing.
- PLM-0015 Practical Planetary Magick (Rankine): per-planet tables; hymns; meditation journeys; Olympic spirit seals; combine two planets rule.
- PLM-0016 Practical Elemental Magick: element choice by intention; interaction rules; Unification rite; element meditations.
- PLM-0017 De Quindecim Stellis: 15-star ring maker; recension comparison; Moon-with-star conditions.
- PLM-0018 How to Make Amulets: ~90 amulet instructions; Pythagorean name numerology; Venus kamea name sigil; weekday headband.
- PLM-0019 How to Make and Use Talismans (Regardie): kamea selection; Hebrew/Western tracing; days and hours by planet; Middle Pillar charging.
- PLM-0020 Joints of Fate: Olympic sequence calendar; weekday-and-planet rite gate; dream incubation; Aratron/Hagith/Och rites.
- PLM-0021 Magical Talismans (de Lafayette): seance kit; name-number conversions; Friday time windows; candle time limit.
- PLM-0022 Making Talismans (Farrell): preparation of place; consecration-moment chart; planetary hour method; corrective meditations.
- PLM-0023 Complete Book of Amulets (Gonzalez-Wippler): veve ensouling; kolem meditation; Shepharial hour windows; square constants.
- PLM-0024 Occult Encyclopedia of Magic Squares: specific-square finder; magic constants; income talisman; angel/jinn name derivation.
- PLM-0025 Olympick Magick: simplified evocation day; name meaning verification; sigil visualisation.
- PLM-0026 Seven Spheres (Opus): sphere cycle calendar; kingdom audit; Orphic hymn use; lunar phase filter.
- PLM-0027 Picatrix (Attrell/Porreca): mansion images; election; spoken formulas for images; hazard-flagged harmful images.
- PLM-0028 Planetary Magick (Silva): planet chapters; oils and waters; Mercury retrograde meditation; Mars tablet.
- PLM-0029 Raphael's Ancient Manuscript: planetary hour ruler and metal of the day; Sunday pentacle; operator disposition; virgin parchment on the Vigil.
- PLM-0030 Saturn Magic: Saturn sigils on 3x3; name sigil; "Witching Hour"; spells (banishing, abundance); magical-state methods.
- PLM-0031 Huangdi Yinfu Jing: Three Reversals; sealing the senses; five-thieves study.
- PLM-0032 Secrets of Planetary Magic (Warnock): rising-planet election rules; paper talisman rituals; hour-by-hand calculator; daily invocation.
- PLM-0033 Secrets of Planetary Ritual (Greer): Sabian speaking-with-planet rites; dignity-ordered best sign; per-planet petition.
- PLM-0034 Stellar Magic (Nabarz): Royal Star directions with precession; full-moon names; nocturnal rites; Burj Nameh observance.
- PLM-0035 Talismanic Magic (Barrett): star ring; talisman composition; mansion seals 25/16; suffumigation rules.
- PLM-0036 The Celestial Way: planetary talisman window; natal compatibility test; altar designs; Sabian Moon invocation.
- PLM-0037 Occult Philosophy Workbook: 48-week lesson plan; seasonal gate attunements; morning affirmations.
- PLM-0038 Picatrix digest (Ashley): planet calling method; rising-sign match; agrippa image election.
- PLM-0039 Planetary Talismans (Vincote): talisman lookup; renewal-due; attunement order; elixir recipes.
- PLM-0040 Agrippa Three Books: planetary dignity rules; images; fumigations; Behenian star images.
- PLM-0041 Arbatel First Tome: Olympic calling; seven laws; daily scripture rule; hour limit for a spirit.

### REF, reference
- REF-0001 776 1/2 (Eshelman): key-scale columns; tattwa tide clock; planetary number series; six ceremonial phases.
- REF-0002 Liber 777: Key Scale 0-32; decan-Goetic assignment; genii of twelve hours; column comparator.
- REF-0003 YiJing Concordance: hexagram chart; character lookup; trigram table.
- REF-0004 Complete Magician's Tables: 800-table browser; mansion table; per-letter filters.
- REF-0004-P2 to -P18 (supp): section browsers (L alphabets, H planets, M names, K Sephiroth, D Dee, M51 elements, G geomancy, T tarot, P pantheons, N natural magic, O grades, Y I Ching, Z body zones, X isopsephy).
- REF-0005 Cunningham Herbs: planet/element/gender index; herb-magic five steps; sachet/poppet rites.
- REF-0006 Dictionary of Gnosis: entry and person network; cross-reference reader.
- REF-0007 Cunningham index: quick herb lookup; spell uses filter.
- REF-0008 Encyclopedia of Natural Magic (Greer): four tides; planetary hour; amulet methods; element transformation rules.
- REF-0009 Encyclopedia of Occult Sciences: perpetual weekday; lord of the hour; 36-year planetary cycles; 6x6/9x9 planet tables.
- REF-0010 Encyclopedia of 5,000 Spells: need index; hazard flags on materials; ingredient finder.
- REF-0011 Fifty Year Old Magic: personal Angel calculator; 52-week plan; astral travel checklist.
- REF-0012 Gods, Demons and Symbols of Mesopotamia: symbol-to-deity; zodiac months; Namburbu rite cards.
- REF-0013 Occult Glossary: term search; principles-of-man comparator; asana and kumbhaka basics.
- REF-0014 Sumerian Lexicon: logogram lookup.
- REF-0015 Occult Periodic Table: element gender/colour/correspondence explorer.
- REF-0016 Praesidium: curse-diagnosis flow; witch-bottle guide; bubble of light; threshold charm.
- REF-0017 Encyclopedia of Spirits: spirit-by-specialty finder; Eastern zodiac year spirits; visualization guide.

### SOL, Solomonic and grimoire
- SOL-0003 Modern Goetic Grimoire: Goetia circle map; sphere initiation; spirit pot; king/hour/metal rule.
- SOL-0007 Sorcery of Solomon: 44 pentacle atlas; devotional feast; dream incubation charm; Book consecration timing.
- SOL-0009 Inventorie of Demons: Scot/Weyer vs Goetia compare; hour bands by rank; receiving Bileth/Paimon.
- SOL-0010 Master Grimoire (Sawyer): candle colour system; oil recipes; altar set-up; herbal record.
- SOL-0011 Ars Notoria: liberal-arts orations; figure gazing timer; discipline duration.
- SOL-0016 Conjuring Planetary Intelligences: seven conjurations with own-day rule; seals of Intelligences.
- SOL-0018 Cyprian's Offices: lunar mansion from longitude; fixed star rite election; 28 sounds of the Moon; sublunar cosmology.
- SOL-0021 Secrets of Magickal Grimoires: purification schedules; composing invocations; hour calculator; Abramelin summary.
- SOL-0023 Geosophia I: festivals; historiola; underworld visit; treasure test.
- SOL-0024 Geosophia II: Saturnalia/Kronia calendar; chthonic midnight rite; protocol of not looking back; historiola builder.
- SOL-0026 Goetia Pathworking (Hargrove): 72 sigils; pathworking preparation (abstain, skip a meal); Elemental Breath.
- SOL-0027 Goetia illustrated (Spartacus): day/night tags; decan/tarot per spirit; pathworking contact script; licence to depart.
- SOL-0031 Goetic Words of Power: one fixed rite; patron name from number; sigil page.
- SOL-0037 The Headless One: Headless Rite; Samekh progression; Aethyr 91-day plan; Fire Snake.
- SOL-0041 Luminarium: purification periods 3/7/9 days; planetary hour; scrying bowl; spells by planet.
- SOL-0045 Mysteriorum Libri Quinque: sessions; angels over planets; Sigillum specification; prayers.
- SOL-0046 Orphic Hymns Grimoire (Mastros): Bacchanal; hour naming; hymn spells; study sequence.
- SOL-0055 Secrets of Magical Seals (Riva): weekday angel seal; consecration method; seal catalogue.
- SOL-0057 Solomonic Magic (Sofer): manuscript network viewer; shared formula explorer; Liber Bileth rite.
- SOL-0059 Sworn Book of Honorius: permission rite; 20-day purification with lunar days; Seal of God construction.
- SOL-0060 Talismans and Evocations of the GD (Zalewski): Z2 Yod/Heh; planet-day evocation; 231 gates; planetary year.
- SOL-0063 Book of Grimoires: hygromancy hour table; Egyptian days; sympathetic chain; 305 charm search.
- SOL-0064 Complete Lemegeton: aerial princes; Ars Paulina hour grid; seal viewer.
- SOL-0065 Goetia of Dr Rudd: double seals; Heptameron circle; hour bands; Shem pairing.
- SOL-0068 Greater Key Book One: hours and angels tables; nine-day preparation; circle construction; pentacles.
- SOL-0069 Greater Key Book Two: operation days and hours (theft, invisibility); knives and tools; ordination.
- SOL-0074 Goetia (Mathers): complete evocation sequence; binding hours; seals; Moon age.
- SOL-0076 Hygromanteia: planet-day-hour grid; angels of hours; herbs gathering; prayers.
- SOL-0078 Shem Ha-Mephorash and Goetia (Spartacus): pendulum chart; psalm numbering converter; demon-angel pairing.
- SOL-0085 Testament of Cyprian II: time windows by purpose; cyprianic prayers; talisman builds.
- SOL-0086 Three Magical Books of Solomon: Crowley's initiated interpretation; binding hours; secret seal making.
- SOL-0087 True Grimoire (Stratton-Kent): hour length; timing filter; conjuration scheduling; character list.
- SOL-0089 Witch's Master Grimoire: candle burn times by colour; moon phases; A-Z entries.
- SOL-0091 24 Triads: triad lookup; three-word chant; paper-and-candle spells.

### TAN, TEC, THA, THE, UNC, WIT
- TAN-0003 Daoist Magical Incantations: hand seals; star stepping; Twelve Branch periods; incantation practice.
- TEC-0010 Digital Amulets: amulet purposes catalogue; install-and-carry (low value; registry only).
- THA-0007 Consorting with Spirits: spirit feast; calls; seal pairing; do-nothing meditation.
- THA-0010 Financial Sorcery: debt-killing strategy; Jupiter hours and Abramelin alternative; lightning glyph; vase breath.
- THA-0023 Practical Prosperity Magick: waxing Moon rule; Sunday fallback; no Saturday; candle blessing; Jupiter pentacle.
- THA-0031 Elements of Spellcrafting: 21 keys; statement writer; Two Week Challenge; seal of manifestation.
- THE-0005 Angelic Sigils: angel petition by purpose; central working template; 142 angel sigil list.
- THE-0007 Complete Book of the Moon: eight phases plus dark moon; void-of-course no-magic rule; lunar rituals; moon journal.
- THE-0014 Living Theurgy: daily threefold prayer; Platonic lectio; statue ensouling time; journal.
- UNC-0013 Secrets of Magical Seals (printed edition): Barbatos Sagittarius limit; anointing every seven days; kamea tables T-1 to T-3.
- UNC-0034 Steganographia: sixteen principal spirits and quarters; message encoder; tabula directionis.
- UNC-0040 Book of the Magi (Barrett reprint): ziruph tables; Scales of numbers; seals plates; true dream disposition.
- WIT-67MOSES-1910 Sixth and Seventh Books of Moses witness collation: seal-by-seal edition comparison.

### UPLD, owner uploads
- UPLD-2026B-01 Liber 963: sign-by-rising chapter reader; 169 adorations.
- UPLD-2026B-02 to -05 Invoking Pentagram Rituals (Water, Fire, Air, Earth): four daily element rites with tracing and quarter.
- UPLD-2026B-06 LIRP: daily rite with the "not before sleep" caution; quarters.
- UPLD-2026B-07 LBRP guide: Astral LBRP; banishing obsessive thought; tracing instruction.
- UPLD-2026B-08 LBRP compact: guided short text; self-initiation notes.
- UPLD-2026B-09 Zodiac and the Tarot (Crowley): zodiac-to-trump meanings; seasonal markers.
- UPLD-2026B-20 Ancient Astrology workbook (George): five-layer planetary condition workbook; phasis check (7 days).
- UPLD-2026C-01, -02, -03 Book of Magical Psalms Parts 1-3: psalm finder; amulet viewer; festival timing; Ps 91 girdle; Ps 150 breath meditation.
- UPLD-2026C-08 Book of Seals and Amulets: kamea library; Lilit adjuration; Torfan remedy; Yetziratic wheel word building.
- UPLD-2026D-01 Sun of Knowledge: letter-alif workings; mansion letters; day-hour attributes (Sunday hour 1 love ...).
- UPLD-2026D-02 Lucidarium (Peter of Abano): hour-angel rule; seals of the seven kings; scrying aid; four-version compare.
- UPLD-2026D-03 Hijab: Arabic/translation reader; abjad value; 3x3/4x4/5x5 squares; purity-carrying checklist.
- UPLD-2026D-04 Kitab al-Ajnas: names for seven planets; seal of Mitatrun timing; Crown Names amulet; rings.
- UPLD-2026D-05 Majmu'at al-Awrad: daily wird builder; protective writing; counts.
- UPLD-2026D-06 Three Treatises: gates-and-responses; companionship; Fatiha doubling.
- UPLD-2026D-07 Manba' Usul al-Hikma: general adjuration; taksir; metal purification; barhatiyah spells.
- UPLD-2026D-08 Mudih al-Tariq: 80 names stations; 133-day discipline; five time divisions of the day.
- UPLD-2026D-09 Suns of Lights: day rulers; planetary hours; 3-day fast; squares.
- UPLD-2026D-10 Shams al-Ma'arif al-Kubra: IF-weekday-AND-Moon rules; abjad letter of mansion; dal square; name nature analysis.
- UPLD-2026D-11 Radiant Jewels: jinn kings by day; planetary hours; letter squares; operation notebook.
- UPLD-2026D-12 Book of the Prophet Daniel: Syriac-month ingress; abjad oracle by name and weekday (historical divination only); herb charms.
- UPLD-2026D-13 Magic of the Jinn Kings: investiture on Thursday; Venus-hour love talisman; Hijri 14th night rite; rotation table.
- UPLD-2026D-14 Tested Remedies of the Monks: Friday writing; Wadud 1,000-count litany; reckoning the sick person; istikhara.
- UPLD-2026D-15 Tumtum al-Hindi: magic-sum check; night-of-weekday window; wafq of Ya Hayy.
- UPLD-2026D-16 Usul 'Ilm al-Huruf: fourteen luminous letters; trine/sextile rule; taksir; Ascendant letter.
- UPLD-2026D-17 Wisdom of the Ages (al-Iraqi): sandal election (Mercury, Moon in Cancer); health regimen by season; nawamis.
- UPLD-2026D-18 al-Asrar al-Rabbaniyyah: 4x4 and 8x8 squares; summary/detail numbers; Thursday/Friday timing.
- UPLD-2026E-01 Book of Thoth: 78-card dossier; decans; quinary angels; Nuit invocation; meditation on the Wheel.
- UPLD-2026E-02 The 144: 72 pairs; two-handed pentagram; seal gazing.
- UPLD-2026E-03 Thoth card glossary: septenary of a key; yes/no oracle (as printed).
- UPLD-2026E-04 Nomencretu: 84 genii table; gematria of proposed spellings; reverse reading test.
- UPLD-2026E-05 40 Demons of Verum: Hebrew gematria; triangle of art; Scirlin invocation; nine-day water preparation.

---

Notes for the builder
- Highest-leverage shared components (each unlocks many features above): (a) mansion/decan/star election data tables (1-6), (b) the timed-operation tracker (9, 10, 24, 33), (c) kamea and letter-square generators (7, 8, 11), (d) guided rite script format (31, 32, 33).
- Data-quality flags: PLM-0004 and PLM-0027 rule rows are "as reported"; UPLD-2026D-10 is an in-progress record (pdf 1-331 of 1574); UPLD-2026D-12 oracle rules are historical divination only; REF-0003 is an abridged text.
- Harm limit: SOL-0063, GDQ-0422, PLM-0027 and CHA-0002 hold harmful-image or injury passages; any feature built on them must show name, page, purpose and hazard flag only, per the builder's limit.
