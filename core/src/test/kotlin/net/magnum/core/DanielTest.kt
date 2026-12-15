package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class DanielTest {
    @Test fun julianCalendarAgainstKnownDates() {
        assertEquals(Triple(2026, 1, 1), Daniel.julian(LocalDate.of(2026, 1, 14)))          // 13 days apart from 1900 to 2099
        assertEquals(Triple(1582, 10, 5), Daniel.julian(LocalDate.of(1582, 10, 15)))        // the Gregorian reform: 10 days
        assertEquals(Triple(1917, 10, 25), Daniel.julian(LocalDate.of(1917, 11, 7)))        // the October Revolution, a well-known double date
        assertEquals(Triple(2100, 2, 29), Daniel.julian(LocalDate.of(2100, 3, 14)))         // 2100 is a leap year only in the Julian calendar
        assertEquals(Triple(2100, 3, 1), Daniel.julian(LocalDate.of(2100, 3, 15)))          // 14 days apart from then on
        var d = LocalDate.of(1890, 1, 1)
        repeat(3000) { val (y, m, dd) = Daniel.julian(d); assertEquals(d, Daniel.fromJulian(y, m, dd)); d = d.plusDays(29) }
    }
    @Test fun syriacMonthsFollowTheSolarYear() {
        assertEquals(12, Daniel.SYRIAC.size); assertEquals("Kanun al-Awwal", Daniel.syriac(LocalDate.of(2026, 12, 2)).name)
        assertEquals("Tishrin al-Thani", Daniel.syriac(LocalDate.of(2026, 12, 2), old = true).name)      // 19 November in the old reckoning
        assertEquals(19, Daniel.syriac(LocalDate.of(2026, 12, 2), old = true).day)
        assertEquals("Nisan", Daniel.syriac(LocalDate.of(2027, 4, 30)).name); assertEquals("Tishrin al-Awwal", Daniel.syriac(LocalDate.of(2027, 10, 1)).name)
    }
    @Test fun lunarDayByTheUmmAlQuraCalendar() {
        val a = Daniel.lunarDay(LocalDate.of(2024, 7, 7))!!; assertEquals(Triple(1, 1, 1446), Triple(a.day, a.month, a.year)); assertEquals("Muharram", a.monthName)
        val b = Daniel.lunarDay(LocalDate.of(2024, 3, 11))!!; assertEquals(Triple(1, 9, 1445), Triple(b.day, b.month, b.year)); assertEquals("Ramadan", b.monthName)
        var d = LocalDate.of(2020, 1, 1)
        repeat(4000) { val l = Daniel.lunarDay(d)!!; assertTrue(l.day in 1..30 && l.month in 1..12)
            val next = Daniel.lunarDay(d.plusDays(1))!!; assertTrue("$d", next.day == l.day + 1 || (next.day == 1 && l.day >= 29)); d = d.plusDays(1) }
    }
    @Test fun yearEntryIsTheLastNewYearOnOrBeforeToday() {
        val t = LocalDate.of(2026, 12, 2)
        assertEquals(LocalDate.of(2026, 10, 1), Daniel.yearEntry(Daniel.NewYear.TISHRIN, t)); assertEquals(DayOfWeek.THURSDAY, LocalDate.of(2026, 10, 1).dayOfWeek)
        assertEquals(LocalDate.of(2026, 1, 1), Daniel.yearEntry(Daniel.NewYear.JANUARY, t))
        assertEquals(LocalDate.of(2025, 10, 1), Daniel.yearEntry(Daniel.NewYear.TISHRIN, LocalDate.of(2026, 9, 30)))
        assertEquals(LocalDate.of(2026, 10, 1), Daniel.yearEntry(Daniel.NewYear.TISHRIN, LocalDate.of(2026, 10, 1)))
        assertEquals(LocalDate.of(2026, 10, 14), Daniel.yearEntry(Daniel.NewYear.TISHRIN, t, old = true))                      // 1 October Julian
        assertEquals(LocalDate.of(2025, 10, 14), Daniel.yearEntry(Daniel.NewYear.TISHRIN, LocalDate.of(2026, 10, 13), old = true))
        val m = Daniel.yearEntry(Daniel.NewYear.MUHARRAM, LocalDate.of(2024, 12, 2))!!; assertEquals(LocalDate.of(2024, 7, 7), m)
        val l = Daniel.lunarDay(Daniel.yearEntry(Daniel.NewYear.MUHARRAM, t)!!)!!; assertEquals(1 to 1, l.day to l.month)
        assertEquals("Thursday", Daniel.weekdayName(DayOfWeek.THURSDAY))
    }
    @Test fun nameReckonings() {
        // محمد = 40+8+40+4 = 92; 92 mod 12 = 8 -> Scorpio. علي = 70+30+10 = 110; (92+110) mod 7 = 6 -> Venus.
        val s = Daniel.birthSign("محمد")!!; assertEquals(92, s.sum); assertEquals(8, s.remainder); assertEquals("Scorpio", s.result)
        val p = Daniel.rulingPlanet("محمد", "علي")!!; assertEquals(202, p.sum); assertEquals(6, p.remainder); assertEquals("Venus", p.result)
        // No remainder: يحيى = 10+8+10+10 = 38? use a constructed 12: يب = 10+2
        val z = Daniel.birthSign("يب")!!; assertEquals(0, z.remainder); assertNull("the book does not state the zero case", z.result); assertTrue(z.note.contains("not from this book"))
        val seven = Daniel.rulingPlanet("ه", "ب")!!; assertEquals(0, seven.remainder); assertEquals("Saturn", seven.result); assertTrue(seven.note.contains("inference"))
        assertNull(Daniel.birthSign("")); assertNull(Daniel.birthSign("abc")); assertNull(Daniel.rulingPlanet("محمد", ""))
    }
    /** pdf 12: travel reckoning. The book prints no worked number; these check the arithmetic and that every weekday answers. */
    @Test fun travelReckoning() {
        val t = Daniel.travel("محمد", java.time.DayOfWeek.SATURDAY)!!
        assertEquals(92 + Arabic.abjad("السبت"), t.sum); assertEquals(t.sum % 3, t.remainder); assertEquals(3, t.divisor)
        java.time.DayOfWeek.values().forEach { assertNotNull(Daniel.travel("محمد", it)!!.result); assertNotNull(Daniel.ILLNESS[it]) }
        assertNull(Daniel.travel("abc", java.time.DayOfWeek.MONDAY))
    }
}
