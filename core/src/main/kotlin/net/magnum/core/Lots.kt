package net.magnum.core

/**
 * Lots as Chris Brennan sets them out (Hellenistic Astrology, 2017, ch. 16; the owner's copy pdf pp. 552-560).
 * Every lot is "measure from A to B, then the same distance from the Ascendant": lot = Asc + (B - A), reversed by night where the
 * source says so. The seven Hermetic lots follow Paulus Alexandrinus (pdf 552-553); Valens's older Eros and Necessity (pdf 554-555),
 * the Lot of Exaltation and the Lot of Foundation (Basis) (pdf 560) are given beside them.
 */
object Lots {
    data class Lot(val name: String, val planet: String, val lon: Double, val formula: String, val signifies: String, val source: String)

    private fun n(x: Double) = ((x % 360) + 360) % 360
    /** Asc + (to - from): "from [from] to [to], then the same from the Ascendant". */
    fun project(asc: Double, from: Double, to: Double) = n(asc + to - from)

    /** The seven Hermetic lots (Paulus) and the Valens variants, from the natal positions. Needs Sun, Moon, Mercury, Venus, Mars, Jupiter, Saturn. */
    fun all(asc: Double, pos: Map<String, Double>, day: Boolean): List<Lot> {
        val sun = pos.getValue("Sun"); val moon = pos.getValue("Moon")
        val f = Hellenistic.fortune(asc, sun, moon, day); val s = Hellenistic.spirit(asc, sun, moon, day)
        fun dn(a: Double, b: Double) = if (day) project(asc, a, b) else project(asc, b, a)
        val P = "Paulus, Introduction 23 (Brennan pdf 552-553)"
        return listOf(
            Lot("Fortune", "Moon", f, "day: Sun to Moon; night: Moon to Sun", "body, livelihood, chance, what happens to one", "Brennan pdf 539, 552"),
            Lot("Spirit", "Sun", s, "day: Moon to Sun; night: Sun to Moon", "mind, action, career, what one chooses to do", "Brennan pdf 552"),
            Lot("Eros", "Venus", dn(s, pos.getValue("Venus")), "day: Spirit to Venus; night: Venus to Spirit", "appetites, desire, love, friendship, favour", P),
            Lot("Necessity", "Mercury", dn(pos.getValue("Mercury"), f), "day: Mercury to Fortune; night: Fortune to Mercury", "constraints, subordination, battles, enmities", P),
            Lot("Courage", "Mars", dn(pos.getValue("Mars"), f), "day: Mars to Fortune; night: Fortune to Mars", "boldness, strength, treachery, evil-doing", P),
            Lot("Victory", "Jupiter", dn(s, pos.getValue("Jupiter")), "day: Spirit to Jupiter; night: Jupiter to Spirit", "faith, good hope, contests, generosity, success", P),
            Lot("Nemesis", "Saturn", dn(pos.getValue("Saturn"), f), "day: Saturn to Fortune; night: Fortune to Saturn", "the underworld, hidden things, weakness, exile, sorrow, the manner of death", P),
            Lot("Eros (Valens)", "Venus", dn(f, s), "day: Fortune to Spirit; night: Spirit to Fortune", "desire (the older reckoning)", "Valens, Anthology 4.25 (Brennan pdf 554)"),
            Lot("Necessity (Valens)", "Mercury", dn(s, f), "day: Spirit to Fortune; night: Fortune to Spirit", "enemies (the older reckoning)", "Valens, Anthology 4.25 (Brennan pdf 555)"),
            Lot("Exaltation", if (day) "Sun" else "Moon", if (day) project(asc, sun, 0.0) else project(asc, moon, 30.0),
                "day: Sun to Aries; night: Moon to Taurus (to the start of the sign: Brennan says only \"to Aries\")", "eminence, with the lot's ruler", "Valens, Anthology 2.19 (Brennan pdf 560)"),
            Lot("Foundation (Basis)", "", n(asc + basisArc(f, s)), "the shortest distance between Fortune and Spirit, projected from the Ascendant", "the foundation of the nativity; always Eros or Necessity in Valens's reckoning, below the horizon", "Valens, Anthology 2.23 (Brennan pdf 560)"))
    }
    /** The shorter arc between two points, 0..180. */
    fun basisArc(a: Double, b: Double): Double { val d = n(b - a); return if (d > 180) 360 - d else d }
}
