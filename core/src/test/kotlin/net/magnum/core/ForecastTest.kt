package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class ForecastTest {
    @Test fun wholeSignHouse() { assertEquals(1, Forecast.house(5.0, 3.0)); assertEquals(12, Forecast.house(355.0, 3.0)); assertEquals(5, Forecast.house(125.0, 3.0)) }
    @Test fun progressionIsADayPerYear() {
        val b = ZonedDateTime.of(2000, 1, 1, 0, 0, 0, 0, ZoneId.of("UTC"))
        val p = Forecast.progressedDate(b, b.plusYears(30)); assertEquals(30.0, java.time.Duration.between(b, p).toHours() / 24.0, 0.05)
    }
    @Test fun houseNumberMatchesWholeNumbersOnly() {
        val e = Forecast.Event("g", "t", "d", listOf(listOf("Transit: Saturn through house 1 /")))
        val entries = listOf(listOf("Transit: Saturn through house 1 / sign Aries / aspecting Mars", "i", "v", "p"), listOf("Transit: Saturn through house 11 / sign Aquarius", "i", "v", "p"))
        assertEquals(1, Forecast.match(entries, e).size)
    }
}
