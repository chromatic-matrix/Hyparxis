package net.magnum.core

import kotlin.math.*

/**
 * A true monogram: the kept letters fused into one figure that shares its lines, so every letter can still be traced in it and as little new line as possible is added.
 * The rule is the books': join the shapes of the remaining letters (Spare's way, SOL-0043 p. 298); a letter may be mirrored to keep the figure simple, and simplify as far as every letter allows (Buckland, THA-0025 p. 41).
 * How the best join is found (trying each letter at every place of a small lattice and keeping the one that adds least) is the app's own.
 */
object Monogram {
    data class Laid(val letter: Char, val strokes: List<List<Pair<Double, Double>>>, val mirrored: Boolean)
    data class Figure(val letters: List<Laid>, val drawn: Double, val whole: Double) { /** How much of the letters' line is shared, 0 to 1. */ val shared get() = if (whole <= 0) 0.0 else 1 - drawn / whole }
    private fun arc(cx: Double, cy: Double, rx: Double, ry: Double, a: Int, b: Int) = (0..24).map { val t = Math.toRadians(a + (b - a) * it / 24.0); (cx + rx * cos(t)) to (cy + ry * sin(t)) }
    private fun l(s: String) = s.split(' ').map { it.substringBefore(',').toDouble() to it.substringAfter(',').toDouble() }
    /** Plain capitals on a lattice two wide and four high. */
    private val FORM: Map<Char, List<List<Pair<Double, Double>>>> = mapOf(
        'A' to listOf(l("0,4 1,0 2,4"), l("0.5,2 1.5,2")), 'B' to listOf(l("0,0 0,4"), arc(0.0, 1.0, 2.0, 1.0, -90, 90), arc(0.0, 3.0, 2.0, 1.0, -90, 90)), 'C' to listOf(arc(2.0, 2.0, 2.0, 2.0, 270, 90)), 'D' to listOf(l("0,0 0,4"), arc(0.0, 2.0, 2.0, 2.0, -90, 90)),
        'E' to listOf(l("2,0 0,0 0,4 2,4"), l("0,2 1,2")), 'F' to listOf(l("2,0 0,0 0,4"), l("0,2 1,2")), 'G' to listOf(arc(2.0, 2.0, 2.0, 2.0, 270, 90), l("1,2 2,2 2,4")), 'H' to listOf(l("0,0 0,4"), l("2,0 2,4"), l("0,2 2,2")), 'I' to listOf(l("0,0 0,4")), 'J' to listOf(l("2,0 2,3"), arc(1.0, 3.0, 1.0, 1.0, 0, 180)),
        'K' to listOf(l("0,0 0,4"), l("2,0 0,2 2,4")), 'L' to listOf(l("0,0 0,4 2,4")), 'M' to listOf(l("0,4 0,0 1,2 2,0 2,4")), 'N' to listOf(l("0,4 0,0 2,4 2,0")), 'O' to listOf(arc(1.0, 2.0, 1.0, 2.0, 0, 180), arc(1.0, 2.0, 1.0, 2.0, 180, 360)), 'P' to listOf(l("0,0 0,4"), arc(0.0, 1.0, 2.0, 1.0, -90, 90)),
        'Q' to listOf(arc(1.0, 2.0, 1.0, 2.0, 0, 180), arc(1.0, 2.0, 1.0, 2.0, 180, 360), l("1,2 2,4")), 'R' to listOf(l("0,0 0,4"), arc(0.0, 1.0, 2.0, 1.0, -90, 90), l("0,2 2,4")), 'S' to listOf(l("2,0 0,0 0,2 2,2 2,4 0,4")), 'T' to listOf(l("0,0 2,0"), l("1,0 1,4")), 'U' to listOf(l("0,0 0,3"), arc(1.0, 3.0, 1.0, 1.0, 180, 0), l("2,3 2,0")),
        'V' to listOf(l("0,0 1,4 2,0")), 'W' to listOf(l("0,0 0,4 1,2 2,4 2,0")), 'X' to listOf(l("0,0 2,4"), l("2,0 0,4")), 'Y' to listOf(l("0,0 1,2 2,0"), l("1,2 1,4")), 'Z' to listOf(l("0,0 2,0 0,4 2,4")))
    private class P(val x: Double, val y: Double, val a: Double)   // a point on a line, and the way the line runs there
    private const val STEP = .1
    private fun dots(s: List<List<Pair<Double, Double>>>): List<P> = s.flatMap { q -> q.zipWithNext().flatMap { (a, b) -> val d = hypot(b.first - a.first, b.second - a.second); val n = max(1, (d / STEP).roundToInt()); val w = atan2(b.second - a.second, b.first - a.first); (0 until n).map { val t = (it + .5) / n; P(a.first + (b.first - a.first) * t, a.second + (b.second - a.second) * t, w) } } }
    private fun on(p: P, all: List<P>) = all.any { q -> abs(q.x - p.x) < .11 && abs(q.y - p.y) < .11 && abs(sin(q.a - p.a)) < .2 }
    /** Running close beside a line without lying on it: what makes a monogram a scribble. */
    private fun crowd(p: P, all: List<P>) = all.any { q -> val d = hypot(q.x - p.x, q.y - p.y); d > .11 && d < .34 && abs(sin(q.a - p.a)) < .35 }
    private fun place(f: List<List<Pair<Double, Double>>>, k: Double, dx: Double, dy: Double, m: Boolean) = f.map { s -> s.map { (x, y) -> ((if (m) 2 - x else x) * k + dx) to (y * k + dy) } }

