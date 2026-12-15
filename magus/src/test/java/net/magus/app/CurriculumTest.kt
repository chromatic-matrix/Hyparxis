package net.magus.app
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
class CurriculumTest {
    @Test fun sixMonthGrade() {
        val s = LocalDate.of(2026, 12, 1)
        assertFalse(Curriculum.progress(s, LocalDate.of(2027, 5, 31), 6).ready)
        assertTrue(Curriculum.progress(s, LocalDate.of(2027, 6, 1), 6).ready)
        assertEquals(5, Curriculum.progress(s, LocalDate.of(2027, 5, 31), 6).monthsDone)
        assertEquals(LocalDate.of(2027, 6, 1), Curriculum.progress(s, s, 6).eligibleOn)
        assertEquals(0, Curriculum.progress(s, s.minusDays(3), 6).daysDone)
        assertFalse(Curriculum.progress(s, s.plusYears(3), null).ready)
    }
}
