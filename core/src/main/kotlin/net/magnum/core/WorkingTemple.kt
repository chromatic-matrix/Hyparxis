package net.magnum.core

import kotlin.math.hypot

/**
 * Rites performed by hand in the app: each rite is a list of acts (light, trace, vibrate, turn, touch, see). Free of Android so the order of every
 * stroke and turn can be tested. Pentagram strokes come from [Pentagram] (Regardie pp. 493-495).
 */
object WorkingTemple {
    enum class Dir(val label: String, val element: String) { EAST("East", "Air"), SOUTH("South", "Fire"), WEST("West", "Water"), NORTH("North", "Earth");
        fun right() = entries[(ordinal + 1) % 4]; fun left() = entries[(ordinal + 3) % 4] }
    /** A finished star left burning on its wall. */
    data class TraceMark(val path: List<String>, val colour: Long)
    sealed interface Act { val say: String }
    /** Touch one thing on the altar: candle, censer, bell, cup. */
    data class Use(val thing: String, override val say: String) : Act
    /** Draw this star with the finger, from corner to corner, on the side you face. */
    data class Trace(val path: List<String>, val colour: Long, override val say: String) : Act
    /** Hold the finger down for one long breath and vibrate the word. */
    data class Vibrate(val word: String, override val say: String) : Act
    /** Turn until you face this side. */
    data class Turn(val to: Dir, override val say: String) : Act
    /** Touch these places of the body in order; each has its word. */
    data class Body(val places: List<Triple<String, Float, Float>>, val words: List<String>, override val say: String) : Act
    /** Stand and look: a vision by its file name. */
    data class See(val vision: String, val words: String, override val say: String) : Act
    data class Rite(val key: String, val name: String, val about: String, val source: String, val acts: List<Act>)

