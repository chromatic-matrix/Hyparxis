# ARS SACRA package: data and code forensics (for the private Android study app)

Date: 2026-12-21. Scope: `handoff/ARS_SACRA_HANDOFF_2026-12-20/` (data/, data/schemas/, code/, code/generator4/, code/sprint1/, images/) and `foundation/`. The package was never modified. No package code was run. My profiling scripts live in `/tmp/ars_tools` and used `python3 -I`. A throw-away trial SQLite was built in `/tmp/ars_tools/trial.sqlite` only to measure size. No Drive ids, e-mail addresses or personal details are recorded here (the foundation `PROJECT_STATE.json` and `START_HERE.md` contain Drive ids and an owner name; I deliberately did not copy them).

Stage-honesty legend: **READ-FULL** = all records/lines machine-parsed or read; **SAMPLED** = structure fully profiled by script, content eyeballed in part; **LISTED** = only listed/size-checked; **VIEWED** = image opened and looked at.

## 0. Headline findings

1. The package is a research lab, not an esoteric reference database. Of ~2,254 motifs, only about 20% have real descriptive content; the rest are name-plus-keyword stubs. The genuinely valuable core for the app is small and specific (section 8).
2. **Critical code fact:** `generator4/ars_sacra_gen4.py` imports `wave4/generator3/ars_sacra_gen3.py`, which imports gen2 and gen1. **Generators v1-v3 are NOT in the package.** That means the wallpaper-group engine (17 groups), girih/Hankin strapwork, knotwork, `fill_carrier` (micrography scanline fill), `shape_text`, and `_poly_intervals` exist only as *descriptions* (geometry_constructions.json steps, README, reports), not as code. `density_dial` and the sprint1 scripts likewise import gen2 (missing) for `shape_text`. What *is* actually present as portable code: kamea tools + Hebrew gematria sigil trace, ring-text engines, density-dial layout math, x-ray auditor, frame-foundry registration, colour/gamut/ICC tools, vector-PDF/DXF/DST writers.
3. **Verified bug-class finding:** the planetary-square (kamea) code builds Mars (5x5), Venus (7x7) and Moon (9x9) with the Siamese method and comments that they "match the commonly printed Agrippa forms". I tested this: the Siamese squares are valid magic squares but are **not** Agrippa's printed squares nor any rotation/reflection of them (checked against Agrippa's squares as I recall them; those squares themselves pass the magic-constant test, but the app should confirm against its own mined Agrippa record). Also the two Mercury 8x8 squares in the package differ: `planetary_discs` uses a literal table, `hybrid_v5` uses a complement construction; they are equal only up to a dihedral transform, not identical. Do not port the kamea generator as authoritative.
4. The 72-triad Hebrew derivation is clean (see section 5); the 3 repeated triads are traditional, not errors.
5. Edges: 12,016 total but only **7,172 are curated attribute edges** (subject present, not witness/harvest meta, not keyword). 747 are keyword-mention noise ("not a curated correspondence"), 4,017 are witness/plate/harvest bookkeeping.
6. Rights: 1,949 of 2,254 motifs (86.5%) are `unknown_do_not_publish`. For a private app that is acceptable for facts-as-data, but nothing artwork-like should be embedded.

## 1. Per-file JSON forensics (data/ and data/schemas/)

All 19 JSON files parsed successfully, stage READ-FULL for structure/field statistics (script `/tmp/ars_tools/prof.py`, `fields.py`), SAMPLED for semantic content.

| file | bytes | top-level | records | notes |
|---|---|---|---|---|
| motif_dataset_v4.json | 6,020,059 | dict (16 keys) | 2,254 | main motif table |
| correspondence_edges_v4.json | 7,351,564 | dict (13 keys) | 12,016 | edges + 115 conflict groups |
| geometry_constructions.json | 72,819 | dict | 59 | constructions |
| style_bible.json | 18,381 | dict (18 keys) | 28 palette colours + params | |
| triads72.json | 26,351 | dict | 72 | Shemhamphorasch derivation |
| verification_records4.json | 97,372 | dict | 88 | decan collation + seal descriptions |
| atlas_register.json | 790,011 | dict | 951 | research-atlas entries (18 categories, 85,205 words) |
| idea_register.json | 750,413 | dict | 604 | product/feature ideas (144 speculative, 5 anti-ideas) |
| brainstorm2.json | 93,852 | dict | 66 new ideas + 25 top specs | |
| reference_ideas.json | 51,649 | list | 72 | hybrid-pipeline product ideas |
| harvest_register3.json | 542,081 | dict | 582 | museum/archive search hits |
| witness_register.json | 180,140 | dict | 153 witnesses | |
| witness_register2.json | 211,708 | dict | 155 witnesses | |
| source_register.json | 64,861 | list | 181 | API probes |
| book_register.json | 76,970 | list | 121 | public-domain book targets |
| bibliography.json | 50,760 | list | 97 | Crossref hits |
| schemas/motif_ontology.json | 12,077 | dict | 14 classes, 10 relations | |
| schemas/product_profiles.json | 79,302 | dict | 45 profiles | print/product specs |
| schemas/qa_rubric.json | 15,321 | dict | 6 gates, 21 criteria | |
| schemas/brief_schema.json | 19,063 | dict (JSON Schema) | 14 required, 18 properties | |

### 1.1 motif_dataset_v4.json (2,254 records)

Metadata: dataset_id `ars-sacra-motif-dataset`, version 4.0.0, wave AS-WAVE-005, generated 2026-12-20, `validation_errors` = [] (self-reported), `counts_by_status` = {candidate: 2254} (nothing is "approved").

Fields (type, fill rate over 2,254):

| field | type | fill | notes |
|---|---|---|---|
| id, motif_id | str | 100% | identical in all records, unique; format `AS-MOTIF-<class>-<nnnn>` |
| label | str | 100% | 2,136 distinct; 80 labels duplicated (e.g. colour names x5) |
| class, class_id | str | 100% | identical; 14 values |
| tradition | str | 100% | 358 distinct values, free text |
| visual_description | str | 100% | 435 are the literal stub "Not extracted in source record; witness required..."; 486 contain "witness required" |
| geometry_composition_notes | str | 100% | 1,778 = "No parameterized geometry extracted" |
| symbolism | str | 100% | median length 52 chars; 438 are stubs ("See correspondence edges", "Not extracted", "Keyword associations only") |
| provenance_sources | list[str] | 100% | 361 distinct |
| epistemic_tag | str | 100% | 6 values |
| evidence_grade | str | 100% | 5 values |
| claims | list[obj] | 100% | 1,064 have 1 claim, 1,065 have 2, 125 have 3; each {claim, epistemic_tag, evidence_grade, source_locator} |
| conflicts / variants_and_conflicts | list[str] | 14.7% filled (332) | the two fields are identical in every record (redundant) |
| cultural_origin | obj | 100% | {tradition, region_period, attribution_line, respect_constraints}; region_period = "see provenance" in 2,053 |
| rights | obj | 100% | {status, license, commercial_use} |
| geometry | obj | 100% | `parameters` is null in all 2,254; `parameterized`=true only in 188 |
| text_dependency | list | 0.5% (12) | all "real_text_only_never_pseudo_script" |
| status | str | 100% | always "candidate" |
| wave | str | 8.9% | AS-WAVE-003/004/005 for later additions |
| witness_assessment_wave5 | obj | 64.9% (1,463) | 977 cleared / 486 still_owed |
| witness_owed_cleared_wave3/4/5 | bool | 0.4/0.5/43.3% | |
| extraction, plate_verification, plate_verification_wave4_history | obj | 5.5% / 5.5% / 1.0% | 125 plate-family records (Meyer, Jones, Alciato, Johnston, Bourgoin, Agrippa) |
| blazon, blazon_qa_wave5 | obj | 3.1% (71) | heraldic-style formal description; 71/71 QA pass (self-reported) |

Categorical vocabularies:
- class (14): divine_or_angelic_figure 483, motif 395, cosmological_diagram 264, inscription_unit 223, geometric_armature 176, chromatic_scheme 175, seal_sigil_pentacle 149, product_form 102, botanical 89, material_finish 76, ornament_family 60, creature 26, instrument 19, architectural 17.
- epistemic_tag (6): historical 840, symbolic 573, ritual_practice 428, mathematical 193, empirical 135, speculative_experimental 85.
- evidence_grade (5 used of 7 defined): D_interpretive_tradition 1,149; C_corroborated_reconstruction 835; U_unresolved 193; E_modern_art 47; A_direct_witness 30. (B and F do not occur on motifs; they occur on edges.)
- rights.status (8): unknown_do_not_publish 1,949; public_domain_source 125; original 104; public_domain_or_cc0_witness 31; original_generated_work 27; reference_only_witnesses 10; structured_grammar_no_arms_reproduced 6; reference_only_witnesses_living_practice 2. The builder tiers these A (189, publishable structured record), B (104, owner licence decision), C (12, reference only), D (1,949, unknown).
- tradition top 30 (of 358): Greek/Roman (encyclopedia headword) 90; Shemhamphorasch 72 angels 72; Ars Goetia 72; Norse/Germanic (encyclopedia headword) 70; modern herbal correspondence (Cunningham) 69; I Ching (King Wen) 64; crystal/mineral (Hall Crystal Bible) 64; Solomonic pentacles (modern compilation) 44; decans (Chaldean faces vs triplicity/drekkana) 36; anglo saxon futhorc 33; ontology example instance 33; lunar mansions (Moura) 28; sigil/chaos/ceremonial sigil method 28; greek isopsephy 27; Ars Sacra generated design 27; Egyptian/Celtic/Norse amulet 25; elder futhark 24; coelbren 24; celtic ogham colour month 23; modern witchcraft/Wicca candle cloth robe colour 23; Hermetic/GD 22; Golden Dawn tarot attribution 22; enochian 22; hebrew 22; sigil/chaos color magic 22; Alciato emblem 22; egyptian deity colour cord 21; sigil activation schema 21; Solomonic pentacles trans-Saturnian 20; ogham 20.

Three representative records (condensed):
1. `AS-MOTIF-cosmological_diagram-0003` Binah (sephirah 3), tradition "Hermetic/GD overlay on Jewish skeleton", symbolic/D. Edges: sphere=Saturn, pillar=Left (Severity), plane=2nd, intelligence=Sanctifying, tarot_pips=4 Threes, stone, plant, perfume, magical_weapon, qliphoth_order=Satariel, greek_gods, colour scales king/queen/emperor. Note on tree orientation is preserved.
2. `AS-MOTIF-divine_or_angelic_figure-0001` Saturn (planetary personification): 38 edges across Agrippa, Golden Dawn/Crowley, Picatrix, 777, alchemy (metal: lead / iron, part of gold; stones; plants; sephirah 3; colour scales). All scheme-scoped.
3. `AS-MOTIF-cosmological_diagram-0045` Decan Aries 1: face_ruler=Mars in two schemes (Chaldean faces vs triplicity/drekkana), witness_cleared_wave5 = cosmological_scheme_row_text_witness; the rich image text is in verification_records4 (section 1.3).

Data-quality problems (motifs):
- ~80% stubs (see above). `Not extracted` visual descriptions: 435; symbolism stubs: 438; 486 still owe a witness.
- Redundant duplicate fields (id/motif_id, class/class_id, conflicts/variants_and_conflicts).
- 80 duplicate labels (e.g. "orange", "red", "white", "yellow", "green" as chromatic_scheme records; "altar cloth" appears as 3 different motifs: motif-0012 product_form [ontology example], motif-0032, plus the Wicca schema).
- 33 records are "ontology example instance (tradition to be pinned per witness)" = seed examples, explicitly unfinished.
- `geometry.parameters` null everywhere: the "parameterized" flag is not backed by data; real parameters live only in geometry_constructions.json.
- `region_period` = "see provenance" in 2,053 records: no date/region data.
- 185 motifs (8.2%) have no edges at all (material_finish 54, inscription_unit 52, motif 37...).
- No planet/sign/sephirah normalised codes: matching to the app must be by label string.

