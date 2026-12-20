# Keeping the owner's place (20 Dec 2026)

Owner's report: "when I open a ritual, or a prayer, or anything, a tarot reading, there is no save state so anytime I click anything the state starts over."

## Cause
1. **Navigation state lived in `remember`.** The Grimoire's back stack (`ArcanaApp`: `val stack = remember { mutableStateListOf() }`) and tab, and Cosmos's tab and open rite (`AstraApp`), were plain `remember`. The suite's per-area `SaveableStateProvider` only restores `rememberSaveable`, so going to Today and back dropped the whole stack: every return started at the hall.
2. **Overlays sat outside any saved state.** Daily practice, the candle, the data desk and the AR circle are opened from a global flag in `SuiteApp` and replaced the whole screen with `return`. Nothing saved their `rememberSaveable` values when they closed, so reopening them started at the first tab with nothing open. The Grimoire's inner state holder was also created *after* an early `return` (aftercare), so opening aftercare threw away every screen's saved place.
3. **Work in progress was not stored.** The Ritual Player held the step and timer in `remember`; the spread table (`SpreadsScreen.ReadingTable`) held the method and drawn cards in `remember`, and the chosen spread in `remember` one level up. Leaving to look at a card meaning or another area lost the reading.
4. `key(tick)` around the app (used after Settings changes) still rebuilds everything; that is intended (place, theme).

## What changed
- `core/Kept.kt` (new, tested by `KeptTest`): rules and a small store in the `kept_state` preferences: ritual places, drafts, kept values, counters, "done today" marks, the last place.
- Grimoire back stack moved to `ArcanaNav.stack` (lives for the run); tab saveable; state holder declared before the overlays. Cosmos tab and open rite saveable.
- `SuiteApp`: each overlay under its own key in the shared `SaveableStateHolder`; the last area and inner place written on every move.
- Today: "Back to where you were: <place>" after a cold start (one line, Dismiss), and "Continue: <rite>, step N of M".
- Ritual Player: step, timer left and time left kept per rite; reopening offers "Continue from step N" and "Start again" (Start again first after 24 hours); a paused timer can be resumed; finishing clears it. The chosen version of a rite is kept.
- Spreads: the reading on the table (spread, question, method, cards with reversals, receipt, notes, saved) is kept as a draft until "New reading"; the list shows "On the table". Choosing another spread over an unsaved dealt reading asks first. Back now leaves the table, a saved reading or a comparison for the list instead of closing Spreads. Saved readings already had a dated list with open and delete (unchanged, not duplicated).
- Daily practice: tab, open item, its course, search text and kind/family/time/planet filters kept on disk; the counter's count kept per item; "Mark done today" on each item, shown as ✓ in the lists.
- Drafts: practice journal notes and the Intent studio statement are kept until logged.
- Export/import: both backups already take every preference file, so `kept_state` and `tarot_spreads` (draft) are included with no change.

## Still not kept
- The Grimoire stack after the app is closed (only the top screen, through "Back to where you were"); rites opened by name rather than id cannot be reopened from Today.
- Cosmos and Workshop overlays' scroll after the app is closed; `remember` state inside the many single screens not listed above (e.g. Celtic-cross peeks, ArCircle's own state, which was not edited here).
- Scroll positions survive within a run only.
- Not checked on a phone.
