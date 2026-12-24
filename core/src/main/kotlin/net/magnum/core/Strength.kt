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
        WILSON("Wilson", "James Wilson, Dictionary of Astrology (1819), pdf 64-66, which corrects two lines garbled in deVore's reprint; Wilson himself calls this the modern system and argues against it (pdf 66)", "mutual reception; besieging; hayz; terms of the fortunes and infortunes; Cor Leonis, Spica and Algol; two lines of the printed table are garbled"),
        PAPUS("Papus", "Astrology for Initiates, pdf 37-38", "reception; the four Royal Stars; 'under the beams' as he defines it (the sign the Sun has just left)"),
        AVELAR("Avelar", "Avelar and Ribeiro, On the Heavenly Spheres, pdf 107, 228-231 (the running text, which their worked example follows)", "mutual reception; joys; assisted and besieged; void of course and feral; dustoria; quadrant conformity; the Moon's via combusta; stations") }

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

    /** [houseOf] gives the house of a longitude; left out, houses are whole-sign from the Ascendant. Owner, 24 Dec 2026: Avelar's score is shown by whole sign and by quadrant houses, both. */
    fun score(book: Book, planet: String, sky: Map<String, Body>, asc: Double, day: Boolean, northNode: Double? = null, houseOf: ((Double) -> Int)? = null, above: ((Double) -> Boolean)? = null): Score {
        if (book == Book.AVELAR) return avelar(planet, sky, asc, day, northNode, houseOf ?: { place(it, asc) }, above)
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
        val h = houseOf?.invoke(lon) ?: place(lon, asc)
        when (h) { 1, 10 -> add("in place $h", 5); 4, 7, 11 -> add("in place $h", 4); 2, 5 -> add("in place $h", 3); 9 -> add("in place 9", 2); 3 -> add("in place 3", 1)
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
                Book.WILSON -> { if (cazimi) add("in cazimi (within 17')", 5) else if (fromSun <= 8.5) add("combust (within 8°30', Lilly's figure; Wilson's table gives none)", -5) else add("free from combustion", 5)
                    if (!cazimi && fromSun > 8.5 && fromSun <= 17.0) add("under the sunbeams (within 17°)", -4) }
                Book.AVELAR -> {}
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

    /** Avelar and Ribeiro's scoresheet. Triplicity counts for any of the three rulers of the element (pdf 109-111); peregrine is -5 beside any detriment or fall. */
    private fun avelar(planet: String, sky: Map<String, Body>, asc: Double, day: Boolean, northNode: Double?, houseOf: (Double) -> Int, above: ((Double) -> Boolean)?): Score {
        val me = sky.getValue(planet); val lon = me.lon; val sun = sky.getValue("Sun").lon; val s = sign(lon); val out = ArrayList<Line>(); fun add(what: String, pts: Int) { out += Line(what, pts) }
        val dom = Dignities.DOMICILE_LORD[s] == planet; val exa = Dignities.EXALTATION_LORD[s] == planet; val t = Dignities.TRIPLICITY.getValue(Dignities.element(s)); val trip = planet == t.first || planet == t.second || planet == t.third
        val term = Dignities.boundLord(lon) == planet; val face = Dignities.faceLord(lon) == planet
        if (dom) add("rulership", 5); if (exa) add("exaltation", 4); if (trip) add("triplicity (one of the three rulers)", 3); if (term) add("term", 2); if (face) add("face", 1)
        if (Dignities.DOMICILE_LORD[(s + 6) % 12] == planet) add("exile or detriment", -5); if (Dignities.EXALTATION_LORD[(s + 6) % 12] == planet) add("fall", -4)
        if (!(dom || exa || trip || term || face)) add("peregrine", -5)
        when (val h = houseOf(lon)) { 1, 10 -> add("house $h", 5); 7, 4, 11 -> add("house $h", 4); 5, 2 -> add("house $h", 3); 9 -> add("house 9", 2); 3 -> add("house 3", 1); 12 -> add("house 12", -5); 8 -> add("house 8", -4); 6 -> add("house 6", -3) }
        val light = planet == "Sun" || planet == "Moon"
        if (planet != "Sun") { val d = sep(lon, sun)
            when { d <= 17.0 / 60 -> add("cazimi (within 17')", 5); d <= 8.0 -> add("combust (within 8°)", -6); d < 17.0 -> add("under the beams (within 17°)", -4); else -> add("free of combustion and the beams", 5) }
            val away = norm(lon - sun).let { if (it > 180) 360 - it else it }; val later = sep(lon + me.perDay - sky.getValue("Sun").perDay, sun); val increasing = if (planet in setOf("Saturn", "Jupiter", "Mars")) norm(sun - lon) < 180 else later > away
            add(if (increasing) "increasing in light" else "decreasing in light", if (increasing) 1 else -1)
            val oriental = norm(sun - lon) < 180; val good = if (planet in setOf("Saturn", "Jupiter", "Mars")) oriental else !oriental
            add((if (oriental) "oriental" else "occidental") + " of the Sun", if (good) 2 else -2) }
        if (!light) add(if (me.perDay >= 0) "direct" else "retrograde", if (me.perDay >= 0) 4 else -5)
        MEAN[planet]?.let { m -> add(if (abs(me.perDay) > m) "fast" else "slow", if (abs(me.perDay) > m) 2 else -2) }
        fun close(o: String, angle: Double): Boolean { val b = sky[o] ?: return false; if (o == planet) return false; val now = abs(sep(lon, b.lon) - angle); val next = abs(sep(lon + me.perDay / 24, b.lon + b.perDay / 24) - angle); return now <= 1.0 || (now <= 6.0 && next < now) }
        listOf("Jupiter", "Venus").firstOrNull { close(it, 0.0) }?.let { add("conjunct $it (applying within 6°, or within 1°: the app's figures for \"applying or very close\")", 5) }
        listOf("Jupiter", "Venus").firstOrNull { close(it, 120.0) }?.let { add("trine $it", 4) }; listOf("Jupiter", "Venus").firstOrNull { close(it, 60.0) }?.let { add("sextile $it", 3) }
        listOf("Saturn", "Mars").firstOrNull { close(it, 0.0) }?.let { add("conjunct $it", -5) }; listOf("Saturn", "Mars").firstOrNull { close(it, 180.0) }?.let { add("opposite $it", -4) }; listOf("Saturn", "Mars").firstOrNull { close(it, 90.0) }?.let { add("square $it", -3) }
        northNode?.let { n -> if (sep(lon, n + 180) <= 12) add("conjunct the South Node (within 12°)", -5) }
        if (above != null && planet != "Mercury") { val masc = s % 2 == 0; val up = above(lon); val sectHalf = if (day) up else !up   /* true when the planet is in the Sun's hemisphere */
            val (wantMasc, wantSunHalf) = when (planet) { "Sun", "Saturn", "Jupiter" -> true to true; else -> (planet == "Mars") to false }
            if (masc == wantMasc && sectHalf == wantSunHalf) add("in hayz", 3) else if (masc != wantMasc && sectHalf != wantSunHalf) add("contrary to hayz", -2) }
        return Score(planet, Book.AVELAR, out)
    }
}
