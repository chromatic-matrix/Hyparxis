# Where everything is in Hyparxis (version 1.06), 21 December 2026

This is a map of every screen and tool you can reach in the app you have on the phone, worked out from the app's own code (the five-tab bar in `suite/SuiteActivity.kt`, the Workshop and Archive tool lists, the Grimoire's screen list and its hall of tiles in `arcana/MainActivity.kt`, the Cosmos tabs and doors in `astra/MainActivity.kt`, and the command palette in `suite/Palette.kt`). It is not written from memory.

**Status words used below**
- **Seen**: a test screenshot (in `ship/screens`, taken 21 Dec before 1.04) shows it drawn properly.
- **Never seen**: it is built, but no screenshot and no phone report has shown it working.
- **Fault**: there is a known problem; the defect number points to `proj/AUDIT_REGISTER_2026-12-21.md`.

"Version" is the version the roadmap says it arrived in, where the roadmap says so. A dash means the roadmap does not say.

**Why you are not seeing much change.** Most of what arrived in 1.02 to 1.06 is hard to find. It sits behind the eighth to seventeenth Workshop tiles, behind a theme you have to switch on yourself, or behind settings that are off by default. The What's-new box stops at 1.00, so it never told you about 1.01 to 1.06 (defect D-05). Search does not look in Angels, Kemet, Ars Sacra, Daily practice or Psalms (D-04). Only the Plate composer is in the command palette (D-06). The section "New since 0.96" below gives the exact taps for each new thing.

---

## The bottom bar

Five tabs, left to right: **Today · Cosmos · Grimoire · Workshop · Archive**. The Today emblem has a ring that fills as the planetary hour passes. Each tab remembers where you were.

---

## 1. Today

Tap **Today**. One long page, with a strip of chapter chips at the top: Now, Practice, Moon, Day, Hours, Transits, Hymn. Tap a chip to jump to that chapter.

| What you see | How to reach it | What it does | Fed by | Ver. | Status |
|---|---|---|---|---|---|
| Header: hour medallion, "Hour of X", time left, date | top of Today | The present planetary hour over a moving nebula | app's own astronomy | 0.7x | Seen (01_today). On the parchment theme the white title will not be readable (D-11) |
| **AR** button | Today → AR (top right) | Opens the AR studio (see section 7) | | 0.71+ | AR seen in AR test pictures |
| **?** button | Today → ? | The How-to guide | | 0.77 | Never seen. Says nothing about anything from 1.02 to 1.06 (D-05) |
| **⌕** button | Today → ⌕ | Command palette: type a place, an action or a name | | 0.77 | Seen (palette test). Lacks the new tools (D-06) |
| Continue where you left off | under the chapter strip (only shows after you have opened things) | The last three things you opened | your recents | 1.01 | Never seen |
| Observatory dial + **Travel in time** | Today, first big item | Zodiac, planets, houses, hour ring and the Hebrew planet names. Tap a planet for its inspector | astronomy; Liber 777 | 0.7x | Seen (01, 20) |
| Planet inspector | tap a planet, or one of the three medallions | The planet's place now, its roles today, Liber 777 row, and buttons for Its realm, Cosmos, Search the books, Compare every source | Liber 777 (1909) | | Never seen |
| Hour / Moon / Day medallions | under the dial | Hour left, Moon phase and sign, sunrise and sunset | | | Seen |
| Back to where you were | Today → CONTINUE (only after a cold start) | Reopens the area and screen you last had open | kept state | 0.96 | Never seen |
| Recently opened · Favourites | Today → CONTINUE → the two gold words | Your last 20 opened items; everything you starred | | 0.97 | Favourites shot failed (D-41) |
| Continue: rite, step N of M | CONTINUE (only when a rite was left part way) | Returns to the rite at that step | kept state | 0.96 | Never seen |
| Programme day N | CONTINUE (on programme days) | Today's step in the old practice programme | program_days.json (old practice pages) | | Never seen |
| Today's practice | card | The Grimoire's daily practice for the day ruler | Grimoire daily table | | Seen |
| **Daily practice** | card → opens Daily practice | Morning and Bedtime sets, Browse, Books (section 8) | 12,702 items from 272 books | 0.82–0.95 | Seen |
| Psalm for today | card | Singer's psalm for the weekday; tap for every book's uses of it | Singer 1912; psalm_use | 0.98 | Seen (Psalm 91) |
| Study | card → Grimoire Study | Cards due for review | your decks | | Never seen |
| Practice journal | card → journal | Streak, sessions, follow-ups | your log | | Never seen |
| Coming up | card → Workshop Timeline | Next ingresses and stations | astronomy | | Never seen |
| Best rites now | card → the top rite | The three rites best suited to this hour | ritual table, timing rules | | Fault: can offer a harmful or coercive rite (D-02) |
| Search the archive | card → Archive | | | | Seen |
| Day of X (folio) | scroll | Intent, mantra, mudra, prayer, autosuggestion, affirmations for the planet's day | magus_day.json | | Seen (60_today_gloss) |
| Moon (folio) | Moon chip | Phase, mansion dial, Sun's decan, void times, Hekate (Grayle), mansion uses | astronomy, Grayle, Picatrix/Jackson | | Seen |
| For this day | Day chip | Moon practice and mantra, what to avoid, the Shem angel of the day with its seal and psalm verse | The 144 (Moone) | | Seen |
| Retrograde and stations · Year and season | scroll | Retrogrades; profection and firdaria | astronomy | | Seen |
| Best hours this week | Hours chip | Best election per planet; **Add to calendar**; **Export the next 30 days** (.ics) | elections | | Never seen |
| Your transits | Transits chip | Close transits to your chart (needs birth data in Settings) | astronomy | | Seen |
| Seven spheres card · Hymn of the day | Hymn chip | The day's Orphic hymn | Taylor (via Dunn) | | Seen |

