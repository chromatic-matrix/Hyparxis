package net.magus.app
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
class RegimenTest {
    private val start = LocalDate.of(2027, 3, 23)  // a Tuesday
    @Test fun phasesFollowSixLunarMonths() {
        assertEquals(1, Regimen.day(start, start).moon); assertEquals(1, Regimen.day(start, start).phase)
        assertEquals(2, Regimen.day(start, start.plusDays(30)).moon)
        assertEquals(3, Regimen.day(start, start.plusDays(60)).moon); assertEquals(2, Regimen.day(start, start.plusDays(60)).phase)
        assertEquals(6, Regimen.day(start, start.plusDays(176)).moon); assertEquals(3, Regimen.day(start, start.plusDays(176)).phase)
        assertEquals(1, Regimen.day(start, start.plusDays(177)).ceremonialDay)
        assertEquals(6, Regimen.day(start, start.plusDays(182)).ceremonialDay)
        assertEquals(1, Regimen.day(start, start.plusDays(183)).praiseDay)
        assertTrue(Regimen.day(start, start.minusDays(1)).tasks.isEmpty())
    }
    @Test fun dailyTasksMatchTheBook() {
        val keys = { d: LocalDate -> Regimen.day(start, d).tasks.map { it.key } }
        assertEquals(listOf("morning", "evening", "study"), keys(start))                       // Moon 1, Tuesday
        assertTrue("noon" in keys(start.plusDays(130)) && "perfume" in keys(start.plusDays(130)))  // Moon 5
        val consecration = (115..125).map { start.plusDays(it.toLong()) }.filter { "consecration" in keys(it) }
        assertEquals("consecration on exactly one day, the first of Moon 5", 1, consecration.size)
        val sat = start.plusDays(4)  // Saturday
        assertTrue("linen" in keys(sat) && "satperfume" in keys(sat) && "fast" !in keys(sat))
        assertTrue("fast" in keys(sat.plusWeeks(9)))  // Moon 3, Saturday
        assertTrue(Regimen.day(start, start.plusDays(177)).tasks.all { it.page.isNotBlank() })
    }
}
