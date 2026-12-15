package net.magnum.core

import java.time.ZonedDateTime

/**
 * Ritual timing advisor: how well the present moment (or any hour) suits a rite, as a 0-100 score with its reasons.
 *
 * What is weighed, and why (a stated convention of the app, built from the timing rules the books share: the planetary
 * day and hour, the Moon's phase for increase or decrease, avoiding the void Moon for new works, and the rite's own
 * timing line). The weights are the app's own, not any one book's; every reason is shown so the owner can judge.
 *  - The rite's planet (from its name, timing line or purpose): its hour +25, its day +15, retrograde -10.
 *  - The rite's own timing line: an hour, day, Moon phase or Moon sign it names, and whether it holds now.
 *  - The Moon: void of course -25 (new works), otherwise +10; waxing suits increase and consecration, waning suits
 *    banishing and decrease (+15 / -10).
 *  - The rite's planet's own condition (13 Dec 2026): domicile or exaltation +10, triplicity or bound +5, detriment or fall -10;
 *    cazimi +10, combust (8°30′) -10, under the beams (15°) -5.
 *  - The owner's chart, when birth data is set: the rite's planet in a flowing aspect to a natal point today +5, hard -5.
 */
object RitualTiming {
    private val PLANETS5 = listOf("Mercury", "Venus", "Mars", "Jupiter", "Saturn")
    data class Sky(val t: ZonedDateTime, val dayRuler: String, val hourRuler: String, val hourEnd: ZonedDateTime?, val waxing: Boolean, val illum: Int,
                   val phase: String, val moonSign: String, val void: Boolean, val retro: Set<String>, val transits: List<Transit> = emptyList(),
                   val lons: Map<String, Double> = emptyMap(), val isDay: Boolean = true)
    data class Reason(val good: Boolean?, val text: String)
    data class Score(val total: Int, val label: String, val planet: String?, val reasons: List<Reason>)
    enum class Intent { INCREASE, DECREASE, NEUTRAL }

    private val PLANET = linkedMapOf(
        "Saturn" to Regex("\\b(saturn|saturnine|cassiel|aratron|zazel|agiel)\\b", RegexOption.IGNORE_CASE),
        "Jupiter" to Regex("\\b(jupiter|jovial|sachiel|bethor|hismael|iophiel|zadkiel)\\b", RegexOption.IGNORE_CASE),
        "Mars" to Regex("\\b(mars|martial|samael|phaleg|bartzabel|graphiel)\\b", RegexOption.IGNORE_CASE),
        "Sun" to Regex("\\b(sun|sol|solar|apollo|helios|och|michael|nakhiel|sorath)\\b", RegexOption.IGNORE_CASE),
        "Venus" to Regex("\\b(venus|venereal|anael|haniel|hagith|kedemel|aphrodite)\\b", RegexOption.IGNORE_CASE),
        "Mercury" to Regex("\\b(mercury|mercurial|raphael|ophiel|tiriel|taphthartharath|hermes)\\b", RegexOption.IGNORE_CASE),
        "Moon" to Regex("\\b(moon|luna|lunar|gabriel|phul|selene|hekate|hecate|chasmodai)\\b", RegexOption.IGNORE_CASE))
    private val DECREASE = Regex("\\b(banish|exorc|destroy|bind|binding|remove|break|uncross|end|cut|cleans|purif|curse|hex|reverse|send back|return to sender)", RegexOption.IGNORE_CASE)
    private val INCREASE = Regex("\\b(love|money|wealth|prosper|success|heal|attract|increase|fortune|luck|consecrat|bless|invoc|invoke|charge|empower|growth|fertil|gain|favou?r)", RegexOption.IGNORE_CASE)
    private val HOUR_OF = Regex("hour of (the )?(saturn|jupiter|mars|sun|venus|mercury|moon)", RegexOption.IGNORE_CASE)
    private val DAY_OF = Regex("(day of (the )?(saturn|jupiter|mars|sun|venus|mercury|moon))|\\b(sunday|monday|tuesday|wednesday|thursday|friday|saturday)\\b", RegexOption.IGNORE_CASE)
    private val WEEKDAY = mapOf("sunday" to "Sun", "monday" to "Moon", "tuesday" to "Mars", "wednesday" to "Mercury", "thursday" to "Jupiter", "friday" to "Venus", "saturday" to "Saturn")
    private fun cap(s: String) = s.lowercase().replaceFirstChar { it.uppercase() }

