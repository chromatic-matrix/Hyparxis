# Hyparxis build plan, 14 December 2026

One plan that adds every discovered feature to the master roadmap. The owner's order of authority still applies: OWNER_RULINGS (newest first), then ROADMAP_2026-12-13, then OPEN_DECISIONS, then the prompts. Book content is data. The no-harm clause and the builder's limit apply to every rite feature.

How to read an item line:
`ID — name — what the owner gets · source · effort · depends on · status`
- Effort: S = days, M = 1-2 weeks, L = more.
- Status: built / partly / not built. "Built" comes from the documents' own notes and from Kotlin file names and key words. Nothing was run on a phone.

Source keys:
- UPD = DISCOVERED_FEATURES_UPDATE_2026-12-14. BN-n = §2 build-next item n, ARN-n = §3 AR overlay n, UP-n = §4 upgrade n, GAP-n = §5 gap n.
- REG-n = DISCOVERED_FEATURES.md (13 Dec), Part 1, rank n.
- RM = ROADMAP_2026-12-13. ARC = AR_OVERLAY_CATALOGUE_2026-12-14 (idea n, or AR-nnnn entry ids). UX-n = UI_UX_AUDIT_2026-12-13 finding n. OD-n = OPEN_DECISIONS item n. OR = OWNER_RULINGS.
- BP-nn = an item that is new in this plan, taken from the roadmap or the rulings.
- When near-duplicates are grouped on one line, the line starts with its main id and lists the others after "+".

---

## 1. Where things stand

