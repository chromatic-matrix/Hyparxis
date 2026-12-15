package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class SevenSpheresTest {
    @Test fun eachSphereFallsOnItsOwnDay() {
        val c = SevenSpheres.cycle(LocalDate.of(2026, 12, 2))           // a Wednesday: the cycle starts the next day
        assertEquals(LocalDate.of(2026, 12, 3), c[0].date)
        val day = mapOf("Jupiter" to DayOfWeek.THURSDAY, "Mars" to DayOfWeek.TUESDAY, "Sun" to DayOfWeek.SUNDAY, "Venus" to DayOfWeek.FRIDAY, "Mercury" to DayOfWeek.WEDNESDAY, "Moon" to DayOfWeek.MONDAY, "Saturn" to DayOfWeek.SATURDAY)
        c.forEach { assertEquals(it.planet, day.getValue(it.planet), it.date.dayOfWeek) }
        assertTrue(c.last().optional); assertEquals(30, java.time.temporal.ChronoUnit.DAYS.between(c.first().date, c.last().date))
        assertEquals(LocalDate.of(2026, 12, 3), SevenSpheres.cycle(LocalDate.of(2026, 12, 3)).first().date)
        assertTrue(SevenSpheres.cycle(LocalDate.of(2026, 12, 2), AstroEngine()).all { it.waxing != null })
    }
}
