package net.magnum.core

import kotlin.math.*

/**
 * Sigils on the rose of 22 petals. Two arrangements are kept, each named by where it comes from.
 *
 * PRINTED (the rule since 24 Dec 2026): the rose as it is printed and used in two of the owner's books. Echols and Davis, Ritual, p. 172 (record THE-0017,
 * read from the page image) prints it letter by letter; the 360 sigils of The 360 Angels of Power (THE-0021) are traced on the same rose, as an audit of all
 * 360 pages showed (tools/audit/audit_the0021_sigils.py). Outer ring, counter-clockwise from the top: Heh Vav Zayin Cheth Teth Yod Lamed Nun Samekh Ayin Tzaddi
 * Qoph. Middle ring, counter-clockwise from just left of the top: Peh Resh Beth Daleth Gimel Tav Kaph (so Peh and Kaph stand either side of the upright).
 * Inner ring: Aleph at the top, Mem lower left, Shin lower right. Ring sizes 0.676 and 0.382 of the outer ring, measured on the printed sigils.
 *
 * FIRST (the app's drawing before that date): from Zalewski's description of Mathers' lamen (Talismans & Evocations of the Golden Dawn pp. 153-156, 193-194;
 * record SOL-0060), which names the orders, Heh uppermost and Lamed lowermost, the doubles as Peh, Resh, Beth, Daleth, Gimel, Kaph, Tav, and does not say on
 * which side they descend; the app had drawn them descending on the right. It is the mirror image of PRINTED in the outer ring, and in the middle ring it is
 * the mirror with Kaph and Tav changed about.
 *
 * The sigil: a small circle on the first letter, straight lines letter to letter, a short bar at the end; a doubled letter is a wave; where the line runs
 * across a petal of another letter of the name, a noose.
 */
object RoseCross {
    enum class Layout(val label: String, val source: String, val r2: Double, val r3: Double) {
        PRINTED("As your books print it", "Echols, Ritual, p. 172; The 360 Angels of Power, all 360 sigils", 0.676, 0.382),
        FIRST("The first drawing", "Zalewski, Talismans & Evocations of the Golden Dawn, pp. 153-156 (side not stated; drawn descending on the right)", 0.66, 0.33) }
    val OUTER = listOf("Heh", "Vav", "Zayin", "Cheth", "Teth", "Yod", "Lamed", "Nun", "Samekh", "Ayin", "Tzaddi", "Qoph")
    val MIDDLE = listOf("Peh", "Resh", "Beth", "Daleth", "Gimel", "Kaph", "Tav")
    /** The middle ring of the printed rose, counter-clockwise from just left of the top. */
    val MIDDLE_PRINTED = listOf("Peh", "Resh", "Beth", "Daleth", "Gimel", "Tav", "Kaph")
    val INNER = listOf("Aleph", "Shin", "Mem")
    data class Spot(val letter: String, val ring: Int, val x: Double, val y: Double)
    private fun first(): Map<String, Spot> = buildMap {
        OUTER.forEachIndexed { i, l -> val a = Math.toRadians(-90.0 + i * 30.0); put(l, Spot(l, 0, cos(a), sin(a))) }
        MIDDLE.forEachIndexed { i, l -> val a = Math.toRadians(90.0 + (i - 3) * 360.0 / 7); put(l, Spot(l, 1, 0.66 * cos(a), 0.66 * sin(a))) }
        INNER.forEachIndexed { i, l -> val a = Math.toRadians(-90.0 + i * 120.0); put(l, Spot(l, 2, 0.33 * cos(a), 0.33 * sin(a))) }
    }
    /** [deg] counter-clockwise from the top; y runs downward. */
    private fun ccw(l: String, ring: Int, deg: Double, r: Double): Spot { val a = Math.toRadians(deg); return Spot(l, ring, -sin(a) * r, -cos(a) * r) }
    private fun printed(): Map<String, Spot> = buildMap {
        OUTER.forEachIndexed { i, l -> put(l, ccw(l, 0, i * 30.0, 1.0)) }
        MIDDLE_PRINTED.forEachIndexed { i, l -> put(l, ccw(l, 1, 180.0 / 7 + i * 360.0 / 7, Layout.PRINTED.r2)) }
        put("Aleph", ccw("Aleph", 2, 0.0, Layout.PRINTED.r3)); put("Mem", ccw("Mem", 2, 120.0, Layout.PRINTED.r3)); put("Shin", ccw("Shin", 2, 240.0, Layout.PRINTED.r3))
    }
    private val ALL = mapOf(Layout.PRINTED to printed(), Layout.FIRST to first())
    fun spots(layout: Layout): Map<String, Spot> = ALL.getValue(layout)
    /** The arrangement in use. PRINTED unless he chooses the first drawing (kept on the phone: [load], [choose]). */
    @Volatile var layout: Layout = Layout.PRINTED; private set
    /** Unit-circle positions of the arrangement in use, y downward, Heh at the top. */
    val SPOTS: Map<String, Spot> get() = spots(layout)
    fun load(ctx: android.content.Context) { layout = runCatching { Layout.valueOf(ctx.getSharedPreferences("magnum_settings", android.content.Context.MODE_PRIVATE).getString("rose_layout", null) ?: "PRINTED") }.getOrDefault(Layout.PRINTED) }
    fun choose(ctx: android.content.Context, l: Layout) { ctx.getSharedPreferences("magnum_settings", android.content.Context.MODE_PRIVATE).edit().putString("rose_layout", l.name).apply(); layout = l }

