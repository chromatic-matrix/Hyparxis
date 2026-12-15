package net.magnum.core

import java.time.ZonedDateTime
import io.github.cosinekitty.astronomy.siderealTime
import kotlin.math.*

/**
 * House cusps in six systems, from the sidereal time of the place (RAMC), the obliquity and the latitude: spherical geometry only.
 * Checked in HousesTest against Swiss Ephemeris 2.10.03 for 1 Jan 2000 12:00 UT at Greenwich, Cairo and Sydney (differences under 0.001°).
 * Whether houses mean anything, and which system to use, is a question of tradition; the numbers here are only the geometry each system defines.
 */
object Houses {
    enum class System(val label: String, val about: String) {
        WHOLE("Whole sign", "Each sign is a house; the first is the sign rising. The oldest system (Hellenistic)."),
        EQUAL("Equal", "Twelve houses of 30° counted from the Ascendant's degree."),
        PORPHYRY("Porphyry", "Each quarter between the angles cut into three equal parts along the zodiac."),
        REGIOMONTANUS("Regiomontanus", "The celestial equator cut into twelve equal parts by circles through the north and south points of the horizon. Standard in Renaissance and horary practice."),
        CAMPANUS("Campanus", "The prime vertical cut into twelve equal parts by circles through the north and south points of the horizon."),
        PLACIDUS("Placidus", "Each degree's own time above or below the horizon cut into three: a division by time. The usual modern default.")
    }

    private fun norm(x: Double) = ((x % 360) + 360) % 360
    private fun rad(x: Double) = Math.toRadians(x)
    private fun deg(x: Double) = Math.toDegrees(x)

    fun mc(ramc: Double, eps: Double): Double = norm(deg(atan2(sin(rad(ramc)), cos(rad(ramc)) * cos(rad(eps)))))
    /** The degree of the zodiac rising over a horizon whose pole has the given height, when [ra] is on that horizon's "meridian"; with the place's latitude this is the Ascendant. */
    private fun rising(ra: Double, pole: Double, eps: Double): Double =
        norm(deg(atan2(cos(rad(ra)), -(sin(rad(ra)) * cos(rad(eps)) + tan(rad(pole)) * sin(rad(eps))))))
    fun asc(ramc: Double, eps: Double, lat: Double): Double = rising(ramc, lat, eps)

