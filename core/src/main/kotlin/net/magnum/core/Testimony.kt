package net.magnum.core

import kotlin.math.abs

/**
 * How the planets help and harm one another in a chart, as Demetra George sets the Hellenistic rules out in Ancient Astrology in
 * Theory and Practice, vol. 1 (the owner's copy, ARCHIVE-BOOK-PLM-0006): house joys (p. 235), a planet's own rulerships and
 * its chariot (pp. 261-263), whole sign testimony (pp. 440-442), adherence and connection (pp. 456-460), overcoming (pp. 475-487),
 * striking with a ray (pp. 492-493), opposition (pp. 498-500), enclosure (pp. 503-506), the domicile lord (pp. 511-513) and the three
 * kinds of bodyguard (pp. 534-539). Maltreatment (kakosis) comes from Mars and Saturn, bonification from Venus and Jupiter.
 * Signs count, not orbs, except where the book names degrees. Nothing here says what will happen: it reports what the rules find.
 */
object Testimony {
    val PLANETS = listOf("Sun", "Moon", "Mercury", "Venus", "Mars", "Jupiter", "Saturn")
    val MALEFIC = setOf("Mars", "Saturn"); val BENEFIC = setOf("Venus", "Jupiter")
    val JOY = mapOf("Mercury" to 1, "Moon" to 3, "Venus" to 5, "Mars" to 6, "Sun" to 9, "Jupiter" to 11, "Saturn" to 12)
    private val BAD_HOUSES = setOf(2, 3, 6, 8, 12); private val GOOD_HOUSES = setOf(1, 4, 5, 7, 9, 10, 11)
    private val CONFIGURED = setOf(2, 3, 4, 6, 8, 9, 10)
    private val ASPECT = mapOf(0 to "co-presence", 2 to "sextile", 10 to "sextile", 3 to "square", 9 to "square", 4 to "trine", 8 to "trine", 6 to "opposition")

    /** One thing the rules find about a planet: [good] true = bonified or guarded, false = maltreated. */
    data class Finding(val planet: String, val good: Boolean, val by: String, val how: String, val page: String, val weak: Boolean = false, val cancelled: String? = null)
    data class Row(val planet: String, val sign: Int, val house: Int, val joy: Boolean, val own: List<String>, val chariot: Boolean, val detriment: Boolean, val fall: Boolean,
                   val plus: List<String>, val minus: List<String>, val findings: List<Finding>) {
        val helped get() = findings.count { it.good && it.cancelled == null }; val harmed get() = findings.count { !it.good && it.cancelled == null }
    }

    private fun n(x: Double) = ((x % 360) + 360) % 360
    private fun sg(l: Double) = (n(l) / 30).toInt() % 12
    private fun dg(l: Double) = n(l) % 30
    private fun rel(from: Int, to: Int) = (to - from + 12) % 12

