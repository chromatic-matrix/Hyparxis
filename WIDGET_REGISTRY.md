# Widget and instrument registry (verified against source, 2026-11-23)

Only surfaces that exist in code are listed. "Refresh" names what actually triggers an update.

| App | Surface | Class / file | Shows | Opens | Refresh | Data receipt |
|---|---|---|---|---|---|---|
| Astra | Home-screen widget "Planetary hour" (new, 0.30.0) | `astra/.../Widget.kt` `HourWidget`, `res/layout/widget_hour.xml` | ruler glyph in planet colour, nth hour of day/night, progress bar, minutes left, end time, next ruler, day ruler | `astra://hours` | chime alarm at each event boundary (`Chimes.arm`), system every 30 min | method, place, computed time (`HourCards.of`) |
| Astra | Home-screen widget "Moon and planetary hour" | `LunarWidget`, `widget_daily.xml` | Moon phase and sign, hour, void window | `astra://moon` | as above | place, computed time |
| Magus | Home-screen widget "Hour" | `magus/.../Receivers.kt` `HourWidget` | current hour (older, simpler) | Magus | its own alarm | — |
| Magus | Home-screen widget "Brief" | `Brief.kt` `BriefWidget` | daily brief, tracker progress | Magus brief | `Notify` refresh | — |
| Arcana | Home-screen widget "Practice" | `arcana/.../Widget.kt` `PracticeWidget` | today's practice | `arcana://today` | refresh receiver | — |

Design tokens shared by widgets: `HourCards.GLYPH` and `HourCards.COLOR` (core, `Codex.kt`); panel `@drawable/widget_bg`; text colours #ECE9F5 / #CFCBE3 / #A19FB8 / #6F6D85, gold #E3C169.

Not built yet (foundry candidates, in order): Moon phase graphic widget, ritual-step widget (source-cited), audio transport/affirmation widget (needs the legacy audio decision below), private research-progress widget.

Legacy audio: 67 MP3s (Set I 14 at 80 kbps mono, Set II 53 at 56 kbps mono, per the archive's audit) are not in any app. They are personal recordings; bundling them is the owner's decision.
