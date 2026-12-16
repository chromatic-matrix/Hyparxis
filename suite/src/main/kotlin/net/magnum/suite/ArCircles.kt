package net.magnum.suite

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The grimoires' own circles, redrawn for the floor from their printed plates and texts. East is the top of every picture, and the
 * quarters run East, South, West, North clockwise, as both plates print them. Words are written with their tops outward, so the
 * operator standing in the centre and facing outward reads them upright.
 *
 * GOETIA. Mathers and Crowley, The Goetia (1904): frontispiece Figures 153 and 154, the chapters "The Magical Circle" and "The Magical
 * Triangle of Solomon", and Mathers's note on the serpent. The plate writes the names along the serpent in Hebrew, too small in the
 * owner's copy to be read letter by letter, so they are written here "in English letters" exactly as that note gives them, which is why
 * the coil runs the way English reads (clockwise from the head in the East) where the plate's Hebrew runs the other way. Four slips of
 * the owner's e-text are corrected: Ha-Qadehs to Ha-Qadesh, lah to Iah, Eolhim to Elohim, lesod to Iesod. Colours are the book's.
 *
 * KEY OF SOLOMON. Mathers, The Key of Solomon (1889), Book I chapter III "The Construction of the Circle" and Figure 2. The Hebrew is
 * the plate's, which agrees with the text's IHVH, AHIH, ALIVN, ALH and AL, IH, AGLA, ADNI. The text also asks for "the Name
 * Tetragrammaton" between the two squares "as is shown in the plate"; the owner's plate does not show it, so it is not drawn. The Key
 * strikes its circle with a nine-foot cord; this follows the plate's proportions at whatever size is chosen.
 */
object ArCircles {
    val GOETIA_SETS = listOf(
        "Ehyeh Kether Metatron Chaioth Ha-Qadesh Rashith Ha-Galgalim S.P.M.", "Iah Chokmah Ratziel Auphanim Masloth S.S.F",
        "Iehovah Elohim Binah Tzaphquiel Aralim Shabbathai S. of Saturn", "El Chesed Tzadquiel Chaschmalim Tzedeq S. of Jupiter",
        "Elohim Gibor Geburah Kamael Seraphim Madim S. of Mars", "Iehovah Eloah Va-Daath Tiphereth Raphael Malakim Shemesh S. of the Sun",
        "Iehovah Tzabaoth Netzach Haniel Elohim Nogah S. of Venus", "Elohim Tzabaoth Hod Michael Beni Elohim Kokav S. of Mercury",
        "Shaddai El Chai Iesod Gabriel Cherubim Levanah S. of the Moon")
    /** How much wider than the circle itself each picture is (pentagrams and censers stand outside the circle). */
    const val GOETIA_EXTENT = 1.52f; const val KEY_EXTENT = 2.3f; const val TRIANGLE_EXTENT = 1.5f