---

## 2. Cosmos

Tap **Cosmos**. Cosmos has its own bar of six tabs along the bottom: **Today · Hours · Moon · Elect · Rituals · Ledger**.

### Cosmos → Today tab
| What | Tap path | Does | Fed by | Ver. | Status |
|---|---|---|---|---|---|
| Planet discs, divine name strip | top | The day's planet with its divine name in Hebrew and Theban | Liber 777, Agrippa | | Seen (08) |
| Corona Stellarum (crown of stars) | tap the arc | The 15 Behenian stars: live positions, what the Moon touches next | Behenian (Hermes, Agrippa, etc.) | | Seen (30, 53) |
| Hour dial | | | | | Seen |
| Sky settings chip | Cosmos → Today → "Sky settings…" | Opens Settings | | | |
| Transits to your chart | section | Transits with meanings; chips below | composed + your books | 0.79 | Seen |
| → Transits in depth | chip | Any day, ranked, with houses, practice and books | | 0.79 | Never seen |
| → Chart wheel · Houses · Read my chart | chips | Wheel; house systems; natal reading | your books | | Seen (21) |
| → Forecast | chip | Progressions, directions, solar arc | PLM-0003 and others | | Never seen |
| → **Extended chart** | chip | Tabs: **Reading** · **Placements in depth** · **Fixed stars (Robson)** | Light of Egypt, Robson 1923, your charts | 0.99–1.01 | Shot caught it still loading (n_extended). Robson's 28 mansions are missing (D-09) |
| → Returns · horary · synastry | chip | Astrology toolkit | | | Never seen |
| Workings for your chart | doors | **Talisman election** (Warnock), **Talismans for your chart** (genius name), **Planetary condition** (Demetra George), **Astrology lexicon** (Devore) | | | Talisman and genius seen in Grimoire shots |
| Time lords | section | Sect, Lots, profection, zodiacal releasing | Brennan | | Seen |

