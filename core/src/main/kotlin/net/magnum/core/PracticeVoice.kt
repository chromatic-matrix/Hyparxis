package net.magnum.core

/**
 * The owner's own recorded voice for Daily practice: the pure rules, kept apart from Android so they can be tested.
 * Recordings are files on the phone only (practice_voice/<item id>.m4a under the app's private files); nothing here sends them anywhere.
 *
 *  - Play order: the items of a set in the set's order, only those with a recording.
 *  - Sleep timer (Bedtime): 5, 10, 20 or 30 minutes. The volume holds at full, then fades over the last [FADE_MS]; at the end the player
 *    stops and is released. With "loop" on, the recordings start again from the first until the timer ends; without a timer, never.
 */
object PracticeVoice {
    const val DIR = "practice_voice"
    val TIMER_MINUTES = listOf(5, 10, 20, 30)
    const val FADE_MS = 30_000L

    fun fileName(itemId: String) = itemId.replace(Regex("[^A-Za-z0-9_-]"), "_") + ".m4a"

    /** The ids of [setIds] that have a recording, in set order, each once. */
    fun queue(setIds: List<String>, recorded: Set<String>): List<String> = setIds.filter { it in recorded }.distinct()

    /** Volume (0..1) with [remainingMs] left on the timer: 1 until the last [fadeMs], then falling along a square curve (it sounds more even
     *  to the ear than a straight line), 0 at the end. */
    fun volumeAt(remainingMs: Long, fadeMs: Long = FADE_MS): Float = when {
        remainingMs <= 0L -> 0f
        fadeMs <= 0L || remainingMs >= fadeMs -> 1f
        else -> (remainingMs.toFloat() / fadeMs).let { it * it }
    }

    /** A sleep timer of [minutes] started at [startedAtMs] (any steady clock, in ms). */
    data class SleepTimer(val minutes: Int, val startedAtMs: Long) {
        val endsAtMs: Long get() = startedAtMs + minutes * 60_000L
        fun remainingMs(nowMs: Long): Long = (endsAtMs - nowMs).coerceAtLeast(0L)
        fun expired(nowMs: Long): Boolean = nowMs >= endsAtMs
        fun volume(nowMs: Long): Float = volumeAt(remainingMs(nowMs))
    }

    /** After recording [index] of [size] ends: the next index, or null to stop. Loops to the first only when [loop] is on and a timer is running. */
    fun next(index: Int, size: Int, loop: Boolean, timerRunning: Boolean): Int? = when {
        size <= 0 -> null
        index + 1 < size -> index + 1
        loop && timerRunning -> 0
        else -> null
    }

    /** "m:ss" left on the timer. */
    fun clock(ms: Long): String { val s = (ms + 999) / 1000; return "%d:%02d".format(s / 60, s % 60) }
}
