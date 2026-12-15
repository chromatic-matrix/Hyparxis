package net.magnum.core

/**
 * Symbolic life periods as Anthony Louis tabulates them (Secrets of Predictive Astrology, AST-0003, pdf pp. 59-60, 70, 427):
 * Ptolemy's seven ages (planetary periods by age) and Alan Leo's seven-year sign periods. Exact values from the book.
 */
object AgeLords {
    /** Ptolemy: (planet, start age, length in years, stage). After Saturn (98) the Moon returns (second infancy). */
    val PTOLEMY = listOf(Triple("Moon", 0, 4), Triple("Mercury", 4, 10), Triple("Venus", 14, 8), Triple("Sun", 22, 19),
        Triple("Mars", 41, 15), Triple("Jupiter", 56, 12), Triple("Saturn", 68, 30))
    val STAGE = mapOf("Moon" to "infancy", "Mercury" to "childhood", "Venus" to "adolescence", "Sun" to "early adulthood",
        "Mars" to "middle adulthood", "Jupiter" to "mature adulthood", "Saturn" to "old age")
    val SIGNS = net.magnum.core.SIGNS

    data class Period(val lord: String, val from: Double, val to: Double)
    fun ptolemy(age: Double): Period {
        PTOLEMY.forEach { (p, s, l) -> if (age >= s && age < s + l) return Period(p, s.toDouble(), (s + l).toDouble()) }
        return Period("Moon", 98.0, 102.0)
    }
    /** Alan Leo: seven years per sign from Aries at birth, cycling after 84. */
    fun leo(age: Double): Period { val k = (age / 7).toInt(); val from = k * 7.0; return Period(SIGNS[k % 12], from, from + 7) }
    fun season(age: Double): String = listOf("Spring", "Summer", "Autumn", "Winter")[((age % 84) / 21).toInt().coerceIn(0, 3)]
}