### Cosmos → Hours, Moon, Elect, Rituals, Ledger
| What | Tap path | Does | Status |
|---|---|---|---|
| Hours | Cosmos → Hours | Today's 24 planetary hours | Seen in earlier rounds |
| Moon | Cosmos → Moon | Moon now (Haydn Paul), 30-day lunar month, .ics export, and the **Rooms of the Moon and the stars**: Year ahead · Lunar mansions · Behenian stars · Circle of art · Intent studio · Long operations · Liber Resh · Resting until (aftercare) · Words of power · Solomon's spirits · Daniel's almanac | Doors seen (23). Rooms: mansions, Behenian, Daniel seen; the rest never seen |
| Elect | Cosmos → Elect | Best hours for a planet over 14 days | Never seen recently |
| Rituals | Cosmos → Rituals | The same rite list as Grimoire → Rituals (duplicate, D-22) | Seen |
| Ledger | Cosmos → Ledger | Record of workings against the sky | Never seen |

---

## 3. Grimoire

Tap **Grimoire**. It has its own bar: **Grimoire · Rituals · Notes · Library**.

### Grimoire → Grimoire (the hall)
From the top: a shelf of picture cards (Pentacles, Planetary seals, Goetia, Olympic spirits, Figure Atlas), a fold of daily cards (practice, hymn, devotions, emblem, wheel of the year), then the **halls of tiles**, then **The Book of Correspondences** (every kind of entity: Angels of the days, Archangels, decans, Shem angels and so on). The tiles are below. "Shot" means seen in a screenshot.

| Tile (as shown) | Does | Fed by | Status |
|---|---|---|---|
| Seal gallery | Seals, sigils, pentacles | Agrippa, Goetia, Key of Solomon | Seen earlier |
| Runes | Elder Futhark wheel | NOR-0008 etc. | Seen earlier |
| Tree of Life | Interactive Tree, 777 rows | Liber 777 | Seen earlier |
| Symbol atlas | Planets, signs, alchemy | | |
| Magic squares | Seven kameas and their sigils | Agrippa | |
| 44 pentacles | Key of Solomon | Mathers 1889, Mastros | |
| Olympic spirits | Arbatel | Arbatel 1575 | |
| Goetia | The 72 seals → spirit page (with The 144 pair) | Goetia, Moone | Seen (g_spirit1, 29) |
| Orphic hymns | Hymn list | Taylor, via Dunn ("1792") | Duplicate of the two-translation screen (D-23) |
| Tarot | Golden Serpent, Book T, gallery, Opening of the Key, card pages | Golden Serpent (your file), Crowley, GD | Card text 1.02, never seen |
| Geomancy · I Ching | Figures and hexagrams | Greer; Skinner | |
| Languages | Gematria and scripts | | |
| Dream journal · Statement sigil · Materia | | | |
| Skinner tables · Liber 777 · Treasure-House | The tables | Skinner, Crowley 1909, Liber 963 | Text cut off: "TREASURE-HOUS / E" (D-31) |
| My library | Your own files | | |
| Scrying | Mirror, crystal, tattva door | | |
| Hebrew amulets | 212 kameot | Swart | |
| Daniel's almanac · Heptameron circle · Talismans for your chart · Telesmatic image | | | Seen (g_*) |
| **Psalms** | Uses by need from five books | psalm_use (1,993 uses) | Seen (0.98) |
| **Orphic hymns: two translations** | Taylor 1824 and Mastros, hymn by hymn | PDG-0017, SOL-0046 | Seen (0.98) |
| Cube of Space · Orrery in 3D · Study · Daily recitations · Audio studio · Divination journal · Spreads and readings · Astrology toolkit · Armillary sphere · The Four Worlds | | | Cube, orrery, four worlds seen |
| Encyclopedia of Spirits | 1,360 spirits by need, planet, day | Illes | Seen (45, 46) |
| Gods of Mesopotamia | | Black and Green | Seen. Fault: source line reads "p. pages on each row" (D-30) |
| Hekate's lunar month · Luck and games of chance · Both versions · Figure Atlas · Practice journal | | | Hekate and luck seen. "Both versions" shows only 4 disagreements (D-08) |
| Angel squares · Talisman election · Fifteen stars · Full texts · Library concordance | | Shadrach, Warnock, Behenian | Stars and talisman seen |
| The Psalter | 150 psalms in full, with their uses | KJV, Hebrew; older uses data | Seen (g_psalter). Duplicates Psalms (D-21) |
| Watch and listen | Your playlist by planet | | |
| Settings | Settings without the notification section | | Duplicate of Archive → Settings |

