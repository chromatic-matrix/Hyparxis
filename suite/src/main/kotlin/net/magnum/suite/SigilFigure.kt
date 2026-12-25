package net.magnum.suite

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import net.magnum.core.Kamea
import net.magnum.core.RoseCross
import net.magnum.core.StatementSigil
import net.magnum.ui.PLANET_COLOR
import kotlin.math.*

/**
 * Draws a statement sigil by the methods the owner chose (quiz 4, C2), from the letters the bench kept. Every method is drawn from a
 * stated construction; none invents a traditional seal:
 *  - grid path: the app's 5 x 5 letter grid ([StatementSigil.GRID]; I and J share a cell);
 *  - kamea: letters to numbers (Regardie's western values or Cortubí's English table, as [Kamea] gives them), traced on the planet's
 *    square from the app's kamea table (Rankine), reduced by Aiq Beker;
 *  - letter wheel: the 26 letters A-Z evenly round a ring, A at the top, clockwise (a modern construction of the app);
 *  - vertical stave: the letters stacked along one upright staff (a modern construction of the app);
 *  - monogram: the letters fused so that they share their lines ([net.magnum.core.Monogram]; until 25 Dec 2026 they were only laid over one another, which made a scribble, as the owner saw);
 *  - square of nine: Buckland's numbers 1 to 9 on the 3 x 3 square, circles at both ends, a triangle where a number comes again (THA-0025 p. 186);
 *  - square of the bards: the 5 x 5 square of Coelbren staves (Greer, DIV-0007 pp. 120-122);
 *  - Rose Cross: only from a Hebrew spelling the owner gives himself, on the app's sourced layout ([RoseCross]).
 * The figure is built once as a list of primitives at 1000 units, then painted on a Canvas (screen, PNG) or written as SVG.
 */
object SigilFigure {
    enum class Method(val label: String) {
        GRID("Grid path (the app's way)"), KAMEA("Traced on a kamea"), WHEEL("Letter wheel (circular seal)"),
        STAVE("Vertical stave"), MONOGRAM("Monogram, letters fused"), NINE("Buckland's square of nine"), COELBREN("Square of the bards"), MARS("Letters on the square of Mars"), KEYS("Keyboard path"), TWIGS("Wheel of twig runes"), CHAMBERS("Nine chambers meshed"), ROSE("Rose Cross (your Hebrew spelling)")
    }
    enum class Line(val label: String, val w: Float, val double: Boolean = false) { HAIR("Hairline", 4f), FINE("Fine", 7f), MEDIUM("Medium", 11f), BOLD("Bold", 24f), DOUBLE("Double line", 22f, true) }
    enum class Terminal(val label: String) { CIRCLE_BAR("Circle at start, bar at end"), CIRCLES("Circle at both ends"), CROSSES("Small crosses"), NONE("None") }
    enum class Enclosure(val label: String) { NONE("None"), CIRCLE("Circle"), BAND("Double circle, statement in the band"), SQUARE("Square"), TRIANGLE("Triangle"), VESICA("Vesica") }
    enum class Colourway(val label: String, val bg: Int, val ink: Int) {
        GOLD("Gold on black", 0xFF09090B.toInt(), 0xFFD4AF37.toInt()), WHITE("White on black", 0xFF09090B.toInt(), 0xFFF4F1EA.toInt()),
        VERMILION("Vermilion on black", 0xFF09090B.toInt(), 0xFFE34234.toInt()), LAPIS("Lapis and gold", 0xFF1F3A68.toInt(), 0xFFD4AF37.toInt()),
        PARCHMENT("Black on parchment", 0xFFF1E6C8.toInt(), 0xFF1A1410.toInt()), PLANET("Planet colour", 0xFF09090B.toInt(), 0)
    }
    enum class Numerals(val label: String) { WESTERN("Western values (Regardie)"), ENGLISH_KABBALAH("English table (Cortubí)") }

    data class Style(val line: Line = Line.FINE, val terminal: Terminal = Terminal.CIRCLE_BAR, val enclosure: Enclosure = Enclosure.CIRCLE,
                     val colourway: Colourway = Colourway.GOLD, val planet: String = "Sun", val guides: Boolean = false,
                     val fill: Boolean = true, val weave: Boolean = true, val marks: Boolean = true)

    /** The square chosen for kamea tracing: planet, rows as the table holds them, the page in the source. */
    data class Square(val planet: String, val rows: List<List<Int>>, val page: String)

    /** What was traced, in plain words, and what could not be placed. */
    data class Plan(val method: Method, val pts: List<Pair<Float, Float>>, val glyphs: String, val note: String, val guide: List<Pair<String, Pair<Float, Float>>> = emptyList(),
                    val roseMarks: List<RoseCross.Mark> = emptyList(), val grid: Int = 0, val strokes: List<List<Pair<Float, Float>>> = emptyList())