    /**
     * Echols' rose in English letters (Ritual, pp. 169-172): each petal with the letters printed on it. A, S, K, T, V and O are printed on two petals each;
     * the book's one worked word ("magick", p. 171: M, A, G, the Y/I petal, the CH petal for C, the middle-ring K) settles C and K and nothing else.
     */
    val LATIN: List<Pair<String, List<String>>> = listOf("Aleph" to listOf("A", "E"), "Shin" to listOf("SH", "S"), "Mem" to listOf("M"), "Peh" to listOf("PH", "P", "F"), "Kaph" to listOf("KH", "K"),
        "Tav" to listOf("TH", "T"), "Gimel" to listOf("GH", "G"), "Daleth" to listOf("DH", "D"), "Beth" to listOf("B", "V"), "Resh" to listOf("RH", "R"), "Heh" to listOf("H"), "Qoph" to listOf("K", "Q"),
        "Tzaddi" to listOf("TZ"), "Ayin" to listOf("A", "O"), "Samekh" to listOf("S"), "Nun" to listOf("N"), "Lamed" to listOf("L"), "Yod" to listOf("Y", "J", "I"), "Teth" to listOf("T"), "Cheth" to listOf("CH"),
        "Zayin" to listOf("Z"), "Vav" to listOf("V", "O", "U"))
    class Latin(val path: List<String>, /** how each letter of the word was placed, in order */ val placed: List<String>, /** letters with a second petal, and that petal */ val twoPetals: List<String>, val left: List<String>)
    /**
     * A word in English letters to its petals. Pairs (SH, CH, TH, TZ, PH, KH, GH, DH, RH) are read first. A letter printed on two petals goes to the first of them
     * in the book's order of rings (inner, middle, outer) unless [pick] names the other. C takes the CH petal and K the middle-ring K, as in the book's word.
     * W and X are not on the rose: by the book's rule ("use its sound, else omit") W is read as U and X as K, S, and each is reported.
     */
    fun latin(word: String, pick: Map<String, String> = emptyMap()): Latin { val w = word.uppercase().filter { it in 'A'..'Z' }; val path = ArrayList<String>(); val placed = ArrayList<String>(); val two = ArrayList<String>(); val left = ArrayList<String>()
        fun petals(t: String) = LATIN.filter { t in it.second }.map { it.first }
        fun put(t: String, said: String = t) { val ps = petals(t); if (ps.isEmpty()) { left += said; return }
            val p = pick[t]?.takeIf { it in ps } ?: ps.first(); path += p; placed += "$said: $p"; if (ps.size > 1) two += "$t: ${ps.joinToString(" or ")}" }
        var i = 0
        while (i < w.length) { val pair = if (i + 1 < w.length) w.substring(i, i + 2) else ""
            when { pair in setOf("SH", "CH", "TH", "TZ", "PH", "KH", "GH", "DH", "RH") -> { put(pair); i += 2; continue }
                w[i] == 'C' -> { path += "Cheth"; placed += "C: Cheth (the book's own word puts C on the CH petal)" }
                w[i] == 'W' -> { path += "Vav"; placed += "W: Vav (not on the rose; read by its sound as U)" }
                w[i] == 'X' -> { path += "Kaph"; path += "Shin"; placed += "X: Kaph, Shin (not on the rose; read by its sound as K, S)" }
                else -> put(w[i].toString()) }
            i++ }
        return Latin(path, placed, two.distinct(), left) }

    data class Mark(val kind: String, val at: Int, val letter: String)
    data class Sigil(val path: List<Spot>, val marks: List<Mark>)

    /** [onlyOnce]: letters already used are not visited again, the practice of The 360 Angels of Power (its figures for names such as Yod Daleth Yod Aleph Lamed pass each petal once). */
    fun sigil(name0: List<String>, layout: Layout = this.layout, onlyOnce: Boolean = false): Sigil { val SPOTS = spots(layout)
        val name = if (onlyOnce) name0.distinct() else name0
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
