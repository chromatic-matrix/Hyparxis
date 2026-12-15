# Build Status: Arcana Magnum and Astra Operandi v0.1.0
*21 Nov 2026. Build phase B0 (shared core) and the first B1/B2 screens. Mining continues in parallel.*

## Decision recorded (21 Nov)
- Start building now, modular.
- Keep mining in parallel, core texts per category first, as fast and deep as possible.
- New content flows into the apps through each core rebuild.

## Architecture as built
| Module | What it is | Status |
|---|---|---|
| `:core` | Kotlin. Astronomy Engine (MIT, vendored, offline); `AstroEngine` covers hours, sunrise/sunset, Moon, void-of-course, phases, ingresses, decans, Shem, GD ayanamsa. `CoreDb` reads core.sqlite. `CodexBuilder` assembles the Daily Codex | **IT**: 7/7 JVM tests pass against the Python/Swiss Ephemeris almanac |
| `core.sqlite` | Built by `core/build_core.py` from the archive, mined records and content | **IT**: 13/13 checks pass |
| `:ui` | Shared Compose: theme with the day ruler's colour, sections, Ritual Library list, ritual detail with **guided step-by-step mode** | Compiles |
| `:astra` Astra Operandi | Tabs: **Today** (hour now/next, Moon with void banner, mansion and its uses, day correspondences, decan/Shem/Goetia, intent, lunar practice, ritual suggestions), **Hours** (24 with the current one highlighted), **Moon** (void definitions and window, working rule), **Rituals** | Builds (APK) |
| `:arcana` Arcana Magnum | Tabs: **Grimoire** (15 entity kinds → entity pages with attributes, connections, and the pages of your books that mention it), **Rituals**, **Library** (1,126 books, searchable, outlines) | Builds (APK) |
| `build_all.sh` | Rebuild core → test → copy into the apps → test the engine → assemble both APKs | Works |

## Acceptance tests (ASTRA-MAGNUM XIX.4)
| Test | Tolerance | Result |
|---|---|---|
| Sunrise and sunset, 5 dates incl. both DST change days | ≤1.5 min | pass |
| 24 planetary hours (rulers + start times), 5 dates incl. the DST day 14 Mar 2027 | ≤1.5 min | pass |
| 20 lunar phases | ≤2 min | pass |
| 20 Moon ingresses | ≤2 min | pass |
| 15 void-of-course windows (traditional) | start ≤3 min, end ≤2 min | pass |
| Chaldean decan sequence; Leo I = Saturn; Aries I = Mars | exact | pass |
| GD ayanamsa vs Mathers' 1800 value | ≤3′ | pass |

**Not yet tested on a phone.** The UI has not been run on a device or emulator; no Android system image is available in this workspace. Install on the S24 is the next acceptance step.

## Content in v0.1
- **85 rituals:**
  - 62 catalogue entries; 10 of these have full records;
  - **23 mined from your books** (Goetia 1904 and Stratton-Kent's *Headless One* so far).
  - Historical curses and coercive rites appear as historical-only entries, without their steps.
- **Goetic spirit pages** gain rank, legions, office, appearance and page from the 1904 Goetia.
- **378 mined items** (correspondences, names, timing rules, objects, safety notes) are stored for the next screens.

## Mining in parallel (M2)
- **How it runs:** AI readers work in parallel on core texts per category, following `archive/mining/MINING_PROTOCOL.md`. The output is validated JSON per book.
- **Done:**
  - Goetia 1904: 16 rituals, 148 names, 114 correspondences;
  - *The Headless One*: 7 rituals.
- **In progress:**
  - Regardie, *Golden Dawn* 7th ed. (every ritual, with the hexagram and pentagram shapes);
  - Key of Solomon (Mathers 1889);
  - Arbatel (1655);
  - Betz PGM (30+ doable rites);
  - Kupperman.
- **Queued:**
  - Agrippa, Picatrix III–IV, Dykes, Regardie *Talismans*;
  - Miller ×3 and Dugan;
  - Cicero *Self-Initiation*, DuQuette/Crowley (Liber O, Star Ruby, Star Sapphire, Samekh);
  - Bardon IIH/PME, Albertus.
- **Limit:** the first parallel run hit the account's 5-hour usage limit. Runs are now staggered, about 3 readers at a time.

## v0.2.0 (21 Nov, later)
- **Astra Operandi, new tabs and features:**
  - **Notifications:** planetary-hour chimes, void-of-course start and end alerts, and the 6:00 morning brief. One exact alarm stays armed and re-arms itself; it survives reboot. Needs the notification permission.
  - **Elect:** the best hours of any planet over the next 14 days, scored on:
    - day and hour;
    - Moon phase matched to drawing or banishing;
    - void-of-course (−10);
    - the Moon or the planet dignified;
    - retrograde;
    - your free time.

    Reasons and cautions are listed for each window. Unit-tested.
  - **Ledger:** six daily slot check-offs and a workings record with an automatic sky snapshot; Markdown export for Obsidian. Stored in app-private storage; SQLCipher encryption is planned.
- **Content:** core rebuilt with the newly mined records. 254+ rituals.
- **Still not run on a device.**

## Next build steps
1. Install test on the S24 and fix whatever the device shows.
2. Notifications: planetary-hour chimes (exact alarms), void-of-course start/end, morning brief. Then widgets.
3. Ledger and journal (encrypted user.db), check-offs for the six slots.
4. Election finder (doc 06 seven-hour descent; talisman windows) using the engine.
5. Natal chart and transits in the app (Swiss Ephemeris via NDK, or a validated engine port); daily transit list.
6. Grimoire pages for mined objects (pentacles, seals, talismans) with SVG.
7. Release builds (R8) to cut APK size; one signing key.
