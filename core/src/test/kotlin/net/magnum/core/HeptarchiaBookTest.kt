package net.magnum.core

import org.junit.Assert.assertEquals
import org.junit.Test

class HeptarchiaBookTest {
    private fun e(name: String, role: String, day: String, hour: String) =
        HeptarchiaBook.Entity(name, role, day, HeptarchiaBook.DAY_PLANET.getValue(day), hour, "19-20", "", "", "", "", "", "")
    private val bobogel = e("BOBOGEL", "King", "Sunday", "Sun")
    private val bornogo = e("BORNOGO", "Prince", "Sunday", "Venus")
    private val bralges = e("BRALGES", "Prince", "Monday", "Saturn")

    @Test fun hourSequenceMatchesTheBooksQuickTable() {   // p. 55, hours 1-8 at the equinox
        assertEquals(listOf("Sun", "Venus", "Mercury", "Moon", "Saturn", "Jupiter", "Mars", "Sun"), HeptarchiaBook.hourSequence("Sun").take(8))
        assertEquals(listOf("Moon", "Saturn", "Jupiter", "Mars", "Sun", "Venus", "Mercury", "Moon"), HeptarchiaBook.hourSequence("Moon").take(8))
        assertEquals(listOf("Saturn", "Jupiter", "Mars", "Sun", "Venus", "Mercury", "Moon", "Saturn"), HeptarchiaBook.hourSequence("Saturn").take(8))
        // the next day's first hour follows on from the 24th (the week order arises from the Chaldean hours)
        assertEquals("Moon", HeptarchiaBook.CHALDEAN[(HeptarchiaBook.CHALDEAN.indexOf(HeptarchiaBook.hourSequence("Sun")[23]) + 1) % 7])
    }

    @Test fun kingAndPrinceHours() {
        assertEquals(listOf(1, 8, 15, 22), HeptarchiaBook.hourNumbers(bobogel))
        // the book's example: Sunday at the equinox, Bornogo works in the Venus hour = 7:00-8:00 and 14:00-15:00 (hours 2 and 9)
        assertEquals(listOf(2, 9, 16, 23), HeptarchiaBook.hourNumbers(bornogo))
        assertEquals(listOf(2, 9, 16, 23), HeptarchiaBook.hourNumbers(bralges))
    }

    @Test fun ladder() {
        assertEquals(HeptarchiaBook.Level.BEST, HeptarchiaBook.level(bornogo, "Sun", "Venus"))
        assertEquals(HeptarchiaBook.Level.GOOD, HeptarchiaBook.level(bornogo, "Sun", "Sun"))
        assertEquals(HeptarchiaBook.Level.ACCEPTABLE, HeptarchiaBook.level(bornogo, "Sun", "Mars"))
        assertEquals(HeptarchiaBook.Level.BACKUP, HeptarchiaBook.level(bornogo, "Moon", "Venus"))
        assertEquals(HeptarchiaBook.Level.NONE, HeptarchiaBook.level(bornogo, "Moon", "Mars"))
        assertEquals(HeptarchiaBook.Level.BEST, HeptarchiaBook.level(bobogel, "Sun", "Sun"))
        assertEquals(HeptarchiaBook.Level.BACKUP, HeptarchiaBook.level(bobogel, "Mars", "Sun"))
        val now = HeptarchiaBook.workable(listOf(bralges, bornogo, bobogel), "Sun", "Venus")
        assertEquals(listOf("BORNOGO" to HeptarchiaBook.Level.BEST, "BOBOGEL" to HeptarchiaBook.Level.ACCEPTABLE), now.map { it.first.name to it.second })  // Bralges needs a Saturn hour
    }

    @Test fun windowsOnlyOnTheEntitysDay() {
        val z = java.time.ZonedDateTime.of(2026, 3, 22, 6, 0, 0, 0, java.time.ZoneId.of("UTC"))
        val hours = HeptarchiaBook.hourSequence("Sun").mapIndexed { i, r -> PlanetaryHour(i + 1, r, z.plusHours(i.toLong()), z.plusHours(i + 1L), i < 12) }
        assertEquals(listOf(2, 9, 16, 23), HeptarchiaBook.windows(hours, bornogo).map { it.index })
        assertEquals(7, HeptarchiaBook.windows(hours, bornogo).first().start.hour)
        assertEquals(emptyList<PlanetaryHour>(), HeptarchiaBook.windows(hours, bralges))
    }
}
