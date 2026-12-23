package net.magnum.core

import net.magnum.core.Abramelin18.Choice
import net.magnum.core.Abramelin18.Part
import org.junit.Assert.*
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class Abramelin18Test {
    private fun d(s: String) = LocalDate.parse(s)
    /** Published dates of 1 Tishri and 15 Nisan. */
    @Test fun feasts() { mapOf(2020 to "2020-09-19", 2021 to "2021-09-07", 2022 to "2022-09-26", 2023 to "2023-09-16", 2024 to "2024-10-03", 2025 to "2025-09-23", 2026 to "2026-09-12", 2027 to "2027-10-02").forEach { (g, s) -> assertEquals(d(s), Abramelin18.roshHashanah(g)) }
        mapOf(2021 to "2021-03-28", 2022 to "2022-04-16", 2023 to "2023-04-06", 2024 to "2024-04-23", 2025 to "2025-04-13", 2026 to "2026-04-02", 2027 to "2027-04-22", 2028 to "2028-04-11").forEach { (g, s) -> assertEquals(d(s), Abramelin18.passover(g)) }
        for (g in 1990..2090) { assertTrue(Abramelin18.roshHashanah(g).dayOfWeek !in setOf(DayOfWeek.SUNDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)); assertTrue(java.time.temporal.ChronoUnit.DAYS.between(Abramelin18.roshHashanah(g), Abramelin18.roshHashanah(g + 1)).toInt() in setOf(353, 354, 355, 383, 384, 385)) } }
    @Test fun theRoadHasNoGaps() { for (y in 2025..2040) for (a in listOf(true, false)) for (s in listOf(true, false)) { val c = Choice(y, a, s); val p = Abramelin18.plan(c)
        for (i in 0 until 4) assertEquals(p[i].to.plusDays(1), p[i + 1].from); assertEquals(Abramelin18.sabbath(c), p.last().from.dayOfWeek); assertEquals(8, p.last().days); assertEquals(3, p[3].days); assertTrue(p.last().from.isAfter(p[4].to))
        var t = p[0].from.minusDays(2); while (!t.isAfter(p.last().to.plusDays(2))) { val k = Abramelin18.tasks(c, t); assertTrue("$t", k.isNotEmpty()); assertEquals(k.size, k.map { it.id }.toSet().size); assertTrue(k.all { it.page.isNotBlank() }); t = t.plusDays(1) } } }
    @Test fun spring2027() { val p = Abramelin18.plan(Choice(2027, false, false)); assertEquals(d("2027-04-23"), p[0].from); assertEquals(d("2027-10-23"), p[0].to); assertEquals(d("2028-04-12"), p[2].from); assertEquals(d("2028-10-12"), p[2].to); assertEquals(d("2028-10-13"), p[3].from)
        assertEquals(Part.BEFORE, Abramelin18.partOn(Choice(2027, false, false), d("2026-12-23"))); assertEquals(d("2027-04-30"), Abramelin18.plan(Choice(2027, true, false))[0].from) }
    @Test fun daysDiffer() { val c = Choice(2027, false, false); fun ids(s: String) = Abramelin18.tasks(c, d(s)).map { it.id }
        assertTrue("first" in ids("2027-04-23")); assertTrue("mix" in ids("2027-05-07") && "sabbath" in ids("2027-05-08")); assertTrue("cons" in ids("2028-04-12")); assertEquals(3, Abramelin18.tasks(c, d("2028-05-01")).count { it.id.startsWith("pray") }); assertTrue(Abramelin18.tasks(c, d("2028-04-14")).first { it.id == "eat" }.what.startsWith("Fast")) }
}
