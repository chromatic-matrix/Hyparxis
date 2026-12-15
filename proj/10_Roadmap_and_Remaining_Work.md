# Magus · Astra Operandi · Arcana Magnum: remaining work and upgrade catalogue

Status on 2026-11-29 14:46 UTC: Magus 1.9.0, Astra Operandi 0.56.0 and Arcana Magnum 0.56.0 (audit: Project doc 20). The build passes 97 of 97 Kotlin unit tests plus the content-DB, HPC and speech-shim checks. The APKs compile and pass static checks. **None of the 2026-11-23 changes has been tried on the phone yet.**

## 0. Done on 2026-11-23 (source + tests + APK; not yet phone-verified)

- **Magus speech fixed in source.** Android's WebView has no speech API, which is why Practice said "speech not available". Magus now speaks through Android's own text-to-speech engine via a bridge; the Practice page is unchanged. Tested in a headless browser against a simulated bridge (lines in order, loops, rate, error and Stop).
- **Goetia seals verified.** All 79 seals were checked by the name printed around each rim and by the spirit heading on the same page; image order was not used. Seven spirits have two seals (A/B). Anomalies kept: plate numbers repeat 45 and skip 46 and 48; seven images are low-resolution; four rim spellings differ from the headings. Record: archive/mining/verification/GOETIA_SEALS_2026-11-23.md and .csv. Each spirit page now shows the rim reading, plate figure and notes.
- **Olympic spirits (Arbatel).** Seven characters cropped from the 1575 printing (facsimile in Peterson's edition), each under the caption naming it, with Turner's 1655 English verbatim. Differences from Rowe's 1999 redraws are recorded (Och, Bethor, Phul). New screen: Arcana, then Grimoire, then Olympic spirits.
- **Enochian alphabet as Dee drew it.** 21 glyphs cut from Dee's table (Sloane MS 3188, fol. 64v, in Peterson's *Mysteriorum Libri Quinque*), with Dee's letter values and his own sound notes. "Later usage" values are kept separate. Names are written in glyphs right to left. The source image is small, so the glyphs are soft.
- **Skinner section D (0.34.0).** 1,616 cells: the 91 parts of the earth, the 30 Aethyrs, the Heptarchy, Dee's Great Table letter by letter (read from cell images), the Tablet of Union, watchtower colours, kings and seniors. 28 of 30 Aethyr totals agree with Dee's sums; the two that don't are logged. There is a new Great Table viewer in Enochian.
- **Hexagram figures (0.35.0).** The owner-reported BRH defect: the printed Golden Dawn hexagrams (lesser forms, planets, Sun) now appear on all 21 hexagram ritual pages.
- **More Skinner and animated hexagrams (0.36.0).** Added: Dee's Sigillum Dei Aemeth tables, and the elements and quarters tables (M51-M69).
  - The Hebrew names were checked against Skinner's own number columns. One conflict is logged: Tharsis.
  - Hexagrams are now drawn and animated from Regardie's tracing rule, with tests, beside the printed figures.
- **Skinner geomancy and tarot (0.38.0).** Each geomancy figure page now opens with Skinner's rows. The four zodiac systems are shown side by side, never merged. Each tarot card page shows Skinner's design, Golden Dawn titles and emblem sets.
- **Behenian stars and decan lore (0.40.0).**
  - Astra has a new Behenian stars screen: live places from the dated 2021 positions plus precession, the planets on each star now, and the Moon's next passage. Agrippa and Jackson are shown side by side.
  - Under the Sun's decan, Astra now shows Skinner's rulers, images, Egyptian names, gods and angels, followed by the Picatrix faces.
- **Prayers, Sigillum, pantheons (0.42.0).** Astra Today links the day ruler's Picatrix prayer. Arcana Enochian shows the Sigillum Dei Aemeth with Skinner's ring tables. Every Tree of Life page lists Skinner's gods for that Sephirah or path, across 36 pantheons.
- **More Skinner (0.43-0.45).** Added:
  - Hebrew and Greek columns read from page images and checked against Skinner's own transliterations and numbers;
  - his isopsephy list in the Greek tab;
  - the Kabbalah heavens, earths, hells and qliphoth tables on the Tree pages.