    const val U = 1000f
    val WHEEL = ('A'..'Z').toList()
    /** Greer's square, as printed (pdf 121). */
    val COEL = listOf(listOf("A", "Ci", "I", "Si", "Ti"), listOf("Bi", "Di", "O", "Pi", "Hi"), listOf("E", "Ri", "/|\\", "W", "Chi"), listOf("Li", "Ni", "Gi", "Y", "Fi"), listOf("Mi", "Ffi", "U", "Ddi", "Lli"))

    /** The elder runes by family of eight and place in it; the last two stand as D then O. */
    private val AETT = "F1 U2 V8 W8 A4 R5 C6 K6 Q6 G7 H9 N10 I11 J12 Y12 P14 S16 T17 B18 E19 M20 L21 D23 O24".split(" ").associate { it[0] to it.drop(1).toInt() }
    fun twigs(letters: String): List<Pair<Int, Int>> = letters.replace("X", "KS").replace("Z", "\u0001").mapNotNull { if (it == '\u0001') 15 else AETT[it] }.map { (it - 1) / 8 + 1 to (it - 1) % 8 + 1 }

    /** Where each kept letter lies, by [method], in a unit square (0..1). */
    fun plan(method: Method, letters: String, full: String, square: Square?, numerals: Numerals, hebrew: List<String>, appRule: Boolean): Plan? = when (method) {
        Method.GRID -> {
            val cells = if (appRule) StatementSigil.cells(full)
                else letters.mapNotNull { ch -> StatementSigil.GRID.indexOf(if (ch == 'J') 'I' else ch).takeIf { it >= 0 }?.let { it % 5 to it / 5 } }
            Plan(method, cells.map { (c, r) -> (c + .5f) / 5 to (r + .5f) / 5 }, letters, "On the app's 5 × 5 grid of 25 letters (I and J share a cell).",
                StatementSigil.GRID.mapIndexed { i, ch -> (if (ch == 'I') "I/J" else "$ch") to ((i % 5 + .5f) / 5 to (i / 5 + .5f) / 5) }, grid = 5)
        }
        Method.KAMEA -> square?.let { sq ->
            val table: (Char) -> Int? = if (numerals == Numerals.WESTERN) Kamea::western else Kamea::englishKabbalah
            val tr = Kamea.trace(letters.mapNotNull(table), sq.rows, false); val n = sq.rows.size
            val guide = sq.rows.flatMapIndexed { r, row -> row.mapIndexed { c, v -> "$v" to ((c + .5f) / n to (r + .5f) / n) } }
            Plan(method, tr.cells.map { (r, c) -> (c + .5f) / n to (r + .5f) / n }, tr.numbers.joinToString(" "),
                "Kamea of ${sq.planet}, ${n} × $n (Rankine, Conjuring the Planetary Intelligences${if (sq.page.isNotBlank()) ", p. ${sq.page}" else ""}); ${numerals.label}, a number too large for the square loses its noughts only until it fits (Aiq Beker)." +
                    if (tr.skipped.isNotEmpty()) " Not on this square: ${tr.skipped.joinToString(", ")}." else "", guide, grid = n)
        }
        Method.WHEEL -> {
            fun at(ch: Char): Pair<Float, Float> { val a = -PI / 2 + WHEEL.indexOf(ch) * 2 * PI / 26; return (.5 + .42 * cos(a)).toFloat() to (.5 + .42 * sin(a)).toFloat() }
            Plan(method, letters.filter { it in 'A'..'Z' }.map { at(it) }, letters, "The 26 letters evenly round a ring, A at the top, clockwise (the app's construction).",
                WHEEL.map { "$it" to at(it) })
        }
        Method.STAVE -> Plan(method, listOf(.5f to .06f, .5f to .94f), letters, "The kept letters stacked down one staff, first at the top (the app's construction).")
        Method.MONOGRAM -> { val f = net.magnum.core.Monogram.fuse(letters); if (f.letters.isEmpty()) null else Plan(method, emptyList(), letters.toList().distinct().joinToString(""), "The letters fused into one figure that shares its lines (${Math.round(f.shared * 100)} percent of them), so each can still be traced in it. " +
            (f.letters.filter { it.mirrored }.map { it.letter }.takeIf { it.isNotEmpty() }?.let { "Turned as in a mirror: ${it.joinToString(", ")}. " } ?: "") + "Joining the letters is Spare's way; mirroring them to keep it simple is Buckland's.", strokes = net.magnum.core.Monogram.unit(f)) }
        Method.NINE -> { val sq = listOf(listOf(4, 9, 2), listOf(3, 5, 7), listOf(8, 1, 6)); val n = letters.filter { it in 'A'..'Z' }.map { (it - 'A') % 9 + 1 }; if (n.isEmpty()) null else Plan(method, n.map { v -> val r = sq.indexOfFirst { v in it }; (sq[r].indexOf(v) + .5f) / 3 to (r + .5f) / 3 }, n.joinToString(" "),
            "Letters as the numbers 1 to 9 (A, J and S are 1), joined on the square of nine: a circle at the first and the last, a triangle where a number comes again (Buckland, p. 186).", sq.flatMapIndexed { r, row -> row.mapIndexed { c, v -> "$v" to ((c + .5f) / 3 to (r + .5f) / 3) } }, grid = 3) }
        Method.COELBREN -> { val m = COEL; val k = net.magnum.core.Celtic.staves(letters); val at = k.mapNotNull { s -> m.indexOfFirst { s in it }.takeIf { it >= 0 }?.let { r -> (m[r].indexOf(s) + .5f) / 5 to (r + .5f) / 5 } }
            if (at.isEmpty()) null else Plan(method, at, k.joinToString(" "), "Joined on the five by five square of Coelbren staves, the three rays at its heart (Greer, pdf 120-122).", m.flatMapIndexed { r, row -> row.mapIndexed { c, v -> v to ((c + .5f) / 5 to (r + .5f) / 5) } }, grid = 5) }
        Method.MARS -> { val sq = listOf(listOf(11, 24, 7, 20, 3), listOf(4, 12, 25, 8, 16), listOf(17, 5, 13, 21, 9), listOf(10, 18, 1, 14, 22), listOf(23, 6, 19, 2, 15)); val abc = "ABCDEFGHIJKLMNOPQRSTUVXYZ"
            fun at(v: Int) = sq.indexOfFirst { v in it }.let { r -> (sq[r].indexOf(v) + .5f) / 5 to (r + .5f) / 5 }
            val k = letters.map { if (it == 'W') 'U' else it }.filter { it in abc }
            if (k.isEmpty()) null else Plan(method, k.map { at(abc.indexOf(it) + 1) }, k.joinToString(" "), "The alphabet laid on the numbers 1 to 25 of the square of Mars, U and W sharing a place (Kynes, pdf 187-188).", abc.mapIndexed { i, ch -> (if (ch == 'U') "U/W" else "$ch") to at(i + 1) }, grid = 5) }
        Method.KEYS -> { val rows = listOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM"); fun at(ch: Char) = rows.indexOfFirst { ch in it }.let { r -> (rows[r].indexOf(ch) + .5f + listOf(0f, .25f, .75f)[r]) / 10f to .38f + r * .12f }
            val k = letters.filter { it in 'A'..'Z' }; if (k.isEmpty()) null else Plan(method, k.map { at(it) }, k, "Traced from key to key on a keyboard, a new way for the present day (Kynes, pdf 189).", rows.joinToString("").map { "$it" to at(it) }) }
        Method.TWIGS -> { val r = twigs(letters.let { if (it.length > 12) it.toList().distinct().joinToString("") else it }); if (r.isEmpty()) null else Plan(method, emptyList(), r.joinToString(" ") { "${it.first}:${it.second}" }, "Each letter as a rune of the elder row, written by its place: the twigs on the left of a spoke count the family of eight, those on the right its place in that family. The word runs clockwise from the top; over twelve letters, each is written once (Fries, Visual Magick pp. 12-13).",
            strokes = r.flatMapIndexed { i, (a, n) -> val t = -PI / 2 + i * 2 * PI / max(3, r.size); val ux = cos(t); val uy = sin(t)
                fun on(d: Double, side: Double): Pair<Float, Float> { return (.5 + ux * d - uy * side).toFloat() to (.5 + uy * d + ux * side).toFloat() }
                val out = .44 + .0; val step = .036; listOf(listOf(on(0.0, 0.0), on(out, 0.0))) + (0 until a).map { listOf(on(out - .02 - it * step, 0.0), on(out + .02 - it * step, -.05)) } + (0 until n).map { listOf(on(out - .02 - it * step, 0.0), on(out + .02 - it * step, .05)) } }) }
        Method.CHAMBERS -> { val k = letters.filter { it in 'A'..'Z' }.toList().distinct(); if (k.isEmpty()) null else { val side = kotlin.math.ceil(sqrt(k.size.toDouble())).toInt(); val u = 1f / side
            Plan(method, emptyList(), k.joinToString(" "), "Each letter is drawn as the outline of its cell in the nine chambers, and the outlines are meshed side by side (Liber Azag, pdf 24). One, two or three points tell which letter of the cell it is (Mathers' cipher). Setting them out in a block is the app's.",
                strokes = k.flatMapIndexed { i, ch -> val v = (ch - 'A') % 9; val pt = (ch - 'A') / 9 + 1; val r = v / 3; val c = v % 3; val x = (i % side) * u; val y = (i / side) * u; val e = x + u; val b = y + u
                    listOfNotNull(if (r > 0) listOf(x to y, e to y) else null, if (r < 2) listOf(x to b, e to b) else null, if (c > 0) listOf(x to y, x to b) else null, if (c < 2) listOf(e to y, e to b) else null) +
                        (0 until pt).map { j -> val px = x + u * (.5f + (j - (pt - 1) / 2f) * .2f); listOf(px - u * .02f to y + u * .5f, px + u * .02f to y + u * .5f) } }) } }
        Method.ROSE -> if (hebrew.size < 2 || hebrew.any { it !in RoseCross.SPOTS }) null else {
            val sg = RoseCross.sigil(hebrew)
            Plan(method, sg.path.map { (.5 + .46 * it.x).toFloat() to (.5 + .46 * it.y).toFloat() }, hebrew.joinToString(" "),
                "On the rose of 22 petals, " + (if (RoseCross.layout == RoseCross.Layout.PRINTED) "as your books print it (Echols, Ritual, p. 172; The 360 Angels of Power)" else "in the app's first drawing (Zalewski, Talismans & Evocations of the Golden Dawn pp. 153-156)") + "; its own marks: circle, bar, nooses. Spelling yours.",
                RoseCross.SPOTS.values.map { sp -> (Kamea.HEBREW.firstOrNull { it.name == sp.letter }?.glyph ?: sp.letter.take(1)) to ((.5 + .46 * sp.x).toFloat() to (.5 + .46 * sp.y).toFloat()) },
                roseMarks = sg.marks)
        }
    }

