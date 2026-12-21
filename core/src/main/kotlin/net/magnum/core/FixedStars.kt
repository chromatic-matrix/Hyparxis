package net.magnum.core

import io.github.cosinekitty.astronomy.Spherical
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.rotationEctEqj
import io.github.cosinekitty.astronomy.rotationEqjEct
import java.time.ZonedDateTime
import kotlin.math.abs

/**
 * Fixed stars as Vivian Robson gives them in The Fixed Stars and Constellations in Astrology (1923), record ARCHIVE-BOOK-PDG-0021, tables
 * fixed_star* (tools/gen_fixed_stars.py). The app adds only arithmetic:
 *  - a star's longitude for a date: his 1920 longitude and latitude moved by precession with the app's astronomy engine (Astronomy
 *    Engine's precession and nutation model, the same one that places the planets: ecliptic of 1920 to the J2000 equator to the ecliptic of
 *    the date). Proper motion is ignored (a few seconds of arc a century for most stars);
 *  - conjunctions by longitude only, within his orb where the record gives exactly one, else 1 degree, labelled as the app's default;
 *    or, when chosen, his orbs by magnitude (table fixed_star_mag_orb, his rule for 1st to 4th magnitude, pdf p. 97 of the scan), a star of
 *    any other printed magnitude (half magnitudes, 5th and fainter, clusters) keeping the default and saying so;
 *  - the Moon's mansion by his limits, when the record has his mansions.
 * Nothing is read into a star that the record does not hold; a star with no 1920 longitude is listed but never placed.
 */
object FixedStars {
    /** Robson's longitudes are for 1920; taken as 1 January 1920, 0h UT (the record gives the year only). */
    val EPOCH: ZonedDateTime = ZonedDateTime.of(1920, 1, 1, 0, 0, 0, 0, java.time.ZoneOffset.UTC)
    const val APP_DEFAULT_ORB = 1.0
    const val PRECESSION_NOTE = "Moved from 1920 by precession with the app's astronomy engine (the model that places the planets); proper motion left out."

    data class Star(val id: Int, val name: String, val otherNames: String, val bayer: String, val constellation: String, val lon1920Text: String,
                    val lon1920: Double?, val latText: String, val lat: Double?, val ra: String, val decl: String, val magnitude: String, val mag: Double?,
                    val nature: String, val influence: String, val notes: String, val page: String, val unsure: String, val book: String, val author: String)
    data class WithPoint(val starId: Int, val point: String, val asPrinted: String, val text: String, val page: String)
    /** A mansion of Robson's. [system]: "arabic", "hindu" or "chinese" for his three lists of 28 (numbered alike by their stars; audit D-09), ""
     *  for a plain list. Only the Arabic rows carry limits (his ecliptic rule: equal mansions, the 27th from 0° Aries). */
    data class Mansion(val n: Int?, val name: String, val fromText: String, val fromDeg: Double?, val toDeg: Double?, val signification: String, val page: String, val unsure: String,
                       val system: String = "", val star: String = "", val starLonText: String = "", val ruledBy: String = "", val spirit: String = "", val nature: String = "")
    data class Rule(val kind: String, val text: String, val value: Double?, val page: String)
    data class Orb(val degrees: Double, val label: String)
    /** His orb for a star of one whole magnitude, as the record prints it (tools/gen_fixed_stars.py, table fixed_star_mag_orb). */
    data class MagOrb(val magnitude: Int, val degrees: Double, val page: String)
    /** The orb used for one star: [his] true when it is Robson's by magnitude. */
    data class StarOrb(val degrees: Double, val label: String, val his: Boolean)
    data class Hit(val point: String, val pointLon: Double, val star: Star, val starLon: Double, val separation: Double)

    private fun epochTime(): Time = Time.fromMillisecondsSince1970(EPOCH.toInstant().toEpochMilli())
    private fun time(z: ZonedDateTime): Time = Time.fromMillisecondsSince1970(z.toInstant().toEpochMilli())

    /** (longitude, latitude) of date [at] for a point given in the ecliptic of [from] (default: Robson's 1920). Latitude 0 when unknown. */
    fun precess(lon: Double, lat: Double?, at: ZonedDateTime, from: ZonedDateTime = EPOCH): Pair<Double, Double> {
        val t0 = if (from == EPOCH) epochTime() else time(from); val t1 = time(at)
        val v = Spherical(lat ?: 0.0, lon, 1.0).toVector(t0)
        val r = (rotationEctEqj(t0) combine rotationEqjEct(t1)).rotate(v).toSpherical()
        return r.lon to r.lat
    }

    /** Today's longitude of a star, or null when the record gives none for 1920. */
    fun longitudeOn(s: Star, at: ZonedDateTime): Double? = s.lon1920?.let { precess(it, s.lat, at).first }

