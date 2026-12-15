# Daily Codex: Spec, What Exists Now, and the Full Feature Register
*21 Nov 2026. Turns the "everything aligned every day" request into a buildable spec. Builds on 03 and 04, Magus Plan v5, the OMNI-ANDROID catalogue (05) and the register (11). Birth data is not stored here.*

## 1. The organising idea
**One daily object, the Daily Codex**, is computed every morning from four inputs:
1. **The sky now:** transits, Moon, hours, stars, eclipses.
2. **Your natal chart, read as active:** progressions, solar arc, solar return, profection, firdaria, and transits to natal points.
3. **Your plan:** grade, sphere week, reading phase, goals, money rules.
4. **The correspondence core:** planet, decan, Shem, Goetia, Olympic, Sephirah/Qliphah, tarot, rune, materia.

**Every app surface reads that object.** This includes the widget, daily brief, calendar, rite composer, tutor, servitor, habit tracker and Ledger. That keeps everything aligned without duplicated logic (finding F-01 in the OMNI-ANDROID audit).

**Every element carries three layers:**
- **What:** the fact.
- **Why it matters for you:** your natal placement and today's contact with it.
- **What to do:** step-by-step, with the time slot.

Explanations are labelled by type: tradition, scholarship, your experience, or calculation.

## 2. What exists now (built 21 Nov, in the almanac workbook and the calendars)
| Element | Status |
|---|---|
| Moon: phases, the two-week half, void-of-course (traditional and modern), mansion (tropical and GD sidereal) with Agrippa's uses (paraphrased, with page refs), eclipses | ✅ |
| Planetary day and hours, filtered by your free windows and by void-of-course time | ✅ |
| Daily transits: mundane aspects, transits to your chart, ingresses, stations; major and minor aspects; Behenian stars and Fomalhaut | ✅ |
| Progressions (secondary progressed Sun, Moon, Mercury, Venus, Mars; solar-arc Asc and MC; progressed lunar phase) and their exact aspects | ✅ |
| Solar return 2027 (time, Asc, MC); profection year lord; firdaria | ✅ |
| Sun's decan, decan tarot card, Shem angel of the day (GD count), Goetic day/night pair, Olympic spirit, intelligence and spirit, Sephirah plus qliphothic shadow (vice to watch / virtue to practise), the planet's trump, rune half-month | ✅ |
| Six time slots per day: waking, morning rite, midday, afternoon, evening, bedtime. Each draws on your existing content library: prayers, mantras, mudras, body work, listening lane, shadow question, journal, self-hypnosis | ✅ |
| Statement of intent written from the day ruler's natal sign and house, the houses it rules, and today's transits to it | ✅ (template) |
| New Moon and Full Moon rituals each month, set to the house the lunation falls in for you, its ruler, the mansion and any contacts with your chart, with step-by-step instructions | ✅ |
| Library concordance: every angel, spirit, name, mansion, star, sephirah and material, linked to the pages of your uploaded books that mention it | ✅ (name match; reading in context pending) |

## 3. Gaps that need the app (and an AI model)
These parts need generation, interaction or on-device data:
- **Written interpretation in depth.** Each day, the LLM writes what every active factor means for you.
  - It works over your chart, the Daily Codex object and the book concordance.
  - It cites archive ID and page, and must not cite books that haven't been mined.
- **Prayers, orations, invocations, spells and sigil phrasing composed per day.**
  - Built from your chart, goals and the day's factors.
  - Each draft is checked against the correspondence core.
  - Divine names come only from the core, never invented.
- **Daily tarot and rune draws.** These are interactive draws, in addition to the correspondence cards above. Each draw is stored in the Ledger for review against outcomes.
- **Election finder, ranked with reasons.** For example: the next Jupiter talisman window in your free time, waxing, not void, Jupiter angular in Regiomontanus, Moon applying.
- **Extra bodies and techniques:**
  - comets (MPC elements fetched on the device);
  - extra asteroids: Psyche, Eros, Hekate (100), Lilith (1181), Sappho, Isis, Osiris, Apollo, Hermes;
  - parans and star rising/culmination times;
  - transits to the draconic and GD-sidereal natal positions;
  - lunar and planetary returns.

## 4. Feature register: new items (D-series, continuing register 11)
**Priorities:**
- **P0** = foundation
- **P1** = high value, build first
- **P2** = strategic
- **P3** = experimental

### D-A Forecast engine
| ID | Feature | P |
|---|---|---|
| DA1 | Daily Codex object (JSON) generated on the device each morning; same schema as the workbook | P0 |
| DA2 | All chart types each day: transits, secondary progressions, solar arc, profections, firdaria, zodiacal releasing (Fortune and Spirit), solar/lunar returns, draconic, GD sidereal | P1 |
| DA3 | Aspect settings: majors + minors; adjustable orbs; applying/separating; aspects in latitude (declination parallels) | P1 |
| DA4 | Stations, ingresses, eclipses, eclipse-point triggers, cazimi and combust windows, planets out of bounds | P1 |
| DA5 | Star layer: Behenian + royal stars; parans; heliacal risings; star talisman windows | P2 |
| DA6 | Extra bodies: comets via MPC, chosen asteroids, hypothetical points (Vertex, East Point, Arabic parts library) | P2 |
| DA7 | Election finder with scoring and reasons; "next good window" for each working type | P1 |
| DA8 | Horary module (Regiomontanus, Lilly considerations, receptions) | P2 |
| DA9 | Mundane layer: ingress charts, lunation charts, great conjunctions | P3 |