    // ---------- primitives ----------
    sealed class Prim {
        data class Poly(val pts: List<Pair<Float, Float>>, val closed: Boolean, val w: Float, val color: Int, val fill: Boolean = false) : Prim()
        data class Circle(val x: Float, val y: Float, val r: Float, val w: Float, val color: Int, val fill: Boolean = false) : Prim()
        data class Txt(val x: Float, val y: Float, val s: String, val size: Float, val color: Int, val stroke: Float = 0f) : Prim()
        data class Band(val x: Float, val y: Float, val r: Float, val s: String, val size: Float, val color: Int) : Prim()
        data class Fill(val color: Int) : Prim()
    }

    fun inkOf(st: Style): Int = if (st.colourway == Colourway.PLANET) (PLANET_COLOR[st.planet]?.toArgb() ?: Colourway.GOLD.ink) else st.colourway.ink
    private fun withAlpha(c: Int, a: Float) = (((a * 255).toInt() and 255) shl 24) or (c and 0xFFFFFF)

    /** The figure as primitives in a 1000-unit square. [band] is the statement with its binding, for the band enclosure. */
    fun build(plan: Plan, st: Style, band: String): List<Prim> {
        val ink = inkOf(st); val bg = st.colourway.bg; val w = st.line.w; val c = U / 2
        val out = mutableListOf<Prim>(Prim.Fill(bg))
        fun line(pts: List<Pair<Float, Float>>, closed: Boolean = false, width: Float = w) {
            out += Prim.Poly(pts, closed, width, ink)
            if (st.line.double) out += Prim.Poly(pts, closed, width * .42f, bg)
        }
        fun ring(r: Float, width: Float = w) { out += Prim.Circle(c, c, r, width, ink); if (st.line.double) out += Prim.Circle(c, c, r, width * .42f, bg) }
        // enclosure, and the square the figure sits in
        val side = when (st.enclosure) {
            Enclosure.NONE -> 840f; Enclosure.CIRCLE -> 600f; Enclosure.BAND -> 540f; Enclosure.SQUARE -> 700f; Enclosure.TRIANGLE -> 330f; Enclosure.VESICA -> 340f }
        val ew = max(w, 6f)
        when (st.enclosure) {
            Enclosure.NONE -> {}
            Enclosure.CIRCLE -> ring(465f, ew)
            Enclosure.BAND -> { ring(470f, ew); ring(392f, ew)
                val t = band.uppercase().trim(); val circ = (2 * PI * 431).toFloat(); val size = min(44f, circ / max(1, t.length + 3) / .62f)
                out += Prim.Band(c, c, 431f - size * .35f, "$t  ✦  ", size, ink) }
            Enclosure.SQUARE -> line(listOf(60f to 60f, 940f to 60f, 940f to 940f, 60f to 940f), true, ew)
            Enclosure.TRIANGLE -> line((0 until 3).map { val a = -PI / 2 + it * 2 * PI / 3; (c + 470 * cos(a)).toFloat() to (c + 470 * sin(a) + 60).toFloat() }, true, ew)
            Enclosure.VESICA -> { val R = 900f / sqrt(3f)
                val left = (0..48).map { val a = Math.toRadians(-60.0 + it * 120.0 / 48); (c - R / 2 + R * cos(a)).toFloat() to (c + R * sin(a)).toFloat() }
                val right = (0..48).map { val a = Math.toRadians(120.0 + it * 120.0 / 48); (c + R / 2 + R * cos(a)).toFloat() to (c + R * sin(a)).toFloat() }
                line(left + right, true, ew) }
        }
        val cy = if (st.enclosure == Enclosure.TRIANGLE) c + 90f else c
        fun map(p: Pair<Float, Float>) = (c - side / 2 + p.first * side) to (cy - side / 2 + p.second * side)
        if (st.guides) {
            val gs = when { plan.grid > 0 -> side / plan.grid * .34f; plan.method == Method.ROSE -> side * .05f; else -> side * .045f }
            plan.guide.forEach { (s, p) -> val m = map(p); out += Prim.Txt(m.first, m.second + gs * .35f, s, gs, withAlpha(ink, .32f)) }
            if (plan.grid > 0) for (i in 0..plan.grid) { val v = i * side / plan.grid
                out += Prim.Poly(listOf(map(0f to 0f).let { it.first + v to it.second }, map(0f to 1f).let { it.first + v to it.second }), false, 1.5f, withAlpha(ink, .25f))
                out += Prim.Poly(listOf(map(0f to 0f).let { it.first to it.second + v }, map(1f to 0f).let { it.first to it.second + v }), false, 1.5f, withAlpha(ink, .25f)) }
        }
        // the figure made as large as its frame allows, its shape unchanged (the owner, 25 Dec 2026: big enough "to where I can fully and clearly see everything"); left on its square when the square is shown
        val raw = (plan.pts + plan.strokes.flatten()).map(::map)
        val free = st.fill && !st.guides && plan.method != Method.ROSE && plan.method != Method.STAVE && raw.size >= 2
        val mx = if (free) (raw.minOf { it.first } + raw.maxOf { it.first }) / 2 else c; val my = if (free) (raw.minOf { it.second } + raw.maxOf { it.second }) / 2 else cy
        val room = when (st.enclosure) { Enclosure.NONE -> 455f; Enclosure.CIRCLE -> 405f; Enclosure.BAND -> 335f; Enclosure.SQUARE -> 395f; Enclosure.TRIANGLE -> 205f; Enclosure.VESICA -> 215f }
        val grow = if (!free) 1f else { val boxed = st.enclosure == Enclosure.NONE || st.enclosure == Enclosure.SQUARE
            val far = raw.maxOf { p -> val dx = kotlin.math.abs(p.first - mx); val dy = kotlin.math.abs(p.second - my); if (boxed) max(dx, dy) else sqrt(dx * dx + dy * dy) }; if (far < 1f) 1f else (room / far).coerceIn(.5f, 4f) }
        fun set(p: Pair<Float, Float>) = map(p).let { if (free) c + (it.first - mx) * grow to cy + (it.second - my) * grow else it }
        /** One line after another in the order of the path; each cuts a thin dark edge where it passes over an earlier one, so that every line can be followed. */
        fun path(q: List<Pair<Float, Float>>) { val sg = q.zipWithNext(); if (!st.weave || sg.size < 2) { line(q); return }
            sg.forEachIndexed { i, (a, b) -> val dx = b.first - a.first; val dy = b.second - a.second; val d = max(sqrt(dx * dx + dy * dy), 1f)
                val cuts = (0 until i - 1).mapNotNull { j -> val (e, f) = sg[j]; val gx = f.first - e.first; val gy = f.second - e.second; val g = max(sqrt(gx * gx + gy * gy), 1f); val cr = dx * gy - dy * gx; val sin = kotlin.math.abs(cr) / (d * g)
                    if (sin < .3f) null else { val t = ((e.first - a.first) * gy - (e.second - a.second) * gx) / cr; val u = ((e.first - a.first) * dy - (e.second - a.second) * dx) / cr; val room = w * 2.4f + 6f
                        if (t * d < room || (1 - t) * d < room || u * g < room || (1 - u) * g < room) null else t to min((w * 1.3f + 4f) / sin, room * 1.6f) / d } }
                cuts.forEach { (t, h) -> out += Prim.Poly(listOf(a.first + dx * (t - h) to a.second + dy * (t - h), a.first + dx * (t + h) to a.second + dy * (t + h)), false, w * 2f + 6f, bg) }
                line(listOf(a, b)) } }
        val pts = plan.pts.map(::set)
        when (plan.method) {
            Method.STAVE -> {
                line(pts)
                val n = max(1, plan.glyphs.length); val step = (pts[1].second - pts[0].second) / n; val size = min(step * 1.25f, side * .3f)
                plan.glyphs.forEachIndexed { i, ch -> out += Prim.Txt(pts[0].first, pts[0].second + step * (i + .5f) + size * .36f, "$ch", size, ink, max(w * .6f, 3f)) }
            }
            Method.MONOGRAM, Method.TWIGS, Method.CHAMBERS -> plan.strokes.forEach { line(it.map(::set)) }
            else -> if (runs(pts).size >= 2) { path(runs(pts).map { it.first }); if (st.marks) again(out, pts, if (plan.method == Method.NINE) 3 else 0, max(w * .8f, 4f), ink, bg) } else if (pts.isNotEmpty()) out += Prim.Circle(pts[0].first, pts[0].second, w * 1.6f, 0f, ink, true)
        }
        // terminals: on the line's ends (the stave's ends too); the Rose Cross keeps its own marks
        if (plan.method == Method.ROSE) {
            plan.roseMarks.forEach { m -> val p = pts.getOrNull(m.at) ?: return@forEach
                when { m.kind == "start circle" -> out += Prim.Circle(p.first, p.second, max(w * 2.2f, 14f), max(w * .7f, 3f), ink)
                    m.kind == "end bar" -> bar(out, pts[pts.size - 2], p, max(w * 3f, 22f), max(w * .8f, 4f), ink)
                    m.kind == "noose" -> RoseCross.SPOTS[m.letter]?.let { sp -> val q = map((.5 + .46 * sp.x).toFloat() to (.5 + .46 * sp.y).toFloat()); out += Prim.Circle(q.first, q.second, max(w * 1.6f, 12f), max(w * .6f, 3f), ink) } } }
        } else if (pts.size >= 2 && plan.method != Method.MONOGRAM) when (if (plan.method == Method.NINE && st.terminal == Terminal.CIRCLE_BAR) Terminal.CIRCLES else st.terminal) {
            Terminal.CIRCLES -> listOf(pts.first(), pts.last()).forEach { p -> out += Prim.Circle(p.first, p.second, max(w * 2.2f, 14f), max(w * .7f, 3f), ink) }
            Terminal.CIRCLE_BAR -> { out += Prim.Circle(pts[0].first, pts[0].second, max(w * 2.2f, 14f), max(w * .7f, 3f), ink); runs(pts).let { r -> if (r.size > 1 && pts.last() != pts.first()) bar(out, r[r.size - 2].first, pts.last(), max(w * 3f, 22f), max(w * .8f, 4f), ink) } }
            Terminal.CROSSES -> listOf(pts.first(), pts.last()).forEach { p -> val a = max(w * 2f, 14f)
                out += Prim.Poly(listOf(p.first - a to p.second, p.first + a to p.second), false, max(w * .6f, 3f), ink)
                out += Prim.Poly(listOf(p.first to p.second - a, p.first to p.second + a), false, max(w * .6f, 3f), ink) }
            Terminal.NONE -> {}
        }
        return out
    }

