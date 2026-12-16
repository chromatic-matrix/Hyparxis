package net.magnum.ui

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import net.magnum.core.Hexagram
import net.magnum.core.Pentagram
import net.magnum.core.TreeOfLife
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/** Bitmap textures for the AR engine, drawn with android.graphics only. */
object ArArt {
    private val GOLD = 0xFFD9B44A.toInt()
    private val GOLD_LIGHT = 0xFFF6E3A1.toInt()
    private val PAPER = 0xFFF2EBDD.toInt()
    private val BLACK = 0xFF000000.toInt()
    private const val WHITE = -1
    private val SERIF: Typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
    private val SERIF_B: Typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)

    /** A blank transparent ARGB_8888 bitmap. */
    private fun blank(w: Int, h: Int) = Bitmap.createBitmap(max(1, w), max(1, h), Bitmap.Config.ARGB_8888)

    /** Colour [c] with alpha [a] (0..1). */
    private fun alpha(c: Int, a: Float) = (c and 0xFFFFFF) or ((a.coerceIn(0f, 1f) * 255).toInt() shl 24)

    /** Opaque blend of [a] towards [b] by [t]. */
    private fun mix(a: Int, b: Int, t: Float): Int {
        fun ch(s: Int) = (((a shr s) and 255) * (1 - t) + ((b shr s) and 255) * t).toInt().coerceIn(0, 255)
        return BLACK or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    /** Relative luminance 0..1. */
    private fun lum(c: Int) = (0.2126f * (c shr 16 and 255) + 0.7152f * (c shr 8 and 255) + 0.0722f * (c and 255)) / 255f

    /** Text colour readable on [bg]. */
    private fun ink(bg: Int) = if (lum(bg) > 0.55f) 0xFF15100A.toInt() else 0xFFFFF7E6.toInt()

    /** Stroke paint, optionally blurred. */
    private fun stroke(w: Float, c: Int, blur: Float = 0f, cap: Paint.Cap = Paint.Cap.ROUND) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = max(1f, w); color = c; strokeCap = cap; strokeJoin = Paint.Join.ROUND
        if (blur > 0.5f) maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
    }

    /** Fill paint, optionally blurred. */
    private fun fill(c: Int, blur: Float = 0f) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL; color = c
        if (blur > 0.5f) maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
    }

    /** Serif text paint. */
    private fun text(size: Float, c: Int, bold: Boolean = false, align: Paint.Align = Paint.Align.CENTER) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = if (bold) SERIF_B else SERIF; textSize = size; color = c; textAlign = align; isSubpixelText = true
    }

    /** Draws [s] vertically centred on [cy]. */
    private fun centred(cv: Canvas, s: String, cx: Float, cy: Float, p: Paint) {
        val fm = p.fontMetrics; cv.drawText(s, cx, cy - (fm.ascent + fm.descent) / 2f, p)
    }

    /** Layered luminous stroke: wide soft halo, mid glow, coloured body, near-white core. */
    private fun glow(cv: Canvas, p: Path, c: Int, w: Float, k: Float = 1f) {
        cv.drawPath(p, stroke(w * 6f, alpha(c, 0.20f * k), w * 4f))
        cv.drawPath(p, stroke(w * 2.4f, alpha(c, 0.55f * k), w * 1.2f))
        cv.drawPath(p, stroke(w, alpha(c, k)))
        cv.drawPath(p, stroke(w * 0.36f, alpha(mix(c, WHITE, 0.78f), k)))
    }

    /** Short tapered flame tongues rising along a→b. */
    private fun flames(cv: Canvas, a: PointF, b: PointF, c: Int, size: Float, rnd: Random, k: Float = 1f) {
        val len = hypot(b.x - a.x, b.y - a.y); if (len < 1f) return
        val n = (len / (size * 0.5f)).toInt().coerceAtLeast(3)
        val nx = -(b.y - a.y) / len; val ny = (b.x - a.x) / len
        val soft = fill(alpha(c, 0.5f * k), size * 0.10f); val hot = fill(alpha(mix(c, 0xFFFFE6A0.toInt(), 0.55f), 0.85f * k))
        for (i in 0..n) {
            val t = i / n.toFloat(); val x = a.x + (b.x - a.x) * t; val y = a.y + (b.y - a.y) * t
            val side = if (i % 2 == 0) 1f else -1f
            var dx = nx * side * 0.55f + (rnd.nextFloat() - 0.5f) * 0.3f; var dy = ny * side * 0.55f - 1f
            val dl = hypot(dx, dy); dx /= dl; dy /= dl
            val h = size * (0.5f + rnd.nextFloat() * 0.6f)
            for ((scale, paint) in listOf(1f to soft, 0.55f to hot)) {
                val hh = h * scale; val bw = size * 0.15f * scale; val px = -dy * bw; val py = dx * bw
                val curl = (rnd.nextFloat() - 0.5f) * hh * 0.5f
                val tip = PointF(x + dx * hh - dy * curl, y + dy * hh + dx * curl)
                cv.drawPath(Path().apply {
                    moveTo(x - px, y - py)
                    quadTo(x - px + dx * hh * 0.6f, y - py + dy * hh * 0.6f, tip.x, tip.y)
                    quadTo(x + px + dx * hh * 0.45f, y + py + dy * hh * 0.45f, x + px, y + py)
                    close()
                }, paint)
            }
        }
    }

    /** Glowing arrowhead at [m] pointing along a→b. */
    private fun arrow(cv: Canvas, a: PointF, b: PointF, m: PointF, s: Float, c: Int) {
        val len = hypot(b.x - a.x, b.y - a.y); val dx = (b.x - a.x) / len; val dy = (b.y - a.y) / len
        val p = Path().apply {
            moveTo(m.x + dx * s, m.y + dy * s)
            lineTo(m.x - dx * s * 0.7f - dy * s * 0.7f, m.y - dy * s * 0.7f + dx * s * 0.7f)
            lineTo(m.x - dx * s * 0.35f, m.y - dy * s * 0.35f)
            lineTo(m.x - dx * s * 0.7f + dy * s * 0.7f, m.y - dy * s * 0.7f - dx * s * 0.7f)
            close()
        }
        cv.drawPath(p, fill(alpha(c, 0.8f), s * 0.5f)); cv.drawPath(p, fill(mix(c, WHITE, 0.85f)))
        cv.drawPath(p, stroke(max(1f, s * 0.06f), GOLD))
    }

    /** Bright starting dot. */
    private fun dot(cv: Canvas, p: PointF, r: Float, c: Int) {
        cv.drawCircle(p.x, p.y, r * 2.6f, fill(alpha(c, 0.55f), r * 1.4f))
        cv.drawCircle(p.x, p.y, r, fill(mix(c, WHITE, 0.9f)))
        cv.drawCircle(p.x, p.y, r * 1.15f, stroke(max(1f, r * 0.12f), GOLD_LIGHT))
    }

    /** Segment as a path. */
    private fun seg(a: PointF, b: PointF) = Path().apply { moveTo(a.x, a.y); lineTo(b.x, b.y) }

    /** Midpoint. */
    private fun mid(a: PointF, b: PointF) = PointF((a.x + b.x) / 2f, (a.y + b.y) / 2f)

    /** Flaming pentagram as the operator faces it. Stroke order from Pentagram.path(element, invoking): draw the star as 5 glowing strokes, mark the starting point with a bright dot, put a small arrowhead mid-way on the FIRST stroke, and small numerals 1..5 beside each stroke's midpoint. Colour by element: Fire red-orange, Water blue, Air yellow, Earth green; flames = short tapered tongues along each stroke, plus outer glow. element is one of Fire, Water, Air, Earth. */
    fun pentagram(element: String, invoking: Boolean, px: Int = 1024, seed: Int = 0): Bitmap =
        star(Pentagram.path(element, invoking), when (element) { "Fire" -> 0xFFFF4A1C; "Water" -> 0xFF2E7DFF; "Air" -> 0xFFFFDA2E; "Earth" -> 0xFF2FCB5A; else -> 0xFFB0B0B0 }.toInt(), px, element.hashCode() * 31 + (if (invoking) 1 else 0) + seed * 7919, null)
    /** A Spirit pentagram (Pentagram.spirit), violet-white, with the plate's divine name in the centre. */
    fun spiritPentagram(active: Boolean, invoking: Boolean, px: Int = 1024, seed: Int = 0): Bitmap =
        star(Pentagram.spirit(active, invoking), 0xFFC9A8FF.toInt(), px, (if (active) 17 else 53) + (if (invoking) 1 else 0) + seed * 7919, Pentagram.SPIRIT_NAME[active])
    private fun star(path: List<String>, col: Int, px: Int, seed: Int, centre: String?): Bitmap {
        val bmp = blank(px, px); val cv = Canvas(bmp)
        val r = px * 0.36f; val cx = px / 2f; val cy = px / 2f + r * 0.095f + px * 0.02f
        val pts = path.map { n -> Pentagram.XY.getValue(n).let { PointF(cx + it.first.toFloat() * r, cy + it.second.toFloat() * r) } }
        val w = px * 0.018f
        val star = Path().apply { moveTo(pts[0].x, pts[0].y); for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y); close() }
        cv.drawPath(star, stroke(w * 14f, alpha(col, 0.16f), w * 9f))
        val rnd = Random(seed)
        for (i in 0 until 5) flames(cv, pts[i], pts[i + 1], col, px * 0.07f, rnd)
        for (i in 0 until 5) glow(cv, seg(pts[i], pts[i + 1]), col, w)
        arrow(cv, pts[0], pts[1], mid(pts[0], pts[1]), px * 0.035f, col)
        dot(cv, pts[0], w * 1.1f, col)
        val num = text(px * 0.045f, mix(col, WHITE, 0.65f), bold = true).apply { setShadowLayer(px * 0.012f, 0f, 0f, 0xE0000000.toInt()) }
        for (i in 0 until 5) {
            val a = pts[i]; val b = pts[i + 1]; val m = mid(a, b); val len = hypot(b.x - a.x, b.y - a.y)
            var nx = -(b.y - a.y) / len; var ny = (b.x - a.x) / len
            if (nx * (m.x - cx) + ny * (m.y - cy) < 0) { nx = -nx; ny = -ny }
            val off = px * 0.045f; val t = 0.38f
            val q = PointF(a.x + (b.x - a.x) * t + nx * off, a.y + (b.y - a.y) * t + ny * off)
            centred(cv, "${i + 1}", q.x, q.y, num)
        }
        if (centre != null) centred(cv, centre, cx, cy, text(px * 0.07f, mix(col, WHITE, 0.7f), bold = true).apply { setShadowLayer(px * 0.02f, 0f, 0f, col) })
        return bmp
    }

    /** Hexagram for a planet as the operator faces it: the two triangles of Hexagram.path(planet, invoking), first triangle brighter, a dot at each triangle's starting angle with an arrowhead on its first stroke. For "Sun" draw the plain hexagram (both triangles, no arrows). Golden flame colour. Planet glyph is NOT drawn. */
    fun hexagram(planet: String, invoking: Boolean, px: Int = 1024): Bitmap {
        val bmp = blank(px, px); val cv = Canvas(bmp)
        val col = 0xFFFFB12E.toInt(); val r = px * 0.37f; val cx = px / 2f; val cy = px / 2f
        val sun = planet == "Sun"
        val tris = if (sun) listOf(0, 1).map { o -> Hexagram.ANGLES.filterIndexed { i, _ -> i % 2 == o }.let { it + it.first() } } else Hexagram.path(planet, invoking)
        fun pt(n: String) = Hexagram.XY.getValue(n).let { PointF(cx + it.first.toFloat() * r, cy + it.second.toFloat() * r) }
        val w = px * 0.017f; val rnd = Random(planet.hashCode() * 31 + if (invoking) 1 else 0)
        val all = Path(); tris.forEach { t -> t.map(::pt).forEachIndexed { i, p -> if (i == 0) all.moveTo(p.x, p.y) else all.lineTo(p.x, p.y) } }
        cv.drawPath(all, stroke(w * 14f, alpha(col, 0.15f), w * 9f))
        val ks = if (sun) listOf(1f, 1f) else listOf(1f, 0.55f)
        for (ti in tris.indices.reversed()) {
            val p = tris[ti].map(::pt); val k = ks[ti]
            for (i in 0 until p.size - 1) flames(cv, p[i], p[i + 1], col, px * 0.06f * (0.6f + 0.4f * k), rnd, k)
            for (i in 0 until p.size - 1) glow(cv, seg(p[i], p[i + 1]), col, w * (0.75f + 0.25f * k), k)
        }
        if (!sun) for (ti in tris.indices) {
            val p = tris[ti].map(::pt); val c = if (ti == 0) col else mix(col, BLACK, 0.2f)
            arrow(cv, p[0], p[1], mid(p[0], p[1]), px * (if (ti == 0) 0.035f else 0.028f), c)
            dot(cv, p[0], w * (if (ti == 0) 1.1f else 0.85f), c)
        }
        return bmp
    }

    /** The whole Tree for the floor. Bitmap is heightPx tall and (heightPx*0.38) wide and covers tree units x -1.9..1.9 (left to right) and y -0.9..9.1 (top to bottom) of TreeOfLife.POS, so pixel = ((x+1.9)/3.8*w, (y+0.9)/10*h). Draw the 22 paths as broad bands (width 0.16 unit) in pathColours[path] with a gold edge and the Hebrew letter TreeOfLife.letter(path) at the midpoint; then the 10 Sephiroth as discs radius 0.42 unit in sephColours[n] with a gold rim, the number and TreeOfLife.SEPHIROTH[n-1] name inside (text colour chosen for contrast). Daath (node 0) as a faint dashed ring only. Missing colours fall back to grey 0xFF808080. */
    fun treeFloor(sephColours: Map<Int, Long>, pathColours: Map<Int, Long>, heightPx: Int = 4096): Bitmap {
        val h = heightPx; val w = (h * 0.38f).toInt(); val bmp = blank(w, h); val cv = Canvas(bmp)
        val u = h / 10f; val grey = 0xFF808080.toInt()
        fun p(n: Int) = TreeOfLife.POS.getValue(n).let { PointF((it.first + 1.9f) / 3.8f * w, (it.second + 0.9f) / 10f * h) }
        val band = 0.16f * u; val butt = Paint.Cap.BUTT
        for ((n, ab) in TreeOfLife.PATHS) {
            val c = pathColours[n]?.toInt() ?: grey; val line = seg(p(ab.first), p(ab.second))
            cv.drawPath(line, stroke(band * 2.4f, alpha(c, 0.30f), band, butt))
        }
        for ((n, ab) in TreeOfLife.PATHS) {
            val c = pathColours[n]?.toInt() ?: grey; val line = seg(p(ab.first), p(ab.second))
            cv.drawPath(line, stroke(band, GOLD, cap = butt))
            cv.drawPath(line, stroke(band - 0.035f * u, c, cap = butt))
            cv.drawPath(line, stroke(max(1f, 0.006f * u), alpha(mix(c, WHITE, 0.5f), 0.6f), cap = butt))
        }
        val lp = text(0.17f * u, WHITE)
        for ((n, ab) in TreeOfLife.PATHS) {
            val c = pathColours[n]?.toInt() ?: grey; val m = mid(p(ab.first), p(ab.second)); val rr = 0.12f * u
            cv.drawCircle(m.x, m.y, rr * 1.5f, fill(alpha(c, 0.5f), rr * 0.6f))
            cv.drawCircle(m.x, m.y, rr, fill(c))
            cv.drawCircle(m.x, m.y, rr, stroke(0.018f * u, GOLD))
            lp.color = ink(c); centred(cv, TreeOfLife.letter(n), m.x, m.y, lp)
        }
        val d = p(0); val rad = 0.42f * u
        cv.drawCircle(d.x, d.y, rad, stroke(0.02f * u, alpha(GOLD, 0.4f)).apply { pathEffect = DashPathEffect(floatArrayOf(0.09f * u, 0.07f * u), 0f) })
        val np = text(0.26f * u, WHITE, bold = true); val nameMax = 0.13f * u
        for (n in 1..10) {
            val c = sephColours[n]?.toInt() ?: grey; val q = p(n)
            cv.drawCircle(q.x, q.y, rad * 1.35f, fill(alpha(c, 0.55f), rad * 0.4f))
            cv.drawCircle(q.x, q.y, rad, fill(c).apply {
                shader = RadialGradient(q.x - rad * 0.3f, q.y - rad * 0.35f, rad * 1.4f, mix(c, WHITE, 0.22f), mix(c, BLACK, 0.22f), Shader.TileMode.CLAMP)
            })
            cv.drawCircle(q.x, q.y, rad, stroke(0.045f * u, GOLD))
            cv.drawCircle(q.x, q.y, rad - 0.05f * u, stroke(max(1f, 0.008f * u), alpha(GOLD_LIGHT, 0.85f)))
            cv.drawCircle(q.x, q.y, rad + 0.035f * u, stroke(max(1f, 0.006f * u), alpha(GOLD_LIGHT, 0.7f)))
            val t = ink(c); np.color = t; centred(cv, "$n", q.x, q.y - 0.09f * u, np)
            val name = TreeOfLife.SEPHIROTH[n - 1]
            val nm = text(nameMax, t); while (nm.measureText(name) > rad * 1.55f && nm.textSize > 4f) nm.textSize *= 0.94f
            centred(cv, name, q.x, q.y + 0.17f * u, nm)
        }
        return bmp
    }

    /** Greedy word wrap of [s] to [maxW]. */
    private fun wrap(s: String, p: Paint, maxW: Float): List<String> {
        val out = mutableListOf<String>(); var cur = ""
        for (word in s.split(Regex("\\s+")).filter { it.isNotEmpty() }) {
            val t = if (cur.isEmpty()) word else "$cur $word"
            if (cur.isNotEmpty() && p.measureText(t) > maxW) { out += cur; cur = word } else cur = t
        }
        if (cur.isNotEmpty()) out += cur
        return out.ifEmpty { listOf("") }
    }

    /** Wraps paragraphs into the box, shrinking the type until all fits. */
    private fun block(
        cv: Canvas, paras: List<String>, box: RectF, maxSize: Float, colour: Int,
        align: Paint.Align = Paint.Align.LEFT, bold: Boolean = false, centre: Boolean = false, gap: Float = 0.4f, shadow: Boolean = false,
    ) {
        val p = text(maxSize, colour, bold, align)
        if (shadow) p.setShadowLayer(maxSize * 0.12f, 0f, 0f, 0xC0000000.toInt())
        var size = maxSize; var lines: List<List<String>>; var total: Float
        while (true) {
            p.textSize = size; lines = paras.map { wrap(it, p, box.width()) }
            total = lines.sumOf { it.size } * size * 1.22f + (paras.size - 1).coerceAtLeast(0) * size * 1.22f * gap
            val widest = lines.flatten().maxOfOrNull { p.measureText(it) } ?: 0f
            if ((total <= box.height() && widest <= box.width()) || size < 6f) break
            size *= 0.93f
        }
        val lh = size * 1.22f
        val x = when (align) { Paint.Align.CENTER -> box.centerX(); Paint.Align.RIGHT -> box.right; else -> box.left }
        var y = box.top + (if (centre) (box.height() - total) / 2f else 0f) - p.fontMetrics.ascent
        for (para in lines) { for (ln in para) { cv.drawText(ln, x, y, p); y += lh }; y += lh * gap }
    }

    /** Gold hairline rule with a small centre lozenge. */
    private fun divider(cv: Canvas, x0: Float, x1: Float, y: Float, s: Float) {
        val cx = (x0 + x1) / 2f
        cv.drawLine(x0, y, cx - s * 1.6f, y, stroke(max(1f, s * 0.12f), alpha(GOLD, 0.9f), cap = Paint.Cap.BUTT))
        cv.drawLine(cx + s * 1.6f, y, x1, y, stroke(max(1f, s * 0.12f), alpha(GOLD, 0.9f), cap = Paint.Cap.BUTT))
        val d = Path().apply { moveTo(cx, y - s); lineTo(cx + s, y); lineTo(cx, y + s); lineTo(cx - s, y); close() }
        cv.drawPath(d, fill(alpha(GOLD_LIGHT, 0.6f), s * 0.8f)); cv.drawPath(d, fill(GOLD_LIGHT))
    }

    /** Glowing coloured border with an inner gold hairline. */
    private fun frame(cv: Canvas, r: RectF, rad: Float, c: Int, m: Float) {
        cv.drawRoundRect(r, rad, rad, stroke(m * 0.6f, alpha(c, 0.45f), m * 0.45f))
        cv.drawRoundRect(r, rad, rad, stroke(m * 0.18f, c))
        cv.drawRoundRect(r, rad, rad, stroke(max(1f, m * 0.05f), alpha(mix(c, WHITE, 0.7f), 0.9f)))
        val i = RectF(r.left + m * 0.45f, r.top + m * 0.45f, r.right - m * 0.45f, r.bottom - m * 0.45f)
        cv.drawRoundRect(i, rad * 0.7f, rad * 0.7f, stroke(max(1f, m * 0.05f), alpha(GOLD, 0.85f)))
    }

    /** Dark semi-opaque card ground with a border in [c]; returns the card rect. */
    private fun card(cv: Canvas, w: Float, h: Float, c: Int): RectF {
        val m = min(w, h) * 0.04f; val r = RectF(m, m, w - m, h - m); val rad = m * 1.2f
        cv.drawRoundRect(r, rad, rad, fill(0xD00C0A12.toInt()))
        cv.drawRoundRect(r, rad, rad, fill(0).apply {
            shader = RadialGradient(w / 2f, h * 0.15f, max(w, h) * 0.8f, alpha(c, 0.14f), alpha(c, 0f), Shader.TileMode.CLAMP)
        })
        frame(cv, r, rad, c, m); return r
    }

    /** A door-sized card for a path, OPAQUE: width = heightPx*0.55. An arched doorway in `colour` (dark-to-light vertical gradient of that colour), gold frame, the Hebrew letter very large in the arch, below it `title` (the Tarot trump title), then `attribution`, and "Path $path" small at the foot. Text auto-shrinks to fit the width; contrast-aware text colour. No figure art. */
    fun trumpDoor(path: Int, title: String, attribution: String, colour: Long, heightPx: Int = 1536): Bitmap {
        val h = heightPx.toFloat(); val w = h * 0.55f; val bmp = blank(w.toInt(), heightPx); val cv = Canvas(bmp)
        val c = colour.toInt() or BLACK
        cv.drawColor(0xFF0A0810.toInt())
        cv.drawRect(0f, 0f, w, h, fill(0).apply { shader = RadialGradient(w / 2f, h * 0.3f, h * 0.7f, alpha(c, 0.18f), alpha(c, 0f), Shader.TileMode.CLAMP) })
        val top = h * 0.045f; val bot = h * 0.955f; val cx = w / 2f
        fun door(inset: Float): Path {
            val l = w * 0.1f + inset; val r = w - w * 0.1f - inset; val ar = (r - l) / 2f; val t = top + inset
            return Path().apply { moveTo(l, bot - inset); lineTo(l, t + ar); arcTo(RectF(l, t, r, t + 2 * ar), 180f, 180f); lineTo(r, bot - inset); close() }
        }
        val dark = mix(c, BLACK, 0.72f); val light = mix(c, WHITE, 0.3f)
        fun bgAt(y: Float) = mix(dark, light, ((y - top) / (bot - top)).coerceIn(0f, 1f))
        val outer = door(0f)
        cv.drawPath(outer, fill(alpha(c, 0.55f), w * 0.07f))
        cv.drawPath(outer, fill(0).apply { shader = LinearGradient(0f, top, 0f, bot, dark, light, Shader.TileMode.CLAMP) })
        cv.drawPath(door(-w * 0.03f), stroke(max(1f, w * 0.004f), alpha(GOLD_LIGHT, 0.8f)))
        cv.drawPath(outer, stroke(w * 0.024f, GOLD))
        cv.drawPath(outer, stroke(max(1f, w * 0.005f), alpha(GOLD_LIGHT, 0.9f)))
        cv.drawPath(door(w * 0.035f), stroke(max(1f, w * 0.004f), alpha(GOLD, 0.9f)))
        val ar = w * 0.4f; val lc = top + ar * 1.05f
        val lp = text(ar * 1.35f, GOLD_LIGHT)
        cv.drawCircle(cx, lc, ar * 0.75f, fill(alpha(mix(c, WHITE, 0.4f), 0.25f), ar * 0.4f))
        lp.maskFilter = BlurMaskFilter(ar * 0.08f, BlurMaskFilter.Blur.NORMAL); lp.color = alpha(GOLD, 0.9f); centred(cv, TreeOfLife.letter(path), cx, lc, lp)
        lp.maskFilter = null; lp.color = GOLD_LIGHT; centred(cv, TreeOfLife.letter(path), cx, lc, lp)
        lp.color = alpha(WHITE, 0.55f); lp.textSize = ar * 1.33f; centred(cv, TreeOfLife.letter(path), cx, lc, lp)
        val tw = w * 0.66f; val tx = cx - tw / 2f
        divider(cv, tx, tx + tw, h * 0.6f, w * 0.016f)
        val tBox = RectF(tx, h * 0.62f, tx + tw, h * 0.73f)
        block(cv, listOf(title), tBox, w * 0.1f, ink(bgAt(tBox.centerY())), Paint.Align.CENTER, bold = true, centre = true)
        val aBox = RectF(tx, h * 0.74f, tx + tw, h * 0.86f)
        block(cv, listOf(attribution), aBox, w * 0.062f, ink(bgAt(aBox.centerY())), Paint.Align.CENTER, centre = true)
        val fc = ink(bgAt(h * 0.9f))
        val fp = text(w * 0.045f, fc); while (fp.measureText("Path $path") > tw && fp.textSize > 4f) fp.textSize *= 0.93f
        centred(cv, "Path $path", cx, h * 0.905f, fp)
        return bmp
    }

    /** A hanging banner, semi-opaque dark ground (alpha about 0xD0) with a border in `colour`: `title` large at the top (may be Hebrew), then each of `lines` wrapped to the width, auto-shrinking so everything fits. */
    fun banner(title: String, lines: List<String>, colour: Long, w: Int = 1024, h: Int = 640): Bitmap {
        val bmp = blank(w, h); val cv = Canvas(bmp); val c = colour.toInt() or BLACK
        val r = card(cv, w.toFloat(), h.toFloat(), c); val pad = min(w, h) * 0.075f
        val tBox = RectF(r.left + pad, r.top + pad * 0.7f, r.right - pad, r.top + pad * 0.7f + h * 0.2f)
        block(cv, listOf(title), tBox, h * 0.16f, GOLD_LIGHT, Paint.Align.CENTER, bold = true, centre = true, shadow = true)
        val dy = tBox.bottom + pad * 0.35f
        divider(cv, r.left + pad * 1.5f, r.right - pad * 1.5f, dy, min(w, h) * 0.012f)
        block(cv, lines, RectF(r.left + pad, dy + pad * 0.45f, r.right - pad, r.bottom - pad * 0.7f), h * 0.065f, PAPER, shadow = true)
        return bmp
    }

    /** A tall guide card to stand beside a real candle: width = heightPx*0.5, semi-opaque dark ground, border in `colour`, `title` at the top, a simple taper-candle outline down the left third, and `lines` (carving and dressing notes, top to bottom) wrapped in the right two-thirds. */
    fun candleGuide(title: String, lines: List<String>, colour: Long, heightPx: Int = 1024): Bitmap {
        val h = heightPx.toFloat(); val w = h * 0.5f; val bmp = blank(w.toInt(), heightPx); val cv = Canvas(bmp)
        val c = colour.toInt() or BLACK
        val r = card(cv, w, h, c); val pad = w * 0.07f
        val tBox = RectF(r.left + pad, r.top + pad * 0.8f, r.right - pad, r.top + pad * 0.8f + h * 0.09f)
        block(cv, listOf(title), tBox, w * 0.09f, GOLD_LIGHT, Paint.Align.CENTER, bold = true, centre = true, shadow = true)
        val y0 = tBox.bottom + pad * 0.4f
        divider(cv, r.left + pad, r.right - pad, y0, w * 0.014f)
        val colL = r.left + pad * 0.5f; val colR = r.left + r.width() / 3f; val ccx = (colL + colR) / 2f; val cw = colR - colL
        val fTop = y0 + pad * 0.9f; val fh = h * 0.075f; val fw = cw * 0.13f
        val wickTop = fTop + fh * 0.82f; val bodyTop = fTop + fh + h * 0.012f; val bodyBot = r.bottom - pad - h * 0.03f
        val tw = cw * 0.15f; val bw = cw * 0.25f
        val body = Path().apply {
            moveTo(ccx - tw, bodyTop + tw * 0.3f)
            quadTo(ccx, bodyTop - tw * 0.3f, ccx + tw, bodyTop + tw * 0.3f)
            lineTo(ccx + bw, bodyBot); quadTo(ccx, bodyBot + bw * 0.25f, ccx - bw, bodyBot); close()
        }
        cv.drawPath(body, fill(0).apply { shader = LinearGradient(ccx - bw, 0f, ccx + bw, 0f, alpha(c, 0.08f), alpha(c, 0.28f), Shader.TileMode.CLAMP) })
        glow(cv, body, c, max(1.5f, w * 0.006f), 0.9f)
        cv.drawLine(ccx, wickTop, ccx, bodyTop, stroke(max(1f, w * 0.004f), 0xFF2A2018.toInt()))
        val flame = Path().apply {
            moveTo(ccx, fTop)
            cubicTo(ccx + fw, fTop + fh * 0.5f, ccx + fw * 0.85f, fTop + fh, ccx, fTop + fh)
            cubicTo(ccx - fw * 0.85f, fTop + fh, ccx - fw, fTop + fh * 0.5f, ccx, fTop)
        }
        cv.drawCircle(ccx, fTop + fh * 0.65f, fh * 0.7f, fill(alpha(0xFFFFB12E.toInt(), 0.35f), fh * 0.4f))
        cv.drawPath(flame, fill(0xFFFFA22A.toInt(), fw * 0.15f)); cv.drawPath(flame, fill(0).apply {
            shader = RadialGradient(ccx, fTop + fh * 0.72f, fh * 0.6f, 0xFFFFFBE8.toInt(), alpha(0xFFFFC04A.toInt(), 0.2f), Shader.TileMode.CLAMP)
        })
        val dish = RectF(ccx - cw * 0.44f, bodyBot - h * 0.012f, ccx + cw * 0.44f, bodyBot + h * 0.03f)
        cv.drawOval(dish, fill(alpha(GOLD, 0.15f))); cv.drawOval(dish, stroke(max(1f, w * 0.006f), GOLD))
        block(cv, lines, RectF(colR + pad * 0.4f, y0 + pad * 0.7f, r.right - pad * 0.6f, r.bottom - pad), w * 0.055f, PAPER, shadow = true)
        return bmp
    }

    /**
     * The zodiac ring of the real sky, to lie on the floor with true North at the top of the picture: each sign's wedge runs between the
     * compass directions where it begins and ends just now (so the wedges are unequal), signs below the horizon are dimmed, the planets
     * stand at their true directions (a filled disc when above the horizon, a hollow one when below), and the four angles are ticked.
     * The middle is left clear for the circle. Positions come from net.magnum.core.Sky; nothing is read into them here.
     */
    fun skyRing(ring: net.magnum.core.Sky.Ring, px: Int = 2048): Bitmap {
        val b = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888); val c = Canvas(b); val cx = px / 2f; val r1 = px * 0.495f; val r0 = px * 0.335f; val mid = (r0 + r1) / 2; val bandW = r1 - r0
        fun pt(az: Double, r: Float) = floatArrayOf(cx + r * kotlin.math.sin(Math.toRadians(az)).toFloat(), cx - r * kotlin.math.cos(Math.toRadians(az)).toFloat())
        fun signed(d: Double) = ((d + 540.0) % 360.0) - 180.0
        val element = longArrayOf(0xFFE0402E, 0xFF5C8C3A, 0xFFF2D94E, 0xFF3B6FE0)                    // fire, earth, air, water
        val band = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = bandW }
        val oval = RectF(cx - mid, cx - mid, cx + mid, cx + mid)
        val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFD9B45A.toInt(); style = Paint.Style.STROKE; strokeWidth = px * 0.003f }
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = Typeface.SERIF; color = 0xFFF8EED0.toInt(); setShadowLayer(px * 0.004f, 0f, 0f, 0xFF000000.toInt()) }
        // everything written on the ring is turned to be read from the middle, looking outward
        fun write(s: String, az: Double, r: Float, size: Float, colour: Int = 0xFFF8EED0.toInt(), alpha: Int = 255) { val q = pt(az, r); text.textSize = size; text.color = colour; text.alpha = alpha
            c.save(); c.rotate(az.toFloat(), q[0], q[1]); c.drawText(s, q[0], q[1] + size * 0.35f, text); c.restore() }
        for (i in 0 until 12) { val a0 = ring.cusps[i].az; val sweep = signed(ring.cusps[(i + 1) % 12].az - a0); val up = (ring.cusps[i].alt + ring.cusps[(i + 1) % 12].alt) / 2 > 0
            band.color = element[i % 4].toInt(); band.alpha = if (up) 165 else 70
            c.drawArc(oval, (a0 - 90.0).toFloat(), sweep.toFloat(), false, band)
            write(net.magnum.core.SIGN_GLYPHS[i] + "\uFE0E", a0 + sweep / 2, r0 + bandW * 0.87f, px * 0.038f, alpha = if (up) 255 else 150) }
        for (i in 0 until 12) { val p0 = pt(ring.cusps[i].az, r0); val p1 = pt(ring.cusps[i].az, r1); c.drawLine(p0[0], p0[1], p1[0], p1[1], gold) }
        c.drawCircle(cx, cx, r0, gold); c.drawCircle(cx, cx, r1 - gold.strokeWidth, gold)
        // the four angles: a long tick and a name just inside the ring
        ring.angles.forEach { a -> val p0 = pt(a.az, r0 - px * 0.03f); val p1 = pt(a.az, r1); gold.strokeWidth = px * 0.007f; c.drawLine(p0[0], p0[1], p1[0], p1[1], gold); gold.strokeWidth = px * 0.003f
            write(a.name, a.az, r0 - px * 0.055f, px * 0.026f) }
        listOf("N" to 0.0, "E" to 90.0, "S" to 180.0, "W" to 270.0).forEach { (n, az) -> write(n, az, r0 - px * 0.1f, px * 0.02f, alpha = 170) }
        // planets: each on one track at its true direction; where several crowd together they are eased apart to seven degrees, and a
        // short line from the inner edge still marks each one's true direction
        val colour = mapOf("Sun" to 0xFFF2C94C, "Moon" to 0xFFD9DEE8, "Mercury" to 0xFFE08A2E, "Venus" to 0xFF4CAF6E, "Mars" to 0xFFD9412E, "Jupiter" to 0xFF4A6FD9, "Saturn" to 0xFF8A82A6)
        val glyph = mapOf("Sun" to "☉", "Moon" to "☽", "Mercury" to "☿", "Venus" to "♀", "Mars" to "♂", "Jupiter" to "♃", "Saturn" to "♄")
        val ps = ring.planets.sortedBy { it.az }; val shown = ps.map { it.az }.toDoubleArray(); val gap = 7.0
        // neighbours closer than the gap (or pushed past one another) are set the gap apart about their midpoint; repeated until it settles
        repeat(60) { for (k in 0 until ps.size - 1) { val d = signed(shown[k + 1] - shown[k]); if (d < gap) { val m = shown[k] + d / 2; shown[k] = m - gap / 2; shown[k + 1] = m + gap / 2 } } }
        val disc = Paint(Paint.ANTI_ALIAS_FLAG); val rad = px * 0.019f; val track = r0 + bandW * 0.42f
        ps.forEachIndexed { k, p -> val col = (colour[p.name] ?: 0xFFFFFFFF).toInt(); val q = pt(shown[k], track); val foot = pt(p.az, r0)
            disc.style = Paint.Style.STROKE; disc.strokeWidth = px * 0.003f; disc.color = col; c.drawLine(foot[0], foot[1], q[0], q[1], disc)
            disc.style = Paint.Style.FILL; disc.color = if (p.alt > 0) col else 0xF00A0A14.toInt(); c.drawCircle(q[0], q[1], rad, disc)
            disc.style = Paint.Style.STROKE; disc.strokeWidth = px * 0.004f; disc.color = col; c.drawCircle(q[0], q[1], rad, disc)
            text.clearShadowLayer(); write((glyph[p.name] ?: "?") + "\uFE0E", shown[k], track, px * 0.028f, colour = if (p.alt > 0) 0xFF14101E.toInt() else col); text.setShadowLayer(px * 0.004f, 0f, 0f, 0xFF000000.toInt())
            val x = ((p.lon % 360.0) + 360.0) % 360.0
            // in a crowd the labels take turns below and above their discs, so they do not run into one another
            val crowded = (k > 0 && signed(shown[k] - shown[k - 1]) < 10.0) || (k < ps.size - 1 && signed(shown[k + 1] - shown[k]) < 10.0)
            write("${(x % 30.0).toInt()}°" + net.magnum.core.SIGN_GLYPHS[(x / 30.0).toInt() % 12] + "\uFE0E" + (if (p.retrograde) "R" else ""), shown[k], r0 + bandW * (if (crowded && k % 2 == 1) 0.68f else 0.14f), px * 0.018f) }
        return b
    }
}