    /**
     * @param lon tropical longitudes of the seven planets; @param motion signed daily motion in degrees; @param asc the Ascendant; @param day true for a day chart.
     */
    fun chart(lon: Map<String, Double>, motion: Map<String, Double>, asc: Double, day: Boolean): List<Row> {
        val S = PLANETS.associateWith { sg(lon.getValue(it)) }; val D = PLANETS.associateWith { dg(lon.getValue(it)) }
        val H = PLANETS.associateWith { rel(sg(asc), S.getValue(it)) + 1 }
        val out = PLANETS.associateWith { mutableListOf<Finding>() }
        fun add(p: String, good: Boolean, by: String, how: String, page: String, weak: Boolean = false, cancelled: String? = null) { out.getValue(p) += Finding(p, good, by, how, page, weak, cancelled) }
        fun reach(p: String) = if (p == "Moon") 13.0 else 3.0

        // Adherence: two planets in one sign, the gap closing and within 3 degrees (13 for the Moon), pp. 456-459.
        for (i in PLANETS.indices) for (j in i + 1 until PLANETS.size) { val a = PLANETS[i]; val b = PLANETS[j]; if (S[a] != S[b]) continue
            val diff = D.getValue(b) - D.getValue(a); val closing = diff * (motion.getValue(a) - motion.getValue(b)) > 0; if (!closing) continue
            val f = if (abs(motion.getValue(a)) >= abs(motion.getValue(b))) a else b; val o = if (f == a) b else a; val gap = abs(diff)
            if (gap <= reach(f) && (o in MALEFIC || o in BENEFIC)) add(f, o in BENEFIC, o, "adherence: closing on $o in the same sign, ${"%.1f".format(gap)}° apart", "pp. 456-459") }

        // Connection: the faster planet applies to the slower one's ray within 3 degrees (13 for the Moon), pp. 459-460.
        for (f in PLANETS) for (s in PLANETS) { if (f == s || abs(motion.getValue(f)) <= abs(motion.getValue(s)) || motion.getValue(f) <= 0) continue
            val d = rel(S.getValue(f), S.getValue(s)); if (d !in CONFIGURED) continue
            val gap = D.getValue(s) - D.getValue(f); if (gap <= 0 || gap > reach(f)) continue; val asp = ASPECT.getValue(d)
            if (s in MALEFIC && (asp == "square" || asp == "opposition")) add(f, false, s, "connection: applying to $s's $asp ray, ${"%.1f".format(gap)}° away", "pp. 459-460")
            if (s in BENEFIC && (asp == "sextile" || asp == "trine")) add(f, true, s, "connection: applying to $s's $asp ray, ${"%.1f".format(gap)}° away", "pp. 459-460") }

        for (m in MALEFIC) { val bad = H.getValue(m) in BAD_HOUSES
            for (p in PLANETS) { if (p == m) continue
                // Overcoming: the malefic stands in the tenth sign from the planet, and itself in a bad house, pp. 484-487.
                if (bad && rel(S.getValue(m), S.getValue(p)) == 3) add(p, false, m, "overcome by $m from the superior square ($m in house ${H[m]})", "pp. 484-487")
                // Opposition from a malefic in a bad house, pp. 498-500.
                if (bad && rel(S.getValue(m), S.getValue(p)) == 6) add(p, false, m, "opposed by $m (in house ${H[m]})", "pp. 498-500")
                // Striking with a ray: the planet holds the superior square and the malefic's ray falls within 3 degrees, pp. 492-493.
                if (rel(S.getValue(p), S.getValue(m)) == 3 && abs(D.getValue(m) - D.getValue(p)) <= 3.0) add(p, false, m, "struck by $m's ray, ${"%.1f".format(abs(D.getValue(m) - D.getValue(p)))}° from it", "pp. 492-493") } }
        for (b in BENEFIC) { val good = H.getValue(b) in GOOD_HOUSES
            for (p in PLANETS) { if (p == b) continue; val d = rel(S.getValue(b), S.getValue(p))
                if (good && d in setOf(2, 3, 4)) add(p, true, b, "overcome by $b by ${ASPECT.getValue(d)} ($b in house ${H[b]})" + (if (d == 3) "; the square counts on Firmicus's word" else ""), "pp. 485-487", weak = d == 2)
                val back = rel(S.getValue(p), S.getValue(b))
                if (back in setOf(2, 3, 4) && abs(D.getValue(b) - D.getValue(p)) <= 3.0) add(p, true, b, "struck by $b's ray, ${"%.1f".format(abs(D.getValue(b) - D.getValue(p)))}° from it", "pp. 492-493") } }

        // Enclosure: a planet between the bodies or rays of both malefics (or both benefics), with no other ray between them within 7 degrees, pp. 503-506.
        fun point(x: String, sign: Int): Double? = rel(S.getValue(x), sign).let { if (it == 0 || it in CONFIGURED) D.getValue(x) else null }
        for (t in PLANETS) for ((pair, good) in listOf(listOf("Mars", "Saturn") to false, listOf("Venus", "Jupiter") to true)) { if (t in pair) continue
            val a = point(pair[0], S.getValue(t)) ?: continue; val b = point(pair[1], S.getValue(t)) ?: continue; val lo = minOf(a, b); val hi = maxOf(a, b); val td = D.getValue(t)
            if (td <= lo || td >= hi) continue
            val inter = PLANETS.firstOrNull { x -> x != t && x !in pair && point(x, S.getValue(t))?.let { it > lo && it < hi && abs(it - td) <= 7.0 } == true }
            add(t, good, pair.joinToString(" and "), "enclosed between ${pair[0]} at ${"%.0f".format(a)}° and ${pair[1]} at ${"%.0f".format(b)}° of its sign", "pp. 503-506", cancelled = inter?.let { "$it's ray comes between, within 7°" }) }

        // The domicile lord and the house itself, pp. 511-513.
        for (p in PLANETS) { val lord = Dignities.DOMICILE_LORD[S.getValue(p)]
            if (lord != p && lord in MALEFIC && H.getValue(lord) in BAD_HOUSES) add(p, false, lord, "its domicile lord $lord is in house ${H[lord]}", "pp. 511-513")
            if (lord != p && lord in BENEFIC && H.getValue(lord) in GOOD_HOUSES) add(p, true, lord, "its domicile lord $lord is in house ${H[lord]}" + (if (rel(S.getValue(p), S.getValue(lord)) !in CONFIGURED + 0) " (in aversion to it)" else ""), "pp. 511-513")
            if (H.getValue(p) in setOf(6, 12)) add(p, false, "house ${H[p]}", "placed in house ${H[p]}", "pp. 511-513") }

        // Bodyguards, pp. 534-539.
        fun dignified(x: String) = Dignities.DOMICILE_LORD[S.getValue(x)] == x || Dignities.EXALTATION_LORD[S.getValue(x)] == x
        for (g in PLANETS) { if (H.getValue(g) in setOf(1, 4, 7, 10) && dignified(g)) for (x in PLANETS) { if (x == g || !dignified(x)) continue
            if (rel(S.getValue(g), S.getValue(x)) in CONFIGURED && D.getValue(x) < D.getValue(g)) add(g, true, x, "bodyguard of the first kind: $x, itself in its own sign or exaltation, casts a ray ${"%.0f".format(D.getValue(g) - D.getValue(x))}° before it", "pp. 534-536") } }
        val light = if (day) "Sun" else "Moon"
        if (H.getValue(light) in setOf(1, 10)) for (x in if (day) listOf("Jupiter", "Saturn") else listOf("Venus", "Mars")) { val d = rel(S.getValue(light), S.getValue(x))
            if (d in setOf(2, 3, 4, 6) && (if (day) D.getValue(x) < D.getValue(light) else D.getValue(x) > D.getValue(light))) add(light, true, x, "bodyguard of the second kind: $x of the same sect casts its ${ASPECT.getValue(d)} ray " + (if (day) "ahead of" else "behind") + " the $light", "pp. 535-537") }
        val sun = lon.getValue("Sun"); val mercMorning = n(sun - lon.getValue("Mercury")) in 0.0..180.0
        for (g in PLANETS) { if (H.getValue(g) !in setOf(1, 10)) continue
            val cand = (if (day) listOf("Sun", "Jupiter", "Saturn") + (if (mercMorning) listOf("Mercury") else emptyList()) else listOf("Moon", "Venus", "Mars") + (if (!mercMorning) listOf("Mercury") else emptyList())) - g
            for (x in cand) { val arc = if (day) n(lon.getValue(g) - lon.getValue(x)) else n(lon.getValue(x) - lon.getValue(g)); if (arc <= 0 || arc >= 180) continue
                if (g == "Sun" && (arc < 15 || arc > 120)) continue; if (g == "Moon" && arc > 7) continue
                add(g, true, x, "bodyguard of the third kind: $x " + (if (day) "rises before it" else "follows behind it") + ", ${"%.0f".format(arc)}° away", "pp. 535-539") } }

        return PLANETS.map { p -> val s = S.getValue(p); val tri = Dignities.TRIPLICITY.getValue(Dignities.element(s))
            val own = buildList { if (Dignities.DOMICILE_LORD[s] == p) add("domicile"); if (Dignities.EXALTATION_LORD[s] == p) add("exaltation"); if ((if (day) tri.first else tri.second) == p) add("triplicity"); if (Dignities.boundLord(lon.getValue(p)) == p) add("bound") }
            val plus = BENEFIC.filter { it != p && rel(S.getValue(it), s) in setOf(0, 2, 10, 4, 8) }; val minus = MALEFIC.filter { it != p && rel(S.getValue(it), s) in setOf(0, 3, 9, 6) }
            Row(p, s, H.getValue(p), JOY[p] == H.getValue(p), own, own.size >= 2, Dignities.DOMICILE_LORD[(s + 6) % 12] == p, Dignities.EXALTATION_LORD[(s + 6) % 12] == p, plus, minus, out.getValue(p)) }
    }
}
