# State of the app, 16 December 2026

What the Hyparxis app (package net.magnum.suite, version 0.79.0-beta per suite/build.gradle.kts) already does, set against what the owner asked for.

Purpose: stop proposing features that already exist.

## How to read this

- Evidence level is S: source read. Nothing was built, run or installed for this document. Nothing was seen on the phone.
- "Built" means a file in the repo does it and is reachable from a screen, widget or manifest entry. Comments, plans and the old BUILD_PLAN status words were not accepted as proof.
- The plan file BUILD_PLAN_2026-12-14.md is out of date: it says version 0.73. Several items it lists as "not built" are now built (marked below).
- Source of requests: QUIZ_ANSWERS and QUIZ2_ANSWERS (ticked lines and notes), OWNER_RULINGS (last three sections), BUILD_PLAN open items.
- Items about how work is done (models, usage, Drive checkpoints, GitHub, signing key, lessons) are process, not app features. They are left out of Part 4 except where the app itself would change.
- How the code is arranged: the Suite app compiles the sources of the astra, arcana and magus modules through lib-astra, lib-arcana and lib-magus (their build.gradle.kts point at the same source folders). So a file under astra/ is part of the Suite.
- The five areas in the bottom bar are Today, Cosmos (astra), Grimoire (arcana), Workshop, Archive (S/SuiteActivity.kt).

Path keys used below:

- S = suite/src/main/kotlin/net/magnum/suite/
- U = ui/src/main/kotlin/net/magnum/ui/
- C = core/src/main/kotlin/net/magnum/core/
- A = astra/src/main/kotlin/net/magnum/astra/
- R = arcana/src/main/kotlin/net/magnum/arcana/
- M = magus/src/main/java/net/magus/app/

---

## Part 1. What is built

### Today (area: Today)

- Hour, Moon and day shown as one live dial; tap a planet for its detail. Today, top. S/TodayScreen.kt, U/Observatory.kt (ObservatoryHero).
- Three "now" cells: hour ruler and time left; Moon phase, sign, percent lit; day ruler with sunrise and sunset. S/TodayScreen.kt.
- Chapter strip (Now, Practice, Moon, Day, Hours, Transits, Hymn) that scrolls the page. S/TodayScreen.kt (TodayChapters).
- "Continue" cards: programme day, today's practice, study cards due, practice journal streak and follow-ups due, coming up (7 days), best rites now. S/TodayScreen.kt.
- Moon folio with decan dial, mansion uses; "For this day" folio with intent, Moon practice, mantra, Shem angel of the day. S/TodayScreen.kt.
- Retrograde and station list; year and season (profection year and Firdaria period); best hours this week with Add to calendar; your transits; hymn of the day. S/TodayScreen.kt.
- Header buttons: AR studio, command palette. S/TodayScreen.kt.
- Error state with a Try again button. S/TodayScreen.kt.
- Quick Settings tile "Hour of X until time"; tap opens Today. S/HourTileService.kt, suite/src/main/AndroidManifest.xml.

### Astrology (area: Cosmos, plus Workshop "Astrological tools")

- Cosmos tabs: Today, Hours, Moon, Elect, Rituals, Ledger. A/MainActivity.kt.
- Planetary hours (Chaldean, unequal, from true sunrise and sunset), angel of the hour (Ars Paulina). A/MainActivity.kt, C/AstroEngine.kt, C/Codex.kt.
- Election finder per planet over 14 days: scores each hour by day, sect, Moon phase, void, Sun's rays, Via Combusta, dignity, retrograde and your free time; "Why?" shows rule and page. A/MainActivity.kt (ElectionScreen), C/Elections.kt.
- Per-rite timing: score now, reasons, best hours in the next 7 days, better-suited rites. On each rite page. U/Ui.kt, C/RitualTiming.kt.
- Talisman election: conditions now and next windows for 30 days. U/TalismanScreen.kt, C/Talisman.kt.
- Planetary condition and petition check (dignity, sect, beams, Moon tests). U/ConditionScreen.kt, C/Condition.kt.
- Natal reading placement by placement from mined books (Riske first), lots, weighted balance, rulers, minor aspects. A/ChartRead.kt.
- Extended chart: asteroids, fixed stars, lots, other printed tables, full natal reading. A/ExtendedChart.kt.
- Every extended placement (sect, lots, profection, bound, decan, triplicity lords) with expandable explanation, each book's reading with page, and opposing books side by side. A/PlacementLoreTab.kt, C/PlacementLore.kt. (How much of it is filled is in Part 5.)
- Transits to your chart for any day: ranked, composed reading, practice line, up to three book passages. A/TransitsScreen.kt.
- Daily notification of transits that go exact in the next 24 hours. U/TransitAlerts.kt.
- Forecast: progressed Moon and lunations, primary directions to the angles, solar arc directions. A/ForecastScreen.kt, C/Forecast.kt, C/PrimaryDirections.kt, C/SolarArc.kt.
- Annual profections, zodiacal releasing with loosing of the bond, Egyptian bounds, sect, Lots of Fortune and Spirit. C/Hellenistic.kt, C/Lots.kt; releasing tab in U/AstroToolsScreen.kt.
- Firdaria and decennials cards. A/FirdariaCard.kt, A/DecennialsCard.kt, C/Firdaria.kt, C/Decennials.kt.
- Astrology toolkit tabs: Returns (solar and lunar, tropical and sidereal), Horary (with considerations), Synastry (composite and Davison), Places (relocation), Parans, Transits (exact), Releasing, Images. U/AstroToolsScreen.kt, C/AstroToolkit.kt.
- Six house systems side by side, with planets whose house changes marked. A/HouseSystems.kt.
- Natal chart wheel (whole signs). A/MainActivity.kt (ChartScreen).
- Year ahead: phases, ingresses, stations, eclipses, with .ics export. C/Year.kt, A/MainActivity.kt.
- Lunar mansions (28). A/Mansions.kt, C/MansionTimes.kt, C/MansionElection.kt.
- Behenian fifteen stars with wheel. U/BehenianScreen.kt, C/Behenian.kt.
- Antiscia contacts. C/Dignities.kt.
- Lilith variants. C/Lilith.kt.
- Astrology lexicon (Devore, 736 headwords). A/Lexicon.kt.
- Daniel's almanac (lunar day, year, sky omens); Hekate's lunar month; Egyptian day-quality calendar. U/Daniel.kt, U/HekateMonthScreen.kt, C/EgyptianDay.kt.
- Dee's Heptarchia day pages (King, Prince, ministers). U/Heptarchia.kt.
- Olympic planetary time. C/OlympicTime.kt, R/Olympic.kt.
- "Talismans for your chart" and genius name. U/GeniusScreen.kt.
- Astrolabe, armillary sphere, 3D orrery. U/Astrolabe.kt, U/Armillary.kt, U/Space3D.kt.
- Daily export as .ics, PDF and JSON; ledger export as Markdown. A/MainActivity.kt (ExportSection), C/Daily.kt, C/CalendarExport.kt.

### Ritual and practice (areas: Grimoire, Workshop, Cosmos)

- Rite pages with a "Read before you begin" safety box and safer substitutes when a record has them. U/Ui.kt.
- Ritual player: one step at a time, tap anywhere to count repetitions, per-step timer, screen kept on, back and next, logs the session with the sky, offers aftercare. U/RitualPlayer.kt.
- "How to" under a step: pentagram or hexagram diagram with numbers, poses, pronunciations, a step-through vision. U/RitualPlayer.kt, C/StepGuide.kt.
- Visions (light figures, step through): Qabalistic Cross, Middle Pillar, Lesser Banishing Ritual. U/Visions.kt.
- Practice journal: sky stamp, streak, 5-week calendar, mood and energy before and after, follow-ups at 1 day, 3 days, a week and a month, patterns. U/PracticeLogScreen.kt, C/PracticeLog.kt.
- Dream journal (record first, interpret later; saved to the ledger; lock gate). U/PromptShare.kt (DreamJournal), reached by the Grimoire "Dream journal" tile in R/MainActivity.kt.
- Aftercare and rest timers (warning signs, rest periods) offered after a logged rite. C/Aftercare.kt, U/AftercareScreen.kt.
- Liber Resh: four sun stations with times, words, god-forms, optional reminders. C/LiberResh.kt, U/LiberReshScreen.kt (ReshAlerts).
- Long operations: templates (6) for novenas, Abramelin, Cyprian and others, day tracker, back-planner from a rite date. C/LongOperation.kt, U/Workbench.kt.
- Intent studio: statements, wording check, sigil, daily count, "Speak the rest". U/IntentStudio.kt.
- Words of power (voces magicae by rite); Solomon's spirits by complaint. U/Workbench.kt.
- Self-initiation grade tracker, Bardon steps trainer, Abramelin regimen, daily brief. M/GradeActivity.kt, M/StepsActivity.kt, M/Regimen.kt, M/Brief.kt; opened from Workshop "Original practice pages" (S/Workshop.kt).
- Habits (13 practices, streaks, analytics), counter, memory palace, find an hour, timeline, seven planets. U/PracticeTools.kt via S/Workshop.kt.
- Septem Regna, Formularium (spellbook, scored for this hour), Praesidium (protection), Portae Angelicae (quarters aligned to the room). U/SeptemRegna.kt, U/Spellbook.kt, U/Praesidium.kt, U/PortaeAngelicae.kt.
- Scrying: black mirror, crystal globe, tattva door with timed after-image, session log. U/Scrying.kt, C/Tattva.kt.
- Recitation with counters. U/RecitationScreen.kt.
- Audio studio: practice timer with bells, drone, rain, surf, wind, record your own voice. U/AudioStudio.kt, U/Tone.kt.
- Journal lock (fingerprint, face or screen lock). U/JournalLock.kt.

### AR (Full AR and Compass AR)

