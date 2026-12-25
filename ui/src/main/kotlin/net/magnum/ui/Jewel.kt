package net.magnum.ui

import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * The jewel kit, after the owner's own remade screens (22 December 2026): glass cabochons in gold settings, enamel bars in gold channels,
 * engraved metal tabs, carved tiles for the bottom bar and leather plates with gilded corners. All of it is drawn, so it is sharp at any size
 * and every letter on it stays a real letter.
 */
object Jewel {
    /** A plate outline whose four corners are scooped inwards, as on an engraved name plate. */
    fun plaque(r: Rect, cut: Float, into: Path = Path()): Path = into.apply {
        val c = min(cut, min(r.width, r.height) / 2f)
        moveTo(r.left + c, r.top); lineTo(r.right - c, r.top)
        arcTo(Rect(r.right - c, r.top - c, r.right + c, r.top + c), 180f, -90f, false)
        lineTo(r.right, r.bottom - c); arcTo(Rect(r.right - c, r.bottom - c, r.right + c, r.bottom + c), 270f, -90f, false)
        lineTo(r.left + c, r.bottom); arcTo(Rect(r.left - c, r.bottom - c, r.left + c, r.bottom + c), 0f, -90f, false)
        lineTo(r.left, r.top + c); arcTo(Rect(r.left - c, r.top - c, r.left + c, r.top + c), 90f, -90f, false); close() }
    /** Polished gold, light falling from the top left. */
    fun gold(a: Offset, b: Offset, strength: Float = 1f): Brush = Brush.linearGradient(listOf(StyleBible.GoldSpecular, StyleBible.GoldLight, StyleBible.GoldBody, StyleBible.GoldShadow, StyleBible.GoldBody, StyleBible.GoldLight)
        .map { lerp(StyleBible.GoldShadow, it, strength) }, a, b)
    /** How bright a colour looks, 0 to 1. */
    fun light(c: Color): Float = 0.299f * c.red + 0.587f * c.green + 0.114f * c.blue
    /** The ink that can be read on [c]. */
    fun inkOn(c: Color): Color = if (light(c) > 0.5f) Color(0xFF14100A) else Color(0xFFFFF8E6)
}

/** A gold setting for a round stone: a bevelled ring with a beaded outer edge. [r] is the radius of the stone. */
fun DrawScope.goldSetting(c: Offset, r: Float, beads: Boolean = true) {
    val w = r * 0.2f; val o = r + w
    drawCircle(Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.7f), Color.Transparent), c + Offset(r * 0.1f, r * 0.18f), o * 1.32f), o * 1.32f, c + Offset(r * 0.1f, r * 0.18f))
    drawCircle(StyleBible.GoldShadow, o, c)
    drawCircle(Jewel.gold(c - Offset(o, o), c + Offset(o, o)), o - w * 0.12f, c)
    drawCircle(Color(0xFF1A1008), r + w * 0.12f, c)
    drawCircle(StyleBible.GoldLight.copy(alpha = 0.9f), r + w * 0.52f, c, style = Stroke(max(1f, w * 0.1f)))
    if (beads) { val n = 36; for (i in 0 until n) { val a = 2 * PI * i / n; val p = c + Offset((o * cos(a)).toFloat(), (o * sin(a)).toFloat())
        drawCircle(StyleBible.GoldShadow, w * 0.27f, p); drawCircle(StyleBible.GoldLight, w * 0.19f, p - Offset(w * 0.05f, w * 0.06f)) } }
}

/** The glass over a stone already painted at [c]: shade at the rim, a glow low down where light comes out again, and the window of light at the top. */
fun DrawScope.glassOver(c: Offset, r: Float, glow: Color) {
    drawCircle(Brush.radialGradient(0f to Color.Transparent, 0.62f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.62f), center = c, radius = r), r, c)
    drawCircle(Brush.radialGradient(listOf(lerp(glow, Color.White, 0.45f).copy(alpha = 0.6f), Color.Transparent), c + Offset(r * 0.18f, r * 0.5f), r * 0.72f), r * 0.985f, c)
    val top = Rect(c.x - r * 0.68f, c.y - r * 0.93f, c.x + r * 0.62f, c.y - r * 0.12f)
    drawOval(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.62f), Color.White.copy(alpha = 0.02f)), top.top, top.bottom), top.topLeft, top.size)
    drawCircle(Color.White.copy(alpha = 0.85f), r * 0.07f, c + Offset(-r * 0.42f, -r * 0.55f))
}