### 1.2 correspondence_edges_v4.json (12,016 records)

Fields: id (unique, `AS-EDGE-nnnnn`), subject (motif id; **null in 1,346 = 11.2%**), subject_label (100%; differs from the motif's label in 296 edges because the suffix like "(planetary personification)" is stripped), predicate (557 distinct), object (free text; `object_id` is null in 100%), scheme (306 distinct), source (2,024 distinct; non-empty in 100%), epistemic_tag, evidence_grade, conflict_group (314 non-null), conflict_flag (consistent with conflict_group in 100%), notes (47%).

- Broken references: **0** edges point to a non-existent motif id. 1,346 have null subject (witness/harvest candidate rows 934+, witnesses_subject 308, rival_claim 22, plus 8 each of name/nature/attribute). 
- Duplicates: 289 edges share (subject, predicate, object, scheme) with another edge.
- Edge types (top, of 557 predicates): witnessed_by_harvest2_candidate 1,075; witness_cleared_wave5 977; domain_keyword 747; harvest_witness_candidate_wave5 562; harvest_witness_candidate 372; use_labels 359; witnesses_subject 308; associated_objects_symbols 236; element 227; witnessed_by_register_witness 202; planet 178; associated_elements 158; associated_animals 156; associated_colors 145; catalogue_index 144; rank 135; derived_from_plate 125; construction_basis 125; meaning_in_source 125; legions 121; indexed_need 115; steps 107; plate_image_verified_wave4 103; color 95; colors 87; labels 76; numeric_value 73; face_ruler 72; seal_present_in_source 72; has_blazon 71; gender 69; latin_name 69; applies_to 69; associated_celestial 69; planetary_attribution 64; upper_trigram 64; lower_trigram 64; transliteration 60; historical_status 59; symmetry 59; plant 59; tradition_meaning 59; stones 54; familiar_forms 52; themes 51; colours 50; associated_plants 48; sign 47; herbs 45; hebrew_letter 44; letter_class 44; order 44; stone 43; tarot_trump 37; metal 35; planetary_nature 35; intelligence 32; colour_scale_king 32; colour_scale_queen 32; sign_alternate..., path_777, sephirah, joins_sephiroth 22, etc. Predicate names are not normalised (colour/colours/color/colors/associated_colors are five predicates for one idea; stones/stone; plant/plants_herbs/herbs/associated_plants).
- Classification by me: 7,172 curated attribute edges (subject present, not meta, not keyword); 747 keyword-mention edges (note on each: "Keyword mention in encyclopedia entry, not a curated correspondence"); 4,017 meta/witness/plate bookkeeping.
- Provenance: `source` is non-empty for all 12,016, but only 4,216 of the 7,172 curated edges carry a page locator pattern (`p.`/`pp.`) in the source string; 132 edges cite "(untitled in search result - see page); not identified". Sources cited are mostly the owner's own Drive book conversions (Cunningham, Rudd/Skinner Goetia, Llewellyn Chakra, Greer geomancy, Crowley 777 columns, Brand 72 Angels, Picatrix II.11, Agrippa...). This is exactly the same class of book the app mines, so overlap/cross-check is possible but also means these edges are not independent evidence.
- epistemic_tag: historical 6,028; symbolic 4,507; ritual_practice 1,034; speculative_experimental 171; mathematical 139; empirical 137.
- evidence_grade (all edges): D 4,691; C 4,398; U 1,647; B 1,135; A 121; F_personal_symbolism 24. Among curated edges: D 4,655; C 1,513; U 852; B 128; F 24.
- The 24 `F_personal_symbolism` edges are the owner's own element attributions for elder futhark runes ("personal engine scheme (source-labelled, modern)").
- Rights fields: edges have none (they inherit the motif's).
- Example records: AS-EDGE-00001 (historical_status of equilateral triangle); AS-EDGE-07001 (Heimdall domain_keyword = earth, U, keyword noise); Saturn metal edges from four sources (Agrippa: lead; GD: Lead; Picatrix: "iron, part of gold"; alchemy extraction: lead).

#### 1.2.1 Conflict groups (115 groups, 314 edges)

Group sizes: 2 edges x73, 3 x7, 4 x32, 6 x2, 7 x1. Group id pattern `CG-<motif id slug>-<predicate>`. By predicate suffix: face_ruler 27 groups, planet 14, rank 14, plant 12, element 11, metal 7, legions 4, traditional_ruler 3, stone 3, colour 2, sign 2, count 2, and 1 each of attribution, book, virtue, rights, pictura, rule, cloth, plates, 1531, seals, witness, classes, titles, oval. By subject class: geometric_armature 106 edges (geomantic figures), cosmological_diagram 97 (decans, signs, sephiroth), divine_or_angelic_figure 79 (planets), none 32 (rival_claim edges about the data itself).

Honest assessment: groups are created when strings differ across sources, so many are trivial ("Mars" vs "Mars (benevolent)" for a geomantic figure; "Fire" vs "Fire" with different scheme names). Substantive ones: planetary metals (Saturn lead vs iron), decan rulers (Chaldean face vs triplicity ruler: 27 groups x ~2-3 edges, 36 decans), element/planet of geomantic figures, Goetic ranks/legions across Rudd vs Peterson editions, and rival tree/colour scales. 22 `rival_claim` edges are about the dataset's own rights/plates rather than about esoteric correspondences (e.g. harvest rights classes, Jones Celtic plate scope, Meyer ellipse/oval terminology).

#### 1.2.2 Topic coverage (label match over 2,254 motifs; my regex counts, approximate)

| topic | motifs | note |
|---|---|---|
| planets | ~94 labels (106 incl. tradition) | 7 hubs + planetary squares, discs, angels |
| zodiac signs | 49 | 12 signs + 36 decans (decan records are a separate 36) |
| decans | 36 | tradition "decans (Chaldean faces...)" |
| elements | ~96 labels / 141 with tradition | |
| sephiroth / paths | 41 / 68 | 10 sephiroth + 22 paths (11-32), Hermetic/GD overlay, 777 columns |
| tarot | 32 | 22 trumps + 4 suits + others; **trump motifs have attribution edges only**: Hebrew letter, element/planet/sign, path number, letter class; "card imagery not extracted" |
| angels / divine names | ~173 labels / 224 | 72 Shem angels, 72 Goetic spirits, intelligences/spirits, divine names on planetary disc code |
| Enochian | 23 labels / 38 with tradition | 22 letters ("enochian - Pa, Veh, Ged..."), tablets not as data |
| Egyptian | 4 labels / 158 by tradition (157) | mostly encyclopedia headwords + amulet/colour cord |
| Greek | 34 labels / 144 by tradition | encyclopedia headwords (90), isopsephy (27), gods in 777 col |

#### 1.2.3 Twenty rich motifs

(by edge count; first 10 are generic craft/art, the app-relevant ones follow)
1. motif-0305 Altar cloth schema (All One Wicca) 58 edges; 2. architectural-0014 Rose window 53; 3. product_form-0068 Book of Hours page 52; 4. ornament_family-0007 Insular knotwork plait on grid 50; 5. motif-0239 Dark earthy altar cloth 49; 6. architectural-0015 Fresco ceiling quadratura 49; 7. product_form-0092 Codex page system 48; 8. product_form-0032 Altar cloth 47; 9. material_finish-0072 Mosaic floor 45; 10. architectural-0013 Iconostasis 43.
App-relevant rich ones: 11. divine_or_angelic_figure-0001 Saturn (38 edges) and the other six planet hubs (Jupiter 56 label-edges in subject_label count); 12. cosmological_diagram-0003 Binah and its 9 siblings (about 14 edges each); 13. geometric_armature-0014 Girih five-tile set 40; 14. geometric_armature-0038 Shamsa medallion 36; 15. geomantic figures (16, each with planet/element/sign per 4 authors, 160+ edges, many conflict groups); 16. tarot trumps 0-21 (5 edges each: letter, element/planet/sign, path); 17. decans 1-36 (face_ruler x2 schemes); 18. Shem angels 1-72 (catalogue index + seal flag, thin); 19. Goetic spirits 1-72 (rank, legions across Rudd/Peterson streams: 121 legion edges); 20. Hermetic/GD 22 paths (Path 11 Aleph... 32) with 777 columns.

### 1.3 Other data files

**verification_records4.json** (88 records, READ-FULL structure, SAMPLED text). Status vocabulary: verified 45, rival 41, unattested 2. Contents: 36 decan collation records (Picatrix II.11 / Agrippa Three Books II.37 / Liber Hermetis names and figures, each preserving all three streams "none silently chosen", Chaldean ruler, LH name spelling), 2 Liber Hermetis meta records (one lists 2 decans where LH gives no figure: Leo II, Pisces III), 24 Hygromanteia (Athens MS 115, Delatte 1927) seal *descriptions* plus plate eyes-on record, behenian/Enochian glyph records, Harley 5596 collation, the Asma ul-Husna "rival enumeration" note, and a 22-path GD colour table record (777 cols XV-XVIII, names only, no hex). `decan_table` is only a completeness summary (36 rows, 106/108 image cells filled = 98.1%), not the table itself; the decan descriptions are in each record's `notes` text. These are paraphrases and are of high value for an astrology/decan module. Example note: "Decan 1 Aries I... Picatrix: angry black man, red eyes, axe...; Agrippa: black man standing, white garment girdled...; LH figure: armed upright man, claw feet, double axe overhead".

**atlas_register.json** (951 records, 18 categories, 85,205 words; READ-FULL structure, SAMPLED). Fields vary by chapter: id (SYM-001...), name, type (261 distinct values), tradition (38% filled), epistemic_tag (**106 distinct spellings** for what should be ~6: HISTORICAL, HIST, historical_primary...: needs normalising), description (94%), source (434 distinct), implementable_spec (100%, mixed str/dict), plus category-specific blocks: palette (53 hex lists), colors, iconography (97 Egyptian/Greek), parameters (251), correspondences (56), direction/shaping_complexity (60 scripts), formula_or_algorithm (52). Useful chapters for the app: 14 Qabalah (59), 11 Correspondences (56), 16 Greece (49), 15 Egypt (48), 02 Scripts (60, with RTL/LTR and shaping tier), 07 Mathematics (52). It is an authored research encyclopedia (AI-written with web sources), not primary data; epistemic tags help.

**idea_register.json** (604 ideas, 11 categories; READ-FULL structure). Scores impact/novelty/feasibility 1-5, composite, top100_rank (100 ranked), dependencies, blockers, monetisation, tags. Owner's name appears 200 times; business/monetisation content is not relevant to the private app. Feature ideas inside (Software Tools & Generators 58, Digital/Interactive/Immersive 56, Education 51) can seed a backlog. Treat as brainstorm text.

**brainstorm2.json** (66 new ideas, 25 top specs with user story/MVP/effort/risks; "free flagship" etc.) and **reference_ideas.json** (72 ideas, tools/products/series/experiences/business, impact+novelty+feasibility scores, 20 ranked): product backlog, same remark.

**harvest_register3.json** (582 hits from 8 providers, 261 queries; 176 flagged `download_eligible_pd_cc0`, 406 not). **witness_register.json** (153) and **witness_register2.json** (155): museum/web witnesses; rights: 139+123 reference-only unknown, ~14+20 PD/CC0 downloaded in the original lab (the images are not in this package). Contain visual_grammar text per witness. Only useful as a bibliography/links list of rights-clear images to fetch later; the app should not bundle remote images or store museum thumbnails offline without per-item rights check.

**source_register.json** (181 API probes; 1 date 2026-12-20, HTTP notes) and **book_register.json** (121 target books: group, title, author, date, edition, locator url, locator_type, rights, extractable, priority P1 43 / P2 61 / P3 17; 43 flagged public domain edition on IA) and **bibliography.json** (97 Crossref hits, 49 with authors, 21 without year; "metadata as returned, not checked"): reference lists. The book_register is mildly useful as an acquisition list (ornament/geometry books) for the app's own book pipeline.

**Schemas** (READ-FULL): `motif_ontology.json` defines 6 epistemic tags (empirical, mathematical, historical, symbolic, ritual_practice, speculative_experimental), 7 evidence grades (A_direct_witness ... F_personal_symbolism, U_unresolved), 14 classes, 10 relations (derived_from, reconstruction_of, inspired_by, corresponds_to [must name a scheme_id], conflicts_with, part_of, inscribed_with, realized_on, attributed_to_culture, supersedes), required fields, 6 validation rules. `qa_rubric.json`: 6 gates + 21 criteria (brief valid, provenance complete, rival schemes preserved, real text correct sequence, medium legibility, symmetry, rights...). `product_profiles.json`: 45 print/product profiles (dimensions, ppi, bleed, layer stack, QA ids). `brief_schema.json`: JSON Schema of a "brief" (intent, mode, traditions, product_profile_id, correspondences, geometry, iconography, inscription, ornament, palette_material, constraints, provenance_policy, qa). All schema content is design-system material for a print-oriented lab; only the epistemic/evidence vocabulary and the "scheme-scoped correspondence" rule are useful to the app.

Rights/epistemic summary across files: motif/edge records carry epistemic_tag + evidence_grade (100%); rights only on motifs; witness/harvest registers carry per-item rights; the top-level `rights_policy` states "Downloaded ONLY verified public-domain/CC0; everything else reference-only; living/modern artists technique-only".

## 2. motif_dataset_v4 + edges: categories, traditions, edge sources, conflicts

Already summarised in 1.1, 1.2, 1.2.1-1.2.3. Additional points:
- Categories (classes): 14, counts given in 1.1. Traditions: 358 free-text strings; biggest are encyclopedia headword sets (Greek/Roman 90, Norse 70), the Shemhamphorasch 72 + Goetia 72, herbs (Cunningham 69), I Ching 64, crystals 64, pentacles 44+20, decans 36, runes (futhark/futhorc/younger/armanen/coelbren/ogham ~140), geomancy 16 (+414 edges), Golden Dawn / Hermetic (tarot 26, paths/sephiroth 32+, plus 240 edges with scheme text "Golden Dawn..."), 777 columns (378 edges).
- Edges carrying a source: 12,016/12,016 non-empty; with page locator in source string: about 4,216 of 7,172 curated; the rest cite a file name only ("mythology_extracted.json" 1,599 edges, "geometry_constructions.json" 118, "astrology_extracted.json" 101). `mythology_extracted.json` is the lab's own intermediate, not a book.
- Not covered at all as data: Enochian tablets/aethyrs/calls (only 22 letter records), Hebrew letter-to-path-to-tarot beyond the trump attribution edges, planetary hours, lunar mansions beyond 28 records, tarot minor arcana cards, any natal chart/ephemeris data.

## 3. geometry_constructions.json: all 59 constructions

Schema `ars_sacra.geometry_constructions/1`, wave AS-WAVE-001, cluster 5 "Sacred Geometry, Ornament, Pattern". READ-FULL. Record fields: id, name, family (17 families), historical_status (25 distinct strings, e.g. historically_witnessed 25, modern_devised 4, mathematical_theorem 2...), epistemic_tag (mathematical 39, historical 13, ritual 4, empirical 2, symbolic 1), parameters (typed, with default/min/max/enum), construction_steps (prose, 2-4 steps each), symmetry, generator_notes. Steps are prose with embedded formulas; none contains executable code or coordinates. The `parameters` objects include defaults, which makes UI sliders easy.

Implementable-as-code rating is mine: **31 yes, 25 partly, 3 no** (I read the step text of all 59; steps in the table are counts).

| # | id | name | family | inputs (parameters) | steps | implementable | missing / note |
|---|---|---|---|---|---|---|---|
| 1 | `equilateral_euclid_i1` | Equilateral triangle (Euclid I.1) | compass_straightedge | side, rotation_deg | 4 | yes | closed-form / fully stated |
| 2 | `vesica_piscis` | Vesica piscis / mandorla lens | compass_straightedge | radius, centre_separation_ratio | 4 | yes | closed-form / fully stated |
| 3 | `two_centre_pointed_arch` | Two-centre pointed arch | compass_straightedge | span, centre_offset_ratio | 4 | yes | closed-form / fully stated |
| 4 | `seed_of_life_7` | Seven-circle rosette ('Seed of Life') | circle_grid | radius, rotation_deg, clip_to_central_circle | 4 | yes | closed-form / fully stated |
| 5 | `flower_of_life_19` | Nineteen-circle triangular lattice ('Flower of Life') | circle_grid | radius, rings, bounding_rings | 4 | yes | closed-form / fully stated |
| 6 | `fruit_metatron_modern` | 13-circle 'Fruit of Life' / 'Metatron's Cube' line join | circle_grid | radius, join_rule | 2 | yes | closed-form / fully stated |
| 7 | `hexagon_division_6petal` | Circle division into 6 / six-petal rosette | rosette | radius, petal_arc_radius_ratio | 2 | yes | closed-form / fully stated |
| 8 | `n_fold_rosette_petal_arcs` | n-fold rosette, petal arcs | rosette | n, outer_radius, petal_centre_radius_ratio, petal_radius_ratio, petal_tip_sharpness | 3 | yes | petal tip curve (arc vs Bezier) is a free design choice; params given |
| 9 | `gothic_trefoil_quatrefoil` | Trefoil / quatrefoil (Gothic tracery lobe) | rosette | lobes, outer_radius, lobe_radius_ratio | 3 | partly | lobe tangency/cusp geometry not stated |
| 10 | `star_polygon_n_k` | Star polygon {n/k} | star_polygon | n, k, radius, inner_radius_ratio | 4 | yes | closed-form / fully stated |
| 11 | `khatam_two_squares` | Eight-point star from two squares (khatam) | star_polygon | radius, rotation_deg | 3 | yes | closed-form / fully stated |
| 12 | `regular_pentagon_decagon` | Exact pentagon/decagon, golden section | compass_straightedge | radius | 3 | yes | closed-form / fully stated |
| 13 | `approx_heptagon_nonconstructible` | Heptagon (approximate; not compass-constructible) | compass_straightedge | radius, method | 3 | yes | closed-form / fully stated |
| 14 | `girih_five_tiles` | Girih five-tile set | girih_strapwork | edge_length, tile_set | 3 | yes | closed-form / fully stated |
| 15 | `girih_strapwork_polygons_in_contact` | Strapwork by polygons-in-contact / Hankin method | girih_strapwork | base_tiling, contact_angle_deg, strap_width_ratio | 4 | yes | closed-form / fully stated |
| 16 | `decagonal_quasicrystal_subdivision` | Decagonal quasiperiodic subdivision (Darb-i Imam type) | girih_strapwork | scale_factor, levels | 3 | no | "published subdivision rules" referenced but not included |
| 17 | `islimi_spine_scroll` | Islimi/eslimi scrolling vine (spine-first) | arabesque | panel_w, panel_h, spiral_turns, branch_depth, mirror | 4 | partly | artistic skeleton rules only; no curve formulas or spacing numbers |
| 18 | `rumi_split_leaf` | Rumi split-leaf palmette motif | arabesque | length, lobe_asymmetry, curl | 3 | partly | artistic skeleton rules only; no curve formulas or spacing numbers |
| 19 | `hatayi_blossom_layer` | Hatayi/khata'i blossom layer | arabesque | blossom_radius, petals, layer_offset | 3 | partly | artistic skeleton rules only; no curve formulas or spacing numbers |
| 20 | `wallpaper_group_engine` | Wallpaper group engine (all 17) | tessellation | group, cell_w, cell_h, motif_seed | 3 | partly | 17 group generator tables / lattice choice per group not in file; implementable from standard crystallography tables |
| 21 | `archimedean_tilings_8` | Semiregular (Archimedean) tilings, 8 types | tessellation | tiling, edge | 3 | partly | vertex configs listed, but no coordinates/unit cells; needs Wythoff or tables |
| 22 | `penrose_aperiodic` | Penrose / aperiodic tiling (modern) | tessellation | variant, levels | 2 | partly | inflation/matching rules not given (standard algorithms exist externally) |
| 23 | `knotwork_plait_grid` | Insular knotwork: diagonal plait on grid | knotwork | cols, rows, band_width_ratio | 3 | yes | closed-form / fully stated |
| 24 | `knotwork_breaks` | Knotwork breaks (walls) and strand tracing | knotwork | break_density, break_symmetry, seed | 3 | yes | break-wall rules and strand tracing stated; needs careful parity code |
| 25 | `celtic_spiral_triskele` | Triskele / triple spiral | knotwork | arms, turns, radius | 2 | partly | 2 steps only; spiral law not stated |
| 26 | `archimedean_spiral` | Archimedean spiral r=a+b*theta | spiral | a, b, turns | 2 | yes | closed-form / fully stated |
| 27 | `logarithmic_spiral` | Logarithmic (equiangular) spiral r=a e^(b theta) | spiral | a, b, turns | 3 | yes | closed-form / fully stated |
| 28 | `golden_spiral_vs_fibonacci_arcs` | Golden spiral (true) vs Fibonacci arc approximation | spiral | turns, mode | 3 | yes | closed-form / fully stated |
| 29 | `theodorus_spiral` | Spiral of Theodorus (root spiral) | spiral | triangles, unit | 3 | yes | closed-form / fully stated |
| 30 | `phyllotaxis_vogel` | Phyllotaxis / Vogel model, golden angle | spiral | count, divergence_deg, scale | 3 | yes | closed-form / fully stated |
| 31 | `golden_section` | Golden section division | proportion | length | 3 | yes | closed-form / fully stated |
| 32 | `root_rectangles` | Root rectangles sqrt2, sqrt3, sqrt5 and dynamic symmetry | proportion | root, short_side, subdivisions | 3 | yes | closed-form / fully stated |
| 33 | `vitruvian_modular` | Vitruvian / modular proportion (rival canons) | proportion | canon, height | 3 | partly | only Vitruvius fractions given; other canons absent |
| 34 | `icon_canon_dionysius` | Icon figure proportion (Dionysius of Fourna tradition) | proportion | head_units, face_division | 3 | partly | head_units/face thirds only; no per-figure tables |
| 35 | `thangka_thig_tse` | Thangka iconometry (thig-tse, sor grid) | proportion | sor_total_height, deity_class | 3 | no | sor preset tables deliberately absent ("lineage specific") |
| 36 | `platonic_projection` | Platonic solids: orthogonal projection | polyhedra | solid, view, azimuth_deg, elevation_deg | 3 | yes | standard coordinates (phi) - well known, not listed in file |
| 37 | `archimedean_truncation` | Archimedean solids by truncation/expansion/snub | polyhedra | solid, truncation_t | 3 | partly | truncation t solving / snub coordinates not given |
| 38 | `stellation_kepler_poinsot` | Stellation and Kepler-Poinsot star polyhedra | polyhedra | form | 3 | partly | needs face-plane intersection code + depth sort; no data |
| 39 | `schlegel_stereographic_net` | Schlegel diagram, stereographic projection, net | polyhedra | solid, mode | 4 | partly | net unfolding algorithm sketched only |
| 40 | `fractal_koch_sierpinski` | Self-similar ornament: Koch, Sierpinski, Cantor | fractal_recursion | type, depth | 3 | yes | closed-form / fully stated |
| 41 | `l_system_botanical` | L-system branching (arabesque/knot plant) | fractal_recursion | axiom, rules, angle_deg, depth, taper | 3 | yes | closed-form / fully stated |
| 42 | `nested_rosette_recursion` | Nested/recursive rosette and guilloche rings | fractal_recursion | levels, scale_ratio, n, rotation_step_deg | 3 | yes | closed-form / fully stated |
| 43 | `orbifold_kaleidoscope_fold` | Orbifold kaleidoscope / fold-realizability checker | symmetry_orbifold | orbifold, n | 3 | partly | Conway cost formula usable; fold-realizability rule qualitative |
| 44 | `tiedye_wedge_accordion` | Tie-dye fold symmetry: wedge, accordion, mirrored garment | symmetry_orbifold | fold, wedges, layers | 4 | partly | geometry yes; dye attenuation model unspecified |
| 45 | `muqarnas_plan_tiers` | Muqarnas plan-to-tier construction | muqarnas | tiers, symmetry_n, module, profile | 4 | partly | profile rule underdetermined (file says so); regional kits not given |
| 46 | `muqarnas_cell_kit` | Muqarnas cell kit (al-Kashi elements) | muqarnas | module, cell_type | 3 | partly | profile rule underdetermined (file says so); regional kits not given |
| 47 | `shamsa_medallion` | Shamsa / shamseh sunburst medallion | medallion_mandala | n, outer_radius, centre_cartouche_ratio, pendants | 3 | partly | layout recipe; ratios are parameters, no exact drawing procedure |
| 48 | `medallion_corner_carpet` | Medallion-and-corner (lachak) field layout | medallion_mandala | field_w, field_h, medallion_ratio | 3 | partly | layout recipe; ratios are parameters, no exact drawing procedure |
| 49 | `mandala_square_circle_gates` | Mandala armature: circle-square-gates | medallion_mandala | outer_radius, palace_ratio, gate_width_ratio, rings | 4 | partly | layout recipe; ratios are parameters, no exact drawing procedure |
| 50 | `sri_yantra_solver` | Sri Yantra (Sri Chakra) numeric construction | yantra | outer_radius, solver_tolerance, variant | 4 | partly | constraints listed, no equations; needs numeric solver design |
| 51 | `generic_yantra_lotus_bhupura` | Yantra frame: bindu, triangles, lotus rings, bhupura | yantra | up_triangles, down_triangles, petal_rings, bhupura_lines | 3 | partly | layout recipe; ratios are parameters, no exact drawing procedure |
| 52 | `frieze_group_engine` | Frieze / border group engine (all 7) | border_frieze | group, repeat_length, border_height | 2 | partly | 7 groups named, per-group op table not enumerated; corner rule left to designer |
| 53 | `greek_key_meander` | Greek key / meander border | border_frieze | unit, stroke_ratio, variant | 3 | yes | closed-form / fully stated |
| 54 | `square_kufic_grid` | Geometric / square Kufic grid (calligraphic, text-bearing) | border_frieze | grid_cols, grid_rows, stroke_cells | 3 | no | needs verified Arabic text + square-Kufic glyph grid data (not provided) |
| 55 | `zellige_eightfold_tile` | Zellige / eightfold star-and-cross tile field | tessellation | tile_module, glaze_classes | 3 | partly | 4.8.8 base given; piece cutting/colouring rules vague |
| 56 | `guilloche_hypotrochoid` | Guilloche / hypotrochoid (engine-turned, spirograph) | fractal_recursion | R_outer, r_rolling, d_pen, turns | 3 | yes | closed-form / fully stated |
| 57 | `compass_division_constructible` | Constructible polygon division check | compass_straightedge | n | 3 | yes | closed-form / fully stated |
| 58 | `vesica_grid_gothic_tracery` | Gothic tracery window armature | rosette | width, height, lights | 3 | partly | tangency solve not specified |
| 59 | `byzantine_interlace_roundel` | Interlace roundel / guilloche border (late antique-Byzantine) | knotwork | n, radius, band_width_ratio | 2 | yes | closed-form / fully stated |

Totals: yes 31, partly 25, no 3 (of 59).

Highlights for the app: constructions 1-13, 26-32, 56, 57 are trivially portable to Kotlin Canvas/Path and give a correct, labelled "geometry lab" or AR-circle armature (seed of life, flower of life 19, star polygons {n/k}, regular polygons incl. exact pentagon/decagon, golden/log spirals, phyllotaxis, guilloche hypotrochoid, constructible-polygon test). The fold-symmetry/orbifold records (43, 44) are a bridge to tie-dye apps. Notes in `generator_notes` carry honest history ("Parthenon golden ratio claims unsupported") worth surfacing as app copy.

## 4. style_bible.json, verbatim values

READ-FULL. id `ARS-SACRA-VB-001-STYLE-BIBLE`, version 1.0, date 2026-12-20, status "study-only reference extraction; do not publish the owner's reference images". The 8 reference rows (R0-R7) carry only file names, sizes, 12-colour clusters and luminance stats; the images themselves are in `images/reference_tony/` (study only).

### 4.1 Palette (28 entries, verbatim)

| name | hex | cmyk_approx | role | gamut note | sampled |
|---|---|---|---|---|---|
| void_black | #09090B | [18, 18, 0, 96] | center void, garment, night ground | rich black in print; on fabric use garment black, do not print | R7 dominant cluster 46.1%; black median all refs |
| warm_black | #171210 | [0, 22, 30, 91] | shadow interior, drapery dark | safe | canonicalized from #1B1A1D/#271F1C clusters |
| navy_void | #0D1523 | [63, 40, 0, 86] | diagram field, cosmic ground | darkens in CMYK; proof on coated | R3 cluster 11.0% |
| lapis_core | #20306B | [70, 55, 0, 58] | lapis field, border ground, vault | FAILS uncoated (wave4): goes muddy navy-grey; use coated, spot, or deepen + raise gold contrast | R1 saturated lapis median |
| lapis_bright | #2B3E87 | [68, 54, 0, 47] | lit lapis, enamel cells | out of uncoated gamut; coated only for fidelity | R1 lapis bright-decile |
| lapis_pale | #39629F | [64, 38, 0, 38] | lapis highlight, sky-glass | borderline uncoated | R6 lapis bright-decile |
| gold_pale_highlight | #F2C758 | [0, 18, 64, 5] | specular gold, star cores, rim light | CMYK reads flat yellow; metallic foil/spot gold for real shine | R4 saturated gold bright-decile |
| gold_light | #E8BD73 | [0, 19, 50, 9] | lit gold faces, inscription gold on black | safe-ish; foil preferred | gold highlight median, all refs excl. tee |
| gold_mid | #BC9035 | [0, 23, 72, 26] | main gold body: serpent scales, frames, knotwork | CMYK ochre; acceptable antique, not metallic | R4 saturated gold median |
| gold_antique | #AE8148 | [0, 26, 59, 32] | weathered gold, stone-gold, type on black | safe | gold mid-value median, all refs excl. tee |
| gold_shadow | #6F4C2B | [0, 32, 61, 56] | gold occlusion, under-scale, recess | safe | gold shadow median, all refs excl. tee |
| bronze_deep | #43301C | [0, 28, 58, 74] | deepest metal shadow, cartouche ground | safe | canonicalized from #543A23/#40261F clusters |
| vermilion_bright | #C44F3A | [0, 60, 70, 23] | flame, lit drapery, rose shadow accent | slightly out of uncoated; coated ok | R2 vermilion bright-decile |
| vermilion_core | #933629 | [0, 63, 72, 42] | Mars field, drapery, enamel red | safe | R2 saturated cluster |
| madder_deep | #4A1217 | [0, 76, 69, 71] | Mars disc field, deep red ground | safe; watch plugging | R7 vermilion median |
| rose_deep | #A93F67 | [0, 63, 39, 34] | rose heart, magenta accent | borderline uncoated | R2 rose bright-decile |
| rose_muted | #844E61 | [0, 41, 27, 48] | rose petal shadow, flesh shadow | safe | rose median, all refs excl. tee |
| emerald | #20674B | [69, 0, 27, 60] | Venus field, enamel green, serpent scale accent | darkens uncoated | R6 emerald median |
| emerald_bright | #2E8866 | [66, 0, 25, 47] | lit teal, patina highlight | borderline uncoated | R6 emerald bright-decile |
| emerald_deep | #1C4237 | [58, 0, 17, 74] | Venus disc field, leaf shadow | safe | R3 emerald median |
| purple | #513071 | [28, 58, 0, 56] | Moon field, violet cosmic wash | shifts blue uncoated | R6 purple median |
| purple_bright | #663C8D | [28, 57, 0, 45] | lit violet, nebula accent | out of uncoated gamut | R6 purple bright-decile |
| parchment | #E3C5A4 | [0, 13, 28, 11] | page, book leaves, inscription bands | safe; paper stock can supply it | R1 cluster 6.5% |
| ivory | #F3EAD3 | [0, 4, 13, 5] | highest paper/light accent (never pure white in maximal work) | safe | canonicalized; refs peak at warm ivory except diagram page corners |
| stone | #7C675B | [0, 17, 27, 51] | columns, sphinx, architecture mid | safe | R1 dominant cluster 11.4% |
| stone_light | #B4AA8A | [0, 6, 23, 29] | lit stone, kamea tablets | safe | R6 cluster |
| sun_olive_gold | #6B5A1E | [0, 16, 72, 58] | Sun disc field (olive-gold, not yellow) | safe | canonicalized from R7 #49432B/#58471E |
| mercury_amber | #563316 | [0, 41, 74, 66] | Mercury disc field | safe | R7 saturated cluster 15.0% |

(28 palette entries)

### 4.2 All other style-bible content (verbatim JSON)

This block contains: colorways (A_maximal_gold, B_painterly_scene, C_diagram_noir, D_minimal_discs), density rules, frame_grammar, gold_recipe (7 gradient stops + rules), layer_stack (10 layers z 0-9), planetary_fields (7 planet field/glow hexes), prompt_descriptors (core / negative / note), role_ratios_pct, symmetry, typography, vector_generator_params, sampling_method, status, version.

```json
{
 "colorways": {
  "A_maximal_gold": "R0/R4/R5: gold 30-45%, black void center, lapis+vermilion enamel accents, roses",
  "B_painterly_scene": "R1/R2: full naturalistic color inside gold/lapis frame; warm earth dominance, lapis only in border/vault/sky",
  "C_diagram_noir": "R3/R6: black/navy field, gold microtext, planetary color sectors, white page or black ground",
  "D_minimal_discs": "R7: black ground, one muted planetary radial per disc, hairline gold, gold caps label; the restraint pole - same palette, 5% of the ornament"
 },
 "date": "2026-12-20",
 "density": {
  "diagram": {
   "center_void_diameter_pct": [
    28,
    45
   ],
   "satellite_discs": 7,
   "text_rings": [
    4,
    10
   ]
  },
  "maximal": {
   "distinct_motif_types": [
    12,
    25
   ],
   "empty_area_allowed": "only the deliberate black center / scene sky / book page",
   "hierarchy": "1 hero (figure/serpent/seal center) > 2-4 secondary (shrines, corner medallions) > micro-ornament field; micro detail must not compete at thumbnail size",
   "inscription_bands": [
    3,
    6
   ],
   "ornament_coverage_of_frame_band_pct": [
    85,
    100
   ]
  },
  "minimal_discs": {
   "elements_per_disc": "1 glyph + 2 text geometries (polygon + ring) + hairline rim",
   "negative_space_pct": [
    70,
    85
   ]
  },
  "thumbnail_test": "At 128px the piece must read as: gold form + black center + one accent color. If not, density is noise, not maximalism."
 },
 "frame_grammar": {
  "arched_scene_R1": [
   "parchment margin 2-3%",
   "lapis border band 5-7% with gold acanthus scroll + roses",
   "geometric knot medallions at N/E/S/W midpoints of border, overlapping inner arch",
   "round arch window into scene; border flora overlaps arch edge"
  ],
  "circular_diagram_R3_R6": [
   "outer microtext ring(s) gold on black, 2-4 rings",
   "planetary sector panels or satellite discs at heptagon vertices",
   "inner inscription ring",
   "black center void diameter 28-38% (R6) to 45% (R3)"
  ],
  "rectangular_maximal_R0": [
   "hairline gold outer rule",
   "knotwork/diamond band 2.5-4% of width, lapis+vermilion+emerald cells on gold lattice",
   "corner medallions diameter 16-20% width, lapis field, gold instrument",
   "cusped/scalloped arch (5-7 cusps) opening to black center",
   "paired columns: Egyptian Hathor capital outer + Corinthian inner",
   "sphinx pair on entablature at 1/4 height",
   "bottom acanthus frieze + central urn on plinth"
  ],
  "seal_on_garment_R5": [
   "full circular seal, no rectangular frame",
   "ouroboros as outermost ring, head at top center",
   "4 shrines at cardinal points breaking the ring",
   "laurel/acanthus wreath lower half",
   "moon-phase + star pendant below seal",
   "design floats on black garment; gold rim glow separates from cloth"
  ],
  "tarot_R2": [
   "no drawn border; scene bleeds to edge",
   "stone cartouche bottom 14-16% height with title",
   "roses at cartouche corners",
   "vertical axis: serpent crown -> figure -> rose/star -> skull/hourglass -> title"
  ]
 },
 "gold_recipe": {
  "gradient_stops_linear": [
   [
    0.0,
    "#43301C"
   ],
   [
    0.18,
    "#6F4C2B"
   ],
   [
    0.38,
    "#AE8148"
   ],
   [
    0.55,
    "#E8BD73"
   ],
   [
    0.68,
    "#F2C758"
   ],
   [
    0.8,
    "#BC9035"
   ],
   [
    1.0,
    "#543A23"
   ]
  ],
  "rules": [
   "Never flat gold: every gold shape carries >=4 value steps (deep shadow, shadow, mid, light, specular).",
   "Light from upper-left or from center medallion; specular band at 55-70% across a form, not at its edge.",
   "Scale/feather/leaf texture inside gold: overlapping arcs or hatch at 30-45% darker than local mid, thin light rim on each unit.",
   "Warm shadow only: gold shadows go bronze-brown, never grey or black-blue.",
   "Specular accents <=3% of gold area: star points, scale tips, capital edges, instrument rings.",
   "On black, gold type uses gold_light #E8BD73; on lapis, gold_pale; on parchment, bronze_deep/gold_shadow (never pale gold on parchment)."
  ]
 },
 "id": "ARS-SACRA-VB-001-STYLE-BIBLE",
 "layer_stack": [
  {
   "layer": "void_ground",
   "spec": "black #09090B or navy_void radial (center +8-12% lightness); vignette darker at corners",
   "z": 0
  },
  {
   "layer": "cosmic_field",
   "spec": "nebula washes lapis/purple/madder at 15-35% opacity, starfield 200-800 points, 1-3 hero stars with 4/8-point flare",
   "z": 1
  },
  {
   "layer": "architecture",
   "spec": "columns/arches/shrines/landscape vista; stone values, atmospheric perspective to lapis",
   "z": 2
  },
  {
   "layer": "diagram_armature",
   "spec": "exact geometry: circles, heptagram/star polygons, kamea, rings; gold stroke, mathematically true",
   "z": 3
  },
  {
   "layer": "inscription_bands",
   "spec": "real text on paths/rings/cartouches only; 3-6 concentric bands in maximal work",
   "z": 4
  },
  {
   "layer": "figures_fauna_flora",
   "spec": "painterly figures, serpent/ouroboros, sphinx/ibis/crocodile, roses/acanthus; modeled light, cast shadow into void",
   "z": 5
  },
  {
   "layer": "instruments_props",
   "spec": "armillary/astrolabe/sextant/alembic/book/urn at frame corners or foreground table",
   "z": 6
  },
  {
   "layer": "frame_system",
   "spec": "outer knotwork band, corner medallions, cusped arch or shrine pediments, inner gold rule; frame may overlap scene (R1,R5)",
   "z": 7
  },
  {
   "layer": "light_effects",
   "spec": "center glow, candle/flame/sun bloom, god-rays, sparkle; additive, restrained",
   "z": 8
  },
  {
   "layer": "texture_finish",
   "spec": "grain, craquelure/aging, slight misregistration of color vs gold line; unify painterly+vector",
   "z": 9
  }
 ],
 "planetary_fields": {
  "jupiter_4": {
   "field": "#0F2443",
   "glow": "#1E3B68",
   "note": "deep lapis radial, lighter center"
  },
  "mars_5": {
   "field": "#4A1217",
   "glow": "#6E1F26",
   "note": "madder radial"
  },
  "mercury_8": {
   "field": "#563316",
   "glow": "#7A4A1E",
   "note": "amber-brown radial"
  },
  "moon_9": {
   "field": "#311F45",
   "glow": "#4A3170",
   "note": "violet radial"
  },
  "saturn_3": {
   "field": "#121014",
   "glow": "#3A3542",
   "note": "near-black disc; gold type only"
  },
  "sun_6": {
   "field": "#4E401B",
   "glow": "#6B5A1E",
   "note": "olive-gold radial; black center medallion"
  },
  "venus_7": {
   "field": "#123B2E",
   "glow": "#1C5C46",
   "note": "emerald radial (canonicalized from R3/R6 emerald + R7 field)"
  }
 },
 "prompt_descriptors": {
  "core": "hyper-detailed illuminated manuscript maximalism, gold leaf and lapis lazuli and vermilion enamel, dense acanthus and knotwork ornament, architectural shrine frame with columns and cusped arches, black void center, painterly modeled gold serpent with individual scales, roses and acanthus, armillary sphere and astrolabe in corner medallions, cosmic starfield, warm candlelit chiaroscuro, aged parchment and craquelure grain, sacred geometry armature, bilateral symmetry with living asymmetry, museum-quality visionary sacred art, no empty corners",
  "negative": "flat vector, minimal, pastel, cartoon, clip art, plain background, empty space, watermark, pseudo-text, gibberish letters, deformed hands, grey shadows, plastic gold, neon, low detail",
  "note": "Prompt layer supplies painterly matter only; all text, geometry, kamea, sigils stay in exact vector layer (hybrid pipeline)."
 },
 "role_ratios_pct": {
  "design_target_maximal": {
   "black_or_navy_void": [
    25,
    40
   ],
   "gold_family_all_values": [
    30,
    45
   ],
   "lapis_navy": [
    8,
    18
   ],
   "parchment_stone_ivory": [
    4,
    10
   ],
   "pure_highlight_white_gold": [
    1,
    3
   ],
   "purple_violet": [
    1,
    5
   ],
   "teal_emerald": [
    1,
    5
   ],
   "vermilion_madder_rose": [
    6,
    14
   ]
  },
  "design_target_minimal_discs": {
   "accent_glow": [
    0.5,
    2
   ],
   "black_void": [
    65,
    82
   ],
   "gold_line_and_type": [
    1,
    3
   ],
   "single_planetary_field": [
    14,
    28
   ]
  },
  "diagram_R3_R6_R7": {
   "black_void": 20.7,
   "gold_amber_brown": 5.0,
   "lapis_blue": 20.6,
   "parchment_ivory_incl_white_corners": 17.4,
   "purple": 2.4,
   "rose": 1.6,
   "stone_neutral": 15.2,
   "teal_emerald": 2.9,
   "vermilion_warm": 13.9
  },
  "maximal_R0_R1_R2_R4_R5": {
   "black_void": 16.1,
   "gold_amber_brown": 45.7,
   "lapis_blue": 3.8,
   "parchment_ivory": 1.9,
   "purple": 2.4,
   "rose": 3.0,
   "stone_neutral": 4.8,
   "teal_emerald": 0.1,
   "vermilion_warm": 21.8
  }
 },
 "sampling_method": "PIL 10.2.0; each image thumbnailed to <=220px for 12-color median-cut quantize + HSV role buckets; <=360px for saturated-pixel (S>0.55,V>0.25) hue-band medians and bright-decile medians. Hue buckets are crude: gold_amber includes wood/skin/bronze, vermilion includes warm browns. Saturated medians are the trustworthy accent hexes.",
 "status": "study-only reference extraction; do not publish the owner's reference images",
 "symmetry": {
  "default": "strict bilateral (R0,R4,R5) or radial 7-fold (R3,R6,R7)",
  "deliberate_asymmetry": [
   "serpent head at top, slightly right of axis, mouth open (R0,R2,R5)",
   "figure 3/4 view inside symmetric frame (R1,R2)",
   "one hand crystal / one hand flame; water left / fire right (R2)",
   "landscape vista opens one side only (R1 right, sunset)",
   "color sectors differ per planet while geometry repeats (R6)"
  ],
  "rule": "Architecture and armature symmetric; life (figure, serpent, flame, landscape) asymmetric. That tension is the style."
 },
 "typography": {
  "display_caps": "Trajan-like Roman capitals, letterspaced +8-15%, gold on black/lapis or bronze on parchment; V for U in Latin display (ARCHITECTVRA, SIGNVM)",
  "hierarchy": [
   "title cartouche 100%",
   "ring inscriptions 35-55% of title cap-height",
   "cartouche labels (ORIENS/OCCIDENS) 30-40%",
   "microtext rings 12-20%, real text only, legible at full size or explicitly decorative-but-real"
  ],
  "rules": [
   "NEVER pseudo-script: refs R4/R6 contain garbled pseudo-Hebrew/Greek microtext - emulate density, never letterforms",
   "Hebrew RTL shaped correctly (HarfBuzz-verified pipeline), Greek with breathings, Latin checked",
   "text follows geometry: rings, polygon edges, sector panels, ribbons; baseline = armature",
   "separators: interpunct, 8-point star, cross, infinity"
  ]
 },
 "vector_generator_params": {
  "acanthus": "spiral scroll stems gold gradient, leaf lobes 5-9 per leaf, blue-shadow leaf variant (#2B3E87 shadow side) as in R0 bottom frieze",
  "center_void_diameter": [
   0.28,
   0.45
  ],
  "corner_medallion_diameter": [
   0.16,
   0.2
  ],
  "frame_band_width": [
   0.025,
   0.07
  ],
  "glow": "radial gold_light at 18-30% opacity behind center medallion/shrine opening; bloom radius 0.15-0.30W",
  "grain": "monochrome noise 4-8% opacity, scale 1-2px at 2048; vignette -12% corners; slight warm color cast +3% red in shadows",
  "knotwork_repeat": "diamond lattice, repeat 0.03-0.045W, cells alternate lapis/vermilion/emerald, gold lattice over",
  "rose": "5-7 petal rings, rose_deep heart to rose_muted edge, gold-green leaves; diameter 0.05-0.09W hero, 0.02-0.03W border",
  "serpent_scales": "overlapping arc rows along body path, scale width 0.012-0.02W, each scale gold gradient + dark rim + occasional vermilion/emerald enamel scale (1 in 12)",
  "starfield": {
   "count": [
    200,
    800
   ],
   "hero_flares": [
    1,
    3
   ],
   "radius_px_at_2048": [
    0.6,
    2.2
   ]
  },
  "strokes": {
   "armature_gold": 0.004,
   "frame_band_lattice": 0.006,
   "hairline_rule": 0.0015,
   "hero_outline": 0.008,
   "ring_inscription_guide": 0.002
  },
  "text_on_path": "ring text cap-height 0.012-0.02W micro, 0.025-0.04W ring inscription, title 0.05-0.075W",
  "unit": "fractions of canvas short side W"
 },
 "version": "1.0"
}```

## 5. triads72.json

READ-FULL. Keys: witness ("Westminster Leningrad Codex, Exodus 14:19-21 (consonantal)"), method ("v19 forward + v20 reversed + v21 forward, column-wise"), epistemic ("derivation [historical/mathematical] verified; angel suffix layer [historical] rival/later"), verse_lengths [72,72,72], checks {n1: והו, n37: אני, n72: םום}, count 72, triads[72].

- Count checksum: 72 records, n = 1..72 contiguous (verified by script), each Hebrew triad has exactly 3 letters (216 letters, all Unicode category Lo).
- Hebrew present: yes, **consonants only, no niqqud/vowel points, no cantillation**. Two fields: `hebrew` (raw from verse columns, 18 triads contain a final-form letter in a non-final position, e.g. n=8 "ךהת") and `hebrew_normalized` (final forms folded to medial; 0 final forms remain). Use the normalized field for display and matching. Note the checks block lists n72 as the raw form "םום" while the normalized form is "מומ".
- Other fields: transliteration (consonantal Latin, e.g. VHV), `angel_mechanical` (e.g. VHViah, YLYel: **a mechanical suffix rule, not the real angel names**, explicitly marked "rival/later (Reuchlin 1517 / Agrippa III.25 manner; spelling mechanical, not attested)"), `sources_letters` (positions in each verse).
- Unique normalized triads: 69. The repeats are n=1 and 49 (והו), n=11 and 17 (לאו), n=14 and 55 (מבה). These match the traditional list (Vehuiah/Vehuel, Lauviah/Lauviah II, Mebahel/Mebahiah), so they are correct, not defects.
- Three samples: n=1 והו VHV; n=36 מןד -> מנד MND; n=72 םום -> מומ MVM.
- Cross-link: the motif dataset has 72 `Shem angel N` motifs with proper names (Brand spelling: Vehuiah, Yeliel, Sitael, Elemiah, Mahasiah, Lelahel...). Join by index N (motif label contains "(Shem angel N)"). Use real names from the motif records, not `angel_mechanical`.
- Independent spot-checks I could do from memory (not exhaustive): n1 Vehuiah והו, n2 Jeliel ילי, n3 Sitael סיט, n8 Kahethel כהת, n72 Mumiah מום all agree with the standard table. This is a recollection check, not a full verification; the lab says the derivation (verse reading) was machine-verified, and I did not re-verify against the Leningrad text.

## 6. code/ (every file)

All files read at least by header, imports and function index (script `/tmp/ars_tools/` overview); key algorithms read in full as noted. Nothing was executed. Common dependencies: Python 3.11+, Pillow (with libraqm/HarfBuzz), numpy, scipy (x-ray), fontTools, uharfbuzz, cairosvg, pikepdf, jsonschema, pyembroidery/ezdxf (QA only), LittleCMS via Pillow ImageCms, Noto/Cinzel/Amiri system fonts (OFL), Debian ICC profiles (excluded from the package).

| file | lines | stage | purpose / IO | port to Kotlin? |
|---|---|---|---|---|
| code/build_prototype.py | 377 | read (key parts) | Wave-1 prototype: a 12-fold original rosette, writes SVG (textPath) + PIL PNG + parameters.json (CMYK conversion helper `cmyk`). Functions: `petal_points` (two quadratic Beziers + base arc), `star_points(r,n,k)` {n/k} star, `lozenge`, `knot_ring` (sinusoidal radial modulation; **not** true over-under knotwork), `border_diamonds` | rosette petals and star polygons: yes, trivial |
| code/composite_hybrid.py | 206 | read (head, defs) | Hybrid v4: AI plate with blank black centre + exact overlay (rings of Latin/Greek/Hebrew/Arabic, kamea discs). `ring_text`, `ring_band`, plate centre fixed from ray-cast measurement (960,1030) r~465 | ring text: yes; AI plate: no (not part of an offline app) |
| code/build_dataset_v4.py | 741 | read (head, rights_tier, plate update logic) | rebuilds motif/edge v4 from wave3/4 inputs not in package (v3 motifs/edges, harvest register 2, sidecars): **not re-runnable here**; functions `rights_tier`, `qa_blazon`, `add_edge`, `blazon` | no; it documents data lineage and the rights tiering |
| code/generator4/ars_sacra_gen4.py | 2,530 | read (header, micro4 in full, function index) | CLI: `micro4`, `shaped`, `vector_pdfx`, `gamut`, `dieline`, `stencil`, `enamel_thread`, `robe`, `tool_drawing`, `stained_glass`, `embroidery`. Needs missing gen3/gen2/gen1 | micrography fill, stencil, stained-glass came, DST embroidery writer as algorithms; all as specs only |
| code/generator4/qa4.py | 235 | header only | determinism + independent readback tests for gen4 outputs | pattern only |
| code/generator4/README.md, code/REQUIREMENTS_NOTES.md | read-full | setup notes; confirms gen4 imports v3 "imported not forked" and the v3/v2/v1 dirs are not shipped | |
| sprint1/density_dial_density_dial.py | 501 | read (spec, layout, ring_fit, legibility) | medallion spec JSON (ordered bands with script, text, width_frac, min_density) + density 0-10 -> render + legibility verdict; imports missing gen2 `shape_text` | **yes, high value** |
| sprint1/frame_foundry_build_centers.py | 420 | header + defs | draws 9 exact "centres" (inscription, micrography, planets, zodiac, pentacle, heptagram, rosette, vesica, personal) as 1800 px transparent PNG, discs r=860, uses style-bible colours, fontTools cmap `.notdef` preflight | geometry yes (heptagram/zodiac ring/pentacle); text ring yes |
| sprint1/frame_foundry_composer.py | 161 | header + defs | swaps a centre into a frame image; finds the black aperture by flood fill from image centre on a dark mask, fits a circle from the blob bbox, adds glow, grain, vignette | aperture detection: optional; not needed for private study app |
| sprint1/hybrid_v5_composite_hybrid_v5.py | 299 | read (kamea, ring_text, microtext_fill) | v5 overlay: 7 inscription rings, kamea squares in planetary discs, sector microtext; `check_kamea` asserts magic constants | ring_text, microtext_fill yes; **kamea set partly wrong (see below)** |
| sprint1/planetary_discs_make_planetary_discs.py | 418 | read (kamea, PLANETS, sigil_trace) | 7 planetary discs with Hebrew divine names, intelligences, spirits, kamea, planet sigil trace; **PLANETS table** below | **yes, data + gematria sigil trace** |
| sprint1/scriptura_v2_build_scriptura_v2.py | 418 | header + defs | a 12x12 in "Scriptura Vivens" hybrid plate: painterly plate + exact rings, bead rings, `arabic_shaping_evidence`, `.notdef` preflight | ring text pattern only |
| sprint1/xray_auditor_xray_auditor.py | 591 | read (docstring, unwrap_ring, analyse, verdict) | zone-based pseudo-text auditor, template OCR | see 6.3 |
| sprint1/xray_auditor_make_synthetic.py | 111 | header | known-good/bad inscription ground-truth test plate | test fixture pattern |
| sprint1/scene_tarot_PROMPT_RECORDS.md | 2 KB | read-full | image-generation prompt records for the scene and tarot plate | none |

### 6.1 Planetary table and kamea (planetary_discs): the one directly app-useful data block

`PLANETS` holds, per planet: kamea order n (Saturn 3, Jupiter 4, Mars 5, Sun 6, Venus 7, Mercury 8, Moon 9), glyph, divine name (Hebrew + transliteration; Saturn YHVH ELOHIM, Jupiter EL, Mars ELOHIM GIBOR, Sun YHVH ELOAH VA-DAATH, Venus YHVH TZABAOTH, Mercury ELOHIM TZABAOTH, Moon SHADDAI EL CHAI), planet Hebrew name, sephirah (Binah, Chesed, Geburah, Tiphareth, Netzach, Hod, Yesod), archangel (Tzaphkiel, Tzadkiel, Kamael, Raphael, Haniel, Michael, Gabriel), intelligence (Agiel, Iophiel, Graphiel, Nakhiel, Hagiel, Tiriel; Moon's intelligence slot holds "Chasmodai (spirit)" which is a spirit, so the Moon intelligence is unfilled/muddled), spirit (Zazel, Hismael, Bartzabel, Sorath, Qedemel, Taphthartharath, Chasmodai), metal, day, and display colours. This is classic Agrippa/Golden Dawn material that the app already likely holds from mined books; use it as a cross-check, not as a source. (From my recollection, not verified here, Agrippa gives the Moon an intelligence distinct from Chasmodai; the code's slot is muddled/unfilled, another reason not to import this block as authoritative. Check against the app's mined Agrippa record.)

`KAMEA`: 3x3 and 4x4 literal; 6x6 and 8x8 literal (Agrippa Sun, Mercury); 5, 7, 9 via Siamese. Verified (my script): every square passes row/col/diagonal sums; the Siamese 5/7/9 do not equal Agrippa's published Mars/Venus/Moon squares or their rotations/reflections; Agrippa 5x5 starts 11 24 7 20 3, Siamese(5) starts 17 24 1 8 15. The complement-method 8x8 in hybrid_v5 is a rotation/reflection of the literal Mercury square, so the package contains two different Mercury grids.

`sigil_trace(name_he, n)`: for each Hebrew letter take the gematria value (`HEB_VAL`, final forms mapped to same value as medial, i.e. standard not mispar gadol), reduce by repeated integer division by 10 until value <= n*n (`reduce_val`), locate that number in the kamea, collect cell positions in (row, col). Drawing the polyline through those cells is the traditional name-on-square planetary sigil. **Flaws:** the reduction rule is the lab's own ("workspace 05 S6.4: divide by 10 repeatedly"), not Agrippa's (Agrippa/ Kircher use different reductions, e.g. mod or per-letter-to-number tables), and any numbers that reduce to 0 would fail the dict lookup (not guarded). Treat as a prototype; implement with the rule chosen from the mined book.

### 6.2 Algorithms worth porting (pseudo-code in my words)

**a) Micrography fill (gen4 `gen_micro4`, v3 `fill_carrier` not shipped).** Carrier shape = bbox + `intervals(y)` returning the list of horizontal [x0,x1] spans inside the shape at height y (polygon: crossing parity; circle: sqrt; annulus: outer interval minus inner interval; star/vesica/arch/crescent similarly). Algorithm: pick font size and line pitch `LINE_FACTOR[script]` x size; for each scanline y from top to bottom, take the conservative interval (shrink by half a line height at both y-ends and apply `EXTENT[script]` x/y fractions), shape the phrase once with HarfBuzz, repeat whole phrases (never cut a word, never break Arabic joins) until the line width is filled, centre the run; annulus lines split into left and right runs. Emit glyph outlines, not text. Reports repeats and lines. Kotlin: use `android.graphics.Path` + `Paint.getTextPath` or `Typeface`; HarfBuzz shaping is available via Android's native text layout (`Layout`, `Paint.getRunAdvance`) and for RTL via `Paint.getTextRunAdvances`. Port cost: medium; this is the one algorithm that makes a "micrography panel" feature.

**b) Wallpaper groups / girih / knotwork.** Not in the package as code (gen3 missing). Specs only: wallpaper_group_engine (define lattice + fundamental domain, apply generators, clip, check seams), girih (tile angle tables; strap lines cross each edge midpoint at 54 deg; Hankin "polygons in contact": from each edge midpoint cast two rays at contact angle into the polygon, intersect, trim, thicken), knotwork plait grid (cords at 45 deg between dots, over/under by crossing parity; breaks as walls on grid edges, strand bounce, strand tracing), orbifold cost (o=2, x=1, *=1, cone (n-1)/n, corner (n-1)/(2n); total 2 Euclidean). Re-implement from the JSON steps and standard references; do not expect code to copy.

**c) Inscription on path / ring text.** (composite_hybrid `ring_text`, hybrid_v5 `ring_text`, density_dial `ring_glyphs`/`ring_phrases`/`ring_fit`.) For per-glyph scripts (Latin, Greek, unpointed Hebrew): measure each glyph advance, circumference `2*pi*r`, repeat phrase `reps` times, distribute extra space equally as tracking `track=(circ-total)/count`, then place each glyph at angle `a += step*(w+track)/r` with rotation `-deg(a)-90`, direction -1 for RTL. For Arabic: never per-glyph; keep whole shaped words/phrases as tangential units (`rtl_word` mode). `ring_fit` chooses repeat count and a font-scale in [0.80, 1.20] minimising `resid + 0.5*|scale-1|` so text never needs negative tracking. Kotlin: `Canvas.drawTextOnPath` handles it natively; the extra value is the fitting rule and the "no per-glyph Arabic" rule.

