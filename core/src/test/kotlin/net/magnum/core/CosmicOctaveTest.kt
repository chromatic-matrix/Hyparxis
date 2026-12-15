package net.magnum.core

import org.junit.Assert.assertEquals
import org.junit.Test

class CosmicOctaveTest {
    // Published Cousto values (also the titles of the playlist's Kepler tracks)
    @Test fun reproducesCousto() {
        mapOf("Mercury" to 141.27, "Venus" to 221.23, "Mars" to 144.72, "Jupiter" to 183.58, "Saturn" to 147.85, "Moon" to 210.42,
            "Earth year" to 136.10, "Earth day" to 194.18).forEach { (b, f) -> assertEquals(b, f, CosmicOctave.forBody(b)!!, 0.06) }
    }
    @Test fun rangeIsOneOctave() { CosmicOctave.PERIOD_DAYS.values.forEach { val f = CosmicOctave.hz(it); assert(f >= 120 && f < 240) } }
}
