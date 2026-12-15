# AR Overlay Catalogue, 14 Dec 2026

Compiled from the mined book records in `/home/claude/archive/mining/records/agent/` (345 record files, of which 82 are `.v3` re-issues of a base record; the base record is the primary source and `.v3` repeats are not counted as separate sources). Machine-readable data: `core/data/ar_catalogue.json` (9594 entries).

Rules used: nothing was invented. Geometry, names, sizes and pages are carried from the records; where a record says "not read", "not transcribed", "as legible" or gives a partial list, `words_ready` is false and the figure is listed under "Needs the page re-read". For grids, `words` holds the rows of the verified grid. In-copyright designs are flagged in `caution` (describe only). Baneful items keep the record's ethics flag in `caution`.

## Counts by kind

| Kind | Entries | Words ready |
|---|---:|---:|
| floor_circle | 130 | 4 |
| around_operator | 116 | 4 |
| wall_or_standing | 159 | 0 |
| table | 8639 | 3158 |
| candle | 66 | 0 |
| vision | 484 | 0 |
| **Total** | **9594** | **3166** |

Of the 3158 table entries marked ready, 2916 are verified kamea grids (almost all from PLM-0024) and 242 are inscribed figures with exact words.

## Counts by system

| System | floor_circle | around_operator | wall_or_standing | table | candle | vision | Total |
|---|---:|---:|---:|---:|---:|---:|---:|
| Planetary kamea / magic squares | 0 | 0 | 0 | 2937 | 0 | 0 | 2937 |
| Planetary magic | 4 | 17 | 17 | 1382 | 9 | 18 | 1447 |
| Other / general | 14 | 12 | 17 | 696 | 12 | 94 | 845 |
| Islamic / jinn / letter magic | 16 | 5 | 42 | 722 | 9 | 40 | 834 |
| Chaos / sigil magic | 0 | 5 | 1 | 699 | 3 | 5 | 713 |
| Goetia | 13 | 3 | 3 | 407 | 0 | 101 | 527 |
| Abramelin | 0 | 2 | 1 | 511 | 0 | 0 | 514 |
| Folk / grimoire | 27 | 18 | 9 | 235 | 8 | 43 | 340 |
| Qabalah / Jewish | 1 | 13 | 7 | 209 | 5 | 38 | 273 |
| Key of Solomon | 39 | 10 | 3 | 154 | 11 | 21 | 238 |
| Agrippa / Magus | 4 | 0 | 4 | 180 | 2 | 4 | 194 |
| Egyptian | 1 | 0 | 20 | 138 | 4 | 8 | 171 |
| Picatrix / astral | 0 | 0 | 2 | 147 | 0 | 1 | 150 |
| PGM / Graeco-Egyptian | 3 | 6 | 14 | 65 | 2 | 54 | 144 |
| Golden Dawn | 1 | 25 | 6 | 17 | 0 | 49 | 98 |
| Norse / runic | 0 | 0 | 7 | 45 | 0 | 1 | 53 |
| Arbatel / Olympic | 1 | 0 | 2 | 38 | 1 | 3 | 45 |
| Enochian | 3 | 0 | 4 | 23 | 0 | 4 | 34 |
| Heptameron | 3 | 0 | 0 | 29 | 0 | 0 | 32 |
| Hermetic (Bardon) | 0 | 0 | 0 | 5 | 0 | 0 | 5 |

System is assigned from the figure's own name, source and tradition fields first, then from the book title; "Other / general" means no system keyword matched. Treat it as a filter aid, not as scholarship.

## Ready to draw now

Ready = `words_ready` true and geometry described. Total ready entries: 3127 (2916 kamea grids plus 211 other). Top 40 (non-kamea, ranked by kind, cross-book support, word count and presence of a size; at most 8 per system):

