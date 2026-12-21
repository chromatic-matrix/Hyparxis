package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.MonthDay
import java.time.ZoneId
import java.time.ZonedDateTime

/** The arithmetic Kemet adds to Clark's tables. Season rows are as Table 13 prints them; nothing else from the book is needed. */
class KemetTest {
    private fun season(ord: Int, sign: String, neter: String, trop: String, sid: String) =
        Kemet.TimeRow(ord, "season", ord, sign, "", sign, neter, trop, "", sid, null, "{}", "151-154", "117-120", "")
    private val t13 = listOf(
        season(0, "Aries", "Asar", "03-21", "04-14"), season(1, "Taurus", "Het-Her", "04-20", "05-16"), season(2, "Gemini", "Djehuti", "05-21", "06-16"),
        season(3, "Cancer", "Nebt-Het", "06-22", "07-17"), season(4, "Leo", "Heru", "07-23", "08-17"),
        Kemet.TimeRow(5, "season", 5, "Sopdet (Epagomenae)", "", "", "Sopdet", "08-03", "", "08-03", null, "{}", "151-154", "117-120", ""),
        season(6, "Virgo", "Geb", "08-23", "09-18"), season(7, "Libra", "Auset", "09-23", "10-18"), season(8, "Scorpio", "Anpu", "10-24", "11-17"),
        season(9, "Sagittarius", "Sekhmet-Bast", "11-23", "12-17"), season(10, "Capricorn", "Set", "12-22", "01-15"),
        season(11, "Aquarius", "Maat", "01-20", "02-14"), season(12, "Pisces", "Nut", "02-19", "03-15"))

    @Test fun pages() {
        assertEquals("p. 198-201 (PDF 232-235)", Kemet.pageLabel("232-235", "198-201"))
        assertEquals("PDF p. 9", Kemet.pageLabel("9", ""))
        assertEquals("no page in the record", Kemet.pageLabel("", ""))
        assertEquals("198-201", Kemet.bookPageOf("232-235")); assertEquals("", Kemet.bookPageOf("9")); assertEquals("p. 3 (PDF 37)", Kemet.pageOf("37"))
    }

    @Test fun lunarDayByTwelveDegrees() {
        assertEquals(1, Kemet.lunarDay(0.0)); assertEquals(1, Kemet.lunarDay(12.0)); assertEquals(2, Kemet.lunarDay(12.1))
        assertEquals(8, Kemet.lunarDay(90.0)); assertEquals(15, Kemet.lunarDay(180.0)); assertEquals(16, Kemet.lunarDay(180.5))
        assertEquals(30, Kemet.lunarDay(359.9)); assertEquals(1, Kemet.lunarDay(360.0))
        assertEquals(1, Kemet.lunarQuarter(10.0)); assertEquals(2, Kemet.lunarQuarter(90.0)); assertEquals(4, Kemet.lunarQuarter(359.0))
    }

    @Test fun seasonByPrintedDates() {
        assertEquals("Sagittarius", Kemet.seasonByDate(t13, LocalDate.of(2026, 12, 21), false)?.sign)
        assertEquals("Capricorn", Kemet.seasonByDate(t13, LocalDate.of(2026, 12, 22), false)?.sign)
        assertEquals("Sagittarius", Kemet.seasonByDate(t13, LocalDate.of(2027, 1, 14), true)?.sign)   // sidereal Capricorn begins 15 January
        assertEquals("Capricorn", Kemet.seasonByDate(t13, LocalDate.of(2027, 1, 15), true)?.sign)
        assertEquals("Pisces", Kemet.seasonByDate(t13, LocalDate.of(2027, 3, 20), false)?.sign)
        assertEquals("Leo", Kemet.seasonByDate(t13, LocalDate.of(2027, 8, 10), false)?.sign)          // Sopdet's row has no sign and is never a season
        assertEquals(12, Kemet.seasons(t13).size)
        assertEquals("Set", Kemet.seasonOfSign(t13, "Capricorn")?.deity)
    }

    @Test fun nextDates() {
        assertEquals(LocalDate.of(2026, 12, 22), Kemet.nextOn(MonthDay.of(12, 22), LocalDate.of(2026, 12, 21)))
        assertEquals(LocalDate.of(2027, 3, 21), Kemet.nextOn(MonthDay.of(3, 21), LocalDate.of(2026, 12, 21)))
        assertEquals(LocalDate.of(2026, 12, 21), Kemet.nextOn(MonthDay.of(12, 21), LocalDate.of(2026, 12, 21)))
        assertNull(Kemet.md("")); assertEquals(MonthDay.of(1, 15), Kemet.md("01-15"))
        val up = Kemet.upcoming(t13, LocalDate.of(2026, 12, 21), 40)
        assertEquals(LocalDate.of(2026, 12, 22), up.first().date)
        assertTrue(up.first().title.contains("Set"))
        assertTrue(up.all { !it.date.isBefore(LocalDate.of(2026, 12, 21)) && !it.date.isAfter(LocalDate.of(2027, 1, 30)) })
    }

    @Test fun lunarMonthFromSopdet() {
        val eng = AstroEngine(Place("Greenwich", 51.4769, 0.0, ZoneId.of("UTC")))
        // the New Moons after 3 August 2026 fall on 12 August, 11 September, 10 October, 9 November and 9 December 2026
        val m = Kemet.lunarMonth(eng, ZonedDateTime.of(2026, 12, 21, 12, 0, 0, 0, ZoneId.of("UTC")), MonthDay.of(8, 3))
        assertEquals(LocalDate.of(2026, 8, 12), m.yearStart.toLocalDate())
        assertEquals(5, m.month)
        assertEquals(LocalDate.of(2026, 12, 9), m.since.toLocalDate())
        val before = Kemet.lunarMonth(eng, ZonedDateTime.of(2026, 8, 5, 12, 0, 0, 0, ZoneId.of("UTC")), MonthDay.of(8, 3))
        assertTrue("month ${before.month}", before.month == 0 || before.month == 12)   // between the rising and the first New Moon: last year's end
        assertTrue(before.nextYearStart.isAfter(ZonedDateTime.of(2026, 8, 5, 12, 0, 0, 0, ZoneId.of("UTC"))))
    }
}