- Full AR studio (ARCore through SceneView 2.3.0, ARCore client 1.58.0). S/ArCircle.kt, suite/build.gradle.kts.
- Compass AR: same overlays from camera and compass only, no ARCore. S/ArLite.kt.
- Full AR tabs: Circle, Quarters, Tree, Tarot, Vision, Table, Candle, Lab. S/ArCircle.kt.
- Circles on the floor: Circle of art, Heptameron for this hour, your own NG-0010 design, Goetia circle with triangle at any quarter, Key of Solomon circle. Sizes 6, 7, 9, 11 ft. S/ArCircle.kt, S/ArCircles.kt, U/CircleOfArt.kt.
- Quarters: pentagrams lesser, greater (by element), supreme; hexagrams by planet; lesser hexagram forms; banishing or invoking; names and archangels. S/ArCircle.kt, C/Pentagram.kt, C/Hexagram.kt.
- Tree of Life whole (room, hall or field size) or "walk one path"; tap or stand in a Sephirah or door for its Liber 777 card; door shows the trump from Golden Serpent or an imported deck; title under card optional; door size chosen. S/ArCircle.kt, S/ArLite.kt, C/ArSpace.kt, S/ArTarot.kt.
- Tarot card standing in the room, any height. S/ArTarot.kt.
- Vision tab: Qabalistic Cross, Middle Pillar, LBRP, life-size, step through. S/ArCircle.kt.
- Table tab: your intent-studio sigils, planetary kameas with a name traced as a sigil, plates (seals, pentacles) laid flat or stood up, 6 cm to 1.2 m. S/ArCircle.kt (TablePanel).
- Candle tab: candle workings from your books as guide cards beside a real candle. S/ArCircle.kt (CandlePanel).
- East set by compass with declination corrected, or by "I am facing East", or nudged by degrees. S/ArCircle.kt (Turner), S/ArLite.kt (Adjust).
- Counted steps move you along the Tree in Compass AR. S/ArLite.kt.
- Save a photo of the scene (Full AR). S/ArCircle.kt (PixelCopy).
- Torch control, Lab (focus, 30 or 60 draw rate, camera set-up), live readings, "Copy a report now". S/ArCircle.kt.
- Fault guard: caught faults show a panel with retry or "Compass" fallback; reports kept. S/ArCircle.kt, U/CrashLog.kt.
- Compass reading is Android's fused rotation vector (gyroscope, accelerometer, magnetometer) with extra smoothing. S/ArCircle.kt (Compass), S/ArLite.kt.

### Candle (stand-alone)

- A candle that burns in real time for 15 minutes to 7 days, keeps burning while the app is closed. S/CandleScreen.kt.
- Any colour, white, black, gold, silver, brown; shapes taper, pillar, seven knobs, seven-day glass. S/CandleScreen.kt.
- Carve words, names, planet glyphs and Elder Futhark runes into the wax; carving is lost from the top as it burns. S/CandleScreen.kt.
- "Beside a real candle" mode with safety text; tap hides the controls for gazing. S/CandleScreen.kt.
- States plainly that the drawn flame gives no omens. S/CandleScreen.kt.

### Tarot, divination and Qabalah (area: Grimoire)

- Tarot: traditions Golden Serpent, Waite, Golden Dawn, Thoth, Compare. R/Tarot.kt.
- Cut and shuffle from an entropy pool the querent stirs; the pack keeps its order between readings. R/TarotCast.kt, C/Casting.kt.
- The reading survives leaving the screen and closing the app. R/TarotSession.kt.
- Spreads: from your books, your own, physical cards, compare, saved readings, element balance, card sky positions. R/SpreadsScreen.kt, C/Spreads.kt, C/TarotSky.kt.
- Import and remove your own tarot decks. R/Decks.kt. Card dossier and Thoth courts. R/Dossier.kt, C/ThothCourts.kt.
- Divination journal with outcomes. U/DivinationJournal.kt, C/DivinationAudit.kt.
- Tree of Life, tap Sephirah or path, Liber 777 four scales. R/Tree.kt. Treasure-House (Liber 963). R/Tree.kt.
- Four Worlds in 3D; Cube of Space; 3D orrery. U/Space3D.kt, U/CubeOfSpace.kt.
- Liber 777 and Skinner's tables with search; Skinner versus 777 differences. R/Skinner.kt, U/BookTables.kt.
- Runes: Elder (24) and Younger (16) Futhark wheel, cast, write, Thorsson and Skinner rows. R/RunesScreen.kt, C/Runes.kt.
- Geomancy sand tray; I Ching; Opening Key. R/Sand.kt, C/Geomancy.kt, R/IChing.kt, C/OpeningKey.kt.
- Geomancy workbench (Greer, Earth Divination, Earth Magic, DIV-0011; 21 Dec, branch rC3, built and tested, Workshop route pending): cast by tapping rows, striking, counts or the sand tray; shield and house charts; automatic reader (Judge check, Way of the Points, triplicities, occupation, conjunction, mutation, translation, aspects, company, projection, Reconciler, Pietro de Abano rules, particular questions, timing), each line with rule and page; talisman checker (warnings first, sources side by side, differences marked, mined-book search, never "safe"); 44 sigils listed by page, not drawn; meditation and scrying course logged to the journal. S/GeomancyWorkbench.kt, C/EarthGeomancy.kt, tools/gen_geomancy_earth.py.
- Rune builder (Kelly, Aegishjalmur, NOR-0003; 21 Dec, branch rC3, Workshop route pending): 24 runes with meanings, postures and exact rune songs; bind-rune builder on a shared stave with PNG export; Helm of Awe designer (4/8 arms, terminal and midpoint runes, crossbars; only the simplest helm drawn as a preset, the 18 Galdrabok helms listed by page); rune song trainer with breath pacer and nine-song counter; rites with hazard cautions first and flagged ones behind the switch. S/RuneBuilder.kt, C/RuneStaves.kt, tools/gen_rune_builder.py, tools/check_rune_strokes.py.
- Languages: Hebrew, Greek, gematria, magical scripts, with fonts for Enochian, Theban, Celestial, Malachim, Passing the River. R/Languages.kt, R/LanguagesMore.kt, U/ScriptFonts.kt.

### Study and library (areas: Archive, Grimoire)

- One search box over rites, names, figures, full texts, books, notes, glossary, book tables; voice input. S/SearchScreen.kt.
- "Close in meaning" search done on the phone (static embeddings). S/SearchScreen.kt, C/Meaning.kt.
- Ask your books: passages retrieved with citations, answered by Gemini Nano on the phone; Claude or Gemini API only after you approve what is sent. S/AskScreen.kt, S/Assistant.kt.
- Flashcards with spaced repetition (SM-2): Hebrew, Greek, Tree, planets, Liber 777 columns, Goetia, Shem, mansions, decans, geomancy, hexagrams, Olympic, Enochian, Theban, runes. C/Study.kt, U/StudyScreen.kt.
- Quizzes (10 questions, 4 choices), curriculum modules that unlock at 60% mastery, no-pressure mode, review stats, Anki-style export. C/Study.kt, U/StudyScreen.kt.
- Library of public-domain texts, read page by page. U/PdLibrary.kt.
- My library: opens your own PDFs on the phone at the cited page (PdfRenderer), bookmarks, links to mined records. U/MyLibrary.kt.
- Occult Glossary, Dictionary of Esotericism, Sumerian lexicon, Occult Sciences, concordance, tables of the books, variants (disagreements side by side), Goetia concordance. U/Glossary.kt, U/EsotericaDictionary.kt, U/Concordance.kt, U/BookTables.kt, U/VariantsScreen.kt, U/GoetiaConcordance.kt, U/OccultSciences.kt.
- Correspondence graph, copy as outline or mind map. U/CorrespondenceGraph.kt.
- Library ledger: how much of the mining plan is done. U/MiningProgress.kt.
- Figure Atlas: exact plates from your books; viewer; studio with clean-up, vector trace (SVG), print-ready PDF (A4 or Letter), PNG, STL relief plaque, trace practice with score; on-device 4x super-resolution. U/FigureAtlas.kt, U/FigureStudio.kt, U/FigureTools.kt, U/OnDeviceSR.kt.
- Encyclopedia of Spirits finder, Mesopotamian gods, Psalter with magical uses. U/SpiritFinder.kt, U/Mesopotamia.kt, U/Psalter.kt, R/PsalmUses.kt.
- Grimoire home: finder, "Lately opened" chips, six folding halls. R/Halls.kt.
- Import of habits and palaces from the old web pages. U/PracticeTools.kt (WebStorageImporter).

### Making things (area: Workshop, Grimoire)

- Talisman designer tools: Talisman election; Hebrew and planetary amulets with record of ones made; angel squares (2,865); Buni squares. U/TalismanScreen.kt, U/Amulets.kt, U/AngelSquares.kt, U/BuniSquares.kt.
- Kameas and sigils; name traced on a kamea. R/MainActivity.kt (KameaScreen), C/Kamea.kt.
- Statement (reduction) sigil on the 25-letter grid. C/StatementSigil.kt, R/RunesScreen.kt.
- Telesmatic image from a Hebrew name, with rose-cross sigil of the name. U/TelesmaticScreen.kt, C/Telesmatic.kt, C/RoseCross.kt.
- Seal gallery; 44 pentacles; Goetia seals; Olympic spirits. R/SealGallery.kt, R/Goetia.kt, R/Olympic.kt.
- Materia: incenses with plant sources, perfumes by planet. R/Materia.kt. Herbal with cautions. U/Herbal.kt.
- Heptameron circle for any day, hour and season rule (two readings offered). U/HeptameronCircleScreen.kt, C/HeptameronCircle.kt.
- Sigillum Dei Aemeth drawing with Skinner tables (view only). R/Languages.kt.

### AI

- Gemini Nano through ML Kit GenAI (AICore), with a chooser for the models the phone offers. S/Assistant.kt, suite/build.gradle.kts.
- Claude and Gemini API options, each send shown for approval first, keys stored on the phone and left out of cloud backup. S/AskScreen.kt, S/Assistant.kt, magus/src/main/res/xml/backup_rules.xml.
- Copy or share a composed prompt (tarot reading, dream interpretation) to any AI. U/PromptShare.kt, C/PromptPack.kt.

### Settings, themes, backups

