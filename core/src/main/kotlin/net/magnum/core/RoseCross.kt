package net.magnum.core

import kotlin.math.*

/**
 * Sigils on the Golden Dawn rose of 22 petals (Mathers' Rose Cross lamen as Zalewski describes it, Talismans & Evocations of the Golden Dawn
 * pp. 153-156 and 193-194; record SOL-0060, paraphrased). Outer ring: the 12 single letters in zodiac order, Heh (Aries) uppermost and
 * Lamed (Libra) lowermost. Middle ring: the 7 doubles in order of exaltation, Peh, Resh, Beth, Daleth (over Libra), Gimel, Kaph, Tav.
 * Inner ring: the 3 mothers, Aleph under the air arm (top), Shin and Mem below. The book does not say on which side the signs descend,
 * nor which of Shin and Mem lies left: this draws the signs descending on the right (clockwise) and Shin on the right; the mirror is equally
 * possible. The sigil: a small circle on the first letter, straight lines letter to letter, a short bar at the end; a doubled letter is a
 * wave; where the line runs across a petal of another letter of the name, a noose.
 */
object RoseCross {
    val OUTER = listOf("Heh", "Vav", "Zayin", "Cheth", "Teth", "Yod", "Lamed", "Nun", "Samekh", "Ayin", "Tzaddi", "Qoph")
    val MIDDLE = listOf("Peh", "Resh", "Beth", "Daleth", "Gimel", "Kaph", "Tav")
    val INNER = listOf("Aleph", "Shin", "Mem")
    data class Spot(val letter: String, val ring: Int, val x: Double, val y: Double)
    /** Unit-circle positions, y downward, top = Heh. Radii: outer 1.0, middle 0.66, inner 0.33. */
    val SPOTS: Map<String, Spot> = buildMap {
        OUTER.forEachIndexed { i, l -> val a = Math.toRadians(-90.0 + i * 30.0); put(l, Spot(l, 0, cos(a), sin(a))) }
        MIDDLE.forEachIndexed { i, l -> val a = Math.toRadians(90.0 + (i - 3) * 360.0 / 7); put(l, Spot(l, 1, 0.66 * cos(a), 0.66 * sin(a))) }
        INNER.forEachIndexed { i, l -> val a = Math.toRadians(-90.0 + i * 120.0); put(l, Spot(l, 2, 0.33 * cos(a), 0.33 * sin(a))) }
    }
    data class Mark(val kind: String, val at: Int, val letter: String)
    data class Sigil(val path: List<Spot>, val marks: List<Mark>)

    fun sigil(name: List<String>): Sigil {
        val pts = name.map { SPOTS.getValue(it) }; val marks = mutableListOf<Mark>()
        if (pts.isNotEmpty()) marks += Mark("start circle", 0, pts[0].letter)
        for (i in 1 until pts.size) if (pts[i].letter == pts[i - 1].letter) marks += Mark("wave (doubled letter)", i, pts[i].letter)
        for (i in 1 until pts.size) { val a = pts[i - 1]; val b = pts[i]; if (a.letter == b.letter) continue
            for (l in name.toSet() - setOf(a.letter, b.letter)) { val p = SPOTS.getValue(l)
                val dx = b.x - a.x; val dy = b.y - a.y; val len2 = dx * dx + dy * dy; val t = ((p.x - a.x) * dx + (p.y - a.y) * dy) / len2
                if (t in 0.05..0.95) { val d = hypot(a.x + t * dx - p.x, a.y + t * dy - p.y); if (d < 0.09) marks += Mark("noose", i, l) } } }
        if (pts.size > 1) marks += Mark("end bar", pts.size - 1, pts.last().letter)
        return Sigil(pts, marks)
    }
}