- **Materia and natural magic (0.46.0).** New Materia screen: incenses with their plant sources, the Albertus Magnus plants, and a toxicity warning. Tree pages now also show the animals, plants, stones and perfumes for each Sephirah and path.
- **Grades, I Ching and Angelical (0.47-0.50).**
  - Tree pages now show Skinner's grades and passwords.
  - New I Ching screen: three-coin cast, checked against Skinner's table of 64 hexagrams.
  - Enochian now carries Leitch's letter values, letter-name pronunciations and pronunciation rules, plus a searchable Angelical word list. Leitch's and Skinner's spellings of the Parts of the Earth differ in 14 places; both printings were checked on the page images.
- **Body zones, GD Journal, Case (0.51-0.53).**
  - Tree pages show Skinner's parts of the body, chakras and parts of the soul (labelled not medical).
  - Tarot and geomancy pages carry the Golden Dawn Journal I readings; 11 of its divination rites are in the ritual list.
  - Trump pages carry Paul Foster Case's readings and symbol list, with the 2009 tableau page kept apart. Strength and Judgement now match across all sources.
- **Your prompts in the apps (0.54.0).** Your Hermetic Tarot, Tarot + Astrology, Planetary Solomonic and Dream prompts are built in: a reading, a ritual or a dream can be copied or shared to an AI app as your prompt plus the app's own data in the prompt's input format. New Dream journal. McCarthy's spreads and card readings added. All 44 prompts are digested (register: Project doc 14).
- **Nebula glass theme (0.55.0).** Frosted panels over a drifting nebula; colours follow the planetary hour, shift toward the next hour's planet, and are pearled with your Lumiere Celestial paints. Seven title typefaces; motion can be still or off. Needs a look on your phone.
- **Seal gallery, runes and the living Tree (0.56-0.57).** 277 printed figures as glowing plates; a Runes module (Elder and Younger Futhark wheels, casting, writing; Skinner first, then Thorsson); the Lightning Flash and the Serpent of Wisdom animated on the Tree of Life.
- **Build hygiene.** APK names and release checks now follow the Gradle version, and older APKs move to ship/apk/previous.

## 1. Honest state of the mining

| Measure | Count |
|---|---|
| Items inventoried | 1,713 (1,126 books, 554 personal files and charts, 33 project and upload files) |
| Full text extracted and searchable | about 1,000 |
| Deep-mined into structured app data (rituals, tables, practices, meanings) | about 49 sources |
| Waiting for OCR (scanned, no text layer) | 74 |
| Images and charts waiting for visual review | 65 |
| Unreadable | 7 |
| Excluded on your instruction | 1 (Bardon, *Evocation*) |
| Held unopened on your instruction | 3 |
| Duplicate copies | 250 |

**Why deep mining is slow.** Each book must be read page by page by a reader agent. The reader paraphrases what is in copyright and records real page numbers, and each record is then validated and linked into the app.

**Rate on your plan.** Allow about 2–4 books per 5-hour usage window. In practice the weekly limit is the binding constraint.

**What is worth mining.** Not all 1,126 books need deep mining. About 150–200 high-priority titles carry most of the practical value: Golden Dawn and Thelema, Agrippa, Picatrix, the grimoires, PGM, Enochian, traditional astrology, tarot, geomancy and alchemy. The rest are already searchable as full text.

**Estimate.** The priority set needs about 40–60 more working sessions. At one or two sessions a day, that is about 4–8 weeks. The other 74 books need OCR, which is roughly 2 sessions once the OCR tools run on your laptop. The 65 images need visual review, roughly 3–4 sessions.

## 2. Wanted from you (each one unlocks content)

- **Godfrey Dowson, *Hermetic Tarot* booklet.** Gives Dowson's own notes for every card. Until then, the Golden Dawn tab uses Book T, the text his deck illustrates.
- **Crowley, *The Book of Thoth*, or DuQuette's *Understanding Aleister Crowley's Thoth Tarot*.** Gives Thoth meanings; only the card titles are in the app now.
- **The full *Tarot of the Golden Serpent* guide, if the artist publishes it.**
- **Device feedback on 0.24.0.** Please check the Moon and Elect fixes, the chart wheel, Year ahead, pentacles, kamea, the tarot gallery and the booklet viewer.

