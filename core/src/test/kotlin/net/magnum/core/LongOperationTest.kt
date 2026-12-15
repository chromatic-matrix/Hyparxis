package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class LongOperationTest {
    @Test fun countsDaysPhasesAndMisses() {
        val start = LocalDate.of(2027, 1, 1)
        var r = LongOperation.Run("a", "solomon9", "Prep", start)
        r = LongOperation.toggle(LongOperation.toggle(r, 1), 2)
        val s = LongOperation.status(r, start.plusDays(6))                 // day 7: first of the three strict days
        assertEquals(7, s.day); assertEquals("Last three days (stricter)", s.phase); assertEquals(1, s.phaseDay)
        assertEquals(listOf(3, 4, 5, 6), s.missed); assertEquals(LocalDate.of(2027, 1, 9), s.ends)
        assertNull(s.broken)                                                // no missed-day rule for this template
        assertTrue(LongOperation.status(r, start.minusDays(2)).state.startsWith("begins in 2"))
        assertEquals(r, LongOperation.decode(LongOperation.encode(r)))
        assertEquals(184, LongOperation.TEMPLATES.first { it.key == "abramelin6" }.days)
        assertEquals(12, LongOperation.status(LongOperation.Run("c", "custom", "Mine", start, customDays = 12), start).total)
    }

    @Test fun newTemplatesLengthsMarksAndMissedDayReset() {
        fun days(k: String) = LongOperation.TEMPLATES.first { it.key == k }.days
        assertEquals(90, days("jinn90")); assertEquals(30, days("khoiak")); assertEquals(300, days("bornless")); assertEquals(120, days("ramp5"))
        LongOperation.TEMPLATES.filter { it.key in setOf("jinn90", "khoiak", "bornless", "ramp5", "cyprian30", "cyprian48") }.forEach { assertTrue(it.key, it.page.isNotBlank()) }
        val start = LocalDate.of(2027, 3, 10)
        val r = LongOperation.Run("j", "jinn90", "Familiar", start, kept = setOf(1, 2, 4))
        val s = LongOperation.status(r, start.plusDays(4))                  // day 5; day 3 was not kept
        assertEquals(5, s.day); assertEquals(3, s.broken); assertTrue(s.state.contains("begins again from day 1"))
        assertEquals(45 to "Day 45: Fire-Water Renewal", s.nextMark)
        val again = LongOperation.restart(r, start.plusDays(4))
        assertEquals(start.plusDays(4), again.start); assertTrue(again.kept.isEmpty())
        assertEquals(1, LongOperation.status(again, start.plusDays(4)).day); assertNull(LongOperation.status(again, start.plusDays(4)).broken)
        val full = LongOperation.Run("k", "jinn90", "Kept", start, kept = (1..44).toSet())
        assertEquals("Day 45: Fire-Water Renewal", LongOperation.status(full, start.plusDays(44)).mark)
        val b = LongOperation.status(LongOperation.Run("b", "bornless", "Samekh", start), start.plusDays(30))   // day 31
        assertEquals("Twice daily (dawn and dusk), two months", b.phase); assertEquals(1, b.phaseDay)
        val k = LongOperation.status(LongOperation.Run("o", "khoiak", "Khoiak", start), start.plusDays(14))
        assertEquals(15, k.day); assertTrue(k.mark!!.startsWith("Full moon")); assertEquals(16, k.nextMark!!.first)
    }

    @Test fun backPlannerCountsBackFromTheWorking() {
        val today = LocalDate.of(2027, 4, 1)
        val w = LocalDate.of(2027, 5, 20)                                   // a Thursday
        val p = LongOperation.backPlan("rankine", w, today)
        val circle = p.steps.first { it.what.startsWith("Make the permanent circle") }.from
        assertEquals(LocalDate.of(2027, 5, 2), circle); assertEquals(DayOfWeek.SUNDAY, circle.dayOfWeek)
        assertEquals(LocalDate.of(2027, 5, 12), p.steps.first { it.time == "hour of Mercury" }.from)
        assertEquals(LocalDate.of(2027, 5, 6), p.steps.first { it.time == "hour of Jupiter" }.from)
        assertEquals(LocalDate.of(2027, 5, 9), p.steps.first { it.what.startsWith("Consecrate, in the same circle") }.from)
        val pur = p.steps.first { it.what.startsWith("Seven days of purification") }
        assertEquals(LocalDate.of(2027, 5, 13), pur.from); assertEquals(LocalDate.of(2027, 5, 19), pur.to)
        assertEquals(today, p.steps.first().from)                           // momentum starts now
        assertEquals(LocalDate.of(2027, 6, 20), p.steps.last().from)        // the one-to-two-month wait after
        assertEquals(p.steps.sortedBy { it.from }, p.steps)

        val nine = LongOperation.backPlan("skinner", w, today, variant = 2)
        assertEquals(w.minusDays(9), nine.steps.first().from); assertTrue(nine.steps.any { it.what.startsWith("Fast") })
        assertFalse(LongOperation.backPlan("skinner", w, today, variant = 1).steps.any { it.what.startsWith("Fast") })   // 7 days: no fast length given

        val sab = LongOperation.backPlan("sabean", LocalDate.of(2027, 6, 9), today, planet = "Saturn")   // a Wednesday
        assertEquals(LocalDate.of(2027, 6, 12), sab.working); assertTrue(sab.moved.isNotBlank())
        assertEquals(LocalDate.of(2027, 6, 6), sab.steps.first().from); assertEquals(DayOfWeek.SUNDAY, sab.steps.first().from.dayOfWeek)
        assertTrue(sab.steps.last().what.contains("Asbil"))
        assertEquals("", LongOperation.backPlan("sabean", LocalDate.of(2027, 6, 12), today, planet = "Saturn").moved)

        val ring = LongOperation.backPlan("morgan", w, today)
        assertEquals(w.minusDays(13), ring.steps.first().from); assertEquals(w, ring.steps[1].to)
    }
}
