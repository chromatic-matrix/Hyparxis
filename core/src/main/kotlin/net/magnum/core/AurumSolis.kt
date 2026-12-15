package net.magnum.core

/**
 * Aurum Solis Temporal Modes (DISCOVERED_FEATURES #5; Denning & Phillips, Planetary Magick, PLM-0004 pdf 140 = p. 106).
 * Seasonal tide from the Sun's tropical longitude (equinoxes and solstices, northern seasons as written), lunar quarter from the
 * Moon's elongation, and the three modes: 1 = 1st or 2nd quarter, any tide but Overturning; 2 = 2nd quarter only, any tide but
 * Overturning; 3 = any quarter but the 4th, any tide.
 */
object AurumSolis {
    val TIDES = listOf("Sowing", "Harvest", "Reflection", "Overturning")
    /** Tide of the Sun at [sunLon]: 0-90° Sowing, 90-180° Harvest, 180-270° Reflection, 270-360° Overturning. */
    fun tide(sunLon: Double) = TIDES[(((sunLon % 360) + 360) % 360 / 90).toInt().coerceIn(0, 3)]
    /** Lunar quarter 1-4 from the Moon's elongation east of the Sun. */
    fun quarter(sunLon: Double, moonLon: Double) = ((((moonLon - sunLon) % 360 + 360) % 360) / 90).toInt().coerceIn(0, 3) + 1
    fun permitted(mode: Int, quarter: Int, tide: String) = when (mode) {
        1 -> quarter in 1..2 && tide != "Overturning"
        2 -> quarter == 2 && tide != "Overturning"
        3 -> quarter != 4
        else -> false }
    /** The book's rite families and their modes (as recorded from PLM-0004; pdf pages). */
    val RITES = listOf(
        Triple("Rites of Approach (seven planets)", 3, "pdf 189-202"), Triple("Rites of Contact", 3, "pdf 204-218"),
        Triple("Rites of Attunement (daily)", 3, "pdf 250-278"), Triple("Creating the Elixir (group)", 2, "pdf 220-248"),
        Triple("Ascent and Vision (group)", 2, "pdf 280 ff."), Triple("Tarot, Heart's Desire, Sendings, lamen making", 1, "pdf 140"))
}
