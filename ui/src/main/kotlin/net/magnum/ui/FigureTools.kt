package net.magnum.ui

import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Figure tools that run on the phone: clean-up of figures rendered from the owner's own copies, ink masks,
 * a contour tracer (SVG "vector redraw" of the ink, traced, never invented), a relief heightfield (STL) and exports.
 */
object FigureTools {

    // ---------- pixels ----------
    fun lum(bmp: Bitmap): Pair<IntArray, IntArray> {
        val px = IntArray(bmp.width * bmp.height); bmp.getPixels(px, 0, bmp.width, 0, 0, bmp.width, bmp.height)
        return px to IntArray(px.size) { val c = px[it]; ((c shr 16 and 255) * 299 + (c shr 8 and 255) * 587 + (c and 255) * 114) / 1000 }
    }

    /** Same idea as the desktop clean-up, kept light for the phone: levels from the 0.5/99.5 percentiles and a 3x3 unsharp mask. */
    fun clean(src: Bitmap): Bitmap {
        val w = src.width; val h = src.height
        val (px, l) = lum(src)
        val hist = IntArray(256); l.forEach { hist[it]++ }
        fun pct(p: Double): Int { var acc = 0; val target = (l.size * p).toInt(); for (i in 0..255) { acc += hist[i]; if (acc >= target) return i }; return 255 }
        val lo = pct(0.005); val hi = pct(0.995)
        if (hi - lo < 20) return src
        val k = 255f / (hi - lo)
        val out = IntArray(px.size)
        for (y in 0 until h) for (x in 0 until w) {
            val i = y * w + x
            var sum = 0; var n = 0
            for (dy in -1..1) for (dx in -1..1) { val xx = x + dx; val yy = y + dy; if (xx in 0 until w && yy in 0 until h) { sum += l[yy * w + xx]; n++ } }
            val blur = sum.toFloat() / n
            val c = px[i]
            fun ch(v: Int): Int { val lev = (v - lo) * k; val sharp = lev * 1.5f - ((blur - lo) * k) * 0.5f; return sharp.roundToInt().coerceIn(0, 255) }
            out[i] = (0xFF shl 24) or (ch(c shr 16 and 255) shl 16) or (ch(c shr 8 and 255) shl 8) or ch(c and 255)
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    /** Otsu threshold; ink is the minority class (works for dark-on-light and light-on-dark plates). */
    fun inkMask(bmp: Bitmap): BooleanArray {
        val (_, l) = lum(bmp)
        val hist = IntArray(256); l.forEach { hist[it]++ }
        val total = l.size; var sumAll = 0.0; for (i in 0..255) sumAll += i * hist[i].toDouble()
        var sumB = 0.0; var wB = 0; var best = 0.0; var t = 128
        for (i in 0..255) { wB += hist[i]; if (wB == 0) continue; val wF = total - wB; if (wF == 0) break
            sumB += i * hist[i].toDouble(); val mB = sumB / wB; val mF = (sumAll - sumB) / wF; val v = wB.toDouble() * wF * (mB - mF) * (mB - mF); if (v > best) { best = v; t = i } }
        val dark = BooleanArray(l.size) { l[it] <= t }
        val darkCount = dark.count { it }
        return if (darkCount <= l.size / 2) dark else BooleanArray(l.size) { !dark[it] }
    }

    fun scaled(bmp: Bitmap, maxSide: Int): Bitmap {
        val s = maxSide.toFloat() / max(bmp.width, bmp.height)
        return if (s >= 1f) bmp else Bitmap.createScaledBitmap(bmp, max(1, (bmp.width * s).toInt()), max(1, (bmp.height * s).toInt()), true)
    }

    // ---------- vector trace (marching squares + Douglas-Peucker) ----------
    data class Trace(val w: Int, val h: Int, val loops: List<List<Pair<Float, Float>>>)

    fun trace(bmp: Bitmap, maxSide: Int = 1000, eps: Float = 0.7f): Trace {
        val b = scaled(bmp, maxSide); val w = b.width; val h = b.height
        val m = inkMask(b)
        fun ink(x: Int, y: Int) = x in 0 until w && y in 0 until h && m[y * w + x]
        // edges keyed by half-integer grid points (x2,y2 in doubled coords)
        val next = HashMap<Long, Long>()
        fun key(x2: Int, y2: Int) = (x2.toLong() shl 32) or (y2.toLong() and 0xffffffffL)
        // Walk cell corners; for each pixel boundary between ink and paper, add a directed edge keeping ink on the left
        for (y in -1 until h) for (x in -1 until w) {
            val a = ink(x, y); val r = ink(x + 1, y); val d = ink(x, y + 1)
            if (a != r) { // vertical boundary between (x,y) and (x+1,y): line at x+1, from y to y+1
                val top = key(2 * (x + 1), 2 * y); val bot = key(2 * (x + 1), 2 * (y + 1))
                if (a) next[bot] = top else next[top] = bot
            }
            if (a != d) { // horizontal boundary at y+1 from x to x+1
                val l = key(2 * x, 2 * (y + 1)); val rr = key(2 * (x + 1), 2 * (y + 1))
                if (a) next[l] = rr else next[rr] = l
            }
        }
        val loops = ArrayList<List<Pair<Float, Float>>>()
        val seen = HashSet<Long>()
        for (start in next.keys) {
            if (start in seen) continue
            val pts = ArrayList<Pair<Float, Float>>(); var k = start; var guard = 0
            while (k !in seen && guard++ < 2_000_000) { seen += k; pts += ((k shr 32).toInt() / 2f) to ((k and 0xffffffffL).toInt() / 2f); k = next[k] ?: break }
            if (pts.size >= 4) loops += simplify(pts, eps)
        }
        return Trace(w, h, loops.filter { it.size >= 3 })
    }

    private fun simplify(p: List<Pair<Float, Float>>, eps: Float): List<Pair<Float, Float>> {
        if (p.size < 4) return p
        val keep = BooleanArray(p.size); keep[0] = true; keep[p.size - 1] = true
        val stack = ArrayDeque<Pair<Int, Int>>(); stack += 0 to p.size - 1
        while (stack.isNotEmpty()) {
            val (a, b) = stack.removeLast(); var idx = -1; var dmax = 0f
            val (ax, ay) = p[a]; val (bx, by) = p[b]; val dx = bx - ax; val dy = by - ay; val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1e-6f)
            for (i in a + 1 until b) { val (x, y) = p[i]; val d = abs(dy * x - dx * y + bx * ay - by * ax) / len; if (d > dmax) { dmax = d; idx = i } }
            if (dmax > eps && idx > 0) { keep[idx] = true; stack += a to idx; stack += idx to b }
        }
        return p.filterIndexed { i, _ -> keep[i] }
    }

    fun svg(t: Trace, title: String, source: String, ink: String = "#1a1410"): String = buildString {
        append("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 ${t.w} ${t.h}\" width=\"${t.w}\" height=\"${t.h}\">\n")
        append("<title>").append(esc(title)).append("</title>\n<desc>").append(esc("Traced from the ink of $source. Vector trace of the scan; check against the original before use.")).append("</desc>\n")
        append("<rect width=\"100%\" height=\"100%\" fill=\"#ffffff\"/>\n<path fill=\"$ink\" fill-rule=\"evenodd\" d=\"")
        t.loops.forEach { loop -> loop.forEachIndexed { i, (x, y) -> append(if (i == 0) "M" else "L").append(fmt(x)).append(' ').append(fmt(y)) }; append('Z') }
        append("\"/>\n</svg>\n")
    }
    private fun fmt(v: Float) = if (v == v.toInt().toFloat()) v.toInt().toString() else "%.1f".format(java.util.Locale.US, v)
    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    // ---------- relief (binary STL) ----------
    /** Heightfield plaque: base [baseMm] thick, ink raised by [reliefMm], [widthMm] wide. Grid at most [grid] cells on the long side. */
    fun stl(bmp: Bitmap, widthMm: Float = 60f, baseMm: Float = 2f, reliefMm: Float = 1.2f, grid: Int = 260): ByteArray {
        val b = scaled(bmp, grid); val w = b.width; val h = b.height
        val m = inkMask(b)
        // soften the ink edge a little so the relief prints cleanly
        val z = FloatArray(w * h) { i -> val x = i % w; val y = i / w; var s = 0; var n = 0
            for (dy in -1..1) for (dx in -1..1) { val xx = x + dx; val yy = y + dy; if (xx in 0 until w && yy in 0 until h) { if (m[yy * w + xx]) s++; n++ } }
            baseMm + reliefMm * s / n }
        val cell = widthMm / (w - 1).coerceAtLeast(1)
        val tris = ArrayList<FloatArray>()
        fun P(x: Int, y: Int, top: Boolean) = floatArrayOf(x * cell, (h - 1 - y) * cell, if (top) z[y * w + x] else 0f)
        fun tri(a: FloatArray, b2: FloatArray, c: FloatArray) { tris += floatArrayOf(*a, *b2, *c) }
        for (y in 0 until h - 1) for (x in 0 until w - 1) {
            val a = P(x, y, true); val b2 = P(x + 1, y, true); val c = P(x + 1, y + 1, true); val d = P(x, y + 1, true)
            tri(a, d, b2); tri(b2, d, c) // top, normals up (counter-clockwise seen from +z with y flipped)
        }
        // bottom
        tri(P(0, 0, false), P(w - 1, 0, false), P(w - 1, h - 1, false)); tri(P(0, 0, false), P(w - 1, h - 1, false), P(0, h - 1, false))
        // walls
        for (x in 0 until w - 1) { // top edge y=0 and bottom edge y=h-1
            tri(P(x, 0, false), P(x, 0, true), P(x + 1, 0, true)); tri(P(x, 0, false), P(x + 1, 0, true), P(x + 1, 0, false))
            tri(P(x, h - 1, false), P(x + 1, h - 1, true), P(x, h - 1, true)); tri(P(x, h - 1, false), P(x + 1, h - 1, false), P(x + 1, h - 1, true))
        }
        for (y in 0 until h - 1) {
            tri(P(0, y, false), P(0, y + 1, true), P(0, y, true)); tri(P(0, y, false), P(0, y + 1, false), P(0, y + 1, true))
            tri(P(w - 1, y, false), P(w - 1, y, true), P(w - 1, y + 1, true)); tri(P(w - 1, y, false), P(w - 1, y + 1, true), P(w - 1, y + 1, false))
        }
        val buf = ByteBuffer.allocate(84 + tris.size * 50).order(ByteOrder.LITTLE_ENDIAN)
        val header = "Magus relief plaque, ${widthMm.toInt()} mm".toByteArray().copyOf(80); buf.put(header); buf.putInt(tris.size)
        for (t in tris) {
            val ux = t[3] - t[0]; val uy = t[4] - t[1]; val uz = t[5] - t[2]; val vx = t[6] - t[0]; val vy = t[7] - t[1]; val vz = t[8] - t[2]
            var nx = uy * vz - uz * vy; var ny = uz * vx - ux * vz; var nz = ux * vy - uy * vx; val nl = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-9f)
            nx /= nl; ny /= nl; nz /= nl
            buf.putFloat(nx); buf.putFloat(ny); buf.putFloat(nz); t.forEach { buf.putFloat(it) }; buf.putShort(0)
        }
        return buf.array()
    }