- Text size: four steps (1.0, 1.15, 1.3, 1.5 times). U/SettingsScreen.kt, U/Ui.kt (MagnumTheme), C/Settings.kt.
- Theme packs: 13 (Midnight Gold, Temple of Kemet, Emerald Tablet, Technomancer, Violet Gate, Scriptorium, Black Mirror true black, Celestial HUD, AMOLED Gold Luxury, Psychedelic Fractal, Crystalline Glass, Art Deco Astronomy, Illuminated Grimoire), each contrast-checked. C/ThemePacks.kt, U/SettingsScreen.kt (ThemePackPicker).
- Day pack and a different night pack, switched at the real sunset for your place. U/Ui.kt (ThemeState.isNight, sync), U/SettingsScreen.kt.
- Planet-of-the-day colour, fixed planet colour, headings take the hour's colour. U/Ui.kt, U/SettingsScreen.kt.
- 14 backdrops, 7 card materials, 6 decorations, 18 title faces, 4 body faces, effects full, still or off, 60 fps option. U/Universes.kt, U/Ornaments.kt, U/Cosmos.kt, U/SettingsScreen.kt.
- Effects lowered automatically on battery saver or heat. U/Adaptive.kt.
- Nine selectable app icons. S/HourTileService.kt (SuiteIcons), S/SearchScreen.kt (AppIconChooser).
- Place by phone location or typed coordinates and time zone; birth data; work hours and days off for elections; void definition; transit orb. U/SettingsScreen.kt.
- Encrypted backup of everything you create (journals, settings, birth profile, files), with passphrase; restore. C/Backup.kt, U/SettingsScreen.kt.
- Quick plain-zip backup and restore of journal and settings. C/DataBackup.kt, U/SettingsScreen.kt (BackupSection).
- Pinned lock-screen hour notification (optional). U/LockHour.kt.
- Phone check: one tap lists power saving, heat, memory, storage, screen, GL version, sensors, permissions, cameras, ARCore. Reads only; opens no camera. S/DataDesk.kt (TestBench).
- Copy all fault reports (last 15 kept) in one tap; copy last AR report. S/DataDesk.kt, U/CrashLog.kt.

### Widgets, tile, notifications

All confirmed in the merged manifest of the last release build (suite/build/intermediates/merged_manifests/release/processReleaseManifest/AndroidManifest.xml) and the source manifests.

- Widget "Planetary hour": ruler glyph, hour number, time left, next ruler, day ruler, progress bar; resizable; tap opens Cosmos Hours. A/Widget.kt (HourWidget), astra/src/main/res/xml/hour_widget_info.xml.
- Widget "Moon and planetary hour": phase, percent, sign and degree, void window, hour, day ruler; resizable. A/Widget.kt (LunarWidget), C/Codex.kt (WidgetText).
- Widget "Practice of the day": title, day, hour, Moon mode, source; resizable; tap opens it. R/Widget.kt.
- Widget "Planetary hour" (Magus, older, plain). M/Receivers.kt (HourWidget). Note: two widgets share the label "Planetary hour".
- Widget "Magus daily brief" (4x2): day and hour, Moon with void and next lunation, top transit, year lord, age lord, trackers. M/Brief.kt.
- Widgets show an honest "data unavailable" line on failure and carry a computed-at stamp. A/Widget.kt.
- Notifications: chime at each planetary hour, void start and end, exact New and Full Moon, morning brief hour 4 to 11. A/Chimes.kt, U/SettingsScreen.kt.
- Magus hour reminders. M/Notify.kt. Daily transit alert. U/TransitAlerts.kt. Liber Resh four stations (off by default). U/LiberReshScreen.kt.
- App shortcuts. suite/src/main/res/xml/suite_shortcuts.xml.

### Help

- Command palette: places, actions ("Mars hour"), any name in the archive. S/Palette.kt.
- How-to guide with search (about 20 pages). U/Guide.kt.
- First-run tour (5 pages), shown once, can be shown again from the palette. U/Guide.kt (Tour), S/Palette.kt.
- Safety and sources statement on the tour; "tradition, not prediction" line at the top of the book-reading views. U/Guide.kt, A/PlacementLoreTab.kt.
- Content descriptions on the bar, palette and widgets (screen reader labels). S/SuiteActivity.kt, S/Palette.kt, A/Widget.kt.

---

## Part 2. Asked for and already built

Each line: request (quiz or ruling id) — where to find it — proving file. These are the lines to check before proposing anything.

### Look, comfort, navigation

1. D6 Text size control — Archive, Settings, Comfort and privacy — U/SettingsScreen.kt, U/Ui.kt.
2. V13 Theme switcher with at least three themes — Settings, Theme packs (13) — C/ThemePacks.kt, U/SettingsScreen.kt.
3. V2 True black backgrounds — packs "Black Mirror" and "AMOLED Gold Luxury" — C/ThemePacks.kt.
4. V2 Dark after the real sunset, changed by the real sunset — Settings, night colours — U/Ui.kt, U/SettingsScreen.kt. (Both packs are dark; see Part 3 for the paper-by-day half.)
5. V3 Planetary day and hour tint the app — Settings, Theme ("Planet of the day"), "Headings take the planetary hour's colour" — U/Ui.kt, U/SettingsScreen.kt.
6. V3 Sephiroth and paths use the scales from Liber 777 — Grimoire, Tree of Life — R/Tree.kt.
7. V4 Renaissance serif, engraved Roman capitals, blackletter titles — Settings, Title typeface (IM Fell, Cinzel, Unifraktur) — U/Cosmos.kt, U/SettingsScreen.kt.
8. V4 Serif for reading, sans for controls — Settings, Typeface (EB Garamond, Cormorant, Spectral for body) — U/SettingsScreen.kt, U/Ui.kt.
9. V4 Better Hebrew, Greek and Enochian lettering (Enochian, Theban, Celestial, Malachim, Passing the River fonts) — Grimoire, Languages — U/ScriptFonts.kt, R/Languages.kt.
10. V7 Surface: frosted glass, engraved metal (brass), stone, flat — Settings, Card material — U/Ornaments.kt.
11. V6 Subtle and living motion — Settings, Effects full, still, off — U/SettingsScreen.kt, U/Adaptive.kt.
12. V12 One great dial: hour, day, Sun, Moon, details on tap — Today — U/Observatory.kt, S/TodayScreen.kt.
13. D2 Bottom bar within thumb reach — S/SuiteActivity.kt (SacredNavBar).
14. D5 Guided first tour — first run; Palette "Show the welcome tour again" — U/Guide.kt, S/Palette.kt.
15. D5 How-to guide, searchable — Palette "How to: the guide" — U/Guide.kt.
16. Ruling 14 Dec: command palette — Today header ⌕ — S/Palette.kt.
17. Ruling 14 Dec: first-run tour sets place and birth data (tour page 3 button) — U/Guide.kt.
18. D3 Screen stays on in ritual mode — Rite page, Begin — U/RitualPlayer.kt.
19. Ruling 15 Dec: Today "continue" cards (programme day, practice, study due) — Today — S/TodayScreen.kt. (The "last place visited" card is Part 3.)

### Widgets and notifications

20. D4 and W1 Widget: planetary hour and day — A/Widget.kt (HourWidget), astra manifests.
21. W1 Widget: Moon phase and sign (mansion missing, Part 3) — A/Widget.kt (LunarWidget).
22. W1 Widget: Moon void of course — A/Widget.kt (LunarWidget uses voidLine), C/Codex.kt.
23. W1 Widget: today's transit to my chart — M/Brief.kt (BriefWidget line 3).
24. W2 Resizable — all five widget info files have resizeMode horizontal|vertical — astra/src/main/res/xml/hour_widget_info.xml, magus/src/main/res/xml/brief_widget_info.xml.
25. D4 Notifications for Liber Resh — Cosmos, Liber Resh, reminders — U/LiberReshScreen.kt.

### AR (Full AR)

26. A8 Take a photo of the scene — Full AR, "Save a photo of the scene" — S/ArCircle.kt.
27. A5 Lab: focus on auto then fixed — Full AR, Lab tab — S/ArCircle.kt.
28. A7 Phone propped on the altar, hands free after placing — Full AR places by tap or "Place at my feet" — S/ArCircle.kt.
29. B1 Description boxes show only when I tap a Sephirah disc or a door — Compass AR — S/ArLite.kt.
30. B2 Steadier picture using the gyroscope — fused rotation vector plus smoothing — S/ArCircle.kt (Compass), S/ArLite.kt.
31. B3 Show only the door of the path I am walking — Tree, Walk one path — S/ArCircle.kt, S/ArLite.kt.
32. B3 Let me choose size each session — Tree, door size 1, 1.5, 2 m or as fits — S/ArCircle.kt.
33. B3 Show card title and attribution under it — Tree, "Titles under the cards" — S/ArCircle.kt, S/ArLite.kt.
34. B3 Optional all 22 doors — Tree, Whole Tree with Doors — S/ArCircle.kt.
35. B4 Golden Serpent deck on the doors — Tree, deck chips — S/ArTarot.kt.
36. C1 Sigillum Dei and Holy Table — not built (Part 4). (Listed here only so nobody searches for it.)
37. C1 Heptameron circle by hour — Full AR Circle "Heptameron, this hour"; any hour in the Workshop screen — S/ArCircle.kt, U/HeptameronCircleScreen.kt.
38. C1 Circle of Honorius — not built (Part 4).
39. C4 Pentacles of the Key of Solomon, standing or laid flat — Full AR, Table, "Stand it up" — S/ArCircle.kt (TablePanel), R/SealGallery.kt.
40. C4 Reduction sigils from your own words — Full AR, Table, "Your sigils" (from Intent studio) — S/ArCircle.kt, C/StatementSigil.kt.
41. Ruling 14 Dec: four flaming pentagrams by element (lesser, greater, supreme), hexagrams — Full AR, Quarters — S/ArCircle.kt.
42. Ruling 14 Dec: walkable Tree with door-sized Tarot trumps — Full AR, Tree — S/ArCircle.kt.
43. Ruling 14 Dec: circle orients to true compass directions, rotation works — Full AR "Turn to compass East", slider, nudges; Compass AR with declination — S/ArCircle.kt, S/ArLite.kt.
44. Ruling 14 Dec: candle magick overlays — Full AR, Candle tab (guide cards) — S/ArCircle.kt.
45. Ruling 14 Dec: Goetia circle and triangle in AR — S/ArCircle.kt, S/ArCircles.kt.
46. H1 Test bench: one tap checks camera, sensors, ARCore, graphics, one report — Palette "Phone check and fault reports" — S/DataDesk.kt. (It reads and lists; it does not open a camera or start an ARCore session.)
47. H1 "Copy all fault reports" in one tap — same screen — S/DataDesk.kt, U/CrashLog.kt.
48. A4 Test 0.76 and decide from the green readings — Lab readings shown at the top of Full AR — S/ArCircle.kt (ArHud, ArDiag).

### Candles, incense, gazing