The **Rituals** tab is the full rite list, searchable. Tap a rite to open the **rite page**: purpose, words, steps, timing, sources, versions, completeness meter, ritual player and star. **Notes** lists book notes. **Library** lists the books.

---

## 4. Workshop

Tap **Workshop**. The hall has two groups of arched doorways, **PRACTICE** (13) and **MAKING** (17). Below them are two links into the Grimoire (Kameas and sigils; Scripts and runes). Each tool opens in place, and Back returns to the hall.

### PRACTICE
| Tool | Does | Fed by | Status |
|---|---|---|---|
| Septem Regna | The seven planetary realms, each with its dragon medallion | Liber 777, Agrippa | Seen (10, 51, 70) |
| Formularium | Illes' spells by need, material and tradition, scored for the hour | REF-0010 | Never seen recently. No flagged-workings switch (D-03) |
| Praesidium | Protection and cleansing (Shippey) | | Seen (35) |
| Portae Angelicae | The four quarters | | Seen (11_portae) |
| Habits · Counter · Memory palace · Find an hour · Timeline | Moved from the old web pages | | Never seen recently |
| Correspondence graph | Where the planets' tables share a word | | Seen (04) |
| Florilegium | Prayers and rites by purpose | | Seen (09, 41) |
| Herbal | Cunningham's 428 herbs, with cautions | REF-0005 | Seen (05) |
| The seven planets | Theme, prayer, mantra, mudra per day | magus_day | |

### MAKING
| Tool | Does | Fed by | Ver. | Status |
|---|---|---|---|---|
| Talisman designer | Square, seal, character and time | Agrippa, Warnock | | Seen (g_talisman). Same screen as "Talisman election" (D-20) |
| Heptameron circle | Circle for today | Heptameron, Barrett | | Seen |
| Telesmatic images | Figure from a Hebrew name | GD (SOL-0060) | | Seen |
| Amulets | Planetary amulets | Swart and others | | |
| **Sacred plate composer** | Frame, exact geometry, kamea, KJV and Hebrew psalm rings, micrography, kamea seal tracer, "From this moment", PNG, true-size and tiled PDF, colouring page | app's geometry; kamea table; KJV; Leningrad Hebrew | 1.03–1.04 | Never seen |
| **Ars Sacra** | Tabs: Symbols (2,149) · Decans (36 × 5 sources) · Tree · 72 triads · About | your ARS SACRA lab data | 1.04 | Never seen |
| **Sacred geometry lab** | 31 constructions drawn step by step; 28 more listed | ARS SACRA geometry_constructions.json | 1.05 | Never seen. Loses your place (D-15) |
| **Sacred architecture** | 27 study pages; claims marked established, claimed or quarantined | ARS SACRA reports | 1.05 | Never seen |
| **Angels** | 672 entries; find by name, planet, day, sign; the angel for a date | Webster, Encyclopedia of Angels | 1.06 | Never seen |
| **Kemet** | Egyptian temple calendar, hours, ceremonies, Neteru | Clark, Sacred Magic of Ancient Egypt | 1.06 | Never seen |
| Cube of Space · Recitation · Audio studio · Scrying · Armillary sphere · Astrological tools | Same screens as the Grimoire tiles of these names | | | Armillary seen (03) |
| Original practice pages | The old Magus web pages, plus a link to the full old app screens | practice.html | | Remnant (D-24) |

---

## 5. Archive

Tap **Archive**. At the top are **Search** and **Ask your books**, a search box (with voice), and **Recently opened** and **Favourites**. Below them are the **Rooms of the Archive**.