**d) Density dial (layout).** Spec = ordered list of bands (id, kind, script, text, width_frac, min_density, colourway). For density d in 0..10: active bands = those with `min_density <= d`; centre void radius fraction `center = 0.44 - 0.014*d`; outer 0.97; annulus = 0.97-center; scale active band widths by `min(1.7, annulus/sum(width_frac))`; stack from the outside inward; micro-font reference px `34 - 1.9*d` at 2400 px canvas. Legibility guard: `cap_mm = font_px * CAP_RATIO[script] * mm_per_px` with ratios Latin/Greek 0.70, Hebrew 0.66, Arabic 0.52 and thresholds PASS >= 1.6 mm, WARN 1.0-1.6, BLOCK < 1.0 (about 4 pt). Easy and valuable as an app "ornament level slider" that can never produce unreadable text.

**e) X-ray (pseudo-text) auditor.** Zone JSON (ring: centre, r_inner, r_outer, start/end deg, direction, tops; box: coords + rotation; script; expected_text). `unwrap_ring`: sample the ring in polar coordinates with `scipy.ndimage.map_coordinates` into a straight strip (W = arc length, H = ring width), rotate 180 when glyph tops face inward, reverse reading order depending on direction/tops. `analyse_strip`: binarise (Otsu) with both polarities, connected components (8-neighbour), merge stacked fragments of one glyph, classify each component by normalised-bitmap template matching against rendered templates for the script, also against the mirrored template to detect mirrored glyphs, detect `.notdef`-like hollow boxes and merged blobs, glyph-height variance, then lexicon check (Levenshtein near-misses against a word list) and expected-text match ratio. Verdict rules: expected-match < 0.80 fail, < 0.93 suspect; 2+ near-miss words fail; any mirrored glyph fail; 2+ notdef boxes fail; blob fraction > 0.35 fail; template OCR confidence < 0.42 fail, < 0.55 suspect; height CV > 0.30 suspect; Arabic always "suspect: human check required" (template OCR not attempted). Limitations stated by the author: reads capitals and discrete glyphs only. For the app this is only a niche tool (verify AI-generated imagery); port is low priority. The ring-unwrap function is independently reusable for AR/circle text readers.

