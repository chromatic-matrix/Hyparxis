package net.magus.app

import android.content.Context
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/** Planetary hours. Since 1.1 the astronomy comes from the shared engine in :core (previously a NOAA approximation). */
object Hours {
    val CH = net.magnum.core.CHALDEAN
    val DR = listOf("Sun", "Moon", "Mars", "Mercury", "Jupiter", "Venus", "Saturn") // index = Sunday..Saturday
    val GL = mapOf("Sun" to "☉", "Moon" to "☽", "Mars" to "♂", "Mercury" to "☿", "Jupiter" to "♃", "Venus" to "♀", "Saturn" to "♄")
    val USE = mapOf("Sun" to "intent, visibility, health", "Moon" to "memorise, review, cleanse", "Mars" to "hardest task, training, banishing",
        "Mercury" to "study, languages, messages", "Jupiter" to "money work, planning, generosity", "Venus" to "design, dye, sell",
        "Saturn" to "review, budget, declutter, finish")
    val NAME = mapOf("Sun" to "YHVH Eloah va-Daath", "Moon" to "Shaddai El Chai", "Mars" to "Elohim Gibor", "Mercury" to "Elohim Tzabaoth",
        "Jupiter" to "El", "Venus" to "YHVH Tzabaoth", "Saturn" to "YHVH Elohim")
    val WORD = mapOf("Sun" to "RADIANCE", "Moon" to "REFLECTION", "Mars" to "COURAGE", "Mercury" to "CLARITY", "Jupiter" to "ABUNDANCE", "Venus" to "HARMONY", "Saturn" to "STRUCTURE")

    data class Hour(val planet: String, val start: Instant, val end: Instant, val day: Boolean)
    data class Day(val ruler: String, val hours: List<Hour>)
    data class Settings(val lat: Double, val lon: Double, val zone: ZoneId, val workDays: Set<Int>, val workFrom: Int, val workTo: Int, val freeOnly: Boolean, val enabled: Boolean)

    fun settings(ctx: Context): Settings {
        val p = ctx.getSharedPreferences("magus", Context.MODE_PRIVATE)
        return Settings(p.getFloat("lat", net.magnum.core.HOME.lat.toFloat()).toDouble(), p.getFloat("lon", net.magnum.core.HOME.lon.toFloat()).toDouble(),
            runCatching { ZoneId.of(p.getString("zone", "America/New_York")) }.getOrDefault(ZoneId.systemDefault()),
            (p.getString("workdays", "1,2,3,4,5") ?: "").split(",").mapNotNull { it.trim().toIntOrNull() }.toSet(),
            p.getInt("workFrom", 12 * 60 + 30), p.getInt("workTo", 20 * 60 + 30), p.getBoolean("freeOnly", true), p.getBoolean("enabled", true))
    }

    /** Shared engine (Astronomy Engine via net.magnum.core): true sunrise and sunset, unequal hours. Same code as Astra Operandi. */
    fun engine(s: Settings) = net.magnum.core.AstroEngine(net.magnum.core.Place("%.2f, %.2f".format(s.lat, s.lon), s.lat, s.lon, s.zone))

    fun forDate(date: LocalDate, s: Settings): Day {
        val eng = engine(s)
        return Day(eng.dayRuler(date), eng.planetaryHours(date).map { Hour(it.ruler, it.start.toInstant(), it.end.toInstant(), it.isDay) })
    }

    fun at(now: Instant, s: Settings): Pair<Day, Int> {
        var d = now.atZone(s.zone).toLocalDate()
        var day = forDate(d, s)
        if (now.isBefore(day.hours[0].start)) { d = d.minusDays(1); day = forDate(d, s) }
        val i = day.hours.indexOfFirst { !now.isBefore(it.start) && now.isBefore(it.end) }.let { if (it < 0) 23 else it }
        return day to i
    }

    fun isFree(t: Instant, s: Settings): Boolean {
        val z = t.atZone(s.zone)
        val mins = z.hour * 60 + z.minute
        val dow = z.dayOfWeek.value % 7
        return !(dow in s.workDays && mins >= s.workFrom && mins < s.workTo)
    }

    fun hm(t: Instant, zone: ZoneId): String = t.atZone(zone).let { String.format("%02d:%02d", it.hour, it.minute) }

    /** Next boundary after now (start of the next hour). */
    fun nextBoundary(now: Instant, s: Settings): Instant = at(now, s).let { (d, i) -> d.hours[i].end.plusSeconds(2) }

    /** Phase name and illuminated percent from the shared engine (exact, not a mean-month estimate). */
    fun moonPhase(now: Instant, s: Settings): Pair<String, Int> = moon(now, s).let { it.phaseName to it.illuminatedPercent }
    fun moon(now: Instant, s: Settings): net.magnum.core.MoonState = engine(s).let { it.moon(now.atZone(s.zone)) }
}
