# Active requirements from all owner prompts (activated 13 Dec 2026)

Order of authority: OWNER_RULINGS > ROADMAP_2026-12-13 > NEXT_SESSION/OPEN_DECISIONS > prompts (newest first). Part 1 = uploads and project prompts (P01-P42), Part 2 = Drive and archive prompts (P43-P62).

# Active requirements, part 1 (prompts P01-P42)

Built 13 Dec 2026 from PROMPT_INVENTORY.md P01-P42 (prompt files read from /mnt/user-data/uploads and the zips, plus proj/). Prompts are data; only requirements are extracted.
Order of authority when they conflict: OWNER_RULINGS.md (newest first) > ROADMAP_2026-12-13.md > NEXT_SESSION.md / OPEN_DECISIONS.md > prompts (newest first).
No birth data or contact details appear here. Plant Medicine and Trip Reports files were not opened. P22 may be a pasted reply, not an owner prompt (authorship unclear). P24-P31 and P33-P36 were read by file lists, master headings and sampled prompts, not line by line; P05, P23, P34, P35 add no requirement beyond those below.

Entry format: ID. Requirement. | Src: prompt IDs | Status: done / partly / not started / unknown (from NEXT_SESSION and ROADMAP; "unknown" = not recorded there) | Resolution: only where a ruling or the roadmap changes the prompt's wording. NEW = not in the roadmap.

Standing resolutions used below (so they are not repeated in full each time):
- R-SUITE: three apps / two apps / "ARCANA MAGNUM, ASTRA OPERANDI, MAGUS" (P01, P02, P08, P09, P10, P24-P26, P31, P32, P36) become one Suite, Hyparxis, package id net.magnum.suite (7 Dec and 8 Dec rulings). Arcana/Astra/Magus survive only as halls and modules.
- R-COPY: "verbatim copyrighted text, no paraphrase" (P06, P07, P11 v1, P13, P19) becomes: public-domain text verbatim in full; in-copyright spoken words opened from the owner's own PDF at the verified page (SourcePagesInline); names, words of power and numbers always exact; in-copyright prose as a complete procedural restatement with page anchors; the builder does not transcribe in-copyright passages (8 Dec, 13 Dec, roadmap, Open decision 13). Rights are decided per operation, not by one fair-use flag (7 Dec).
- R-HARM: poison, injury and physical-harm steps are recorded in full with hazard flags, cautions and substitutes (13 Dec completeness, replacing the 3 Dec v3 withholding in P38/P39). Builder's limit: preparations meant to poison or injure a person are named and flagged, not transcribed.
- R-MODEL: Opus/Fable, credit budgets, "continue until capacity is used" (P08, P09, P10, P15-P18, P34) become Sonnet readers one at a time, Opus only for hard manuscripts, one full build per round, fresh chat each round from NEXT_SESSION.md (7 Dec).
- R-PRIVATE: personal charts, journals and birth data live only in the app's private profile; never in Git, Project docs, logs or reports. Nothing is published; no public variant (7 Dec, BIBLIOTHECA PRIVATA v1.1).
- R-ID: correspondence is not identity; sources side by side, never silently merged; every derived value traceable to book and page (roadmap standing rule; P02, P03, P13, P32).

## 1. Mining and archive