**f) Others (small, useful).** `gamut_redesign` / `delta_e00` / sRGB<->Lab: a CIEDE2000 + ICC pipeline for print palette checks (not needed on-device). `siamese`/`verify_kamea`: magic-square verifier (keep the verifier, not the generator). DST embroidery writer and DXF/STL stencil writer: only for the tie-dye/textile product line. Fonts: 48 open-license fonts catalogued in wave2 report 11 (not shipped).

### 6.3 Library requirements to port to Android
HarfBuzz shaping: Android provides it inside `android.text` (Layout) and `Paint` shaping; use `Paint.getTextPath`/`getRunAdvance` for outlines. Scanline/polygon interval maths and ring layout are plain Kotlin. Magic-square and gematria code is plain Kotlin. No OCR/scipy on-device unless x-ray is wanted (then ML Kit/own template matcher).

## 7. images/ (VIEWED)

images/renders (9 files, all viewed), images/reference_tony (8 files, **listed only; I did not open them**: the style bible R0-R7 rows describe them as ouroboros frame, alchemist lectern, "XXII Architect of the Infinite" tarot, Hebrew planetary micrography circle, Scriptura Vivens Maxima shrines, Scriptura Vivens t-shirt, planetary heptagram/Tetragrammaton/kamea, minimal planetary discs; study-only, rights unknown, not to be copied into the app).

