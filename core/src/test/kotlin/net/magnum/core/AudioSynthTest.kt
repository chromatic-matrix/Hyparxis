package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class AudioSynthTest {
    private fun rms(a: ShortArray, from: Int, to: Int) = Math.sqrt((from until to).sumOf { a[it].toDouble() * a[it] } / (to - from))
    @Test fun bellStrikesAndDecays() {
        val b = AudioSynth.bell(440.0, 4.0); assertEquals(4 * AudioSynth.RATE, b.size)
        val early = rms(b, 0, 4410); val late = rms(b, b.size - 4410, b.size)
        assertTrue(early > 2000); assertTrue("decays: $early -> $late", late < early / 10)
        assertTrue(b.all { abs(it.toInt()) <= 32767 })
    }
    @Test fun silentMixIsSilentAndLayersSound() {
        val buf = ShortArray(44100); val s = AudioSynth.Scape(1); s.fill(buf, AudioSynth.Mix()); assertTrue(buf.all { it == 0.toShort() })
        listOf(AudioSynth.Mix(drone = 1f), AudioSynth.Mix(rain = 1f), AudioSynth.Mix(surf = 1f), AudioSynth.Mix(wind = 1f)).forEach { m ->
            val x = AudioSynth.Scape(2); val b = ShortArray(44100); repeat(4) { x.fill(b, m) }   // levels fade in over ~0.1 s
            assertTrue("$m audible ${rms(b, 0, b.size)}", rms(b, 0, b.size) > 300) }
    }
    @Test fun bellPlan() {
        assertEquals(listOf(0, 300, 600, 900, 1200), AudioSynth.bellTimes(20, 5))
        assertEquals(listOf(0, 600), AudioSynth.bellTimes(10, 0)); assertEquals(listOf(0, 420, 600), AudioSynth.bellTimes(10, 7))
    }
}