    /**
     * The twelve cusps (index 0 = first house), or null where the system is not defined: Placidus fails where some degrees never rise or set
     * (beyond the polar circles), and the quadrant systems are refused there too rather than drawn wrongly.
     */
    fun cusps(system: System, ramc: Double, eps: Double, lat: Double): List<Double>? {
        val a = asc(ramc, eps, lat); val m = mc(ramc, eps)
        if (system == System.WHOLE) return List(12) { norm(floor(a / 30) * 30 + 30.0 * it) }
        if (system == System.EQUAL) return List(12) { norm(a + 30.0 * it) }
        if (abs(lat) >= 90 - eps) return null
        // above the horizon the Ascendant lies 0-180° after the Midheaven in the order of the signs; otherwise the formula has given the setting degree
        val ascOk = if (norm(a - m) > 180) norm(a + 180) else a
        val q = arrayOfNulls<Double>(12); q[0] = ascOk; q[9] = m
        when (system) {
            System.PORPHYRY -> { val up = norm(ascOk - m) / 3; val down = norm(m + 180 - ascOk) / 3
                q[10] = norm(m + up); q[11] = norm(m + 2 * up); q[1] = norm(ascOk + down); q[2] = norm(ascOk + 2 * down) }
            System.REGIOMONTANUS -> { val t = tan(rad(lat)); val p1 = deg(atan(t * sin(rad(30.0)))); val p2 = deg(atan(t * sin(rad(60.0))))
                q[10] = rising(ramc - 60, p1, eps); q[11] = rising(ramc - 30, p2, eps); q[1] = rising(ramc + 30, p2, eps); q[2] = rising(ramc + 60, p1, eps) }
            System.CAMPANUS -> { val s = sin(rad(lat)); val c = cos(rad(lat)); val p1 = deg(asin(s / 2)); val p2 = deg(asin(sqrt(3.0) / 2 * s))
                val x1 = deg(atan(sqrt(3.0) / c)); val x2 = deg(atan(1 / (sqrt(3.0) * c)))
                q[10] = rising(ramc - x1, p1, eps); q[11] = rising(ramc - x2, p2, eps); q[1] = rising(ramc + x2, p2, eps); q[2] = rising(ramc + x1, p1, eps) }
            System.PLACIDUS -> {
                /** The degree whose right ascension lies [part] of its own semi-arc (by day when [day], else by night) from the meridian. */
                fun cusp(part: Double, day: Boolean): Double? {
                    var ra = if (day) ramc + 90 * part else ramc + 180 - 90 * part; var lon = 0.0
                    repeat(60) {
                        lon = norm(deg(atan2(sin(rad(ra)), cos(rad(ra)) * cos(rad(eps)))))
                        val d = asin(sin(rad(eps)) * sin(rad(lon))); val x = -tan(rad(lat)) * tan(d); if (abs(x) > 1) return null
                        val dsa = deg(acos(x)); val next = if (day) ramc + dsa * part else ramc + 180 - (180 - dsa) * part
                        if (abs(next - ra) < 1e-9) return lon; ra = next }
                    return lon
                }
                q[10] = cusp(1.0 / 3, true) ?: return null; q[11] = cusp(2.0 / 3, true) ?: return null; q[1] = cusp(2.0 / 3, false) ?: return null; q[2] = cusp(1.0 / 3, false) ?: return null }
            else -> {}
        }
        // the pole formula can return the opposite degree; a cusp of houses 11, 12, 2, 3 must lie in its own quarter, in order
        fun fix(i: Int, from: Double, span: Double) { val v = q[i]!!; if (norm(v - from) > span) q[i] = norm(v + 180) }
        val up = norm(ascOk - m); val down = norm(m + 180 - ascOk)
        fix(10, m, up); fix(11, m, up); fix(1, ascOk, down); fix(2, ascOk, down)
        for (i in 3..8) q[i] = norm(q[(i + 6) % 12]!! + 180)
        return q.map { it!! }
    }

    /** The sidereal time (RAMC) and latitude that give this Ascendant and Midheaven: lets a chart on file be re-divided without its birth data. */
    fun frameFromAngles(asc: Double, mc: Double, eps: Double): Pair<Double, Double> {
        val e = rad(eps); val ramc = norm(deg(atan2(sin(rad(mc)) * cos(e), cos(rad(mc))))); val t = rad(ramc)
        val lat = deg(atan(-(cos(t) / tan(rad(asc)) + sin(t) * cos(e)) / sin(e)))
        return ramc to lat
    }

    /** Which house (1-12) a zodiac degree falls in, given the cusps. */
    fun houseOf(lon: Double, cusps: List<Double>): Int { for (i in 0 until 12) { val a = cusps[i]; val span = norm(cusps[(i + 1) % 12] - a); if (norm(lon - a) < span) return i + 1 }; return 12 }

    /** Sidereal time of the place (as RAMC, degrees) and the obliquity for a moment, from the app's engine. */
    fun frame(eng: AstroEngine, z: ZonedDateTime, lon: Double = eng.place.lon): Pair<Double, Double> {
        val t = eng.time(z); return norm(siderealTime(t) * 15.0 + lon) to Angles.obliquity(t.tt / 36525.0) }
    fun at(system: System, eng: AstroEngine, z: ZonedDateTime, lat: Double = eng.place.lat, lon: Double = eng.place.lon): List<Double>? = frame(eng, z, lon).let { (r, e) -> cusps(system, r, e, lat) }

    fun fmt(lon: Double): String { val s = listOf("Ari", "Tau", "Gem", "Can", "Leo", "Vir", "Lib", "Sco", "Sag", "Cap", "Aqu", "Pis")[(norm(lon) / 30).toInt()]; val d = norm(lon) % 30
        return "%d°%02d' %s".format(d.toInt(), ((d - d.toInt()) * 60).toInt(), s) }
}