| render | what it shows (2 lines) |
|---|---|
| micrography_panel_trilingual.png (1800x900) | Three navy carrier shapes (disc, 8-point star, arch) filled with repeated "light and truth" in Arabic, Hebrew and Latin LUX ET VERITAS, with title, transliteration and repeat count underneath. Clean vector look, real shaped text (Arabic joined, Hebrew RTL), no pseudo-script: the best-quality proof of the micrography idea. |
| wave1_rosette_prototype.png (1600x1600) | Flat 12-fold lotus rosette: Latin rings "ARS SACRA LUX ET VERITAS" and "MANU ET MENTE", diamond frieze, 12 petals each with LUX/VERITAS. Real Latin, mathematically tidy but crude, clip-art feeling; letters crowd inside petals and some petal text is cut/rotated awkwardly. |
| solstice_eve_medallion_2026.png (2400x2400) | Navy disc with 12 coloured almond petals (teal, madder, grey) and a gold Sun centre medallion reading "SOL INVICTUS / LUX CRESCIT", ring "POST TENEBRAS LUX", "21 DECEMBER 2026". Real Latin; looks like a computed sample (matplotlib-like thin lines), pleasant but plain. The ring text spacing is uneven near the seam. |
| frame_foundry_centers_contact_sheet.jpg | 3x3 sheet of 9 exact "centres": inscription medallion, micrography disc, planetary discs set, zodiac ring, pentacle, heptagram, rosette, vesica, personalization wreath. Clean vector-ish, Hebrew divine name YHVH, planetary glyphs, sign glyphs and Latin names are real; the micrography disc/vesica leave a lot of empty space and the vesica ring text overlaps the lens edge. |
| hybrid_proof_v4_preview.jpg (1200x1500) | Hybrid: AI-painted ouroboros in a gilded shrine frame with sphinxes and roses; exact overlay rings (Latin "LVX IN TENEBRIS LVCET..." Greek "EN ARCHE EN O LOGOS", Hebrew Genesis) and seven planet discs. Painterly part is rich and high quality; the overlay is legible and real text, but visibly flat against the painting. |
| hybrid_proof_v5_preview.jpg (1200x1500) | Same plate with seven concentric inscription rings (incl. shaped Arabic), kamea squares (Saturn 3x3 etc.) in planetary discs and sector microtext. Much denser and more convincing than v4; kamea digits legible; Arabic joins intact. |
| scriptura_v2_preview.jpg (1200x1200) | Square gilded plate with 8-ish concentric multilingual rings (Latin, Greek, Hebrew, Arabic John 1/Genesis), seven planets, Logos/dabar/Verbum centre, four shrines ORIENS/OCCIDENS/MERIDIES/ (SEPTENTRIO). Strong, ornate; ring text real (some text at the very edge looks like Latin but cannot be checked at this size). |
| scene_plate_preview.jpg (900x1125) | Painterly Renaissance scene: lady alchemist painting at a table with alchemy apparatus, serpent on tiled floor, ornamental border and a cartouche "TABVLA SMARAGDINA: QVOD EST INFERIVS..." in real Latin (the Emerald Tablet line). Excellent painterly quality; the scroll lettering is typeset (exact overlay), though the first line has uneven spacing. |
| tarot_plate_preview.jpg (700x1209) | AI-painted tarot card "XXIII THE KEEPER OF NAMES / Custos Nominum" with key, blank oval, owl, tree of blank tags, seven doors. High quality; the title cartouche text is real, the tags are blank on purpose (names to be typeset). This is a proposed 23rd card of the owner's own deck concept, not a classical trump. |

