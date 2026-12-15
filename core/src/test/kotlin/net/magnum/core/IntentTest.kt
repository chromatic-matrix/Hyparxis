package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class IntentTest {
    @Test fun checks() {
        assertTrue(Intent.check("I am calm, clear and strong in my practice").all { it.ok })
        val bad = Intent.check("I will not be afraid")
        assertFalse(bad[1].ok); assertFalse(bad[2].ok)
        assertFalse(Intent.check("Wealth flows")[0].ok)
        val t = LocalDate.of(2026, 12, 13)
        val log = listOf("2026-12-13", "2026-12-13", "2026-12-12", "2026-12-11", "2026-12-09")
        assertEquals(2, Intent.countToday(log, t)); assertEquals(3, Intent.streak(log, t))
        assertEquals(2, Intent.streak(listOf("2026-12-12", "2026-12-11"), t))
    }
}
