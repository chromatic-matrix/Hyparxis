package net.magnum.suite

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream

/**
 * PDF exports of a plate, drawn by the same renderer as the preview straight onto the PDF page's canvas (vector lines and real text):
 * one page at the true printed size, or tiles on A4 / US Letter that share a 10 mm strip, with crop marks, a label on every
 * sheet and an assembly map first. Sizes in PDF points (1/72 inch).
 */
object PlateExport {
    /** Draws the whole plate on a canvas of the given width and height. */
    fun interface Drawer { fun draw(c: Canvas, w: Float, h: Float) }

    fun dir(ctx: Context): File = File(ctx.cacheDir, "figure_exports").apply { mkdirs() }
    fun file(ctx: Context, name: String): File = File(dir(ctx), name.replace(Regex("[^A-Za-z0-9._ -]"), "_"))

    fun plateMm(spec: PlateSpec): Pair<Double, Double> { val w = spec.printWidthMm; return w to (if (spec.portrait) w * 1.5 else w) }

    /** One page exactly the size of the plate. */
    fun whole(out: File, spec: PlateSpec, drawer: Drawer): File {
        val (wMm, hMm) = plateMm(spec)
        val wPt = PlateTiles.pt(wMm).toFloat(); val hPt = PlateTiles.pt(hMm).toFloat()
        val doc = PdfDocument()
        try {
            val page = doc.startPage(PdfDocument.PageInfo.Builder(Math.round(wPt).coerceAtLeast(1), Math.round(hPt).coerceAtLeast(1), 1).create())
            drawer.draw(page.canvas, wPt, hPt)
            doc.finishPage(page)
            FileOutputStream(out).use { doc.writeTo(it) }
        } finally { doc.close() }
        return out
    }

