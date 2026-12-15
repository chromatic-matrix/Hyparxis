package net.magnum.core

/**
 * Colour model for the themes (pure Kotlin, tested). Two sources, never confused:
 *  - CLASSIC: the apps' planetary colours (Golden Dawn King-scale inspired), the default.
 *  - LUMIERE: the owner's Jacquard Lumiere "Celestial Series" paints, sampled (median of a patch) from his photo
 *    archive/owner_media/lumiere_celestial_series.jpg on 2026-11-29. Pearlescent paints photograph pale; the pairing of a
 *    paint with a planet is the paint's own name where it has one, otherwise an app design choice (marked "chosen").
 * The glass theme shifts the hour's colour toward the next hour's as the hour runs out, and pearls it with the paint.
 */
object Palette {
    data class Swatch(val name: String, val argb: Long, val planet: String?, val pairing: String)

    val CLASSIC: Map<String, Long> = mapOf("Saturn" to 0xFF5B4B8A, "Jupiter" to 0xFF3F6FD8, "Mars" to 0xFFD84343, "Sun" to 0xFFF2B636,
        "Venus" to 0xFF3FBF7F, "Mercury" to 0xFFF08A24, "Moon" to 0xFFB8C7E0)

    val LUMIERE = listOf(
        Swatch("Lumiere Jupiter", 0xFFCCCAB3, "Jupiter", "paint name"),
        Swatch("Lumiere Mercury", 0xFFC3D0C7, "Mercury", "paint name"),
        Swatch("Lumiere Neptune", 0xFFD4D7E6, "Neptune", "paint name (modern planet)"),
        Swatch("Lumiere Saturn", 0xFFC1B0C8, "Saturn", "paint name"),
        Swatch("Lumiere Solar Yellow", 0xFFF1E108, "Sun", "paint name (Solar)"),
        Swatch("Lumiere Super Sparkle", 0xFFDDDDDD, "Moon", "chosen: silver pearl for the Moon"),
        Swatch("Lumiere Blueshift Green", 0xFF46A6B9, "Venus", "chosen: Venus's green, shifted blue"),
        Swatch("Lumiere Galaxy", 0xFF31344C, null, "chosen: night base of the nebula"))
    // Mars has no paint in the series: the glass theme keeps the classic red for Mars.

    val GALAXY = 0xFF31344CL
    fun pearl(planet: String?): Long? = LUMIERE.firstOrNull { it.planet == planet }?.argb

    private fun ch(c: Long, s: Int) = ((c shr s) and 0xFF).toInt()
    /** Linear blend of two ARGB colours, t clamped to 0..1. */
    fun lerp(a: Long, b: Long, t: Double): Long {
        val u = t.coerceIn(0.0, 1.0)
        fun m(s: Int) = Math.round(ch(a, s) + (ch(b, s) - ch(a, s)) * u).toLong() shl s
        return m(24) or m(16) or m(8) or m(0)
    }

    /** Colour of the moment in the glass theme: the hour ruler's colour easing into the next ruler's over the hour's last third. */
    fun hourColour(ruler: String, next: String, fraction: Double): Long {
        val a = CLASSIC[ruler] ?: 0xFFE3C26B; val b = CLASSIC[next] ?: a
        return lerp(a, b, ((fraction - 2.0 / 3.0) * 3.0).coerceIn(0.0, 1.0))
    }

    data class Glass(val tint: Long, val edge: List<Long>, val nebula: List<Long>)
    /** Tint, edge sweep and nebula colours for the glass panels: hour colour pearled with its paint, day ruler, Blueshift, Galaxy. */
    fun glass(hourRuler: String, nextRuler: String, dayRuler: String, fraction: Double, lumiere: Boolean): Glass {
        val h = hourColour(hourRuler, nextRuler, fraction)
        val day = CLASSIC[dayRuler] ?: h
        if (!lumiere) return Glass(lerp(0xFF16142E, h, 0.10), listOf(h, day, h), listOf(h, day, 0xFF221F42))
        val p = pearl(hourRuler) ?: h
        val tint = lerp(lerp(0xFF16142E, GALAXY, 0.5), lerp(h, p, 0.35), 0.14)
        return Glass(tint, listOf(h, p, pearl(dayRuler) ?: day, 0xFF46A6B9, h), listOf(lerp(h, p, 0.25), day, 0xFF46A6B9, GALAXY))
    }
}
