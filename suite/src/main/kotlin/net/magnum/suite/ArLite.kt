package net.magnum.suite

import net.magnum.ui.FilterChip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import net.magnum.core.ArLens
import net.magnum.core.ArSpace
import net.magnum.core.CoreDb
import net.magnum.core.Pentagram
import net.magnum.core.Settings
import net.magnum.core.TreeOfLife
import net.magnum.ui.ArArt
import net.magnum.ui.CircleOfArt
import net.magnum.ui.Gold
import net.magnum.ui.LBRP
import net.magnum.ui.MIDDLE_PILLAR
import net.magnum.ui.QABALISTIC_CROSS
import kotlin.math.hypot

/** Liber 777 rows the Tree needs (first value of each column, as printed: correspondences, not identities). */
internal class TreeLore(core: CoreDb) {
    private val rows = (1..32).associateWith { n -> buildMap<String, String> { runCatching { core.t777Row(n.toString()) }.getOrDefault(emptyList()).forEach { putIfAbsent(it[0], it[2]) } } }
    fun cell(n: Int, col: String) = rows[n]?.get(col)?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
    private fun colour(n: Int, col: String): Long = runCatching { TreeOfLife.swatch(cell(n, col)).colors.firstOrNull() }.getOrNull() ?: 0xFF808080
    val seph = (1..10).associateWith { colour(it, "XVI") }; val paths = (11..32).associateWith { colour(it, "XV") }
    fun trump(p: Int) = cell(p, "XIV").substringBefore("—").trim()
    fun sephirahRows(n: Int) = listOf("Meaning" to cell(n, "III"), "Sphere" to cell(n, "VII"), "Divine name" to cell(n, "V"), "Archangel" to cell(n, "XCIX"), "Angels" to listOf(cell(n, "C"), cell(n, "CI")).filter { it.isNotBlank() }.joinToString(", "),
        "Egyptian gods" to cell(n, "XIX"), "Greek gods" to cell(n, "XXXIV"), "Roman gods" to cell(n, "XXXV"), "Magical image" to cell(n, "CXX"), "Perfume" to cell(n, "XLII"), "Stone" to cell(n, "XL"))
}

/** One picture in the room: its corners in metres East/North/Up, cut into tiles so the part behind the camera can be left out. */
internal class Quad(val frames: List<Bitmap>, corners: List<ArLens.P>, n: Int, val floor: Boolean) {
    val e = corners.map { it.e }.average().toFloat(); val nn = corners.map { it.n }.average().toFloat()
    val tiles: List<Pair<List<ArLens.P>, FloatArray>> = (0 until n).flatMap { i -> (0 until n).map { j -> val u0 = i / n.toFloat(); val v0 = j / n.toFloat(); val u1 = (i + 1) / n.toFloat(); val v1 = (j + 1) / n.toFloat()
        (if (n == 1) corners else ArLens.tile(corners, u0, v0, u1, v1)) to floatArrayOf(u0, v0, u1, v0, u1, v1, u0, v1) } }
}

/** Draws the pictures as the camera at ([pe], [pn], [eye]) with rotation matrix [m] sees them: floors first, then standing ones from far to near. */
internal fun drawQuads(cv: android.graphics.Canvas, all: List<Quad>, m: FloatArray, pe: Float, pn: Float, eye: Float, f: Float, width: Float, height: Float, tick: Int,
                       mat: Matrix = Matrix(), paint: Paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG), src: FloatArray = FloatArray(8), dst: FloatArray = FloatArray(8)) {
    val cx = width / 2; val cy = height / 2
    (all.filter { it.floor } + all.filter { !it.floor }.sortedByDescending { hypot(it.e - pe, it.nn - pn) }).forEach { q -> val bmp = q.frames[tick % q.frames.size]; val w = bmp.width.toFloat(); val h = bmp.height.toFloat()
        q.tiles.forEach tile@{ (corners, uv) -> for (k in 0 until 4) { val p = ArLens.project(corners[k], m, pe, pn, eye, f, cx, cy) ?: return@tile; dst[2 * k] = p.first; dst[2 * k + 1] = p.second }
            if ((0 until 4).all { dst[2 * it] < -width } || (0 until 4).all { dst[2 * it] > 2 * width } || (0 until 4).all { dst[2 * it + 1] < -height } || (0 until 4).all { dst[2 * it + 1] > 2 * height }) return@tile
            // twice the picture's area on the screen: positive when its face is towards you, negative when you stand behind it
            val area = dst[0] * dst[3] - dst[2] * dst[1] + dst[2] * dst[5] - dst[4] * dst[3] + dst[4] * dst[7] - dst[6] * dst[5] + dst[6] * dst[1] - dst[0] * dst[7]
            val back = !q.floor && area < 0f
            if (!q.floor && q.tiles.size == 1) { val span = maxOf(maxOf(dst[1], dst[3], dst[5], dst[7]) - minOf(dst[1], dst[3], dst[5], dst[7]), 1f); if (kotlin.math.abs(area) < 0.06f * span * span) return@tile }   // seen edge-on a card is only a stray line across the view
            for (k in 0 until 4) { src[2 * k] = (if (back) 1f - uv[2 * k] else uv[2 * k]) * w; src[2 * k + 1] = uv[2 * k + 1] * h }      // from behind, a card is turned over so it still reads the right way round
            if (!mat.setPolyToPoly(src, 0, dst, 0, 4)) return@tile
            val sl = minOf(src[0], src[4]); val sr = maxOf(src[0], src[4]); val st = minOf(src[1], src[5]); val sb = maxOf(src[1], src[5])
            cv.save(); cv.concat(mat); cv.drawBitmap(bmp, Rect(sl.toInt(), st.toInt(), sr.toInt(), sb.toInt()), RectF(sl, st, sr, sb), paint); cv.restore() } }
}