    /** Tiles on paper: an assembly map, then one sheet per tile. Returns the file and the number of tile sheets. */
    fun tiled(out: File, spec: PlateSpec, title: String, drawer: Drawer): Pair<File, Int> {
        val (wMm, hMm) = plateMm(spec)
        val paper = PlateTiles.paper(spec.paper)
        val lay = PlateTiles.layout(wMm, hMm, paper)
        val sw = PlateTiles.pt(lay.sheetWMm).toFloat(); val sh = PlateTiles.pt(lay.sheetHMm).toFloat()
        val m = PlateTiles.pt(PlateTiles.MARGIN_MM).toFloat(); val mm = PlateTiles.pt(1.0).toFloat()
        val plateW = PlateTiles.pt(wMm).toFloat(); val plateH = PlateTiles.pt(hMm).toFloat()
        val small = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF000000.toInt(); textSize = 7f; typeface = Typeface.SANS_SERIF }
        val mark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF000000.toInt(); strokeWidth = 0.5f; style = Paint.Style.STROKE }
        val faint = Paint(mark).apply { color = 0xFF888888.toInt(); pathEffect = android.graphics.DashPathEffect(floatArrayOf(2f, 2f), 0f) }
        val doc = PdfDocument()
        try {
            // 1. the assembly map: the plate scaled to the sheet with the tile grid over it
            var pageNo = 1
            run {
                val page = doc.startPage(PdfDocument.PageInfo.Builder(Math.round(sw), Math.round(sh), pageNo++).create()); val c = page.canvas
                val head = 40f; val s = minOf((sw - 2 * m) / plateW, (sh - 2 * m - head) / plateH); val ox = (sw - plateW * s) / 2; val oy = m + head
                c.drawText(title.take(90), m, m + 10f, Paint(small).apply { textSize = 10f })
                c.drawText("Printed at true size: %.1f × %.1f mm (%.2f × %.2f in) on %d %s sheets (%d × %d), %s; neighbours share a %.0f mm strip.".format(java.util.Locale.ROOT,
                    wMm, hMm, wMm / 25.4, hMm / 25.4, lay.tiles.size, paper.label, lay.rows, lay.cols, if (lay.landscape) "landscape" else "portrait", PlateTiles.OVERLAP_MM), m, m + 22f, small)
                c.drawText("Print at 100% (actual size, no fit to page). Trim each sheet on its crop marks, then lay each sheet over the one to its left and above so the shared strip lines up.", m, m + 32f, small)
                c.save(); c.translate(ox, oy); c.scale(s, s); drawer.draw(c, plateW, plateH); c.restore()
                lay.tiles.forEach { t ->
                    val x = ox + PlateTiles.pt(t.xMm).toFloat() * s; val y = oy + PlateTiles.pt(t.yMm).toFloat() * s
                    val r = android.graphics.RectF(x, y, x + PlateTiles.pt(t.wMm).toFloat() * s, y + PlateTiles.pt(t.hMm).toFloat() * s)
                    c.drawRect(r, Paint(mark).apply { color = 0xFFC0392B.toInt() })
                    c.drawText("${t.row + 1}·${t.col + 1}", r.left + 2f, r.top + 8f, Paint(small).apply { color = 0xFFC0392B.toInt() })
                }
                doc.finishPage(page)
            }
            // 2. one sheet per tile
            lay.tiles.forEach { t ->
                val page = doc.startPage(PdfDocument.PageInfo.Builder(Math.round(sw), Math.round(sh), pageNo++).create()); val c = page.canvas
                val tw = PlateTiles.pt(t.wMm).toFloat(); val th = PlateTiles.pt(t.hMm).toFloat()
                c.save(); c.clipRect(m, m, m + tw, m + th); c.translate(m - PlateTiles.pt(t.xMm).toFloat(), m - PlateTiles.pt(t.yMm).toFloat())
                drawer.draw(c, plateW, plateH); c.restore()
                // crop marks: short lines in the margin on the line of each edge, clear of the picture
                val l = 6 * mm; val gap = 1.5f * mm; val x0 = m; val y0 = m; val x1 = m + tw; val y1 = m + th
                listOf(x0, x1).forEach { x -> c.drawLine(x, y0 - gap - l, x, y0 - gap, mark); c.drawLine(x, y1 + gap, x, y1 + gap + l, mark) }
                listOf(y0, y1).forEach { y -> c.drawLine(x0 - gap - l, y, x0 - gap, y, mark); c.drawLine(x1 + gap, y, x1 + gap + l, y, mark) }
                // where the next tile begins (the shared strip), dashed in the margin
                lay.tiles.firstOrNull { it.row == t.row && it.col == t.col + 1 }?.let { n -> val x = m + PlateTiles.pt(n.xMm - t.xMm).toFloat()
                    c.drawLine(x, y0 - gap - l, x, y0 - gap, faint); c.drawLine(x, y1 + gap, x, y1 + gap + l, faint) }
                lay.tiles.firstOrNull { it.col == t.col && it.row == t.row + 1 }?.let { n -> val y = m + PlateTiles.pt(n.yMm - t.yMm).toFloat()
                    c.drawLine(x0 - gap - l, y, x0 - gap, y, faint); c.drawLine(x1 + gap, y, x1 + gap + l, y, faint) }
                c.drawText("Row ${t.row + 1} of ${lay.rows}, column ${t.col + 1} of ${lay.cols} · plate %.0f–%.0f mm across, %.0f–%.0f mm down · solid marks: trim · dashed: next sheet starts".format(java.util.Locale.ROOT,
                    t.xMm, t.xMm + t.wMm, t.yMm, t.yMm + t.hMm), m, sh - m / 2.5f, small)
                doc.finishPage(page)
            }
            FileOutputStream(out).use { doc.writeTo(it) }
        } finally { doc.close() }
        return out to lay.tiles.size
    }

    /** Puts a finished file in Downloads/Hyparxis (Android 10 and later); returns where, or null when the phone is older. */
    fun toDownloads(ctx: Context, f: File, mime: String): String? {
        if (android.os.Build.VERSION.SDK_INT < 29) return null
        val values = android.content.ContentValues().apply {
            put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, f.name); put(android.provider.MediaStore.MediaColumns.MIME_TYPE, mime)
            put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, "Download/Hyparxis") }
        val uri = ctx.contentResolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
        ctx.contentResolver.openOutputStream(uri)!!.use { o -> f.inputStream().use { it.copyTo(o) } }
        return "Download/Hyparxis/${f.name}"
    }
}