1. **AR-7758** [around_operator, Golden Dawn] Invoking Pentagram Ritual of Water (Sanctuary of Maat); invoking pentagram traced at four quarters, archangels at the four sides | words: EHEIEH; Before me RAPHAEL; Behind me GABRIEL; loc 1-2; src ARCHIVE-UPLD-2026B-02.
2. **AR-7759** [around_operator, Golden Dawn] Invoking Pentagram Ritual of Fire (Sanctuary of Maat); invoking pentagram traced at four quarters, archangels at the four sides | words: ADNI; Before me RAPHAEL; Behind me GABRIEL; loc 1-3; src ARCHIVE-UPLD-2026B-03.
3. **AR-7760** [around_operator, Golden Dawn] Invoking Pentagram Ritual of Air (Sanctuary of Maat); invoking pentagram traced at four quarters, archangels at the four sides | words: YHVH; Before me RAPHAEL; Behind me GABRIEL; loc 1-2; src ARCHIVE-UPLD-2026B-04.
4. **AR-7761** [around_operator, Golden Dawn] Invoking Pentagram Ritual of Earth (Sanctuary of Maat); invoking pentagram traced at four quarters, archangels at the four sides | words: AGLA; Before me RAPHAEL; Behind me GABRIEL; loc 1-2; src ARCHIVE-UPLD-2026B-05.
5. **AR-6214** [floor_circle, Key of Solomon] Circle with monogram (Le Grimoire du Pape Honorius); Layout: A square frame with crosses at its corners; a second square set diagonally inside; inside it | words: Ring: "+ In hoc signo vinces +". Names at the quarters: Michael (upper left), Raphael (upper right), Gabriel (; loc 35; src SOL-0042.
6. **AR-6219** [floor_circle, Key of Solomon] Three circles for commanding spirits (Grimoire of Honorius); Layout: Three double-ring circles side by side, each with a glyph group and a figure in the middle:  | words: Ring texts: first circle (Monday): "+ I forbid thee Lucifer in the Name of the Most Holy Trinity to enter with; loc 41; src SOL-0042.
7. **AR-6220** [floor_circle, Heptameron] Shield of Solomon (Heptameron); Layout: A hexagram with small crosses at its six points and a letter at each of four points; the mon | words: Letters A, G, L, A at the points (AGLA); central "XPUS".; loc 42; src SOL-0042.
8. **AR-6224** [floor_circle, Folk / grimoire] AGLA seal (Lehner, Symbols, Signs and Signets); Layout: A circle containing an equal-armed cross with a circle at its centre; a letter in each arm. | words: Letters A, G, L, A in the four arms.; loc 45; src SOL-0042.
9. **AR-6572** [table, Planetary magic] Seal of the Sage of the Pyramids P-18: READS OTHER'S THOUGHTS; Figure: circle with a large triangle bearing a rayed oval inscribed 'Jeova'; characters around | words: Zatros; Nifer; Roxas; loc 22 (figure), 23 (use); src SOL-0055.
10. **AR-0424** [table, Agrippa / Magus] Second great pentacle: the Lamb slain with seven eyes and seven horns ; Description: A lamb as slain, with seven eyes and seven horns, and under his feet a book sealed with | words: behold the lion hath overcome of the tribe of Judah, the root of David. I will open the book and unloose the s; loc 82, 87; src CHA-0014.
11. **AR-0422** [table, Agrippa / Magus] Pentacle for victory (hand holding a golden sword, from 2 Maccabees); Description: A hand holding a drawn golden sword; around it the versicle. A divine name signifying f | words: take the holy sword, the gift of God, wherewith thou shall slay the adversaries of my people Israel.; in this ; loc 81; src CHA-0014.
12. **AR-7891** [table, Qabalah / Jewish] Sefer Raziel protection kamea for mothers and infants; Layout: Three parts as printed: (1) a block of adjuration text addressed to the 'first Eve' at the t | words: Sanoi, Sansanoi, Semangelof (Zacutto: Sana'ui, Sansina'ui); phrase Adam v'Chavah chutz Lilit; seventy angel na; loc 333-336; src ARCHIVE-UPLD-2026C-08.
13. **AR-7907** [table, Planetary magic] Kamea to counteract evil spells (Exodus 22:17 [16]); Layout: double-ruled rectangle with four lines of letter-groups in the centre and a two-letter group | words: Yahadonahi (YHVH and Adonai interlaced); the verse m'chashefah lo t'chayeh; loc 359-360; src ARCHIVE-UPLD-2026C-08.
14. **AR-7908** [table, Planetary magic] Composite kamea against demons and evil spells; Layout: built in seven numbered steps. Visible steps: a framed Gavri'el; under it one frame with Mic | words: Gavri'el; Micha'el and Zavdi'el; YHVH El; Shadai; Kuzu B'mochsaz Kuzu; Ehyeh; loc 361-363; src ARCHIVE-UPLD-2026C-08.
15. **AR-7917** [table, Planetary magic] Abrakolos / Abrakolon lead kamea; Layout: each face is a ruled rectangle. Two heading lines ask healing for the named person. Down the | words: Abrakolos (called the Prince of Fever) on the front, Abrakolon on the back; YHVH Elohei Yisra'el and El in the; loc 377-380; src ARCHIVE-UPLD-2026C-08.
16. **AR-7989** [table, Planetary magic] Kamea to strengthen an infant in a hard birth; Layout: third-order square in the centre; its three columns written again as words above, right and  | words: YH; Psalm 142:8 [7]; loc 155-156; src ARCHIVE-UPLD-2026C-08.
17. **AR-7997** [table, Planetary magic] Compounded magic-squares kamea for charm and respect; Layout: upper table of four rows: an angel name at the right end of each row, a Divine Name at the l | words: Chani'el, Chasdi'el, Rachmi'el, Ahavi'el; El, Elohei, Yisra'el, Agala'a; Names built from Genesis 39:2, Genesi; loc 167-169; src ARCHIVE-UPLD-2026C-08.
18. **AR-8218** [table, Key of Solomon] Seal of Ruqa'il the king; Image: Image p71 (crop of the Arabic page): seal on the left - two comb/ladder-shaped characters at  | words: Hastatikh, Matmah, Li-Sakina, Bakalam, Ya Nurhij, Yahu Hit Ajbarahu, Ya Ruqiya'il; loc 71; src ARCHIVE-UPLD-2026D-04.
19. **AR-7910** [table, Planetary magic] Three-Name kamea with psalm verses (four-letter boxes); Layout: a grid of boxes in three rows, four letters to a box. First letters of the boxes spell the t | words: Ehyeh, YHVH, Adonai; Psalm 20:3 [4] (Yishlach ezrecha mikodesh); Psalm 121:7 (Yishmor'cha mikol ra) with the a; loc 363-364; src ARCHIVE-UPLD-2026C-08.
20. **AR-8045** [table, Planetary magic] Psalm 121 kamea for luck and protection; Layout: shaped frame with the heading in a cartouche; the psalm written in an arch over a small hexa | words: Psalm 121 in full; Shadai Kra Satan; Sanoi, Sansanoi, Semangelof; Adam and Eve, the patriarchs and matriarchs,; loc 270-271; src ARCHIVE-UPLD-2026C-08.
21. **AR-6674** [table, Folk / grimoire] Voodoo veve: Conjure Spirits; Figure: circle lettered 'BARON LA-CROIX MORT PLAISIRS' around a horned figure | words: BARON LA-CROIX; MORT; PLAISIRS; loc 31-32; src SOL-0055.
22. **AR-7990** [table, Other / general] Kameot to ease childbirth (two potsherds); Layout: two third-order squares. Right square: the psalm phrase along the top and down the left, the | words: Psalm 142:8 [7]; Isaiah 42:7; Isaiah 49:9; loc 156-158; src ARCHIVE-UPLD-2026C-08.
23. **AR-8056** [table, Qabalah / Jewish] Seventeenth-century Hebrew-Christian amulet; Layout: two published drawings (Bartolocci; Kircher). Obverse: a bearded head inside a pentagon set  | words: front: a haloed head in a pentagon with 'lechem panim'; five forms of the name Jesus; verses Jeremiah 23:6, Ps; loc 41-44; src ARCHIVE-UPLD-2026C-08.
24. **AR-8029** [table, Other / general] Menorah Psalm Shiviti of Abraham Chamui; Layout: upright framed sheet: verse and Shiviti heading at the top, rows of Names, then Psalm 67 wri | words: Psalm 36:10; Shiviti verse (Psalm 16:8); two vowelled interlacings of YHVH and Adonai marked 'Blessings' and '; loc 223-229; src ARCHIVE-UPLD-2026C-08.
25. **AR-6480** [table, Goetia] Seal of the spirit Crocell (black magic group); Figure: Goetic sigil drawn inside a single circle, captioned CROCELL; line sigil of crosses, small c | words: Crocell; loc 16 (powers), 16 (seal); src SOL-0055.
26. **AR-6470** [table, Goetia] Seal of the spirit Agares (black magic group); Figure: Goetic sigil drawn inside a single circle, captioned AGARES; line sigil of crosses, small ci | words: Agares; loc 16 (powers), 16 (seal); src SOL-0055.
27. **AR-6512** [table, Goetia] Seal of the spirit Barbatos (white magic group); Figure: Goetic sigil drawn inside a single circle, captioned BARBATOS; line sigil of crosses, small  | words: Barbatos; loc 19 (powers), 19 (seal); src SOL-0055.
28. **AR-7901** [table, Other / general] Seals against the return of injurious spirits; Layout: a large hexagram with two letters in its upper-right and lower-left points and a word under  | words: YV (abbreviation of the Ineffable Name) and the word v'lech ('and go'); loc 354; src ARCHIVE-UPLD-2026C-08.
29. **AR-6478** [table, Goetia] Seal of the spirit Bifrons (black magic group); Figure: Goetic sigil drawn inside a single circle, captioned BIFRONS; line sigil of crosses, small c | words: Bifrons; loc 16 (powers), 16 (seal); src SOL-0055.
30. **AR-6500** [table, Goetia] Seal of the spirit Shax (black magic group); Figure: Goetic sigil drawn inside a single circle, captioned SHAX; line sigil of crosses, small circ | words: Shax; loc 18 (powers), 18 (seal); src SOL-0055.
31. **AR-6485** [table, Goetia] Seal of the spirit Glasya-Labolas (black magic group); Figure: Goetic sigil drawn inside a single circle, captioned GLASYA-LABOLAS; line sigil of crosses,  | words: Glasya-Labolas; loc 17 (powers), 17 (seal); src SOL-0055.
32. **AR-6481** [table, Goetia] Seal of the spirit Dantalion (black magic group); Figure: Goetic sigil drawn inside a single circle, captioned DANTALION; line sigil of crosses, small | words: Dantalion; loc 16 (powers), 16 (seal); src SOL-0055.
33. **AR-6525** [table, Goetia] Seal of the spirit Gremory (white magic group); Figure: Goetic sigil drawn inside a single circle, captioned GREMORY; line sigil of crosses, small c | words: Gremory; loc 20 (powers), 20 (seal); src SOL-0055.
34. **AR-8082** [table, Qabalah / Jewish] Shem Vayisa Vayet Kamea 5 (petition to authority); Layout: five Names over two rows of ring-ended signs and a ruled line with ringed ends | words: confirmed on page image: נמכ יחי מנה חהו ניה; loc 100; src ARCHIVE-UPLD-2026C-08.
35. **AR-7983** [table, Other / general] Yehonatan Eybeschuetz word square (Am Yisra'el chai l'olmei ad); Layout: a grid 15 cells wide and 19 high with a large Ayin in the centre and Dalet in the four corne | words: the phrase Am Yisra'el chai l'olmei ad; loc 143-145; src ARCHIVE-UPLD-2026C-08.
36. **AR-8091** [table, Agrippa / Magus] Celestial Alphabet (Agrippa, Gaffarel, Barrett, modern) and Gaffarel's; Layout: a four-column comparison table of the glyph for each letter; a second table gives a heavy 'f | words: the 22 Hebrew letters; loc 275-278; src ARCHIVE-UPLD-2026C-08.
37. **AR-7904** [table, Other / general] Shebriri pterygoma; Layout: diminishing triangle of six lines, the name losing its first letter each line (ShBRYRY, BRYR | words: Shebriri (Talmud, Pesachim 112a); loc 355-356; src ARCHIVE-UPLD-2026C-08.
38. **AR-7953** [table, Other / general] Ornate seal to increase personal prominence; Layout: a line-drawing of three spirals joined by curving and zigzag strokes, with words above and b | words: words at the top and two lines of names at the foot; loc 326-328; src ARCHIVE-UPLD-2026C-08.
39. **AR-7916** [table, Other / general] Abracadabra pterygoma; Layout: nine lines forming a downward-pointing triangle; each line drops the last letter of the line | words: Abracadabra; loc 376-377; src ARCHIVE-UPLD-2026C-08.
40. **AR-6677** [table, Folk / grimoire] Voodoo veve: Exorcise Demons; Figure: circle lettered 'MORTALITE BARON SAMEDI' around a figure in top hat with skull and cross | words: MORTALITE; BARON SAMEDI; loc 31-32; src SOL-0055.

All ready kamea grids are in the JSON with a `grid` field; the first 12 order-3 to order-9 examples can be found by filtering `grid` present.

## Needs the page re-read

Figures the records describe only in part (words not read, geometry not recorded, blank scan page, or partial list). Non-table kinds, one line each:

- AR-0594 [wall_or_standing] Portal Self-Initiation Ceremony (Spirit; Veil of Paroketh); loc 903-964; GDQ-0354; flag "partly"
- AR-1428 [vision] Transmitting the pronunciation of the Tetragrammaton; loc 787; KAB-0015; flag "partly"
- AR-1473 [vision] Utiseta (Sitting Out) - Northern vision quest for the fetch-animal; loc 165-169; NOR-0017; flag "blank"
- AR-1565 [wall_or_standing] GEMF 15.63-88 (PGM XII 14-95 part): making and consecrating the Eros paredros - ; loc pdf 100-103 (book 72-75); PGM-0010; flag "(?)"
- AR-5679 [vision] Appearance of Buer; loc 10-11; SOL-0009; flag "blank"
- AR-5724 [vision] Appearance of Decarabia; loc 26; SOL-0009; flag "blank"
- AR-5729 [vision] Appearance of Aym; loc 27; SOL-0009; flag "blank"
- AR-6087 [wall_or_standing] Receiving personal names and sigils (three gateways); loc 246-248; SOL-0036; flag "blank"
- AR-6195 [floor_circle] Circle of arte and Staff (Hollenzwang); loc 3; SOL-0042; flag "not transcribed"
- AR-6196 [floor_circle] Circle with central triangle (Hollenzwang); loc 3; SOL-0042; flag "not transcribed"
- AR-6198 [floor_circle] Grand Circle of Solomon (Grimoire of Pope Honorius); loc 10; SOL-0042; flag "not legible"
- AR-6200 [floor_circle] The Master's Circle (Solomon's Key of Knowledge); loc 20; SOL-0042; flag "partly"
- AR-6205 [floor_circle] The Triangle of Arte (manuscript, Sloane 2731 style); loc 26; SOL-0042; flag "as legible"
- AR-6207 [floor_circle] Solomon's Brazen Vessel (Goetia); loc 26; SOL-0042; flag "not transcribed"
- AR-6208 [floor_circle] Schemhamphoras Seal, Obverse (Sixth and Seventh Books of Moses); loc 28; SOL-0042; flag "not transcribed"
- AR-6209 [floor_circle] Schemhamphoras Seal, Reverse (Sixth and Seventh Books of Moses); loc 28; SOL-0042; flag "as legible"
- AR-6210 [floor_circle] Circle for the first hour of the Lord's day, in Spring-time (Heptameron of Peter; loc 30; SOL-0042; flag "too small"
- AR-6211 [floor_circle] Circle for invoking Satquiel (Sworn Book of Honorius, Driscoll edition, "on a th; loc 33; SOL-0042; flag "too small"
- AR-6215 [floor_circle] Golden Talisman (A True and Faithful Relation, John Dee); loc 37; SOL-0042; flag "as legible"
- AR-6216 [floor_circle] Grand Circle of Arte showing the twelve banners and entrance gate (rendered by t; loc 37; SOL-0042; flag "as legible"
- AR-6217 [floor_circle] The Great Circle of the Quarters (after John Dee; rendered by the author); loc 37; SOL-0042; flag "not transcribed"
- AR-6218 [floor_circle] Blood-Acre: Circle-Seal of the Sacred Alphabet (Chumbley, Azoetia); loc 38; SOL-0042; flag "not transcribed"
- AR-6221 [floor_circle] Watchtowers (Robert Fludd); loc 44; SOL-0042; flag "as legible"
- AR-6223 [floor_circle] Talisman of Arbatel (Arbatel of Magick); loc 45; SOL-0042; flag "as legible"
- AR-6229 [floor_circle] Variant circle of the Black Pullet / Grand Grimoire (caption: "Variant of Figure; loc 54; SOL-0042; flag "as legible"
- AR-6230 [floor_circle] Goetic Circle of Black Evocations and Pacts (Eliphas Levi, Transcendental Magic); loc 54-55; SOL-0042; flag "as legible"
- AR-6231 [floor_circle] Circle for locating treasure (Sixth and Seventh Books of Moses, title page of th; loc 55; SOL-0042; flag "too fine"
- AR-6236 [floor_circle] Ouroboros-circle and rod of art (Treasure of the Old Man of the Pyramids); loc 68; SOL-0042; flag "not transcribed"
- AR-6290 [floor_circle] Consecration Circle (Figure 19c); loc 76,81; SOL-0050; flag "partly"
- AR-8161 [wall_or_standing] Tin tablet of the 4x4 letter square with the Israfil invocation; loc 62-65; ARCHIVE-UPLD-2026D-01; flag "blank"
- AR-9177 [wall_or_standing] Love and reconciliation between spouses: put in a teapot (?) and sprinkled at th; loc 276-277; ARCHIVE-UPLD-2026D-15; flag "uncertain"
- AR-9179 [around_operator] Love: bury for marriage, rub, drink, proved - quartered square with hexagram and; loc 284-285; ARCHIVE-UPLD-2026D-15; flag "(?)"
- AR-9334 [wall_or_standing] The tablet and 9x9 square of the ta (nine ta's and five ha's); loc 136-138; ARCHIVE-UPLD-2026D-18; flag "blank"

Table-kind figures needing a re-read, grouped by record (634 entries):

- ARCHIVE-UPLD-2026D-07: 125 figures (first: AR-8294, AR-8300, AR-8301, AR-8302)
- TAN-0003: 75 figures (first: AR-7328, AR-7329, AR-7330, AR-7331)
- SOL-0078: 73 figures (first: AR-6956, AR-6957, AR-6958, AR-6959)
- UNC-0013: 45 figures (first: AR-7667, AR-7668, AR-7669, AR-7670)
- ENO-0009: 44 figures (first: AR-0457, AR-0458, AR-0459, AR-0460)
- SOL-0091: 24 figures (first: AR-7288, AR-7289, AR-7290, AR-7291)
- ARCHIVE-UPLD-2026D-13: 19 figures (first: AR-9001, AR-9004, AR-9012, AR-9013)
- SOL-0055: 18 figures (first: AR-6561, AR-6566, AR-6568, AR-6569)
- ARCHIVE-UPLD-2026C-08: 17 figures (first: AR-7894, AR-7909, AR-7911, AR-7914)
- ENO-0014: 16 figures (first: AR-0501, AR-0502, AR-0503, AR-0504)
- PLM-0035: 14 figures (first: AR-5377, AR-5378, AR-5379, AR-5380)
- ARCHIVE-UPLD-2026D-15: 14 figures (first: AR-9144, AR-9145, AR-9146, AR-9147)
- ARCHIVE-UPLD-2026D-04: 13 figures (first: AR-8217, AR-8219, AR-8220, AR-8225)
- PLM-0023: 10 figures (first: AR-2151, AR-2152, AR-2155, AR-2157)
- PLM-0029: 10 figures (first: AR-5267, AR-5268, AR-5269, AR-5270)
- SOL-0024: 10 figures (first: AR-5882, AR-5883, AR-5884, AR-5936)
- ARCHIVE-UPLD-2026D-02: 9 figures (first: AR-8165, AR-8168, AR-8171, AR-8172)
- PLM-0018: 7 figures (first: AR-1988, AR-1994, AR-2002, AR-2005)
- SOL-0007: 7 figures (first: AR-5619, AR-5626, AR-5628, AR-5632)
- PLM-0016: 6 figures (first: AR-1928, AR-1929, AR-1930, AR-1931)
- SOL-0041: 6 figures (first: AR-6150, AR-6153, AR-6186, AR-6187)
- PLM-0021: 5 figures (first: AR-2056, AR-2061, AR-2062, AR-2064)
- UNC-0040: 5 figures (first: AR-7748, AR-7749, AR-7750, AR-7754)
- ARCHIVE-UPLD-2026D-10: 5 figures (first: AR-8651, AR-8653, AR-8689, AR-8690)
- KAB-0009: 4 figures (first: AR-1314, AR-1317, AR-1323, AR-1326)
- ARCHIVE-UPLD-2026D-11: 4 figures (first: AR-8975, AR-8981, AR-8985, AR-8986)
- CHA-0014: 3 figures (first: AR-0419, AR-0421, AR-0438)
- PGM-0010: 3 figures (first: AR-1580, AR-1597, AR-1610)
- SOL-0003: 3 figures (first: AR-5608, AR-5609, AR-5618)
- SOL-0040: 3 figures (first: AR-6114, AR-6115, AR-6116)
- ARCHIVE-UPLD-2026D-03: 3 figures (first: AR-8200, AR-8201, AR-8210)
- ENO-0027: 2 figures (first: AR-0527, AR-0528)
- PLM-0026: 2 figures (first: AR-5172, AR-5174)
- SOL-0015: 2 figures (first: AR-5763, AR-5795)
- AST-0014: 1 figures (first: AR-0072)
- CHA-0010: 1 figures (first: AR-0258)
- GDQ-0034: 1 figures (first: AR-0544)
- GDQ-0280: 1 figures (first: AR-0567)
- GDQ-0422: 1 figures (first: AR-0761)
- KAB-0015: 1 figures (first: AR-1403)
- PLM-0002: 1 figures (first: AR-1744)
- PLM-0004: 1 figures (first: AR-1751)
- PLM-0011: 1 figures (first: AR-1819)
- PLM-0012: 1 figures (first: AR-1874)
- PLM-0013: 1 figures (first: AR-1879)
- PLM-0030: 1 figures (first: AR-5339)
- PLM-0038: 1 figures (first: AR-5456)
- PLM-0039: 1 figures (first: AR-5475)
- PLM-DRV-001: 1 figures (first: AR-5538)
- SOL-0009: 1 figures (first: AR-5672)
- SOL-0027: 1 figures (first: AR-6028)
- SOL-0036: 1 figures (first: AR-6056)
- SOL-0050: 1 figures (first: AR-6288)
- SOL-0063: 1 figures (first: AR-6764)
- SOL-0080: 1 figures (first: AR-7149)
- SOL-0081: 1 figures (first: AR-7161)
- SOL-0086: 1 figures (first: AR-7263)
- THE-0005: 1 figures (first: AR-7591)
- ARCHIVE-UPLD-2026D-09: 1 figures (first: AR-8569)
- ARCHIVE-UPLD-2026D-17: 1 figures (first: AR-9286)
- ARCHIVE-UPLD-2026E-01: 1 figures (first: AR-9338)
- ARCHIVE-UPLD-2026E-05: 1 figures (first: AR-9496)

Table-kind entries with no inscription words at all (geometry may be present, words absent): 5481. Kamea grids not verified or incomplete: 819.

## Ten overlay ideas the records support

1. **Heptameron triple circle, filled by hour and day.** Three circles of nine feet a hand's breadth apart, with nine ordered inscriptions in the middle circle (hour, hour angel, angel sigil, day angel and ministers, season, spirits and presidents, sign head, earth name, Sun and Moon names), four angel names outside, four pentagons and four divine names with crosses. The user picks a date and the overlay writes the ring. Sources: SOL-0042 pp29-30 (AR entry "Heptameron: making the circle of art"), CHA-0014 pp100-101, SOL-0021 pp808-815, SOL-0065 (Rudd); the SOL-0042 app_features entry already proposes a ratio-drawing builder. Names per hour come from the Heptameron tables, so mark them unverified until read.
2. **Goetia circle with the triangle two feet off.** Nine-foot double circle with a coiled serpent carrying the Hebrew names of the first nine Sephiroth, red central square marked "Master", hexagram and pentagram outside; Triangle three feet across set two feet from the circle, base to the circle, apex to the spirit's quarter, Michael inside, three names outside in red. Sources: SOL-0074 pp38 and 50, SOL-0086 p55, SOL-0038 (Fig. 2, circle with inner triangle and three stations). Colours are in the record; the serpent's name text still needs a page read.
3. **Four-quarter vowel square and Demon Kings.** A 1.5 m floor square with vowels glowing in sequence as the operator turns, and four 1 m figures at 3 m radius at the cardinal points (bear, bird, uraeus ouroboros, armoured figure with snakes). This is the only record with an explicit ar_visuals field. Source: PGM-0013 ar_visuals, pp167-175.
4. **Four flaming pentagrams by element, with archangel stations.** Invoking Pentagram rituals for Water (EHEIEH), Fire (ADNI), Air (YHVH) and Earth (AGLA), with Raphael before, Gabriel behind, Michael right, Uriel left. These records give the divine names and archangel positions exactly. Sources: UPLD-2026B-02 to 05 (Sanctuary of Maat), GDQ-0417 (Supreme Invoking and Banishing, pp492-502), GDQ-0354 p173-174, GDQ-0421 (Liber O versions). Greater and supreme forms differ per source, so the app should offer them as separate toggles.
5. **Lesser and Greater Hexagram in the air.** Hexagram of each planet traced at the quarters, including the unicursal invoking/banishing hexagram in the Queen-scale colour with ARARITA. Sources: GDQ-0417 pp510-517 (Lesser Ritual of the Hexagram, invoking and banishing, with the Qabalistic cross first) and KAB-0007 pp289-290 (unicursal hexagram of Sun, traced in gold with ARARITA). The record text gives the steps but not a drawn geometry, so the hexagram shapes need to come from the app's own template.
6. **Planetary kamea on the table.** Draw a verified kamea at scale on the tabletop and let the user trace the sigil path of a name over it. PLM-0024 supplies 2863 verified grids with order, planet and magic sum; PLM-0014 lists seven kamea whose grids are not yet verified in the record (they need a page check); HGA-0002 and HGA-0007 supply Abramelin word squares.
7. **Seal-of-the-day and talisman charging bench.** A table overlay for the seven seals of the day (Gabriel, Samael, Raphael, Sachiel, Anael, Cassiel, Michael) with the Olympic seals, the 44 pentacles of Solomon (SOL-0007) and Picatrix images (GDQ-0422, PLM-0027). The day seals have exact words in SOL-0055 p3; PLM-0002 (the seven pantacles) is listed in the re-read section because its words are partial. The overlay shows the plate, metal and hour from the same record where given.
8. **Candle-dressing and layout guide.** Show the five tapers on quarter heads in a pentagram on the altar (Chesed candle rite), the four quarter candles of the circle-casting kit, and the carving/dressing steps for poured and dressed magickal candles. Sources: REF-0001 pp140-141, AST-0008 (Creation of a Magickal Candle, two methods, and To Cast a Circle and Call the Quarters), GDQ-0267.
9. **Black mirror and lamp/bowl divination set-ups.** Positioning guides for the black mirror, Cagliostro's water-glass and flame, the Leyden papyrus lamp divination (PGM-0007 p18: fix North by the Foreleg; also SOL-0087 pp164-165), the oil-bowl and honey-bowl visions, and the Table of Practice with scrying medium (SOL-0003). Sources: AST-0009 pp35-38, PGM-0007 p18, CHA-0006 pp55 and 58-59, GDQ-0280, SOL-0003.
10. **Walkable Tree of Life and Path of Tau journeys.** The owner's direction: walk the paths and enter a Sephirah. The records carry journey scripts for the 32nd Path of Tau down to the 27th Path of Peh (GDQ-0354), the Path of Daleth and Guided visualization into Chesed (GDQ-0355), plus the Middle Pillar (GDQ-0303, GDQ-0354, GDQ-0355, KAB-0007). Each entry's `what_to_draw` lists the temple furniture, colours and guardians as the record states them; no record specifies door-sized Tarot trumps; the Tarot records (DIV-0014, DIV-0033, DIV-0037) were not mined for overlay geometry, so that part has to be built from the app's own trump data.