    /** The rite's planet: from its name first, then its timing line, then its purpose; null when none is named (or several tie). */
    fun planetOf(name: String, timing: String, objective: String): String? {
        for (text in listOf(name, timing, objective)) {
            val hits = PLANET.filter { it.value.containsMatchIn(text) }.keys
            // generic "the planet/element concerned" in a policy line names none
            if (hits.size == 1) return hits.first()
        }
        return null
    }
    fun intentOf(name: String, family: String, objective: String): Intent {
        val t = "$name $family $objective"
        val d = DECREASE.containsMatchIn(t); val i = INCREASE.containsMatchIn(t)
        return when { d && !i -> Intent.DECREASE; i && !d -> Intent.INCREASE; family.contains("banish", true) -> Intent.DECREASE; else -> Intent.NEUTRAL }
    }

    fun score(name: String, family: String, timing: String, objective: String, sky: Sky): Score {
        val rs = ArrayList<Reason>(); var s = 40
        val planet = planetOf(name, timing, objective); val intent = intentOf(name, family, objective)
        val tl = timing.lowercase()
        if (planet != null) {
            if (sky.hourRuler == planet) { s += 25; rs += Reason(true, "Hour of $planet now" + (sky.hourEnd?.let { " (until ${it.toLocalTime().toString().take(5)})" } ?: "")) }
            else rs += Reason(false, "Hour of ${sky.hourRuler}, not $planet")
            if (sky.dayRuler == planet) { s += 15; rs += Reason(true, "Day of $planet") } else rs += Reason(null, "Day of ${sky.dayRuler}")
            if (planet in sky.retro) { s -= 10; rs += Reason(false, "$planet is retrograde") }
            // the planet's own condition (13 Dec 2026): essential dignity, and the Sun's beams
            sky.lons[planet]?.let { lon -> val day = sky.isDay
                val dg = Dignities.dignitiesAt(planet, lon, day)
                when {
                    "domicile" in dg || "exaltation" in dg -> { s += 10; rs += Reason(true, "$planet in its ${if ("domicile" in dg) "domicile" else "exaltation"} (strong)") }
                    dg.any { it.startsWith("triplicity") || it == "bound" } -> { s += 5; rs += Reason(true, "$planet in its ${dg.first { it.startsWith("triplicity") || it == "bound" }}") }
                }
                if (dg.any { it.endsWith("(debility)") }) { s -= 10; rs += Reason(false, "$planet in its ${dg.first { it.endsWith("(debility)") }.removeSuffix(" (debility)")} (weak)") }
                if (planet != "Sun" && planet != "Moon") sky.lons["Sun"]?.let { sun -> val e = kotlin.math.abs(((lon - sun + 540) % 360) - 180)
                    when { e <= 17.0 / 60 -> { s += 10; rs += Reason(true, "$planet cazimi, in the heart of the Sun") }
                           e <= 8.5 -> { s -= 10; rs += Reason(false, "$planet combust (within 8°30′ of the Sun)") }
                           e < 15.0 -> { s -= 5; rs += Reason(false, "$planet under the Sun's beams") } } } }
        } else rs += Reason(null, "No single planet named: day and hour are neutral")
        // the rite's own timing line
        HOUR_OF.findAll(timing).map { cap(it.groupValues[2]) }.distinct().forEach { p ->
            if (p == sky.hourRuler) { s += 10; rs += Reason(true, "Its timing asks for the hour of $p: yes") } else rs += Reason(false, "Its timing asks for the hour of $p") }
        DAY_OF.findAll(timing).map { m -> m.groupValues[3].ifBlank { m.groupValues[4] } }.filter { it.isNotBlank() }
            .map { WEEKDAY[it.lowercase()] ?: cap(it) }.distinct().forEach { p -> if (p == sky.dayRuler) { s += 5; rs += Reason(true, "Its timing names the day of $p: today") } }
        val wantWax = tl.contains("waxing") || tl.contains("increasing"); val wantWane = tl.contains("waning") || tl.contains("decreasing")
        if (wantWax && !wantWane) { if (sky.waxing) { s += 10; rs += Reason(true, "Waxing Moon, as its timing asks") } else { s -= 10; rs += Reason(false, "Its timing asks for a waxing Moon") } }
        if (wantWane && !wantWax) { if (!sky.waxing) { s += 10; rs += Reason(true, "Waning Moon, as its timing asks") } else { s -= 10; rs += Reason(false, "Its timing asks for a waning Moon") } }
        if (tl.contains("full moon")) { if (sky.illum >= 90) { s += 15; rs += Reason(true, "Full Moon") } else rs += Reason(false, "Its timing names the Full Moon (now ${sky.illum}% lit)") }
        if (tl.contains("new moon") || tl.contains("dark moon")) { if (sky.illum <= 8) { s += 15; rs += Reason(true, "New or dark Moon") } else rs += Reason(false, "Its timing names the New Moon (now ${sky.illum}% lit)") }
        SIGNS.firstOrNull { tl.contains("moon in ${it.lowercase()}") }?.let { sg -> if (sky.moonSign == sg) { s += 10; rs += Reason(true, "Moon in $sg") } else rs += Reason(false, "Its timing names the Moon in $sg (now ${sky.moonSign})") }
        // the Moon in general
        if (sky.void) { s -= 25; rs += Reason(false, "Moon void of course: avoid starting new works") } else { s += 10; rs += Reason(true, "Moon not void") }
        when (intent) {
            Intent.INCREASE -> if (sky.waxing) { s += 15; rs += Reason(true, "Waxing Moon suits a work of increase") } else { s -= 10; rs += Reason(false, "Waning Moon: works of increase usually wait") }
            Intent.DECREASE -> if (!sky.waxing) { s += 15; rs += Reason(true, "Waning Moon suits banishing and decrease") } else { s -= 5; rs += Reason(false, "Waxing Moon: banishing usually prefers the waning") }
            Intent.NEUTRAL -> {}
        }
        // the owner's chart
        if (planet != null) sky.transits.filter { it.transiting == planet && it.orb <= 3.0 }.forEach { tr ->
            when (tr.aspect.lowercase()) {
                "trine", "sextile", "conjunction" -> { s += 5; rs += Reason(true, "Transiting $planet ${tr.aspect.lowercase()} your natal ${tr.natal}") }
                "square", "opposition" -> { s -= 5; rs += Reason(false, "Transiting $planet ${tr.aspect.lowercase()} your natal ${tr.natal}") }
            } }
        val total = s.coerceIn(0, 100)
        return Score(total, label(total), planet, rs)
    }
    fun label(n: Int) = when { n >= 75 -> "Excellent"; n >= 60 -> "Good"; n >= 45 -> "Fair"; else -> "Wait" }

