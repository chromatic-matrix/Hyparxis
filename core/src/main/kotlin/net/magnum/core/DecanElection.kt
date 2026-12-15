package net.magnum.core

/**
 * Decan image election (DISCOVERED_FEATURES #4), the rule recorded from Picatrix (PLM-0001, printed pp. 267-272): make the image of a
 * face while the Moon is increasing, applying to the face's lord (or a benefic) by conjunction or sextile, and while no applying
 * conjunction, square or opposition of the Moon to a malefic is in force. "Applying" is judged from two positions an hour apart.
 */
object DecanElection {
    data class Check(val name: String, val pass: Boolean, val note: String)
    private fun sep(a: Double, b: Double): Double { val d = ((a - b) % 360 + 360) % 360; return if (d > 180) 360 - d else d }
    private val ASP = listOf(0.0 to "conjunction", 60.0 to "sextile", 90.0 to "square", 120.0 to "trine", 180.0 to "opposition")
    /** The aspect the Moon is applying to [p] within [orb]°, from Moon/planet longitudes now (m0, p0) and an hour later (m1, p1). */
    fun applying(m0: Double, p0: Double, m1: Double, p1: Double, orb: Double = 8.0): String? {
        val d0 = sep(m0, p0); val d1 = sep(m1, p1)
        val a = ASP.minByOrNull { kotlin.math.abs(d0 - it.first) }!!
        val o0 = kotlin.math.abs(d0 - a.first); val o1 = kotlin.math.abs(d1 - a.first)
        return if (o0 <= orb && o1 < o0) a.second else null
    }
    /** [now] and [later] map planet -> longitude (Sun, Moon and the five planets), an hour apart. */
    fun check(lord: String, now: Map<String, Double>, later: Map<String, Double>): List<Check> {
        val sun = now.getValue("Sun"); val m0 = now.getValue("Moon"); val m1 = later.getValue("Moon")
        val e = ((m0 - sun) % 360 + 360) % 360
        val c1 = Check("Moon increasing", e in 12.0..180.0, if (e < 12 || e > 348) "the Moon is with the Sun" else if (e <= 180) "waxing" else "waning")
        val targets = (listOf(lord, "Jupiter", "Venus").distinct()).filter { it != "Moon" && it in now }
        val good = targets.mapNotNull { p -> applying(m0, now.getValue(p), m1, later.getValue(p))?.takeIf { it == "conjunction" || it == "sextile" }?.let { "$it of $p" } }
        val c2 = if (lord == "Moon") Check("Moon applying to the lord or a benefic", true, "the Moon is the face's lord")
                 else Check("Moon applying to the lord or a benefic", good.isNotEmpty(), good.joinToString(", ").ifBlank { "no applying conjunction or sextile to $lord, Jupiter or Venus within 8°" })
        val bad = listOf("Saturn", "Mars").filter { it in now && it != lord }.mapNotNull { p ->
            applying(m0, now.getValue(p), m1, later.getValue(p))?.takeIf { it == "conjunction" || it == "square" || it == "opposition" }?.let { "$it of $p" } }
        val c3 = Check("No hard application to a malefic", bad.isEmpty(), bad.joinToString(", ").ifBlank { "none" })
        return listOf(c1, c2, c3)
    }
}
