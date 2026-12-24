package net.magnum.core

import kotlin.math.abs

/**
 * A planet's strength by three printed point tables, side by side (owner, 24 Dec 2026: "All three"):
 *  Lilly, Christian Astrology, the table at p. 177 of the owner's copy; Wilson, as deVore's Encyclopedia prints him (pdf 93-95);
 *  Papus, Astrology for Initiates (pdf 37-38). Each line names the row it comes from. Rows the app cannot yet test are listed, never guessed.
 * Places are whole-sign from the Ascendant. Triplicity is by day and night ruler (fire Sun/Jupiter, earth Venus/Moon, air Saturn/Mercury, water Mars).
 * Terms and faces are from the tables the app already holds (Egyptian terms, Chaldean faces); a book's own term table may differ in places.
 */
object Strength {
    data class Body(val lon: Double, val perDay: Double)
    data class Line(val what: String, val points: Int)
    data class Score(val planet: String, val book: Book, val lines: List<Line>) { val total get() = lines.sumOf { it.points } }
    enum class Book(val label: String, val page: String, val notCounted: String) {
        LILLY("Lilly", "Christian Astrology, table at p. 177 of your copy", "mutual reception; besieging; Cor Leonis, Spica and Algol"),
        WILSON("Wilson", "in deVore, Encyclopedia of Astrology, pdf 93-95", "mutual reception; besieging; hayz; terms of the fortunes and infortunes; Cor Leonis, Spica and Algol; two lines of the printed table are garbled"),
        PAPUS("Papus", "Astrology for Initiates, pdf 37-38", "reception; the four Royal Stars; 'under the beams' as he defines it (the sign the Sun has just left)") }

    val MEAN = mapOf("Saturn" to 0.0334, "Jupiter" to 0.0831, "Mars" to 0.5240, "Sun" to 0.9856, "Venus" to 0.9856, "Mercury" to 0.9856, "Moon" to 13.1764)
    private val TRIP = listOf("Sun" to "Jupiter", "Venus" to "Moon", "Saturn" to "Mercury", "Mars" to "Mars")
    private fun norm(x: Double) = ((x % 360) + 360) % 360
    private fun sep(a: Double, b: Double) = abs(((a - b + 540) % 360) - 180)
    private fun sign(l: Double) = (norm(l) / 30).toInt() % 12
    private fun deg(l: Double) = (norm(l) % 30).toInt()
    fun place(lon: Double, asc: Double) = ((sign(lon) - sign(asc) + 12) % 12) + 1
    /** Partile: the same degree number in signs the right distance apart. */
    fun partile(a: Double, b: Double, signsApart: Int) = deg(a) == deg(b) && ((sign(a) - sign(b) + 12) % 12).let { it == signsApart || it == (12 - signsApart) % 12 }
    private fun within(a: Double, b: Double, angle: Double, orb: Double) = abs(sep(a, b) - angle) <= orb