## 3. Upgrade catalogue (prioritised)

### A. Release engineering and trust

These come first because everything else depends on them.

1. **A real signing key**, so updates install over each other without uninstalling and your data survives.
2. **One encrypted backup and restore** covering all three apps: journal, settings and trackers. Encryption uses the Android Keystore.
3. **A crash log screen** in each app with a "copy report" button, so device failures reach me with the stack trace.
4. **Instrumented UI tests** on an emulator once the laptop is set up, covering the Moon, Elect, Tarot and Settings screens.
5. **Accessibility:** TalkBack labels, a dynamic-type check, contrast checks and a reduced-motion switch.

### B. Arcana Magnum

1. **Interactive Tree of Life.** Tap a sephirah or path to see its 777 row, letter, trump (with the Golden Serpent image), colours in all four scales, and Greer's path-working notes. This is in progress: the reader is mining Greer now.
2. **Tarot:**
   - spread designer and spread library (Book T opening of the key, Waite's Celtic method, three-card, year spread);
   - Book T dignity calculator for neighbouring cards;
   - reading history with statistics;
   - card-of-the-day widget showing the image.
3. **Ritual quality queue:** 94 rituals still lack structured steps and 53 lack a source.
4. **Timed ritual player:** a step-by-step view with timer, haptic cues and screen-on mode.
5. **Hexagram figures (BRH how-to defect, owner-reported), and Spirit pentagrams,** once both are verified against the source page images. Next after the Skinner D/Enochian pass.
6. **Sigil studio:** freehand and kamea traces, a rose-cross sigil wheel, and SVG export.
7. **Enochian tablets viewer:** grids with cell coordinates and review flags. The alphabet glyphs are done (2026-11-23); next come Skinner's D tables and the tablets from ENO-0015 and ENO-0022.
8. **Comparative correspondence view.** It will use explicit relation types (claimed as, corresponds to, analogous to, textual variant) and will never merge two different things into one.
9. **Materia: historical botanical and mineral notes,** with safety and toxicity warnings and no medical claims. First version done (0.46.0); stones and metals next.

### C. Astra Operandi

1. **Fixed stars:** Behenian stars with their stones, herbs and sigils (Agrippa); conjunctions to natal points; and parans.
2. **Solar return and lunar return charts.**
3. **Chart studio:**
   - house systems (Whole Sign, Placidus, Regiomontanus), each method named on screen;
   - sidereal option, following your stated preferences;
   - aspect patterns.
4. **Lunar mansions,** with a choice of the 28-mansion scheme.
5. **Election report export:** reasons each moment was accepted or rejected, as PDF and ICS.
6. **Animated sky timeline scrubber.**
7. **Eclipse visibility** for your location.

### D. Magus

1. **Learning paths with prerequisites,** covering Golden Dawn grades, Bardon steps and Abramelin. The cycle-checking idea comes from the Confluence X bundle.
2. **Practice log with measurements:** duration, state ratings and charts.
3. **Spaced-repetition flashcards** generated from the app's own data: Hebrew letters, 777 rows, tarot attributions and planetary hours.
4. **Shared encrypted journal across all three apps.**

### E. Look and feel (all apps)

1. **Typography:** a serif display face for titles, with a choice of fonts in Settings, using bundled open-licence fonts only.
2. **Themes:**
   - day-ruler colour themes, already started;
   - "Temple" dark, "Parchment" light and high-contrast;
   - a density setting.
3. **Motion:** card-flip and fade transitions, a glowing planetary-hour ring and a subtle starfield, all respecting reduced motion.
4. **Home-screen widgets:** a tarot card of the day, a Moon phase graphic and a planetary hour ring.

### F. Later, on the laptop

1. **Desktop companion and sync:** an optional, user-owned sync.
2. **Local AI research assistant** (Ollama), searching your library with citations only to real pages.
3. **3D library and Akashic hall,** with a text fallback.

## 4. How many passes

- **App features in sections A–E:** about 25–35 sessions of one testable slice each.
- **Mining of the priority set:** about 40–60 sessions, which can run in parallel with app work while usage allows.
- **Total:** realistically 2–3 months of steady sessions on your current plan. With the laptop set up (OCR, emulator tests and a local model for bulk reading), the mining could go about twice as fast.

## 5. Archive audit findings (Grand Confluence Omega, 1,447 files, read in full 2026-11-23)

Full digest: claude/omni-archive/13_Grand_Confluence_Archive_Digest.md. What it changes:

- **Priorities:** root CLAUDE.md (2026-11-23) governs. Widgets are optional. Resume the last verified unfinished task. Skinner is the default where a verified entry exists.
- **Owner-reported defects:**
  - Magus speech: fixed in source in 1.9.0; needs a phone check.
  - Arcana BRH how-to for the hexagrams: printed figures added in 0.35.0, animated tracing in 0.36.0; needs a phone check.
- **Decision log (conflicts kept, not merged):**
  - **House system:** the latest owner statements govern (whole sign plus side-by-side systems). The old "Placidus main" line is stale.
  - **Shem angels:** Golden Dawn count from 0° Leo is the owner's choice; Skinner's 0° Aries count is shown as a variant.
  - **Abramelin edition:** Mathers in the tracker vs Dehn in the legacy plan. These are different regimens, so dates don't transfer.
  - **Bardon:** *Evocation* must be filtered from any imported reading list.
  - **True Lilith:** the 3°41′ vs 22°11′ Aries discrepancy is unresolved, and its sources are absent.
- **Reusable, queued for import (each with a source check):**
  - 7 planet and 36 decan notes;
  - practice_content.json;
  - the 52-week curriculum;
  - Ritual Library Batch 1, a candidate source for the 7 empty rituals;
  - Anki decks, as a dedup source for flashcards;
  - validation.json, as regression fixtures;
  - Confluence's pure-Kotlin modules (SM-2, shuffle, relation types).
- **Needs your yes first:**
  - 67 legacy guided-audio MP3s (Piper "Ryan" voice; the licence is unchecked);
  - bundling any of the 207 pool images (about 40 are stock or marketplace).
- **Not imported:** the 89 calendars (40,186 events, many repeated). Astra regenerates what matters live.
- **Personal charts found:** mostly non-Western screenshots (BaZi, Vedic, Tibetan, Dreamspell, Gene Keys), plus a whole-sign natal report. They are queued for visual mining into private notes only.

## 6. Next, in order (no choice needed)

1. Visuals, continued: Seal gallery done in 0.56.0 (277 printed figures, Glow or Ink); next animated Tree of Life and planetary wheels in the nebula style; sound and haptics on tracing; "open my own copy at this page" for every record (your PDFs on the phone, nothing copied into the app).
2. Reader queue, one book at a time: NOR-0008 Thorsson Futhark (running; Elder runes), then the other rune books (NOR-0026, NOR-0020, NOR-0018/19); SOL-0024 Geosophia II paused (you stopped it; say if you want it back); NOR-0017 runes, DIV-0034 Greer, GDQ-0282, REF-0010, GDQ-0337. Each record is validated, cross-checked against Skinner, and linked into the app.
3. Remaining Skinner work (SOURCE_SECTION_STATUS.json): script columns read from page images (G12, G28 Rudd's Enochian, T13-T28, K Hebrew, O8/O9/O11, Z5/Z10); K95/K100/K103; N4/N15/N17/N19; Y2; sections B C E F I J Q U V W.
4. Enochian: compare the Great Table with the ENO-0015 watchtowers cell by cell, with review flags.
5. Behenian star characters, from an edition that prints them.
6. ("Path Order (key column)" checked 2026-11-29: real data, kept.) The 7 empty catalogue rituals after a source check.
7. From your prompts (Project doc 14): confidence/evidence labels on records and screens; Magus operation log in your Materia Magic schema; names-to-vibrate table; altar/materia inventory tiers; cross-checks of the tables inside the prompts.
8. Waiting on you: phone checks of 0.34-0.55 (including how the new theme looks); legacy audio (67 MP3s) and pool images decisions.