    private const val BLACK = 0xFF000000.toInt(); private const val YELLOW = 0xFFF5C400.toInt(); private const val RED = 0xFFC62828.toInt()
    private const val BLUE = 0xFF1E5AA8.toInt(); private const val GREEN = 0xFF1B5E20.toInt(); private const val PAPER = 0xE6F6EFDC.toInt()
    private val SERIF: Typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    private fun fill(col: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col; style = Paint.Style.FILL }
    private fun line(col: Int, w: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col; style = Paint.Style.STROKE; strokeWidth = w; strokeJoin = Paint.Join.ROUND }
    private fun text(col: Int, size: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col; textSize = size; typeface = SERIF; textAlign = Paint.Align.CENTER }
    private fun poly(pts: List<Pair<Float, Float>>) = Path().apply { pts.forEachIndexed { i, p -> if (i == 0) moveTo(p.first, p.second) else lineTo(p.first, p.second) }; close() }
    /** Point at [r] from (cx, cy) on bearing [deg] (clockwise from the top). */
    private fun pt(cx: Float, cy: Float, r: Float, deg: Double): Pair<Float, Float> { val a = deg * PI / 180; return (cx + r * sin(a).toFloat()) to (cy - r * cos(a).toFloat()) }
    /** Draws with the canvas turned so that "straight up from the centre" is bearing [deg]: what is drawn has its top outward there. */
    private inline fun Canvas.at(deg: Float, cx: Float, cy: Float, block: () -> Unit) { save(); rotate(deg, cx, cy); block(); restore() }
    private fun Canvas.word(s: String, x: Float, y: Float, p: Paint) = drawText(s, x, y - (p.ascent() + p.descent()) / 2, p)
    /** A T-shaped cross, top at the top. */
    private fun Canvas.tau(x: Float, y: Float, s: Float, p: Paint) { drawRect(x - s / 2, y - s / 2, x + s / 2, y - s / 4, p); drawRect(x - s / 8, y - s / 4, x + s / 8, y + s / 2, p) }
    private fun Canvas.maltese(x: Float, y: Float, s: Float, p: Paint) { for (k in 0 until 4) { save(); rotate(90f * k, x, y); drawPath(poly(listOf(x to y, (x - s / 2) to (y - s), (x + s / 2) to (y - s))), p); restore() } }

