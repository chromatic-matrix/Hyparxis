package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class TarotSkyTest {
    /** Book T: Two of Wands is Mars in Aries 0-10°, Ten of Swords Sun in Gemini 20-30°, Five of Pentacles Mercury in Taurus 0-10°. */
    @Test fun smallCards() {
        assertEquals(0.0, TarotSky.of("Two of Wands")!!.from!!, 1e-9)
        assertEquals(80.0, TarotSky.of("Ten of Swords")!!.from!!, 1e-9)
        assertEquals(30.0, TarotSky.of("Five of Pentacles")!!.from!!, 1e-9)
        assertEquals(30.0, TarotSky.of("Five of Disks")!!.from!!, 1e-9)
    }
    /** Trumps: the Moon is Pisces, the High Priestess the Moon, the Sun the Sun, the Hanged Man Water. */
    @Test fun trumps() {
        assertEquals("Pisces", TarotSky.of("The Moon")!!.sign); assertEquals("Moon", TarotSky.of("The High Priestess")!!.planet)
        assertEquals("Sun", TarotSky.of("The Sun")!!.planet); assertEquals("Water", TarotSky.of("The Hanged Man")!!.element)
        assertEquals("Leo", TarotSky.of("Strength (Fortitude)")!!.sign); assertEquals("Fire", TarotSky.of("Judgement")!!.element)
    }
    /** Courts span 30° from the 21st degree; the Queen of Wands crosses 0° Aries. */
    @Test fun courtsAndTouches() {
        val q = TarotSky.of("Queen of Wands")!!; assertTrue(q.contains(355.0)); assertTrue(q.contains(15.0)); assertFalse(q.contains(25.0))
        val bodies = mapOf("Sun" to 5.0, "Mars" to 200.0)
        assertEquals(listOf("Sun"), TarotSky.touches(TarotSky.of("Two of Wands")!!, bodies))
        assertEquals(listOf("Mars"), TarotSky.touches(TarotSky.of("The Tower")!!, bodies))
        assertEquals("page", TarotSky.of("Page of Cups")!!.kind)
    }
}
