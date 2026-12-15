package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class EgyptianDayTest {
    @Test fun bookAlignment() {      // the record's own checks: Paope 1 = 31 August, Tobe 1 = 29 November, Mesore 30 = 26 July, Epagomenal 27-31 July
        assertEquals("Djehuti" to 1, EgyptianDay.of(LocalDate.of(2026, 8, 1)).let { it.month to it.day })
        assertEquals("Paope" to 1, EgyptianDay.of(LocalDate.of(2026, 8, 31)).let { it.month to it.day })
        assertEquals("Tobe" to 1, EgyptianDay.of(LocalDate.of(2026, 11, 29)).let { it.month to it.day })
        assertEquals("Mesore" to 30, EgyptianDay.of(LocalDate.of(2027, 7, 26)).let { it.month to it.day })
        val e = EgyptianDay.of(LocalDate.of(2027, 7, 31)); assertTrue(e.epagomenal); assertEquals(5, e.day); assertEquals(364, e.index)
        assertEquals(EgyptianDay.index(LocalDate.of(2028, 2, 28)), EgyptianDay.index(LocalDate.of(2028, 2, 29)))
        assertEquals(EgyptianDay.index(LocalDate.of(2027, 3, 1)), EgyptianDay.index(LocalDate.of(2028, 3, 1)))
    }
    @Test fun hours() { val z = ZoneId.of("UTC"); val r = ZonedDateTime.of(2026, 12, 13, 6, 0, 0, 0, z); val s = r.plusHours(12)
        assertEquals(1 to "Maat", EgyptianDay.hour(r, r, s)); assertEquals(10, EgyptianDay.hour(r.plusHours(9).plusMinutes(30), r, s)!!.first)
        assertNull(EgyptianDay.hour(s, r, s)); assertTrue(EgyptianDay.incense(r.plusHours(6), r, s).startsWith("myrrh")) }
}

class EgyptianLunarTest {
    @Test fun dayAndRecitation() {
        val n = LocalDate.of(2026, 12, 9)
        assertEquals(1, EgyptianLunar.day(n, n)); assertEquals(6, EgyptianLunar.day(n, n.plusDays(5)))
        assertEquals("lunar day 6", EgyptianLunar.recitation(6, 15, 29)); assertNull(EgyptianLunar.recitation(7, 15, 29))
        assertTrue(EgyptianLunar.recitation(29, 15, 29)!!.startsWith("the month's end"))
    }
}
