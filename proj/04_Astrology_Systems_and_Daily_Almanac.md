# Which Astrology Systems to Use, and the Daily Almanac
*21 Nov 2026. Builds on 03_Astrology_Engine_Settings.md. Birth data is deliberately not stored here.*

## 1. The short answer: layers with fixed jobs, not a vote
- Use several systems, but give each one **a job decided before you cast**.
- Don't cast one question in five systems and keep whichever answer you like. That is confirmation bias in astrological form.
- Demetra George makes exactly this point. Different house systems can give "yes" and "no" to the same horary question, so the practitioner should use the system that belongs to the method in use: Regiomontanus for Lilly, Alcabitius for medieval work, Whole Sign for Hellenistic work (*Ancient Astrology in Theory and Practice*, ARCHIVE-BOOK-PLM-0007, p. 38). *VERIFIED FROM UPLOADED SOURCE.*
- Comparison across systems still has a place: as **study and record-keeping**. Note in the Ledger which layer described events better over months.

## 2. Houses: Whole Sign + Regiomontanus is the historically grounded pair
- **Whole Sign gives the topics.** It answers "which area of life", and drives profections, lots and zodiacal releasing. Your sense that Whole Sign fits you matches Hellenistic practice. Valens works his example charts in Whole Sign throughout (Brennan, *Hellenistic Astrology*, ARCHIVE-BOOK-AST-0018, p. 415).
- **A quadrant overlay gives dynamic strength.** It answers "is this planet busy, angular, strong".
  - Valens introduces a quadrant (Porphyry) division only for that purpose, in the length-of-life technique, then goes back to Whole Sign (Brennan, p. 415).
  - George describes the same split: Whole Sign for topics; equal or quadrant houses for timing and dynamic strength (PLM-0007, p. 36).
  - *VERIFIED FROM UPLOADED SOURCES.*
- **Why Regiomontanus rather than Topocentric for the overlay:**
  - Regiomontanus is the house system of the medieval and Renaissance magical and horary tradition (Lilly).
  - Topocentric (Polich-Page) is a 20th-century system.
  - In your chart, Topocentric cusps are within about 2′ of Placidus, so it adds almost nothing as a third opinion.
  - *TECHNICAL INFERENCE + calculation.*

  Topocentric and Placidus stay available as comparison columns.

**Roles by use:**

| Use | Zodiac | Houses | Notes |
|---|---|---|---|
| Natal identity, life topics | Tropical | **Whole Sign** | Regiomontanus overlay for angularity and strength |
| Profections, lots, zodiacal releasing, firdaria | Tropical | **Whole Sign** | Hellenistic and Persian methods |
| Horary | Tropical | **Regiomontanus only** | Decide before casting; no system-shopping |
| Elections, talismans, amulets, consecrations | Tropical | **Regiomontanus** for the significator's angularity; Whole Sign for topic rulership | Plus Moon condition, hour, void-of-course check, fixed stars, mansion |
| Primary directions | Tropical | Regiomontanus (or Placidus, labelled) | |
| Transits and daily forecast | Tropical | Natal Whole Sign for meaning; Regiomontanus for angle hits | |
| Golden Dawn Tarot decans, Shem degrees, GD esoteric astrology | **GD sidereal (Regulus = 0° Leo)** | — | The inner-order system (see 03) |
| Lunar mansions | Tropical by default; sidereal option | — | Agrippa says the mansions are "fixed in the eighth sphere" (PLM-0040, p. 391) |
| Star magic (Behenian talismans, parans) | Any | — | Star contacts are identical in every zodiac |
| Draconic | Draconic (node = 0° Aries) | Whole Sign | Reflective "soul" layer only |

## 3. Sidereal, honestly
- **There is no single "ceremonial sidereal".** Mathers' Regulus system is the one with real ceremonial pedigree (see 03). It is an inner-order teaching, and Regardie doubted it.
- **For a Western sidereal natal chart,** Fagan-Bradley is the standard. Lahiri belongs to Jyotish practice, not ceremonial practice.
- **For star work, no ayanamsa is needed.** Use the stars directly: conjunctions, risings and culminations.

## 4. Draconic
- A full-text search of the uploaded library finds **no draconic-chart technique**. It finds only the nodes, the geomantic figures Caput and Cauda Draconis, and the draconic month (George, p. 98).
- The draconic chart (node = 0° Aries) is a 20th-century development. *Label: from general knowledge, not verified in the uploads.*
- Use it as a contemplative layer: compare draconic positions with tropical ones, without driving elections.

## 5. The daily almanac (built 21 Nov 2026)
**Generator:** workspace `almanac/` (engine.py → events.py → build.py → out.py / xl.py).
- **Method:** Swiss Ephemeris files, an hourly grid, and exact refinement by bisection.
- **Range:** 23 Nov 2026 – 31 Dec 2027, the home place time.

**What it computes:**
- **The Moon:**
  - 8 lunar phases;
  - Moon sign ingresses;
  - lunar mansions (tropical, with the GD sidereal mansion shown alongside);
  - void-of-course windows (traditional rule as the warning; the modern start time also given);
  - eclipses.
- **Planets and other bodies:**
  - ingresses and stations for Sun–Pluto, Chiron, Ceres, Pallas, Juno, Vesta, the true node and true Lilith.
- **Aspects:**
  - mundane aspects, major and minor (30°, 45°, 72°, 135°, 144°, 150°);
  - Moon aspects;
  - transits to the natal chart (21 points).
- **Fixed stars:** conjunctions of the planets with the 15 Behenian stars plus Fomalhaut.
- **Planetary hours, per day:**
  - flagged against his free windows and against void-of-course time;
  - only hours in a free window and not void are offered for workings.

**Curriculum alignment, per day** (from Magus Plan v5 and the v4 reading list):
- the re-entry week or the 7-week sphere week (the sphere cycle is assumed to keep repeating through 2027);
- milestones: motto 20 Jan, Neophyte 26 Jan, Zelator 21 Dec 2027;
- the reading phase: 1 Foundations, 2 Jupiter year, 3 Stars & theurgy (phase boundaries approximate);
- the profection year lord and the firdaria period;
- the day's correspondences: colour, incense, candle, divine name, archangel, angel, Orphic hymn, psalm, study, food, intent and affirmation;
- the lunar-phase practice: new, waxing, full, waning or dark, with its practice, mantra and what to avoid;
- the drawing/money rule: waxing half only, never void, in a proper hour.

**Outputs (private files, not in the Project):**
- Daily Almanac workbook: Daily, Planetary hours, All events, Ephemeris, Natal reference (with draconic) and Reading path 1–3 tabs.
  - 131 of the 415 phase 1–3 reading-list books are matched to uploaded archive IDs. The match is fuzzy title matching, so spot-check it.
- Five ICS calendars:
  1. daily brief, 6:00 AM;
  2. Moon;
  3. transits, major;
  4. transits, minor;
  5. the existing Magus calendars from 19 Nov stay as they are.

**Transiting true Lilith is left out of the calendars.** It swings back and forth daily, so its aspects would flood them. It stays in the workbook, and natal Lilith remains a target for transits.

**Not yet covered:**
- **Comets, and asteroids beyond the main four plus Chiron.** For example Psyche, Eros, Hekate (100) and Lilith (1181).
  - These need ephemeris files or orbital elements the workspace couldn't download today.
  - The Magus app should fetch MPC/JPL elements on the device.
- **Parans (star risings and culminations)** for star talismans.
- **Elections ranked by score.**
- **Transits to the draconic and GD-sidereal natal positions.**
- **Re-running for 2028+.** Rerun `events.py` with a new range.
