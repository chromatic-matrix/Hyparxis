package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class SkyGeometryTest {
    @Test fun separationWraps() { assertEquals(20.0, SkyGeometry.separation(350.0, 10.0), 1e-9); assertEquals(180.0, SkyGeometry.separation(0.0, 180.0), 1e-9) }
    @Test fun findsTheClosestAspectOnly() {
        val hits = SkyGeometry.aspects(mapOf("Sun" to 247.0, "Moon" to 125.0, "Mars" to 142.0))
        val sm = hits.single { it.a == "Sun" && it.b == "Moon" }; assertEquals("trine", sm.aspect); assertEquals(2.0, sm.orb, 1e-9)
        assertTrue(hits.none { it.a == "Sun" && it.b == "Mars" })   // 105°: outside every orb
        assertTrue(hits.none { it.a == "Moon" && it.b == "Mars" })   // 17°: wider than the 8° conjunction orb
    }
    @Test fun orbsRespected() {
        val hits = SkyGeometry.aspects(mapOf("A" to 0.0, "B" to 93.0, "C" to 185.0))
        assertTrue(hits.any { it.a == "A" && it.b == "B" && it.aspect == "square" && kotlin.math.abs(it.orb - 3.0) < 1e-9 })
        assertTrue(hits.any { it.a == "A" && it.b == "C" && it.aspect == "opposite" })
        assertTrue(hits.any { it.a == "B" && it.b == "C" && it.aspect == "square" })   // 92°
    }
    @Test fun formats() { assertEquals("22°05′ Leo", SkyGeometry.format(142.0833334)); assertEquals("0°00′ Aries", SkyGeometry.format(360.0)) }
    @Test fun retrogradeSign() { assertTrue(SkyGeometry.dailyMotion(10.0, 9.5, 12.0) < 0); assertEquals(2.0, SkyGeometry.dailyMotion(359.0, 1.0, 24.0), 1e-9) }
}