    /** A line through the points, with the marks the books give so that no letter is lost: a wave where a place is met twice running, one more for each further time (Rankine and d'Este, Practical Planetary Magick pp. 118-119; Cicero, pdf 440);
     *  a curved m, left from its middle, when the name begins so (the same); and a noose where the line runs straight through a letter that belongs to the name (Cicero, pdf 440). */
    fun marks(pts: List<Pair<Float, Float>>): List<Triple<String, Int, Int>> { val runs = runs(pts); val out = ArrayList<Triple<String, Int, Int>>()
        runs.forEachIndexed { i, (p, n) -> if (n > 1) out += Triple(if (i == 0) "m" else "wave", i, n - 1)
            else if (i in 1 until runs.size - 1) { val a = runs[i - 1].first; val c = runs[i + 1].first; val x1 = p.first - a.first; val y1 = p.second - a.second; val x2 = c.first - p.first; val y2 = c.second - p.second
                if (kotlin.math.abs(x1 * y2 - y1 * x2) < 1e-3f * sqrt((x1 * x1 + y1 * y1) * (x2 * x2 + y2 * y2)) && x1 * x2 + y1 * y2 > 0) out += Triple("noose", i, 1) } }
        return out }
    fun runs(pts: List<Pair<Float, Float>>): List<Pair<Pair<Float, Float>, Int>> { val r = ArrayList<Pair<Pair<Float, Float>, Int>>(); pts.forEach { p -> if (r.isNotEmpty() && r.last().first == p) r[r.size - 1] = p to r.last().second + 1 else r += p to 1 }; return r }
    private fun again(out: MutableList<Prim>, pts: List<Pair<Float, Float>>, sides: Int, w: Float, ink: Int, bg: Int) { val seen = HashSet<Pair<Float, Float>>(); val runs = runs(pts)
        if (sides == 3) { pts.forEachIndexed { i, p -> if (!seen.add(p) && i < pts.size - 1) out += Prim.Poly((0..2).map { val a = -PI / 2 + it * 2 * PI / 3; (p.first + 26 * cos(a)).toFloat() to (p.second + 26 * sin(a)).toFloat() }, true, w, ink) }; return }
        marks(pts).forEach { (k, i, n) -> val p = runs[i].first; if (k == "noose") { out += Prim.Circle(p.first, p.second, 17f, w, ink); return@forEach }
            if (k == "wave") { val b4 = runs[i - 1].first; val nx = runs.getOrNull(i + 1)?.first ?: b4; fun un(q: Pair<Float, Float>): Pair<Float, Float> { val x = p.first - q.first; val y = p.second - q.second; val l = max(sqrt(x * x + y * y), 1f); return x / l to y / l }
                val u1 = un(b4); val u2 = un(nx); val base = kotlin.math.atan2(u1.second + u2.second + 1e-4f, u1.first + u2.first)   // the loops stand on the point, on the side away from both lines
                repeat(n) { j -> val t = base + (j - (n - 1) / 2f) * 1.1f; out += Prim.Circle(p.first + 15f * cos(t), p.second + 15f * sin(t), 15f, w, ink) }; return@forEach }
            val o = runs.getOrNull(if (i == 0) 1 else i - 1)?.first ?: (p.first to p.second - 1f); val dx = p.first - o.first; val dy = p.second - o.second; val d = max(sqrt(dx * dx + dy * dy), 1f)
            val ux = -dy / d; val uy = dx / d; val h = if (k == "m") n + 1 else n; val r = 15f; val side = 1f   // humps in a row across the line, bulging away from where it came
            out += Prim.Poly((0..h * 12).map { j -> val hump = min(j / 12, h - 1); val t = PI * (j - hump * 12) / 12; val along = ((hump * 2 + 1 - h) * r - r * cos(t)).toFloat(); val up = (r * 1.5f * sin(t)).toFloat() * side
                p.first + ux * along + dx / d * up to p.second + uy * along + dy / d * up }, false, w, ink) } }

