package net.magnum.core

/**
 * "May this planet be petitioned now?" (DISCOVERED_FEATURES #2): the conditions the Picatrix tradition and its modern readers (Greer &
 * Warnock's translation and commentary) set before praying to a planet, checked against the sky. Paraphrased as tests, each shown
 * separately so the practitioner sees which condition fails rather than a single verdict. A traditional judgment, not a guarantee.
 */
object Petition {
    data class Check(val name: String, val pass: Boolean, val note: String)
    data class Result(val planet: String, val checks: List<Check>) {
        val passed get() = checks.count { it.pass }
        val verdict get() = when {
            checks.all { it.pass } -> "All conditions met: a fit time to petition ${planet}."
            checks.first().pass && checks[1].pass && checks[2].pass -> "The planet itself is fit; the Moon is not yet. Wait for her, or accept a weaker petition."
            else -> "Not fit now: ${checks.filterNot { it.pass }.joinToString(", ") { it.name.lowercase() }}."
        }
    }
    private fun sep(a: Double, b: Double): Double { val d = ((a - b) % 360 + 360) % 360; return if (d > 180) 360 - d else d }
    private val ASPECTS = listOf(0.0 to "conjunction", 60.0 to "sextile", 90.0 to "square", 120.0 to "trine", 180.0 to "opposition")

    /** [planet] at [lon] ([retro] if retrograde), Sun at [sunLon], Moon at [moonLon]; [day] = the Sun above the horizon. */
    fun check(planet: String, lon: Double, retro: Boolean, sunLon: Double, moonLon: Double, day: Boolean): Result {
        val dig = Dignities.dignitiesAt(planet, lon, day)
        val strong = dig.filter { !it.contains("debility") && it != "face" }
        val weak = dig.filter { it.contains("debility") }
        val c1 = Check("Planet in dignity", strong.isNotEmpty() && weak.isEmpty(),
            when { weak.isNotEmpty() -> "in ${weak.joinToString(", ")}"; strong.isNotEmpty() -> "in ${strong.joinToString(", ")}"; else -> "peregrine (no major dignity)" })
        val c2 = Check("Planet direct", !retro || planet == "Sun" || planet == "Moon", if (retro) "retrograde" else "direct in motion")
        val s = sep(lon, sunLon)
        val c3 = when {
            planet == "Sun" -> Check("Free of the Sun's beams", true, "the Sun itself")
            s <= 17.0 / 60 -> Check("Free of the Sun's beams", true, "cazimi, in the heart of the Sun: counted as strength")
            else -> Check("Free of the Sun's beams", s >= 15.0, if (s < 8.5) "combust (${"%.1f".format(s)}°)" else if (s < 15) "under the beams (${"%.1f".format(s)}°)" else "${"%.0f".format(s)}° from the Sun") }
        val e = ((moonLon - sunLon) % 360 + 360) % 360
        val c4 = Check("Moon increasing and free", e in 15.0..180.0, if (e < 15 || e > 345) "the Moon is with the Sun" else if (e <= 180) "waxing, ${"%.0f".format(e)}° past the Sun" else "waning")
        val c5 = if (planet == "Moon") Check("Moon joined to the planet", true, "the Moon is the planet petitioned") else {
            val d = sep(moonLon, lon); val asp = ASPECTS.minByOrNull { kotlin.math.abs(d - it.first) }!!
            val orb = kotlin.math.abs(d - asp.first); val rec = Dignities.receives(planet, moonLon, day)
            Check("Moon joined to the planet", orb <= 8.0 || rec.isNotEmpty(), listOfNotNull(
                if (orb <= 8.0) "Moon in ${asp.second} (orb ${"%.1f".format(orb)}°)" + if (asp.first == 90.0 || asp.first == 180.0) ", a hard aspect" else "" else null,
                if (rec.isNotEmpty()) "the planet receives the Moon by ${rec.joinToString(", ")}" else null).joinToString("; ").ifBlank { "no aspect within 8° and no reception" }) }
        return Result(planet, listOf(c1, c2, c3, c4, c5))
    }
}
