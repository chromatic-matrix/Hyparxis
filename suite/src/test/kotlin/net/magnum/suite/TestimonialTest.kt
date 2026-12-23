package net.magnum.suite

import net.magnum.core.AstroEngine
import net.magnum.core.Place
import net.magnum.core.Testimonial
import net.magnum.core.Testimonial.Season
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.ZoneId
import java.time.ZonedDateTime

/** Names of this hour: the book's own worked example, its dates, its letter counts, and real skies through a whole year. */
@RunWith(RobolectricTestRunner::class) @Config(sdk = [34], application = android.app.Application::class)
class TestimonialTest {
    private val b by lazy { Testimonial.parse(RuntimeEnvironment.getApplication().assets.open("testimonial.json").bufferedReader().readText()) }
    private fun Collection<Testimonial.Line>.of(w: String) = first { it.what == w }.name
    @Test fun theBooksExample() { val n = Testimonial.names(b, Testimonial.Moment(Season.SPRING, true, 3, 1, 4, 1, 1, mapOf("Saturn" to 1)))
        assertEquals("RAMEFUS", n.of("Hour 3 of the day")); assertEquals("AASSAR", n.of("Monday")); assertEquals("PENAYOTH", n.of("God (Adonay)")); assertEquals("PANYTUR", n.of("April"))
        assertEquals("BYR", n.of("Day 1 of the Moon")); assertEquals("SEMORETH", n.of("Saturn in Taurus")); assertTrue(n.none { it.what.contains("night") }) }
    @Test fun seasons() { assertEquals(Season.SUMMER, Testimonial.seasonByDate(7, 10)); assertEquals(Season.AUTUMN, Testimonial.seasonByDate(12, 23)); assertEquals(Season.WINTER, Testimonial.seasonByDate(12, 24))
        assertEquals(Season.WINTER, Testimonial.seasonByDate(3, 23)); assertEquals(Season.SPRING, Testimonial.seasonByDate(3, 24)); assertEquals(Season.WINTER, Testimonial.seasonBySun(271.0)); assertEquals(Season.SUMMER, Testimonial.seasonBySun(130.0)) }
    @Test fun letterCounts() { fun c(l: Char, k: Int) = Testimonial.revolutions(b, l, k).map { it.length }
        assertEquals(listOf(3, 9, 27), c('י', 3)); assertEquals(listOf(2, 5, 13, 34, 89), c('ה', 5)); assertEquals(listOf(3, 9, 26), c('ו', 3)); assertEquals("יודואודלת", Testimonial.revolutions(b, 'י', 2)[1]) }
    @Test fun aYearOfRealMoments() { val eng = AstroEngine(Place("Greenwich", 51.4769, 0.0, ZoneId.of("Europe/London"))); val z = ZonedDateTime.of(2026, 1, 1, 5, 30, 0, 0, ZoneId.of("Europe/London"))
        for (i in 0 until 60) { val t = z.plusDays(i * 6L).plusHours(i * 5L); val m = Testimonial.moment(eng, t, i % 2 == 0)
            assertTrue(m.hour in 1..12 && m.lunarDay in 1..30 && m.mansion in 1..28 && m.signs.size == 7); val n = Testimonial.names(b, m)
            assertTrue("$t ${n.size}", n.size >= 60); assertEquals(8, n.map { it.group }.toSet().size); assertTrue(n.all { it.name.isNotBlank() && it.page.isNotBlank() }) }
        assertEquals(1, Testimonial.moment(eng, ZonedDateTime.parse("2026-12-09T12:00:00Z"), false).lunarDay) }
    @Test fun spirits() { assertEquals(65, b.spirits.size); assertTrue(b.spirits.all { it.office.isNotBlank() }); assertEquals(2, b.rites.size) }
}
