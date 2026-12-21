package net.magnum.core

import java.time.LocalDate
import java.time.ZonedDateTime

/** The Daily Codex: everything the dashboard needs for one moment, computed on the device. */
data class Codex(
    val now: ZonedDateTime,
    val date: LocalDate,
    val dayRuler: String,
    val sunrise: ZonedDateTime,
    val sunset: ZonedDateTime,
    val hours: List<PlanetaryHour>,
    val currentHour: PlanetaryHour,
    val nextHour: PlanetaryHour?,
    val moon: MoonState,
    val sunDecan: DecanInfo?,
    val shemOfDay: String,
    val planet: Map<String, String>,
    val planetLinks: Map<String, String>,
    val sephirah: Pair<String, String>?,
    val mansionUses: String,
    val phasePractice: String,
    val phaseMantra: String,
    val phaseAvoid: String,
    val dayIntent: String,
    val drawingOk: Boolean,
    val suggestions: List<Ritual>,
)

object CodexBuilder {
    fun build(engine: AstroEngine, core: CoreDb, now: ZonedDateTime): Codex {
        val hourNow = engine.currentHour(now)
        val today = now.toLocalDate()
        val date = if (now.isBefore(engine.sunEvent(today, true))) today.minusDays(1) else today
        val hours = engine.planetaryHours(date)
        val idx = hours.indexOfFirst { it.start == hourNow.start }
        val next = if (idx in 0..22) hours[idx + 1] else engine.planetaryHours(date.plusDays(1)).firstOrNull()
        val ruler = engine.dayRuler(date)
        val t = engine.time(now)
        val moon = engine.moon(now)
        val phaseKey = when (moon.phaseMode) { "Begin" -> "new"; "Grow" -> "waxing"; "Charge" -> "full"; "Release" -> "waning"; else -> "dark" }
        val phase = core.content("PHASE").optJSONObject(phaseKey)
        val p = core.content("P").optJSONObject(ruler)
        val rituals = core.rituals()
        val wanted = buildList {
            add("RIT-002"); add("RIT-001")
            if (moon.waxing && !moon.voidNow) { add("RIT-003"); add("RIT-021"); add("RIT-120") } else { add("RIT-020"); add("RIT-161") }
            if (moon.phaseMode == "Charge") add("RIT-191")
            if (moon.phaseMode == "Begin") add("RIT-190")
            if (ruler == "Sun") add("RIT-007")
            add("RIT-031"); add("RIT-004")
        }
        return Codex(
            now, date, ruler, hours.first().start, hours[12].start, hours, hourNow, next, moon,
            core.decan(engine.decanIndex(t)), core.shemName(engine.shemOfDay(t)),
            core.planetAttrs(ruler), core.planetLinks(ruler), core.sephirahOf(ruler), core.mansionUses(moon.mansion),
            phase?.optString("practice") ?: "", phase?.optString("mantra") ?: "", phase?.optString("avoid") ?: "",
            p?.optString("intent") ?: "", moon.waxing && !moon.voidNow,
            wanted.distinct().mapNotNull { id -> rituals.firstOrNull { it.id == id } })
    }
}

/** The day's practice: rotates daily through the suggested rituals, preferring ones with a full guided record. Source-linked. */
fun Codex.practiceRef(core: CoreDb): PracticeRef? {
    // a catalogue heading without its own record stands for its best full version from the books
    val pool = suggestions.map { r -> if (r.record != null) r else core.ritualVersions(r.id).firstOrNull { !RiteFlags.isFlagged(it.first) }?.first ?: r }
        .distinctBy { it.id }.filter { it.record != null && !RiteFlags.isFlagged(it) }.ifEmpty { RiteFlags.suggestible(suggestions) }   // never a flagged working (D-02)
    if (pool.isEmpty()) return null
    val r = pool[date.dayOfYear % pool.size]
    return PracticeRef(r.id, r.name, core.ritualSources(r.id, 1).firstOrNull()?.archiveId, r.textStatus, "arcana://ritual/${r.id}")
}

