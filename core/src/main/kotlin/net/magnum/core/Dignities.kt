package net.magnum.core

/**
 * The two minor essential dignities: bounds (terms) and faces (decans).
 *
 * Bounds are the EGYPTIAN bounds. Two of the owner's books print them and agree cell for cell (checked at build time by
 * tools/check_dignities.py against both records): Chris Brennan, Hellenistic Astrology (2017) p. 304, and Demetra George,
 * Ancient Astrology vol. 1 (2019) Table 17, pdf 242. George's Table 10 (pdf 168) misprints Cancer (Jupiter 20-25, Saturn
 * 26-30); her own Table 17 and the planets' Greater Years confirm the reading used here.
 * Each entry is (lord, end degree): the bound runs from the previous end (or 0) up to, but not including, this end.
 *
 * Faces are the Chaldean decans: Mars, Sun, Venus from 0° Aries, then on through the descending order of the spheres
 * (George Table 18, pdf 255; Picatrix 2.11).
 */
object Dignities {
    val EGYPTIAN_BOUNDS: List<List<Pair<String, Int>>> = listOf(
        listOf("Jupiter" to 6, "Venus" to 12, "Mercury" to 20, "Mars" to 25, "Saturn" to 30),       // Aries
        listOf("Venus" to 8, "Mercury" to 14, "Jupiter" to 22, "Saturn" to 27, "Mars" to 30),       // Taurus
        listOf("Mercury" to 6, "Jupiter" to 12, "Venus" to 17, "Mars" to 24, "Saturn" to 30),       // Gemini
        listOf("Mars" to 7, "Venus" to 13, "Mercury" to 19, "Jupiter" to 26, "Saturn" to 30),       // Cancer
        listOf("Jupiter" to 6, "Venus" to 11, "Saturn" to 18, "Mercury" to 24, "Mars" to 30),       // Leo
        listOf("Mercury" to 7, "Venus" to 17, "Jupiter" to 21, "Mars" to 28, "Saturn" to 30),       // Virgo
        listOf("Saturn" to 6, "Mercury" to 14, "Jupiter" to 21, "Venus" to 28, "Mars" to 30),       // Libra
        listOf("Mars" to 7, "Venus" to 11, "Mercury" to 19, "Jupiter" to 24, "Saturn" to 30),       // Scorpio
        listOf("Jupiter" to 12, "Venus" to 17, "Mercury" to 21, "Saturn" to 26, "Mars" to 30),      // Sagittarius
        listOf("Mercury" to 7, "Jupiter" to 14, "Venus" to 22, "Saturn" to 26, "Mars" to 30),       // Capricorn
        listOf("Mercury" to 7, "Venus" to 13, "Jupiter" to 20, "Mars" to 25, "Saturn" to 30),       // Aquarius
        listOf("Venus" to 12, "Jupiter" to 16, "Mercury" to 19, "Mars" to 28, "Saturn" to 30))      // Pisces
    /** The planets' Greater Years, which the Egyptian bounds of each planet add up to across the zodiac. */
    val GREATER_YEARS = mapOf("Jupiter" to 79, "Venus" to 82, "Mercury" to 76, "Mars" to 66, "Saturn" to 57)
    private val CHALDEAN = net.magnum.core.CHALDEAN