    /** The sky for scoring at [t]: day and hour rulers, Moon phase, sign and void state, retrograde planets, transits to the chart. */
    fun skyAt(eng: AstroEngine, t: ZonedDateTime, withTransits: Boolean = Natal.isSet): Sky {
        var hours = eng.planetaryHours(t.toLocalDate()); if (hours.isNotEmpty() && t.isBefore(hours[0].start)) hours = eng.planetaryHours(t.toLocalDate().minusDays(1))
        val h = hours.firstOrNull { !t.isBefore(it.start) && t.isBefore(it.end) }
        val m = eng.moon(t)
        val tt = eng.time(t); val later = eng.time(t.plusHours(1))
        val retro = listOf("Mercury", "Venus", "Mars", "Jupiter", "Saturn").filter { p -> val d = ((eng.longitude(p, later) - eng.longitude(p, tt)) % 360 + 540) % 360 - 180; d < 0 }.toSet()
        val tr = if (withTransits) runCatching { Natal.transits(eng, t) }.getOrDefault(emptyList()) else emptyList()
        return Sky(t, hours.firstOrNull()?.ruler ?: eng.dayRuler(t.toLocalDate()), h?.ruler ?: "", h?.end, m.waxing, m.illuminatedPercent, m.phaseName, m.sign,
            m.voidNow, retro, tr, (listOf("Sun", "Moon") + PLANETS5).associateWith { eng.longitude(it, tt) }, hours.size < 13 || t.isBefore(hours[12].start))
    }

    /** The best three hours (planetary hours) in the next [days] days for a rite, best first, never two in the same hour. */
    fun bestHours(eng: AstroEngine, from: ZonedDateTime, days: Int, name: String, family: String, timing: String, objective: String): List<Pair<PlanetaryHour, Score>> {
        val out = ArrayList<Pair<PlanetaryHour, Score>>()
        for (d in 0 until days) for (h in eng.planetaryHours(from.toLocalDate().plusDays(d.toLong()))) {
            if (h.end.isBefore(from)) continue
            val mid = h.start.plusSeconds(java.time.Duration.between(h.start, h.end).seconds / 2)
            out += h to score(name, family, timing, objective, skyAt(eng, mid, withTransits = false))
        }
        return out.sortedByDescending { it.second.total }.take(3)
    }
}