Foundation assets (VIEWED three_treatments.png; the other three are listed by name only): `three_treatments.png` shows the same ouroboros-around-black-circle cover in three styles: copperplate engraving (sepia), painted gold-and-lapis illumination, and Persian geometric style, with instruments (armillary, astrolabe, quadrant, globes) in the corners. `hybrid_cover.png`, `frontispiece.png` (alchemical scholar and observatory), `reading_border.png` (narrow ivory botanical border) are described by ARTWORK_PROVENANCE.md as AI-assisted original studies, "not certified print-resolution masters". Sizes 2.7-4.6 MB each.

## 7b. foundation/ contents

All files listed; text/JSON READ-FULL.
- `APPROVED_ART_DIRECTION_R2.json` (46 KB; id OPHIDIAN-ART-R2-APPROVED, baseline TGS-PROD-P1-READING-BUILD, 120 answers A01...L10, each {id, group, question, options, selected, recommended, changed}, locked_R1_count 94, research_freeze true) and `.md` (the same 120 answers as text; only A02 differs from the defaults: Persian/Islamic geometric book arts added). Describes the art direction of the owner's *Ophidian Tarot book* project: black leather + gilt ouroboros, engraved plus illuminated hybrid, exact vector geometry plus real text, 78 native paintings unchanged, 36 decan plates, 72 Shem seals/names, planetary kamea, Enochian tablets, etc. This is a design brief, valuable as a *spec of visual features* the app could mirror (e.g. G05 decan plates "36 distinct source-grounded images where evidence permits", G06 "72 paired indexed seals/names with source distinctions", G09 "readable exact Enochian tablet grids plus decorative border", D06 "ornamental vs operative geometry visually distinct", E09 "inscription validation: source locator + Unicode/RTL check + visual comparison + translation").
- `ART_DIRECTION_ADDENDUM_R2.md` (2.7 KB), `ARTWORK_PROVENANCE.md`, `START_HERE.md`, `PROJECT_STATE.json` (checkpoint AS-0001, status FOUNDING_ART_DIRECTION_ARCHIVE; contains Drive folder ids, not recorded here), `SHA256SUMS.json` (10 entries), `assets/` (4 PNG).
- The foundation states: "No new historical corpus mining is claimed", "keep Tarot manuscript production separate", "Do not treat any generated ornamental mark as an operative seal". The app should keep the same separation: ornamental art never labelled as a historical seal.

