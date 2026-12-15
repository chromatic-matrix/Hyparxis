package net.magnum.core

import kotlin.math.abs

/**
 * The whole chart at a glance: elements and modes, hemispheres, stelliums, and the classic aspect patterns.
 * Counting uses the ten bodies (no angles) so the totals are comparable between charts; orbs are stated with each pattern.
 */
object ChartOverview {
    private val SIGNS = net.magnum.core.SIGNS
    private val ELEMENTS = listOf("Fire", "Earth", "Air", "Water"); private val MODES = listOf("Cardinal", "Fixed", "Mutable")
    private fun n(x: Double) = ((x % 360) + 360) % 360
    private fun sep(a: Double, b: Double) = abs(((a - b + 540) % 360) - 180)
    fun signIndex(lon: Double) = (n(lon) / 30).toInt()

    data class Pattern(val name: String, val bodies: List<String>, val note: String)
    data class Overview(val elements: Map<String, List<String>>, val modes: Map<String, List<String>>, val above: List<String>, val below: List<String>,
                        val east: List<String>, val west: List<String>, val stelliums: Map<String, List<String>>, val patterns: List<Pattern>)

    /** [bodies] longitudes by name; [asc] the Ascendant (for hemispheres, whole sign: houses 7-12 are above the horizon). */
    fun of(bodies: Map<String, Double>, asc: Double, orb: Double = 7.0): Overview {
        val el = ELEMENTS.associateWith { e -> bodies.filter { ELEMENTS[signIndex(it.value) % 4] == e }.keys.toList() }
        val md = MODES.associateWith { m -> bodies.filter { MODES[signIndex(it.value) % 3] == m }.keys.toList() }
        fun house(l: Double) = (signIndex(l) - signIndex(asc) + 12) % 12 + 1
        val above = bodies.filter { house(it.value) in 7..12 }.keys.toList(); val below = bodies.keys.toList() - above.toSet()
        val east = bodies.filter { house(it.value) in listOf(10, 11, 12, 1, 2, 3) }.keys.toList(); val west = bodies.keys.toList() - east.toSet()
        val stell = bodies.entries.groupBy({ SIGNS[signIndex(it.value)] }, { it.key }).filter { it.value.size >= 3 }
        return Overview(el, md, above, below, east, west, stell, patterns(bodies, orb))
    }

    private fun asp(a: Double, b: Double, ang: Double, orb: Double) = abs(sep(a, b) - ang) <= orb

    /** Grand trine, T-square, grand cross, yod (quincunx orb 3°) and kite, each listed once. */
    fun patterns(b: Map<String, Double>, orb: Double = 7.0): List<Pattern> {
        val k = b.keys.toList(); val out = mutableListOf<Pattern>(); val seen = HashSet<String>()
        fun add(p: Pattern) { val key = p.name + p.bodies.sorted(); if (seen.add(key)) out += p }
        for (i in k.indices) for (j in i + 1 until k.size) for (l in j + 1 until k.size) {
            val x = b.getValue(k[i]); val y = b.getValue(k[j]); val z = b.getValue(k[l]); val t = listOf(k[i], k[j], k[l])
            if (asp(x, y, 120.0, orb) && asp(y, z, 120.0, orb) && asp(x, z, 120.0, orb))
                add(Pattern("Grand trine", t, "three bodies about 120° apart (orb ${orb.toInt()}°), in the ${ELEMENTS[signIndex(x) % 4]} signs if each is in sign"))
            for ((apex, p, q) in listOf(Triple(i, j, l), Triple(j, i, l), Triple(l, i, j))) {
                val A = b.getValue(k[apex]); val P = b.getValue(k[p]); val Q = b.getValue(k[q])
                if (asp(P, Q, 180.0, orb) && asp(A, P, 90.0, orb) && asp(A, Q, 90.0, orb)) add(Pattern("T-square", listOf(k[p], k[q], k[apex]), "${k[p]} opposite ${k[q]}, both square ${k[apex]} (the apex)"))
                if (asp(P, Q, 60.0, 3.0) && asp(A, P, 150.0, 3.0) && asp(A, Q, 150.0, 3.0)) add(Pattern("Yod", listOf(k[p], k[q], k[apex]), "${k[p]} sextile ${k[q]}, both quincunx ${k[apex]} (the apex; orb 3°)"))
            }
        }
        val gt = out.filter { it.name == "Grand trine" }
        for (g in gt) for (o in k) if (o !in g.bodies) for (m in g.bodies)
            if (asp(b.getValue(o), b.getValue(m), 180.0, orb) && g.bodies.filter { it != m }.all { asp(b.getValue(o), b.getValue(it), 60.0, orb) })
                add(Pattern("Kite", g.bodies + o, "grand trine with $o opposite $m and sextile the other two"))
        val ts = out.filter { it.name == "T-square" }
        for (a in ts.indices) for (c in a + 1 until ts.size) { val u = (ts[a].bodies + ts[c].bodies).toSet()
            if (u.size == 4 && u.all { p -> u.count { q -> q != p && asp(b.getValue(p), b.getValue(q), 90.0, orb) } == 2 && u.count { q -> q != p && asp(b.getValue(p), b.getValue(q), 180.0, orb) } == 1 })
                add(Pattern("Grand cross", u.toList(), "two oppositions squaring each other")) }
        return out
    }
}