    /** The orb to use: Robson's when the record's rules give exactly one figure for orbs, else the app's default (or [custom]). */
    fun orb(rules: List<Rule>, custom: Double? = null): Orb {
        if (custom != null) return Orb(custom, "${fmt(custom)}°, set by you")
        val his = rules.filter { it.kind == "orb" }.mapNotNull { it.value }.distinct()
        return if (his.size == 1) Orb(his[0], "${fmt(his[0])}°, Robson's orb" + (rules.firstOrNull { it.kind == "orb" && it.value == his[0] }?.page?.takeIf { it.isNotBlank() }?.let { ", p. $it" } ?: ""))
        else Orb(APP_DEFAULT_ORB, "${fmt(APP_DEFAULT_ORB)}°, the app's default (no single orb from Robson in the record)")
    }

    /**
     * Robson's orb by magnitude for [s]: his figure when the star's printed magnitude is a whole number his table covers (1 to 4), else
     * [fallback] with the reason. A half magnitude (2½) or 5th and fainter is not in his rule, so nothing is guessed for it.
     */
    fun orbByMagnitude(s: Star, table: List<MagOrb>, fallback: Orb): StarOrb {
        val m = s.mag
        val row = if (m != null && m == Math.floor(m)) table.firstOrNull { it.magnitude == m.toInt() } else null
        if (row != null) return StarOrb(row.degrees, "${dm(row.degrees)}, Robson's orb for magnitude ${row.magnitude}" + (row.page.takeIf { it.isNotBlank() }?.let { ", $it" } ?: ""), true)
        val why = when {
            table.isEmpty() -> "no orbs by magnitude in the record"
            s.magnitude.isBlank() -> "no printed magnitude"
            else -> "Robson gives no orb for magnitude ${s.magnitude}"
        }
        return StarOrb(fallback.degrees, "${dm(fallback.degrees)}, the app's default ($why)", false)
    }

    /** Degrees as d°m′ (7.5 -> 7°30′). */
    fun dm(x: Double): String { val tot = Math.round(x * 60).toInt(); return if (tot % 60 == 0) "${tot / 60}°" else "${tot / 60}°${tot % 60}′" }

    /** Robson's stated precession rate, when the record gives one (shown as his; the app uses its engine). */
    fun hisPrecession(rules: List<Rule>): Rule? = rules.firstOrNull { it.kind == "precession" }

    private fun fmt(x: Double) = if (x == Math.floor(x)) x.toInt().toString() else "%.2f".format(x).trimEnd('0')
    fun arc(a: Double, b: Double): Double = abs(((b - a + 540) % 360) - 180)

    /** Every chart point within [orb] of a star's longitude for the date, closest first. [starLons]: star to its longitude on that date. */
    fun conjunctions(points: Map<String, Double>, starLons: List<Pair<Star, Double>>, orb: Double): List<Hit> = conjunctionsEach(points, starLons) { orb }

    /** As above with an orb per star (Robson's by magnitude). */
    fun conjunctionsEach(points: Map<String, Double>, starLons: List<Pair<Star, Double>>, orbOf: (Star) -> Double): List<Hit> =
        points.flatMap { (p, pl) -> starLons.mapNotNull { (s, sl) -> val d = arc(pl, sl); if (d <= orbOf(s) + 1e-9) Hit(p, pl, s, sl, d) else null } }.sortedBy { it.separation }

    /** Robson's number for the mansion the Picatrix and the equal-division tables number [picatrixN] (1 = from 0° Aries): his lists begin with
     *  the Pleiades, and "the 1st mansion [is] the 27th in the lists here given" (his own words). */
    fun robsonNumber(picatrixN: Int): Int = ((picatrixN - 1 + 26) % 28 + 28) % 28 + 1
    /** Robson's rows for one of his numbers, one per list, in the order Arabic, Hindu, Chinese. */
    fun robsonRows(mansions: List<Mansion>, robsonN: Int): List<Mansion> =
        listOf("arabic", "hindu", "chinese").mapNotNull { sys -> mansions.firstOrNull { it.system == sys && it.n == robsonN } }
    /** The pdf page from a page field such as "scan … pdf p. 64", else the field. */
    fun pdfPage(p: String): String = Regex("pdf\\.?\\s*p+\\.?\\s*([0-9][0-9\\-–]*)", RegexOption.IGNORE_CASE).find(p)?.groupValues?.get(1) ?: p

    /** The mansion [lon] falls in, by Robson's limits: each from its start to the next start (or its own end when the record gives one). */
    fun mansionAt(lon: Double, mansions: List<Mansion>): Mansion? {
        val ms = mansions.filter { it.fromDeg != null }.sortedBy { it.fromDeg }
        if (ms.isEmpty()) return null
        val x = ((lon % 360) + 360) % 360
        for ((i, m) in ms.withIndex()) {
            val start = m.fromDeg!!; val end = m.toDeg ?: ms[(i + 1) % ms.size].fromDeg!!
            val inside = if (end > start) x >= start && x < end else x >= start || x < end
            if (inside) return m
        }
        return null
    }

    /** His text for a star with a point: the planet's own name, or "Ascendant" (rising) / "Midheaven" (culminating). */
    fun textFor(point: String, starId: Int, with: List<WithPoint>): WithPoint? = with.firstOrNull { it.starId == starId && it.point.equals(point, true) }
}