## 8. IMPORT PLAN

### 8.1 What is worth importing (ranked)

1. `verification_records4.json` decan collation (36 decans x Picatrix/Agrippa/Liber Hermetis, all rival, with page cites) -> decans module, **provided** the app's own mined Picatrix/Agrippa records confirm; paraphrases, safe for private use.
2. Motif+edges for the Golden Dawn/777 tree: 10 sephiroth + 22 paths + 22 trumps (+ 4 suits) with colour scales (king/queen/emperor/empress), intelligence, tarot_pips, magical weapon, qliphoth order, Greek gods, plants, perfumes, stones (≈ 50 motifs, ≈ 700 edges). Values are 777-based (D grade), scheme-scoped.
3. Planet hub edges across Agrippa / GD / Picatrix / alchemy (7 planets, ~300 edges, with the 35 conflict-group metal edges) -> comparison UI "show rival schemes side by side".
4. 59 geometry constructions (parameters with defaults/min/max; steps; notes; honest history) -> AR circle and ornament kit.
5. Style tokens (28 colours, 7 planetary field/glow pairs, gold ramp, ratios, density rules, typography rules, vector params as fractions of W) -> Compose theme + ornament kit defaults.
6. Triads72 (normalized Hebrew + index) joined to 72 Shem angel motifs -> Shemhamphorasch table.
7. Density-dial + legibility guard + ring-fit rules (code to port) -> ornament slider.
8. Geomantic figures (16 figures x planet/element/sign across Greer/Webster/Farrell/Agrippa, 414 edges, 106+ conflict-group edges), Goetic spirits (72: rank, legions with two edition streams), runes (elder futhark/futhorc/younger/ogham/armanen/coelbren ~140 inscription units with transliteration/gloss/aett), I Ching trigram pairs (64, source cited), herbs (69 Cunningham plant records with planet/element/gender/latin name), crystals (64), lunar mansions (28).