    fun score(book: Book, planet: String, sky: Map<String, Body>, asc: Double, day: Boolean, northNode: Double? = null): Score {
        val me = sky.getValue(planet); val lon = me.lon; val sun = sky.getValue("Sun").lon; val s = sign(lon); val out = ArrayList<Line>()
        fun add(what: String, pts: Int) { out += Line(what, pts) }
        val dom = Dignities.DOMICILE_LORD[s] == planet; val exa = Dignities.EXALTATION_LORD[s] == planet
        val trip = TRIP[s % 4].let { if (day) it.first else it.second } == planet
        val term = Dignities.boundLord(lon) == planet; val face = Dignities.faceLord(lon) == planet
        val det = Dignities.DOMICILE_LORD[(s + 6) % 12] == planet; val fall = Dignities.EXALTATION_LORD[(s + 6) % 12] == planet
        val papus = book == Book.PAPUS
        if (dom) add("in its own sign", 5); if (exa) add("in its exaltation", 4); if (trip) add("in its triplicity", 3)
        if (!papus) { if (term) add("in its own term", 2); if (face) add("in its own face", 1) }
        if (det) add("in its detriment", -5); if (fall) add("in its fall", -4)
        if (!(dom || exa || trip || (!papus && (term || face)))) add("peregrine", -5)
        val h = place(lon, asc)
        when (h) { 1, 10 -> add("in place $h", 5); 4, 7, 11 -> add("in place $h", 4); 2, 5 -> add("in place $h", if (book == Book.WILSON) 2 else 3); 9 -> add("in place 9", 2); 3 -> add("in place 3", 1)
            12 -> add("in place 12", -5); 6, 8 -> add("in place $h", if (book == Book.LILLY) -2 else -4) }
        val light = planet == "Sun" || planet == "Moon"; val fromSun = sep(lon, sun)
        if (!papus) {
            if (!light) { if (me.perDay >= 0) add("direct", 4) else add("retrograde", -5) }
            MEAN[planet]?.let { m -> if (abs(me.perDay) > m) add("swift in motion", 2) else if (!(book == Book.WILSON && light)) add("slow in motion", -2) }
        }
        val oriental = norm(sun - lon) < 180
        if (planet in setOf("Saturn", "Jupiter", "Mars")) { if (oriental) add("oriental of the Sun", 2) else add("occidental of the Sun", -2) }
        if (planet in setOf("Venus", "Mercury")) { if (!oriental) add("occidental of the Sun", 2) else if (book != Book.LILLY) add("oriental of the Sun", -2) }
        if (planet == "Moon") { if (norm(lon - sun) < 180) add("increasing in light", 2) else add("decreasing in light", -2) }
        if (planet != "Sun") {
            val cazimi = fromSun <= 17.0 / 60
            when (book) {
                Book.LILLY -> when { cazimi -> add("cazimi, in the heart of the Sun (within 17')", 5); fromSun <= 8.5 -> add("combust (within 8°30')", -5); fromSun <= 17.0 -> add("under the Sun's beams (within 17°)", -4); else -> add("free from combustion and the Sun's beams", 5) }
                Book.WILSON -> when { cazimi -> add("cazimi (within 17')", 5); fromSun <= 8.5 -> add("combust (within 8°30', Lilly's figure; Wilson's line is garbled)", -5); fromSun <= 17.0 -> add("under the sunbeams (within 17°)", -4) }
                Book.PAPUS -> { if (fromSun <= 8.5) add("combust (within 8°30'; his line is damaged in print and gives no figure)", -5)
                    if (!(norm(lon) >= 77.0 && norm(lon) < 102.0)) add("free of the Combust Way as Papus bounds it (18 Gemini to 12 Cancer)", 5) }
            }
        }
        val ben = listOf("Jupiter", "Venus").filter { it != planet }.mapNotNull { n -> sky[n]?.let { n to it.lon } }
        val mal = listOf("Saturn", "Mars").filter { it != planet }.mapNotNull { n -> sky[n]?.let { n to it.lon } }
        if (papus) {
            ben.firstOrNull { within(lon, it.second, 0.0, 6.0) }?.let { add("conjunct ${it.first} (within 6°, the app's figure; he gives none)", 5) }
            ben.firstOrNull { within(lon, it.second, 120.0, 6.0) }?.let { add("trine ${it.first} (within 6°)", 4) }
            ben.firstOrNull { within(lon, it.second, 60.0, 6.0) }?.let { add("sextile ${it.first} (within 6°)", 3) }
            mal.firstOrNull { within(lon, it.second, 0.0, 6.0) }?.let { add("conjunct ${it.first} (within 6°)", -5) }
            mal.firstOrNull { within(lon, it.second, 180.0, 6.0) }?.let { add("opposite ${it.first} (within 6°)", -4) }
            mal.firstOrNull { within(lon, it.second, 90.0, 6.0) }?.let { add("square ${it.first} (within 6°)", -3) }
        } else {
            ben.firstOrNull { partile(lon, it.second, 0) }?.let { add("partile conjunction with ${it.first}", 5) }
            ben.firstOrNull { partile(lon, it.second, 4) }?.let { add("partile trine to ${it.first}", 4) }
            ben.firstOrNull { partile(lon, it.second, 2) }?.let { add("partile sextile to ${it.first}", 3) }
            if (book == Book.WILSON) mal.firstOrNull { partile(lon, it.second, 0) }?.let { add("partile conjunction with ${it.first}", -5) }
            mal.firstOrNull { partile(lon, it.second, 6) }?.let { add("partile opposition of ${it.first}", -4) }
            mal.firstOrNull { partile(lon, it.second, 3) }?.let { add("partile square of ${it.first}", -3) }
            northNode?.let { n -> if (partile(lon, n, 0)) add("partile conjunction with the Dragon's Head", 4); if (partile(lon, n + 180, 0)) add("partile conjunction with the Dragon's Tail", -4) }
        }
        return Score(planet, book, out)
    }
}