    /** A short bar across the end of the line, square to its last segment. */
    private fun bar(out: MutableList<Prim>, a: Pair<Float, Float>, b: Pair<Float, Float>, half: Float, w: Float, ink: Int) {
        var dx = b.first - a.first; var dy = b.second - a.second; val l = hypot(dx, dy); if (l < 1e-3f) { dx = 1f; dy = 0f } else { dx /= l; dy /= l }
        out += Prim.Poly(listOf(b.first - dy * half to b.second + dx * half, b.first + dy * half to b.second - dx * half), false, w, ink)
    }

    /** The first [f] (0..1) of the figure as a pen would draw it: its ground at once, then each part in order, the one in hand cut short. */
    fun partial(prims: List<Prim>, f: Float): List<Prim> {
        if (f >= 1f) return prims
        fun pts(p: Prim.Poly) = if (p.closed && p.pts.isNotEmpty()) p.pts + p.pts.first() else p.pts
        fun len(p: Prim): Float = when (p) { is Prim.Fill -> 0f; is Prim.Poly -> pts(p).zipWithNext { a, b -> hypot(b.first - a.first, b.second - a.second) }.sum(); is Prim.Circle -> (2 * PI * p.r).toFloat(); else -> 160f }
        val target = prims.sumOf { len(it).toDouble() }.toFloat() * f.coerceAtLeast(0f); var acc = 0f; val out = ArrayList<Prim>()
        for (p in prims) { val l = len(p)
            if (acc + l <= target) { out += p; acc += l; continue }
            val k = if (l <= 0f) 0f else (target - acc) / l
            if (k <= 0f) break
            when (p) {
                is Prim.Poly -> { val q = pts(p); var left = l * k; val cut = ArrayList<Pair<Float, Float>>(); if (q.isNotEmpty()) cut += q[0]
                    for (i in 0 until q.size - 1) { val d = hypot(q[i + 1].first - q[i].first, q[i + 1].second - q[i].second)
                        if (d <= left) { cut += q[i + 1]; left -= d } else { if (d > 0f) cut += (q[i].first + (q[i + 1].first - q[i].first) * left / d) to (q[i].second + (q[i + 1].second - q[i].second) * left / d); break } }
                    if (cut.size >= 2) out += Prim.Poly(cut, false, p.w, p.color) }
                is Prim.Circle -> if (!p.fill && k > 0.01f) out += Prim.Poly((0..(64 * k).toInt().coerceAtLeast(1)).map { val a = -PI / 2 + it * 2 * PI / 64; (p.x + p.r * cos(a)).toFloat() to (p.y + p.r * sin(a)).toFloat() }, false, p.w, p.color)
                else -> {}
            }
            break }
        return out
    }

