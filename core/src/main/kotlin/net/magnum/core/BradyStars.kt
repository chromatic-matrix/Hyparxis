package net.magnum.core

import org.json.JSONObject

/**
 * The 64 stars of Brady's Book of Fixed Stars (tools/stars/gen_brady_stars.py). Owner, 24 Dec 2026: positions are computed from a modern star list and her
 * printed figures are shown only as what the book prints (several cannot be right); older writers' readings stand beside hers, each under its own name.
 * Longitude for a date = the J2000 ecliptic longitude plus general precession (50.29 seconds of arc a year); proper motion after 2000 is ignored.
 */
object BradyStars {
    data class Star(val name: String, val constellation: String, val designation: String, val magnitude: String, val meaning: String, val pages: String, val dataPage: String,
                    val earlier: List<String>, val printed: List<Pair<String, String>>, val note: String, val catalogueName: String, val lon2000: Double?, val lat2000: Double?, val pedDiff: Double?, val myth: String, val ra2000: Double? = null, val dec2000: Double? = null, /** proper motion, thousandths of a second of arc a year (the catalogue's pmra already includes cos dec) */ val pmRa: Double = 0.0, val pmDec: Double = 0.0)
    class Data(val book: String, val catalogue: String, val stars: List<Star>)
    const val PRECESSION_PER_YEAR = 50.29 / 3600
    private val LABEL = mapOf("ra_printed" to "Right ascension", "dec_printed" to "Declination", "ped_2000" to "Projected degree", "culmination_degree" to "Culminates with", "latitude_limits" to "Rises and sets between")
    private var kept: Data? = null
    fun load(ctx: android.content.Context): Data = kept ?: parse(ctx.assets.open("brady_stars.json").bufferedReader().use { it.readText() }).also { kept = it }
    fun parse(text: String): Data { val o = JSONObject(text); val a = o.getJSONArray("stars")
        return Data(o.getString("book"), o.getString("catalogue"), List(a.length()) { i -> a.getJSONObject(i).let { s -> val p = s.getJSONObject("printed")
            Star(s.getString("name"), s.optString("con"), s.optString("des"), s.optString("mag"), s.optString("meaning"), s.optString("pages"), s.optString("dataPage"),
                s.getJSONArray("earlier").let { e -> List(e.length()) { e.getString(it) } }, LABEL.keys.filter { p.has(it) }.map { LABEL.getValue(it) to p.getString(it) }, s.optString("note"), s.optString("cat"),
                if (s.isNull("lon2000")) null else s.getDouble("lon2000"), if (s.isNull("lat2000")) null else s.getDouble("lat2000"), if (s.isNull("pedDiff")) null else s.getDouble("pedDiff"), s.optString("myth"), if (s.isNull("ra2000")) null else s.getDouble("ra2000"), if (s.isNull("dec2000")) null else s.getDouble("dec2000"), s.optDouble("pmra", 0.0).let { if (it.isNaN()) 0.0 else it }, s.optDouble("pmdec", 0.0).let { if (it.isNaN()) 0.0 else it }) } }) }
    fun longitudeOn(s: Star, date: java.time.LocalDate): Double? = s.lon2000?.let { (((it + (date.year + (date.dayOfYear - 1) / 365.25 - 2000.0) * PRECESSION_PER_YEAR) % 360) + 360) % 360 }
    fun place(lon: Double): String { val sign = (lon / 30).toInt() % 12; val d = lon - sign * 30; val deg = d.toInt(); val min = ((d - deg) * 60).toInt(); return "$deg° ${Dignities.SIGNS[sign]} ${"%02d".format(min)}'" }
    /** Stars within [orb] degrees of longitude of a chart point. By longitude only; Brady's own method is parans. */
    fun near(d: Data, points: Map<String, Double>, date: java.time.LocalDate, orb: Double = 1.0): List<Triple<Star, String, Double>> = d.stars.flatMap { s -> val l = longitudeOn(s, date) ?: return@flatMap emptyList()
        points.mapNotNull { (p, pl) -> val sep = Math.abs(((l - pl + 540) % 360) - 180); if (sep <= orb) Triple(s, p, sep) else null } }.sortedBy { it.third }
}
