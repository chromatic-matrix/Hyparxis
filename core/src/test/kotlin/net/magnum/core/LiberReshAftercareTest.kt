package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.time.*

/** Sun stations for Liber Resh and the aftercare rests. Invented places and dates only. */
class LiberReshAftercareTest {
    private val utc = ZoneId.of("UTC")
    private val eng = AstroEngine(Place("Test meridian", 40.0, 0.0, utc))
    private fun min(a: ZonedDateTime, b: ZonedDateTime) = Math.abs(Duration.between(a, b).toSeconds()) / 60.0

    @Test fun sunOnTheMeridianFollowsTheEquationOfTime() {
        // On the Greenwich meridian apparent noon = 12:00 UTC minus the equation of time (about -14.2 min on 11 Feb, +16.4 min on 3 Nov).
        assertTrue(min(eng.sunTransit(LocalDate.of(2027, 2, 11)), ZonedDateTime.of(2027, 2, 11, 12, 14, 13, 0, utc)) <= 1.0)
        assertTrue(min(eng.sunTransit(LocalDate.of(2027, 11, 3)), ZonedDateTime.of(2027, 11, 3, 11, 43, 36, 0, utc)) <= 1.0)
        val d = LocalDate.of(2027, 6, 21); val noon = eng.sunTransit(d); val rise = eng.sunEvent(d, true); val set = eng.sunEvent(d, false)
        assertTrue(min(noon, rise.plus(Duration.between(rise, set).dividedBy(2))) <= 1.0)          // noon halfway between rise and set
        val mid = eng.sunTransit(d, false)
        assertTrue(mid.isAfter(set)); assertTrue(Duration.between(noon, mid).toMinutes() in 715L..725L)
    }

    @Test fun fourStationsAndTheNext() {
        val d = LocalDate.of(2027, 3, 15); val s = LiberResh.stations(eng, d)
        assertEquals(listOf("East", "South", "West", "North"), s.map { it.facing })
        assertEquals(listOf("Ra", "Ahathoor", "Tum", "Khephra"), s.map { it.adored })
        assertEquals(listOf("Shu", "Thoum-aesh-neith", "Auramoth", "Apophis"), s.map { it.godForm })
        assertEquals(s.sortedBy { it.at }, s)
        assertTrue(s.all { it.words.startsWith("Let him") || it.words.startsWith("Also") || it.words.startsWith("Lastly") })
        assertEquals("sunset", LiberResh.next(eng, ZonedDateTime.of(2027, 3, 15, 13, 0, 0, 0, utc)).key)
        // 00:01 on the 16th: the midnight station of the 15th (the Sun's lower transit, about 00:09) is still ahead
        val n = LiberResh.next(eng, ZonedDateTime.of(2027, 3, 16, 0, 1, 0, 0, utc))
        assertEquals("midnight", n.key); assertEquals(LocalDate.of(2027, 3, 16), n.at.toLocalDate())
        val ny = AstroEngine(Place("Test east", 35.0, -75.0, ZoneId.of("America/New_York")))
        assertEquals("dawn", LiberResh.next(ny, ZonedDateTime.of(2027, 3, 16, 3, 0, 0, 0, ZoneId.of("America/New_York"))).key)
    }

    @Test fun aftercareRestsAndMatching() {
        assertEquals("ARCHIVE-BOOK-SOL-0036", Aftercare.archiveOf("MR-SOL-0036-45")); assertNull(Aftercare.archiveOf("RIT-041")); assertNull(Aftercare.archiveOf(null))
        val ely = listOf("ARCHIVE-BOOK-SOL-0036")
        assertEquals(listOf("ely_mirror"), Aftercare.plansFor(ely, "Mirror Closing Ritual").map { it.key })
        assertEquals(listOf("ely_any"), Aftercare.plansFor(ely, "A working of my own").map { it.key })
        assertEquals(listOf("ely_scroll"), Aftercare.plansFor(ely, "Al-Ahmar's Scroll of Shadows").map { it.key })
        assertTrue(Aftercare.plansFor(listOf("ARCHIVE-BOOK-XXX-0000"), "Mirror Closing Ritual").isEmpty())
        val from = ZonedDateTime.of(2027, 8, 1, 21, 30, 0, 0, utc)
        val edge = Aftercare.plan("ely_edge")!!
        assertEquals(from.plusDays(21), Aftercare.until(from, edge.rests[0]))
        assertEquals(from.plusMonths(1), Aftercare.until(from, Aftercare.plan("rankine_conj")!!.rests[0]))
        val lunar = Aftercare.until(from, Aftercare.plan("ely_release")!!.rests[1], eng)
        assertTrue(Duration.between(from, lunar).toHours() in (29L * 24 + 6)..(29L * 24 + 20))      // one synodic month, 29.27 to 29.83 days
        val r = Aftercare.start(edge, edge.rests[0], from)
        assertEquals(r, Aftercare.decode(Aftercare.encode(r)))
        assertEquals(listOf(r), Aftercare.active(listOf(r), from.plusDays(20)))
        assertTrue(Aftercare.active(listOf(r), from.plusDays(21)).isEmpty())
        Aftercare.PLANS.forEach { p -> assertTrue(p.key, p.rests.isNotEmpty() && p.rests.all { it.page.isNotBlank() }) }
    }
}
