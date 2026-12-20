package net.magnum.core

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class KeptTest {
    private val now = 1_800_000_000_000L
    private fun p(step: Int, total: Int = 10, timer: Int = 0, ago: Long = 60_000L) = Kept.RitualPlace("lbrp", "Lesser Banishing Ritual", step, total, timer, now - ago)

    @Test fun offerContinueWithinADay() = assertEquals(Kept.Offer.CONTINUE_FIRST, Kept.offer(p(3), 10, now))
    @Test fun offerStartAgainAfterADay() = assertEquals(Kept.Offer.START_AGAIN_FIRST, Kept.offer(p(3, ago = Kept.DAY_MS + 1), 10, now))
    @Test fun nothingToOfferAtFirstStepWithoutTimer() { assertEquals(Kept.Offer.NONE, Kept.offer(p(0), 10, now)); assertEquals(Kept.Offer.NONE, Kept.offer(null, 10, now)) }
    @Test fun firstStepWithRunningTimerIsOffered() = assertEquals(Kept.Offer.CONTINUE_FIRST, Kept.offer(p(0, timer = 90), 10, now))
    @Test fun changedStepsAreNotContinued() { assertEquals(Kept.Offer.NONE, Kept.offer(p(3, total = 12), 10, now)); assertEquals(Kept.Offer.NONE, Kept.offer(p(10), 10, now)) }

    @Test fun ritualPlaceRoundTrip() { val r = p(4, timer = 75); assertEquals(r, Kept.RitualPlace.of(JSONObject(r.json().toString()))) }

    @Test fun latestIsNewestWithinADay() {
        val a = p(2, ago = 5_000); val b = p(5, ago = 1_000).copy(key = "mp"); val old = p(7, ago = Kept.DAY_MS * 2).copy(key = "old")
        assertEquals("mp", Kept.latest(listOf(a, b, old), now)?.key)
        assertNull(Kept.latest(listOf(old), now))
    }

    @Test fun doneMarksKeepOnlyToday() {
        var m = setOf("2026-12-19|a", "2026-12-20|b")
        m = Kept.toggle(m, "2026-12-20", "c")
        assertEquals(setOf("b", "c"), Kept.doneOn(m, "2026-12-20")); assertTrue(Kept.doneOn(m, "2026-12-19").isEmpty())
        assertEquals(setOf("c"), Kept.doneOn(Kept.toggle(m, "2026-12-20", "b"), "2026-12-20"))
    }

    @Test fun placeLineOnlyAwayFromToday() {
        val g = Kept.Place("GRIMOIRE", "TarotHome", "Grimoire · Tarot home")
        assertEquals("Back to where you were: Grimoire · Tarot home", Kept.placeLine(Kept.placeOf(Kept.placeJson(g))))
        assertNull(Kept.placeLine(Kept.Place("TODAY", "", "Today"))); assertNull(Kept.placeOf("not json"))
    }

    @Test fun tarotDraftRoundTrip() {
        val s = Spreads.Spread("three", "Three cards", listOf(Spreads.Pos("Past", x = 0f, y = 0f), Spreads.Pos("Present", x = 1f, y = 0f), Spreads.Pos("Future", x = 2f, y = 0f)), "General", "rite-1")
        val d = Spreads.Draft(s, "What now?", Spreads.Method.PHYSICAL, "", listOf(Tarot.Drawn("The Fool", true), Tarot.Drawn("Death", false)), "notes here", false, "Thoth")
        assertEquals(d, Spreads.draftFrom(JSONObject(Spreads.draftJson(d).toString())))
        val undealt = Spreads.Draft(s); assertEquals(undealt, Spreads.draftFrom(JSONObject(Spreads.draftJson(undealt).toString())))
    }
}