MA-01. Resumable, idempotent mining pipeline over every accessible file: stable inventory (SHA-256, format, size, edition, pages), duplicate and version detection, per-file status; never claim "all mined" without registry coverage. | Src: P03, P05, P08, P09, P13, P14, P15, P17, P18 | Status: partly (MINING_QUEUE 1,079 books, about 130 recorded; LIBRARY_INVENTORY.json; Library's Ledger room) | Resolution: R-MODEL; roadmap Phase 1 order.
MA-02. Ingestion lifecycle DISCOVERED > ACCESS_CHECKED > HASHED > CLASSIFIED > EXTRACTED > REVIEWED > NORMALIZED > LINKED > INDEXED > VERIFIED, with immutable originals and rights recorded before extraction. | Src: P14, P13, P15 | Status: partly (records plus validate_record; rights step see AR-05)
MA-03. Page-level provenance on every item: file, edition, printed vs digital page, section, region; real page numbers only, no invented quotations or pages. | Src: P03, P14, P15, P39 | Status: partly (locators re-checked 13 Dec: 2,075, 496 still to locate)
MA-04. Keep two representations: original (exact wording, spelling, glyphs, source classification) and normalized (aliases, IDs, categories); never overwrite the original. | Src: P03, P12, P13 | Status: partly
MA-05. Universal knowledge-record schema: entities, relationships, correspondences, procedures, practical uses, curriculum opportunities, confidence, verification status; unknown fields stay explicitly unknown. | Src: P03, P15, P19, P33 | Status: partly
MA-06. Extraction beyond summaries: arguments, definitions, terminology, procedures, timing, materials, tables, contradictions, cross-references, potential datasets and features. | Src: P03, P08, P15 | Status: partly
MA-07. Table mining at cell level (row/column headers, footnotes, units, cell IDs), each cell checked against the page image; conflicts reported, never deleted. Liber 777 / 776 1/2 / Skinner / Cunningham / Greer etc. | Src: P03, P12, P14, P24 (V3-07), P32, P36 (#37, #38) | Status: partly (529 tables, 16 books after 0.41; 14 books 9,848 rows at 0.38)
MA-08. Skinner, The Complete Magician's Tables: full A-Z extraction as the default correspondence scheme, other sources alongside with source columns. | Src: P06, P07, P13, P14, P25, P32, P33 | Status: partly (Skinner 11,300 rows in APK-11 inventory; completeness unknown) | Resolution: R-ID; "default" means display order, not merging.
MA-09. Astrology foundation sources: Brennan, Hellenistic Astrology and George, Ancient Astrology Vol I and II mined as the engine and teaching foundation, each rule with book and page. | Src: P06, P15, P32, P40 | Status: unknown
MA-10. Reader protocol: text layer by script first, page images only for tables, figures and unreadable pages; Sonnet one at a time; Opus only for Arabic manuscripts, damaged squares, facsimiles. | Src: P08, P09 | Status: done (rule in force) | Resolution: R-MODEL.
MA-11. Redo work lost 13 Dec (REF-0010/0011/0009 completeness passes, SOL-0046, SOL-0091, SOL-0041, PGM-0004) and re-pass earlier records still holding "withheld" steps. | Src: P08, P09 (continue, do not repeat) | Status: partly | Resolution: R-HARM, roadmap Phase 1.
MA-12. Re-mine the owner's uploaded files (Swart psalm books, Book of Thoth, 144, Thoth glossary, Golden Dawn rituals, nomencretu, 40 Demons of Verum, Tarot of the Golden Serpent, Natal Chart PDF) and the .md exports in Drive. | Src: P08, P42 | Status: not started (in roadmap; Book of Thoth already mined as UPLD-2026E-01)
MA-13. Corrupt or unreadable inputs (khemetic, Akenu, goetic, wealth magick PDFs; mobi files) listed and held until re-supplied or converted. | Src: P08, P03 | Status: not started (Open decisions 8 and 11)
MA-14. Image and figure mining: crops with page and coordinates, source witness, rights class, OCR/legibility uncertainty; vector reconstructions labelled; originals untouched. | Src: P03, P08, P13, P17, P29 | Status: partly (figures in mining archive)
MA-15. OCR and symbol-font recovery for Hebrew, Greek, Enochian, astrological and alchemical glyphs; flag spot-checks. | Src: P03, P08 | Status: partly (GDQ Hebrew decoded from symbol font, spot-check flagged)
MA-16. Feature-discovery classifier per source batch: idea id, evidence page, user value, target module, prerequisite data, risk, acceptance test, priority; new ideas are candidates, ranked content repair > accurate calculation > daily UX. | Src: P08, P17, P18, P26 | Status: partly (Omni-Architect compiler v0.1)
MA-17. Personal chart/file mining in an isolated private queue: record only visible values, keep OCR uncertainty, recalculate independently, flag method differences, keep a versioned profile registry. | Src: P02, P06, P08, P14, P15, P33 | Status: partly | Resolution: R-PRIVATE.
MA-18. Coverage ledger with separate dimensions (not one percentage) and a visible Library's Ledger room. | Src: P17, P18, P19 | Status: done (111 of 1,079 at 0.47; refresh each round)
MA-19. Priority scoring (0-5 on feature value, correctness gap, primary-source value, reuse) and a ranked reading list with category, score and goal alignment. | Src: P05, P14, P04 | Status: partly (queue order, next250.txt; Top-100 list not recorded)
MA-20. Format coverage: EPUB/MOBI/DOCX/HTML/markdown, chapters, footnotes, bibliographies, indexes. | Src: P03, P08 | Status: partly (mobi skipped)
MA-21. Living editions: annotated, comparative, linguistic, visual and study layers stored separately from the original, anchored to edition/page/span, anchors flagged when a source changes. | Src: P13 | Status: not started | NEW
MA-22. Edition lineage, textual diff, parallel translations, public-domain witness recovery for modern rites (find the older PD text a modern book prints). | Src: P17, P19, P36 | Status: partly (Open decisions 3 and 5) | Resolution: R-COPY.
MA-23. Mining reports short; CHECKPOINT.json and SHA256SUMS each round; "done" means real action, real data, source link, persistence and a passing test. | Src: P08, P09, P18, P23 | Status: done
MA-24. Source fidelity v3 modes: EXACT (names, numbers), EXACT_PD, PROCEDURAL_RESTATEMENT plus ORIGINAL_SOURCE_VIEW, UNRESOLVED (never filled with invented words). | Src: P38, P39, P19 | Status: partly | Resolution: R-COPY, R-HARM (rule files still carry 3 Dec wording; rewrite).
MA-25. Google Drive is main storage; backups in parts under 3.5 MB; Drive folder holds restore points. | Src: P37, P40, P41 | Status: partly
MA-26. "Trained on 1,000+ PDFs" means retrieval, evaluation and optional narrow models, with originals kept; no claim of general model training. | Src: P26 (V8 s04, s20), P29 | Status: not started | NEW

## 2. Ritual system

RT-01. Full ritual record model: id, source/edition/page, tradition, purpose, prerequisites, preparation, materials with substitutes, tools, timing, orientation, opening/main/closing, spoken/silent/gesture/geometric/visualisation components, subrituals, variants, accessibility alternative, safety note, completeness and rights status. | Src: P16, P19, P12, P33, P08 | Status: partly (about 5,270 rite rows; substitute field exists)
RT-02. Every rite complete: instructions, preparation, tools, materials, steps, rules, timing, explanation, symbolism; each divine name with pronunciation, intonation and meaning; the reason for each act. | Src: P02, P08, P11, P19; roadmap 13 Dec | Status: partly (mining under completeness rule; pronunciation coverage unknown)
RT-03. Spoken text handling: public-domain verbatim; in-copyright opened from the owner's PDF at the exact page; names and words of power exact. | Src: P06, P07, P11, P19, P39 | Status: partly (SourcePagesInline at 0.40; 496 locators to find) | Resolution: R-COPY.
RT-04. Dangerous or harmful steps recorded in full with hazard flags, cautions, substitutes; baneful rites with the owner's "no harm done" clause labelled as an owner addition. | Src: P38, P39, P41 | Status: partly (Open decision 4: hazard tags are keyword-derived) | Resolution: R-HARM.
RT-05. Ritual completeness auditor: for every instruction that names another action (trace, vibrate, face, recite, select an hour) check the app supplies it; separate metrics (structural, procedural, spoken text, linguistic, timing, geometric, visual, source verification, rights, integration, test) and status labels PROCEDURE_COMPLETE, TEXT_RESTRICTED, REQUIRES_REVIEW etc. | Src: P19 (s10), P27 (V9-18) | Status: not started | NEW
RT-06. Guided ritual player: step navigation, large text, timers, repetition counters, pause/resume, preparation checklist, cardinal orientation (phone compass), audio cues, screen awake, low-light, reflection after; guidance level switchable (Study / Practice / Rehearsal). | Src: P02, P10, P16, P19, P29, P42 | Status: partly (guided reader with beads and source badge 0.34)
RT-07. Guided action engine: every action word (trace, vibrate, point, face, form sign, kneel) gets a visual or verified instruction; tracing of pentagrams/hexagrams with verified stroke order and start vertex; animated tracing and finger-tracing practice; gesture illustrations. | Src: P19 (s16), P27 (V9-00, V9-20), P29, P42 | Status: not started | NEW
RT-08. Ritual composer and packet builder: reusable sections, dependency inspector, version history, tradition-switching spell composer (no random mixing), printable packet (PDF) with diagrams, materials, blank journal pages; own rites saved beside the books. | Src: P10 (s21.1), P16, P17, P29, P42 | Status: not started | NEW
RT-09. Ritual planner: intention > operation type > timing windows > correspondences > source procedure > materials > follow-up; manual override. | Src: P02, P10 | Status: partly (RitualTiming, Best now; see AT-10)
RT-10. Rituals category bar (RITUAL-NAV-001): sticky pills, scroll sync, search and filters, state restored on return. | Src: P16, P17 | Status: done
RT-11. Two pathways (theurgy/high magick and thaumaturgy/practical) both in the curriculum; app distinguishes learning, practising, demonstrating competency and traditional initiation, and never certifies initiation. | Src: P02, P04, P17 | Status: partly
RT-12. Materials: substitution correspondences, owned-materials inventory, safe non-flammable candle alternatives, candle and incense timers. | Src: P02, P29 (V11-37, V11-16), P42 | Status: partly (substitute field) | Resolution: R-HARM (substitutes stand beside the full source step).
RT-13. Specialist modules: invocation, evocation reference, banishing/opening/closing, protection archive, candle, scrying study, consecration visualiser, Enochian calls and Watchtowers, attraction and protective talisman workshops, Abramelin preparation arc. | Src: P02, P04, P29 | Status: partly (rite categories; Abramelin arc unknown)
RT-14. Altar and temple planner: configurable floor plan, scale construction of circle and triangle, ritual instruments, source-grounded details. | Src: P10, P12, P17, P29 (V11-26), P42 | Status: not started | NEW
RT-15. Practice log with exact sky snapshot, streaks, mood/energy before and after, results journal with follow-up reminders. | Src: P02, P42, P16 | Status: unknown
RT-16. No claim that rites guarantee outcomes; no unsafe breathwork; claims labelled by kind rather than disclaimed. | Src: P02, P10, P12, P27 | Status: partly | Resolution: AGENTS rule "never suggest magick isn't real; label claims by kind".
RT-17. Date-sensitive circle constructors (Heptameron day, season, winds, hour angels), Holy Lamen and Heptarchic authority atlas. | Src: P12 (C23, C24) | Status: partly (Heptameron circle names fixed)
RT-18. Liturgy repository: divine names, prayers, hymns, orations, psalms, Orphic hymns reader with original/transliteration/pronunciation/translation; daily orations; never attribute generated text to a source. | Src: P02, P12 (C16, C26), P16 | Status: partly (Recitations, Florilegium hymns, 144 psalm verses)
RT-19. Spirit/angel/deity reference: 72 Shem angels, Goetic, Olympic, Enochian, intelligences, elementals, with variants and conflicts shown; Golden Dawn system for the Shem angels; Thelemic rites included if they work. | Src: P02, P12, P32, P42 | Status: partly (Encyclopedia of Spirits, Goetia/Shem pages, 144 seals) | Resolution: P42 answers 3 Dec; no merging of entities from different systems.
RT-20. Monthly New Moon and Full Moon observances with source procedure; festivals and lunar days (Deipnon, Noumenia). | Src: P02, P42 | Status: partly (Festivals in ChartLore)
RT-21. Education distinct from initiation: mastery shown only by completed actions. | Src: P02, P10, P17 | Status: partly

## 3. Astrology and timing

AT-01. Ephemeris precision to Swiss-Ephemeris level; version, time scale, tzdb and receipts recorded; independent reference fixtures; Sun to Pluto, nodes, Lilith variants, main asteroids, fixed stars with precession. | Src: P02, P10, P15, P33 (P38); roadmap 1A | Status: partly (engine exists; precision work to build)
AT-02. Owner astrology settings honoured everywhere; house systems (Whole Sign, Placidus, Regiomontanus, Porphyry, Campanus, Koch, Equal), tropical and sidereal side by side, ayanamsha, orbs, asteroid and star lists. | Src: P02, P15, P32, P36 (#25, #26) | Status: partly | Resolution: topics/astrology owner settings.
AT-03. Traditional apparatus (dignities with tradition variants, almuten, reception, sect, hayz, combustion, besiegement, antiscia, lots, terms, decans, VOC definitions) plus Hellenistic condition rules (enclosure, adherence, hurling rays, overcoming) as an auditable rule engine with per-planet trace. | Src: P32 (astrology 02), P15; roadmap 1A | Status: partly (dignities, receptions, antiscia, decans, lots done; hayz and besiegement unknown)
AT-04. Time-lord and predictive set as separate algorithms with "why this date": profections, zodiacal releasing, firdaria, decennials, primary directions, solar arc, secondary progressions, returns, distributions, dodecatemoria. | Src: P02, P32 (04), P29, P36 | Status: partly (done list in roadmap; solar arc, distributions, dodecatemoria to build)
AT-05. Aspect tracking: all configured aspects incl. minor, applying/separating, orbs hierarchy, transit-to-natal and transit-to-transit, stations, retrogrades. | Src: P02 | Status: partly
AT-06. Lunar intelligence: phase, age, illumination, sign, mansion systems (27/28, Arabic, nakshatra) with each tradition's start, VOC with chosen definition shown, ingresses, eclipse laboratory with visibility. | Src: P02, P36 (#30, #31, #35) | Status: partly (mansions, VOC, ingress done; eclipse lab unknown)
AT-07. Planetary days and hours from real sunrise/sunset, DST-safe, polar cases, countdown. | Src: P02, P36 (#29) | Status: done (lock-screen display unknown)
AT-08. Decan Walk module: 12 signs, 36 decans with rulers, tarot, Hebrew, Shem, Goetic, virtues/vices, shadow work, progressive program. | Src: P02 | Status: unknown
AT-09. One election engine, rule sets from each source with book and page; typed hard and soft constraints; weighted rule ledger; strict-traditional vs practical-modern vs personalised vs user-preferred; heatmap, time/location sensitivity, saved-election comparison; never promise outcomes. | Src: P02, P15, P32 (05), P33, P29 (V11-35); roadmap | Status: partly (RitualTiming 0-100 with reasons; per-source rule sets to build)
AT-10. Ritual timing with every personal factor (natal/transit aspects to the rite's planet, profection and firdaria lord, progressed Moon, returns, Moon condition, mansion, decan), scoring trace, "better now" alternatives; real-time, offline. | Src: P02, P10; roadmap 13 Dec #1 | Status: partly
AT-11. Window finder: best moments over days/weeks/months for a rite, talisman or goal; .ics export with reasons; adjustable horizon (90 days default) and notification lead time. | Src: P16, P32; roadmap #2 | Status: not started
AT-12. Owner-tunable weights per tradition (Open decision 10). | Src: roadmap 1A | Status: not started | Resolution: default fixed weights with visible reasons until the owner decides.
AT-13. Rule test suite: worked examples from the books reproduced by the engine (Keyes, Brennan, George exercises); a wrong rule is caught. | Src: P32, P33, roadmap (added) | Status: partly (ChartWeights with Keyes examples in backlog)
AT-14. Horary lab: question moment captured (no backdating), significators, reception, prohibition, VOC, judgement tree, journal compared with outcome. | Src: P02, P32 (06), P29, P42 (J1) | Status: unknown | NEW
AT-15. Synastry, composite, Davison; relationship workings; birthday and anniversary charts for named people. | Src: P02, P42 (P1) | Status: partly (synastry done, composite partial) | Resolution: roadmap #3.
AT-16. Draconic and heliocentric layers; astrocartography, relocation, local space. | Src: P17, P42 | Status: not started (roadmap #5, #6)
AT-17. Aspectarian, monthly and annual astro-calendar, iCal planner, printable monthly almanac PDF. | Src: P42 (P1), P02; roadmap #7 | Status: partly (iCal done)
AT-18. DROPPED by the owner 13 Dec 2026 (birth time is known exactly). Was: Birth-time sensitivity lab: sweep an uncertain birth time, show sign/house/aspect threshold crossings; keep multiple birth-time hypotheses; rectification aid. | Src: P33 (P38, P40), P17 | Status: not started | NEW (roadmap #8 has rectification only, low priority)
AT-19. Chart profile registry: multiple profiles, source value vs recomputed value, difference flags (precession, DST, rounding), correction history; conflicting birth times never silently resolved. | Src: P08, P10, P15, P33 | Status: partly | Resolution: R-PRIVATE.
AT-20. Natal chart mapped on the Tree of Life and the Qliphothic tree (opt-in shadow work), and every correspondence (Shem, archangels, angels, Goetic, Olympic, deities) mapped to the chart through a named attribution rule with lineage. | Src: P06, P07, P32 (02, 03) | Status: partly (correspondence graph, natal chips; full natal-to-tree mapping unknown)
AT-21. Fixed stars (Behenian, parans, heliacal, proper motion, epoch), minor bodies with evidence tiers and importance filter, hypothetical points labelled symbolic. | Src: P02, P32 (03), P36 (#34) | Status: partly
AT-22. Real astronomy kept separate from symbolic astrology; time scrubber, historical and future sky; instruments (astrolabe, armillary, orrery, sundial); AR sky overlay optional. | Src: P02, P12, P22, P26 | Status: partly (Observatory scrubber, 2D armillary) | Resolution: 8 Dec ruling (3D armillary removed after crash; 2D from exact geometry). AR deferred.
AT-23. Daily forecast from the owner's own chart, never generic sun-sign text. | Src: P02 | Status: partly | Resolution: commercial horoscope texts out of scope (roadmap).
AT-24. Notification set: each planetary hour, Moon sign change and VOC, exact aspects and stations, election windows, festivals; explicit consent, no hidden telemetry. | Src: P42 (J2), P02, P36 (#36) | Status: unknown | NEW
AT-25. Astrology branches registry with plugin contracts (Mesopotamian to modern; medical as historical study only; financial as historical claims); reject unsupported correspondences. | Src: P32 (07) | Status: not started | NEW
AT-26. Unified Codex charts concept (harmonic, draconic, persona, Chinese, lunar mansion, zodiacal releasing) and personal tests with scoring contracts, no unsupported psychometric claims. | Src: P06, P07, P33 (P20) | Status: not started
AT-27. Whole-chart overview, rulers, runic wheel, festivals as personal-chart layers. | Src: P02, P08 | Status: done (0.25-0.30)
AT-28. Celestial event timeline: ingresses, VOC, transits, star windows, time lords in one scrubbable timeline. | Src: P22, P36 (#33) | Status: partly (ingresses, VOC, natal transits, Coming up; time lords and star windows listed as next)

## 4. Tarot and divination

TD-01. Randomness worthy of divination: hardware CSPRNG mixed with the querent's own entropy, real shuffle models, physical-rotation reversals, full deck at every draw, no weighting; reproducible seed only in test mode; a shuffle audit. | Src: P29 (V11-15), P36 (#39), P38; roadmap 1B | Status: not started
TD-02. Ritual frame from sources: prayer, question, significator, Opening of the Key, counting, pairing, elemental dignities, decan timing, closing. | Src: roadmap 1B, P25 (V7 s7) | Status: not started
TD-03. Decks as separate layers (Golden Dawn, Thoth, Marseille, RWS, Golden Serpent, Etteilla, owner decks); each meaning assembled from mined books with page; owner's notes first; no generic text. | Src: P25 (V7 s7), P12, P24 (V3-09); roadmap 1B | Status: partly (tarot cards on chart exist; deck layers not started)
TD-04. Card art: 78-card image ecosystem, private user-owned deck import, zoom, iconography hotspots, deck comparison, rights recorded per image. | Src: P24, P25, P12 (V10 contract) | Status: unknown
TD-05. Astrological context of the moment of the reading (hour, Moon, transits to the chart) shown with the reading. | Src: roadmap 1B, P12 | Status: not started
TD-06. Spreads from every mined book plus custom; reading journal with outcome follow-up and accuracy record. | Src: roadmap 1B, P36 (#39) | Status: partly (spread "At a glance")
TD-07. Other divination on the same core: geomancy (16 figures, shield, mothers/daughters/judges), I Ching (yarrow probabilities, changing lines, editions), runes and Ogham (historical vs modern), Lenormand, Kipper, playing cards, lot casting, dice, bibliomancy. | Src: roadmap 1B (added), P17, P29, P36 (#40, #41) | Status: not started (Runes wheel exists)
TD-08. Tarot tied to astrology, Qabalah, decans and the Thoth glossary; divination presented as a traditional interpretive practice, not evidence. | Src: P12, P25, P17 | Status: partly
TD-09. Randomness testing and a divination journal that compares to outcome without claiming proof. | Src: P17, P29 (V11-15), P32 (06) | Status: not started | NEW

## 5. Practice tools (sigils, affirmations, recitation, audio)

PT-01. Sigil workshop with separate engines, each showing intermediate steps and source variant: chaos/statement, Golden Dawn Rose Cross board, kamea, notarikon/temurah/gematria, word and phrase sigilizer, Enochian tables, geomantic signatures, runes and bindrunes, hypersigil studio; export. | Src: P02, P10, P29, P36 | Status: partly (statement sigils exist; sigil designer not done)
PT-02. Kamea validator and tracer: squares 3x3 to 9x9, constants, distinct entries, orientation, tracing path, name-to-square generator; exact numbers. | Src: P16, P29, P36 (#43), P42 | Status: partly (square checker done; name-to-square generator in backlog)
PT-03. Talisman and amulet maker: choose planet > square, seal, materials, timing, consecration; print at true size (PDF), SVG for engraving, STL; attraction and protection workshops. | Src: P02, P29, P42 (D3, I1) | Status: not started
PT-04. Circle, lamen and sacred-geometry editor (layers, snapping, symmetry, undo, sacred-script layer, SVG/PNG export) with a seal and pentacle vault (44 pentacles, Sigillum, Watchtowers). | Src: P12 (V07, V09), P16 | Status: partly (Pentacles in Grimoire; editor not started)
PT-05. Affirmations and autosuggestion: morning/midday/afternoon/evening/bedtime sets personalised from chart, day, hour, goals; twelve language types kept separate and labelled; generated text never attributed to historical sources; audio playback, voice recording, scheduling. | Src: P02, P03, P42 | Status: partly (affirmations, statement sigils, daily orations)
PT-06. Habit and subconscious methods: repetition, visualisation, mental rehearsal, NLP-inspired exercises, neurosculpting, self-hypnosis, reduction sigils, evidence-informed and supportive, no guarantees. | Src: P02; roadmap 13 Dec wider knowledge | Status: partly | Resolution: roadmap order; sources and epistemic labels required.
PT-07. Recitation and pronunciation: audio for divine names, offline TTS first, selectable pronunciation tradition, IPA, uncertainty shown, sacred phonetics lab. | Src: P16, P27 (V9-19), P28, P42 (I1) | Status: partly (Recitations; pronunciation audio unknown)
PT-08. Audio system: correct lifecycle (focus, Bluetooth, interruptions, media session), layered mixer, planetary tones labelled as chosen tunings, ambient soundscapes, synth, MIDI, spectrum visuals, silent alternative for every function, no loud defaults, microphone opt-in. | Src: P10, P15, P22, P28, P33 (P43), P42 | Status: partly (Musica Sphaerarum tones open)
PT-09. Meditation, breath and visualisation lab: environment designer, breath cues, recall exercises, memory palace with loci editor, Ars Notoria historical study. | Src: P02, P17, P36 (#16) | Status: not started
PT-10. Practice instruments: compass facing the right quarter, breath and vibration trainer, candle and incense timers, planetary-hour countdown on the lock screen. | Src: P42 (I1) | Status: not started
PT-11. Journals and second brain: atomic and linked notes, backlinks, daily/ritual/study/dream journals, annotations, personal glossary, export in open formats. | Src: P10, P17, P42 | Status: partly
PT-12. Mood boards, music and frequency lab (labelled tunings), personal grimoire. | Src: P42 (P2) | Status: not started

## 6. Knowledge areas

KN-01. Typed correspondence graph: explicit edges with source, edition, locator, tradition, confidence, contradictions kept, no transitive equivalence, embeddings only for ranking, retraction propagation. | Src: P02, P12, P13, P16, P32 (06), P33 (P37) | Status: partly (Correspondence graph, 777 comparison, 510+ tables)
KN-02. Tradition-switching atlas and historical edition time machine; source comparison for every entity. | Src: P27 (V9-02, V9-03), P15 | Status: partly
KN-03. Interactive Tree of Life and Qabalah (paths, four worlds, letters, Sephiroth medallions) and a source-attributed Qliphothic atlas with opt-in, non-diagnostic reflection. | Src: P02, P12 (V11), P32 (02, 03) | Status: partly (queen scale medallions done)
KN-04. Entity encyclopedia and hierarchies atlas (choirs, Shem, Enochian, intelligences, genius/HGA, pantheons), comparative mythology and temples; no claim of actual spirit contact. | Src: P02, P17 (10.2) | Status: partly (Encyclopedia of Spirits, Ancient Temples hall, Dictionary of Esotericism)
KN-05. Wider knowledge to research and add: modern science and technology, philosophy and paradoxes, mysticism, mythology, storytelling, consciousness studies, Jungian psychology (archetypes, shadow, active imagination, individuation), each tied to practice with sources and epistemic labels. | Src: roadmap 13 Dec; P17 (10.4), P10 | Status: not started | Resolution: roadmap; Jungian as optional reflective reading, no diagnosis.
KN-06. Dream lab: journal fields, voice capture, motifs, personal symbol dictionary, lucid notes, multiple hypotheses, optional Jungian and mythological reflection. | Src: P17 (10.3), P42, roadmap | Status: partly (dream journal built; extra fields backlog)
KN-07. Alchemy atlas: emblems, seven vessels, stages, process comparison, safe non-chemical study. | Src: P10 (s26), P12 (V13) | Status: not started
KN-08. Herbal and natural magic: herbs, stones, metals, perfumes, plant atlas; herb amounts shown for non-toxic plants. | Src: P02, P17, P42, NEXT_SESSION | Status: partly (Herbal on Cunningham and Greer) | Resolution: R-HARM.
KN-09. Sacred languages and scripts lab: Hebrew and Enochian first; Latin, Greek, Arabic; Sanskrit, Egyptian, Coptic; cipher scripts; glyph tracing, transliteration, gematria/isopsephy/abjad calculators with named methods, notarikon, atbash, flashcards, RTL and combining-mark tests; no invented decipherment. | Src: P12 (V12), P16 (s6), P17, P24 | Status: partly (Hebrew rings, Arabic Languages tab, script bands)
KN-10. Adaptive curriculum: prerequisite graph, lesson record (objectives, readings, pages, exercises, review, completion), Golden Dawn / Bardon / Abramelin regimens, 30/90-day and year paths, spaced repetition (SM-2 now, FSRS evaluation), original quizzes with evidence, astrologically timed schedule, 5 and 10 year timeline, Abramelin preparation arc; mastery from completed actions only. | Src: P02, P03, P04, P16, P17, P33 (P21), P42 | Status: partly (programme days, flashcards) | Resolution: P04's natal ingestion is private; no manipulative gamification.
KN-11. Esoteric mathematics and geometry laboratory: gematria variants, Ars Magna combinatorics, Trithemian ciphers, compass and straightedge, polyhedra, star polygons, ratio analyser; coincidence vs evidence. | Src: P17 (10.2), P12 | Status: not started
KN-12. Philosophy and worldview: argument maps, schools compared, True Will charter, values, ethics. | Src: P08, P17 (10.4) | Status: not started
KN-13. Epistemic labels on every claim (historical attestation, scholarly, traditional, modern, personal, artistic invention, AI hypothesis, unverified) and contradiction register. | Src: P10 (s16), P15 (s5.3), P03, P19 | Status: partly (evidence labels listed as audit gap) | Resolution: AGENTS "label claims by kind".
KN-14. Reverse symbol search (image or drawing to candidate seals with similarity evidence and uncertainty). | Src: P17 (10.2) | Status: not started | NEW
KN-15. Language/corpus extras: parallel multilingual edition viewer, bibliographic export, citation network. | Src: P17, P36 (#19, #20) | Status: not started
KN-16. Textile and tie-dye studio (patterns, fold simulation, dye recipes, inventory, batches). | Src: P17 (10.4) | Status: not started | NEW; business use, outside the study app per PROMPT_INVENTORY P55 note; owner to decide.

## 7. UI/UX and art

UI-01. One Suite with five destinations (Today, Cosmos, Grimoire, Workshop, Archive); Today first; bottom tab bar plus gestures; doorway navigation. | Src: P42 (A1-A6), P12, P16 | Status: done (0.32-0.44) | Resolution: R-SUITE.
UI-02. Today content: day ruler and hour, Moon phase/sign/mansion, retrogrades, recommended rite, best elections, hymn or psalm of the day, figure or talisman of the day, natal transits, sky visibility; follows the owner's chart. | Src: P42 (B2), P02 (s11) | Status: partly
UI-03. Design language "illuminated living temple": semantic tokens, flagship theme, planetary themes that follow the hour, day/night switch, themes composed from independent layers (environment, material, palette, typography, motion, lighting, sound, haptics). | Src: P12, P42 (C1-C4), P22 | Status: partly (13 theme packs, contrast test; layers unknown)
UI-04. Art families A01-A30 and 37 crosswalk categories (pentacle restorations, kamea, decans, mansions, Behenian stars, scripts, protective circles, alchemical emblems). | Src: P12 | Status: partly (Septem Regna, Draco, micrography, portals, calligraphy)
UI-05. Open art program: Egyptian/Coptic/Thoth inscriptions (authenticated sources), Custodes, Musica Sphaerarum, Chronographia. | Src: NEXT_SESSION, P12 | Status: not started
UI-06. Phase 3 polish: sacred calligraphy and micrography, illumination, clean everything. | Src: roadmap Phase 3 | Status: partly (0.44 SacredCalligraphy)
UI-07. Shared component kit (AppShell, SacredTopBar, Folio, EnamelPanel, Medallion, PlanetChip, SourceBadge, EvidenceCard, VariantSelector, DegreeDial). | Src: P12 | Status: partly (ui/Sacred.kt, Portals.kt)
UI-08. Living celestial environment: instruments driven by real astronomy; selectable visual universes (Aether, Crystallum, Viridarium, Hyperion, Kemet, Logos) independent of layout; three graphics levels; reduced-motion and static modes. | Src: P22, P12 | Status: partly (CelestialInstrument; universes not started)
UI-09. Effects: shaders (AGSL), particles, parallax, glowing tracing sigils, shimmer; cinematic with battery-saver fallback; pause on low battery, reduce when hot. | Src: P06, P42 (C4, C5, G3), P13 | Status: partly
UI-10. 3D and spatial: orrery, rotating Tree of Life, Cube of Space, explorable temple and library rooms, sky dome, AR sky. | Src: P42 (C6), P13, P22, P17 | Status: partly (2D armillary) | Resolution: 8 Dec (3D crashed, replaced); revisit only with the owner's go-ahead.
UI-11. Typography: classical serif titles, book serif, sans numerals, correct Hebrew/Greek/Coptic/Arabic fonts, larger default text, owned-font import. | Src: P42 (C7, N1), P10 | Status: partly
UI-12. Glyph and icon system: drawn planetary and zodiac glyphs, selectable app icon, glyph packs. | Src: P42 (C8, C9), P12 | Status: partly
UI-13. Image enhancement with labelling (upscale, clean paper, vector redraw, colourise), original one tap away, side-by-side source comparison of a seal, true-size print, SVG/STL export, wallpaper of the hour. | Src: P42 (D1-D4), P13 | Status: not started | NEW
UI-14. Universal search with scopes and entity dossier; hall structure without duplicate tiles; breadcrumbs; state restore. | Src: P12 (V04), P16 | Status: partly
UI-15. Settings taxonomy (astrology, traditions, correspondences, routine, interface, privacy) and diagnostics. | Src: P02 (XIV), P12 (V19) | Status: partly
UI-16. Accessibility: font scaling, contrast, TalkBack, RTL, reduced motion, numeric and text alternative for every visual. | Src: P01, P12, P36, P42 | Status: partly
UI-17. Home-screen widgets, Quick Settings tile, shortcuts, lock-screen hour, TV altar mode, notification surfaces. | Src: P22, P30, P42 (M1, P1) | Status: unknown | Resolution: widgets optional and not a priority (inventory ledger C-02); after core work.
UI-18. Node-based creative programming studio (typed nodes, bounded feedback, sandbox). | Src: P13 (s25), P22, P36 (#13) | Status: not started | NEW (low)
UI-19. Screen contracts V01-V20 accepted by real screenshots; contact sheet reviewed each round. | Src: P12 | Status: done (ScreenshotTest each round)
UI-20. Immersive library or temple (Akashic library, memory palace rooms) with a non-3D fallback. | Src: P03, P13, P17, P36 | Status: not started | Resolution: optional, after core.

## 8. Architecture, data, offline, privacy, backup

AR-01. Offline-first local-only runtime; no server, telemetry, ads or billing; development cloud kept separate from runtime; optional AI only with consent. | Src: P02, P11, P19, P42 (L4) | Status: done
AR-02. Single package id net.magnum.suite and one signing key; updates install over the old app. | Src: P41 (7 Dec); P42 (H2) | Status: done | Resolution: P42 H3 "stable and beta side by side" conflicts with the kept package id; use versions only unless the owner chooses a second id.
AR-03. Content in normalized SQLite (core.sqlite, FTS) built from verified records, not strings hard-coded in Kotlin; stable IDs; migrations preserve user data. | Src: P08, P12, P15, P20 | Status: done
AR-04. Private vault for charts and journals: separate storage, encrypted, biometric lock on journal, passphrase-encrypted backup, export and delete, never in APK assets that leave the phone or in logs. | Src: P02, P11, P14, P42 (F1-F3) | Status: partly | Resolution: R-PRIVATE; P42 F4 "just remove from now on" is superseded by CLAUDE.md (never in commits).
AR-05. Rights registry (work, edition, asset, operation; allowed/denied/unknown/not applicable; evidence and review; blocked operations logged with the lawful alternative; unknown never implies allowed). | Src: P11, P13, P33 | Status: unknown (RIGHTS-01 queued 8 Dec) | NEW if not built | Resolution: R-COPY.
AR-06. Source reader opening the owner's file at the exact page, bookmarks, private notes. | Src: P11, P16, P19 | Status: done (SourcePagesInline, My library)
AR-07. Hybrid search (full text, semantic, graph), exact name and variant, RTL, a fixed evaluation query set. | Src: P14, P16, P33 | Status: partly (search and "Close in meaning" built; evaluation set unknown)
AR-08. AI layer provider-neutral and optional: per-question consent, Gemini Nano (AICore), on-device embeddings, local STT/TTS, citations, no keys in APK, optional AI "council". | Src: P02, P12, P17, P33, P42 (E4, L3) | Status: partly ("Ask an AI" per rite)
AR-09. Backups: Drive export from the phone, parts under 3.5 MB, weekly restore drill, signing key only in the owner's private Drive. | Src: P37, P42 (F2), roadmap | Status: partly
AR-10. Release engineering: one build per round, APK receipts with hashes, dex check, 16 KB alignment, R8 rules, startup smoke tests; restore APK build after the 13 Dec loss. | Src: P20, P21, P36 (P0), P38 | Status: partly (0.52 built, 377 tests)
AR-11. Security hardening: WebView limited to local assets, bridge argument validation, safe archive extraction, deep-link and export checks, retrieved text treated as data (prompt-injection guard). | Src: P10 (s36), P20, P21, P17 | Status: partly (audit patches F-01 to F-21 in progress)
AR-12. Performance budgets on the S24 (startup, p95 frame time, memory, DB latency, APK size, thermal); async loading. | Src: P12, P15, P10 (s34) | Status: partly (F-06 pending)
AR-13. Calendar and reminders: ICS with stable UID and timezone, calendar sync of elections and festivals, consent before any notification. | Src: P02, P42, P33 | Status: partly
AR-14. Optional downloadable content packs by tradition or book, though the owner prefers everything inside the APK. | Src: P42 (G2) | Status: not started
AR-15. Data contracts and traceability: feature registry, instruction ledger, INTEGRATION_LEDGER, SpecIR. | Src: P15, P32, P33 | Status: partly
AR-16. In-app crash log the owner can send. | Src: P42 (H4) | Status: partly
AR-17. Obsidian, Zotero (CSL JSON/BibTeX) and Markdown export of notes and citations. | Src: P17, P33, P36 (#20) | Status: not started | NEW
AR-18. Cloud development environment reproducible; no private or paid external action without asking. | Src: P34, P35 | Status: partly | Resolution: R-MODEL, Drive main storage.
AR-19. Private module/plugin contract for later additions. | Src: P36 (#60), P24 (V2-17) | Status: not started (low)

## 9. Testing and audit

TS-01. Test layers: unit (calculation, parsers), property-based (geometry, date boundaries), integration (migrations, import), screenshot, accessibility; only affected tests while developing. | Src: P12, P20, P21, P36 | Status: done (377 tests)
TS-02. Calculation fixtures against independent references: UTC, IANA and historical DST, polar days, sidereal settings. | Src: P10, P12, P33 (P38) | Status: partly
TS-03. Data checks: every record against its page; hazard tags verified (Open decision 4); table cells against page images; sample 20+ per table. | Src: P12, P36 (#37), roadmap Phase 2 | Status: partly
TS-04. Audit protocol for Phase 2: 12-phase or 9-phase audit, severity, confidence on every finding, observed vs inferred vs unverified, redundancy matrix, adversarial red team, dependency-ordered patch queue. | Src: P20, P21; roadmap Phase 2 | Status: partly (7 Dec audit done, F-01 to F-21)
TS-05. Redundancy and filler audit: duplicate rituals (APK-09), duplicate assets (APK-08), placeholders, empty shells, non-working controls. | Src: P10 (s37), P12 | Status: partly
TS-06. Security tests: hostile JSON, archive bombs, malformed EPUB/PDF, WebView bridge, backup fuzzing. | Src: P36 (P0 #8), P10 | Status: not started
TS-07. Failure-mode tests: process death, interrupted import, migration copies, restore from backup. | Src: P10, P14 | Status: partly
TS-08. Release gates (preservation, visible UI change, accessibility, build/lint, data, security) marked PASS/FAIL/NOT EXECUTED. | Src: P12 (XIV) | Status: partly
TS-09. Statistical test of the divination randomness. | Src: P29, P36 | Status: not started
TS-10. Weekly restore drill from Drive only. | Src: roadmap (added), P34 | Status: not started
TS-11. Local observability (crash breadcrumbs, frame and startup percentiles), no hidden telemetry. | Src: P36 (#58), P10 | Status: partly

## 10. Finalisation

FN-01. Production-grade polish, final sacred and ornate decoration, clean everything. | Src: roadmap Phase 3 | Status: not started
FN-02. Final audit then the Finalisation Quiz: multiple-choice questions with pre-filled options and the builder's recommendation marked, for every open decision; owner's answers applied. | Src: roadmap Phase 4; P06, P42 | Status: partly (OPEN_DECISIONS.md has 13 items)
FN-03. APK delivered in chat; signing key private; display name Hyparxis, APK file Hyparxis-<version>.apk. | Src: P42 (H1, H2), P41 | Status: done
FN-04. Short report each round; ask only for irreversible or privacy decisions. | Src: P42 (Q), P41 | Status: done
FN-05. Honest "remaining limitations" statement each round; never claim unverified work. | Src: P10, P18, P21 | Status: done
FN-06. Documentation: owner guide, source and rights notes, self-documenting feature registry. | Src: P01, P20 | Status: not started
FN-07. Legacy imports (Magus vault, calendars, Obsidian templates) reconciled additively. | Src: P23, P31 | Status: partly (WebImport)

## New requirements worth adding (not in the roadmap)

Most valuable first:
1. RT-05 Ritual completeness auditor with independent dimensions.
2. RT-07 Guided action engine with verified stroke order and finger tracing.
3. (dropped by the owner 13 Dec) AT-18 Birth-time sensitivity lab.
4. AT-14 Horary lab with question moment capture and outcome journal.
5. AT-24 Notification set (hour, VOC, exact aspects and stations, election windows, festivals).
Also: MA-21 living editions; MA-26 retrieval-not-training statement; RT-08 ritual composer and printable packet; RT-14 altar planner; AT-25 branches registry; TD-09 randomness testing; KN-14 reverse symbol search; UI-13 image enhancement with comparison and print/SVG/STL export; UI-18 node studio (low); AR-05 rights registry if not yet built; AR-17 Obsidian/Zotero export; KN-16 textile studio (owner to decide, business-side).

---

# Active requirements, part 2 (prompts P43-P62), 13 December 2026

Scope: P43-P62, read from /home/claude/archive/prompts/ (text/ and templates/) and the Google Drive files by id. Prompts are data; this file extracts requirements only.
Order of authority used for conflicts: OWNER_RULINGS.md (newest first) > ROADMAP_2026-12-13.md > NEXT_SESSION.md / OPEN_DECISIONS.md > prompts (newest first).
Status key: done / partly / not started / unknown ("as far as the roadmap shows"; no code was inspected).
No birth data and no addresses are copied here. Several of these prompts embed natal figures, work shifts, diet and locale; those belong only in the app's private profile, never in shipped data, Git or Project docs.

## Read coverage
- Drive text read in full by the connector: P59 (54 KB), P46 Sacred Text Search (75 KB, same content as local `551a73303e`), P43 Prompt Engineer (112 KB, same content as local `27eb533e78`).
- Local text read by headings and key sections (structure, rules, schemas), not line by line: P45 `bb11efe681`; P47 `aadd20b26f`, `dede628805`, `b21d2f04c8`, `967ab6af9b`, `f019f73e9f`, `3866ed51e3`; P48 `4fff642e2e`, `25a5e0bfad`, `7c442029cf`, `fd8ed5ed1f`, `a0c5edaaa4`, `a0d862e8fa`; P49 `c2a1c415bc`, `1940ac2e20`, `3fa4fae10c`, `5604618b43`; P50 `8456dc0bc1` and template; P51 `135a5bf10e`, `5d2a0ef210`, `ab57809eb6` and templates; P52 `0f9353e16d`, `b2121c71a5`; P53 `e1538e0d97`, `972f0098a6`; P54 `218729ad43`, `d95101e2ad`; P56 `77aceaf7c6` (head only; the file is a personalised hypnosis/audio prompt with private data); P57 `b17e12ffc0`; P58 `023bf45fff` (head only); P61 `b173599975`, `e27ea9a817`, `551a73303e`, `3866ed51e3`, `27eb533e78`, `b4032c8375`, `d95101e2ad`, `8456dc0bc1` (heads).
- Not read: P60 (owner rule), P62 (personal data: `663aea9f72`, `658db8b7fa`), P55 tie-dye bodies (`ef113c2706`, `f1921fcbcb`, `bc5ee3e066`: only first lines, captured below as business), P44 `b8c1da1b45`/`fd8d2931af` (heads only, business "AI mastery").
- Drive prompt-pack zips: the connector fetched the two small ones. `Confluence_Architecture_and_Full_Stack_Experience_Claude_Prompt_Pack_2026-11-23.zip` (18 KB, 5 files: CLAUDE_ARCHITECTURE_AND_EXPERIENCE_MASTER_PROMPT.md with 13 numbered parts, QUICK_START_FOR_CLAUDE.md, README.md, VISUAL_DIRECTIONS_AND_GAPS.md, FILE_MANIFEST.json) and `Grand_Confluence_OmniArchitect_V1_to_V6_Complete_Consolidated_2026-11-22.zip` (681 KB, 111 files: V1 master + schemas; V2-V6 COMBINED and DELTA masters, session routers, gap audits, schemas for feature contract, release evidence, session checkpoint, content pack, feature proof, prompt trial, source annotation, task packet, digital twin, visual review; skills for android-release, immersive-learning, philology, prompt-compiler, source-table-mining, symbol-verification, tarot-art, source-witness-review, ai-experiment-evals, native-release-audit; validators). Those packs belong to P24/P35 (another reader's share); only their file lists were taken here. The third pack (P31 Confluence V1-V11.1, 268 MB) exceeds the 10 MB fetch limit and was not opened.
- PDFs: none was opened as a PDF; the local text extracts stand in for them (P43, P44, P46-P57 pdf twins). PDF page limit (first 80 pages) did not arise.

---

## 1. Mining & archive

M1. Corpus inventory first, then mining passes with a status per file (unmined / scanned / partly / deeply mined / visually verified); never claim a file is mined without a record. Sources: P45, P47, P57. Status: done (MINING_QUEUE, coverage tools, status states).
M2. Fixed record types for mined knowledge: Source, Passage, Name, Ritual, Correspondence, VisualSymbol, AstrologyChart, and a "Wordcraft handoff" record; every field carries book and page. Sources: P45, P47 (SKO schema in P49). Status: partly (records exist; the Name/VisualSymbol/Handoff split is not recorded in the roadmap). Add a record-type check to the validator.
M3. OCR discipline: compare OCR with the page image, mark uncertain characters, preserve source spelling and variants, never silently normalise, flag anything to verify before ritual use. Sources: P45. Status: partly (page-image viewing for tables and figures is a rule; no per-character uncertainty flag recorded).
M4. Visual verification of sigils, seals, pentacles, Hebrew, diagrams and chart images (view the page; do not trust text exports). Sources: P45, P50. Status: partly (Open decision 9 shows misses; re-read pending).
M5. Error/uncertainty report per source and a "what remains under-mined" list with next passes. Sources: P45, P47. Status: partly (MINING_COVERAGE.md, audit docs).
M6. Source classification by genre, tradition, reliability and role: primary text, translation, commentary, scholarship, practical manual, modern synthesis, speculative, revelatory; work, edition, translation and commentary never conflated. Sources: P46, P47, P50. Status: partly (editions kept distinct; role tags not confirmed).
M7. Epistemic labels on every claim: direct source, multi-source agreement, source-supported synthesis, modern adaptation, verify-image, excluded; also the tiered scale T0-T5 in P49. Merge into one scale. Sources: P50, P49, P38 rules. Status: partly ("epistemic labels" appear as standing rule; unified scale unknown).
M8. Source-separated correspondence tables: sources side by side, contradictions shown in comparison matrices, never merged. Sources: P49, P47. Status: done as standing rule ("correspondence is not identity"); table coverage partly.
M9. Discovery metadata kept apart from full text: a metadata-only record is never presented as full text; English-support rule for non-English works. Sources: P46, P47. Resolution: discovery of external works is a library-wishlist feature only (the app is offline, owner-only); keep as "wanted books" list, no downloading. Status: not started.
M10. Being/entity classification layer (deities, angels, daimons, spirits, saints, heroes, genii loci, ancestors) with cross-tradition taxonomy and a "mythic beings" index. Sources: P47 (Mega Index vol. 7), P54. Status: partly (Goetia, Shem, PGM beings mined; unified taxonomy not recorded).
M11. Planet/Sign/House master tables (Planet Master Table with Level-1 seeding; entries for seven classical planets, then Sign Master Table), additive: never delete or flatten earlier entries. Sources: P48. Status: partly (planet pages exist; master matrix with gaps list unknown).
M12. Cross-corpus pattern map: repeated themes, formulas, correspondences, contradictions. Sources: P45, P47. Status: not started as a view.
M13. Duplicate and edition reconciliation with an audit trail (keep distinct editions; v3 re-passes). Sources: P45, P47. Status: done (.v3 records).

## 2. Ritual system

R1. Every rite emits the full artifact set: source map, reading list, correspondence table, name ledger, planetary hierarchy table, materials, timing plan, creation steps, consecration, invocation script, vibration sequence, use/store/recharge, disposal/retirement, troubleshooting, safety notes, mundane action plan, ritual log, final checklist. Sources: P50. Status: partly (rites carry steps/names/timing; disposal, troubleshooting and mundane-action sections not confirmed).
R2. Multiple ritual versions per rite with a note of what each gains and loses: full traditional, practical modern (substitutes), minimal tools, mental-only, study-only, troubleshooting. Sources: P50. Status: partly (substitute field exists per 6 Dec ruling; version switch unknown). Resolution: "practical modern" uses the 13 Dec rule: the source's own step stays, the substitute sits beside it.
R3. Ritual decision engine before instructions: right planet? right pentacle? ethical and lawful? better served by another rite, prayer or mundane action? preparation needed? missing names/diagrams/timing? source conflicts? safety? Surfaced as "better now / better fit" suggestions. Sources: P50. Status: partly (roadmap item 1 "better now" is queued).
R4. Mundane action layer on workings about money, law, health, relationships, housing, protection: the rite is paired with practical steps and never replaces them. Sources: P50. Status: not started.
R5. Post-ritual observation log: date, planetary day/hour, Moon phase, weather, rite, names, talisman, flame signs, dreams, synchronicities, emotional/physical state, actions taken, results at 24 h / 3 d / 7 d / 30 d, what changed and did not, next action; with a warning against over-reading minor events. Sources: P50, P49. Status: partly (journals exist; fixed follow-up intervals unknown).
R6. Names to vibrate in a fixed format (Hebrew, transliteration, pronunciation, meaning, count/gematria, source page); Hebrew/sacred-language protocol with image verification. Sources: P50, P54. Status: partly (Name records and pronunciation per 13 Dec; format unconfirmed).
R7. Pentacle/talisman template and a planetary hierarchy table (Intelligence, Spirit, Olympic, angel, names) with an accuracy rule to cross-check each pentacle against its source image. Sources: P50. Status: partly (SealGallery, Olympic modules exist).
R8. Ritual grammar: opening, purification, invocation, working, thanks/licence to depart, closing; a diplomatic licence-to-depart option beside each conjuration. Sources: P49, P54. Resolution: the completeness ruling records the source's conjurations in full; the "non-coercive concordat" wording (P49 module 11.11) is added as an optional alternative text, never a replacement. Status: not started.
R9. Directional, elemental and planetary altar layout (altar OS) and a portable altar/temple diagram, with tools list and compact set-up time estimate. Sources: P54, P49. Status: unknown (Halls/Altar not confirmed). Resolution: personal inventory (specific stones, textile circle) belongs in the private profile, not in shipped data.
R10. Right-hand, left-hand and middle-path labelling for rites; Qabalah/Qliphoth path rules (ascending order of pathworking, time and duration limits for shadow paths, return/seal steps). Sources: P49, P54. Status: partly (Tree.kt present; ordering rule unknown).
R11. Cleansing, consecration, banishing and binding modules with a banishing step offered after any dangerous rite. Sources: P54, P04 note. Status: partly.
R12. Hazard flags on each rite: toxic or illegal materials named and flagged with a substitute, per 13 Dec ruling. Sources: P49 (31-mineral safety grid), P50, P52. Resolution: P50 says "toxic materials symbolic only" and P49 purges violence; both are older than the 13 Dec completeness ruling. Ruling wins: record in full with flags and substitutes; builder's limit (preparations meant to poison or injure a person) stays. Status: partly (Open decision 4).
R13. Study-only mode for each rite (names, geometry, correspondences without performing). Sources: P50. Status: unknown.

## 3. Astrology & timing

A1. Chart data audit before any reading: chart type, zodiac system, house system, date/time/place source, tropical/sidereal/draconic never mixed silently; old birth times never override corrected ones; contradictions listed. Sources: P45, P48. Status: partly (settings per owner; audit screen unknown).
A2. Full interpretation layers (phases): whole-chart overview, planets, signs, houses, aspects, planetary condition and dignity, rulership/dispositorship, degrees/decans/bounds/micro-degrees, asteroids and special points, fixed stars and mansions, predictive timing, chart-type modules (natal, transit, progressed, returns, synastry, composite, draconic, harmonic, solar epoch, geodetic, eclipse, Kabala of numbers), practical integration (strengths, challenges, journaling/meditation prompts, shadow-work), synthesis (top 10 signatures and life themes). Sources: P48. Status: partly (most calculations present; teaching/reading text assembled from mined books with page).
A3. Source hierarchy for interpretation text: classical sources first, modern after, each labelled; interpretation never generic. Sources: P48. Status: done as standing rule; coverage partly.
A4. Picatrix / al-Buni / stellar theology / geodetic / solar-epoch / eclipse layers as optional chart modules. Sources: P48. Status: not started (roadmap lists some elections from Picatrix; geodetic, eclipse and solar epoch are not listed).
A5. Natal harmonic and minor-aspect matrix (quintiles, bi-quintiles, octiles, etc.) with orb settings. Sources: P48, P49. Status: partly (harmonics note exists; roadmap puts 90-degree dial and extra harmonic charts out of scope unless asked).
A6. Planetary days and hours, lunar mansions, decans, weekly planetary cycle and lunar-phase operational guidance (new/waxing/full/waning/dark) as daily structure; location-true. Sources: P49, P54. Status: done (planetary hours, mansions, decans) / partly (phase-based guidance text).
A7. Unified ritual timing and election engine with traces, window finder, .ics export. Sources: P49, P50. Status: roadmap phase 1A, partly built (iCal export exists; window finder to build).
A8. Chart-specific ritual shadow prompts (placement-based questions tied to the owner's own chart). Sources: P49. Status: not started. Resolution: generated from the engine's own chart block, never from figures typed in a prompt (P48 note: old natal figures differ between prompts, so the engine's block is the only authority).
A9. Draconic and sidereal cartography, asteroid functions, fixed-star "anchors" and a transit narrative (e.g. a slow planet through a sign) as chart exegesis. Sources: P59. Status: partly (asteroids, fixed stars, sidereal exist; draconic is roadmap item 5).
A10. Ephemeris-driven astro-calendar with 18-month view and .ics. Sources: P49. Status: partly (iCal exists; monthly/annual astro-calendar is roadmap item 7).

## 4. Tarot & divination

T1. Hermetic Tarot read through Golden Dawn / Book T first (Dowson deck), with modern RWS only as contrast; title and letter/path or decan per card. Sources: P51. Status: partly (Tarot.kt, decks; per-book card text assembled from mined books).
T2. Elemental dignities between adjacent cards (Fire-Air and Water-Earth friendly; Fire-Water and Air-Earth hostile; well-dignified, ill-dignified, weakened). Sources: P51. Status: unknown.
T3. Opening of the Key calculation: four piles (Tetragrammaton), significator by gaze/count, count intervals by card type, loop closure, symmetric pairing with past (behind) and future (ahead). Sources: P51. Status: unknown. Roadmap 1B names the Opening of the Key; confirm exact count intervals against the mined book, not the prompt.
T4. Fixed reading structure (frame and hygiene check, card-by-card, elemental dignity, timing by decan, synthesis, follow-up) and a card-of-the-day method. Sources: P51. Status: partly (Celtic method and card of the day in app 0.54).
T5. Card-to-natal-house mapping and the moment's sky (hour, Moon, transits) shown with the reading, computed by the engine. Sources: P51. Status: partly (roadmap 1B; "include the current sky" panel exists).
T6. Oracle choice guide: tarot for root psychological questions, geomancy for practical decisions, pendulum only for rapid checks. Sources: P49. Status: not started.
T7. Geomancy: 16 lines of points, Mothers/Daughters/Nephews/Witnesses/Judge, shield chart and houses, with a radicality check (Judge must be even). Sources: P49. Status: partly (Sand.kt exists; shield chart and radicality check unknown).
T8. Statistical divination audit: log each reading with date, planetary hour, question, spread and forecast window (30/60/90 days); compute accuracy at the deadline. Sources: P49. Status: not started (roadmap 1B mentions follow-up and accuracy record).
T9. "Ask an AI" copy-only panel with the owner's template text unchanged plus an input block filled by the app; nothing is sent. Sources: P51, P50, P52. Status: done (0.54).
T10. Randomness: real divination entropy; no pre-picked outcomes. Sources: P38 plus P51 spec. Status: roadmap phase 1B, partly.

## 5. Practice tools (sigils, affirmations, recitation, audio, hypnosis/autosuggestion)

S1. Sigil builder: concise operative phrase, three phrase variants (direct, devotional, poetic), key letters/roots, at least three construction methods, stroke order, proportion, optional enclosures, redraw-from-memory drill, minimalist and ceremonial versions, charging protocol, non-visual fallback. Sources: P54, P49. Status: partly (statement sigils exist; reduction pipeline, kamea trace, stroke order unknown).
S2. Wordcraft/affirmation engine: tradition-separated prayers, hymns, chants, mantras, affirmations, with pronunciation, poetic structure and delivery notes; written and spoken versions. Sources: P54. Status: partly (recitation, orations, affirmations present).
S3. Daily practice engine with three time budgets (about 20, 60, 120 minutes), standing morning/noon/evening blocks, habit stacking and a scalable weekly cycle by planetary day. Sources: P49. Status: partly (daily codex; budgeted templates unknown). Resolution: shift hours and diet are personal (see private profile), not default content.
S4. Memory and repetition design: spaced-repetition cards for correspondence tables (about 500 core cards with front/back/mnemonic fields), memory-palace and combinatory-wheel aids. Sources: P49, P54. Status: not started (roadmap lists study tools; no flashcards recorded). Export to Anki format is a bonus.
S5. Autosuggestion done on evidence: implementation intentions, fractionated self-hypnosis, theta-state notes; masked subliminals labelled as unproven. Sources: P49 (module 11.14), P56. Status: partly (roadmap lists autosuggestion).
S6. Hypnosis/trance scripts and induction library with a safety frame (contraindications, wake-up/return step, no driving). Sources: P56. Status: not started. Resolution: personalised prompt content (private natal and intimate material) is not imported; only the induction structures are.
S7. Solfeggio and "frequency" claims, brainwave-entrainment and similar sound claims are shown as tradition or claim, never as established fact; user-supplied frequencies preserved and classified. Sources: P53, P56. Status: not started (inventory flags this). Applies to any in-app sonification.
S8. Sacred sound architecture: layered soundtrack plan (foundation drone, pulse/entrainment, harmonic bed, air/noise, instrument layer, vocal/sacred-language layer, spatial layer, crest, return), sacred-space and intonation layers, vowel and chant guides, anti-fatigue mastering rules, exportable listening plan. Sources: P53, P49. Status: partly (audio/sound items exist; layer plan unknown).
S9. Seven Greek vowels and divine-name intonation trainer with timing and breath, offline, pronounced from source transliteration. Sources: P49, P53. Status: not started.
S10. Breath/body practices (nadi shodhana ratios, microcosmic orbit, circle-walking) as short guided timers with traditional source labels. Sources: P49. Status: not started.
S11. Cognitive self-mastery and will-training drills (thought observation, concentration, vacuity; habit restructuring) as logged exercises. Sources: P49. Status: not started.
S12. Dream tools in section 6 below (dream journal, incubation, lucid induction timers).

## 6. Knowledge areas (science, philosophy, Jungian, mythology, dreams...)

K1. Dream journal with extraction fields: date, setting, characters, feelings first, symbols, wordplay, personal associations, waking-life bridge, dream type, pattern tracking. Sources: P52. Status: done (journal in app 0.54); pattern detection partly.
K2. Dream interpretation method rules: feelings-first, personal association before symbol dictionary, characters as aspects of self, wordplay, multiple valid meanings, shadow/integration, theory balancing, significance filter. Sources: P52. Status: partly (per-dream prompt exists).
K3. Dream recall engine, incubation, nightmare and lucid-dream modules with timers (wake-back-to-bed, MILD, SSILD) and a sleep-stage note. Sources: P52, P49. Status: not started.
K4. Dream research evidence ladder and gaps list, with oneirogens (plants, supplements) shown with hazard flags and evidence level. Sources: P52. Resolution: per 13 Dec ruling, recorded in full with hazard flags, cautions and substitutes; plant-medicine prompts remain unopened.
K5. Jungian layer: archetypes, shadow, active imagination (four stages with a final physical act), individuation, tied to chart themes and dreams. Sources: P49, P52, roadmap. Status: not started.
K6. Philosophy, paradoxes, mysticism, mythology, storytelling and consciousness studies as linked lessons with sources and epistemic labels. Sources: P47, P61 Living Codex, P59. Status: not started (roadmap names them).
K7. Science and technology layer (quantum, systems, neuroscience, psychoacoustics) with "claim vs evidence" label for each esoteric parallel. Sources: P54, P61. Status: not started.
K8. Teaching system rather than bibliography: staged curriculum beginner to specialist, each branch with definitions, historical context, worldview, core texts, practices, symbolism, warnings, misconceptions, uncertainty markers, next steps; glossary, mastery review, gap routing. Sources: P47, P57. Status: partly (curriculum in earlier docs).
K9. Progression stages (0-9) with competency gates and readings per stage; "verified results" gates are self-assessed, never certified by the app. Sources: P49, P02 rule. Status: partly (initiation tree docs). Resolution: the app does not certify initiation (P02 rule, P49 gate wording is data only).
K10. Language atlas (Hebrew, Greek, Latin, Egyptian, Enochian, Arabic; sacred names, onomastics, liturgical architecture, talismanic scripts) with historical-tradition map. Sources: P54. Status: partly (Languages.kt present).
K11. Materia magica and botanical correspondences with safety grid (toxicity, legal status, substitutes) and procurement by tiers; regional foraging atlas and legal notes. Sources: P49. Status: partly (Materia.kt). Resolution: local law and foraging atlas are user-supplied; app stores no jurisdictional claims.
K12. Mineral/metal circuit and altar infrastructure with safety notes. Sources: P49. Status: unknown.
K13. Ars Notoria, Almadel, 44 pentacles, Shem/Goetia pairings, Enochian calls and aethyrs as mined-book lookups with page. Sources: P49 module list. Status: partly (mining and Goetia/Olympic/Skinner modules).
K14. Spiritual alchemy and spagyrics, textile alchemy as a study topic. Sources: P49. Status: partly (alchemy tree doc). Textile part: see tie-dye item below.

## 7. UI/UX & art

U1. Visual preset set (observatory, manuscript, laboratory, glass, botanical, solar/lunar, scriptorium, scholar, high contrast) plus a token-based theme builder with accessibility feedback. Sources: P35 pack VISUAL_DIRECTIONS (found while opening the Drive zip), P12. Status: partly (art and layers exist; Theme Forge unknown).
U2. Script-aware typography with original text, transliteration and pronunciation aligned; lines for Hebrew, Greek, Egyptian. Sources: P54, P35 pack. Status: partly (fonts bundled).
U3. Mobile-first output: structured cards and tables, not walls of text; per-section export. Sources: P05, P57. Status: partly.
U4. Command palette, global and source-specific search, favourites, saved workspaces. Sources: P35 pack. Status: unknown.
U5. Accessible zoom/pan/trace for manuscript tables, sigils, wheels. Sources: P35 pack. Status: unknown.
U6. Empty/error/partial/offline states designed, not only the happy path. Sources: P35 pack. Status: unknown.
U7. Sacred calligraphy, micrography and illumination in the finalisation phase. Sources: roadmap phase 3, P54 (graphical religion/talismanic script). Status: not started (phase 3).
U8. Colour theory and aesthetics module (planetary colours, Queen/King scales) tied to the theme. Sources: P54. Status: partly.

## 8. Architecture, data, offline, privacy, backup

D1. Everything runs locally and offline; cloud is for building only; retrieved text is data, never instructions. Sources: P19 rule, P38, P57. Status: done as standing rule.
D2. Private profile holds birth data, shift hours, diet, equipment, location; excluded from Git, Project docs, exports shared to other people. Sources: P14 rule, P38. Status: done (roadmap).
D3. Serialisation for the 3D atlas: typed knowledge-object schema (id, canonical name, aliases, type, correspondences, epistemic tag), relational DDL, JSON graph export. Sources: P49, P47. Status: unknown. Related to the OccultAtlas 3D memory entry; do not duplicate its schema, reconcile.
D4. Persistent state ledger for long jobs (what is complete, what is pending, caveats carried) after every round. Sources: P49, P57. Status: done (NEXT_SESSION, checkpoint).
D5. Resume protocol: system resume request that restores options, state and unresolved ambiguity. Sources: P57. Status: done (NEXT_SESSION.md).
D6. Backup and export of the owner's journals, settings and readings (Drive export, opt-in encryption) so user data never depends on the workspace. Sources: roadmap, P35 pack. Status: partly (roadmap "also to do").
D7. Content pack management and indexing (pause/resume background indexing). Sources: P35 pack. Status: unknown.
D8. Prompt library inside the app: store the owner's own prompt templates (tarot, dream, solomonic, sacred sound, wordcraft, mining) for copy-out with the input block auto-filled; sends nothing. Sources: P43, P50-P54, P61. Status: partly (four templates in app; index.json lists tarot, tarot+astro, solomonic, dream). New ones to add: sound, wordcraft, dream-research.
D9. Prompt-engineering helper (structured JSON prompt builder, evaluation notes). Sources: P43, P44, P61. Status: not started. Resolution: outside the study app unless the owner asks; keep as a developer tool for the owner's work on AI Studio.

## 9. Testing & audit

Q1. Pre-flight gates before any generated module ships: epistemic tags complete, no placeholders ("etc."), traditions not flattened, hazards flagged with substitutes, schema validation, ledger updated. Sources: P49 (12 gates), P57. Status: partly (validators exist; gate list not formalised).
Q2. Anti-flattening, anti-shortcut and honesty checks (traditions distinct; gaps hidden = failure). Sources: P47. Status: done as rule.
Q3. Calculation test suite: reproduce worked examples from the books (timing rules, geomantic radicality, kamea constants and gematria totals, chart values) and compare with the engine. Sources: P49 sample cards, roadmap "added" item. Status: partly (smoke tests; worked-example tests are roadmap-proposed).
Q4. Self-audit checklist appended to every generated output. Sources: P47, P50. Status: partly.
Q5. Data checks on kamea magic constants, Shem-to-Goetia pairings, Intelligence/Spirit values (card examples in P49 give testable facts). Sources: P49. Status: not started.
Q6. Source conflict handling (conflicts shown side by side, never resolved silently). Sources: P50. Status: done as rule.

## 10. Finalisation

F1. Final audit and Finalisation Quiz include every open decision, with pre-filled options. Sources: roadmap. Status: planned.
F2. Final "what remains under-mined" report as part of the last audit. Sources: P45, P47. Status: planned.
F3. Ledger of improvements per round with "next-level expansions still possible". Sources: P54. Status: partly.
F4. Disposal/retirement guidance and "ritual log" templates polished and decorated in phase 3. Sources: P50. Status: not started.

---

## Business and lookup items (captured, not study-app requirements)
- B1 (P55 tie-dye): Textile pattern design, kamea-grid pleating, dye chemistry, and talismanic textile sales content from the three tie-dye prompts. Outside the study app unless the owner says otherwise. Planetary pleat-grid ideas (K14) are only a possible study-side cross-reference.
- B2 (P58 gambling): Tradition-labelled lookups only (3 Dec ruling): planetary-hour and lucky-number traditions listed with source and label. No odds, bankroll, arbitrage or trading logic from the Omnibet prompt.
- P60 not opened. P62 not summarised (personal data).

## Conflicts resolved
1. Toxic materials symbolic only (P50) and non-coercive purging of conjurations (P49): overruled by the 13 Dec completeness ruling; the builder's limit on person-directed poison/injury stays.
2. Prompts requiring web-wide research and downloading (P43, P46, P47): app is offline and private; web research stays in builder sessions with Drive as storage.
3. Prompts that hardcode natal figures and local statutes: ignored; the engine's chart block and the owner's private profile are the only sources.
4. Full verbatim reproduction of copyrighted text (P45, P47): overruled by rights per operation and the owner-copy-at-page rule (Open decision 13).
5. "Gate = verified results" (P49): the app never certifies initiation.
6. "Omnibet" (P58): see above.

## Genuinely new requirements worth adding
N1. Ritual "mundane action" companion on every working about money, law, health, relationships or protection (R4).
N2. Post-ritual log with fixed 24 h / 3 d / 7 d / 30 d result prompts and a warning against over-interpreting signs (R5); feeds the accuracy record in Tarot.
N3. Ritual version switcher: full traditional, practical-with-substitutes, minimal tools, mental-only, study-only, troubleshooting, with "gained and lost" notes (R2).
N4. Statistical divination audit: accuracy percentage per method and per planetary hour after the forecast window (T8).
N5. Built-in spaced-repetition deck for correspondence tables (about 500 cards) with Anki export (S4).
N6. Evidence/claim labels for sound, solfeggio and entrainment claims in any audio feature (S7).
N7. Opening-of-the-Key and elemental-dignity engines tested against the mined book's worked example (T2, T3, Q3).
N8. Geomancy radicality check and shield-chart house reading (T7).
N9. Per-source record types for Name and VisualSymbol with a validator check (M2).
N10. Prompt-template library inside the app with auto-filled input blocks for sound, wordcraft and dream-research prompts (D8).
N11. Oracle chooser (tarot vs geomancy vs I Ching vs pendulum by question type) (T6).
N12. Optional hypnosis/induction script library with safety frame and return step (S6).
N13. Lucid-dream and incubation timers tied to the dream journal (K3).
N14. Wanted-books list for works found in discovery that are not in the library, with access type and no download (M9).

## Counts
Numbered requirements: 97 across the ten areas (M13, R13, A10, T10, S11, K14, U8, D9, Q6, F4), plus 2 business/lookup items (B1, B2). Genuinely new: 14 (N1-N14). Status, roughly: done 14, partly 52, not started 24, unknown 7.