    fun fuse(letters: String): Figure { val todo = letters.uppercase().filter { it in FORM }.toList().distinct().sortedByDescending { c -> dots(FORM.getValue(c)).size }.toMutableList(); val laid = ArrayList<Laid>(); val ink = ArrayList<P>(); var whole = 0.0
        while (todo.isNotEmpty()) { var best: Triple<Double, Laid, List<P>>? = null
            for (c in todo) { val f = FORM.getValue(c); for (k in listOf(1.0, .5)) for (m in listOf(false, true)) { val xs = if (k == 1.0) listOf(0.0, -1.0, 1.0) else listOf(0.0, 1.0, .5, -1.0, 2.0); val ys = if (k == 1.0) listOf(0.0) else listOf(0.0, 1.0, 2.0)
                for (dx in xs) for (dy in ys) { if (laid.isEmpty() && (k != 1.0 || dx != 0.0 || m)) continue
                    val s = place(f, k, dx, dy, m); val p = dots(s); val fresh = p.filter { !on(it, ink) }; val lost = fresh.count { crowd(it, ink) }
                    val apart = laid.isNotEmpty() && p.none { a -> ink.any { q -> abs(q.x - a.x) < .13 && abs(q.y - a.y) < .13 } }   // every letter must join the figure
                    val cost = (if (apart) 60.0 else 0.0) + fresh.size + 1.6 * lost + (if (m) 2.0 else 0.0) + (if (k < 1) 5.0 else 0.0) + abs(dx + k - 1) * 2 + (if (dx < 0 || dx + 2 * k > 2) 6.0 else 0.0) - p.size * .15
                    if (best == null || cost < best!!.first) best = Triple(cost, Laid(c, s, m), fresh) } } }
            val b = best!!; laid += b.second; ink += b.third; whole += dots(b.second.strokes).size; todo.remove(b.second.letter) }
        return Figure(laid, ink.size.toDouble(), whole) }
    /** The letters' strokes in a unit square, upright and centred. */
    fun unit(f: Figure): List<List<Pair<Float, Float>>> { val all = f.letters.flatMap { it.strokes }.flatten(); if (all.isEmpty()) return emptyList(); val x0 = all.minOf { it.first }; val x1 = all.maxOf { it.first }; val y0 = all.minOf { it.second }; val y1 = all.maxOf { it.second }; val k = 1 / max(x1 - x0, y1 - y0)
        return f.letters.flatMap { it.strokes }.map { s -> s.map { (x, y) -> (.5 + (x - (x0 + x1) / 2) * k).toFloat() to (.5 + (y - (y0 + y1) / 2) * k).toFloat() } } }
    fun knows(c: Char) = c in FORM
}