/** A bar of enamel in a gold channel from [a] to [b]; [enamel] paints the colour between them. */
fun DrawScope.enamelBar(a: Offset, b: Offset, w: Float, enamel: DrawScope.() -> Unit) {
    drawLine(Color.Black.copy(alpha = 0.5f), a + Offset(w * 0.12f, w * 0.28f), b + Offset(w * 0.12f, w * 0.28f), w * 1.8f)
    drawLine(StyleBible.GoldShadow, a, b, w * 1.62f)
    val d = b - a; val len = d.getDistance().coerceAtLeast(1f); val n = Offset(-d.y / len, d.x / len)
    drawLine(Brush.linearGradient(listOf(StyleBible.GoldSpecular, StyleBible.GoldBody, StyleBible.GoldLight), a - n * w, a + n * w), a, b, w * 1.46f)
    drawLine(Color(0xFF120B06), a, b, w * 1.1f)
    enamel()
    val up = if (n.y < 0 || (n.y == 0f && n.x < 0)) n else n * -1f
    drawLine(Color.White.copy(alpha = 0.34f), a + up * (w * 0.26f), b + up * (w * 0.26f), w * 0.16f)
    drawLine(Color.Black.copy(alpha = 0.3f), a - up * (w * 0.36f), b - up * (w * 0.36f), w * 0.2f)
}

/** A night of stars with thin gold star-lines, always the same for the same [seed]. */
fun DrawScope.engravedNight(seed: Int, stars: Int = 220) {
    val rnd = java.util.Random(seed.toLong()); val W = size.width; val H = size.height
    repeat(5) { val c = Offset(rnd.nextFloat() * W, rnd.nextFloat() * H); val r = W * (0.35f + rnd.nextFloat() * 0.3f)
        drawCircle(Brush.radialGradient(listOf(listOf(Color(0xFF26407A), Color(0xFF43285F), Color(0xFF1D4C62))[it % 3].copy(alpha = 0.3f), Color.Transparent), c, r), r, c) }
    val pts = List(stars) { Offset(rnd.nextFloat() * W, rnd.nextFloat() * H) }
    pts.forEachIndexed { i, p -> val s = W * (0.0009f + rnd.nextFloat() * 0.0021f); drawCircle(if (i % 5 == 0) StyleBible.GoldLight else Color.White.copy(alpha = 0.45f + rnd.nextFloat() * 0.5f), s, p)
        if (i % 23 == 0) { val l = s * 5f; drawLine(StyleBible.GoldLight.copy(alpha = 0.7f), p - Offset(l, 0f), p + Offset(l, 0f), s * 0.5f); drawLine(StyleBible.GoldLight.copy(alpha = 0.7f), p - Offset(0f, l), p + Offset(0f, l), s * 0.5f) } }
}