    // ---------- painting ----------
    fun paint(cv: Canvas, px: Float, prims: List<Prim>) {
        cv.save(); cv.scale(px / U, px / U)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
        prims.forEach { pr -> when (pr) {
            is Prim.Fill -> cv.drawColor(pr.color)
            is Prim.Poly -> { if (pr.pts.size < 2) return@forEach
                val path = Path(); path.moveTo(pr.pts[0].first, pr.pts[0].second); pr.pts.drop(1).forEach { path.lineTo(it.first, it.second) }; if (pr.closed) path.close()
                p.style = if (pr.fill) Paint.Style.FILL else Paint.Style.STROKE; p.strokeWidth = pr.w; p.color = pr.color; cv.drawPath(path, p) }
            is Prim.Circle -> { p.style = if (pr.fill) Paint.Style.FILL else Paint.Style.STROKE; p.strokeWidth = pr.w; p.color = pr.color; cv.drawCircle(pr.x, pr.y, pr.r, p) }
            is Prim.Txt -> { val t = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; textSize = pr.size; color = pr.color; typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
                    if (pr.stroke > 0f) { style = Paint.Style.STROKE; strokeWidth = pr.stroke; strokeJoin = Paint.Join.ROUND } }
                cv.drawText(pr.s, pr.x, pr.y, t) }
            is Prim.Band -> { val t = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = pr.size; color = pr.color; typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD); letterSpacing = .08f }
                val path = Path().apply { addArc(android.graphics.RectF(pr.x - pr.r, pr.y - pr.r, pr.x + pr.r, pr.y + pr.r), -90f, 359.9f) }   // starts at the top, clockwise
                cv.drawTextOnPath(pr.s, path, 0f, 0f, t) }
        } }
        cv.restore()
    }

    fun bitmap(prims: List<Prim>, px: Int = 2048): Bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888).also { paint(Canvas(it), px.toFloat(), prims) }

    private fun hex(c: Int) = "#%06X".format(c and 0xFFFFFF)
    private fun op(c: Int) = "%.2f".format(java.util.Locale.ROOT, ((c ushr 24) and 255) / 255f)
    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
    private fun f(x: Float) = "%.1f".format(java.util.Locale.ROOT, x)

    /** The same primitives as SVG (1000 × 1000 units). Text stays as text (serif). */
    fun svg(prims: List<Prim>, title: String): String = buildString {
        append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 1000 1000\" width=\"1000\" height=\"1000\">\n<title>${esc(title)}</title>\n")
        var bandN = 0
        prims.forEach { pr -> when (pr) {
            is Prim.Fill -> append("<rect width=\"1000\" height=\"1000\" fill=\"${hex(pr.color)}\"/>\n")
            is Prim.Poly -> if (pr.pts.size >= 2) append("<${if (pr.closed) "polygon" else "polyline"} points=\"${pr.pts.joinToString(" ") { "${f(it.first)},${f(it.second)}" }}\" " +
                (if (pr.fill) "fill=\"${hex(pr.color)}\"" else "fill=\"none\" stroke=\"${hex(pr.color)}\" stroke-opacity=\"${op(pr.color)}\" stroke-width=\"${f(pr.w)}\" stroke-linecap=\"round\" stroke-linejoin=\"round\"") + "/>\n")
            is Prim.Circle -> append("<circle cx=\"${f(pr.x)}\" cy=\"${f(pr.y)}\" r=\"${f(pr.r)}\" " + (if (pr.fill) "fill=\"${hex(pr.color)}\"" else "fill=\"none\" stroke=\"${hex(pr.color)}\" stroke-width=\"${f(pr.w)}\"") + "/>\n")
            is Prim.Txt -> append("<text x=\"${f(pr.x)}\" y=\"${f(pr.y)}\" font-family=\"serif\" font-size=\"${f(pr.size)}\" text-anchor=\"middle\" " +
                (if (pr.stroke > 0f) "fill=\"none\" stroke=\"${hex(pr.color)}\" stroke-width=\"${f(pr.stroke)}\" stroke-linejoin=\"round\"" else "fill=\"${hex(pr.color)}\" fill-opacity=\"${op(pr.color)}\"") + ">${esc(pr.s)}</text>\n")
            is Prim.Band -> { val id = "band${bandN++}"
                append("<defs><path id=\"$id\" d=\"M ${f(pr.x)},${f(pr.y - pr.r)} a ${f(pr.r)},${f(pr.r)} 0 1,1 -0.1,0 z\"/></defs>\n")
                append("<text font-family=\"serif\" font-weight=\"bold\" letter-spacing=\"${f(pr.size * .08f)}\" font-size=\"${f(pr.size)}\" fill=\"${hex(pr.color)}\"><textPath href=\"#$id\">${esc(pr.s)}</textPath></text>\n") }
        } }
        append("</svg>\n")
    }
}