    /** Figure 153: the circle, nine feet across in the book. The picture is [GOETIA_EXTENT] times the circle's width. */
    fun goetiaCircle(px: Int = 3072): Bitmap {
        val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888); val c = Canvas(bmp); val cx = px / 2f; val cy = px / 2f; val r = px / 2f / GOETIA_EXTENT
        val ink = line(BLACK, r * 0.006f); val black = fill(BLACK)
        // the band where the serpent lies, bright deep yellow; the ground within, left as paper
        c.drawCircle(cx, cy, r, fill(YELLOW)); c.drawCircle(cx, cy, 0.70f * r, fill(PAPER))
        c.drawCircle(cx, cy, r, ink); c.drawCircle(cx, cy, 0.975f * r, ink); c.drawCircle(cx, cy, 0.70f * r, ink)
        // the serpent: three coils inward from the head in the East, the nine sets of names along the body, a cross closing each set
        val cross = if (text(BLACK, 10f).hasGlyph("✠")) "✠" else "+"
        val words = " $cross " + GOETIA_SETS.joinToString(" $cross ") + " $cross"
        val r0 = 0.94f * r; val r1 = 0.735f * r; val turns = 3f; val lane = (r0 - r1) / turns
        val tp = text(BLACK, lane * 0.62f).apply { textAlign = Paint.Align.LEFT }
        val length = 2 * PI.toFloat() * turns * (r0 + r1) / 2 * 0.985f; val gap = ((length - tp.measureText(words)) / words.length).coerceAtLeast(0f)
        val body = Path(); var first = true
        for (i in 0..(turns * 360).toInt() step 2) { val rr = r0 - (r0 - r1) * i / (turns * 360f); val (x, y) = pt(cx, cy, rr + lane * 0.46f, i.toDouble()); if (first) { body.moveTo(x, y); first = false } else body.lineTo(x, y) }
        c.drawPath(body, line(BLACK, r * 0.004f))
        var theta = 2.0; var s = 0f                                                  // degrees round, arc length run
        for (ch in words) { val rr = r0 - (r0 - r1) * (s / length); val w = tp.measureText(ch.toString())
            c.at(theta.toFloat(), cx, cy) { c.drawText(ch.toString(), cx, cy - rr + lane * 0.2f, tp) }
            val step = w + gap; theta += Math.toDegrees((step / rr).toDouble()); s += step }
        pt(cx, cy, r0 + lane * 0.05f, -1.5).let { (hx, hy) -> c.drawOval(hx - lane * 0.55f, hy - lane * 0.32f, hx + lane * 0.35f, hy + lane * 0.32f, black); c.drawCircle(hx - lane * 0.2f, hy - lane * 0.08f, lane * 0.07f, fill(YELLOW)) }
        // the square in the centre, red, where the Master stands; a cross at each of its corners
        val q = (0..3).map { pt(cx, cy, 0.20f * r, 90.0 * it) }; c.drawPath(poly(q), fill(RED)); c.drawPath(poly(q), ink)
        c.at(-90f, cx, cy) { c.word("Master", cx, cy, text(BLACK, r * 0.07f)) }
        for (k in 0..3) pt(cx, cy, 0.255f * r, 90.0 * k).let { (x, y) -> c.maltese(x, y, r * 0.028f, black) }
        // the four hexagrams: A D O N A I in the outer triangles (yellow), the T cross in the centre (blue)
        val hr = 0.185f * r
        for (k in 0..3) c.at(90f * k, cx, cy) { val hy = cy - 0.47f * r
            val up = (0..2).map { pt(cx, hy, hr, 120.0 * it) }; val down = (0..2).map { pt(cx, hy, hr, 60.0 + 120.0 * it) }
            c.drawPath(poly(up), fill(YELLOW)); c.drawPath(poly(down), fill(YELLOW)); c.drawPath(poly((0..5).map { pt(cx, hy, hr * 0.577f, 30.0 + 60.0 * it) }), fill(BLUE))
            c.drawPath(poly(up), ink); c.drawPath(poly(down), ink); c.tau(cx, hy, hr * 0.5f, black)
            "ADONAI".forEachIndexed { i, ch -> pt(cx, hy, hr * 0.76f, 60.0 * i).let { (x, y) -> c.word(ch.toString(), x, y, text(BLACK, hr * 0.26f)) } }
            if (k == 0) { c.word("AL-", cx - 0.30f * r, hy, text(BLACK, r * 0.075f)); c.word("-PHA", cx + 0.31f * r, hy, text(BLACK, r * 0.075f)) }
            if (k == 2) { c.word("OME-", cx - 0.31f * r, hy, text(BLACK, r * 0.075f)); c.word("-GA", cx + 0.30f * r, hy, text(BLACK, r * 0.075f)) } }
        // the four pentagrams outside the circle, between the quarters: Te tra gram ma ton in the points (yellow), the T cross in the centre (red); a candle stands at each
        val pr = 0.19f * r
        for (k in 0..3) c.at(45f + 90f * k, cx, cy) { val py = cy - 1.30f * r; val star = (0..4).map { pt(cx, py, pr, 144.0 * it) }
            c.drawPath(poly(star).apply { fillType = Path.FillType.WINDING }, fill(YELLOW)); c.drawPath(poly((0..4).map { pt(cx, py, pr * 0.382f, 36.0 + 72.0 * it) }), fill(RED)); c.drawPath(poly(star), ink)
            c.tau(cx, py, pr * 0.36f, black)
            listOf("Te", "tra", "gram", "ma", "ton").forEachIndexed { i, sy -> pt(cx, py, pr * 0.66f, 72.0 * i).let { (x, y) -> c.word(sy, x, y, text(BLACK, pr * 0.17f)) } }
            c.word("Candle", cx, py + pr * 1.2f, text(BLACK, r * 0.05f)) }
        listOf("EAST", "SOUTH", "WEST", "NORTH").forEachIndexed { k, w -> c.at(90f * k, cx, cy) { c.word(w, cx, cy - 1.07f * r, text(0xFFF6EFDC.toInt(), r * 0.07f).apply { setShadowLayer(r * 0.02f, 0f, 0f, BLACK) }) } }
        return bmp
    }

    /** Figure 154: the triangle, three feet across in the book, its apex at the top. The picture is [TRIANGLE_EXTENT] times the triangle's width, the triangle's centre in the middle. */
    fun goetiaTriangle(px: Int = 1024): Bitmap {
        val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888); val c = Canvas(bmp); val cx = px / 2f; val cy = px / 2f; val side = px / TRIANGLE_EXTENT; val rr = side / 1.7320508f
        val tri = (0..2).map { pt(cx, cy, rr, 120.0 * it) }; c.drawPath(poly(tri), fill(PAPER)); c.drawPath(poly(tri), line(BLACK, side * 0.012f))
        c.drawCircle(cx, cy, side * 0.22f, fill(GREEN)); c.drawCircle(cx, cy, side * 0.22f, line(BLACK, side * 0.008f))
        val mi = text(BLACK, side * 0.085f); listOf("CHA" to 0.0, "EL" to 120.0, "MI" to 240.0).forEach { (w, b) -> pt(cx, cy, rr * 0.66f, b).let { (x, y) -> c.word(w, x, y, mi) } }
        val red = text(RED, side * 0.095f).apply { setShadowLayer(side * 0.012f, 0f, 0f, 0xFFFFFFFF.toInt()) }; val out = rr / 2 + side * 0.085f
        c.at(-60f, cx, cy) { c.word("ANAPHAXETON", cx, cy - out, red) }       // up the left side, tops outward
        c.at(60f, cx, cy) { c.word("TETRAGRAMMATON", cx, cy - out, red.apply { textSize = side * 0.082f }) }   // down the right side
        c.word("PRIMEUMATON", cx, cy + out, red.apply { textSize = side * 0.095f })                             // beneath the base, upright as the plate has it
        return bmp
    }

    /** Figure 2 of the Key: the circle for operations of the Art. The picture is [KEY_EXTENT] times the outer ring's width. */
    fun keyOfSolomonCircle(px: Int = 3072): Bitmap {
        val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888); val c = Canvas(bmp); val cx = px / 2f; val cy = px / 2f; val r = px / 2f / KEY_EXTENT
        val gold = 0xFFE2BD55.toInt(); val cream = 0xFFF6EFDC.toInt(); val ground = fill(0xE60A0A14.toInt()); val ink = line(gold, r * 0.012f)
        val v = 1.77f * r; val cen = (0..3).map { pt(cx, cy, v, 90.0 * it) }
        cen.forEach { (x, y) -> c.drawCircle(x, y, 0.46f * r, ground) }; c.drawCircle(cx, cy, r, ground)
        c.drawPath(poly((0..3).map { pt(cx, cy, 1.4142f * r, 90.0 * it) }), ink); c.drawPath(poly(cen), ink)                // the two squares, angles to the quarters
        cen.forEach { (x, y) -> c.drawCircle(x, y, 0.46f * r, ground); c.drawCircle(x, y, 0.46f * r, ink); c.drawCircle(x, y, 0.35f * r, ink) }
        c.drawCircle(cx, cy, r, ground); listOf(1f, 0.975f, 0.80f, 0.56f).forEach { c.drawCircle(cx, cy, it * r, ink) }
        val heb = text(cream, r * 0.13f); val small = text(cream, r * 0.075f); val tau = text(gold, r * 0.15f); val thin = line(gold, r * 0.014f)
        listOf("East", "South", "West", "North").forEachIndexed { k, w -> c.at(90f * k, cx, cy) { c.word(w, cx, cy - 0.47f * r, small); c.word("ת", cx, cy - 0.68f * r, tau) } }
        for (k in 0..3) pt(cx, cy, 0.68f * r, 45.0 + 90.0 * k).let { (x, y) -> val d = r * 0.045f; c.drawLine(x - d, y - d, x + d, y + d, thin); c.drawLine(x - d, y + d, x + d, y - d, thin) }
        listOf("יהוה", "אהיה", "אליון", "אלה").forEachIndexed { k, n -> c.at(45f + 90f * k, cx, cy) { c.word(n, cx, cy - 0.89f * r, heb) } }   // E-S, S-W, W-N, N-E
        // the four "hexagonal pentacles" at the quarters, in the four shapes the plate gives them (drawn as the plate shows them, East at the top)
        val h = r * 0.075f; val bandR = 0.89f * r
        pt(cx, cy, bandR, 0.0).let { (x, y) -> for (dx in listOf(-h * 0.35f, h * 0.35f)) c.drawPath(poly(listOf((x + dx - h * 0.6f) to (y - h), (x + dx - h * 0.6f) to (y + h), (x + dx + h * 0.9f) to y)), thin) }
        pt(cx, cy, bandR, 90.0).let { (x, y) -> c.drawPath(poly((0..2).map { pt(x, y, h * 1.15f, 120.0 * it) }), thin); c.drawPath(poly((0..2).map { pt(x, y, h * 1.15f, 60.0 + 120.0 * it) }), thin) }
        pt(cx, cy, bandR, 180.0).let { (x, y) -> c.drawPath(poly(listOf((x - h) to (y - h * 1.1f), (x + h) to (y - h * 1.1f), x to y)), thin); c.drawPath(poly(listOf((x - h) to (y + h * 1.1f), (x + h) to (y + h * 1.1f), x to y)), thin) }
        pt(cx, cy, bandR, 270.0).let { (x, y) -> c.drawPath(poly(listOf((x - h) to y, x to (y - h * 1.2f), (x + h) to y, x to (y + h * 1.2f))), thin); c.drawLine(x - h, y, x + h, y, thin) }
        listOf("אל", "אגלא", "יה", "אדני").forEachIndexed { k, n -> c.at(90f * k, cx, cy) { c.word(n, cx, cy - v - 0.08f * r, heb); c.word("Censer", cx, cy - v + 0.12f * r, small) } }   // East, South, West, North
        return bmp
    }
}