/** A gilded frame: two gold lines, a dark channel with studs, and a stone at each corner and the middle of each side. */
fun DrawScope.gildedFrame(w: Float, stone: Color) {
    val W = size.width; val H = size.height
    drawRect(Jewel.gold(Offset.Zero, Offset(W, H)), Offset(w / 2, w / 2), Size(W - w, H - w), style = Stroke(w))
    drawRect(Color(0xFF120C07), Offset(w / 2, w / 2), Size(W - w, H - w), style = Stroke(w * 0.5f))
    drawRect(StyleBible.GoldLight.copy(alpha = 0.8f), Offset(w * 1.35f, w * 1.35f), Size(W - w * 2.7f, H - w * 2.7f), style = Stroke(max(1f, w * 0.08f)))
    val step = w * 1.5f; val nx = ((W - 2 * w) / step).toInt().coerceAtLeast(1); val ny = ((H - 2 * w) / step).toInt().coerceAtLeast(1)
    for (i in 1 until nx) { val x = w + (W - 2 * w) * i / nx; drawCircle(StyleBible.GoldBody, w * 0.12f, Offset(x, w / 2)); drawCircle(StyleBible.GoldBody, w * 0.12f, Offset(x, H - w / 2)) }
    for (i in 1 until ny) { val y = w + (H - 2 * w) * i / ny; drawCircle(StyleBible.GoldBody, w * 0.12f, Offset(w / 2, y)); drawCircle(StyleBible.GoldBody, w * 0.12f, Offset(W - w / 2, y)) }
    val s = w * 0.42f
    for (p in listOf(Offset(w / 2, w / 2), Offset(W / 2, w / 2), Offset(W - w / 2, w / 2), Offset(w / 2, H / 2), Offset(W - w / 2, H / 2), Offset(w / 2, H - w / 2), Offset(W / 2, H - w / 2), Offset(W - w / 2, H - w / 2))) {
        goldSetting(p, s, beads = false); drawCircle(stone, s, p); glassOver(p, s, stone) }
}

/** An engraved metal tab. Chosen: lapis enamel in bright gold. Not chosen: dark bronze. The same call as Material's FilterChip, which it replaces everywhere. */
@Composable
fun FilterChip(selected: Boolean, onClick: () -> Unit, label: @Composable () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, leadingIcon: (@Composable () -> Unit)? = null) {
    val ink = if (!enabled) Ink.copy(alpha = 0.38f) else if (selected) Color(0xFFFFF6DC) else Ink
    val base = Raised; val night = Night; val dim = if (enabled) 1f else 0.45f
    Box(modifier.minimumInteractiveComponentSize().selectable(selected, enabled = enabled, role = Role.Checkbox, onClick = onClick), contentAlignment = Alignment.Center) {
        Row(Modifier.defaultMinSize(minHeight = 34.dp).drawWithCache {
            val u = 1.dp.toPx(); val outer = Jewel.plaque(Rect(0f, 0f, size.width, size.height), 6 * u); val inner = Jewel.plaque(Rect(2.6f * u, 2.6f * u, size.width - 2.6f * u, size.height - 2.6f * u), 5.4f * u)
            val rim = Jewel.gold(Offset.Zero, Offset(size.width, size.height), if (selected) 1f else 0.42f)
            val face = if (selected) Brush.verticalGradient(listOf(StyleBible.LapisBright, StyleBible.LapisBlue, Color(0xFF111A40))) else Brush.verticalGradient(listOf(lerp(base, StyleBible.GoldBody, 0.16f), base, lerp(base, night, 0.6f)))
            onDrawBehind {
                drawPath(outer, rim, alpha = dim); drawPath(inner, Color(0xFF0B0805), alpha = dim); drawPath(inner, face, alpha = dim)
                drawPath(inner, if (selected) StyleBible.GoldSpecular else StyleBible.GoldShadow, alpha = dim, style = Stroke(u * 0.7f))
                if (selected) drawLine(Color.White.copy(alpha = 0.28f), Offset(10 * u, 4.6f * u), Offset(size.width - 10 * u, 4.6f * u), u)
                for (x in listOf(7.4f * u, size.width - 7.4f * u)) { drawCircle(StyleBible.GoldShadow, 1.7f * u, Offset(x, size.height / 2)); drawCircle(if (selected) StyleBible.GoldSpecular else StyleBible.GoldBody, 1.2f * u, Offset(x - 0.2f * u, size.height / 2 - 0.3f * u), alpha = dim) }
            } }.padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            CompositionLocalProvider(LocalContentColor provides ink, LocalTextStyle provides LocalTextStyle.current.copy(fontSize = 14.sp)) {
                leadingIcon?.let { it(); Spacer(Modifier.width(6.dp)) }; label() } }
    }
}