    private fun norm(lon: Double) = ((lon % 360) + 360) % 360
    fun boundLord(lon: Double): String { val l = norm(lon); val s = (l / 30).toInt() % 12; val d = l - s * 30
        return EGYPTIAN_BOUNDS[s].first { d < it.second }.first }
    /** The bound containing [lon], as (lord, start degree, end degree). */
    fun bound(lon: Double): Triple<String, Int, Int> { val l = norm(lon); val s = (l / 30).toInt() % 12; val d = l - s * 30
        var start = 0; for ((lord, end) in EGYPTIAN_BOUNDS[s]) { if (d < end) return Triple(lord, start, end); start = end }; error("unreachable") }
    /** Face (decan) lord: the 36 decans run Mars, Sun, Venus, Mercury, Moon, Saturn, Jupiter ... from 0° Aries. */
    fun faceLord(lon: Double): String { val k = (norm(lon) / 10).toInt() % 36; return CHALDEAN[(CHALDEAN.indexOf("Mars") + k) % 7] }
    // ── Major dignities, receptions and antiscia (13 Dec 2026, astrology roadmap 1A) ─────────────────────────────────
    val SIGNS = listOf("Aries","Taurus","Gemini","Cancer","Leo","Virgo","Libra","Scorpio","Sagittarius","Capricorn","Aquarius","Pisces")
    /** Domicile lord of each sign (traditional seven). */
    val DOMICILE_LORD = listOf("Mars","Venus","Mercury","Moon","Sun","Mercury","Venus","Mars","Jupiter","Saturn","Saturn","Jupiter")
    /** Exaltation lord of each sign, or null (Ptolemy, Tetrabiblos I.19; Brennan p. 286). */
    val EXALTATION_LORD = listOf("Sun","Moon",null,"Jupiter",null,"Mercury","Saturn",null,null,"Mars",null,"Venus")
    /** Dorothean triplicity lords per element: (day, night, participating) (Dorotheus I.1; Brennan p. 298). */
    val TRIPLICITY = mapOf("Fire" to Triple("Sun","Jupiter","Saturn"), "Earth" to Triple("Venus","Moon","Mars"),
        "Air" to Triple("Saturn","Mercury","Jupiter"), "Water" to Triple("Venus","Mars","Moon"))
    fun element(sign: Int) = listOf("Fire","Earth","Air","Water")[sign % 4]
    fun signOf(lon: Double) = (norm(lon) / 30).toInt() % 12
    /** Every essential dignity [planet] holds at [lon]; [day] chooses the triplicity ruler in charge. */
    fun dignitiesAt(planet: String, lon: Double, day: Boolean): List<String> { val s = signOf(lon); val t = TRIPLICITY.getValue(element(s))
        return buildList {
            if (DOMICILE_LORD[s] == planet) add("domicile"); if (EXALTATION_LORD[s] == planet) add("exaltation")
            if ((if (day) t.first else t.second) == planet) add("triplicity (in sect)") else if (planet == t.first || planet == t.second || planet == t.third) add("triplicity")
            if (boundLord(lon) == planet) add("bound"); if (faceLord(lon) == planet) add("face")
            if (DOMICILE_LORD[(s + 6) % 12] == planet) add("detriment (debility)"); if (EXALTATION_LORD[(s + 6) % 12] == planet) add("fall (debility)") } }
    /**
     * Reception: [host] receives [guest] when the guest stands in one of the host's dignities. Returned strongest first.
     * Mutual reception when each receives the other (Abu Ma'shar, Abbreviation III; Lilly, Christian Astrology I.26).
     */
    fun receives(host: String, guestLon: Double, day: Boolean): List<String> { val s = signOf(guestLon); val t = TRIPLICITY.getValue(element(s))
        return buildList {
            if (DOMICILE_LORD[s] == host) add("domicile"); if (EXALTATION_LORD[s] == host) add("exaltation")
            if (host == t.first || host == t.second || host == t.third) add("triplicity")
            if (boundLord(guestLon) == host) add("bound"); if (faceLord(guestLon) == host) add("face") } }
    data class Reception(val a: String, val b: String, val aReceivesB: List<String>, val bReceivesA: List<String>) {
        val mutual get() = aReceivesB.isNotEmpty() && bReceivesA.isNotEmpty()
        val mutualByMajor get() = aReceivesB.any { it == "domicile" || it == "exaltation" } && bReceivesA.any { it == "domicile" || it == "exaltation" } }
    fun reception(a: String, aLon: Double, b: String, bLon: Double, day: Boolean) = Reception(a, b, receives(a, bLon, day), receives(b, aLon, day))
    /** Antiscion: the reflection across the Cancer-Capricorn axis (solstitial points); contra-antiscion across Aries-Libra. */
    fun antiscion(lon: Double) = norm(180.0 - lon)
    fun contraAntiscion(lon: Double) = norm(360.0 - lon)
    /** Whether [b] falls on [a]'s antiscion or contra-antiscion within [orb] degrees (default 1°, Lilly's working orb). */
    fun antisciaContact(a: Double, b: Double, orb: Double = 1.0): String? {
        fun sep(x: Double, y: Double) = kotlin.math.abs(((x - y + 540) % 360) - 180)
        return when { sep(antiscion(a), b) <= orb -> "antiscion"; sep(contraAntiscion(a), b) <= orb -> "contra-antiscion"; else -> null } }
}