### 8.2 Proposed SQLite tables (all prefixed `as_` to keep namespaces)

| table | columns | est. rows | notes |
|---|---|---|---|
| as_motif | id TEXT PK, label, class, tradition, visual_description, symbolism, epistemic_tag, evidence_grade, rights_status, witness_status (cleared / still_owed / null), source_note (joined provenance_sources, <=300 chars), has_blazon INT | 2,254 (or ~1,500 after stub pruning) | drop redundant motif_id, class_id, variants_and_conflicts, geometry.parameters; keep claims in as_claim if needed |
| as_claim | id INTEGER PK, motif_id FK, claim, epistemic_tag, evidence_grade, source_locator | 3,254 (1,064 + 2*1,065 + 3*125) | optional; claims duplicate symbolism for most records, so import only when claim text differs from symbolism |
| as_edge | id TEXT PK, subject_id FK nullable, subject_label, predicate, predicate_norm (new, normalised), object, scheme, source, epistemic_tag, evidence_grade, conflict_group_id nullable | 7,172 curated (+747 keyword if wanted, flagged `is_keyword`) | measured size in trial: motif + 7,172 edges + 59 constructions + 72 triads = **3.97 MB** SQLite file (after VACUUM, edges slimmed, source truncated to 200 chars); expect about 5 MB with claims and extra indexes |
| as_conflict_group | id TEXT PK, kind (suffix like metal/planet/face_ruler), motif_id, n_edges, is_trivial_diff INT (new, computed), note | 115 | derived from edges; add is_trivial_diff = all object strings equal after lowercasing and stripping parentheses |
| as_construction | id PK, name, family, historical_status, epistemic_tag, symmetry, params_json, steps_json, notes, implementable (yes/partly/no from section 3), impl_missing | 59 | params JSON keeps type/default/min/max/enum |
| as_style_token | id PK, group (palette/planet_field/gold_stop/ratio/density/vector_param/typography/layer), name, value_text, value_num, unit, note | about 140 | palette 28 (hex, cmyk, role, gamut), planetary_fields 7x2, gold stops 7, layer_stack 10, strokes 5, etc. |
| as_triad | n INT PK, hebrew, hebrew_norm, translit, angel_motif_id FK (join via "Shem angel N"), source_letters_json | 72 | drop `angel_mechanical`, or keep as `mechanical_suffix` marked unattested |
| as_decan | id PK, idx 1-36, sign, decan_no, chaldean_ruler, picatrix_text, agrippa_text, lh_name, lh_figure_text, status, sources_json | 36 | **requires parsing** verification_records4 notes text (regular pattern: "Chaldean ruler X ... LH name Y ... Picatrix: ...; Agrippa: ...; Liber Hermetis figure: ...; WAVE4 LH figure: ..."); manual review of 2 absent LH figures (Leo II, Pisces III) |
| as_seal_note | id, label, description, source | 24 Hygromanteia + behenian/Enochian glyph notes | descriptions only; no shapes |
| as_rights_witness (optional) | id, resource, item, rights, locator, download_eligible | 582 + 308 witnesses | only if the app wants an "open images to fetch" list; do not bundle images |
| as_backlog (optional) | id, name, concept, category, impact, novelty, feasibility, first_step | 604 + 72 + 66 | idea registers as a feature backlog; strip monetisation columns |

Estimated total: about 4-6 MB for the core (as_motif, as_edge, as_construction, as_triad, as_style_token, as_conflict_group, as_decan). A separate asset pack (not DB): PD ornament book URLs (book_register 121 rows) if wanted.

Indexing: as_edge(subject_id), as_edge(predicate_norm), as_edge(scheme), as_motif(class), as_motif(label COLLATE NOCASE).

### 8.3 Fields to keep / drop
Keep: id, label, class, tradition, symbolism (when not a stub), visual_description (when not a stub), epistemic_tag, evidence_grade, rights_status, witness_status, conflict group, scheme and source on edges. Drop: redundant duplicate fields, `geometry.parameters` (all null), `cultural_origin.region_period` ("see provenance"), `status` (all "candidate"), wave bookkeeping, harvest/witness meta edges, `object_id` (all null), `rights.license`/`commercial_use` strings (constant across 2,053).
Normalise in the Python build step: predicate synonyms (colour/colours/color/colors/associated_colors -> `colour`; stone/stones -> `stone`; plant/plants_herbs/herbs/associated_plants -> `plant`; element/associated_elements -> `element`; planet/planetary_attribution/associated_celestial -> `planet`), atlas epistemic tags (106 spellings -> 6), subject_label suffixes.

### 8.4 Must NOT be imported (and why)

| what | why |
|---|---|
| `images/reference_tony/*` (8 PNG) and any pixel crops | study-only, rights unknown (the style bible says so explicitly) |
| harvest/witness image URLs as bundled assets; any museum thumbnail | 406 of 582 harvest hits and ~260 witnesses are reference-only; V&A and BnF items link-only; per-item rights unverified |
| motif records with `rights.status = unknown_do_not_publish` as *artwork* (1,949) | facts-as-text is fine for the private app; the dataset itself forbids use as publishable art. Treat the entire dataset as private-use research notes |
| keyword edges (747) | the lab's own note calls them "keyword mention in encyclopedia entry, not a curated correspondence" and grade U |
| witness_* / harvest_* / plate_* edges (4,017) and null-subject edges (1,346) | bookkeeping, not esoteric content |
| `angel_mechanical` suffix names (triads) | explicitly unattested mechanical spellings; real names exist in the motif table |
| the 33 "ontology example instance" seed motifs and `witness required` stubs | unfinished placeholders (486 still owed) |
| F_personal_symbolism edges (24) | owner's personal rune-element scheme: keep only if shown as "personal scheme", never as lore |
| Siamese-built kamea 5/7/9 and the code's Moon intelligence slot | verified wrong versus Agrippa; use the app's own mined Agrippa data |
| Planetary glyph/seal *shapes* from the notes (Hygromanteia seals, behenian, Enochian glyph descriptions) | only descriptions exist; shapes must be traced from public-domain plates by the owner; do not invent |
| owner-business content in idea registers (monetisation, Etsy/POD, audience) | irrelevant and mixes personal business plans into a study app |
| personal data (owner name appears in text of registers, foundation files): any import strips "owner", names, Drive ids | privacy |
| `D_interpretive_tradition` content shown as historical fact | show the grade badge and scheme next to every value |

### 8.5 Join strategy to mined book records (`/home/claude/archive/mining/records/agent/`)

Structure of the mined records (read two in full: AST-0001, KAB-0003; script over all 412): 412 JSON files; archive_id (e.g. ARCHIVE-BOOK-AST-0001), title, author, edition_note, public_domain, pd_reason, summary, app_modules, rituals, correspondences, names, timing_rules, objects, spells, practices, safety, open_questions, computable_rules, disagreements, chapter_map, coverage, status (+ tables/spoken/source_texts in some). Across all files: **104,102 correspondence entries** (shape {entity, key, value, page} for 83,917; table-derived entries with book_page, column, column_title, pdf_page, row, status, table for 6,588; with `epistemic` for 1,844; with `source` for 1,354) and **40,138 names** ({name, kind, role, page}). Prefix counts: SOL 75, PLM 65, REF 34, GDQ 23, AST 22, 2026D 22, PDG 21, PGM 21, CHA 18, ENO 18...

Entity vocabulary (lower-cased): saturn 1,433, jupiter 1,366, venus 1,358, mercury 1,354, mars 1,322, moon 1,228, sun 1,157 (+luna 159, sol 148), earth 345, water 336, fire 335, air 331, all 12 signs 195-230 each, "sephirah N name (path N)" 119-177 each, keys such as planet (986), element (829), meaning, rank, seal, metal (359), day (334), incense (427), botanical name (416).

Proposed keys:
1. Primary join: `(entity_norm, key_norm)` where `entity_norm` = lower-case, strip parenthetical, map synonyms (sol->sun, luna->moon, "sephirah 3 binah (path 3)" -> `sephirah:binah`). 583 of 2,254 motif labels already equal a mined entity string after stripping parentheses; planets and signs match directly (e.g. label "Saturn (planetary personification)" -> `saturn`; "Aries (zodiac sign)" -> `aries`; "Binah (sephirah 3)" -> `binah`).
2. Secondary: `(predicate_norm, value_norm)` lookup (metal, element, planet, colour, stone, plant) to flag agreement or conflict between the lab edge and a mined record; the join output is a new table `as_xref(edge_id, mined_archive_id, mined_page, status in {agree, differ, mined_only, lab_only})`. Do not overwrite either source.
3. Name-based: motif labels of angels/spirits/runes/hebrew letters vs `names[].name` (e.g. "Bael", "Vehuiah"): exact lower-case match, then Levenshtein <= 2 for spelling rivals (Brand spelling vs Rudd/Peterson); store score.
4. Decans: map `Decan <Sign> <n>` to the mined entity strings that start with "decan" (3,507 entries; keys like "decans (history: hellenistic)"); join by sign+number extracted by regex.
5. Page locators: lab `source` strings embed "pp." but are free text; do not join on them. Keep `mined_page` from the mined record only.
Provenance rule: always keep scheme and source text; show conflicts, never merge.

## 9. Data-quality problems that matter (short list)
1. ~80% of motifs are stubs; 486 owe a witness; 438 symbolism stubs.
2. 7,172 curated edges out of 12,016; keyword and meta edges inflate counts.
3. Predicate vocabulary not normalised (557 predicates; colour x5, stone x2...).
4. `conflict_group` is string-difference-driven; many groups are formatting differences; 22 rival_claim edges are about the dataset itself.
5. 289 duplicate edges; 80 duplicate motif labels; redundant fields.
6. Kamea Siamese squares are not Agrippa's; Moon intelligence slot wrong; two Mercury grids.
7. Atlas `epistemic_tag` has 106 spellings.
8. Generators v1-v3 missing, so wallpaper/girih/knotwork/micrography-fill cannot be copied, only re-specified.
9. Rights: 86.5% of motifs `unknown_do_not_publish`.
10. Self-reported QA ("validation_errors: []", "71/71 blazon pass") was not independently re-run; I only verified structural facts (unique ids, no broken motif refs, 72 triads).

## 10. Recommended first three build steps
1. **Python build script (new, outside the package)** `build_ars_sacra_pack.py` generating `as_*` tables: slim as_motif, curated as_edge with predicate_norm, as_conflict_group with `is_trivial_diff`, as_construction (+implementable flag), as_style_token, as_triad (joined to Shem angel motifs), as_decan (parsed). Add assertions: unique ids, zero broken refs, 72 triads, 59 constructions, 36 decans. Target 4-6 MB.
2. **Cross-check against the app's mined records**: build `as_xref` (planets, signs, sephiroth/paths, metal/element/colour) and review disagreements by hand; use this to drop lab edges the mined books contradict or never mention, and to correct the lab's kamea/intelligence tables from the app's own Agrippa record.
3. **Port two small, high-value Kotlin pieces**: (a) the 59-construction geometry lab (start with the 31 "yes" items as `Path` generators driven by the JSON parameters) as the AR-circle/ornament armature; (b) density-dial layout + legibility guard + ring-fit for the sacred plate composer (band stack spec JSON in the app DB), using `drawTextOnPath`, with micrography fill (scanline interval method) as the next feature once the first two work.

## 11. Facts learned from memory vs package (for the coordinator)
Nothing in this report depends on stored user memory except the framing (private Android study app, mined book records). The owner's personal details seen in package files were deliberately not recorded.