/** A carved tile of the bottom bar: a bevelled gold edge round enamel of the area's colour. */
fun Modifier.carvedTile(colour: Color, selected: Boolean, stone: androidx.compose.ui.graphics.ImageBitmap? = null): Modifier = drawWithCache {
    val u = 1.dp.toPx(); val o = Jewel.plaque(Rect(0f, 0f, size.width, size.height), 5 * u); val i = Jewel.plaque(Rect(2.4f * u, 2.4f * u, size.width - 2.4f * u, size.height - 2.4f * u), 4.6f * u)
    val rim = Jewel.gold(Offset.Zero, Offset(size.width, size.height), if (selected) 1f else 0.5f)
    val c = if (selected) colour else lerp(colour, Color.Black, 0.42f)
    val face = Brush.verticalGradient(listOf(lerp(c, Color.White, if (selected) 0.22f else 0.08f), c, lerp(c, Color.Black, 0.55f)))
    val glow = Brush.radialGradient(listOf(StyleBible.GoldSpecular.copy(alpha = if (selected) 0.4f else 0.08f), Color.Transparent), Offset(size.width / 2, size.height * 0.4f), size.width * 0.62f)
    val shade = Brush.verticalGradient(0f to Color.Black.copy(alpha = if (selected) .10f else .42f), .5f to Color.Black.copy(alpha = if (selected) .22f else .52f), 1f to Color.Black.copy(alpha = if (selected) .68f else .80f))   // dark at the foot, where the word stands
    onDrawBehind { drawPath(o, rim); if (stone == null) drawPath(i, face) else { clipPath(i) { drawImage(stone, dstSize = androidx.compose.ui.unit.IntSize(size.width.toInt() + 1, size.height.toInt() + 1)) }; drawPath(i, shade) }; drawPath(i, glow); drawPath(i, Color.Black.copy(alpha = 0.6f), style = Stroke(1.2f * u))
        drawLine(Color.White.copy(alpha = if (selected) 0.4f else 0.16f), Offset(8 * u, 4 * u), Offset(size.width - 8 * u, 4 * u), u) } }

/** A dark leather plate with gilded edge lines and corner scrolls, for a page's chief figure and title. */
fun Modifier.leatherPlate(accent: Color, seed: Int = 7): Modifier = drawWithCache {
    val u = 1.dp.toPx(); val W = size.width; val H = size.height; val m = 9 * u; val rnd = java.util.Random(seed.toLong())
    val grain = Path(); repeat((W * H / (90 * u * u)).toInt().coerceAtMost(5200)) { val x = rnd.nextFloat() * W; val y = rnd.nextFloat() * H; val a = rnd.nextFloat() * 6.28f; val l = u * (0.8f + rnd.nextFloat() * 1.6f)
        grain.moveTo(x, y); grain.quadraticBezierTo(x + l * cos(a), y + l * sin(a), x + l * 1.6f * cos(a + 0.7f), y + l * 1.6f * sin(a + 0.7f)) }
    val ground = Brush.radialGradient(listOf(lerp(Color(0xFF1B2130), accent, 0.12f), Color(0xFF10131C), Color(0xFF07080C)), Offset(W / 2, H * 0.36f), max(W, H) * 0.72f)
    val gold = Jewel.gold(Offset.Zero, Offset(W, H)); val scroll = Path(); val r = 26 * u
    fun corner(x: Float, y: Float, sx: Float, sy: Float) { fun p(a: Float, b: Float) = Offset(x + sx * a * r, y + sy * b * r)
        fun cub(a: Offset, b: Offset, c: Offset) = scroll.cubicTo(a.x, a.y, b.x, b.y, c.x, c.y)
        for (flip in 0..1) { fun q(a: Float, b: Float) = if (flip == 0) p(a, b) else p(b, a)
            q(0f, 0f).let { scroll.moveTo(it.x, it.y) }; cub(q(0.55f, 0.1f), q(1.1f, 0.2f), q(1.35f, 0.62f)); cub(q(1.5f, 0.95f), q(1.05f, 1.15f), q(0.92f, 0.82f)); cub(q(0.85f, 0.6f), q(1.1f, 0.52f), q(1.15f, 0.72f))
            q(0.5f, 0.09f).let { scroll.moveTo(it.x, it.y) }; cub(q(1.1f, -0.02f), q(1.6f, 0.18f), q(2.25f, 0.06f)); cub(q(2.5f, 0.02f), q(2.5f, 0.32f), q(2.28f, 0.28f)) } }
    corner(m, m, 1f, 1f); corner(W - m, m, -1f, 1f); corner(m, H - m, 1f, -1f); corner(W - m, H - m, -1f, -1f)
    onDrawBehind {
        drawRect(ground); drawPath(grain, Color.White.copy(alpha = 0.045f), style = Stroke(0.7f * u)); 
        drawRect(gold, Offset(m, m), Size(W - 2 * m, H - 2 * m), style = Stroke(1.6f * u)); drawRect(gold, Offset(m + 4 * u, m + 4 * u), Size(W - 2 * m - 8 * u, H - 2 * m - 8 * u), style = Stroke(0.7f * u))
        drawPath(scroll, Color.Black.copy(alpha = 0.7f), style = Stroke(3 * u, cap = StrokeCap.Round)); drawPath(scroll, gold, style = Stroke(1.5f * u, cap = StrokeCap.Round))
        for (p in listOf(Offset(m, m), Offset(W - m, m), Offset(m, H - m), Offset(W - m, H - m))) { goldSetting(p, 3.4f * u, false); drawCircle(accent, 3.4f * u, p); glassOver(p, 3.4f * u, accent) }
    } }