| Room | Does | Fed by | Status |
|---|---|---|---|
| Search (type 2+ letters) | Rites, names, entities, mined notes, full texts, glossary, book tables, meaning search, figures | core.sqlite | Seen (43). Results read badly (D-32) and miss the newer tables (D-04) |
| Ask your books | Answers from your library; cloud answers behind a switch that is off | | Never seen recently |
| Tables of the books | Every extracted table, book by book; compare one row across sources | book_table (1,488 parts) | Seen. About 100 tables listed twice (D-10) |
| Library of texts | Public-domain texts page by page | pd_text | |
| My library | Your files with bookmarks | | |
| Occult Glossary | Purucker | | Seen (37) |
| Occult Sciences | REF-0009 | | |
| Goetia concordance | The 72, every book side by side | | |
| Sumerian lexicon | Halloran | | |
| Dictionary of Esotericism | Hanegraaff, 356 articles | REF-0006 | |
| The Library's Ledger | Mining progress | | |
| Concordance · Variants · Study · Practice journal · Divination journal | | | Variants: only 4 entries (D-08) |
| Data from the old pages | One-time import from the web pages | | |
| **Settings** | See section 6 | | |

---

## 6. Settings

The full Settings is at **Archive → Settings**. The same screen opens from **Cosmos → Today → Sky settings** and from **Grimoire → Settings tile**; the Grimoire copy has no Notifications section. Sections, top to bottom:

1. Location for hours, Moon and elections
2. Comfort and privacy: text size, journal lock, hour on the lock screen, night colours
3. Your birth data
4. Encrypted backup
5. Astrology: transit orb, void-of-course rule
6. Free time (work hours)
7. Notifications
8. **Theme packs**: 17 packs. The 13 older ones (AMOLED Gold Luxury, Crystalline Glass, Art Deco Astronomy, Emerald Tablet, Psychedelic Fractal, Illuminated Grimoire, Celestial HUD, Violet Gate, Temple of Kemet, Midnight Gold, Scriptorium, Technomancer, Black Mirror) and the four sacred ones from 1.04 (**Maximal Gold, Lapis, Diagram Noir, Illuminated parchment**)
9. Theme (planet colour)
10. **Look and feel**: Palette, Universe, Effects, Card material, Decoration, **Decorative touches**, **Ornament density** (Minimal / Classic / Rich / Maximal), **Illuminated pages**, **Background** (Stars / Lattice / Guilloche / Plain), **Reduce decoration for reading**, headings in the hour's colour, preview, paint swatches, Title typeface
11. Typeface
12. Quick backup

### How to switch on the new looks (1.02 to 1.04)
1. **A sacred theme:** Archive → Settings → Theme packs → scroll to Maximal Gold, Lapis, Diagram Noir or Illuminated parchment → **Use …**. Warning: choosing any pack also resets **Background** to that pack's own choice (D-12). Set the background again afterwards if you want a different one.
2. **More ornament:** Archive → Settings → Look and feel → make sure **Decorative touches** is on → **Ornament density → Maximal** (the default is Rich).
3. **Illuminated pages:** this is on by itself at Rich and Maximal. To force it, use the **Illuminated pages** switch just below. It turns grey if Decorative touches is off.
4. **Background:** Look and feel → Background → Lattice or Guilloche. Stars is the old nebula.
5. **Plain reading:** turn on **Reduce decoration for reading**. Text pages then stay plain whatever the density.

Illuminated parchment is the first light theme. Several headers are drawn in fixed dark colours and will be hard to read on it (D-11). Try it on a page or two before keeping it.

---

## 7. AR studio

Open it from **Today → AR**, or from **Cosmos → Moon → Circle of art → (AR)**, or with the palette word "AR".

- **Engines:** Full AR (ARCore, fixed to the floor) and Compass AR (camera with the compass). The studio offers the other engine if one fails.
- **Tabs:** Circle · Quarters (pentagrams by element, hexagrams by planet) · Tree (walk the paths through tarot doors) · Tarot · Vision · Table · Candle · Lab (engine readings).
- **More circles:** Circle tab → More circles. 11 of your Nova Genesis circles, plus 13 plates from old printed books.
- **Sky ring:** the sky in AR, with a ±12-hour slider.