49. T6 Candle burns in real time for a length I set, minutes to days — Palette "Candle" — S/CandleScreen.kt.
50. T6 Any colour — S/CandleScreen.kt.
51. T6 Shapes: taper, pillar, seven-knob, glass seven-day — S/CandleScreen.kt (the "figure" shape is not there).
52. T6 Scribe: carve words, names, runes and glyphs — S/CandleScreen.kt (sigils from kameas are not carvable).
53. T6 Companion for a real candle: timer, text to copy, safety reminders — S/CandleScreen.kt ("Beside a real candle").
54. T6 Full-screen candle for gazing — tap the candle to hide the controls — S/CandleScreen.kt.
55. T7 No omens from the virtual candle; say so plainly — S/CandleScreen.kt (last line of the panel).
56. B4 (quiz 2) Black mirror — Workshop, Scrying — U/Scrying.kt.
57. B4 Tattva cards with a timer for the after-image — Scrying, tattva door — U/Scrying.kt, C/Tattva.kt.
58. B4 A candle flame alone on a black screen — Candle, controls hidden — S/CandleScreen.kt.

### Tarot, runes, scripts

59. E4 Tarot spreads with a reading journal — Grimoire, Spreads and readings; Divination journal — R/SpreadsScreen.kt, U/DivinationJournal.kt.
60. T2 Elder Futhark — Grimoire, Runes — R/RunesScreen.kt.
61. T2 Younger Futhark — same screen, chip — R/RunesScreen.kt.
62. T2 Theban, Celestial, Malachim, Passing the River, Enochian letters (view, fonts, flashcards) — Grimoire, Languages — R/Languages.kt, U/ScriptFonts.kt, C/Study.kt.
63. T2 Word sigils by the letter-reduction method — Intent studio; Grimoire, Statement sigil — C/StatementSigil.kt, U/IntentStudio.kt.
64. T2 Sigils on a kamea or the rose cross — Grimoire, Magic squares; Workshop, Telesmatic image — C/Kamea.kt, U/TelesmaticScreen.kt.
65. E4 Sigil maker: reduction, kamea and rose cross — same files as 63 and 64.

### Astrology

66. E1 Election finder for a named rite — any rite page, "Timing now", best hours for 7 days — U/Ui.kt, C/RitualTiming.kt.
67. E1 Transits in depth — Cosmos, Transits in depth — A/TransitsScreen.kt.
68. E1 Progressions and solar return — Cosmos, Forecast and Astrology toolkit Returns — A/ForecastScreen.kt, U/AstroToolsScreen.kt.
69. E1 Lots, fixed stars and asteroids explained with page citations — Cosmos, Extended chart — A/PlacementLoreTab.kt, A/ExtendedChart.kt. (Coverage of the data: Part 5.)
70. Z1 Sect, and which planets help or harm — Planetary condition; placement list — C/Condition.kt, A/PlacementLoreTab.kt.
71. Z1 Lots: Fortune, Spirit and the rest — Extended chart, Lots — C/Lots.kt, A/ChartRead.kt.
72. Z1 Annual profections with lord of the year — Today, "Year and season" — C/Hellenistic.kt, S/TodayScreen.kt.
73. Z1 Zodiacal releasing — Astrology toolkit, Releasing — U/AstroToolsScreen.kt, C/Hellenistic.kt.
74. Z1 Bounds, decans, triplicity lords for every placement — Extended chart, placements — C/PlacementLore.kt, A/PlacementLoreTab.kt.
75. Z1 Time lords: decennials, firdaria — Cosmos Today; cards — A/FirdariaCard.kt, A/DecennialsCard.kt.
76. Z1 Fixed stars by paran — Astrology toolkit, Parans — C/AstroToolkit.kt, U/AstroToolsScreen.kt. (By conjunction: Extended chart.)
77. Z1 Lunar mansions — Cosmos, Lunar mansions — A/Mansions.kt.
78. Z1 Solar and lunar returns — Astrology toolkit, Returns — C/AstroToolkit.kt.
79. Z2 Electional rules with the source for each rule — Elect, "Why?" — A/MainActivity.kt, C/Elections.kt.
80. Z2 Horary — Astrology toolkit, Horary (Regiomontanus or whole sign; considerations before judgement) — C/AstroToolkit.kt, U/AstroToolsScreen.kt.
81. Z2 Synastry — Astrology toolkit, Synastry (also composite and Davison) — C/AstroToolkit.kt.
82. Z2 Mundane: ingresses and eclipses — Cosmos, Year ahead — C/Year.kt.
83. Z3 What each book says, with page; disagreements side by side — placement list — C/PlacementLore.kt, A/PlacementLoreTab.kt.
84. Z4 Round wheel — Cosmos, Chart wheel — A/MainActivity.kt (ChartScreen). (Whole-sign wheel; the other two layouts and the switch: Part 3.)
85. K2 Tropical, whole-sign, Hellenistic with Regiomontanus for elections where needed — placement lore is whole-sign; horary and talisman chart use Regiomontanus; six house systems screen — A/PlacementLoreTab.kt, C/AstroToolkit.kt, A/HouseSystems.kt.
86. Ruling 14 Dec: natal reading — A/ChartRead.kt. Daily transits — A/TransitsScreen.kt.

### Ritual, practice, study

