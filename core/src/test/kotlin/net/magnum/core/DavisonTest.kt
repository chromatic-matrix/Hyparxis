package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class DavisonTest {
    @Test fun midMomentAndPlace() { val z = ZoneId.of("UTC")
        val a = AstroToolkit.Person("A", ZonedDateTime.of(1990, 1, 1, 0, 0, 0, 0, z), "East", 10.0, 170.0)
        val b = AstroToolkit.Person("B", ZonedDateTime.of(1992, 1, 1, 0, 0, 0, 0, z), "West", 30.0, -170.0)
        val c = AstroToolkit.davison(a, b)
        assertEquals(ZonedDateTime.of(1991, 1, 1, 0, 0, 0, 0, z).toInstant(), c.at.toInstant())
        assertTrue(c.bodies.containsKey("Sun")); assertEquals(280.0, c.bodies.getValue("Sun"), 1.5)   // about 10° Capricorn on 1 January
    }
}