/** Circles beyond the built-in five: every version of the owner's Nova Genesis cloth (assets ar/ng) and plates cut from old printed books (assets ar/plates, with a manifest that names book, year and page). */
internal data class ExtraCircle(val key: String, val title: String, val file: String, val source: String, val note: String, val turn: Float = 0f)
internal object ArExtra {
    @Volatile private var cached: List<ExtraCircle>? = null
    fun list(ctx: android.content.Context): List<ExtraCircle> = cached ?: run {
        val out = ArrayList<ExtraCircle>()
        runCatching { (ctx.assets.list("ar/ng") ?: emptyArray()).filter { it.endsWith(".webp") }.sorted().forEach { f -> val n = f.removeSuffix(".webp")
            out += ExtraCircle("ng:$n", "Nova Genesis ${n.removePrefix("NG-00").trimStart('0')} (yours)", "ar/ng/$f", "Your own design, $n, from your Drive", "") } }
        runCatching { val a = org.json.JSONArray(ctx.assets.open("ar/plates/manifest.json").bufferedReader().use { it.readText() })
            for (i in 0 until a.length()) { val o = a.getJSONObject(i); val id = o.getString("id")
                out += ExtraCircle("plate:$id", o.optString("title", id), "ar/plates/$id.webp", o.optString("source"), listOf(o.optString("tradition"), o.optString("note"), o.optString("east").let { e -> when { e.startsWith("top") -> "East is marked at the top of the plate and is laid to the East"; e.startsWith("North is the top") -> "The plate prints North at the top; it is turned here so its East lies to the East"; else -> "The source does not say which side faces East; the top of the plate is laid to the East" } }).filter { it.isNotBlank() && it != "null" }.joinToString(". "), if (o.optString("east").startsWith("North is the top")) -90f else 0f) } }
        out.also { cached = it } }
    /** The plate as a bitmap, turned when its printed top is not East. */
    fun load(ctx: android.content.Context, e: ExtraCircle): android.graphics.Bitmap? = asset(ctx, e.file, 2048)?.let { b -> if (e.turn == 0f) b else android.graphics.Bitmap.createBitmap(b, 0, 0, b.width, b.height, android.graphics.Matrix().apply { postRotate(e.turn) }, true) }
    fun find(ctx: android.content.Context, key: String): ExtraCircle? = if (key.startsWith("ng:") || key.startsWith("plate:")) list(ctx).firstOrNull { it.key == key } else null
}
