# The four Magus web pages: feature by feature (round 0.33, 8 Dec 2026)

Status values:
- **NATIVE (new)**: ported this round.
- **NATIVE (existing)**: the app already had it, so the web version is a duplicate.
- **OPEN**: not yet native.

Data moves copy-first through WebImport. The WebView storage is never deleted, a raw backup goes to files/web_storage_backup.json, and native data always wins a conflict.

| Page | Feature | Status | Native home |
|---|---|---|---|
| practice | Habit tracker (13 habits, done/minimum, streaks) | NATIVE (new) | Workshop → Habits. Data: mp.habits |
| practice | Last 90 days heat map | NATIVE (new) | Habits → 90 days |
| practice | Analytics: by weekday, day ruler, Moon phase, habit; ritual minutes | NATIVE (new) | Habits → Analytics. Data: mp.mins. "Work vs free days" needs the work schedule (personal), so it is OPEN. |
| practice | Mantra and affirmation counter | NATIVE (new) | Workshop → Counter, which can log to the journal |
| practice | Affirmation player (text to speech) | NATIVE (existing) | Workshop → Recitation |
| practice | Results ledger (date, planet, method, intent, result, rating, result date; CSV) | Merged into the native practice journal | Each entry becomes a journal entry with outcome "rating n/5 · result on …". Data: mp.ledger. One journal, no second ledger. |
| practice | Planets (theme, intent, prayer, mantra and so on) | NATIVE (new) | Workshop → The seven planets. Data: magus_day.json |
| practice | Today (sky lines, schedule events from the precomputed DAYS) | Partly NATIVE (existing) | Today. 0.34: the programme day, its phase and the Moon enclosure warnings (from DAYS, 2026-11-16 to 2033-12-31) show on Today. The work schedule and free hours were deliberately not copied. |
| practice | Coming cycles (MP.cycles from DAYS) | OPEN | Same precomputed file. The live Timeline covers the sky events. |
| practice | Library of practices (C.LIB) | NATIVE (existing) | Core table `practice` |
| practice | Tasker NFC log import (CSV) | OPEN | Low use |
| cosmos | Sky wheel, live and timed | NATIVE (new) | Cosmos → Observatory, with a time scrubber |
| cosmos | Solar system 3D | NATIVE (existing) | Orrery in 3D, Armillary sphere |
| cosmos | Tree of Life | NATIVE (existing) | Grimoire → Tree of Life |
| cosmos | Memory graph 3D | NATIVE (new, 0.34) | Workshop → Correspondence graph: a 2D ring of the seven planets, with shared words linking them |
| cosmos | Mind map 2D (copy as Markdown or Mermaid) | NATIVE (new, 0.34) | Correspondence graph → Copy as outline / Copy as mind map |
| cosmos | Memory palace builder, templates, walk quiz, JSON import and export | NATIVE (new) | Workshop → Memory palace. Data: cosmos.palaces. Templates now come from the app's own data (magus_day, Liber 777). |
| cosmos | Spaced repetition (SM-2) | NATIVE (existing) | Study. The web review progress (cosmos.srs) is index-based on generated decks and is kept in the backup, not merged. |
| cosmos | Planetary-hour study timer | NATIVE (new) | Workshop → Find an hour |
| cosmos | Timeline (workings, elections, VOC, lunations, ingresses, stations, transits, time lords, star windows) | Partly NATIVE (new) | Workshop → Timeline: elections, lunations, Deipnon and Noumenia, ingresses, stations. 0.34 adds Moon sign changes and void of course. Transits, time lords and star windows are OPEN. |
| cosmos | Guide | Text, not a feature | |
| clock | Now, Day card, Hours, Elections | NATIVE (existing) | Cosmos (Astra) |
| clock | Find hour | NATIVE (new) | Workshop → Find an hour |
| clock | Settings (place) | NATIVE (existing) | Archive → Settings |
| sigil | Agrippa's printed seals | NATIVE (existing) | Grimoire → Seal gallery |
| sigil | Traced sigil (Golden Dawn Rose) | NATIVE (existing) | core RoseCross; Grimoire → Statement sigil and Kameas |
| sigil | Square check | NATIVE (existing) | Grimoire → Languages (SquareCheck) |

The "Original practice pages" tile stays until every OPEN item is native or retired by the owner.