/**
 * Compass AR. The camera picture with the circle, the quarter figures, a vision and the Tree drawn over it from the compass and the
 * phone's tilt alone: no ARCore, so an ARCore fault cannot stop it. Things hold their true compass direction and their distance from
 * where you stand; they do not lock onto real surfaces. Walking the Tree is by counted steps (or the Step button).
 */
@Composable
fun ArLiteScreen(onBack: () -> Unit, onFull: () -> Unit) {
    val ctx = LocalContext.current; val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var granted by remember { mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(Unit) { if (!granted) ask.launch(Manifest.permission.CAMERA) }
    if (!granted) { Column(Modifier.fillMaxSize().background(Color.Black).padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("Compass AR needs the camera to show the room. Nothing is recorded or sent.", color = Color.White)
        Button({ ask.launch(Manifest.permission.CAMERA) }, Modifier.padding(top = 12.dp)) { Text("Allow the camera") }; TextButton(onBack) { Text("Back") } }; return }

    val core = remember { CoreDb.get(ctx) }; val lore = remember { TreeLore(core) }; val sp = remember { ctx.getSharedPreferences("ar_studio", Context.MODE_PRIVATE) }
    val compass = remember { Compass(ctx) }
    DisposableEffect(Unit) { compass.start(); onDispose { compass.stop() } }
    val declination = remember { runCatching { GeomagneticField(Settings.current.lat.toFloat(), Settings.current.lon.toFloat(), 0f, System.currentTimeMillis()).declination.toDouble() }.getOrDefault(0.0) }
    val lens = remember { runCatching { val cm = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val ch = cm.cameraIdList.map { cm.getCameraCharacteristics(it) }.first { it.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK }
        val size = ch.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)!!; ch.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)!![0] to maxOf(size.width, size.height) }.getOrDefault(5.4f to 7.3f) }

    // ---- choices (shared with full AR, so both open as you left them) ----
    var tab by remember { mutableStateOf(sp.getString("tab_lite", "Circle") ?: "Circle") }; var showPanel by remember { mutableStateOf(true) }
    LaunchedEffect(tab) { sp.edit().putString("tab_lite", tab).apply() }   // the studio opens on the tab it was left on
    var sky by remember { mutableStateOf(sp.getBoolean("sky", false)) }; var skyShift by remember { mutableIntStateOf(0) }   // minutes from now for the sky ring
    var circle by remember { mutableStateOf(sp.getString("circle", "art") ?: "art") }; var feet by remember { mutableFloatStateOf(sp.getFloat("feet", CircleOfArt.FEET.toFloat())) }; var triangle by remember { mutableIntStateOf(sp.getInt("triangle", 0)) }
    var quarters by remember { mutableStateOf(sp.getString("quarters", "none") ?: "none") }; var rite by remember { mutableStateOf(sp.getString("rite", "lesser") ?: "lesser") }; var invoking by remember { mutableStateOf(sp.getBoolean("invoking", false)) }
    var element by remember { mutableStateOf(sp.getString("element", "Fire") ?: "Fire") }; var planet by remember { mutableStateOf(sp.getString("planet", "Saturn") ?: "Saturn") }
    var reach by remember { mutableFloatStateOf(sp.getFloat("reach", 1.3f)) }; var names by remember { mutableStateOf(sp.getBoolean("names", true)) }
    var turn by remember { mutableFloatStateOf(sp.getFloat("lite_turn", 0f)) }; var eye by remember { mutableFloatStateOf(sp.getFloat("lite_eye", 1.4f)) }; var zoom by remember { mutableFloatStateOf(sp.getFloat("lite_zoom", 1f)) }
    LaunchedEffect(circle, feet, quarters, rite, invoking, element, planet, reach, names, triangle, turn, eye, zoom) { sp.edit().putString("circle", circle).putFloat("feet", feet).putString("quarters", quarters).putString("rite", rite)
        .putBoolean("invoking", invoking).putString("element", element).putString("planet", planet).putFloat("reach", reach).putBoolean("names", names).putInt("triangle", triangle).putFloat("lite_turn", turn).putFloat("lite_eye", eye).putFloat("lite_zoom", zoom).apply() }
    var treeMode by remember { mutableStateOf("none") }; var tree by remember { mutableStateOf<ArSpace.Tree?>(null) }; var treeScale by remember { mutableFloatStateOf(1f) }; var walkPath by remember { mutableIntStateOf(32) }; var walkFrom by remember { mutableIntStateOf(10) }
    var pos by remember { mutableStateOf(0f to 0f) }                                   // where the operator stands: metres east and north of where they began
    var zoneSeph by remember { mutableStateOf<Int?>(null) }; var zonePath by remember { mutableStateOf<Int?>(null) }
    // descriptions are asked for, not pushed: tap a Sephirah's disc or a path's door to read about it (owner, 15 Dec)
    var pickSeph by remember { mutableStateOf<Int?>(null) }; var pickPath by remember { mutableStateOf<Int?>(null) }
    var doorSize by remember { mutableFloatStateOf(ctx.getSharedPreferences("ar_studio", Context.MODE_PRIVATE).getFloat("door_size", 0f)) }; var doorTitles by remember { mutableStateOf(ctx.getSharedPreferences("ar_studio", Context.MODE_PRIVATE).getBoolean("door_titles", true)) }
    val tarot = remember { ArTarot(ctx, core) }; var deck by remember { mutableStateOf(sp.getString("deck", "gs") ?: "gs") }
    var tarotCard by remember { mutableStateOf("The Fool") }; var tarotHeight by remember { mutableFloatStateOf(2.0f) }; var tarotAt by remember { mutableStateOf<Triple<Float, Float, Double>?>(null) }
    var vision by remember { mutableStateOf<net.magnum.ui.VisionScene?>(null) }; var visionStep by remember { mutableIntStateOf(0) }; var visionAt by remember { mutableStateOf<Triple<Float, Float, Double>?>(null) }
    var headingText by remember { mutableStateOf("") }; val heading = remember { doubleArrayOf(0.0) }
    // East as the compass sensor sees it: true East, less the declination, plus any turn made by hand
    val east = 90.0 - declination + turn
    val layers = remember { mutableStateMapOf<String, List<Quad>>() }
    val cache = remember { mutableMapOf<String, Bitmap>() }
    fun art(key: String, make: () -> Bitmap?): Bitmap? = synchronized(cache) { cache[key] } ?: make()?.also { synchronized(cache) { cache[key] = it } }
    fun dirE(b: Double, d: Float): Pair<Float, Float> = ArLens.step(0f, 0f, b, d)

    // ---- the circle at your feet ----
    LaunchedEffect(circle, feet, triangle, east) { val out = withContext(Dispatchers.Default) { synchronized(cache) { cache.keys.filter { it.startsWith("c:") && it != "c:$circle" }.forEach { cache.remove(it) } }
        val bmp = when (circle) { "art" -> art("c:art") { CircleOfArt.bitmap(ctx, 2048) }; "heptameron" -> art("c:heptameron") { heptameronBitmap(ctx, 2048) }; "nova" -> art("c:nova") { asset(ctx, "ar/nova_genesis.webp", 2048) }
            "goetia" -> art("c:goetia") { ArCircles.goetiaCircle(2048) }; "kos" -> art("c:kos") { ArCircles.keyOfSolomonCircle(2048) }; else -> ArExtra.find(ctx, circle)?.let { e -> art("c:$circle") { ArExtra.load(ctx, e) } } }
        val ext = when (circle) { "goetia" -> ArCircles.GOETIA_EXTENT; "kos" -> ArCircles.KEY_EXTENT; else -> 1f }; val m = feet * 0.3048f * ext
        val list = mutableListOf<Quad>(); if (bmp != null) list += Quad(listOf(bmp), ArLens.floor(0f, 0f, m, m, east), 12, true)
        if (circle == "goetia" && triangle >= 0) art("tri") { ArCircles.goetiaTriangle(1024) }?.let { t -> val u = feet / 9f * 0.3048f; val side = 3f * u; val b = east + 90.0 * triangle; val (e, n) = dirE(b, feet / 2f * 0.3048f + 2f * u + side * 0.2887f)
            list += Quad(listOf(t), ArLens.floor(e, n, side * ArCircles.TRIANGLE_EXTENT, side * ArCircles.TRIANGLE_EXTENT, b), 4, true) }
        list }; layers["circle"] = out }
    // ---- the figures at the quarters ----
    LaunchedEffect(quarters, rite, invoking, element, planet, reach, names, east) { val out = withContext(Dispatchers.Default) { val list = mutableListOf<Quad>()
        val figs: List<List<List<Bitmap>>> = when (quarters) {
            "pentagram" -> ArSpace.pentagramElements(rite, element).map { e -> listOfNotNull(
                if (rite == "supreme") Pentagram.spiritIsActive(e).let { act -> (0..2).mapNotNull { f -> art("sp:$act:$invoking:$f") { ArArt.spiritPentagram(act, invoking, 640, f) } } } else null,
                (0..2).mapNotNull { f -> art("p:$e:$invoking:$f") { ArArt.pentagram(e, invoking, 640, f) } }) }
            "hexagram" -> List(4) { listOf(listOfNotNull(art("h:$planet:$invoking") { ArArt.hexagram(planet, invoking, 768) })) }
            "lesserhex" -> LESSER_HEX.map { e -> listOf(listOfNotNull(art("lh:$e") { asset(ctx, "hexagrams/lesser_$e.webp", 768) })) }
            else -> emptyList() }
        figs.forEachIndexed { k, row -> val b = east + 90.0 * k; val (ce, cn) = dirE(b, reach); val shown = row.filter { it.isNotEmpty() }
            shown.forEachIndexed { i, frames -> val off = (i - (shown.size - 1) / 2f) * 0.95f; val (le, ln) = dirE(b - 90.0, -off); val h = if (shown.size > 1) 0.9f else 1f; val w = h * frames[0].width / frames[0].height
                list += Quad(frames, ArLens.upright(ce + le, cn + ln, 1.35f, w, h, b + 180.0), 1, false) }
            if (quarters == "pentagram" && rite == "lesser" && names) art("qn:$k") { ArArt.banner("${CircleOfArt.QUARTER_NAMES[k]}  ${CircleOfArt.QUARTER_LATIN[k]}", listOf("${ArSpace.QUARTERS[k]} · ${CircleOfArt.ARCHANGELS[k].first} ${CircleOfArt.ARCHANGELS[k].second}"),
                listOf(0xFFF2D94E, 0xFFE0402E, 0xFF3B6FE0, 0xFF8C8A3A)[k], 640, 300) }?.let { nb -> list += Quad(listOf(nb), ArLens.upright(ce, cn, 2.15f, 0.9f, 0.9f * nb.height / nb.width, b + 180.0), 1, false) } }
        list }; layers["quarters"] = out }
    // ---- the zodiac ring of the real sky, round the circle, true North at its top; redrawn each minute ----
    LaunchedEffect(sky, feet, east, skyShift) { if (!sky) { layers.remove("sky"); return@LaunchedEffect }
        while (true) { val bmp = withContext(Dispatchers.Default) { runCatching { ArArt.skyRing(net.magnum.core.Sky.ring(Settings.current, java.time.ZonedDateTime.now(Settings.current.zone).plusMinutes(skyShift.toLong())), 2048) }.getOrNull() }
            val size = (feet * 0.3048f + 0.3f) / 0.67f                          // the clear middle of the ring is 0.67 of its width: the circle fits inside with 15 cm to spare
            if (bmp != null) layers["sky"] = listOf(Quad(listOf(bmp), ArLens.floor(0f, 0f, size, size, east - 90.0), 12, true))
            delay(60_000) } }
    // ---- the Tree (ArSpace.Tree works in x = east, z = minus north) ----
    LaunchedEffect(tree, treeMode, deck, doorSize, doorTitles) { val t = tree; sp.edit().putString("deck", deck).apply(); if (t == null || treeMode == "none") { layers.remove("tree"); return@LaunchedEffect }
        val out = withContext(Dispatchers.Default) { val list = mutableListOf<Quad>()
            art("tree") { ArArt.treeFloor(lore.seph, lore.paths, 3072) }?.let { fl -> val c = t.centre; list += Quad(listOf(fl), ArLens.floor(c.first, -c.second, ArSpace.FLOOR_W * t.scale, ArSpace.FLOOR_H * t.scale, t.bearing), 18, true) }
            val dh = if (doorSize > 0f) doorSize else if (treeMode == "walk") 2.0f else (1.25f * t.scale).coerceIn(0.5f, 2.1f)
            (if (treeMode == "walk") listOf(walkPath) else TreeOfLife.PATHS.keys.toList()).forEach { p -> art("d:$p:$treeMode:$deck") { (if (deck == "plain") null else tarot.bitmap(deck, tarot.trump(p), if (treeMode == "walk") 1104 else 552))
                    ?: ArArt.trumpDoor(p, lore.trump(p), listOf(lore.cell(p, "II"), lore.cell(p, "CLXXVII")).filter { it.isNotBlank() }.joinToString(" · "), lore.paths[p] ?: 0xFF808080, if (treeMode == "walk") 1024 else 512) }
                ?.let { b -> val d = t.door(p); val dw = dh * b.width / b.height
                    // a card from a deck carries no name of its own, so its title and attribution stand under it; the drawn doors already have them
                    val cap = if (doorTitles && deck != "plain") art("dc:$p") { ArArt.banner(lore.trump(p), listOf(listOf("Path $p", lore.cell(p, "II"), lore.cell(p, "CLXXVII")).filter { it.isNotBlank() }.joinToString(" · ")), lore.paths[p] ?: 0xFF808080, 640, 220) } else null
                    val ch = if (cap != null) dw * cap.height / cap.width else 0f
                    list += Quad(listOf(b), ArLens.upright(d.first, -d.second, ch + dh / 2, dw, dh, d.third + 180.0), 1, false)
                    if (cap != null) list += Quad(listOf(cap), ArLens.upright(d.first, -d.second, ch / 2, dw, ch, d.third + 180.0), 1, false) } }
            list }; layers["tree"] = out }
    LaunchedEffect(zoneSeph, tree) { val t = tree; val n = zoneSeph; if (t == null || n == null) { layers.remove("inside"); return@LaunchedEffect }
        val out = withContext(Dispatchers.Default) { val col = lore.seph[n] ?: 0xFF808080; val (sx, sz) = t.sephirah(n); val r = maxOf(1.1f, ArSpace.DISC * t.scale * 0.9f)
            val cards = listOf(Triple(lore.cell(n, "II"), listOf(lore.cell(n, "III"), lore.cell(n, "VII")), "name"), Triple("Divine name", listOf(lore.cell(n, "V")), "god"), Triple("Archangel", listOf(lore.cell(n, "XCIX")), "arch"),
                Triple("Angels", listOf(lore.cell(n, "C"), lore.cell(n, "CI")), "choir"), Triple("Gods", listOf("Egyptian: " + lore.cell(n, "XIX"), "Greek: " + lore.cell(n, "XXXIV"), "Roman: " + lore.cell(n, "XXXV")), "gods"),
                Triple("Magical image", listOf(lore.cell(n, "CXX"), "Perfume: " + lore.cell(n, "XLII"), "Stone: " + lore.cell(n, "XL")), "image"))
                .mapNotNull { (title, lines, k) -> art("in:$n:$k") { ArArt.banner(title, lines.filter { it.isNotBlank() && !it.endsWith(": ") } + "Liber 777", col, 640, 400) } }
            cards.mapIndexed { i, b -> val bearing = t.bearing + i * 360.0 / cards.size; val (de, dn) = dirE(bearing, r); Quad(listOf(b), ArLens.upright(sx + de, -sz + dn, 1.45f, 0.8f, 0.8f * b.height / b.width, bearing + 180.0), 1, false) } }
        layers["inside"] = out }
    // ---- a Tarot card standing before you ----
    LaunchedEffect(tarotAt, tarotCard, tarotHeight, deck) { val at = tarotAt; if (at == null) { layers.remove("tarot"); return@LaunchedEffect }
        val b = withContext(Dispatchers.Default) { art("card:$deck:$tarotCard") { tarot.bitmap(if (deck == "plain") "gs" else deck, tarotCard, 1104) } }
        if (b == null) { layers.remove("tarot"); return@LaunchedEffect }
        val (de, dn) = dirE(at.third, maxOf(1.2f, tarotHeight * 0.9f)); layers["tarot"] = listOf(Quad(listOf(b), ArLens.upright(at.first + de, at.second + dn, tarotHeight / 2 + (if (tarotHeight < 1f) 0.9f else 0.02f), tarotHeight * b.width / b.height, tarotHeight, at.third + 180.0), 1, false)) }
    // ---- a vision standing before you ----
    LaunchedEffect(vision, visionStep, visionAt) { val sc = vision; val at = visionAt; if (sc == null || at == null) { layers.remove("vision"); return@LaunchedEffect }
        val b = withContext(Dispatchers.Default) { val w = 900; val h = 1000; val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            CanvasDrawScope().draw(Density(2.2f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(android.graphics.Canvas(bmp)), androidx.compose.ui.geometry.Size(w.toFloat(), h.toFloat())) { sc.draw(this, visionStep.coerceIn(0, sc.steps.lastIndex), 0.6f) }; bmp }
        val (de, dn) = dirE(at.third, 2.2f); layers["vision"] = listOf(Quad(listOf(b), ArLens.upright(at.first + de, at.second + dn, 1.0f, 1.75f, 1.95f, at.third + 180.0), 1, false)) }

    // ---- steps: each counted step moves you 0.7 m the way the phone faces ----
    val stepAsk = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    DisposableEffect(treeMode) { val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager; val s = sm.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
        val l = object : SensorEventListener { override fun onSensorChanged(e: SensorEvent) { pos = ArLens.step(pos.first, pos.second, heading[0], 0.7f) }; override fun onAccuracyChanged(s: Sensor?, a: Int) {} }
        val on = treeMode != "none" && s != null && (android.os.Build.VERSION.SDK_INT < 29 || ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED)
        if (on) sm.registerListener(l, s, SensorManager.SENSOR_DELAY_NORMAL); onDispose { sm.unregisterListener(l) } }
    LaunchedEffect(Unit) { while (true) { delay(300); if (compass.has) { val h = ArSpace.heading(compass.matrix); heading[0] = h.magnetic; val t = ArSpace.norm(h.magnetic + declination)
            headingText = "Facing %.0f° %s".format(t, cardinal(t)) + if (compass.accuracy < SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM) " · compass unsteady: move the phone in a figure of eight, away from metal" else "" }
        else headingText = if (compass.available) "Reading the compass…" else "This phone has no compass sensor."
        val t = tree; if (t != null && treeMode != "none") { val s = t.sephirahAt(pos.first, -pos.second); zoneSeph = s; zonePath = if (s != null) null else t.pathAt(pos.first, -pos.second, 0.35f)?.takeIf { treeMode != "walk" || it == walkPath } } else { zoneSeph = null; zonePath = null } } }
    fun layWalk(path: Int, from: Int) { walkPath = path; walkFrom = from; treeMode = "walk"; tree = ArSpace.pathWalk(path, from, pos.first, -pos.second, heading[0])
        if (android.os.Build.VERSION.SDK_INT >= 29 && ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED) stepAsk.launch(Manifest.permission.ACTIVITY_RECOGNITION) }

    var frame by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) { var last = 0L; while (true) withFrameNanos { if (it - last >= 15_500_000L) { last = it; frame = it } } }     // 60 pictures a second is plenty; the screen's 120 would double the work
    // Compass AR must give the camera back when it closes: until 0.76 it kept it, and Full AR (ARCore) then had to fight it for the same camera
    val camRef = remember { arrayOfNulls<ProcessCameraProvider>(1) }; val camGone = remember { booleanArrayOf(false) }
    DisposableEffect(Unit) { onDispose { camGone[0] = true; ArDiag.cameraFreeAt = System.currentTimeMillis() + 900; runCatching { camRef[0]?.unbindAll() } } }
    val m = remember { FloatArray(9) }; val mat = remember { Matrix() }; val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG) }; val dst = remember { FloatArray(8) }; val src = remember { FloatArray(8) }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(modifier = Modifier.fillMaxSize(), factory = { c -> PreviewView(c).apply { scaleType = PreviewView.ScaleType.FILL_CENTER
            val future = ProcessCameraProvider.getInstance(c); future.addListener({ runCatching { val provider = future.get(); if (camGone[0]) return@runCatching; camRef[0] = provider; provider.unbindAll()
                provider.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, Preview.Builder().build().also { it.setSurfaceProvider(surfaceProvider) }) } }, ContextCompat.getMainExecutor(c)) } })
        Canvas(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { o -> val t = tree; val w = size.width.toFloat(); val h = size.height.toFloat()
                if (t == null || treeMode == "none") { pickSeph = null; pickPath = null; return@detectTapGestures }
                val f = ArLens.focalPx(lens.first, lens.second, h) * zoom; var best = 0.14f * w; var bs: Int? = null; var bp: Int? = null
                fun test(e: Float, n: Float, u: Float, sn: Int?, pn: Int?) { val q = ArLens.project(ArLens.P(e, n, u), m, pos.first, pos.second, eye, f, w / 2, h / 2) ?: return; val d = hypot(q.first - o.x, q.second - o.y); if (d < best) { best = d; bs = sn; bp = pn } }
                (1..10).forEach { n -> val c = t.sephirah(n); test(c.first, -c.second, 0f, n, null) }
                (if (treeMode == "walk") listOf(walkPath) else TreeOfLife.PATHS.keys.toList()).forEach { p -> val d = t.door(p); listOf(0.4f, 1.0f, 1.6f).forEach { u -> test(d.first, -d.second, u, null, p) } }
                pickSeph = bs; pickPath = bp } }) { frame.let { }
            if (!compass.has) return@Canvas
            for (i in 0 until 9) m[i] += (compass.matrix[i] - m[i]) * (if (m[0] == 0f && m[4] == 0f && m[8] == 0f) 1f else 0.35f)      // a little smoothing takes the tremor out
            val (pe, pn) = pos
            drawQuads(drawContext.canvas.nativeCanvas, layers.values.flatten(), m, pe, pn, eye, ArLens.focalPx(lens.first, lens.second, size.height) * zoom, size.width, size.height, (frame / 120_000_000L).toInt(), mat, paint, src, dst) }

        Column(Modifier.align(Alignment.TopCenter).fillMaxWidth().background(Color(0xAA000000)).statusBarsPadding().padding(horizontal = 10.dp, vertical = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { Text("Compass AR", color = Gold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                TextButton(onFull) { Text("Full AR") }; TextButton({ showPanel = !showPanel }) { Text(if (showPanel) "Hide" else "Controls") }; TextButton(onBack) { Text("Close") } }
            if (showPanel) Text("Things keep their compass direction and distance. Aim down for the circle; turn for each quarter. Tap a Sephirah's disc or a door to read about it; tap empty floor to put it away.", color = Color.White, fontSize = 12.sp)
            if (headingText.isNotBlank()) Text(headingText, color = Color(0xFFBFD4FF), fontSize = 12.sp)
            pickSeph?.let { zs -> ZoneCard("${zs}. ${TreeOfLife.SEPHIROTH[zs - 1]} · ${lore.cell(zs, "II")}", lore.sephirahRows(zs)) }
            pickPath?.let { zp -> ZoneCard("Path $zp · ${lore.cell(zp, "II")} · ${lore.trump(zp)}", listOf("Letter means" to lore.cell(zp, "III"), "Attribution" to lore.cell(zp, "CLXXVII"), "Trump title" to lore.cell(zp, "CLXXX"), "Design" to lore.cell(zp, "CLXXXI"))) }
        }
        if (showPanel) Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color(0xCC000000)).navigationBarsPadding().padding(8.dp)) {
            Chips(listOf("Circle", "Quarters", "Tree", "Tarot", "Vision", "Adjust").map { it to it }, tab) { tab = it }
            when (tab) {
                "Circle" -> { Chips(listOf(false to "No sky ring", true to "Sky ring: zodiac and planets as they stand now"), sky) { sky = it; sp.edit().putBoolean("sky", it).apply() }
                    if (sky) { val z = net.magnum.core.Settings.current.zone; val at = java.time.ZonedDateTime.now(z).plusMinutes(skyShift.toLong())
                        Text(if (skyShift == 0) "Sky ring shows the sky now. Slide to see it earlier or later today." else "Sky ring shows %s (%s%d h %02d min). It is not the sky now.".format(at.format(java.time.format.DateTimeFormatter.ofPattern("EEE HH:mm")), if (skyShift < 0) "-" else "+", kotlin.math.abs(skyShift) / 60, kotlin.math.abs(skyShift) % 60), color = if (skyShift == 0) Color.White else Color(0xFFFFC107), fontSize = 13.sp)
                        Slider(skyShift.toFloat(), { skyShift = (Math.round(it / 10f) * 10) }, valueRange = -720f..720f)
                        if (skyShift != 0) TextButton({ skyShift = 0 }) { Text("Back to now") } }
                    Chips(listOf("art" to "Circle of art", "heptameron" to "Heptameron, this hour", "nova" to "Nova Genesis (yours)", "goetia" to "Goetia (1904 plate)", "kos" to "Key of Solomon (fig. 2)", "none" to "None"), circle) { circle = it }
                    run { val extra = remember { ArExtra.list(ctx) }; if (extra.isNotEmpty()) { Text("More circles: your own versions, and plates from old books", color = Color.White, fontSize = 13.sp)
                        Chips(extra.map { it.key to it.title }, circle) { circle = it }
                        extra.firstOrNull { it.key == circle }?.let { e -> Text(e.source + (if (e.note.isNotBlank()) ". " + e.note else "") + (if (e.key.startsWith("plate:")) ". A printed plate, shown as printed: nothing redrawn." else ""), color = Color(0xFFD8CFA8), fontSize = 12.sp) } } }
                    Chips(listOf(6f, 7f, 9f, 11f).map { it to "${it.toInt()} ft" }, feet) { feet = it }
                    if (circle == "goetia") Chips(listOf(0 to "Triangle East", 1 to "South", 2 to "West", 3 to "North", -1 to "No triangle"), triangle) { triangle = it } }
                "Quarters" -> { Chips(listOf("none" to "None", "pentagram" to "Pentagrams", "hexagram" to "Hexagrams", "lesserhex" to "Lesser hexagram forms"), quarters) { quarters = it }
                    if (quarters == "pentagram") { Chips(listOf("lesser" to "Lesser", "greater" to "Greater", "supreme" to "Supreme"), rite) { rite = it }
                        if (rite == "greater") Chips(listOf("Fire", "Water", "Air", "Earth").map { it to it }, element) { element = it }
                        if (rite == "lesser") Chips(listOf(true to "With names and archangels", false to "Figures only"), names) { names = it } }
                    if (quarters == "hexagram") Chips(listOf("Saturn", "Jupiter", "Mars", "Sun", "Venus", "Mercury", "Moon").map { it to it }, planet) { planet = it }
                    if (quarters == "pentagram" || quarters == "hexagram") Chips(listOf(false to "Banishing", true to "Invoking"), invoking) { invoking = it }
                    if (quarters != "none") Chips(listOf(1.0f to "At arm's reach", 1.3f to "1.3 m", 2.0f to "2 m", feet * 0.1524f to "On the circle"), reach) { reach = it } }
                "Tree" -> { Chips(listOf("none" to "None", "whole" to "Whole Tree", "walk" to "Walk one path"), treeMode) { mo -> when (mo) { "none" -> { treeMode = mo; tree = null }
                        "whole" -> { treeMode = mo; tree = ArSpace.Tree(pos.first, -pos.second, heading[0], treeScale) }; else -> layWalk(32, 10) } }
                    if (treeMode == "whole") Chips(listOf(0.45f to "Room, 4.5 m", 1f to "Hall, 10 m", 2f to "Field, 20 m"), treeScale) { s -> treeScale = s; tree = tree?.copy(scale = s) }
                    if (treeMode == "walk") { val here = zoneSeph ?: walkFrom
                        Text("From ${TreeOfLife.SEPHIROTH[here - 1]}: face clear floor and choose a path. Your steps are counted; the Step button does the same by hand.", color = Color.White, fontSize = 12.sp)
                        Row(Modifier.horizontalScroll(rememberScrollState())) { TreeOfLife.PATHS.filter { it.value.first == here || it.value.second == here }.forEach { (p, ends) -> val to = if (ends.first == here) ends.second else ends.first
                            FilterChip(p == walkPath && here == walkFrom, { layWalk(p, here) }, { Text("$p ${TreeOfLife.letter(p)} ${lore.trump(p)} → ${TreeOfLife.SEPHIROTH[to - 1]}") }, Modifier.padding(2.dp)) } } }
                    if (treeMode != "none") Chips(tarot.decks.map { it.first to "${it.second} cards" } + ("plain" to "Plain doors"), deck) { deck = it }
                    if (treeMode != "none") Chips(listOf(0f to "Door size: as fits", 1f to "1 m", 1.5f to "1.5 m", 2f to "2 m"), doorSize) { doorSize = it; sp.edit().putFloat("door_size", it).apply() }
                    if (treeMode != "none" && deck != "plain") Chips(listOf(true to "Titles under the cards", false to "Cards alone"), doorTitles) { doorTitles = it; sp.edit().putBoolean("door_titles", it).apply() }
                    if (treeMode != "none") Row { Button({ pos = ArLens.step(pos.first, pos.second, heading[0], 0.7f) }, Modifier.padding(2.dp)) { Text("Step forward") }
                        OutlinedButton({ pos = ArLens.step(pos.first, pos.second, heading[0], -0.7f) }, Modifier.padding(2.dp)) { Text("Step back") }; OutlinedButton({ pos = 0f to 0f }, Modifier.padding(2.dp)) { Text("I am back at the start") } } }
                "Tarot" -> TarotPicker(tarot, if (deck == "plain") "gs" else deck, tarotCard, tarotHeight, { deck = it }, { tarotCard = it }, { tarotHeight = it }, { tarotAt = Triple(pos.first, pos.second, heading[0]) }, if (tarotAt != null) ({ tarotAt = null }) else null)
                "Vision" -> { Chips(listOf<Pair<net.magnum.ui.VisionScene?, String>>(null to "None", QABALISTIC_CROSS to "Qabalistic Cross", MIDDLE_PILLAR to "Middle Pillar", LBRP to "Lesser pentagram ritual"), vision) { v -> vision = v; visionStep = 0; visionAt = Triple(pos.first, pos.second, heading[0]) }
                    vision?.let { sc -> val (title, text) = sc.steps[visionStep.coerceIn(0, sc.steps.lastIndex)]
                        Text("${visionStep + 1} of ${sc.steps.size} · $title", color = Gold, fontSize = 14.sp); Text(text, color = Color.White, fontSize = 13.sp, maxLines = 5)
                        Row { OutlinedButton({ if (visionStep > 0) visionStep-- }, Modifier.padding(2.dp)) { Text("Back") }; Button({ if (visionStep < sc.steps.lastIndex) visionStep++ }, Modifier.padding(2.dp)) { Text("Next") }
                            OutlinedButton({ visionAt = Triple(pos.first, pos.second, heading[0]) }, Modifier.padding(2.dp)) { Text("Bring it before me") } } } }
                "Adjust" -> { Text("East is set by the compass, corrected for magnetic declination here (%.1f°). If metal nearby pulls it, face East and press the button, or nudge it.".format(declination), color = Color.White, fontSize = 12.sp)
                    Row(Modifier.horizontalScroll(rememberScrollState())) { Button({ turn = ArSpace.signed(heading[0] - (90.0 - declination)).toFloat() }, Modifier.padding(2.dp)) { Text("I am facing East") }
                        OutlinedButton({ turn = 0f }, Modifier.padding(2.dp)) { Text("Trust the compass") }
                        listOf(-15f, -1f, 1f, 15f).forEach { d -> OutlinedButton({ turn = ArSpace.signed((turn + d).toDouble()).toFloat() }, Modifier.padding(2.dp)) { Text((if (d > 0) "+" else "") + d.toInt() + "°") } } }
                    Text("How high you hold the phone (sets where the floor is):", color = Color.White, fontSize = 12.sp); Chips(listOf(1.1f to "1.1 m", 1.25f to "1.25 m", 1.4f to "1.4 m", 1.55f to "1.55 m", 1.7f to "1.7 m"), eye) { eye = it }
                    Text("If the pictures look too big or small against the room:", color = Color.White, fontSize = 12.sp); Slider(zoom, { zoom = it }, valueRange = 0.7f..1.4f) }
            }
        }
    }
}
