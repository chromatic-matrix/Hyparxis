package net.magnum.core

/** Stones thrown on a round cloth and read by where they fall (Amber K, Stone Witchery & Divination, pdf 42-70). Positions are fractions of the cloth's radius; [at] is the angle clockwise from the top, in degrees. */
object StoneCast {
    data class Fall(val stone: String, val r: Double, val at: Double) { val x get() = r * Math.sin(Math.toRadians(at)); val y get() = -r * Math.cos(Math.toRadians(at)); fun far(o: Fall) = Math.hypot(x - o.x, y - o.y) }
    /** A throw: any direction alike, most stones within the cloth and about one in twelve off it. */
    fun cast(stones: List<String>, rnd: java.util.Random = java.security.SecureRandom()): List<Fall> = stones.map { Fall(it, Math.abs(rnd.nextGaussian()) * .5 + .05, rnd.nextDouble() * 360) }
    fun off(f: Fall) = f.r > 1.0
    /** The house a stone lies in: the first just below the left horizon, and on against the clock (pdf 64-70). Two houses when it lies within [edge] degrees of the line between them. */
    fun houses(f: Fall, edge: Double = 3.0): List<Int> { val a = ((270 - f.at) % 360 + 360) % 360; val h = (a / 30).toInt() % 12 + 1; val into = a % 30; return if (into < edge) listOf(if (h == 1) 12 else h - 1, h) else if (into > 30 - edge) listOf(h, if (h == 12) 1 else h + 1) else listOf(h) }
    fun where(f: Fall): String = if (off(f)) "off the cloth: of little weight for now" else if (f.r < .15) "at the centre: it touches everything" else if (f.r < .5) "near the centre: strong" else if (f.r < .85) "halfway out: moderate" else "near the rim: slight"
    /** Pairs about a third of the circle apart help each other, about a quarter apart strain (pdf 64-70: consider trines and squares). */
    fun pairs(l: List<Fall>, orb: Double = 8.0): List<Triple<String, String, String>> { val on = l.filter { !off(it) && it.r >= .15 }; val out = ArrayList<Triple<String, String, String>>(); for (i in on.indices) for (j in i + 1 until on.size) { val d = Math.abs(on[i].at - on[j].at).let { if (it > 180) 360 - it else it }; if (Math.abs(d - 120) <= orb) out += Triple(on[i].stone, on[j].stone, "trine") else if (Math.abs(d - 90) <= orb) out += Triple(on[i].stone, on[j].stone, "square") }; return out }
    /** Yes or no by which lies nearer to the stone that stands for you (pdf 43-44). */
    fun yesNo(me: Fall, yes: Fall, no: Fall): String { val a = me.far(yes); val b = me.far(no); return if (Math.abs(a - b) < .12) (if (minOf(a, b) > .8) "Undecided, and likely to stay so for a long time." else "Undecided, but it will settle soon. Cast again then.") else if (a < b) (if (a < .35) "Yes, and strongly." else "Yes.") else (if (b < .35) "No, and strongly." else "No.") }
    val FEASTS = listOf("Yule" to (12 to 21), "Imbolc" to (2 to 2), "Ostara" to (3 to 20), "Beltane" to (4 to 30), "Litha" to (6 to 21), "Lughnassad" to (8 to 1), "Mabon" to (9 to 22), "Samhain" to (10 to 31))
    /** The date a stone points to on the wheel of the year, Yule at the top and the feasts going round with the clock, as the book's own figure and example go (pdf 55-58; its text says the other way once). */
    fun date(f: Fall, today: java.time.LocalDate): java.time.LocalDate { val i = (f.at / 45).toInt() % 8; val into = (f.at % 45) / 45; fun of(k: Int, y: Int) = FEASTS[k % 8].second.let { (m, d) -> java.time.LocalDate.of(y, m, d) }
        var y = today.year; repeat(3) { t -> val s = of(i, if (i == 0) y - 1 else y); val e = of(i + 1, y); val d = s.plusDays(Math.round(into * java.time.temporal.ChronoUnit.DAYS.between(s, e))); if (!d.isBefore(today)) return d; y++; if (t == 2) return d }; return today }
    fun chance(f: Fall): String = if (off(f)) "It fell off the wheel: no time can be read." else if (f.r < .2) "At the hub: not within a year, or not to be known." else if (f.r < .6) "Halfway in: possible, not sure." else "Near the rim: likely."
}
