package net.magnum.core

import org.junit.Assert.assertEquals
import org.junit.Test

class KnockDetectorTest {
    private fun run(d: KnockDetector, from: Long, ms: Long, z: (Long) -> Float): Pair<Int, Long> { var n = 0; var t = from
        while (t < from + ms) { if (d.feed(t, 0f, 0f, z(t))) n++; t += 20 }; return n to t }

    @Test fun aKnockAfterStillnessCounts() { val d = KnockDetector(); var (n, t) = run(d, 0, 600) { 9.81f }
        assertEquals(0, n); if (d.feed(t, 0f, 0f, 12.2f)) n++; assertEquals(1, n) }

    @Test fun ringingAfterAKnockIsNotASecondKnock() { val d = KnockDetector(); var (n, t) = run(d, 0, 600) { 9.81f }
        if (d.feed(t, 0f, 0f, 12.2f)) n++; t += 20; if (d.feed(t, 0f, 0f, 7.9f)) n++; t += 20; if (d.feed(t, 0f, 0f, 11.6f)) n++
        assertEquals(1, n) }

    @Test fun handlingThePhoneDoesNotCount() { val d = KnockDetector(); var (n, t) = run(d, 0, 400) { 9.81f }
        val r = run(d, t, 1500) { 9.81f + (if ((it / 20) % 2 == 0L) 0.9f else -0.9f) }; n += r.first; t = r.second     // carried about: never still
        if (d.feed(t, 0f, 0f, 13f)) n++
        assertEquals(0, n) }

    @Test fun twoKnocksNeedAPauseBetween() { val d = KnockDetector(); var (n, t) = run(d, 0, 600) { 9.81f }
        if (d.feed(t, 0f, 0f, 12.2f)) n++; var r = run(d, t + 20, 400) { 9.81f }; t = r.second
        if (d.feed(t, 0f, 0f, 12.2f)) n++                                           // 420 ms after the first: too soon
        r = run(d, t + 20, 1000) { 9.81f }; t = r.second
        if (d.feed(t, 0f, 0f, 12.2f)) n++                                           // well after: counts
        assertEquals(2, n) }
}