Status: seen in AR test pictures (`ship/screens/ar`). Full AR was confirmed once on the phone (0.92 report). The camera-close crash is guarded since 0.96. Nothing after 0.96 has been tried on the phone.

## 8. Daily practice (overlay)

Open it from **Today → Daily practice**, or with the palette word "daily". Tabs: **Morning · Bedtime · Browse the library · Books**.
- Time chips: 5, 15, 30 or 60 minutes.
- Adult switch.
- Browse has filters (tongue, kind, favourites), the **Show flagged workings** switch, item pages with original / transliteration / English, your own recordings, a sleep timer, and "Pictures from the book".
- Books gives a course per book.

Status: Seen (n_daily_*). "Pictures from the book" has never been seen: its shot fails (n_daily_pictures.ERROR).

## 9. Places only the palette reaches
- **Candle** (palette: "candle"): a virtual candle that burns for the time you set, carved with words and runes. Seen (n_candle_*).
- **Phone check and fault reports** (palette: "phone check"): test bench, copies of fault reports, where your backups are. Seen (n_desk).
- **Show the welcome tour again**.

---

## New since 0.96: what arrived, and the taps to reach it

| Ver. | What | Taps |
|---|---|---|
| 0.96 | The app keeps your place: rite step and timer, tarot spread, Daily practice tab and filters, journal drafts | automatic. "Back to where you were" and "Continue: rite, step N" appear on Today → CONTINUE |
| 0.97 | Recently opened, Favourites (stars), text size, Buzz when a timer ends, search history, Undo after delete, What's-new box | Today → CONTINUE → Recently opened / Favourites. Text size: Archive → Settings → Comfort and privacy |
| 0.98 | Psalms by need and by number (five books), Psalm for today | Today → "Psalm for today" card; or Grimoire → Psalms tile; or palette "psalm" |
| 0.98 | Orphic hymns in two translations, side by side | Grimoire → "Orphic hymns: two translations"; or palette "orphic" |
| 0.99 | Fixed stars (Robson), placements grouped by tradition | Cosmos → Today → Transits section → Extended chart → Fixed stars (Robson) / Placements in depth |
| 1.01 | Robson orbs by magnitude; Continue card | Extended chart → Fixed stars → chip "Robson (by magnitude)"; Today, under the chapter strip |
| 1.02 | Golden Serpent full card text | Grimoire → Tarot → any card |
| 1.02–1.03 | Ornament kit and density | Archive → Settings → Look and feel → Decorative touches / Ornament density |
| 1.03–1.04 | Sacred plate composer (micrography, seal tracer, PDF, colouring page) | Workshop → MAKING → Sacred plate composer (palette "plate") |
| 1.04 | Ars Sacra browser | Workshop → MAKING → Ars Sacra |
| 1.04 | Four sacred themes | Archive → Settings → Theme packs → Maximal Gold / Lapis / Diagram Noir / Illuminated parchment |
| 1.04 | Illuminated pages, backgrounds, reduce decoration | Archive → Settings → Look and feel |
| 1.05 | Sacred geometry lab | Workshop → MAKING → Sacred geometry lab |
| 1.05 | Sacred architecture | Workshop → MAKING → Sacred architecture |
| 1.06 | Angels (Webster): find by name, planet, day, sign; the angel for a date | Workshop → MAKING → Angels |
| 1.06 | Kemet (Clark): calendar, hours, rites, Neteru | Workshop → MAKING → Kemet |

None of the 1.03 to 1.06 screens has been seen in a screenshot or on a phone. Full tests were not run for 1.04 to 1.06.

## What I did not check
- I did not open the inside of every screen. "Never seen" means only that no shot exists.
- I did not look at widgets, the Quick Settings tile, notifications or the lock-screen hour.
- The Grimoire hall groups its tiles under folding headings (for example "The Ancient Temples", "The Observatory"). I list the tiles but not which heading each sits under.
