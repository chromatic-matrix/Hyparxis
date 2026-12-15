package net.magnum.core

import kotlin.math.*

/**
 * Primary directions to the angles (13 Dec 2026, astrology roadmap 1A).
 *
 * The classical "directions of the angles": the diurnal rotation carries each natal point (the promissor, here taken at
 * zero latitude, i.e. zodiacal directions) to the Midheaven or the Ascendant; the arc of right or oblique ascension that
 * this takes, converted by a time key, gives the age at which the direction falls due.
 *  - To the MC: arc = RA(promissor) - RAMC.
 *  - To the ASC: arc = OA(promissor) - OA(ASC), where OA = RA - AD, AD = asin(tan φ · tan δ), and OA(ASC) = RAMC + 90°.
 * Direct directions only (the promissor carried to the angle by the primary motion); converse arcs are the negatives.
 * Keys: Ptolemy (1° = 1 year) and Naibod (0.98564733° = 1 year, the Sun's mean daily motion), the two keys named in the
 * owner's books (e.g. ARCHIVE-BOOK-AST-0003: "Primary directions (Ptolemy and Naibod keys)", Placidus semi-arc, zero latitude).
 * Directions between two planets (mundane or zodiacal under the semi-arc) are not yet computed: these need a worked
 * example from a book to test against, and none has been mined yet.
 */
object PrimaryDirections {
    const val NAIBOD = 0.98564733
    data class Direction(val promissor: String, val angle: String, val arc: Double) {
        val agePtolemy get() = arc
        val ageNaibod get() = arc / NAIBOD
    }
    private fun rad(x: Double) = Math.toRadians(x)
    private fun deg(x: Double) = Math.toDegrees(x)
    private fun norm(x: Double) = ((x % 360) + 360) % 360
    /** Right ascension of an ecliptic longitude at zero latitude. */
    fun ra(lon: Double, eps: Double) = norm(deg(atan2(sin(rad(lon)) * cos(rad(eps)), cos(rad(lon)))))
    /** Declination of an ecliptic longitude at zero latitude. */
    fun decl(lon: Double, eps: Double) = deg(asin(sin(rad(eps)) * sin(rad(lon))))
    /** Ascensional difference at geographic latitude [lat]; NaN where the point never rises or sets. */
    fun ad(lon: Double, eps: Double, lat: Double): Double { val x = tan(rad(lat)) * tan(rad(decl(lon, eps))); return if (abs(x) > 1) Double.NaN else deg(asin(x)) }
    fun oa(lon: Double, eps: Double, lat: Double) = norm(ra(lon, eps) - ad(lon, eps, lat))

    /**
     * Every natal point directed to the MC and to the ASC, arcs between 0 and [maxArc] degrees (a life is about 0-100).
     * [points] are ecliptic longitudes by name; [ramc] the natal RAMC; [lat] the birthplace latitude; [eps] obliquity.
     */
    fun toAngles(points: Map<String, Double>, ramc: Double, lat: Double, eps: Double, maxArc: Double = 100.0): List<Direction> = buildList {
        for ((name, lon) in points) {
            val toMc = norm(ra(lon, eps) - ramc); if (toMc <= maxArc) add(Direction(name, "MC", toMc))
            val o = oa(lon, eps, lat); if (!o.isNaN()) { val toAsc = norm(o - norm(ramc + 90)); if (toAsc <= maxArc) add(Direction(name, "ASC", toAsc)) }
        }
    }.sortedBy { it.arc }
}
