package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

/** The rules for playing the owner's recordings: set order, the sleep timer and its fade, looping. */
class PracticeVoiceTest {
    @Test fun queueKeepsSetOrderAndOnlyRecordedItems() {
        assertEquals(listOf("b", "d"), PracticeVoice.queue(listOf("a", "b", "c", "d", "b"), setOf("d", "b", "x")))
        assertEquals(emptyList<String>(), PracticeVoice.queue(listOf("a"), emptySet()))
    }

    @Test fun fadeOverTheLastThirtySeconds() {
        assertEquals(1f, PracticeVoice.volumeAt(10 * 60_000L), 0f)
        assertEquals(1f, PracticeVoice.volumeAt(30_000L), 0f)
        assertEquals(0.25f, PracticeVoice.volumeAt(15_000L), 1e-6f)
        assertEquals(0f, PracticeVoice.volumeAt(0L), 0f); assertEquals(0f, PracticeVoice.volumeAt(-5L), 0f)
        var last = 1f
        for (ms in 30_000L downTo 0L step 500L) { val v = PracticeVoice.volumeAt(ms); assertTrue(v <= last); last = v }
    }

    @Test fun sleepTimer() {
        assertEquals(listOf(5, 10, 20, 30), PracticeVoice.TIMER_MINUTES)
        val t = PracticeVoice.SleepTimer(5, 1_000L)
        assertEquals(301_000L, t.endsAtMs); assertFalse(t.expired(300_999L)); assertTrue(t.expired(301_000L))
        assertEquals(1f, t.volume(1_000L), 0f); assertEquals(0f, t.volume(400_000L), 0f); assertEquals(0L, t.remainingMs(400_000L))
        assertEquals("5:00", PracticeVoice.clock(300_000L)); assertEquals("0:01", PracticeVoice.clock(1L))
    }

    @Test fun loopOnlyWhileATimerRuns() {
        assertEquals(1, PracticeVoice.next(0, 3, loop = false, timerRunning = false))
        assertNull(PracticeVoice.next(2, 3, loop = false, timerRunning = true))
        assertNull(PracticeVoice.next(2, 3, loop = true, timerRunning = false))
        assertEquals(0, PracticeVoice.next(2, 3, loop = true, timerRunning = true))
        assertNull(PracticeVoice.next(0, 0, loop = true, timerRunning = true))
    }

    @Test fun fileNamesAreSafe() { assertEquals("DP-1c1c527741e7.m4a", PracticeVoice.fileName("DP-1c1c527741e7")); assertEquals("a_b.m4a", PracticeVoice.fileName("a/b")) }
}
