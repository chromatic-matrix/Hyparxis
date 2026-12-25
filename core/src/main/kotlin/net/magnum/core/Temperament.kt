package net.magnum.core

/**
 * Temperament by the step-by-step count of Avelar and Ribeiro, On the Heavenly Spheres (pdf 295-298, table of qualities pdf 296).
 * Each testimony adds one pair of qualities; hot and moist is sanguine, hot and dry choleric, cold and dry melancholic, cold and moist phlegmatic.
 * The app's choices, stated on the screen: aspects are taken by whole sign, which the authors prefer; the Moon's nodes are left out.
 * The authors' own worked totals could not be used as a test because the full chart positions are not in the record.
 */
object Temperament {
    data class Entry(val why: String, val hot: Boolean, val moist: Boolean) { val name get() = if (hot && moist) "sanguine" else if (hot) "choleric" else if (moist) "phlegmatic" else "melancholic" }
    data class Result(val entries: List<Entry>) { fun count(n: String) = entries.count { it.name == n }
        val hot get() = entries.count { it.hot }; val cold get() = entries.count { !it.hot }; val moist get() = entries.count { it.moist }; val dry get() = entries.count { !it.moist }
        val order get() = listOf("sanguine", "choleric", "melancholic", "phlegmatic").sortedByDescending { count(it) } }
    private fun norm(x: Double) = ((x % 360) + 360) % 360
    private fun sign(l: Double) = (norm(l) / 30).toInt() % 12
    /** Signs by element: fire hot dry, earth cold dry, air hot moist, water cold moist (pdf 296). */
    fun ofSign(s: Int) = when (s % 4) { 0 -> true to false; 1 -> false to false; 2 -> true to true; else -> false to true }
    /** Season of the Sun's sign: spring hot moist, summer hot dry, autumn cold dry, winter cold moist (pdf 74, 296). */
    fun ofSeason(sunSign: Int) = when (sunSign / 3) { 0 -> true to true; 1 -> true to false; 2 -> false to false; else -> false to true }
    /** The Moon's quarter: first hot moist, second hot dry, third cold dry, fourth cold moist (pdf 187-189). */
    fun ofPhase(moon: Double, sun: Double) = when ((norm(moon - sun) / 90).toInt()) { 0 -> true to true; 1 -> true to false; 2 -> false to false; else -> false to true }
    private fun own(p: String, lon: Map<String, Double>): Pair<Boolean, Boolean> = when (p) { "Saturn" -> false to false; "Jupiter" -> true to true; "Mars" -> true to false; "Venus" -> true to true; "Mercury" -> false to false
        "Sun" -> ofSeason(sign(lon.getValue("Sun"))); else -> ofPhase(lon.getValue("Moon"), lon.getValue("Sun")) }
    private fun aspects(a: Int, b: Int) = ((a - b + 12) % 12) in setOf(2, 3, 4, 6, 8, 9, 10)

    fun of(lon: Map<String, Double>, asc: Double): Result { val e = ArrayList<Entry>(); fun add(why: String, q: Pair<Boolean, Boolean>) { e += Entry(why, q.first, q.second) }
        val a = sign(asc); val sun = lon.getValue("Sun"); val moon = lon.getValue("Moon"); val ms = sign(moon); val N = Dignities.SIGNS
        add("1. The Ascendant is in ${N[a]}", ofSign(a))
        val lord = Dignities.DOMICILE_LORD[a]; add("2. Its ruler, $lord, is in ${N[sign(lon.getValue(lord))]}", ofSign(sign(lon.getValue(lord))))
        CHALDEAN.filter { sign(lon.getValue(it)) == a }.forEach { p -> add("3. $p is in the first house: its own nature", own(p, lon)) }
        CHALDEAN.filter { aspects(sign(lon.getValue(it)), a) }.forEach { p -> when (p) { "Moon" -> add("4. The Moon aspects the Ascendant: her phase is taken, not her sign", ofPhase(moon, sun)); "Sun" -> add("4. The Sun aspects the Ascendant: the season is taken, not the sign", ofSeason(sign(sun)))
            else -> add("4. $p aspects the Ascendant from ${N[sign(lon.getValue(p))]}", ofSign(sign(lon.getValue(p)))) } }
        add("5. The Moon's quarter", ofPhase(moon, sun)); add("5. The Moon is in ${N[ms]}", ofSign(ms))
        CHALDEAN.filter { it != "Moon" && sign(lon.getValue(it)) == ms }.forEach { p -> add("6. $p is with the Moon: its own nature", own(p, lon)) }
        CHALDEAN.filter { it != "Moon" && aspects(sign(lon.getValue(it)), ms) }.forEach { p -> if (p == "Sun") add("7. The Sun aspects the Moon: the season is taken", ofSeason(sign(sun))) else add("7. $p aspects the Moon from ${N[sign(lon.getValue(p))]}", ofSign(sign(lon.getValue(p)))) }
        add("8. The Sun's season (${listOf("spring", "summer", "autumn", "winter")[sign(sun) / 3]})", ofSeason(sign(sun)))
        return Result(e) }
}
