package net.magnum.suite

import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.ui.*
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/** The hall's geometry, apart from drawing (for tests). A corridor along z: walls at x = ±[HW], floor at y = [FLOOR], eye at 0. */
object HallMath {
    const val HW = 1.75f; const val FLOOR = 1.25f; const val CEIL = -1.75f; const val STEP = 2.1f; const val NEAR = 0.18f
    class V(val x: Float, val y: Float, val z: Float)
    /** World to eye space for an eye at [cam] on the axis turned by [yaw] (positive: to the right). */
    fun eye(p: V, cam: Float, yaw: Float): V { val dz = p.z - cam; val c = cos(yaw); val s = sin(yaw); return V(p.x * c - dz * s, p.y, p.x * s + dz * c) }
    fun depth(i: Int) = 2.4f + (i / 2) * STEP
    fun length(n: Int) = depth((n - 1).coerceAtLeast(0)) + 3.2f
    /** Corners (top left, top right, bottom right, bottom left, as the visitor sees them) of picture [i]: even on the left wall, odd on the right. */
    fun quad(i: Int, aspect: Float, grow: Float = 0f): List<V> {
        val z = depth(i); val left = i % 2 == 0; val h = if (aspect < 0.9f) 1.75f else 1.45f; val w = (h * aspect).coerceAtMost(1.7f); val hh = w / aspect / 2 + grow; val hw = w / 2 + grow; val x = if (left) -HW else HW; val y0 = -0.12f
        val a = if (left) z - hw else z + hw; val b = if (left) z + hw else z - hw
        return listOf(V(x, y0 - hh, a), V(x, y0 - hh, b), V(x, y0 + hh, b), V(x, y0 + hh, a)) }
    /** A polygon cut at the near plane, still in eye space. */
    fun clip(poly: List<V>): List<V> { val out = ArrayList<V>(); for (i in poly.indices) { val a = poly[i]; val b = poly[(i + 1) % poly.size]; val ia = a.z >= NEAR; val ib = b.z >= NEAR
        if (ia) out += a; if (ia != ib) { val t = (NEAR - a.z) / (b.z - a.z); out += V(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t, NEAR) } }; return out }
    fun inside(q: FloatArray, x: Float, y: Float): Boolean { var c = false; var j = 3; for (i in 0..3) { val xi = q[2 * i]; val yi = q[2 * i + 1]; val xj = q[2 * j]; val yj = q[2 * j + 1]
        if ((yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) c = !c; j = i }; return c }
}

private class Hall(val name: String, val items: List<SeeItem>, val stone: Int, val accent: Int)
/** Each hall has its own stone and metal, so no two look alike. */
private val HALL_LOOK = mapOf("decans" to (0xFF2A2140.toInt() to 0xFFD9A441.toInt()), "mansions" to (0xFF18243A.toInt() to 0xFFC9D3E6.toInt()), "planet_images" to (0xFF33201C.toInt() to 0xFFD98B4A.toInt()),
    "sephiroth" to (0xFF14322E.toInt() to 0xFFE7C873.toInt()), "neteru" to (0xFF4A3A22.toInt() to 0xFF35B5A6.toInt()), "orphic" to (0xFF3A3A40.toInt() to 0xFFB9824E.toInt()), "behenian" to (0xFF0E1530.toInt() to 0xFFE9D28A.toInt()),
    "archangels" to (0xFF3B2434.toInt() to 0xFFF0D9A0.toInt()), "hekate_month" to (0xFF1C1820.toInt() to 0xFF9E7BD0.toInt()), "mesopotamian" to (0xFF1C3350.toInt() to 0xFFD7B06A.toInt()), "great" to (0xFF202020.toInt() to 0xFFE2B04E.toInt()))
private val HALL_ORDER = listOf("decans", "mansions", "neteru", "sephiroth", "planet_images", "orphic", "behenian", "archangels", "hekate_month", "mesopotamian", "great")

private fun shade(c: Int, k: Float): Int { val f = k.coerceIn(0f, 1f); return android.graphics.Color.rgb((android.graphics.Color.red(c) * f).toInt(), (android.graphics.Color.green(c) * f).toInt(), (android.graphics.Color.blue(c) * f).toInt()) }

/**
 * The Long Gallery: a candle-lit hall for each set of paintings, walked in the first person. Drag up and down to walk, sideways to turn; tap a
 * picture to stand before it and tap again to open it. The far door leads into the next hall. Turning by moving the phone, and walking by
 * itself, are both switched on by the visitor.
 */
@Composable
fun LongGalleryScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val idx = paintedIndex()
    val thumbs = remember { HashMap<String, (android.content.Context) -> Bitmap?>() }
    val halls = remember(idx, Packs.generation.intValue) {
        val mine = runCatching { MyPieces.loadAll(ctx).pieces }.getOrDefault(emptyList()).filter { it.images.front.isNotBlank() }.map { p -> thumbs["mine:${p.id}"] = { c -> MyPieces.bitmap(c, p, p.images.front, 640) }; SeeItem("mine:${p.id}", p.title, p.kind.replaceFirstChar { it.uppercase() }, credit = p.claim,
            load = { c -> MyPieces.bitmap(c, p, p.images.front, 4096) }, sections = MyPieces.SECTIONS.mapNotNull { (k, h) -> p.sections[k]?.let { SeeSection(h, listOf(SeeFact("", it, ""))) } }) }
        val sets = if (idx == null) emptyList() else (HALL_ORDER + idx.sets.keys.filter { it !in HALL_ORDER && it != "tiles" && it != "practice_headers" && it != "extras" }.sorted()).mapNotNull { s -> val l = idx.inSet(s); if (l.isEmpty()) null else (HALL_LOOK[s] ?: (0xFF22283A.toInt() to 0xFFD8B46A.toInt())).let { (st, ac) -> Hall(idx.sets[s]?.substringBefore(" (") ?: s, l.map { SacredView.of(it) }, st, ac) } }
        val works = ArtSkin.manifest?.let { m -> m.works.values.groupBy { it.category }.toSortedMap().map { (c, w) -> Hall(m.categories[c] ?: c, w.map { SacredView.of(it) }, 0xFF3A1F22.toInt(), 0xFFCFA85A.toInt()) } } ?: emptyList()
        listOfNotNull(if (mine.isEmpty()) null else Hall("My talismans", mine, 0xFF241A2E.toInt(), 0xFFF0C96A.toInt())) + sets + works }
    if (halls.isEmpty()) { Column { TopBar("The Long Gallery", "No pictures in this build", Gold, back); Text("The paintings are part of the art skin: switch it on in Settings → Look and feel.", Modifier.padding(16.dp), color = Soft) }; return }
    var h by rememberSaveable { mutableIntStateOf(0) }; val hall = halls[h.coerceIn(0, halls.size - 1)]; val n = hall.items.size
    var cam by remember(h) { mutableFloatStateOf(0f) }; var yaw by remember(h) { mutableFloatStateOf(0f) }; var vel by remember { mutableFloatStateOf(0f) }
    var goZ by remember(h) { mutableStateOf<Float?>(null) }; var goYaw by remember(h) { mutableStateOf<Float?>(null) }; var stood by remember(h) { mutableIntStateOf(-1) }
    var moveToLook by remember { mutableStateOf(false) }; var procession by remember { mutableStateOf(false) }; var clock by remember { mutableFloatStateOf(0f) }
    val tilt by rememberTilt(moveToLook); val still = reducedMotion()
    val pics = remember(h) { mutableStateMapOf<Int, Bitmap>() }
    val near = (0 until n).filter { val d = HallMath.depth(it) - cam; d > -2.2f && d < 13f }
    LaunchedEffect(h, near) { withContext(Dispatchers.IO) {
        pics.keys.filter { it !in near }.forEach { k -> withContext(Dispatchers.Main) { pics.remove(k) } }
        near.filter { it !in pics }.forEach { i -> val it0 = hall.items[i]
            val b = (if (it0.path.isNotBlank()) ArtSkin.decode(ctx.applicationContext, it0.path, 512, 512)?.asAndroidBitmap() else (thumbs[it0.key] ?: it0.load)?.invoke(ctx)?.let { b -> val k = 640f / maxOf(b.width, b.height); if (k < 1f) Bitmap.createScaledBitmap(b, (b.width * k).toInt(), (b.height * k).toInt(), true) else b })
            if (b != null) withContext(Dispatchers.Main) { pics[i] = b } } } }
    val open = SacredView.items.isNotEmpty()
    LaunchedEffect(h, open) { if (open) return@LaunchedEffect; var last = 0L
        while (true) withFrameNanos { t -> val dt = if (last == 0L) 0.016f else ((t - last) / 1e9f).coerceAtMost(0.05f); last = t; if (!still) clock += dt
            val gz = goZ; val gy = goYaw
            if (gz != null) { cam += (gz - cam) * (1 - exp(-dt * 3.2f)); if (abs(gz - cam) < 0.01f) goZ = null }
            else { cam += vel * dt; vel *= exp(-dt * 2.4f); if (procession && abs(vel) < 0.05f) cam += dt * 0.38f }
            if (gy != null) { yaw += (gy - yaw) * (1 - exp(-dt * 3.2f)); if (abs(gy - yaw) < 0.005f) goYaw = null }
            if (cam < 0f) { cam = 0f; vel = 0f }
            if (cam > HallMath.length(n) - 0.7f) { h = (h + 1) % halls.size; vel = 0f } } }
    val face = yaw + tilt.x * 0.7f
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG) }; val fill = remember { Paint(Paint.ANTI_ALIAS_FLAG) }; val path = remember { Path() }; val mx = remember { Matrix() }
    val quads = remember(h) { HashMap<Int, FloatArray>() }
    fun walkTo(i: Int) { val left = i % 2 == 0; goZ = HallMath.depth(i).coerceAtMost(HallMath.length(n) - 0.8f); goYaw = if (left) -1.571f else 1.571f; stood = i; vel = 0f }
    val facing = near.filter { quads[it] != null }.minByOrNull { abs(HallMath.depth(it) - cam - (if (abs(face) > 0.9f) 0f else 1.8f)) + if ((it % 2 == 0) == (face < 0f)) 0f else 1.2f }
    Column(Modifier.fillMaxSize().background(Color.Black)) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically) { TextButton(back) { Text("‹ Leave", color = Gold, fontSize = 16.sp) }
            Text(hall.name, Modifier.weight(1f), color = Ink, fontFamily = TitleFont, fontSize = 18.sp, maxLines = 2, overflow = TextOverflow.Ellipsis); Text("Hall ${h + 1} of ${halls.size}", color = Soft, fontSize = 13.sp) }
        Canvas(Modifier.fillMaxWidth().weight(1f).clipToBounds()
            .pointerInput(h) { detectDragGestures(onDragStart = { goZ = null; goYaw = null; stood = -1; vel = 0f }) { c, d -> c.consume(); cam = (cam + d.y * 0.0042f).coerceAtLeast(0f); vel = (d.y * 0.0042f / 0.016f).coerceIn(-6f, 6f); yaw = (yaw - d.x * 0.0026f).coerceIn(-1.75f, 1.75f) } }
            .pointerInput(h) { detectTapGestures { p -> val hit = quads.entries.filter { HallMath.inside(it.value, p.x, p.y) }.minByOrNull { abs(HallMath.depth(it.key) - cam) }?.key
                if (hit != null) { if (hit == stood) SacredView.show(hall.items, hit) else walkTo(hit) } } }
            .semantics { contentDescription = "${hall.name}: a hall of $n pictures. Use the buttons below to go from picture to picture and open them." }) {
            val f = size.height * 0.62f; val cx = size.width / 2; val cy = size.height * 0.47f + tilt.y * size.height * 0.03f
            fun sx(v: HallMath.V) = cx + f * v.x / v.z
            fun sy(v: HallMath.V) = cy + f * v.y / v.z
            drawIntoCanvas { cv -> val c = cv.nativeCanvas; c.drawColor(android.graphics.Color.BLACK)
                fun poly(world: List<HallMath.V>, color: Int) { val e = HallMath.clip(world.map { HallMath.eye(it, cam, face) }); if (e.size < 3) return
                    path.rewind(); e.forEachIndexed { i, v -> if (i == 0) path.moveTo(sx(v), sy(v)) else path.lineTo(sx(v), sy(v)) }; path.close(); fill.color = color; fill.shader = null; c.drawPath(path, fill) }
                fun light(z: Float): Float { val d = abs(z - cam); return (1.05f - d * 0.075f).coerceIn(0.05f, 1f) }
                val W = HallMath.HW; val F = HallMath.FLOOR; val T = HallMath.CEIL; val end = HallMath.length(n)
                // far to near, bay by bay
                val z0 = (cam - 2.5f).coerceAtLeast(-1f); val bays = generateSequence(Math.floor((cam + 13f) / 1.05).toInt()) { it - 1 }.takeWhile { it * 1.05f > z0 - 1.05f }
                for (b in bays) { val a = b * 1.05f; val e = minOf(a + 1.05f, end); if (a >= end || a < -1.1f) continue; val l = light(a + 0.5f)
                    for (k in 0..3) { val x0 = -W + k * W / 2; val dark = (b + k) % 2 == 0; poly(listOf(HallMath.V(x0, F, a), HallMath.V(x0 + W / 2, F, a), HallMath.V(x0 + W / 2, F, e), HallMath.V(x0, F, e)), shade(if (dark) 0xFF1A1620.toInt() else 0xFF5A4F48.toInt(), l * 0.8f)) }
                    poly(listOf(HallMath.V(-W, T, a), HallMath.V(W, T, a), HallMath.V(W, T, e), HallMath.V(-W, T, e)), shade(0xFF141B3C.toInt(), l * 0.8f))
                    for (side in listOf(-W, W)) { poly(listOf(HallMath.V(side, T, a), HallMath.V(side, T, e), HallMath.V(side, F, e), HallMath.V(side, F, a)), shade(hall.stone, l))
                        poly(listOf(HallMath.V(side, F - .16f, a), HallMath.V(side, F - .16f, e), HallMath.V(side, F, e), HallMath.V(side, F, a)), shade(hall.accent, l * 0.35f))
                        poly(listOf(HallMath.V(side, T, a), HallMath.V(side, T, e), HallMath.V(side, T + .09f, e), HallMath.V(side, T + .09f, a)), shade(hall.accent, l * 0.75f)) } }
                // the far door
                if (end - cam < 15f) { val l = light(end); poly(listOf(HallMath.V(-W, T, end), HallMath.V(W, T, end), HallMath.V(W, F, end), HallMath.V(-W, F, end)), shade(hall.stone, l * 0.8f))
                    poly(listOf(HallMath.V(-.72f, -1.25f, end - .01f), HallMath.V(.72f, -1.25f, end - .01f), HallMath.V(.72f, F, end - .01f), HallMath.V(-.72f, F, end - .01f)), shade(hall.accent, l))
                    poly(listOf(HallMath.V(-.6f, -1.12f, end - .02f), HallMath.V(.6f, -1.12f, end - .02f), HallMath.V(.6f, F, end - .02f), HallMath.V(-.6f, F, end - .02f)), shade(0xFFFFC46A.toInt(), l * (0.62f + 0.05f * sin(clock * 2.1f)))) }
                // ceiling stars: fixed points on the vault, not a chart of the sky
                for (k in 0 until 70) { val z = ((k * 37) % 130) / 10f + Math.floor((cam / 13f).toDouble()).toFloat() * 13f; val x = ((k * 53) % 330) / 100f - 1.65f; if (z > end) continue; val v = HallMath.eye(HallMath.V(x, T + .01f, z), cam, face); if (v.z < HallMath.NEAR) continue
                    fill.color = shade(0xFFF6E3A8.toInt(), light(z) * (0.7f + 0.3f * sin(clock * 1.3f + k))); c.drawCircle(sx(v), sy(v), (f * 0.007f / v.z).coerceIn(0.8f, 7f), fill) }
                quads.clear()
                for (i in near.sortedByDescending { abs(HallMath.depth(it) - cam) }) { val bm = pics[i]; val asp = if (bm != null) bm.width / bm.height.toFloat() else 1f; if (HallMath.depth(i) > end) continue; val l = light(HallMath.depth(i))
                    // candle glow on the wall, then the frame (its metal and depth vary from piece to piece), then the picture and its reflection
                    val seed = (hall.items[i].key.hashCode() and 0x7fffffff); val metals = intArrayOf(hall.accent, 0xFFD9B25A.toInt(), 0xFFB9C2CF.toInt(), 0xFFB87445.toInt(), 0xFF6B4A2A.toInt()); val thick = .06f + (seed % 4) * .022f
                    val glow = HallMath.eye(HallMath.V(if (i % 2 == 0) -W else W, -1.18f, HallMath.depth(i)), cam, face)
                    if (glow.z > 0.4f) { val r = f * 1.15f / glow.z; val fl = if (still) 0.5f else 0.46f + 0.06f * sin(clock * 7.3f + i * 2f) * sin(clock * 3.1f + i); val gx = sx(glow); val gy = sy(glow)
                        fill.shader = RadialGradient(gx, gy, r.coerceAtLeast(1f), intArrayOf(android.graphics.Color.argb((150 * fl * l).toInt().coerceIn(0, 255), 255, 190, 100), 0x00FFB060), null, Shader.TileMode.CLAMP); c.drawCircle(gx, gy, r, fill); fill.shader = null }
                    poly(HallMath.quad(i, asp, thick), shade(metals[seed % 5], l)); poly(HallMath.quad(i, asp, thick * .35f), shade(0xFF1A120A.toInt(), l)); if ((seed / 5) % 2 == 0) poly(HallMath.quad(i, asp, thick * .2f), shade(metals[(seed / 7) % 5], l))
                    if (bm != null) { val q = HallMath.quad(i, asp).map { HallMath.eye(it, cam, face) }
                        if (q.all { it.z >= HallMath.NEAR }) { val dst = FloatArray(8); q.forEachIndexed { k, v -> dst[2 * k] = sx(v); dst[2 * k + 1] = sy(v) }; val w = bm.width.toFloat(); val hh = bm.height.toFloat(); val src = floatArrayOf(0f, 0f, w, 0f, w, hh, 0f, hh)
                            val g = (255 * l).toInt().coerceIn(0, 255); paint.colorFilter = PorterDuffColorFilter(android.graphics.Color.rgb(g, (g * .97f).toInt(), (g * .9f).toInt()), PorterDuff.Mode.MULTIPLY); paint.alpha = 255
                            if (mx.setPolyToPoly(src, 0, dst, 0, 4)) c.drawBitmap(bm, mx, paint); quads[i] = dst
                            val m = HallMath.quad(i, asp).map { HallMath.eye(HallMath.V(it.x, 2 * F - it.y, it.z), cam, face) }; val d2 = FloatArray(8); m.forEachIndexed { k, v -> d2[2 * k] = sx(v); d2[2 * k + 1] = sy(v) }
                            if (abs(face) < 1.2f && mx.setPolyToPoly(src, 0, d2, 0, 4)) { paint.alpha = 26; c.save(); path.rewind(); val fl = HallMath.clip(listOf(HallMath.V(-W, F, cam - 1f), HallMath.V(W, F, cam - 1f), HallMath.V(W, F, end), HallMath.V(-W, F, end)).map { HallMath.eye(it, cam, face) })
                                fl.forEachIndexed { k, v -> if (k == 0) path.moveTo(sx(v), sy(v)) else path.lineTo(sx(v), sy(v)) }; path.close(); c.clipPath(path); c.drawBitmap(bm, mx, paint); c.restore() } } } } }
        }
        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            facing?.let { i -> val it0 = hall.items[i]; Row(verticalAlignment = Alignment.CenterVertically) { Text(it0.title, Modifier.weight(1f).padding(horizontal = 14.dp), color = Ink, fontSize = 16.sp, lineHeight = 21.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                TextButton({ SacredView.show(hall.items, i) }) { Text("Open", color = Gold, fontSize = 16.sp) } } }
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton({ walkTo(((if (stood >= 0) stood else facing ?: 0) - 1).coerceAtLeast(0)) }) { Text("‹ Picture", color = Ink) }
                TextButton({ walkTo(((if (stood >= 0) stood else (facing ?: 0) - 1) + 1).coerceAtMost(n - 1)) }) { Text("Picture ›", color = Ink) }
                FilterChip(procession, { procession = !procession; goYaw = 0f; stood = -1 }, { Text("Walk for me") }, Modifier.padding(horizontal = 3.dp))
                FilterChip(moveToLook, { moveToLook = !moveToLook }, { Text("Tilt to look") }, Modifier.padding(horizontal = 3.dp)) }
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp)) { halls.forEachIndexed { i, x -> FilterChip(i == h, { h = i; vel = 0f }, { Text(x.name) }, Modifier.padding(2.dp)) } }
        }
    }
}