/** One-line widget summaries, shared by the three apps so they never disagree. */
object WidgetText {
    private val HM = java.time.format.DateTimeFormatter.ofPattern("h:mm a")
    fun hourLine(eng: AstroEngine, now: java.time.ZonedDateTime): Triple<String, String, String> {
        val h = eng.currentHour(now); val date = Daily.planetaryDate(eng, now)
        val hrs = eng.planetaryHours(date); val i = hrs.indexOfFirst { it.start == h.start }
        val next = if (i in 0..22) hrs[i + 1].ruler else CHALDEAN[(CHALDEAN.indexOf(h.ruler) + 1) % 7]
        return Triple("${h.ruler} hour", "until ${h.end.format(HM)} · next $next", "Day of ${eng.dayRuler(date)}")
    }
    /** Moon screen subtitle. Built by concatenation: the percent sign must never reach String.format (that crashed Astra 0.13). */
    fun moonSubtitle(m: MoonState): String = "${m.illuminatedPercent}% lit · elongation " + "%.1f".format(java.util.Locale.US, m.elongation) + "°"
    fun moonLine(m: MoonState): String = "${m.phaseName} ${m.illuminatedPercent}% · ${"%.0f".format(m.degreeInSign)}° ${m.sign}"
    fun voidLine(m: MoonState): String = m.void?.let { if (m.voidNow) "VOID until ${it.end.format(HM)}" else "Void ${it.start.format(HM)}–${it.end.format(HM)}" } ?: ""
}

/** Everything the planetary-hour widget shows, with a calculation receipt so the reader can see how and when it was computed. */
data class HourCard(val ruler: String, val glyph: String, val ordinal: Int, val isDay: Boolean, val start: java.time.ZonedDateTime, val end: java.time.ZonedDateTime,
                    val fraction: Double, val next: String, val dayRuler: String, val receipt: String)
object HourCards {
    val GLYPH = mapOf("Saturn" to "♄", "Jupiter" to "♃", "Mars" to "♂", "Sun" to "☉", "Venus" to "♀", "Mercury" to "☿", "Moon" to "☽")
    /** Planet colour tokens (ARGB) shared by widgets: traditional planetary colours, chosen for contrast on the dark widget panel. */
    val COLOR = mapOf("Saturn" to 0xFF8E8AA8.toInt(), "Jupiter" to 0xFF5B8DEF.toInt(), "Mars" to 0xFFE0453A.toInt(), "Sun" to 0xFFF2B632.toInt(),
        "Venus" to 0xFF4CC38A.toInt(), "Mercury" to 0xFFE89A3C.toInt(), "Moon" to 0xFFC9D3E6.toInt())
    fun ordinal(n: Int) = n.toString() + when { n % 100 in 11..13 -> "th"; n % 10 == 1 -> "st"; n % 10 == 2 -> "nd"; n % 10 == 3 -> "rd"; else -> "th" }
    fun of(eng: AstroEngine, now: java.time.ZonedDateTime): HourCard {
        val date = Daily.planetaryDate(eng, now)
        val hrs = eng.planetaryHours(date)
        val i = hrs.indexOfFirst { !now.isBefore(it.start) && now.isBefore(it.end) }.let { if (it >= 0) it else hrs.indexOfFirst { h -> h.start == eng.currentHour(now).start } }
        val h = hrs[i]
        val next = if (i in 0..22) hrs[i + 1].ruler else CHALDEAN[(CHALDEAN.indexOf(h.ruler) + 1) % 7]
        val total = java.time.Duration.between(h.start, h.end).seconds.toDouble()
        val frac = (java.time.Duration.between(h.start, now).seconds / total).coerceIn(0.0, 1.0)
        val ord = if (h.isDay) i + 1 else i - 11
        val receipt = "Chaldean unequal hours · sunrise/sunset at −0.567° · ${eng.place.name} · ${now.format(java.time.format.DateTimeFormatter.ofPattern("h:mm a z"))}"
        return HourCard(h.ruler, GLYPH[h.ruler] ?: "", ord, h.isDay, h.start, h.end, frac, next, eng.dayRuler(date), receipt)
    }
}