87. E2 Practice journal with patterns over time — Today card or Archive, Practice journal — U/PracticeLogScreen.kt.
88. E2 Dream journal — Grimoire, The Oracle hall — U/PromptShare.kt, R/MainActivity.kt.
89. E2 Aftercare prompts — after logging a rite; Cosmos, Aftercare and rest — C/Aftercare.kt, U/AftercareScreen.kt.
90. E2 Self-initiation track (grade tracker with time in grade, practices ticked each day) — Workshop, Original practice pages — M/GradeActivity.kt, M/Curriculum.kt. (Milestones: Part 3.)
91. E3 Flash cards from Liber 777 with spaced repetition — Archive, Study — C/Study.kt, U/StudyScreen.kt.
92. E3 Read a book in the app with its page beside the mined notes — Archive, My library (your own PDF, opened at the cited page) — U/MyLibrary.kt.
93. E3 Stone, herb and animal virtues (herbs with cautions; stones and beasts in Septem Regna) — Workshop, Herbal; Septem Regna — U/Herbal.kt, U/SeptemRegna.kt. (Hazard flags on all three: Part 3.)
94. L1 Heat and battery: effects drop on battery saver or heat; heat shown in the phone check — U/Adaptive.kt, S/DataDesk.kt.
95. Ruling 14 Dec: Liber Resh sun-station reminders (build-next #1, listed "not built" in the plan) — U/LiberReshScreen.kt, C/LiberResh.kt.
96. Ruling 14 Dec: aftercare and rest-timer guard (plan BN-7 "not built") — C/Aftercare.kt.
97. Plan BN-3 back-planner from an elected date — now in C/LongOperation.kt (backPlan), U/Workbench.kt.

### Data, backup, AI

98. G3 "Export everything" to one file I keep — Archive, Settings, Encrypted backup, Export backup — C/Backup.kt, U/SettingsScreen.kt.
99. G3 "Import" so a new phone or a reinstall restores it — same section, Restore from file; also Quick backup Restore — C/Backup.kt, C/DataBackup.kt.
100. E5 Ask your books, answered on the phone — Archive, Ask your books, engine "On this phone" — S/AskScreen.kt, S/Assistant.kt.
101. N3 Library index built on the phone, free and private (search by meaning runs on the phone) — Archive search, "Close in meaning" — C/Meaning.kt, S/SearchScreen.kt. (The index itself is made at build time by tools/gen_meaning.py.)
102. J3 Birth data and journal never leave the phone — the cloud send dialog says what is sent, never birth data or journals — S/AskScreen.kt.
103. D5 Ask your books (answers from your books, with citations) — S/AskScreen.kt. (The "from its own guide" half is Part 4.)
104. L1 Everything working with no network — the only INTERNET use is the optional cloud answers; the content database ships inside the app — suite/src/main/AndroidManifest.xml, S/Assistant.kt. (Not tested offline.)

### Figures and export

105. T3 Print at true size — partly; print-ready PDF for A4 or Letter exists (see Part 3, not counted here).

(Item 105 is a pointer, not a claim. Count for Part 2: 104 lines, of which items 36, 38 and 105 are pointers to Part 4 or Part 3 and are not "built" claims. Net built requests: 101.)

---

## Part 3. Asked for and partly built

Format: request — what exists (file) — what is missing.

### Look and navigation

1. V2 Paper by day, light themes, follow the phone's setting — day and night pack switching exists (U/Ui.kt) — every pack is dark by design (C/ThemePacks.kt header says so); no light pack; no "follow the phone's light or dark setting".
2. V14 Full editor: colours, fonts, backgrounds per area — many switches exist: pack, backdrop, material, decoration, title and body face (U/SettingsScreen.kt) — no custom colours, no per-area settings.
3. V1 Worlds (17 ticked) — about 8 are covered by the 13 packs: gold on black (Midnight, AMOLED Gold), illuminated manuscript (Grimoire), brass instrument and celestial atlas (HUD, Deco), alchemical (Emerald), temple stone (Kemet), chromatic dreamscape (Fractal, Violet Gate), living nebula (default), old library (Scriptorium), frosted glass (Crystal, HUD) — C/ThemePacks.kt — missing: woodcut and letterpress, stained glass, Rosicrucian vault, Hermetic minimal, art nouveau, a different world per area. "A look that follows the sky" is the planet-colour option only.
4. D2 "Continue where I was" — Today "Continue" cards (S/TodayScreen.kt) and Grimoire "Lately opened" chips (R/Halls.kt) — nothing remembers the last screen across the whole app.
5. D2 Four areas Now, Practice, Study, Library — five areas exist (S/SuiteActivity.kt): Today, Cosmos, Grimoire, Workshop, Archive. The bar is built; the four-way regrouping is not.
6. V3 Elements have fixed colours everywhere — element colours exist in AR (S/ArCircle.kt ELEMENT_INK) — not applied across screens.
7. V5 Icons: emblem for each feature — drawn emblems for the five areas and every tool tile (S/Workshop.kt NavEmblem, U/Emblem.kt) — no glyph icons set app-wide, no sigil made for each feature.
8. V6 Movement: small vibration with important moves — haptics exist in some screens (U/RecitationScreen.kt, U/Portals.kt, U/Scrying.kt, R/TarotCast.kt) — dials turning to the hour, cinematic area moves.
9. V9 Shapes of panels — corners vary by decoration (U/Ui.kt Section) — no arches, vesicas, ring or seven-sided frames.
10. V10 Pictures: Golden Serpent art as headers; engravings from public-domain books — Figure Atlas holds plates from your books (U/FigureAtlas.kt); Tarot uses Golden Serpent (R/Tarot.kt) — not used as headers; no pictures from Drive designs beyond NG-0010.
11. V11 Sound: bell or bowl for cues; tones for planets; ambient in ritual mode — Audio studio has bells, drone, soundscapes, planetary chords (U/AudioStudio.kt, U/Tone.kt) — not wired into the ritual player or UI cues.
12. D6 High-contrast — every pack is checked for WCAG contrast (C/ThemePacks.kt) — no separate high-contrast setting.
13. D3 Ritual mode: large type, hands-free toggle — screen on, 22 sp step text, tap-to-count, per-step timer (U/RitualPlayer.kt), text-size control applies — no two-metre type mode, no hands-free switch, no notification hold.
14. R1 How a step advances — tap anywhere counts repetitions; Next and Back buttons (U/RitualPlayer.kt); timers per step — tap does not advance; no volume keys, knock, voice, wave.
15. R2 Speak steps in Android's voice, optional — Android TextToSpeech is used in U/IntentStudio.kt and U/LetterPractice.kt — not in the ritual player.

### Widgets and notifications

16. W1 Moon: phase, sign and mansion — phase, sign, degree, void (A/Widget.kt) — mansion.
17. W1 Today's practice list with ticks — "Practice of the day" widget shows one practice (R/Widget.kt) — a list with tick boxes.
18. W1 Card of the day — card of the day exists inside Tarot (R/Tarot.kt) — no widget.
19. W1 Which planets are retrograde — Today folio (S/TodayScreen.kt) — no widget.
20. W2 Wide strip, large dial, themed, see-through — wide strips exist (3x1, 4x2); panel colour is fixed dark with about 90% opacity (astra/src/main/res/drawable/widget_bg.xml) — no large dial, does not follow the app theme, not see-through.
21. W4 Tap cycles through detail — tap opens the app (A/Widget.kt) — cycling.
22. D4 Notifications for elections and Liber Resh with quiet hours — Liber Resh, transits, void, phases, hours exist — no election notification; no quiet hours anywhere.
23. D4 More widget ideas (explore) — answered by the W list; no further options document exists in code.

### AR

24. A8 Take a photo or video — photo only, Full AR (S/ArCircle.kt) — video; photo in Compass AR.
25. B2 Freeze the view and save a picture — see 24 — Compass AR has neither.
26. B2 Wizard for eye height and lens — eye height chips 1.1 to 1.7 m and a size slider in Compass AR "Adjust" (S/ArLite.kt) — a guided wizard; Full AR has none.
27. C1 A planetary kamea to walk with the sigil traced as you step — kamea laid on the table with a name traced (S/ArCircle.kt) — walkable floor kamea, step-by-step tracing.
28. C1 Heptameron circle for any hour and season in AR — AR draws this hour only (S/ArCircle.kt); Workshop screen offers any day, hour and season rule (U/HeptameronCircleScreen.kt) — any-hour choice in AR.
29. C4 Rose-cross sigils from your own words — rose-cross sigil of a Hebrew name on screen (U/TelesmaticScreen.kt) — from free words; in AR.
30. C4 Spirit seals with the triangle and licence to depart — Goetia triangle at a quarter (S/ArCircle.kt); seals as table plates — licence to depart shown at the close.
31. C4 Candle arrangements by working, with colours and numbers — candle guide cards from the books (S/ArCircle.kt CandlePanel) — colours and numbers layout.
32. B1 (quiz 2) Rituals traced in the room — LBRP, Qabalistic Cross and Middle Pillar as step-through standing visions (S/ArCircle.kt, U/Visions.kt); quarter pentagrams — ghost line to follow, hexagram ritual, Rose Cross, Star Ruby; Qabalistic Cross on your own body.
33. B3 (quiz 2) Grade signs and postures as life-size cards — pose figures and pose cards exist (U/Visions.kt POSES, PoseCard; used in U/RitualPlayer.kt) — life-size in AR.
34. T3 Life-size preview on the altar in AR — Table plates sized 6 cm to 1.2 m (S/ArCircle.kt) — preview of a finished designed talisman.
35. T5 Which beings first — the Goetia circle and triangle, Olympic and Goetia seals as plates exist — beings as figures: none.
36. Occlusion — depth is turned off on purpose (S/ArCircle.kt "depthMode DISABLED") — real objects hiding overlays.

### Features beyond AR

37. E1 Heptarchic day and hour planner, from Dee — day pages (U/Heptarchia.kt) — hour planner.
38. E1 Thirty lunar days and their judgements — Daniel's almanac lunar day (U/Daniel.kt), Hekate's 28 nights (C/HekateMonth.kt), Egyptian lunar days (C/EgyptianDay.kt) — one table of thirty with judgements.
39. E1 Planetary hours by more than one method, compared — Chaldean unequal hours (C/AstroEngine.kt), Olympic (C/OlympicTime.kt), Heptameron (C/HeptameronCircle.kt) exist separately — one screen comparing methods.
40. E2 Hazard badges on each step with safe substitutes — rite-level "Read before you begin" and "Safer substitutes" (U/Ui.kt); aftercare — per-step badges and a safe-mode switch.
41. E2 Self-initiation track with milestones — grade tracker with time in grade (M/GradeActivity.kt) — milestone list and view from Today.
42. E2 Raziel suite — Shem 72 angels and the 144 Goetia-Shem pairs (C/Shem.kt, U/The144.kt) — Raziel paths, power search, request composer.
43. E3 Curriculum: weekly reading and practice — modules with reading lists that unlock by mastery (C/Study.kt, U/StudyScreen.kt) — a weekly plan.
44. E3 Knowledge graph you can walk — correspondence graph (U/CorrespondenceGraph.kt) and 3D Four Worlds (U/Space3D.kt) — a walkable graph.
45. E3 Export to an Obsidian vault — Markdown export of the workings ledger (C/UserDb.kt exportMarkdown, A/MainActivity.kt) and Anki-style card export (C/Study.kt) — journal, notes and mined records as a vault.
46. E4 Talisman designer with timing, names and materials — timing (U/TalismanScreen.kt), names (U/GeniusScreen.kt), amulet recipes (U/Amulets.kt), materia (R/Materia.kt) are separate — one designer joining them.
47. E4 Sigillum Dei name-extraction lab — the drawing and Skinner tables are shown (R/Languages.kt) — the lab (plan REG-16).
48. E4 Incense and materia inventory with a shopping list — materia reference and perfumes (R/Materia.kt) — what you own; the list.
49. E4 Spoken names marked approximate where sources disagree — pronunciations labelled as tradition (U/RitualPlayer.kt), disagreements (U/VariantsScreen.kt) — an "approximate" flag on spoken names.
50. E5 Explain any correspondence in plain words — Ask your books (S/AskScreen.kt) — an Explain button on a correspondence.
51. T8 Incense: recipes by planet with hazard flags and substitutes — incenses and perfumes (R/Materia.kt), spellbook recipe classes (U/Spellbook.kt) — flags and substitutes on each; burn timer; censer.
52. T1 Planetary talismans with kamea, seal and intelligence — all three exist apart: kameas (C/Kamea.kt), seals (R/SealGallery.kt), intelligences (C/Study.kt deck) — one maker.
53. T1 Image talismans from Picatrix — "Images" tab, Thabit images (U/AstroToolsScreen.kt, C/ImageMagic.kt); decan talismans (C/DecanElection.kt) — a maker.
54. T1 Pentacles of the Key of Solomon, Abramelin squares, Arbatel seals, Hebrew amulets — plates and screens exist (R/SealGallery.kt, U/AngelSquares.kt, R/Olympic.kt, U/Amulets.kt) — a maker for each.
55. T1 Lunar mansion talismans, all 28 — mansion election and uses (C/MansionElection.kt, A/Mansions.kt) — a maker.
56. T1 Fixed-star talismans with stone and herb — Behenian stars (U/BehenianScreen.kt) — a maker.
57. T3 Print at true size — print-ready PDF in A4 or Letter from Figure Studio (U/FigureTools.kt) — true-size check (unverified, Part 5).
58. T3 Materials guide with hazard flags — Herbal cautions (U/Herbal.kt) and Materia — hazard flags across metals, inks and incense.
59. T3 Election chart and consecration script kept with each design — amulet record keeps the sky (U/Amulets.kt "Your record") — full chart and script.
60. T6 Each burn written to the journal — candle and journal are separate (S/CandleScreen.kt, U/PracticeLogScreen.kt) — link.
61. T6 Dressing shown: oil and herbs — not shown; candle guide cards name materials (S/ArCircle.kt) — drawn dressing.
62. T9 Check list before starting — rites carry steps and cautions — no altar check list.
63. J2 Cloud answers in Ask your books through Claude, behind a switch off by default — default engine is the phone; picking Claude asks you before every send (S/AskScreen.kt) — one global switch; key kept in the Android key store (it is in plain app preferences: S/Assistant.kt, excluded from cloud backup).
64. J2 Narration of rituals in a natural voice (Android's voice chosen in N3) — see 15 — ritual narration.
65. Z1 Primary directions — to the Midheaven and Ascendant only (A/ForecastScreen.kt, C/PrimaryDirections.kt) — to other points.
66. Z1 Secondary progressions — progressed Moon and lunations (C/Forecast.kt) — full progressed chart.
67. Z1 Antiscia — contact function (C/Dignities.kt) — shown on a screen is unconfirmed (Part 5).
68. Z4 Hellenistic layout, table of every placement with dignities, switch between layouts — whole-sign wheel (A/MainActivity.kt); placement list with dignities (A/PlacementLoreTab.kt); planetary condition table (U/ConditionScreen.kt) — the Hellenistic layout and the switch.
69. L1 Plain statement of tradition, evidence and own note — "tradition, not prediction" line (A/PlacementLoreTab.kt), tour page "Safety and sources" (U/Guide.kt) — a standing label on every screen.
70. L1 Toxic materia warning standard across every recipe — rite safety box (U/Ui.kt), Herbal cautions (U/Herbal.kt), spellbook classes (U/Spellbook.kt) — one standard.
71. L1 Time zones, daylight saving, location for charts when travelling — place by phone location and zone (U/SettingsScreen.kt), engine uses the chosen place zone (C/AstroEngine.kt) — plan item UX-51 says Today and the Grimoire do not yet agree everywhere (unverified).
72. D5 Ask the app — Ask your books (S/AskScreen.kt) — answers from the app's own guide.

---

## Part 4. Asked for and not built

Size: (small) a few files or a screen; (medium) a new screen or engine on existing parts; (large) a new engine or a long run of content. Judged from related code.

### Full AR (A, quiz 1; plus engine questions)

- Own ARCore renderer on plain OpenGL (large). The app uses SceneView 2.3.0 over Filament.
- Trial SceneView 4 in a branch (medium).
- Altar marker: a printed sigil card that locks the temple (medium). No image-tracking code.
- Real objects hide overlays (medium). Depth is switched off to save memory.
- Video of the scene (medium).
- Headset planning, Android XR or Meta Quest (X1, A9) (large). Nothing exists; phone only.
- Move AR into its own module (H2) (medium).

### Compass AR (B2)

- Cards and doors fade as you step through (small).
- Vibration when you face a quarter exactly (small).
- Dim the camera picture for night work (small).
- Scenes in step with the Ritual Player (medium).
- Tones or vibrated names at each quarter (small).

### More to project in AR (C1 to C4, T4 to T9, quiz 2)

- Sigillum Dei Aemeth and the Holy Table; seven Ensigns of Creation on the table (large). Only a flat drawing of the Sigillum exists.
- Trithemius's crystal table; Circle of Honorius; Abramelin squares on the altar (medium each).
- Own designs from Drive beyond NG-0010 (small to medium).
- Consecration layout, altar layouts by tradition, where each tool goes, outlines of elemental weapons (medium).
- Statues and figures: luminous outlines, cut-outs of public-domain art, museum scans (large); solid models once an own renderer exists (large).
- Which beings: Egyptian gods, seven planetary gods, archangels of the quarters, Olympic spirits, Enochian kings and seniors, Greek and Norse gods (large; content from books).
- Candle in AR melting and burning, several candles by working, dressing with oil and herbs, figure candle shape (medium).
- Incense censer with rising smoke, burn timer, smoke colour and thickness (medium).
- Pentacle and talisman makers in AR from the T1 list: lamen designer, ring engraving plans, papyri-style amulets (medium each).

### The sky in the room (C2, S1 to S5)

Nothing here exists in AR. The sky maths and 2D or 3D viewers do (C/AstroEngine.kt, C/SkyGeometry.kt, U/Armillary.kt, U/Space3D.kt, U/Astrolabe.kt).

- Zodiac ring on the floor turned to the real sky, planets where they stand now (medium).
- Planets and fixed stars overhead like a planetarium; constellation figures; point the phone and it names what is there (large).
- Four angles as posts at true directions; whole-sign houses as twelve floor wedges (medium).
- 28 mansions ring with the Moon in hers; 36 decans ring with images (medium).
- Planetary hours as a heptagram on the floor (small to medium).
- Natal chart ring you stand inside; natal ring fixed with moving sky as a second ring (medium).
- Sun's path today; Moon's path tonight; Sirius with its rising (medium).
- Behenian stars at true places with sigils (medium).
- Sunrise, noon, sunset, midnight directions for Liber Resh in AR; rising sign direction for an election (small).
- Aspect lines across the floor; time slider; election preview ("at 21:14 Jupiter rises there"); play a day in a minute (medium each).
- Eclipses and occultations (medium).
- Old-cosmos spheres to walk through; heavens of Assiah as nested spheres; Tree set against tonight's sky (medium).
- Labels: glyph and name, sign and degree, dignity, speed and retrograde (small).

### The body and the wand (C3, quiz 2 B1 to B4)

- Middle Pillar lights on your body with the front camera as a mirror (large).
- Trace a pentagram in the air with the phone and see the flame line (large).
- Posture check with the front camera (large).
- LBRP ghost line at each quarter; hexagram rituals the same; Rose Cross ritual; Star Ruby and Star Sapphire; Qabalistic Cross as lines on your body (medium each).
- Circumambulation counter by compass (small to medium). Compass, rotation vector and step detector are already read.
- A button to toggle stroke start and stop (B2, small).
- Breath pacer ring (small).
- Vibration meter: the microphone shows how long and steady a held name is (medium). Microphone permission and recording exist.
- Stillness timer using the phone's motion sensors (small to medium).
- God-form outline life-size (medium).
- Aura or sphere of sensation drawn round you in mirror view (medium).

### Talismans, scripts, reality (T1 to T3)

- Icelandic staves with their manuscripts; Anglo-Saxon runes (medium each). (Bindrune builder: built 21 Dec, see Rune builder above.)
- Tracing glass: the design seen through the camera over your paper (large).
- Materials guide that covers metal, colour, ink and incense with hazard flags (medium).

### Look, feel and navigation (D, V, quiz 2)

- Four task areas Now, Practice, Study, Library, with one route model and back stack (large). Plan items BP-40 and BP-41.
- Living map of the whole app (large). Plan BP-42.
- Context links everywhere: each name, planet and rite links to its pages (medium). Plan BP-43; partly present as palette search and "Search the books" buttons.
- "?" only on hard screens (medium). Plan BP-46.
- Hands-free ritual mode as a toggle: voice commands next, back, repeat, pause (medium; speech recogniser already used in S/SearchScreen.kt); volume keys (small); knock detection (medium); wave over phone (medium); hold notifications (small to medium).
- Read steps aloud in Android's voice in the ritual player, with a switch (small to medium; speech is already used in U/IntentStudio.kt).
- Large type readable from two metres in ritual mode (small).
- Density chosen per screen, balanced and dense (medium).
- Today as blocks the owner arranges (medium to large).
- Full theme editor, per area (large).
- A different world for each area (large).
- Engraved-picture emblem per feature and a sigil per feature (large).
- Cinematic moves between areas (medium).
- Paper grain, woven cloth surfaces (small to medium).
- Explained, exhaustive option lists with pictures (design work, not code).

### Widgets and notifications (W, D4)

- Widget: next election window counting down (medium).
- Widget: Moon mansion line (small).
- Widget: today's practice with ticks (medium).
- Widget: card of the day (medium).
- Widget: retrogrades (small).
- Widget: today's transit on its own (small; the Brief widget already shows one).
- Large dial widget (medium).
- Themed and see-through widgets (medium).
- Tap cycles detail (medium).
- Lock-screen widget; always-on-display line; Samsung edge panel (medium each; platform limits not checked).
- Election notifications (medium). Quiet hours for all notifications (small to medium).
- Reminders for practice that respect quiet hours (small to medium).

### Features beyond AR (E)

- Hazard badges on each step with safe-mode switch (medium).
- A dismissal and banishing library always one tap away (small to medium).
- Build my own ritual from mined steps (large).
- Weekly study plan fitted round work hours (medium).
- Walkable knowledge graph (large).
- Obsidian vault export of notes and records (small to medium).
- Planetary hours by several methods compared (medium).
- Thirty lunar days with judgements (medium).
- Sigillum Dei name-extraction lab (large).
- Incense and materia inventory with shopping list (medium).
- Draft a ritual outline from my intent, for me to edit (small to medium; the on-device model and prompts exist).
- Ask the app from its own guide (medium; guide text is in U/Guide.kt).
- Rectification helper (Z2) (medium). The 14 Dec plan dropped it because the birth time is exact; the quiz ticked it.

### Backups, safety, how we build (G, H, J, L)

- Second app "Hyparxis Lab" beside the practice one (medium).
- Risky features shipped switched off, with a Settings switch (medium).
- A five-minute release check list on the phone (small).
- Raise the target SDK to the newest Android (small; targetSdk is 34 in suite/build.gradle.kts, the phone runs Android 17; needs testing).
- Lint and static checks on every build (small). No lint settings in the Gradle files.
- Key kept only in the Android key store (small).
- Alerts at half and ninety per cent of API credit (not app code: set in the Console).
- Ritual narration in Android's voice (medium).
- Weekly plan; simple progress page "what is built, what is next" (small to medium).
- Library "Notes survive re-mining" proof (medium; Part 5).

### Astrology depth (Z)

- Hellenistic chart layout and the switch between three layouts (medium).
- Primary directions to all points; secondary progressions as a chart (medium).
- Mundane charts for ingresses (medium; dates exist).
- Interpretations for every extended placement, if data gaps exist (large; Part 5).
- Full per-rite election finder over months with .ics that carries the reasons (medium; plan BP-33).

---

## Part 5. Doubtful

Things the code alone cannot settle.

1. How full the book readings are. The code that shows them is built (A/PlacementLoreTab.kt, C/PlacementLore.kt), but the table placement_reading is made by tools/gen_placement_readings.py into core.sqlite. This document did not read the table. Rows per placement are unknown. The screen itself says "no book-reading table yet" when it is missing.
2. Whether the Compass AR gyroscope request is met. It uses Android's fused rotation vector plus 0.35 smoothing (S/ArCircle.kt, S/ArLite.kt). No separate gyroscope code. Whether it is steady enough is for the phone to say.
3. The Full AR goals: stays put while walked round, 30 minutes without fault, candlelight, floor to the centimetre, life-size to a tape measure. These are tests on the phone. The code has diagnostics (S/ArCircle.kt ArDiag) but no measurement of any of them.
4. "Print at true size": Figure Studio makes print-ready A4 or Letter PDFs (U/FigureTools.kt). Whether the printed size is the real size of the figure was not checked.
5. Whether antiscia are shown anywhere. C/Dignities.kt has antisciaContact; PlacementLoreTab.kt mentions it; a screen showing the pairs was not confirmed.
6. Time zones when travelling: UX-51 in the plan says some screens use the home zone. Which ones was not traced.
7. Notes and journal after a book record is re-mined: journals sit in separate stores (C/UserDb.kt, preference files in C/Backup.kt), and core.sqlite is rebuilt and left out of backups. Links from a note to a record id could break. Not traced.
8. Location privacy: the place and birth profile are in app preferences (C/Settings.kt, C/Natal.kt) and go into the encrypted backup. Auto-backup rules exclude the owner profile and keys (astra/src/main/res/xml/backup_rules.xml, magus/src/main/res/xml/backup_rules.xml). The suite's own res/xml has only suite_shortcuts.xml; the suite manifest points at @xml/backup_rules, which comes from a library module. Which rule file wins in the merged app was not checked.
9. The two "Planetary hour" widgets: both Astra's and Magus's are in the merged manifest with the same label. The picker will show two. Whether that confuses is untested.
10. The scored claim in several Guide pages ("every main tool"): the Guide has about 20 pages; many tools in Part 1 (Heptarchia, Daniel, Behenian, Figure Studio exports) have no guide page. Guide pages were not each checked against code beyond the ones used above.
11. Plan statuses marked "built (from file names)" (BP-91: REG-5, 15, 18, 19, 21, 22, 33, 50, 52, 55) were not re-checked here.
12. Several quiz lines are tests or process, not features: A3, A4 (engine path), A5, A6, A7, A9, F, G1, G2, G5, I, K, M, N1, N2, N4. The app cannot satisfy them by code alone, so they are not counted in Parts 2 to 4.
13. The plan lists "BP-14 Compass AR table and candle figures still to add". Compass AR has no Table or Candle tab (S/ArLite.kt tabs: Circle, Quarters, Tree, Tarot, Vision, Adjust). Full AR has both.
14. Whether on-device Gemini Nano is actually offered on the phone (AICore availability) is runtime state.
15. Sizes in Part 4 are estimates from related code, not measured work.

## Changes since this inventory was made

### 0.81 (16 Dec 2026)
- Built (was "not built"): zodiac ring of the real sky in AR, both engines, Circle tab — C/Sky.kt, U/ArArt.kt (skyRing), S/ArLite.kt, S/ArCircle.kt. Shows sign wedges by true direction, planets with sign and degree and R for retrograde, the four angles. Not yet: time slider, election preview, dignity labels, natal ring round it, houses as wedges.
- Built (was "partly built"): ritual mode switches in the ritual player — hands-free (tap anywhere, volume keys, knock by motion sensor, timer moves on), read aloud in Android's voice (names with a pronunciation note are not spoken), large type — U/RitualPlayer.kt, C/KnockDetector.kt. Not yet: voice commands, wave, holding back notifications, sounds wired to steps. Not seen on a screen or tried on a phone.

### Unreleased (16 Dec 2026, source and tests only; not built, not on the phone)
- Daily practice (OMNI-PRAXIS track, phases 1, 2 and 7 in simple form; items of kind FROM A BOOK only): table daily_practice made by tools/gen_daily_practice.py (tests: tools/test_gen_daily_practice.py; wired into build_three.sh after the placement readings); C/DailyPractice.kt (Morning and Bedtime sets for 5, 15, 30 or 60 minutes, same set all day, no item on two days running, weighed by the day's ruler, the Moon's phase and the owner's 1 to 5 ratings, with a "why this today" line); C/CoreDb.kt (dailyPracticeItems, dailyPracticeItem, dailyPracticeMatching); U/DailyPracticeScreen.kt (sets, browser by kind, family, time of day, planet, length and search, read aloud, counter, log to journal, rating, adult switch off by default, safety before any physical item). Opened from the Today card "Daily practice" and the palette (S/TodayScreen.kt, S/Palette.kt, S/SuiteActivity.kt). Not yet: composed items (phase 6), the owner's recorded voice with sleep timer, hands-free and screen-off sets, favourites, own items, export, chart placements in the choice.
- Daily practice, second slice (16 Dec 2026, source and tests only; not built, not on the phone): (1) length of an item said many times = one saying × the count, labelled "about N min for C times (the app's estimate)"; the book's own length still wins; "1,000 times" no longer read as 0 (C/DailyPractice.kt minutesFor; generator count_of, saying_of). (2) Original tongue: new columns original, translit, english, languages, saying in daily_practice, filled only from what the records hold; item screen shows "Original (…)", "Transliteration (from the book)", "English (from the book)" with a remembered English / Original / Both choice; Read aloud uses the English (transliteration only if switched on), never original letters; browser filters "Has original tongue" and by tongue. Measured on 16 Dec: 386 of 6,898 items — Hebrew 285, Arabic 63, Greek 25, Latin 7, Egyptian 7 (transliteration only), Coptic 2, Sanskrit 1 (transliteration only); only 72 of them carry English beside the original. (3) Own recorded voice per item (practice_voice/<id>.m4a, private files; microphone asked at first tap) and "Play my recordings" on the sets, Bedtime with sleep timer 5–30 min, 30 s fade, optional loop (U/PracticeVoiceUi.kt, C/PracticeVoice.kt). (4) Favourites: star, browser filter, weight × 1.25 in sets. Guide page "Daily practice" added. Tests: C/DailyPracticeTest.kt, C/PracticeVoiceTest.kt, tools/test_gen_daily_practice.py. Not yet: the built core.sqlite still has the old table (run the generator / build), recording and playback not tried on a phone, screen-off sets, own items, export.
- Daily practice, the app's translations (16 Dec 2026, source and tests only; not built, not on the phone): per the owner's ruling of 15 Dec ("translate, accurately; invent nothing"), tools/data/practice_translations.json gives English for the original-tongue items with no English from the book: 268 entries (keyed by archive id + hash of the original text) — 60 translated for the app, 36 exact biblical verses given in the King James Version, 168 names only (divine and angel names, voces, letter constructs: not translated, note only), 4 declined as doubtful; confidence high or medium only. The generator merges it into new columns english_app, translit_app, app_basis, app_note (the book's english and translit are never overwritten). Item screen: beneath the book's blocks, "English (translated for the app; not from the book)" or "English (King James Version, Ps 23:1)", "Transliteration (the app's, not from the book)" and the note, under the same English / Original / Both choice; Read aloud includes the app's English; browser filter "Has English". Tests: tools/test_gen_daily_practice.py (merge, never over the book, no low confidence, header counts), C/DailyPracticeTest.kt. Not yet: the built core.sqlite does not have the new columns until the generator is run; the book's transliterated opening words (Arabic ḥijāb texts, Hebrew prayers) are not translated; no second reader has checked the translations.
- Daily practice, Books and Course (16 Dec 2026, owner's quiz 3; source and tests only; not built, not on the phone): (1) a fourth tab "Books": each of the 213 source books with counts from the table — all items, items the Morning or Bedtime set can use (DailyPractice.eligible), items by kind, original tongue, flagged adult, withheld, rights as recorded — sorted by usable items, with one line saying the number measures how much of a book the sets can use, not its worth. (2) Tap a book for its Course: items in the book's own order (page, or plain-text line where the page reads "txt lines a-b"; ties in table order), divided into days by 5/15/30/60 min a day (an item longer than that gets its own day); spells, items flagged adult and withheld items are counted as "not in the course" (4,139 items in 207 books can go in a course); "Done for today", days done with dates, a streak of consecutive days with a course day done in any book (kept on reset), every fifth day opens with a review of 3 earlier items (fixed hash), reset with confirmation, "Continue: <book>, day N" on Morning. C/CourseOfPractice.kt (tests C/CourseOfPracticeTest.kt), C/DailyPractice.kt (Item.seq, txt page label), C/CoreDb.kt (rowid as book order), U/DailyPracticeScreen.kt, U/Guide.kt. The generator now keeps "txt lines a-b" as the page with basis "txt" (167 items, 6 books; ids unchanged) and core/build-assets/core.sqlite was regenerated (7,026 rows, only page fields changed). Also fixed: S/SearchScreen.kt wrote two lazy-list states from the IO thread (a likely cause of the one-off IntervalList failure in SuiteSmokeTest). Course progress lives in the "daily_practice" store, which the data backup takes with the rest of shared_prefs. Not yet: seen on a screen or a phone; the Doors screenshot flake (LayoutNode not attached) has no cause found.
- Daily practice, flagged workings (16 Dec 2026, owner's ruling "harmful workings are shown in full, with cautions"; source and tests only; not built, not on the phone): the generator no longer leaves out items the record flags baneful or coercive or whose own words aim at harming or compelling a person; they become rows with new columns flagged, flag_reason (plain words) and offer (0 for flagged rows and for record items with "offer_as_practice": false). Kind as for other items where possible, else "working". Builder's limit kept: where the record withheld a method that poisons, drugs or injures a person or an animal, the row has its title, purpose, cautions and the record's note and no steps; in other flagged rows a step that kills or injures an animal or doses a person is left out and said so. Ids of unflagged rows unchanged. C/DailyPractice.kt (Item.flagged, flagReason, offer; eligible false for them; Filter.showFlagged), C/CourseOfPractice.kt (counted out of courses; BookStats.flagged), C/CoreDb.kt (reads the columns; older tables still open), U/DailyPracticeScreen.kt (Browse switch "Show flagged workings (harm, binding, compelling)", off by default and remembered, with a count of hidden items; red "flagged" tag; flagged item opens with a warning section; no read aloud, counter, voice recording, log or rating on them; offer = 0 items open with "Shown as the source prints it…" and the safety section first; Books shows a flagged count per book), U/Guide.kt. Not yet: core/build-assets/core.sqlite not regenerated (the build does it); the word rules for harm and for animal or person injury in steps are heuristics, not checked item by item.

### Quality of life, second pass (20 Dec 2026, source and tests only; not built, not on a phone)
- Place: the Grimoire's whole back stack (C/Kept.kt stack, arcana ArcanaNav.encode/decode/loadKept) and every list's scroll (U/QualityOfLife.kt rememberKeptListState / rememberKeptScrollState, keyed by U LocalPlaceKey, prefs kept_scroll) survive closing the app; Grimoire and Cosmos tabs and Cosmos's open rite kept on disk. Today still opens first with "Back to where you were".
- Recently opened (C/Recents.kt, tests C/RecentsTest.kt): last 20 rites, hymns, practice items, readings, books, cards, spirits, 777 rows, Cosmos pages, with time; from Today and the Archive search. Tap reopens it (S/SuiteActivity.kt SuiteNav.reopen).
- Favourites: ☆ on rite, spirit, card, book, hymn, entity and 777-row pages (arcana overlay star); rites use the ritual library's existing star, practice items theirs; one Favourites page by kind (C/Recents.kt Favourites, U/QualityOfLife.kt).
- Ritual player: "Buzz when a timer ends" (on at first). Screen stayed on already; now also on the Daily practice counter.
- Text size: Small, Normal, Large, Very large (0.9 to 1.4); it already scaled every letter through the theme's density.
- Search: last ten searches under empty Archive, ritual, Daily practice and divination boxes; ✕ added to 27 search boxes.
- Undo for five seconds: journal entries (new Delete on each), saved readings, own spreads, favourites, practice and studio recordings.
- Empty lines: Recently opened, Favourites, journal, divination journal, spirits, My library, recordings, own spreads, Archive search with no result.
- What's new sheet once after an update (C/Recents.kt WhatsNew; notes for 0.96 and 0.97); suite versionName still 0.96.0-beta, so it shows 0.97's notes only once bumped.
- Not done: undo for decks, palaces, saved scripts and people; empty states in screens not listed; no phone check.

### Psalms and two translations (20 Dec 2026, source and tests only; not built, not on a phone)
- Psalms (was: the Grimoire's "Psalm finder", Swart and Baal-Shem only, search by words): table psalm_use from tools/gen_psalm_uses.py (tests tools/test_gen_psalm_uses.py; build_three.sh after daily_practice) holds 1,993 uses of all 150 psalms: Swart, Book of Magical Psalms I-III 794 (compiled file mining/sources/swart_psalm_uses.json), Riva, Powers of the Psalms 474, Laremy, The Psalm Workbook 335, Baal-Shem 219, Kent, Master Book of Psalms 171. Each has the book's own words for the need, a search family by fixed word lists ("other" for 442), steps, materials, timing, names to say, page; 141 flagged (record flag or harm words) shown in full behind the Daily practice switch, 56 with a withheld note (Swart's "historical only" uses hold no method in the record); 925 linked to their Daily practice item. Table psalm_weekday: the 7 weekday psalms of the Singer prayer book (PDG-0020). C/PsalmFinder.kt (by need, by psalm, the one-line disagreement, Hebrew/KJV against Greek/Latin numbering, weekday psalm; tests C/PsalmFinderTest.kt), C/CoreDb.kt, U/PsalmsScreen.kt (By need, By psalm with the psalm in full and "I have a Greek or Latin number", flagged switch, "Open in Daily practice"). Reached from the Grimoire tile "Psalms" (arcana Screen.PsalmFind and PsalmAt, arcana://psalms/<n>), the palette, and a Today card "Psalm for today". The old PsalmFinder in arcana/PsalmUses.kt is removed; the Psalter's per-psalm Swart and Baal-Shem sections stay. Not yet: seen on a screen or a phone; families are word rules, not checked use by use; Swart's verse numbers stay Hebrew.
- Orphic Hymns, two translations: tables source_pair_set, source_pair, paired_text from tools/gen_source_pairs.py (generic: any two works). Taylor 1824 (PDG-0017, verbatim, incense, planet for 10) and Mastros, Orphic Hymns Grimoire (SOL-0046, restated): 87 hymns paired by number (basis shown, with each book's name for the god), Mastros's hymn 0 (to Mousaios) unpaired, 25 of her workings attached where the hymn row names a working and its pages lie inside the hymn's. SOL-0083's 11 reprints of Taylor matched by words (82-99%) as relation same_text: Daily practice lists them once (C/DailyPractice.kt Item.sameAs; left out of browsing and sets; the item page says "Listed once" with "Open the original"). C/SourcePairs.kt (tests C/SourcePairsTest.kt), U/OrphicPairScreen.kt ("Pray this" opens the ritual player, "Open in Daily practice"). Reached from the Grimoire tile, a link on the Orphic Hymns list and the palette. Not yet: seen on a phone; other paired texts.
- Guide pages "Psalms: uses from your books" and "Orphic hymns: two translations"; What's new note for 0.98 (versionName still 0.97.0-beta). core/build-assets/core.sqlite and core.sqlite.gzdb were regenerated with the new tables.

### Readings by tradition and Robson's fixed stars (20 Dec 2026, source and tests only; not built, not on a phone)
- Placements in depth: tools/gen_placement_readings.py now reads section astro_readings (entity, placement, reading, page, tradition) of any record; today only ARCHIVE-BOOK-PGM-0024 (Burgoyne, The Light of Egypt I, 1889) has one: 101 of its 154 rows added (placement_reading 2,584 -> 2,685), each tagged with the record's tradition "Hermetic Brotherhood of Luxor, 19th century" and labelled "restated by the reader"; 53 left out (Uranus, Neptune, world ages, marriage, brain, transits). New keys planet:<Planet> ("The nature of Mars") and asc_sign:<Sign> ("Leo rising"); his "rising" and "mid-heaven" go under the 1st and 10th whole-sign places with his label kept. C/PlacementLore.kt traditionGroup/TRADITION_ORDER/Reading.byTradition; A/PlacementLoreTab.kt groups each placement's books by tradition (Hellenistic, medieval, Indian, Renaissance, 19th century, modern, not stated) with a "Show readings from" filter. Tests tools/test_gen_placement_readings.py, C/PlacementLoreTest.kt.
- Fixed stars (Robson, 1923): tools/gen_fixed_stars.py (tests tools/test_gen_fixed_stars.py; build_three.sh after the placement readings) -> tables fixed_star, fixed_star_planet, fixed_star_mansion, fixed_star_constellation, fixed_star_rule from ARCHIVE-BOOK-PDG-0021, made empty while the record does not exist (true on 20 Dec: 0 rows). C/FixedStars.kt (tests C/FixedStarsTest.kt): 1920 positions moved to the date with the app's astronomy engine (ecliptic 1920 -> J2000 equator -> ecliptic of date; proper motion left out; 1920 taken as 1 Jan); conjunctions by longitude only with the star's latitude shown; orb Robson's when his rules give one figure, else 1° labelled the app's default, adjustable (prefs fixed_stars/orb); Moon's mansion by his limits. A/FixedStarsTab.kt: new tab "Fixed stars (Robson)" in the Extended chart (natal, sky now, mansion, all stars with today's place, "hard to read" notes); "no source yet" while empty. The older tab is renamed "Fixed stars (your chart files)".
- Guide pages "Placements in depth: readings by tradition" and "Fixed stars (Robson)"; What's new note for 0.99. core.sqlite and core.sqlite.gzdb regenerated.
- Not yet: Robson's record itself (field shapes beyond the agreed list are guessed in the generator and need a check when it lands); his orbs by magnitude, if he gives several, are shown as text only; no phone check.

### 1.01 (21 Dec 2026, source and tests only; not built, not on a phone)
- Fixed stars: chip "Robson (by magnitude)" in A/FixedStarsTab.kt. tools/gen_fixed_stars.py writes table fixed_star_mag_orb from the record's orb rule (1st 7°30', 2nd 5°30', 3rd 3°40', 4th 1°30'; ARCHIVE-BOOK-PDG-0021, pdf p. 97). C/FixedStars.kt orbByMagnitude, conjunctionsEach (tests C/FixedStarsTest.kt); each hit shows the orb used; half magnitudes, 5th and fainter, and stars with no magnitude keep the default and say so. Choice kept in prefs fixed_stars/orb_by_mag.
- Daily practice: rows with no steps and no words (65 unflagged) now take their content from the field the record used: divine_name_practices "conditions", practices "description", prayers "text" when the reader marked it public domain; long words kept when the item's words_status marks them public domain without an in-copyright part. Items with nothing (2) are left out and counted. New rights values "quoted public domain" and "paraphrase; words public domain" (C/CourseOfPractice.kt, U/DailyPracticeScreen.kt).
- Today: "Continue where you left off" card at the top (last 3 from Recents, tap reopens; hidden when empty). S/TodayScreen.kt ContinueRecents.

## Art skin (21 Dec 2026) — built
Museum works (110, public domain per museum) and plates painted for the app, cut by tools/gen_art_skin.py into ui/src/main/assets/art (manifest.json keeps provenance). ui/ArtSkin.kt: per-tab backdrops (SuiteActivity SuiteApp), header bands (Ui.kt TopBar), gilded nine-slice frames on Section cards and text plates (Ui.kt Section; Frames: Auto/Always/Never), painted plates round the psalm (PsalmsScreen) and Taylor's Orphic hymn (OrphicPairScreen), picture tiles (suite EmblemTile, arcana GrimoireTiles), medallions (moment emblem, PlanetDisc, EmptyEmblem, nav bar), Workshop -> Sacred art gallery (suite ArtGallery.kt). Settings -> Look and feel -> Art skin. Default theme pack Maximal Gold in Hyparxis when none was chosen (core Settings.defaultPack). Test: suite ArtSkinTest.

### Genii, Heptarchia (Easy Enochian), Psalm amulets (21 Dec 2026, source and tests only; not built, not on a phone)
- Genii (Janos, THE-0022): tools/gen_genii.py -> genii.json; core/Genii.kt (5° rule, 20-minute slot by the record's rule and by the printed list, printed date spans with the #62 misprint and the #38/#39 overlap shown, choir); suite/GeniiScreen.kt (Now, Birth from the stored profile, 72-sector wheel, list, page with KJV verse from the Psalter and a side-by-side with The 144). Test C/GeniiTest.kt.
- Heptarchia (Goldsmith, ENO-0008), beside Dee's Compendium card (ENO-0006): tools/gen_heptarchia_book.py -> heptarchia_book.json; core/HeptarchiaBook.kt (King hour = his planet; Prince hour from the book's table, "the book attributes this to Dee; not checked"; the Best/Good/Acceptable/Backup/Emergency ladder); suite/HeptarchiaScreen.kt (who rules now, Kings and Princes, by goal with next windows, nine-phase step player ending with the licence: the book's opening words and pages, plus the app's general Goetia licence). Test C/HeptarchiaBookTest.kt.
- Psalm amulets (Swart Part 2, KAB-0014): tools/gen_psalm_amulet.py -> psalm_amulet.json; core/PsalmAmulet.kt (HebrewCiphers: Atbash, Albam, Achas Beta, Ayak Bachar groups); suite/PsalmAmuletScreen.kt (finder merged with the app's psalm_use rows, labelled by source; per-psalm view; Names and ciphers with letters from the WLC Psalter; Psalm 67 disk rows held by the record, row 3 "needs checking against the page image"; counter). Flagged uses follow RiteFlags. Test C/HebrewCiphersTest.kt.
- Not yet: Workshop tiles and routes (Workshop.kt), build_three.sh generator lines; Guide pages added (U/Guide.kt).
