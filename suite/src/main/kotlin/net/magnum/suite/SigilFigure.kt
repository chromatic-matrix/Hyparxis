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
 *  - monogram interlace: the letter forms laid over one another at one centre (the overlay method of modern practice);
 *  - Rose Cross: only from a Hebrew spelling the owner gives himself, on the app's sourced layout ([RoseCross]).
 * The figure is built once as a list of primitives at 1000 units, then painted on a Canvas (screen, PNG) or written as SVG.
 */
object SigilFigure {
    enum class Method(val label: String) {
        GRID("Grid path (the app's way)"), KAMEA("Traced on a kamea"), WHEEL("Letter wheel (circular seal)"),
        STAVE("Vertical stave"), MONOGRAM("Monogram interlace"), ROSE("Rose Cross (your Hebrew spelling)")
    }
    enum class Line(val label: String, val w: Float, val double: Boolean = false) { HAIR("Hairline", 4f), MEDIUM("Medium", 11f), BOLD("Bold", 24f), DOUBLE("Double line", 22f, true) }
    enum class Terminal(val label: String) { CIRCLE_BAR("Circle at start, bar at end"), CROSSES("Small crosses"), NONE("None") }
    enum class Enclosure(val label: String) { NONE("None"), CIRCLE("Circle"), BAND("Double circle, statement in the band"), SQUARE("Square"), TRIANGLE("Triangle"), VESICA("Vesica") }
    enum class Colourway(val label: String, val bg: Int, val ink: Int) {
        GOLD("Gold on black", 0xFF09090B.toInt(), 0xFFD4AF37.toInt()), WHITE("White on black", 0xFF09090B.toInt(), 0xFFF4F1EA.toInt()),
        VERMILION("Vermilion on black", 0xFF09090B.toInt(), 0xFFE34234.toInt()), LAPIS("Lapis and gold", 0xFF1F3A68.toInt(), 0xFFD4AF37.toInt()),
        PARCHMENT("Black on parchment", 0xFFF1E6C8.toInt(), 0xFF1A1410.toInt()), PLANET("Planet colour", 0xFF09090B.toInt(), 0)
    }
    enum class Numerals(val label: String) { WESTERN("Western values (Regardie)"), ENGLISH_KABBALAH("English table (Cortubí)") }

    data class Style(val line: Line = Line.MEDIUM, val terminal: Terminal = Terminal.CIRCLE_BAR, val enclosure: Enclosure = Enclosure.CIRCLE,
                     val colourway: Colourway = Colourway.GOLD, val planet: String = "Sun", val guides: Boolean = false)

    /** The square chosen for kamea tracing: planet, rows as the table holds them, the page in the source. */
    data class Square(val planet: String, val rows: List<List<Int>>, val page: String)

    /** What was traced, in plain words, and what could not be placed. */
    data class Plan(val method: Method, val pts: List<Pair<Float, Float>>, val glyphs: String, val note: String, val guide: List<Pair<String, Pair<Float, Float>>> = emptyList(),
                    val roseMarks: List<RoseCross.Mark> = emptyList(), val grid: Int = 0)

    const val U = 1000f
    val WHEEL = ('A'..'Z').toList()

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
            val tr = Kamea.trace(letters.mapNotNull(table), sq.rows, true); val n = sq.rows.size
            val guide = sq.rows.flatMapIndexed { r, row -> row.mapIndexed { c, v -> "$v" to ((c + .5f) / n to (r + .5f) / n) } }
            Plan(method, tr.cells.map { (r, c) -> (c + .5f) / n to (r + .5f) / n }, tr.numbers.joinToString(" "),
                "Kamea of ${sq.planet}, ${n} × $n (Rankine, Conjuring the Planetary Intelligences${if (sq.page.isNotBlank()) ", p. ${sq.page}" else ""}); ${numerals.label}, reduced by Aiq Beker." +
                    if (tr.skipped.isNotEmpty()) " Not on this square: ${tr.skipped.joinToString(", ")}." else "", guide, grid = n)
        }
        Method.WHEEL -> {
            fun at(ch: Char): Pair<Float, Float> { val a = -PI / 2 + WHEEL.indexOf(ch) * 2 * PI / 26; return (.5 + .42 * cos(a)).toFloat() to (.5 + .42 * sin(a)).toFloat() }
            Plan(method, letters.filter { it in 'A'..'Z' }.map { at(it) }, letters, "The 26 letters evenly round a ring, A at the top, clockwise (the app's construction).",
                WHEEL.map { "$it" to at(it) })
        }
        Method.STAVE -> Plan(method, listOf(.5f to .06f, .5f to .94f), letters, "The kept letters stacked down one staff, first at the top (the app's construction).")
        Method.MONOGRAM -> Plan(method, emptyList(), letters.toList().distinct().joinToString(""), "Each kept letter drawn once, all at one centre, over one another.")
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
        val pts = plan.pts.map(::map)
        when (plan.method) {
            Method.STAVE -> {
                line(pts)
                val n = max(1, plan.glyphs.length); val step = (pts[1].second - pts[0].second) / n; val size = min(step * 1.25f, side * .3f)
                plan.glyphs.forEachIndexed { i, ch -> out += Prim.Txt(pts[0].first, pts[0].second + step * (i + .5f) + size * .36f, "$ch", size, ink, max(w * .6f, 3f)) }
            }
            Method.MONOGRAM -> plan.glyphs.forEach { ch -> out += Prim.Txt(c, cy + side * .3f, "$ch", side * .82f, ink, max(w * .7f, 3f)) }
            else -> if (pts.size >= 2) line(pts) else if (pts.size == 1) out += Prim.Circle(pts[0].first, pts[0].second, w * 1.6f, 0f, ink, true)
        }
        // terminals: on the line's ends (the stave's ends too); the Rose Cross keeps its own marks
        if (plan.method == Method.ROSE) {
            plan.roseMarks.forEach { m -> val p = pts.getOrNull(m.at) ?: return@forEach
                when { m.kind == "start circle" -> out += Prim.Circle(p.first, p.second, max(w * 2.2f, 14f), max(w * .7f, 3f), ink)
                    m.kind == "end bar" -> bar(out, pts[pts.size - 2], p, max(w * 3f, 22f), max(w * .8f, 4f), ink)
                    m.kind == "noose" -> RoseCross.SPOTS[m.letter]?.let { sp -> val q = map((.5 + .46 * sp.x).toFloat() to (.5 + .46 * sp.y).toFloat()); out += Prim.Circle(q.first, q.second, max(w * 1.6f, 12f), max(w * .6f, 3f), ink) } } }
        } else if (pts.size >= 2 && plan.method != Method.MONOGRAM) when (st.terminal) {
            Terminal.CIRCLE_BAR -> { out += Prim.Circle(pts[0].first, pts[0].second, max(w * 2.2f, 14f), max(w * .7f, 3f), ink); bar(out, pts[pts.size - 2], pts.last(), max(w * 3f, 22f), max(w * .8f, 4f), ink) }
            Terminal.CROSSES -> listOf(pts.first(), pts.last()).forEach { p -> val a = max(w * 2f, 14f)
                out += Prim.Poly(listOf(p.first - a to p.second, p.first + a to p.second), false, max(w * .6f, 3f), ink)
                out += Prim.Poly(listOf(p.first to p.second - a, p.first to p.second + a), false, max(w * .6f, 3f), ink) }
            Terminal.NONE -> {}
        }
        return out
    }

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
