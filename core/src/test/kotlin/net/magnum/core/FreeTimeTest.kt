package net.magnum.core
import org.junit.Assert.*
import org.junit.Test
import java.time.*
class FreeTimeTest {
    private val z = HOME.zone
    private fun h(d: LocalDate, a: String, b: String) = PlanetaryHour(1, "Sun", ZonedDateTime.of(d, LocalTime.parse(a), z), ZonedDateTime.of(d, LocalTime.parse(b), z), true)
    @Test fun defaultScheduleMatchesThePlan() {
        val f = FreeTime.DEFAULT; val wed = LocalDate.of(2026, 11, 25); val mon = LocalDate.of(2026, 11, 23)
        assertTrue(f.isFree(h(wed, "07:00", "08:05"))); assertFalse(f.isFree(h(wed, "11:00", "12:05"))); assertFalse(f.isFree(h(wed, "14:00", "15:05")))
        assertTrue(f.isFree(h(wed, "21:50", "22:50"))); assertFalse(f.isFree(h(wed, "03:00", "04:00")))
        assertTrue(f.isFree(h(mon, "14:00", "15:05")))
    }
    @Test fun customSchedule() {
        val f = FreeTime(setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), LocalTime.of(9, 0), LocalTime.of(17, 0))
        val wed = LocalDate.of(2026, 11, 25)
        assertTrue(f.isFree(h(wed, "07:30", "08:30"))); assertFalse(f.isFree(h(wed, "12:00", "13:00"))); assertTrue(f.isFree(h(wed, "18:00", "19:00")))
        assertTrue(f.isFree(h(LocalDate.of(2026, 11, 28), "12:00", "13:00")))
    }
    @Test fun settingsValidation() {
        assertNull(Settings.check(HOME.lat, HOME.lon, HOME.zone.id))
        assertNotNull(Settings.check(78.0, 15.0, "Arctic/Longyearbyen")); assertNotNull(Settings.check(10.0, 200.0, "UTC")); assertNotNull(Settings.check(10.0, 10.0, "Mars/Olympus"))
        assertEquals(HOME, AstroEngine().place)
    }
}
