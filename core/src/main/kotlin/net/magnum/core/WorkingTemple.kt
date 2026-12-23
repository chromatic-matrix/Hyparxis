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
    /** One elemental weapon and the powers called on it (King and Skinner, Techniques of High Magic, pdf pp. 75-86; names exactly as printed). */
    data class Weapon(val element: String, val tool: String, val dir: Dir, val colour: Long, val name: String, val say: String, val quarter: String, val archangel: String, val angel: String, val ruler: String, val words: String, val king: String, val seniors: String, val pages: String)
    val WEAPONS = listOf(
        Weapon("Fire", "dagger", Dir.SOUTH, 0xFFFF5A36, "Elohim", "El-o-heem", "Darom", "Michael", "Aral", "Seraph", "Oip Teaa Pedoce", "Edel Pernaa", "Aaetpoi, Aapdoce, Adoeoet, Anodoin, Alndvod, Arinnap", "75-79"),
        Weapon("Air", "wand", Dir.EAST, 0xFFFFE066, "YHVH", "Ye-ho-wah", "Mizrach", "Raphael", "Chassan", "Ariel", "Oro Ibah Aozpi", "Bataivah", "Habioro, Ahaozpi, Aaozaif, Avtotar, Htmorda, Hipotga", "79-81"),
        Weapon("Water", "cup", Dir.WEST, 0xFF4E8DFF, "El", "El", "Mearab", "Gabriel", "Taliahad", "Tharsis", "Empeh Arsel Gaiol", "Ra Agiosel", "Lsrahpm, Slgaiol, Saiinor, Soniznt, Laoaxrp, Ligdisa", "81-84"),
        Weapon("Earth", "pentacle", Dir.NORTH, 0xFF62B36B, "Adonai", "Ah-doh-nai", "Tzaphon", "Auriel", "Phorlakh", "Kerub", "Emor Dial Hectega", "Iczhicial", "Laidrom, Alphctga, Aczinor, Ahmlicv, Lzinopo, Liiansa", "84-86"))
    private const val ADORATION = "Holy art Thou, Lord of the Universe. Holy art Thou, whom Nature hath not formed. Holy art Thou, the Vast and Mighty One, Lord of the Light and of the Darkness."
    private const val WATER = "So therefore first the Priest who governeth the works of Fire must sprinkle with the Lustral Water of the loud-resounding Sea."
    private const val FIRE = "And when, after all the Phantoms are vanished, thou shalt see that Holy formless Fire, that Fire which darts and flashes through the hidden depths of the Universe, hear thou the Voice of Fire."
    /** The full consecration of an elemental weapon, in the order of the book. */
    fun consecrate(w: Weapon): Rite { val thing = "weapon-${w.element}"; val own = Pentagram.path(w.element, true); val spirit = Pentagram.spirit(Pentagram.spiritIsActive(w.element), true); val hidden = if (Pentagram.spiritIsActive(w.element)) "Eheieh" else "Agla"
        val lesser = lesser(false).acts.drop(3).dropLast(2)
        fun round(first: String) = Dir.entries.mapIndexed { i, d -> Turn(d, if (i == 0) first else "Carry it on to the ${d.label}.") } + Turn(Dir.EAST, "Back to the East. The circle is complete.")
        fun stars() = Dir.entries.flatMap { d -> listOf(Turn(d, "Face the ${d.label}."), Trace(spirit, 0xFFF4F0FF, "Trace the star of Spirit and vibrate $hidden."), Trace(own, w.colour, "Over it trace the star of ${w.element}."), Vibrate(w.name, "Charge the star: ${w.say}.")) }
        return Rite("consecrate-${w.element.lowercase()}", "Consecrate the ${w.element} weapon", "All eighteen steps, for your ${w.tool}. This book gives Fire the dagger and Air the wand; the Golden Dawn gives Fire the wand and Air the dagger. Use whichever you work with.",
            "King and Skinner, Techniques of High Magic, pp. ${w.pages}. Names as printed; the long prayers are described, not copied", buildList { addAll(light()); addAll(lesser)
            add(Use("cup", "Take up the holy water.")); addAll(round("Sprinkle the East.")); add(See("vis__rite-lustral", WATER, "Say this as you sprinkle the four quarters."))
            add(Use("censer", "Take up the incense.")); addAll(round("Cense the East.")); add(See("vis__rite-fire-word", FIRE, "Say this as you pause at each quarter."))
            repeat(3) { i -> add(See("vis__rite-round", ADORATION, "Walk round with the sun, ${listOf("the first", "the second", "the third")[i]} time. In the East, say the Adoration.")) }
            addAll(stars()); add(Turn(w.dir, "Stand at the altar and face the ${w.dir.label}, the quarter of ${w.element}, called ${w.quarter}.")); add(Use(thing, "Lay your hand over the ${w.tool}.")); add(Trace(own, w.colour, "Trace the star of ${w.element} over the ${w.tool}."))
            add(Vibrate(w.name, "Pray by this name in your own words: that ${w.archangel} guide it, ${w.angel} watch over it and ${w.ruler} give it strength."))
            add(Trace(own, w.colour, "Trace the star of ${w.element} again, in the air.")); add(Vibrate(w.words, "The three Holy Names of the quarter.")); add(Vibrate(w.king, "Call the King of the quarter."))
            add(See("vis__rite-seniors", w.seniors, "With your hand draw Saturn's six-rayed star over the ${w.tool}, and call the Six Seniors by name.")); add(Use(thing, "Take up the ${w.tool}. Now it draws the stars itself.")); addAll(stars()); add(Turn(Dir.EAST, "Return to the East.")); add(CROSS)
            add(Use(thing, "Wrap the ${w.tool} in silk or linen of its colour, or white.")); add(Use("cup", "Purify the temple with water as at the beginning.")); addAll(round("Sprinkle the East.")); add(Use("censer", "Consecrate it with fire as at the beginning.")); addAll(round("Cense the East."))
            add(See("vis__rite-round", ADORATION, "Walk three times round against the sun, saying the Adoration in the West. The authors say you may leave this out here, because it tends to undo a charge."))
            add(Turn(Dir.WEST, "Stay in the West.")); add(See("vis__rite-licence", "In the name of Yeheshuah", "By this name set free every spirit this ceremony may have held, and let them go in peace.")); addAll(lesser); addAll(out()) }) }
    val RITES: List<Rite> by lazy { listOf(lesser(false), lesser(true), pillar, quarters(), charge()) + WEAPONS.map(::consecrate) }

    /** Follows a finger along a star: [done] corners reached in order. */
    class Tracer(val path: List<String>, private val reach: Float = .17f) { var done = 0; private set
        fun at(i: Int): Pair<Float, Float> { val (x, y) = Pentagram.XY.getValue(path[i]); return (.5 + .42 * x).toFloat() to (.52 + .42 * y).toFloat() }
        val finished get() = done >= path.size
        /** A finger at ([x], [y]) in the unit square. Returns true when it has just reached the next corner. */
        fun feed(x: Float, y: Float): Boolean { if (finished) return false; val (a, b) = at(done); if (hypot(x - a, y - b) > reach) return false; done++; return true }
        fun lift() { if (done == 1) done = 0 } }
}
