package net.magnum.core

/**
 * Golden Dawn planetary hexagrams, from Regardie, The Golden Dawn (your copy, pdf pp. 504-509).
 * Angles as printed (pdf 511, ordinary hexagram): Saturn top, Moon bottom, Mars upper left, Jupiter upper right,
 * Mercury lower left, Venus lower right; the Sun in the centre.
 * Rule (pdf 504): traced as two separate triangles, the first from the planet's own angle, the second from the opposite angle;
 * invoking follows the course of the Sun (clockwise as you face it), banishing starts from the same angles and runs counter-clockwise.
 * For the Sun all six hexagrams are traced in planetary order (pdf 505), with the Sun's symbol in the centre.
 */
object Hexagram {
    val ANGLES = listOf("Saturn", "Jupiter", "Venus", "Moon", "Mercury", "Mars")      // clockwise from the top, as you face the figure
    val XY = mapOf("Saturn" to (0.0 to -1.0), "Jupiter" to (0.866 to -0.5), "Venus" to (0.866 to 0.5), "Moon" to (0.0 to 1.0), "Mercury" to (-0.866 to 0.5), "Mars" to (-0.866 to -0.5))
    val OPPOSITE = mapOf("Saturn" to "Moon", "Moon" to "Saturn", "Jupiter" to "Mercury", "Mercury" to "Jupiter", "Mars" to "Venus", "Venus" to "Mars")
    val ORDER = listOf("Saturn", "Jupiter", "Mars", "Venus", "Mercury", "Moon")       // planetary order used for the Sun
    /** One triangle starting at [start]: every other angle round the hexagram, closing back on the start. */
    private fun triangle(start: String, clockwise: Boolean): List<String> {
        val i = ANGLES.indexOf(start); val step = if (clockwise) 2 else -2
        return (0..3).map { k -> ANGLES[((i + k * step) % 6 + 6) % 6] }
    }
    /** The two triangles (each 4 points, closed) for a planet other than the Sun. */
    fun path(planet: String, invoking: Boolean): List<List<String>> {
        require(planet in OPPOSITE) { "Sun: use sun(invoking)" }
        return listOf(triangle(planet, invoking), triangle(OPPOSITE.getValue(planet), invoking))
    }
    /** The Sun: the six planetary hexagrams in order. */
    fun sun(invoking: Boolean): List<Pair<String, List<List<String>>>> = ORDER.map { it to path(it, invoking) }
}
