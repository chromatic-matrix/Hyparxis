package net.magnum.suite

import net.magnum.core.AstroEngine
import net.magnum.core.Daily
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * "From this moment": the planetary day and hour of a moment, from the app's own engine (AstroEngine: unequal hours from sunrise,
 * Chaldean order, at the place set in the app). The plate prints only what the tradition assigns; nothing here claims an effect.
 */
object PlateMoment {
    data class Info(val at: ZonedDateTime, val day: String, val hour: String, val hourStart: ZonedDateTime, val hourEnd: ZonedDateTime, val isDay: Boolean, val index: Int) {
        /** The line printed in the lower margin (the renderer sets it in capitals). */
        val caption: String get() = "${at.format(DATE)} · ${at.format(TIME)} · day of ${of(day)} · hour of ${of(hour)}"
    }

    private val DATE = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", java.util.Locale.ENGLISH)
    private val TIME = DateTimeFormatter.ofPattern("h:mm a", java.util.Locale.ENGLISH)
    val CLOCK: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE d MMM yyyy, h:mm a", java.util.Locale.ENGLISH)

    /** "the Sun" and "the Moon"; other planets by name. */
    fun of(p: String): String = if (p == "Sun" || p == "Moon") "the $p" else p

    fun info(epochSeconds: Long): Info? = runCatching {
        val eng = AstroEngine()
        val t = Instant.ofEpochSecond(epochSeconds).atZone(eng.place.zone)
        val h = eng.currentHour(t)
        Info(t, eng.dayRuler(Daily.planetaryDate(eng, t)), h.ruler, h.start, h.end, h.isDay, h.index)
    }.getOrNull()

    /** The first second of the next planetary hour after [epochSeconds]. */
    fun nextHour(epochSeconds: Long): Long? = info(epochSeconds)?.hourEnd?.toEpochSecond()?.plus(1)

    /** What the plate's caption in the app says: the tradition's assignment, stated as such. */
    fun assignment(squarePlanet: String, i: Info): String =
        "Square of $squarePlanet; day of ${of(i.day)}; hour of ${of(i.hour)}. This is what the tradition of planetary days and hours assigns " +
            "(hours from the app's engine: twelve unequal hours of day from sunrise and twelve of night, in Chaldean order). The app states the attribution only."
}
