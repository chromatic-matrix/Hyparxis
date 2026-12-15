package net.magnum.core

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

class DecennialsTest {
    private val lon = mapOf("Sun" to 10.0, "Venus" to 40.0, "Mercury" to 70.0, "Saturn" to 100.0, "Moon" to 200.0, "Jupiter" to 250.0, "Mars" to 300.0)
    @Test fun structure() {
        assertEquals(129, Decennials.MINOR.values.sum())
        assertEquals(listOf("Moon", "Jupiter", "Mars", "Sun", "Venus", "Mercury", "Saturn"), Decennials.order(lon, "Moon"))
        val b = LocalDate.of(2000, 3, 1); val p = Decennials.periods(b, lon, "Sun")
        assertEquals(listOf("Sun", "Venus", "Mercury", "Saturn", "Moon", "Jupiter", "Mars"), p.take(7).map { it.lord })
        assertEquals(b.plusDays(3870), p[0].end); assertEquals(p[0].end, p[0].subs.last().end); assertEquals(listOf(570L, 240L, 600L, 900L, 750L, 360L, 450L), p[0].subs.map { java.time.temporal.ChronoUnit.DAYS.between(it.start, it.end) })
        assertEquals("Venus", p[1].subs.first().lord); assertEquals("Sun", p[7].lord)
        val (maj, sub) = Decennials.at(p, b.plusDays(600))!!; assertEquals("Sun", maj.lord); assertEquals("Venus", sub.lord)
    }
    /** Private check: the owner's two exports (start from the Sun, start from the Moon); skipped where the private store is absent. Reads only lords and dates. */
    @Test fun reproducesTheOwnersTwoExports() {
        val dir = "/home/claude/archive/mining/personal/chart_struct/"
        assumeTrue(File(dir + "ARCHIVE-PER-CHART-0030.json").exists())
        val eng = AstroEngine(); val t = eng.time(Natal.BIRTH); val l = Decennials.MINOR.keys.associateWith { eng.longitude(it, t) }
        for ((f, start) in listOf("ARCHIVE-PER-CHART-0030.json" to "Sun", "ARCHIVE-PER-CHART-0029.json" to "Moon")) {
            val ps = JSONObject(File(dir + f).readText()).getJSONArray("periods")
            val mine = Decennials.periods(Natal.BIRTH.toLocalDate(), l, start, Natal.BIRTH.toLocalDate().plusYears(80)).flatMap { p -> listOf(Triple(1, p.lord, p.start)) + p.subs.map { Triple(2, it.lord, it.start) } }
            var n = 0
            for (i in 0 until ps.length()) { val o = ps.getJSONObject(i); val want = Triple(o.getInt("level"), o.getString("lord_or_sign"), LocalDate.parse(o.getString("start").take(10)))
                assertTrue("$f row $i: $want not computed", mine.contains(want)); n++ }
            assertTrue(n >= 60); println("DECENNIALS $f: $n periods reproduced (start from $start)")
        }
    }
}