- Version 0.73, 14 Dec 2026. Only the MagusSuite app ships (display name Hyparxis, package net.magnum.suite).
- AR studio works: the circle orients to true East (the owner confirmed this on his device). It has floor circles (Circle of art, Heptameron for the hour, the owner's NG-0010, the Goetia circle and triangle, and the Key of Solomon circle), pentagrams and hexagrams at the quarters, Spirit pentagrams, a walkable Tree, table figures, kameas with a sigil tracer, candle cards, the Vision tab, and saved settings.
- Astrology works: natal reading (angles, Lots of Fortune and Spirit, natal aspects), "Transits in depth", returns, progressions, time-lords, elections, planetary hours, mansions, decans, and iCal export.
- Help works: the command palette, the How-to guide and the first-run tour are in the code. "Ask your books" answers with citations.
- Unverified on the phone: the compass sign for every layer, picture orientation, transparency, and that the pentagram sits at East when the owner faces East. Every check so far is a maths test or a reading of SceneView's source.
- Open crash: com.google.ar.core FatalException from Session.update on the owner's Samsung S24 (Android 17). The 0.73 log shows it with nothing placed ("just opened", native heap 231 MB), so the overlays and their memory are not the cause; the guard kept the app running. 0.74 answers it three ways: the ARCore client moves from 1.48 (built for Android 15) to 1.58 (built for Android 17); a fault no longer restarts by itself and its report now carries ARCore's own log lines from the phone; and Compass AR draws the same overlays from the camera and compass with no ARCore at all. Ask the owner for the "AR fault report".
- Mining continues alongside the building: about 130 of 1,079 books recorded (RM Phase 1); SOL-0043 is complete.
- From the 13 Dec register, 10 of the top 60 appear built and 50 are partly built or not built. From the 14 Dec update, 82 items are planned below.

---

## 2. Order of work

### Alongside every phase: mining, storage, safety of data
Goal: the material and the owner's data keep growing and stay safe while features are built.
- BP-01 — Continue the mining queue in order — every book recorded with pages · RM Phase 1 · L · — · partly
- BP-02 — Redo the work lost on 13 Dec (REF-0010/0011/0009 completeness passes, SOL-0046, SOL-0091, SOL-0041, PGM-0004) — records whole again · RM Phase 1 · M · — · not built
- BP-03 — Completeness pass over records that still hold "withheld" steps — full steps with hazard flags and substitutes · RM Phase 1, OR 13 Dec · M · — · not built
- BP-04 — Re-mine the owner's uploads and the .md exports in Drive — his own files fully used · RM Phase 1 (added) · M · — · not built
- BP-05 — Mine every astrology book and the owner's own charts (private, in the app only) — astrology grounded in his library · RM 14 Dec, OR 14 Dec · L · — · not built
- BP-06 — Locate the 496 spoken-word locators that are still unplaced — the app opens his book at the right page · RM Ritual completeness · M · OD-13 · partly
- BP-07 — Backups to Drive in parts under 3.5 MB, plus a weekly restore drill — any round can be rebuilt from Drive · RM Standing rules · S · — · partly
- BP-08 — Phone-side export of journals and settings to Drive — his data never depends on the workspace · RM Also to do · S · — · partly (Backup.kt, DataBackup.kt)

### Phase 1 — Stability and device fit (first)
Goal: the app and the AR studio run without faults on the owner's S24 and stay smooth.
- BP-10 — Find and fix the ARCore FatalException — the AR studio stops closing · RM AR 0.72 · M · the owner's AR fault report from 0.74 · partly (guard, memory cuts, ARCore 1.58 client, on-phone log capture)
- BP-14 — Compass AR: circles, quarter figures, visions and the Tree over the plain camera from the compass alone, with counted steps for walking — overlays that no ARCore fault can stop · 0.74 · M · — · built (0.74; table and candle figures still to add)
- BP-15 — On-device AI through AICore: choose Gemini Nano 4 Full or Fast (preview) or the stable model for "Ask your books" and, later, "Ask the app" · owner 14 Dec · S · — · built (0.74)
- BP-11 — S24 performance budget: texture and memory ceilings per layer, heat and battery steps, frame time measured on the device — smooth AR and screens · RM AR 0.72 · M · BP-10 · partly (Adaptive.kt, 120 MB LRU)
- BP-12 — First-device checklist: compass sign per layer, picture orientation, transparency, pentagram at East — confirmed behaviour, not inferred · RM AR 0.71 · S · BP-10 · partly (East confirmed)
- BP-13 — Restore the APK build after the 13 Dec loss — builds again · RM Also to do · S · — · built (0.52 rebuilt 13 Dec)
- UX-4 — Cosmos codex loop has no error guard — one engine error no longer freezes the screen · UX-4 · S · — · not built
- UX-52 — One ErrorNote with cause and retry, sent to the crash log, instead of 213 silent failures — "failed" is no longer mistaken for "nothing today" · UX-52 · M · — · not built
- UX-20 — Figure search off the main thread, plus UX-21 progress per search section — no jank, no false "nothing found" · UX-20, UX-21 · S · — · partly (some search on IO)
- UX-14 — "Best rites now" refreshes with the hour — the advice is current · UX-14 · S · — · not built
- UX-51 — Use the chosen place's time zone everywhere — Today and the Grimoire agree when he travels · UX-51 · S · — · not built
- UX-3 — Today error state with retry, plus UX-6 theme-freezing aliases removed · UX-3, UX-6 · S · — · built (seen in code)

### Phase 2 — AR overlays (owner priority, OR 14 Dec)
Goal: many more circles, figures and tools in the AR studio, all drawn from the books and legible at true scale.
- BP-20 — Circle companion guide: what each inscription says, how to use and consecrate the circle, the chalk-line advice; zoom for anything hard to read — understanding in the studio · OR 14 Dec · M · — · partly (chalk line in guide)
- BP-21 — Fill the screen and project onto surfaces and objects — overlays at their full effect · OR 14 Dec (visions) · M · BP-11 · partly
- BN-11 — Circle gallery with triangle and vessel placement (40 circles by source and purpose) + UP-13 (triangle 2 ft off, 3 ft across, as a layer) + ARC idea 2 + ARN-1 (Triangle of Art, PGM-0013 ar#8) — any book's circle and triangle in place · UPD §2 #11, §4 #13, §3 #1 · M · BP-23 for unread pages · partly (Goetia circle and triangle in 0.73)
- UP-5 — Heptameron circle: outer-angle names, four pentagons, seasonal band, ratio drawing + ARC idea 1 (triple circle filled by hour and day) + ARN-20 (Demon King in the east) — a complete Heptameron circle for any date · UPD §4 #5, §3 #20 · M · — · partly
- BP-22 — Abramelin, Enochian and Honorius circles + ARC AR-6214, AR-6219 (Honorius circles, words ready) + AR-6220 (Shield of Solomon) + AR-6224 (AGLA seal) — more grimoire circles · RM 0.73 Next, ARC Ready 5-8 · M · BP-23 · not built
- BP-23 — Read the pages for the 126 catalogued circles that lack exact words — drawable circles without guessing · RM AR Next, ARC "Needs the page re-read" · L · — · not built
- ARN-2 — Four-quarter vowel square + ARN-3 (four Demon King figures) + ARC idea 3 — the PGM vowel rite in the room · UPD §3 #2-3 · M · — · not built
- ARN-4 — Byzantine circle 1 (boy-skryer pentagram), with ARN-5 (circle 2, braziers) and ARN-6 (circle 3, censers) — three Hygromanteia circles · UPD §3 #4-6 · M · — · not built
- ARN-7 — Key of Solomon three-ring circle and Maphteah circle — the variant beside the 0.73 Key circle · UPD §3 #7 · S · ring text page read · not built
- ARN-8 — Ouroboros circle with a rigid second snake · UPD §3 #8 · S · — · not built
- ARN-9 — Brass vessel with the Seal of Solomon, standing where the triangle would · UPD §3 #9 · S · the 72 names · not built
- ARN-10 — Hygromanteia circle with bottle, coin, magnet, candles and oath book + ARN-11 (treasure circle with exit route) · UPD §3 #10-11 · M · — · not built
- ARN-12 — Tripod shrine + ARN-13 (Table of Evocation on the table) — Graeco-Egyptian altar set-ups · UPD §3 #12-13 · M · — · not built
- ARN-14 — Magician figure with sword and wand + ARN-15 (garments and crown with names) — life-size around the operator · UPD §3 #14-15 · M · BP-24 · not built
- ARN-16 — Solomon's ring bezels and Goetia disk at face height + ARN-17 (Hygromanteia lamen, 24 seals) + ARN-18 (Secret Seal over a bottle) + ARN-19 (Ouroboros phylactery) — small held and table figures · UPD §3 #16-19 · M · — · not built
- BP-24 — God-forms and visions as standing figures (484 catalogued visions) — beings stand in the room · RM AR Next · L · Phase 5 BP-50 · partly (Vision tab: three rites)
- BP-25 — Occlusion by real objects (depth API) — figures sit behind real furniture · RM AR Next · M · BP-10 (depth was turned off to lighten the session) · not built
- BP-26 — Save a laid-out temple and restore it — set up once, return each time · RM AR Next · M · — · not built
- BP-27 — AR recording of a rite — a record of the working · RM AR Next · M · BP-11 · not built
- BP-28 — Animated flame by shader material — living candles · RM AR Next · S · Phase 5 BP-52 · partly (three-drawing flicker)
- BP-29 — Tree of Life journeys: Path of Tau to Peh, Daleth, into Chesed, Middle Pillar (ARC idea 10); deities, angels and spirits met inside each Sephirah — the walkable Tree becomes a pathworking · RM AR, ARC idea 10 · L · — · partly (Tree, trump door, names round the operator)
- ARC-4 — Four flaming pentagrams by element with archangel stations (AR-7758 to AR-7761, words ready) — element-specific invoking rites in AR · ARC idea 4, Ready 1-4 · S · — · partly (lesser/greater/supreme and names built)
- ARC-5 — Lesser and Greater Hexagram, unicursal with ARARITA · ARC idea 5 · S · — · partly (hexagrams by planet built)
- ARC-6 — Kamea on the table with name tracer · ARC idea 6 · — · — · built (0.72-0.73)
- ARC-7 — Seal-of-the-day and talisman charging bench (seven day seals, Olympic seals, 44 pentacles, Picatrix images) + ARC Ready 9-40 (32 table figures with exact words: seals, pentacles, kameot, pterygomas, veves) · ARC idea 7, Ready 9-40 · M · BN-15 · partly (plates as table figures)
- ARC-8 — Candle-dressing and layout guide (five tapers in a pentagram, four quarter candles, carving steps) · ARC idea 8 · S · — · partly (candle guide cards)
- ARC-9 — Black mirror, lamp and bowl divination set-ups + UP-10 (Scrying: bowl set-up by kind of being, lamp run-sheet, skryer and scribe drills) · ARC idea 9, UPD §4 #10 · M · — · not built
- BP-2A — Overlay hints from the books: Oriens, Meridies, Occidens, Septentrio on the circle; 2 ft by 1 ft altar with 6 ft clear; Great Bear gate pointer; astral temple officer plan · UPD §3 hints (SOL-0042#2, SOL-0079#5, PGM-0007#3, SOL-0077#5) · S · — · not built
- BP-2B — The owner's own circle designs from Drive as more textures · RM AR1 · S · Drive audit · partly (NG-0010 built)

### Phase 3 — Astrology depth and elections (owner priority, OR 14 Dec: all four)
Goal: astrology that is complete and explains itself, and that times every rite and talisman from his own chart and from each book's rules.
- BP-30 — Extended chart as a full reading: every placement, aspect, house, lot, dignity and time-lord period, with its magical correspondences and practice use — a reading of his own chart · RM 14 Dec morning · L · BP-05 · partly (natal reading 0.73)
- BP-31 — Daily transits with practice meaning and timing · RM 14 Dec, OR 14 Dec · M · — · built (0.73 Transits in depth; extend with BP-05 material)
- BN-2 — Per-rite election finder from each book's own rule + GAP-4 + UP-9 (Moon-sign filter, 14 days x 3 sessions, waxing/waning filter) + BP-32 (ritual timing that uses every personal factor, and "better now", RM owner list 1) — "may I do this now, and when next" · UPD §2 #2, §5 #4, §4 #9 · M · — · partly (RitualTiming.kt, Elections.kt)
- BP-33 — Window finder over days, weeks and months for any rite, talisman or goal, with .ics export that carries the reasons · RM 1A, owner list 2 · M · BN-2 · partly (iCal export exists)
- BP-34 — Self-explaining score with weights the owner can tune per tradition · RM 1A · S · OD-10 · partly (reasons shown)
- BP-35 — Rule test suite: worked examples from the books reproduced by the engine · RM 1A (added) · M · — · not built
- BP-36 — Ephemeris at Swiss-Ephemeris level, with Lilith variants, asteroids, and fixed stars with precession · RM 1A · M · — · partly
- BP-37 — Traditional apparatus still missing: hayz, besiegement, the several void-of-course definitions · RM 1A · M · — · partly
- BP-38 — Solar arc directions; Davison and composite charts · RM owner list 3 · S · — · partly (SolarArc.kt, AstroToolkit)
- BP-39 — Distributions through the bounds; dodecatemoria · RM owner list 4 · M · — · not built
- BP-3A — Draconic chart and heliocentric layers · RM owner list 5 · S · — · not built (heliocentric only in 3D)
- BP-3B — Astrocartography, relocation, local space · RM owner list 6 · L · — · partly (relocation in AstroTools)
- BP-3C — Aspectarian and a monthly and annual astro-calendar with an iCal planner · RM owner list 7 · M · — · partly (Year.kt)
- REG-1 — Mansion-aware image election (Moon-in-mansion gate, per-book images and gates) · REG #1 · M · — · partly (MansionElection.kt)
- REG-2 — Picatrix petition-to-planet election (Warnock/Greer) · REG #2 · M · BN-2 · partly (Petition.kt)
- REG-3 — Behenian fixed-star ring and seal maker, four recensions side by side · REG #3 · M · — · partly (Behenian.kt)
- REG-4 — Decan talisman composer · REG #4 · M · — · partly (DecanElection.kt)
- REG-6 — Thabit/Agrippa image election with commanding and obedient signs · REG #6 · M · — · partly (ImageMagic.kt)
- REG-12 — Grimoire hour tables per source (angel of the hour now, each source's hour length) — 7 restating rows of UPD folded in here · REG #12, UPD §1 · M · — · partly (Hours.kt)
- REG-13 — Goetia/Theurgia binding-time filter ("who may be called now") · REG #13 · S · — · not built
- REG-23 — Bardon zone-spirit lookup (360 degrees) · REG #23 · M · — · not built
- REG-34 — Planetary-condition assessor (George tables) · REG #34 · L · — · partly (Condition.kt)
- REG-35 — Frankland forecasting set (Age Point, Point of Life) · REG #35 · M · — · not built
- REG-36 — Esoteric rulers and rays · REG #36 · M · — · partly (ChartLore mentions)
- REG-37 — Runic astrology and rune lots · REG #37 · M · — · partly (ChartLore mentions)
- REG-38 — Critical-days calculator · REG #38 · S · — · not built
- REG-39 — Arabic Parts with each source's formulas beside the Hellenistic lots · REG #39 · S · — · partly (Lots.kt)
- BN-26 — Folk-feast calendar overlay (St John's eve, 26 September, eves of saints, sign ingresses) · UPD §2 #26 · S · — · not built
- BN-17 — Book of Gates night watch + GAP-7 (night hours outside the Heptameron: Venus night hours, 11 pm-2 am vigils) — the night hours in full · UPD §2 #17, §5 #7 · S · — · not built
- BN-16 — Egyptian lunar ritual year + UP-7 (festival, auspice and "no magic" marks, Table 11, lunar-day gods) + UP-8 (Great Recitation evenings for the beloved dead) + REG-49 (Egyptian festival and day-quality calendar) · UPD §2 #16, §4 #7-8, REG #49 · M · OD-19 answered (Heka first) · partly (EgyptianDay.kt)

### Phase 4 — Navigation, organisation and help (owner priority, OR 14 Dec)
Goal: one clear way around the app, with help exactly where understanding is hard.
- BP-40 — One route model with a back stack for every area + UX-1 (Cosmos flag chain) + UX-2 (four navigation systems) — Back always goes back, and deep links keep their place · UX-1, UX-2, OR 14 Dec · L · — · not built
- BP-41 — Task-based areas: Now, Practice, Study, Library · OR 14 Dec · M · BP-40 · not built (areas are still Today, Cosmos, Grimoire, Workshop, Archive)
- BP-42 — Living map of knowledge · OR 14 Dec, RM 0.73 Next · L · BP-40 · not built
- BP-43 — Context links everywhere (each name, planet and rite links to its pages) · OR 14 Dec · M · BP-40 · partly
- BP-44 — Command palette · OR 14 Dec · — · — · built (Palette.kt)
- BP-45 — "Ask the app" (beyond Ask your books: questions about the app itself and its data) · OR 14 Dec, RM 0.73 Next · M · — · partly (AskScreen)
- BP-46 — "?" only where understanding is hard: missing context, difficult explanations, pronunciation · OR 14 Dec · M · — · not built
- BP-47 — How-to guide and first-run tour + UX-53 (first-run place, birth data, theme, notifications) · OR 14 Dec, UX-53 · — · — · built (Guide.kt; confirm the tour covers UX-53)
- UX-50 — Explain notifications before asking for the permission · UX-50 · S · — · not built
- UX-8 — Merge the duplicated tools: one home each, with links elsewhere (audit section b) + UX-26, UX-27, UX-28, UX-45, UX-47 (Grimoire and Cosmos "Today" repeats, two finders, Library and Notes tabs, Magus legacy tile) · UX-8 · M · BP-40 · not built
- UX-46 — One SkyDial engine with skins in place of five instruments · UX-46 · L · — · not built
- UX-10 — Today: one Moon and one Day folio + UX-11 (how-to text behind a chip) · UX-10, UX-11 · S · — · not built
- UX-9 — Today chapter strip · UX-9 · — · — · built
- UX-24 — Compact grid and filter for the Workshop and Archive doors + UX-23 (app-icon chooser moves to Settings) · UX-24, UX-23 · S · — · not built
- UX-55 — Settings in six rooms + UX-56 (one Appearance room with a live preview) · UX-55, UX-56 · M · — · not built
- UX-7 — One backup section · UX-7 · — · — · built (one BackupSection seen)
- UX-35 — Ritual detail: sticky action bar and section index, with source folded + UX-37 (one Begin button) + UX-38 (swipe between steps, keep-screen-on, night large type) · UX-35, UX-37, UX-38 · M · — · partly (player keeps the screen on)
- UX-16 — Chapter strip at 48 dp, scrollable on Cosmos + UX-15 (bar labels 12-13 sp) + UX-17 (double padding) + UX-18 (dead Search chip) · UX-15 to UX-18 · S · — · not built
- UX-54 — Shared empty state · UX-54 · S · — · not built
- BP-48 — Newest Jetpack Compose and Android tools; stronger code and design · RM 14 Dec morning · L · BP-10 (AR library compatibility) · not built
- BN-30 — Source-type guard: fiction and game books kept out of correspondence lookups, with a misfile detector at ingest + GAP-12 · UPD §2 #30, §5 #12 · S · OD-20 · not built

### Phase 5 — Visual upgrade (owner ruling: ultra high end)
Goal: every visualisation and posture is shown as it is seen in the mind, in a single consistent and legible look.
- BP-50 — Visions V2: a scene grammar mined from the 9,073 rituals (799 visualisation, 597 posture), so each rite gets its own scene · RM Visions V2 · L · BP-01 · not built
- BP-51 — Hand-made scenes: LIRP, BRH/LRH, Rose Cross, Opening by Watchtower, Pillars, Vibratory Formula, Assumption of God-forms, Middle Pillar circulation, elemental and planetary invocations, Bornless, Heptameron circle · RM Visions V2 · L · — · not built (V1 done: QC, Middle Pillar, LBRP)
- BP-52 — Visions V3: AGSL glow, bloom, flame and nebula; side and three-quarter views; telesmatic archangel figures; animated tracing in the air · RM Visions V3 · L · — · partly (ShaderNebula, GpuEffects)
- UP-12 — Pose library: dua, nis, henu, and the heptagram vowel stations + GAP-9 (tap-a-part body maps for gods and currents) · UPD §4 #12, §5 #9 · M · BP-52 · not built
- UX-31 — Palette tokens Warn, Caution, Pass, Paper, Hairline + UX-29, UX-30, UX-32, UX-33, UX-34 (hard-coded accents, papers, Brass, figure label colours) — every screen follows the theme · UX-29 to UX-34 · M · — · not built
- UX-43 — Caption style at 12.5 sp in place of 179 uses of 11 sp + UX-12, UX-22, UX-25, UX-36 (other small text) · UX-12, 22, 25, 36, 43 · S · — · not built
- UX-44 — HowToNote: first sentence shown, "more" to expand, for 16 walls of text · UX-44 · S · — · not built
- UX-48 — One HallHeader with the calligraphic band + UX-49 (sacred calligraphy beyond two screens) · UX-48, UX-49 · M · — · not built
- UX-5 — Enochian Great Table on a zoomable canvas · UX-5 · S · — · not built
- UX-39 — Accessibility: semantics for the Tree, chart wheel, I Ching, runes, dossier, astrolabe + UX-40, UX-41, UX-42, UX-19 (voice-search icon) · UX-19, 39-42 · M · — · not built
- UX-13 — Search icon content description · UX-13 · — · — · built (palette button labelled)

### Phase 6 — Practice tools from the books (highest value, then by effort)
Goal: the app supports a working from planning to aftercare, with every hazard shown at the step where it occurs.
- BN-1 — Liber Resh sun-station reminders (facing, adoration, god-form, sign) · UPD §2 #1 (SOL-0077#3) · S · — · not built
- BN-6 — Step-level hazard and substitute badges, with a safe-mode switch + GAP-1 + UP-20 (Spellbook recipe classes with a consent warning) — the danger shown where it occurs · UPD §2 #6, §5 #1, §4 #20 · M · OD-4 · partly (Herbal toxicity, baneful category)
- BN-7 — Aftercare and rest-timer guard + GAP-2 · UPD §2 #7, §5 #2 · S · — · not built
- BN-3 — Back-planner from an elected date + GAP-5 + REG-24 (Solomonic purification countdown) — purification, fasts and sessions counted back · UPD §2 #3, §5 #5, REG #24 · M · BN-2 · not built
- BN-5 — More long-operation templates + UP-3 (missed-day reset, fast-day rule, Cyprian start ambiguity) + REG-9 (course engine) + REG-10 (Abramelin six-moon planner) · UPD §2 #5, §4 #3, REG #9-10 · M · OD-18 · partly (LongOperation.kt, 6 templates)
- GAP-3 — Dismissal library: licences to depart offered, not only checked · UPD §5 #3 · S · — · not built
- BN-20 — Rite-frame auditor and invocation composer + UP-15 (completeness checks for oath, confession, intermediary, sacrament) · UPD §2 #20, §4 #15 · S · — · partly (RitualCompleteness.kt)
- BN-14 — Spirit-working ledger + GAP-6 + UP-16 (Goetia bond variants, revealing/treasure filter) · UPD §2 #14, §5 #6, §4 #16 · M · — · not built
- GAP-8 — Tool inventory with consecration and rest tracker · UPD §5 #8 · M · BN-7 · not built
- UP-1 — Practice log: sealed intent page, comparisons at a day, week and month, 48-hour follow-up, repetition plan · UPD §4 #1 · S · — · partly
- UP-2 — Ritual player: breath presets and silence timers, seven-circuit counter, seal timer · UPD §4 #2 · S · — · partly
- BN-21 — Spirit-session script player with role tracks (conjuror, skryer, scribe, guard) · UPD §2 #21 · L · UP-2 · partly (RitualPlayer.kt)
- BN-13 — Planetary Gate rites with a seal-contemplation timer · UPD §2 #13 · S · UP-2 · partly
- BN-15 — Planetary talisman and ring workshop with the next qualifying moment · UPD §2 #15 · M · BN-2 · partly (Talisman.kt)
- REG-25 — Key of Solomon pentacle atlas (44) + REG-26 (seal catalogue with a "usable now" filter) · REG #25-26 · M · BN-15 · partly (FigureAtlas, SealGallery)
- REG-32 — Z2 talisman consecration scripts (Sun, Venus, Jupiter) · REG #32 · M · UP-2 · not built
- REG-31 — Elemental pentagram ritual player with compass facing and tracing · REG #31 · M · ARC-4 · partly
- BN-25 — Goal triage and goal-stack planner + REG-42 (statement-of-intent and spell-planning wizard) · UPD §2 #25, REG #42 · S · — · partly (IntentStudio)
- REG-43 — Sigil method workshop with step display · REG #43 · M · — · partly (StatementSigil)
- REG-41 — Servitor builder · REG #41 · M · REG-43 · not built
- REG-44 — Fumigation and perfume composer + UP-11 (Kyphi versions, gnome perfumes, Olympic perfumes with substitutes, PGM code names) · REG #44, UPD §4 #11 · M · GAP-8 · partly (Materia.kt)
- REG-45 — Herb and spell finder with safety grid · REG #45 · L · BN-6 · partly (Herbal, Spellbook)
- BN-19 — Lucid-dream and incubation routine with dream journal + REG-47 · UPD §2 #19, REG #47 · S · — · not built
- REG-30 — Dhikr counter and daily wird builder · REG #30 · M · — · partly (Recitation)
- REG-27 — Psalm magic finder · REG #27 · M · — · partly (PsalmUses.kt)
- BN-18 — Orphic hymn edition comparison and incense totals + UP-19 (incense line, substitute and closing petition per hymn) + REG-28 (Orphic liturgy and all-night sequence) · UPD §2 #18, §4 #19, REG #28 · S · OD-3, OD-14 · partly (Florilegium)
- REG-48 — Hermetic prayer clock and orientation · REG #48 · M · — · not built
- REG-60 — Weekly pathworking planner on the Tree · REG #60 · S · BP-29 · not built
- UP-4 — Olympic: provinces, legions, hierarchy, the 182/196 discrepancy + REG-40 (Olympic spirit workbench) · UPD §4 #4, REG #40 · M · — · partly (OlympicTime.kt)
- BN-12 — Four Kings and Bishops compass, forty winds, direction hierarchy · UPD §2 #12 · M · — · not built
- BN-27 — Evil-eye, house and storm protection, Havdalah player, incantation analyser + GAP-10 · UPD §2 #27, §5 #10 · M · — · partly (Praesidium)
- UP-17 — Prompt-as-ritual and few-shot builders; rhyme-scheme checker · UPD §4 #17 · S · — · partly (PromptPack)
- BP-60 — Ritual completeness everywhere: full instructions, every divine name with pronunciation and meaning, and the reasons for each act · RM Ritual completeness · L · BP-03 · partly

### Phase 7 — Divination (RM Phase 1B)
Goal: real divination on the device, grounded in the books and his own record.
- BP-70 — Randomness worthy of divination: hardware random source plus the querent's entropy; real shuffle, cut and rotation · RM 1B · M · — · partly (Casting.kt)
- BP-71 — Ritual frame: opening, question, significator, book methods, closing · RM 1B · M · — · partly (OpeningKey built)
- BP-72 — Decks as separate layers (GD, Thoth, Marseille, RWS, Golden Serpent, Etteilla), meanings from the books with pages and his notes first + REG-20 (Thoth card dossier and decan clock) · RM 1B, REG #20 · L · — · partly (Decks, Dossier, ThothCourts)
- BP-73 — Sky of the moment shown with each reading; spreads from every book; journal with outcomes and an accuracy record · RM 1B · M · — · partly (TarotSky, Spreads, DivinationJournal)
- UP-18 — Tarot session: three-pass card notebook with timed gaze · UPD §4 #18 · S · — · not built
- BP-74 — Runes, Lenormand, bibliomancy over his library on the same randomness core · RM 1B (added) · M · BP-70 · partly (runes)

### Phase 8 — Study, traditions and reference
Goal: the wider corpus becomes study tools, each with sources and pages, and traditions are kept separate and never merged.
- BN-4 — Raziel 72-angel paths: images, power search, request composer + REG-14 (Shem x Goetia pair atlas and calendar) · UPD §2 #4, REG #14 · M · OD-6, OD-7 · partly (Shem.kt, The144.kt)
- BN-8 — Cross-source planetary table comparator, with disagreements flagged · UPD §2 #8 · M · — · partly (Tongues.kt)
- BN-9 — Name-number toolkit additions + REG-59 (Hebrew practical-Kabbalah toolkit) · UPD §2 #9, REG #59 · S · OD-16 · partly (Lang, LangTools)
- BN-10 — Qabalah study cards: seven heavens and palaces, Metatron, Four Worlds, El Adon, breastplate stones · UPD §2 #10 · S · — · partly
- UP-14 — Study decks: Great Litany forms, god-forms, angel image order, quarter names, numbers and colours + REG-54 (correspondence flash-card generator, Anki export) · UPD §4 #14, REG #54 · M · — · partly (Study.kt)
- UP-6 — SquareCheck: each book's printed square beside the classical one + REG-7 (kamea library, specific squares, variants) · UPD §4 #6, REG #7 · M · — · partly
- REG-8 — Arabic letter-square lab (wafq, taksir) · REG #8 · L · UP-6 · partly (BuniSquares)
- REG-11 — Abramelin word-square finder (255 squares, corrections) · REG #11 · M · — · not built
- REG-16 — Sigillum Dei Aemeth generator · REG #16 · L · — · partly (drawing in Languages)
- REG-17 — Enochian Calls player and aethyr lookup · REG #17 · M · — · partly (LanguagesMore)
- BN-24 — PGM formulary toolkit + REG-29 (voces magicae index) · UPD §2 #24, REG #29 · M · OD-17 · partly (Workbench voces)
- BN-22 — Egyptian rite builders (general ritual, Opening of the Mouth, Great Litany, Heka player) · UPD §2 #22 · L · UP-2 · partly
- BN-23 — Egyptian deity cards, sau amulet catalogue, offering lookup + GAP-11 (Egyptian part) · UPD §2 #23, §5 #11 · M · — · not built
- BN-29 — Jinn and Arabic-formula study suite + GAP-11 (jinn part) · UPD §2 #29, §5 #11 · M · — · not built
- BN-28 — Qliphothic gate and demon lookup, gateway builder, chant counter · UPD §2 #28 · M · — · partly (Portals mention)
- REG-46 — Spagyric harvest and lab companion · REG #46 · M · — · not built
- REG-51 — Constitution-of-man comparator · REG #51 · S · — · not built
- REG-53 — 777 / 776 1/2 key-scale engine · REG #53 · M · — · partly (Skinner, BookTables)
- REG-56 — Steganographia message encoder (a study of secret writing) · REG #56 · M · — · not built
- REG-57 — Daoist hand-seal and star-step trainer · REG #57 · M · — · not built
- REG-58 — Personal Angel set calculator and 52-week programme (private profile only) · REG #58 · M · — · not built
- BP-80 — Wider knowledge tied to practice: NLP, neurosculpting, autosuggestion, dream work, Jungian psychology, philosophy, mythology, with sources and epistemic labels · RM 13 Dec evening · L · — · partly

### Phase 9 — Finalisation (RM Phases 2-4)
Goal: everything is checked, polished and decided, and the owner's quiz answers are applied.
- BP-90 — Exhaustive audit: every record, rule and screen checked against its source, plus code review, tests, performance, accessibility, security and privacy, and rights · RM Phase 2 · L · BP-01 · not built
- BP-91 — Check on the device that the register items found built really are built: REG-5, 15, 18, 19, 21, 22, 33, 50, 52, 55 · REG #5, 15, 18, 19, 21, 22, 33, 50, 52, 55 · S · — · built (from file names)
- BP-92 — Polish and final sacred decoration: calligraphy, micrography, illumination · RM Phase 3 · L · Phase 5 · not built
- BP-93 — Final audit and the Finalisation Quiz: every open decision as multiple choice, with the builder's recommendation marked; then apply the answers · RM Phase 4 · L · BP-90 · not built

---

## 3. Needs the owner (open decisions that block items)

- OD-1 — Goetia conjurations of SOL-0086 (pdf 88-101): own-words with page locators, or keep trying verbatim? (blocks BP-03)
- OD-2 — Queue Geosophia Volume II? (BP-01)
- OD-3 — Mine a public-domain Greek Orphic text and Taylor's translation? (BN-18)
- OD-4 — Keyword-derived hazard tags on about 1,400 spells: check each in the audit, or keep them advisory? (BN-6)
- OD-5 — Luminarium prayers: identify the translations and record them verbatim if public domain? (BP-03)
- OD-6 — Ten Goetia spirits differ between Spartacus and Mathers: which version first? (BN-4, BN-14)
- OD-7 — Confirm Purcel/Procell = 49 Crocell (the builder's identification)? (BN-4)
- OD-8 — Four corrupt files (khemetic, Akenu curriculum, goetic, Damon Brand): re-upload or take from Drive? (BP-01)
- OD-9 — Re-read the Orphic ikon pages, the PGM VII symbols and the Demeter sigil from the PDF? (BN-18)
- OD-10 — Timing weights: keep them fixed, or tune them per tradition? (BP-34)
- OD-11 — Convert and mine the Tarot .mobi files (Blair-Hunt, Winters)? (BP-72)
- OD-12 — Cyprian star degrees: table or prose first? (BN-2, REG-3)
- OD-13 — In-copyright spoken words: open his book at the page, or let him paste or photograph the passage? (BP-06, BP-60)
- OD-14 — Upload a public-domain Greek Orphic edition (Abel or Quandt)? (BN-18)
- OD-15 — Claves Spirituum: keep it as private paraphrase, or leave it out? (BN-14, BN-21, BN-3)
- OD-16 — Claves Spirituum Hebrew, Appendix 5 Latin and Appendix 4 gematria: re-read them from page images? (BN-9)
- OD-17 — Is there an index of magical words, or a volume II, for PGM-0010? (BN-24)
- OD-18 — Cyprian novena: start on 18 September, or on the Monday before it? (BN-5)
- OD-20 — SOL-0056 (a game supplement): drop it, or keep it marked as fiction? (BN-30)
- BP-OD1 — Confirm or strike the roadmap's "(added)" items: weekly restore drill, re-mining the uploads, the rule test suite, other divination methods. (BP-04, BP-07, BP-35, BP-74)
- BP-OD2 — Trip Reports and Plant Medicine stay unopened unless you name them: open them for the Drive audit? (BP-01)

---

## 4. Not planned, and why

- Preparations meant to poison or injure a person: named, flagged, with page and purpose; method and doses are not transcribed (builder's limit, OR 13 Dec).
- Harmful-image and injury passages (GDQ-0422, PLM-0027, SOL-0063, CHA-0002): name, page, purpose and hazard flag only (REG notes).
- UPD §3 rows that were not taken: ar#16 (beggar statue), ar#19 (Pitys images), ar#21 (bottle seal, a duplicate of ar#12).
- Birth-time rectification and sensitivity tools: dropped on 13 Dec because the birth time is exact (RM owner list 8).
- 90° dial, harmonic charts beyond the existing note, and commercial-style horoscope texts: out of scope unless asked (RM).
- Verbatim transcription of in-copyright spoken passages by the builder (RM, OD-13 open).
- Automatic or scheduled continuation of work: the owner ruled against it (OR 13 Dec).
- Separate Arcana, Astra and Magus apps: dropped for the Suite (OR 7 Dec). The Filament 3D armillary: removed (OR 8 Dec).
- SOL-0056 content in correspondence lookups: excluded as game material (OD-20, BN-30).

---

## 5. Count check

| Source | Items in source | In this plan | Where |
|---|---:|---:|---|
| UPD §2 build-next | 30 | 30 | BN-1 to BN-30 (Phases 3, 4, 6, 8) |
| UPD §3 AR overlays | 20 | 20 | ARN-1 to ARN-20 (Phase 2) |
| UPD §4 upgrades | 20 | 20 | UP-1 to UP-20 (Phases 2, 3, 5-8) |
| UPD §5 gaps | 12 | 12 | GAP-1 to GAP-12 (grouped with their features) |
| REG Part 1 top 60 | 60 | 60 | 50 partly or not built (Phases 3, 6, 7, 8) + 10 found built (BP-91) |
| ARC ten overlay ideas | 10 | 10 | ideas 1-10 (Phase 2) |
| ARC "Ready to draw now" top 40 | 40 | 40 | AR-7758 to AR-7761 (ARC-4), 4 floor circles (BP-22), 32 table figures (ARC-7) |
| UX findings | 56 | 56 | Phases 1, 4, 5 |
| OPEN_DECISIONS | 20 | 20 | 19 open in section 3; OD-19 answered (cited at BN-16) |
| New BP items from RM and OR | — | 62 | BP-01 to BP-93, BP-2A, 2B, 3A-3C, and BP-OD1, OD2 |

Unique feature lines in phases 1-9: Phase 1: 10; Phase 2: 29; Phase 3: 30; Phase 4: 21; Phase 5: 11; Phase 6: 33; Phase 7: 6; Phase 8: 22; Phase 9: 4; alongside: 8 (174 lines).