    // ---------- exports ----------
    private fun outFile(ctx: Context, name: String): File { val d = File(ctx.cacheDir, "figure_exports").apply { mkdirs() }; return File(d, name.replace(Regex("[^A-Za-z0-9._ -]"), "_")) }
    fun authority(ctx: Context) = ctx.packageName + ".figshare"

    fun share(ctx: Context, f: File, mime: String, subject: String) {
        val uri = FileProvider.getUriForFile(ctx, authority(ctx), f)
        val i = Intent(Intent.ACTION_SEND).apply { type = mime; putExtra(Intent.EXTRA_STREAM, uri); putExtra(Intent.EXTRA_SUBJECT, subject); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        android.os.Handler(android.os.Looper.getMainLooper()).post { ctx.startActivity(Intent.createChooser(i, "Send $subject").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    fun png(ctx: Context, bmp: Bitmap, name: String): File = outFile(ctx, "$name.png").also { f -> FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) } }

    /** Print-ready PDF: A4 or Letter, the figure as large as fits with 15 mm margins at full resolution, caption and source under it. */
    fun pdf(ctx: Context, bmp: Bitmap, name: String, caption: String, source: String, letter: Boolean = true): File {
        val (pw, ph) = if (letter) 612 to 792 else 595 to 842
        val doc = PdfDocument(); val page = doc.startPage(PdfDocument.PageInfo.Builder(pw, ph, 1).create()); val c: Canvas = page.canvas
        val margin = 42.5f; val textH = 60f
        val boxW = pw - 2 * margin; val boxH = ph - 2 * margin - textH
        val s = min(boxW / bmp.width, boxH / bmp.height); val dw = bmp.width * s; val dh = bmp.height * s
        val left = (pw - dw) / 2; val top = margin
        c.drawBitmap(bmp, null, android.graphics.RectF(left, top, left + dw, top + dh), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 11f; color = android.graphics.Color.BLACK }
        val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 8.5f; color = android.graphics.Color.DKGRAY }
        c.drawText(caption.take(110), margin, top + dh + 22f, tp)
        c.drawText(source.take(140), margin, top + dh + 38f, sp)
        c.drawText("Printed at %.0f dpi equivalent".format(bmp.width / (dw / 72f)), margin, top + dh + 51f, sp)
        doc.finishPage(page)
        val f = outFile(ctx, "$name.pdf"); FileOutputStream(f).use { doc.writeTo(it) }; doc.close(); return f
    }

    /** The largest side, in millimetres, a figure can have on the page and still leave room for its caption. */
    const val TRUE_MOST_MM = 180
    /** Where a figure of [sideMm] on its longer side falls on an A4 page, in points: left, top, width, height. Pure, so it can be checked without a phone. */
    fun trueBox(w: Int, h: Int, sideMm: Int): FloatArray { val pt = 72f / 25.4f; val long = sideMm.coerceIn(5, TRUE_MOST_MM) * pt; val dw = if (w >= h) long else long * w / h; val dh = if (h >= w) long else long * h / w
        return floatArrayOf((595 - dw) / 2, 110f, dw, dh) }
    /** The engraving bench: any figure on an A4 page at a true measure (its longer side [sideMm] millimetres), with a 50 mm rule printed under it to check the printer. */
    fun pdfTrue(ctx: Context, bmp: Bitmap, name: String, sideMm: Int, caption: String, source: String): File {
        val doc = PdfDocument(); val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create()); drawTrue(page.canvas, bmp, sideMm, caption, source); doc.finishPage(page)
        val f = outFile(ctx, "${name}_${sideMm}mm.pdf"); FileOutputStream(f).use { doc.writeTo(it) }; doc.close(); return f }
    fun drawTrue(c: Canvas, bmp: Bitmap, sideMm: Int, caption: String, source: String) { val b = trueBox(bmp.width, bmp.height, sideMm); val pt = 72f / 25.4f
        c.drawBitmap(bmp, null, android.graphics.RectF(b[0], b[1], b[0] + b[2], b[1] + b[3]), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 11f; color = android.graphics.Color.BLACK }; val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 8.5f; color = android.graphics.Color.DKGRAY }
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 0.7f; color = android.graphics.Color.BLACK }
        var y = b[1] + b[3] + 24f; c.drawText(caption.take(110), 42.5f, y, tp); y += 15f; if (source.isNotBlank()) { c.drawText(source.take(140), 42.5f, y, sp); y += 13f }
        c.drawText("Longer side ${sideMm.coerceIn(5, TRUE_MOST_MM)} mm. Print at 100 per cent (no fit to page). The rule below is 50 mm: measure it before you cut or engrave.", 42.5f, y, sp); y += 16f
        c.drawLine(42.5f, y, 42.5f + 50 * pt, y, line); for (i in 0..5) c.drawLine(42.5f + i * 10 * pt, y - 4f, 42.5f + i * 10 * pt, y + 4f, line) }

    fun svgFile(ctx: Context, bmp: Bitmap, name: String, title: String, source: String): File =
        outFile(ctx, "$name.svg").also { it.writeText(svg(trace(bmp), title, source)) }

    fun stlFile(ctx: Context, bmp: Bitmap, name: String, widthMm: Float): File =
        outFile(ctx, "$name.stl").also { it.writeBytes(stl(bmp, widthMm)) }

    /** Night plate: ink becomes the accent colour on deep night (for wallpapers and dark screens). */
    fun nightPlate(bmp: Bitmap, accent: Int): Bitmap {
        val m = inkMask(bmp); val w = bmp.width; val h = bmp.height
        val (_, l) = lum(bmp)
        val inkDark = run { var s = 0L; var n = 0; l.forEachIndexed { i, v -> if (m[i]) { s += v; n++ } }; n > 0 && s / n < 128 }
        val ar = accent shr 16 and 255; val ag = accent shr 8 and 255; val ab = accent and 255
        val out = IntArray(w * h) { i -> val v = if (inkDark) 255 - l[i] else l[i]; val a = v / 255f
            (0xFF shl 24) or ((8 + (ar - 8) * a).toInt() shl 16) or ((6 + (ag - 6) * a).toInt() shl 8) or (20 + (ab - 20) * a).toInt() }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    /** Sets the figure, centred on night, as home and/or lock wallpaper. */
    fun setWallpaper(ctx: Context, bmp: Bitmap, accent: Int, night: Boolean, which: Int) {
        val dm = ctx.resources.displayMetrics; val W = dm.widthPixels; val H = dm.heightPixels
        val src = if (night) nightPlate(bmp, accent) else bmp
        val out = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888); val c = Canvas(out)
        c.drawColor(if (night) 0xFF080614.toInt() else 0xFFF4EEDC.toInt())
        val s = min(W * 0.82f / src.width, H * 0.6f / src.height); val dw = src.width * s; val dh = src.height * s
        c.drawBitmap(src, null, android.graphics.RectF((W - dw) / 2, (H - dh) / 2, (W + dw) / 2, (H + dh) / 2), Paint(Paint.FILTER_BITMAP_FLAG))
        WallpaperManager.getInstance(ctx).setBitmap(out, null, true, which)
    }

    /** How much of a traced stroke set lies on the figure's ink (dilated 2 px): 0..1. */
    fun traceScore(bmp: Bitmap, strokes: List<List<Pair<Float, Float>>>): Float {
        val b = scaled(bmp, 600); val w = b.width; val h = b.height; val m = inkMask(b)
        val pts = strokes.flatten(); if (pts.isEmpty()) return 0f
        var hit = 0
        pts.forEach { (fx, fy) -> val x = (fx * w).toInt(); val y = (fy * h).toInt(); var on = false
            for (dy in -2..2) for (dx in -2..2) { val xx = x + dx; val yy = y + dy; if (xx in 0 until w && yy in 0 until h && m[yy * w + xx]) on = true }
            if (on) hit++ }
        return hit.toFloat() / pts.size
    }
}