/** A large title with an engraved scroll at each side. */
@Composable
fun PlateTitle(text: String, accent: Color = Gold, modifier: Modifier = Modifier, size: Int = 40) {
    Row(modifier.fillMaxWidth().padding(horizontal = 26.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        var fit by androidx.compose.runtime.remember(text) { androidx.compose.runtime.mutableFloatStateOf(size.toFloat()) }
        TitleScroll(accent, false, Modifier.weight(1f)); Text(text, Modifier.padding(horizontal = 10.dp), color = lerp(Gold, Color.White, 0.25f), fontSize = fit.sp, fontFamily = TitleFont, textAlign = TextAlign.Center, maxLines = 1, softWrap = false, onTextLayout = { if (it.didOverflowWidth && fit > 14f) fit -= 2f }); TitleScroll(accent, true, Modifier.weight(1f)) }
}

@Composable
private fun TitleScroll(accent: Color, right: Boolean, modifier: Modifier) {
    Spacer(modifier.height(26.dp).drawWithCache { val W = size.width; if (W < 14.dp.toPx()) return@drawWithCache onDrawBehind { }   // no room beside a long title: no scroll (this crashed Hypersigils on narrow phones)
        val y = size.height / 2; val u = 1.dp.toPx(); val p = Path(); fun x(t: Float) = if (right) W * t else W * (1 - t)
        p.moveTo(x(0f), y); p.cubicTo(x(0.3f), y - 9 * u, x(0.55f), y + 9 * u, x(0.98f), y); p.moveTo(x(0f), y); p.cubicTo(x(0.3f), y + 9 * u, x(0.55f), y - 9 * u, x(0.98f), y)
        p.moveTo(x(0.12f), y); p.cubicTo(x(0.2f), y - 13 * u, x(0.42f), y - 12 * u, x(0.4f), y - 3 * u); p.moveTo(x(0.12f), y); p.cubicTo(x(0.2f), y + 13 * u, x(0.42f), y + 12 * u, x(0.4f), y + 3 * u)
        val g = Jewel.gold(Offset(0f, 0f), Offset(W, size.height))
        onDrawBehind { drawPath(p, Color.Black.copy(alpha = 0.6f), style = Stroke(2.8f * u, cap = StrokeCap.Round)); drawPath(p, g, style = Stroke(1.3f * u, cap = StrokeCap.Round)); drawCircle(accent, 2.6f * u, Offset(if (W > 6 * u) x(0.02f).coerceIn(3 * u, W - 3 * u) else W / 2, y)); drawCircle(StyleBible.GoldLight, 1.6f * u, Offset(x(0.97f), y)) } })
}
