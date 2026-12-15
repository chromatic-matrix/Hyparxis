package net.magnum.suite

import org.junit.Assert.assertEquals
import org.junit.Test

class CandleTest {
    @Test fun burnsByTheClock() {
        val lit = 1_000_000L
        assertEquals(0f, candleBurned(0L, 60, lit), 0f)                              // never lit
        assertEquals(0f, candleBurned(lit, 60, lit), 0f)                             // just lit
        assertEquals(0.5f, candleBurned(lit, 60, lit + 30 * 60_000L), 1e-6f)         // half an hour into an hour
        assertEquals(1f, candleBurned(lit, 60, lit + 5 * 3_600_000L), 0f)            // long out: stays burned, never more than all
        assertEquals(0f, candleBurned(lit, 60, lit - 60_000L), 0f)                   // a clock set back does not un-burn below nothing
        assertEquals(1f / 7f, candleBurned(lit, 10080, lit + 1440 * 60_000L), 1e-6f) // one day of a seven-day candle
    }
}