    private const val BLUE = 0xFF6FB6FF
    private val CROSS = Body(listOf(Triple("forehead", .5f, .16f), Triple("breast", .5f, .42f), Triple("right shoulder", .66f, .31f), Triple("left shoulder", .34f, .31f), Triple("hands clasped at the breast", .5f, .42f)),
        listOf("Ateh", "Malkuth", "ve-Geburah", "ve-Gedulah", "le-Olam, Amen"), "The Qabalistic Cross. Touch the lights in order and say each word. The figure is you, as in a mirror: your right shoulder is on the right.")
    private fun light() = listOf(Use("candle", "Light the candles."), Use("censer", "Lay incense on the coals."), Use("bell", "Ring the bell once."))
    private fun out() = listOf(Use("bell", "Ring the bell once."), Use("candle", "Put out the candles. The rite is done."))
    private val NAMES = listOf(Dir.EAST to "Yod-Heh-Vav-Heh", Dir.SOUTH to "Adonai", Dir.WEST to "Eheieh", Dir.NORTH to "Agla")
    private val ANGELS = listOf(Triple(Dir.EAST, "Before me, Raphael", "vis__lbrp-08-raphael"), Triple(Dir.WEST, "Behind me, Gabriel", "vis__lbrp-09-gabriel"), Triple(Dir.SOUTH, "At my right hand, Michael", "vis__lbrp-10-michael"), Triple(Dir.NORTH, "At my left hand, Auriel", "vis__lbrp-11-auriel"))
    fun lesser(invoking: Boolean): Rite { val path = Pentagram.path("Earth", invoking); val a = mutableListOf<Act>(); a += light(); a += CROSS
        NAMES.forEachIndexed { i, (d, n) -> a += Turn(d, if (i == 0) "Face the East." else "Carry the white line round to the ${d.label}. Turn right."); a += Trace(path, BLUE, "Trace the star in blue flame. Begin at the bright corner."); a += Vibrate(n, "Thrust the point into the centre of the star. Hold, and vibrate the Name for one whole breath.") }
        a += Turn(Dir.EAST, "Finish the line in the East. The circle is closed.")
        ANGELS.forEach { (_, w, v) -> a += See(v, w, "Arms out in the form of a cross. See him, and say the words.") }
        a += See("vis__lbrp-12-column", "For about me flames the pentagram, and in the column stands the six-rayed star.", "See the whole."); a += CROSS; a += out()
        return Rite(if (invoking) "lirp" else "lbrp", if (invoking) "Lesser invoking pentagram" else "Lesser banishing pentagram", if (invoking) "To open and call in, usually in the morning" else "To clear and close, before and after any work", "Golden Dawn; text as in Crowley, Liber O (1909); strokes after Regardie p. 495", a) }
    /** The five centres of the Middle Pillar and their Names (Regardie). */
    val PILLAR = listOf(Triple("Crown", "Eheieh", "vis__pillar-1-crown"), Triple("Throat", "Yod-Heh-Vav-Heh Elohim", "vis__pillar-2-throat"), Triple("Heart", "Yod-Heh-Vav-Heh Eloah ve-Daath", "vis__pillar-3-heart"), Triple("Loins", "Shaddai El Chai", "vis__pillar-4-loins"), Triple("Feet", "Adonai ha-Aretz", "vis__pillar-5-feet"))
    val pillar = Rite("pillar", "The Middle Pillar", "Five spheres of light in the body, then the light set moving", "Regardie, The Middle Pillar", buildList { addAll(light()); add(CROSS)
        PILLAR.forEach { (p, n, v) -> add(See(v, p, "Build the sphere at the ${p.lowercase()}.")); repeat(3) { add(Vibrate(n, "$p, ${it + 1} of 3. Hold for one whole breath.")) } }
        add(See("vis__pillar-6-side-to-side", "Down the left side breathing out, up the right side breathing in", "Move the light.")); add(See("vis__pillar-7-front-to-back", "Down the front breathing out, up the back breathing in", "Move the light.")); add(See("vis__pillar-8-fountain", "Up through the centre, and down round you like a fountain", "Move the light.")); addAll(out()) })
    /** Four elements called at their quarters, each with its own invoking star, and sent home again. Banishing repeats the round. */
    fun quarters(): Rite {
        fun col(e: String): Long = mapOf("Air" to 0xFFFFE066, "Fire" to 0xFFFF5A36, "Water" to 0xFF4E8DFF, "Earth" to 0xFF62B36B).getValue(e)
        val gods = mapOf(Dir.EAST to "Yod-Heh-Vav-Heh", Dir.SOUTH to "Elohim", Dir.WEST to "El", Dir.NORTH to "Adonai")
        return Rite("quarters", "The four elements", "Invoke Air, Fire, Water and Earth, keep the temple open as long as you wish, then banish them in the same order", "Element stars after Regardie pp. 493-495; the short form without the Spirit stars and tablets is the app's", buildList { addAll(light())
            for (inv in listOf(true, false)) { Dir.entries.forEach { d -> add(Turn(d, "Face the ${d.label}, the quarter of ${d.element}.")); add(Trace(Pentagram.path(d.element, inv), col(d.element), "${if (inv) "Invoke" else "Banish"} ${d.element}. Begin at the bright corner.")); add(Vibrate(gods.getValue(d), if (inv) "Hold, and vibrate the Name. Feel the quarter open." else "Hold, and vibrate the Name. Thank the powers and let them go in peace.")) }
                add(Turn(Dir.EAST, if (inv) "Return to the East. The temple is open." else "Return to the East. The temple is closed.")); if (inv) add(See("vis__rite-watchtower", "The four quarters stand open", "Stay as long as you like. Do your own work here, then go on.")) }
            addAll(out()) }) }
    /** Laying one's own sigil on the altar and charging it. */
    fun charge(): Rite = Rite("charge", "Charge a sigil", "Your statement sigil lies on the altar and is filled with light", "Modern practice; the order of steps is the app's own", buildList { addAll(light()); add(CROSS); add(Use("sigil", "Uncover the sigil on the altar. Read your statement once, aloud."))
        repeat(3) { add(Vibrate("IAO", "${it + 1} of 3. Hold, and pour light through your hands into the figure.")) }; add(See("vis__rite-talisman", "It shines by itself", "Look until you no longer think of the words.")); add(Use("sigil", "Cover it with black silk and let it go from your mind.")); addAll(out()) })
    val RITES: List<Rite> by lazy { listOf(lesser(false), lesser(true), pillar, quarters(), charge()) }

    /** Follows a finger along a star: [done] corners reached in order. */
    class Tracer(val path: List<String>, private val reach: Float = .17f) { var done = 0; private set
        fun at(i: Int): Pair<Float, Float> { val (x, y) = Pentagram.XY.getValue(path[i]); return (.5 + .42 * x).toFloat() to (.52 + .42 * y).toFloat() }
        val finished get() = done >= path.size
        /** A finger at ([x], [y]) in the unit square. Returns true when it has just reached the next corner. */
        fun feed(x: Float, y: Float): Boolean { if (finished) return false; val (a, b) = at(done); if (hypot(x - a, y - b) > reach) return false; done++; return true }
        fun lift() { if (done == 1) done = 0 } }
}