### D-B Daily practice and teaching
| ID | Feature | P |
|---|---|---|
| DB1 | Six-slot day, editable: waking, morning, midday, afternoon, evening, bedtime, each with exact words to say | P1 |
| DB2 | Thaumaturgy track: money and road opening, candle, sigil, talisman, amulet; lunar-phase rules enforced | P1 |
| DB3 | Theurgy / high magick track: Heptameron, Orphic hymns, the Golden Dawn grades, the sphere cycle, Ars Notoria by Moon phase, the Iamblichean ascent | P1 |
| DB4 | Tree of Life work: Sephirah of the day, path of the week, pathworking scripts, rising on the planes | P1 |
| DB5 | Qliphothic / shadow work: the day's qliphah as the shadow lens (vice to watch, virtue to practise), journaling prompts, banishing afterward; with safety rails (grounding, LBRP, stop rules) | P2 |
| DB6 | Spirit pages: archangels, angels, Olympic spirits, intelligences and spirits, 72 Shem, 72 Goetia, Enochian names, gods and goddesses, elementals. Each with offices, seals, correspondences and your library pages (concordance) | P1 |
| DB7 | Sigil workshop: Agrippa kamea traces, rose-cross sigils, Spare method; charging guidance by hour and phase | P1 |
| DB8 | Talisman and amulet designer: election, materials, metal and colour, consecration script, Ledger entry | P1 |
| DB9 | Candle and incense planner: daily incense, candle colour and count, anointing oil (with safe dilution) | P1 |
| DB10 | Tutor mode: daily lesson from the reading phase; quizzes; spaced repetition; teach-back | P1 |
| DB11 | Curriculum view: grade timeline, reading path, sphere cycle, Abramelin countdown | P1 |
| DB12 | Monthly New and Full Moon rituals, set to your houses; quarterly equinox/solstice rites; solar-return rite | P1 |

### D-C Mind, subconscious and reprogramming
| ID | Feature | P |
|---|---|---|
| DC1 | Statement-of-intent composer from chart + goal + day | P1 |
| DC2 | Affirmation and autosuggestion sets by slot (Coué on waking, bedtime suggestion) | P1 |
| DC3 | Self-hypnosis scripts, recorded in your own voice (REAPER) with a binaural/planetary drone option | P2 |
| DC4 | NLP tools already in the library: anchors, swish, reframes, future pacing; WOOP and implementation intentions | P2 |
| DC5 | Visualisation trainer (Bardon Steps 1–2 progression; telesmatic images) | P1 |

### D-D Body and energy
| ID | Feature | P |
|---|---|---|
| DD1 | Daily body slot by planet: breath, qigong, tai chi, yoga, strength, standing meditation | P1 |
| DD2 | Spine-safe program respected throughout (your Plan v5 phases and your PT's limits); martial arts only after clearance | P0 |
| DD3 | Energy practices: Middle Pillar, circulation, elemental breaths, pranayama, mudras | P1 |

### D-E Materia: herbs, foods, teas, incense
| ID | Feature | P |
|---|---|---|
| DE1 | Daily planetary foods (vegetarian), teas, herbs, superfoods; Ayurvedic and Galenic qualities as traditional lenses | P1 |
| DE2 | Materia magica: herb, stone, metal and incense pages with planetary rulership and sources | P1 |
| DE3 | Supplements, vitamins, minerals and nootropics shown as information with an interaction checker. Anything you take alongside medication gets a pharmacist check first | P2 |
| DE4 | Legal sacred plants: traditional use, legal status (US/Florida), cautions. No dosing protocols | P3 |

### D-F Records, AI and second brain
| ID | Feature | P |
|---|---|---|
| DF1 | Ledger: every working with election data, the sky snapshot, intent and outcome; analytics later | P0 |
| DF2 | Habit tracker tied to the six slots; streaks; "minimum version" rule (QC + LBRP) | P1 |
| DF3 | Digital grimoire / Book of Shadows: your rituals, versions and results | P1 |
| DF4 | AI tutor and servitor: a local model (Gemma) plus a cloud option. Answers come from your library via the FTS index, with page citations. A defined persona, scope and sealing/closing ritual, which you configure | P1 |
| DF5 | Second brain: Obsidian export of every Codex day and every Ledger entry | P1 |
| DF6 | Voice mode for the bus and dish-room: the Codex read aloud; hands-free logging | P1 |

### D-G Interface and customisation
| ID | Feature | P |
|---|---|---|
| DG1 | Today screen: one card per slot, current-hour ring, Moon dial, void banner, next-good-window chip | P1 |
| DG2 | Home-screen widgets: hour, Moon, today's angel, next ritual | P1 |
| DG3 | Live Updates during a rite: steps, timer, vibration counts | P1 |
| DG4 | Themes per planet and day (King/Queen scale colours); seals and kameas as SVG; Hebrew/Enochian/Theban fonts | P2 |
| DG5 | Settings: zodiac, house systems per technique, orbs, void rule, minor aspects on/off, tradition layers (GD default, Thelemic, traditional), free windows, notification quiet hours | P0 |
| DG6 | Explain-this: long-press any factor for its meaning for you, sources and what to do | P1 |
| DG7 | Accessibility: large type, read-aloud, offline-first | P1 |
| DG8 | 3D modules later: Tree of Life explorer, sky dome, temple/library (OccultAtlas, Akashic Library) | P3 |

## 5. Rules carried into every feature
- Correspondence ≠ identity.
- Tradition layers stay separate.
- Sources are cited by archive ID and page.
- No claims from unmined books.
- Magick and your direct experiences are treated as real.
- Health: plain cautions where they matter, no lecturing.
- Privacy: everything runs on the device by default.
- Ask before big builds.
