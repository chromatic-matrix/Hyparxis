package net.magnum.suite

import net.magnum.ui.FilterChip
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.ar.core.Anchor
import com.google.ar.core.Config
import com.google.ar.core.Frame
import com.google.ar.core.HitResult
import com.google.ar.core.Plane
import com.google.ar.core.Pose
import com.google.ar.core.Session
import com.google.ar.core.TrackingFailureReason
import com.google.ar.core.TrackingState
import io.github.sceneview.ar.ARSceneView
import io.github.sceneview.ar.rememberARCameraNode
import io.github.sceneview.ar.rememberARCameraStream
import io.github.sceneview.ar.rememberAREnvironment
import io.github.sceneview.rememberCollisionSystem
import io.github.sceneview.rememberEnvironmentLoader
import io.github.sceneview.rememberMainLightNode
import io.github.sceneview.rememberModelLoader
import io.github.sceneview.rememberOnGestureListener
import io.github.sceneview.rememberRenderer
import io.github.sceneview.rememberScene
import io.github.sceneview.rememberView
import androidx.compose.ui.viewinterop.AndroidView
import net.magnum.core.Kamea
import net.magnum.core.Pentagram
import net.magnum.ui.CrashLog
import net.magnum.ui.LBRP
import net.magnum.ui.MIDDLE_PILLAR
import net.magnum.ui.QABALISTIC_CROSS
import io.github.sceneview.ar.node.AnchorNode
import io.github.sceneview.math.Direction
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.math.Scale
import io.github.sceneview.math.Size
import io.github.sceneview.node.ImageNode
import io.github.sceneview.node.Node
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberMaterialLoader
import io.github.sceneview.rememberNodes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import android.opengl.EGL14
import kotlinx.coroutines.withContext
import net.magnum.arcana.loadPlates
import net.magnum.core.ArSpace
import net.magnum.core.AstroEngine
import net.magnum.core.CoreDb
import net.magnum.core.HeptameronCircle
import net.magnum.core.Settings
import net.magnum.core.StatementSigil
import net.magnum.core.TreeOfLife
import net.magnum.ui.ArArt
import net.magnum.ui.CircleOfArt
import net.magnum.ui.Gold
import net.magnum.ui.drawHeptameronCircle
import net.magnum.ui.loadCircleTables
import java.time.ZonedDateTime
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin

object ArCircleState { val open = mutableStateOf(false) }

/** The phone's compass: Android's rotation vector (gyroscope, accelerometer and magnetometer fused), kept as a device-to-East/North/Up matrix. */
internal class Compass(ctx: Context, private val fast: Boolean = true) : SensorEventListener {
    private val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val sensor: Sensor? = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    val matrix = FloatArray(9); @Volatile var has = false; @Volatile var accuracy = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM
    val available get() = sensor != null
    fun start() { sensor?.let { sm.registerListener(this, it, if (fast) SensorManager.SENSOR_DELAY_GAME else SensorManager.SENSOR_DELAY_UI) } }
    fun stop() = sm.unregisterListener(this)
    override fun onSensorChanged(e: SensorEvent) { SensorManager.getRotationMatrixFromVector(matrix, e.values.copyOf(minOf(4, e.values.size))); has = true }
    override fun onAccuracyChanged(s: Sensor?, a: Int) { accuracy = a }
}

private val CARDINALS = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
internal fun cardinal(deg: Double) = CARDINALS[(((deg + 22.5) % 360.0) / 45.0).toInt() % 8]
private val SEPH_PLANET = mapOf(3 to "saturn", 4 to "jupiter", 5 to "mars", 6 to "sun", 7 to "venus", 8 to "mercury", 9 to "moon")
internal val LESSER_HEX = listOf("fire", "earth", "air", "water")      // East, South, West, North: Regardie, The Golden Dawn, lesser ritual of the hexagram
private val ELEMENT_INK = mapOf("Fire" to 0xFFFF6A3D, "Water" to 0xFF4C8DFF, "Air" to 0xFFFFE066, "Earth" to 0xFF5BD06A)

internal fun asset(ctx: Context, file: String, maxDim: Int = 2048): Bitmap? = runCatching {
    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; net.magnum.ui.Packs.open(ctx, file).use { BitmapFactory.decodeStream(it, null, o) }
    var s = 1; while (maxOf(o.outWidth, o.outHeight) / s > maxDim) s *= 2
    net.magnum.ui.Packs.open(ctx, file).use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = s }) } }.getOrNull()

/** The Heptameron circle for this hour as a floor texture (drawn by the same code as its page), on a dark ground so the names read on any floor. */
internal fun heptameronBitmap(ctx: Context, px: Int = 2048): Bitmap? = runCatching {
    val t = loadCircleTables(ctx) ?: return null; val eng = AstroEngine(); val now = ZonedDateTime.now(Settings.current.zone); val h = eng.currentHour(now)
    val ruler = eng.dayRuler(if (h.isDay || h.start.toLocalTime().hour >= 12) h.start.toLocalDate() else h.start.toLocalDate().minusDays(1))
    val c = HeptameronCircle.compose(t, ruler, h.index, HeptameronCircle.seasonIndex(HeptameronCircle.SeasonRule.SUN_SIGN, eng.longitude("Sun", eng.time(now)), now.monthValue))
    val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888); val cv = android.graphics.Canvas(bmp); val k = px / 1024f
    cv.drawCircle(px / 2f, px / 2f, px * 0.49f, android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = 0xE60A0A14.toInt() })
    cv.scale(k, k)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(cv), androidx.compose.ui.geometry.Size(1024f, 1024f)) {
        drawHeptameronCircle(c, Gold, 0xFFF4EEDD.toInt(), 0xFF9A93B0.toInt()) }
    bmp }.getOrNull()

/** The owner's reduction sigil for a statement, as a texture: the line through the kept letters on the 5 by 5 grid (same rule as the Intent studio). */
private fun sigilBitmap(text: String, px: Int = 1024): Bitmap {
    val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888); val cv = android.graphics.Canvas(bmp); val cells = StatementSigil.cells(text)
    val st = px * 0.8f / 5f; val o = px * 0.1f; fun c(p: Pair<Int, Int>) = Offset(o + p.first * st + st / 2, o + p.second * st + st / 2)
    cv.drawCircle(px / 2f, px / 2f, px * 0.49f, android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = 0xE60A0A14.toInt() })
    val glow = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = 0x66FFD27A; strokeWidth = px * 0.035f; strokeCap = android.graphics.Paint.Cap.ROUND; style = android.graphics.Paint.Style.STROKE }
    val line = android.graphics.Paint(glow).apply { color = 0xFFFFE9B0.toInt(); strokeWidth = px * 0.012f }
    listOf(glow, line).forEach { p -> cells.zipWithNext().forEach { (a, b) -> cv.drawLine(c(a).x, c(a).y, c(b).x, c(b).y, p) } }
    cells.firstOrNull()?.let { cv.drawCircle(c(it).x, c(it).y, st * 0.13f, android.graphics.Paint(line).apply { style = android.graphics.Paint.Style.FILL }) }
    if (cells.size >= 2) { val a = c(cells[cells.size - 2]); val b = c(cells.last()); val l = hypot(b.x - a.x, b.y - a.y).coerceAtLeast(1f)
        val nx = -(b.y - a.y) / l * st * 0.2f; val ny = (b.x - a.x) / l * st * 0.2f; cv.drawLine(b.x - nx, b.y - ny, b.x + nx, b.y + ny, line) }
    return bmp
}

/** A planetary magic square as a tile: gold rules, the numbers as stored (every row, column and diagonal sums alike; the app's own check runs elsewhere). */
private fun kameaBitmap(grid: List<List<Int>>, px: Int = 1024, name: String = ""): Bitmap {
    val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888); val cv = android.graphics.Canvas(bmp); val n = grid.size.coerceAtLeast(1); val m = px * 0.06f; val cell = (px - 2 * m) / n
    cv.drawRoundRect(0f, 0f, px.toFloat(), px.toFloat(), px * 0.03f, px * 0.03f, android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = 0xF00A0A14.toInt() })
    val rule = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFD9B44A.toInt(); strokeWidth = px * 0.004f; style = android.graphics.Paint.Style.STROKE }
    for (i in 0..n) { cv.drawLine(m + i * cell, m, m + i * cell, px - m, rule); cv.drawLine(m, m + i * cell, px - m, m + i * cell, rule) }
    val num = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF6E9C4.toInt(); textAlign = android.graphics.Paint.Align.CENTER; textSize = cell * 0.42f; typeface = android.graphics.Typeface.SERIF }
    grid.forEachIndexed { r, row -> row.forEachIndexed { c, v -> cv.drawText(v.toString(), m + c * cell + cell / 2, m + r * cell + cell / 2 - (num.ascent() + num.descent()) / 2, num) } }
    // the sigil of a name: its letters as numbers (A to Z as 1 to 9, reduced to fit the square), joined in order; a ring where it starts, a bar where it ends (the same rule as the Magic squares page)
    val cells = if (name.isBlank()) emptyList() else Kamea.trace(Kamea.prepare(name, Kamea.Prep.ALL, Kamea::western), grid, true).cells
    if (cells.isNotEmpty()) { fun ctr(p: Pair<Int, Int>) = Offset(m + p.second * cell + cell / 2, m + p.first * cell + cell / 2)
        val glow = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = 0x70FF5A3C; strokeWidth = px * 0.03f; strokeCap = android.graphics.Paint.Cap.ROUND; style = android.graphics.Paint.Style.STROKE }
        val line = android.graphics.Paint(glow).apply { color = 0xFFFFFFFF.toInt(); strokeWidth = px * 0.009f }
        listOf(glow, line).forEach { p -> cells.zipWithNext().forEach { (a, b) -> cv.drawLine(ctr(a).x, ctr(a).y, ctr(b).x, ctr(b).y, p) } }
        cv.drawCircle(ctr(cells.first()).x, ctr(cells.first()).y, cell * 0.17f, line)
        if (cells.size >= 2) { val a = ctr(cells[cells.size - 2]); val b = ctr(cells.last()); val l = hypot(b.x - a.x, b.y - a.y).coerceAtLeast(1f)
            val nx = -(b.y - a.y) / l * cell * 0.2f; val ny = (b.x - a.x) / l * cell * 0.2f; cv.drawLine(b.x - nx, b.y - ny, b.x + nx, b.y + ny, line) } }
    return bmp
}

private data class Thing(val group: String, val key: String, val title: String, val source: String, val make: (Context) -> Bitmap?)
private data class Working(val name: String, val lines: List<String>)

@Composable
fun ArCircleScreen(onBack: () -> Unit) = ArStudioScreen(onBack)

/**
 * The AR studio (owner direction 14 Dec 2026). One tap fixes where the operator stands; everything is then laid out round that spot:
 * a circle on the floor turned to the true compass East, the pentagrams or hexagrams standing at the four quarters, the Tree of Life to
 * walk (the whole Tree, or one path at walking size with its door), and figures set on a table or wall. Nothing is recorded or sent.
 */
/**
 * What the AR studio knows about its own session, for the fault report. ARCore's FatalException carries no reason, but ARCore runs inside
 * this app's process, so its own log lines can be read back from the app's log; they say what actually failed.
 */
object ArDiag {
    @Volatile var minFrameNanos = 15_500_000L; @Volatile var focusPref = "device"; @Volatile var deviceFocus = "FIXED"; @Volatile var ratePref = 60; @Volatile var cameraPref = "default"; @Volatile var drawn = 0; @Volatile var workMs = 0f
    /** Compass AR holds the camera through CameraX; ARCore must not start until it has let go (and the other way about). */
    @Volatile var cameraFreeAt = 0L
    fun load(sp: android.content.SharedPreferences) { focusPref = sp.getString("lab_focus", "device") ?: "device"; ratePref = sp.getInt("lab_rate", 60); cameraPref = sp.getString("lab_camera", "default") ?: "default"; minFrameNanos = if (ratePref == 30) 32_000_000L else 15_500_000L }
    /** Google's advice is to track with the focus mode the phone's own default session asks for; SceneView overrides it with autofocus, and 0.75 forced fixed. Now it is the phone's default unless the Lab says otherwise. */
    fun focus(): Config.FocusMode = when (focusPref) { "auto" -> Config.FocusMode.AUTO; "fixed" -> Config.FocusMode.FIXED; else -> runCatching { Config.FocusMode.valueOf(deviceFocus) }.getOrDefault(Config.FocusMode.FIXED) }
    @Volatile var closing = false; @Volatile var settings = "not read"; @Volatile var jumps = 0; @Volatile var stalls = 0; @Volatile var camFrames = 0
    /** The camera's own account of recent pictures: exposure (ms), sensitivity (ISO), focus distance (dioptres) and autofocus state, newest last. Long exposures mean blur; a changing focus distance means the lens is moving. */
    val shots = ArrayDeque<String>()
    @Volatile var light = -1f; @Volatile var torch = false; @Volatile var torchNote = "not asked"; @Volatile var torchWanted = false; @Volatile var planes = 0; @Volatile var travel = 0f; @Volatile var lookDown = 0f; @Volatile var floorWait = 0f; @Volatile var speed = 0f; @Volatile var placedBy = "nothing placed"
    @Volatile var opened = 0L; @Volatile var frames = 0; @Volatile var tracking = "not started"; @Volatile var problem = "none"; @Volatile var firstTracked = 0L
    fun reset() { travel = 0f; floorWait = 0f; lookDown = 0f; drawn = 0; workMs = 0f; jumps = 0; stalls = 0; camFrames = 0; settings = "not read"; synchronized(shots) { shots.clear() }; light = -1f; speed = 0f; placedBy = "nothing placed"; opened = System.currentTimeMillis(); frames = 0; tracking = "not started"; problem = "none"; firstTracked = 0L }
    fun readSettings(s: Session) { settings = runCatching { val c = s.config; val cc = s.cameraConfig
        "focus ${c.focusMode}, torch ${c.flashMode}, planes ${c.planeFindingMode}, instant placement ${c.instantPlacementMode}, light ${c.lightEstimationMode}, depth ${c.depthMode}; camera ${cc.cameraId} ${cc.imageSize} at ${cc.fpsRange} fps, texture ${cc.textureSize}" }.getOrElse { "could not be read: ${it.message}" } }
    fun arcore(ctx: Context): String = runCatching { ctx.packageManager.getPackageInfo("com.google.ar.core", 0).let { "${it.versionName} (${androidx.core.content.pm.PackageInfoCompat.getLongVersionCode(it)})" } }.getOrDefault("not installed or not visible")
    /** This app's own recent log: lines from ARCore or the camera, and every warning or error. Only this app's lines are readable; nothing leaves the phone. */
    fun ownLog(max: Int = 70): String = runCatching { val p = ProcessBuilder("logcat", "-d", "-t", "2500", "-v", "time").redirectErrorStream(true).start()
        val lines = p.inputStream.bufferedReader().useLines { it.toList() }; runCatching { p.destroy() }
        val key = Regex("arcore|ar_core|ArSession|ar/core|ARCore|camera|Camera|tango|motion_tracking|vio|imu|FATAL|egl|EGL|GL_|gralloc|Filament", RegexOption.IGNORE_CASE)
        // counts over the whole buffer for the lines that tell the causes apart, then the newest matching lines
        val tell = listOf("Camera to IMU clock offset", "CAM_IMU_DESYNC", "Failed to register sensor", "VioFaultDetector", "Reset the map", "kNotTracking", "adf_T_vio", "RANSAC failed", "insufficient", "motion blur")
        val counts = tell.mapNotNull { t -> lines.count { it.contains(t, true) }.takeIf { it > 0 }?.let { "$t x$it" } }.joinToString(", ").ifBlank { "none of the tell-tale lines" }
        "Counted in ${lines.size} log lines: $counts\n" + lines.filter { l -> (key.containsMatchIn(l) && !l.contains("getInterlacedFlag")) || Regex("\\s[EF]/").containsMatchIn(l) }.takeLast(max).joinToString("\n") { it.take(230) } }.getOrElse { "could not read the log: ${it.message}" }
    fun report(ctx: Context, e: Throwable, crumb: String): String {
        val now = System.currentTimeMillis(); val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager; val mi = android.app.ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        val thermal = runCatching { if (android.os.Build.VERSION.SDK_INT >= 29) (ctx.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager).currentThermalStatus.toString() else "?" }.getOrDefault("?")
        val v = runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "?"
        val text = buildString {
            appendLine("AR fault report · Hyparxis $v · ${java.time.ZonedDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm xxx"))}")
            appendLine("Showing: $crumb")
            appendLine("Session: ${(now - opened) / 1000.0} s after opening, $frames frames, tracking $tracking" + (if (firstTracked > 0) ", first tracked after ${(firstTracked - opened) / 1000.0} s" else ", never tracked") + ", last tracking problem $problem")
            appendLine("Light: " + (if (light < 0) "not measured" else "%.2f of 1 (below about 0.20 is too dim for steady tracking)".format(light)) + ", torch: $torchNote · floors found: $planes (phone moved ${"%.2f".format(travel)} m while tracking, pointing ${"%.0f".format(lookDown)}° below level, ${"%.0f".format(floorWait)} s without a floor) · camera speed by ARCore %.2f m/s · placed by $placedBy · drawing ${1_000_000_000L / (minFrameNanos + 1_200_000L)} per second".format(speed))
            appendLine("Session settings as ARCore reports them: $settings")
            appendLine("Engine: SceneView 2.3.0 over Filament · focus asked for $focusPref (device default $deviceFocus) · draw rate $ratePref a second · camera set-up $cameraPref · drawn $drawn frames, last frame's work %.1f ms".format(workMs))
            appendLine("Camera pictures $camFrames · world jumps over 5 cm: $jumps · main-thread stalls over 50 ms: $stalls")
            appendLine("Last camera pictures (exposure ms / ISO / focus dioptres / autofocus state): " + synchronized(shots) { shots.joinToString("  ") }.ifBlank { "not available" })
            appendLine("Google Play Services for AR: ${arcore(ctx)} · ARCore client 1.58.0 · SceneView 2.3.0")
            appendLine("Phone: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL} · Android ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT}) · $SOC")
            appendLine("Memory: native heap ${android.os.Debug.getNativeHeapAllocatedSize() / 1048576} MB, Java ${(Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / 1048576} MB, phone free ${mi.availMem / 1048576} MB of ${mi.totalMem / 1048576}" + (if (mi.lowMemory) " LOW" else "") + " · thermal status $thermal")
            appendLine("Exception: ${e.javaClass.name}: ${e.message ?: "(no message)"} · thrown at " + e.stackTrace.filter { it.className.startsWith("com.google.ar") || it.className.startsWith("io.github.sceneview") || it.className.startsWith("net.magnum") }.take(6).joinToString(" < ") { "${it.className.substringAfterLast('.')}.${it.methodName}" })
            appendLine("ARCore, camera and error lines from this app's log, newest last:"); append(ownLog()) }
        runCatching { java.io.File(ctx.filesDir, "ar_fault_report.txt").writeText(text) }
        runCatching { CrashLog.note(ctx, e, "AR studio, kept running.\n" + text.take(5000)) }
        return text
    }
    fun last(ctx: Context): String = runCatching { java.io.File(ctx.filesDir, "ar_fault_report.txt").readText() }.getOrDefault("")
}
private val SOC: String get() = if (android.os.Build.VERSION.SDK_INT >= 31) android.os.Build.SOC_MODEL else ""

/**
 * The AR studio has two engines. Full AR (ARCore) fixes things to real surfaces and follows you as you walk. Compass AR needs only the
 * camera and the compass: it cannot find surfaces, but it cannot be stopped by an ARCore fault either. If ARCore faults, nothing restarts
 * by itself (a new session started while the old one is still closing only faults again): the report is shown, with the choice of what next.
 */
@Composable
fun ArStudioScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current; val sp = remember { ctx.getSharedPreferences("ar_studio", Context.MODE_PRIVATE) }
    var mode by remember { mutableStateOf(sp.getString("mode", "full") ?: "full") }
    var epoch by remember { mutableIntStateOf(0) }; var fault by remember { mutableStateOf<String?>(null) }; var recovering by remember { mutableStateOf(false) }; var recovered by remember { mutableStateOf(false) }; val faults = remember { mutableListOf<Long>() }
    fun choose(m: String) { mode = m; sp.edit().putString("mode", m).apply(); fault = null; recovering = false; recovered = false }
    val f = fault
    when {
        mode == "lite" -> ArGate(40) { ArLiteScreen(onBack) { choose("full"); epoch++ } }
        // one fault: wait for the dead session to close, then start again and set everything back at your feet; a second within two minutes: stop and ask
        recovering -> { LaunchedEffect(epoch) { delay(1200); var n = 0; while (ArDiag.closing && n++ < 100) delay(100); delay(400); recovering = false; recovered = true; epoch++ }
            Column(Modifier.fillMaxSize().background(Color(0xFF0A0A14)).padding(24.dp), verticalArrangement = Arrangement.Center) {
                Text("AR lost its footing", color = Gold, fontSize = 22.sp)
                Text("ARCore stopped tracking and has to start again. It restarts in a moment and sets your layout back at your feet. Dim light and quick movement are what usually cause this.", color = Color.White, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
                Row(Modifier.padding(top = 12.dp)) { OutlinedButton({ choose("lite") }) { Text("Use Compass AR instead") }; TextButton(onBack) { Text("Close") } } } }
        f != null -> FaultPanel(f, { fault = null; epoch++ }, { choose("lite") }, onBack)
        else -> key(epoch) { ArGate(150) { ArStudioBody(onBack, if (recovered) "AR started again after losing its footing. Your layout is being set back at your feet." else "", recovered, { choose("lite") }, { recovered = false; epoch++ }) { e, crumb ->
            val report = ArDiag.report(ctx, e, crumb); val now = System.currentTimeMillis(); faults += now
            if (faults.count { now - it < 120_000 } >= 2) fault = report else recovering = true } } }
    }
}

@Composable
private fun FaultPanel(report: String, retry: () -> Unit, lite: () -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current; var ready by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(1200); var n = 0; while (ArDiag.closing && n++ < 100) delay(100); ready = true }          // the stopped session must finish closing before another may start
    Column(Modifier.fillMaxSize().background(Color(0xFF0A0A14)).statusBarsPadding().navigationBarsPadding().padding(16.dp)) {
        Text("Full AR stopped", color = Gold, fontSize = 22.sp)
        Text("ARCore, Google's AR service on this phone, reported an internal error. The app kept running. Compass AR below shows the same circles, pentagrams and Tree without ARCore.", color = Color.White, fontSize = 14.sp, modifier = Modifier.padding(vertical = 8.dp))
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            Button(lite, Modifier.padding(2.dp)) { Text("Use Compass AR") }
            OutlinedButton(retry, Modifier.padding(2.dp), enabled = ready) { Text(if (ready) "Try full AR again" else "Closing the session…") }
            OutlinedButton({ (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("AR fault report", report))
                android.widget.Toast.makeText(ctx, "Report copied", android.widget.Toast.LENGTH_SHORT).show() }, Modifier.padding(2.dp)) { Text("Copy report") }
            TextButton(onBack) { Text("Close") } }
        Text("The report (also in the crash log). It holds ARCore's own log lines, which say what failed:", color = Color(0xFFCFC6A8), fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
        Text(report, color = Color(0xFFBFD4FF), fontSize = 12.sp, lineHeight = 15.sp, modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()))
    }
}

/** SceneView's AR view with the whole frame guarded: an exception from ARCore or from our own per-frame code stops this view and reports, instead of crashing the app. */
private class SafeARSceneView(context: Context, activity: androidx.activity.ComponentActivity?, lifecycle: androidx.lifecycle.Lifecycle, engine: com.google.android.filament.Engine,
    modelLoader: io.github.sceneview.loaders.ModelLoader, materialLoader: io.github.sceneview.loaders.MaterialLoader, environmentLoader: io.github.sceneview.loaders.EnvironmentLoader,
    scene: com.google.android.filament.Scene, view: com.google.android.filament.View, renderer: com.google.android.filament.Renderer, cameraNode: io.github.sceneview.ar.node.ARCameraNode,
    mainLightNode: io.github.sceneview.node.LightNode?, environment: io.github.sceneview.environment.Environment, collisionSystem: io.github.sceneview.collision.CollisionSystem,
    cameraStream: io.github.sceneview.ar.camera.ARCameraStream?, sessionConfiguration: (Session, Config) -> Unit, onSessionFailed: (Exception) -> Unit,
    onGestureListener: io.github.sceneview.gesture.GestureDetector.OnGestureListener?, private val onFault: (Throwable) -> Unit
) : ARSceneView(context, null, 0, 0, activity, lifecycle, engine, modelLoader, materialLoader, environmentLoader, scene, view, renderer, cameraNode, mainLightNode, environment, true, collisionSystem,
    cameraStream, setOf(),
    // one known camera set-up every run: 30 pictures a second, no depth sensor, no second camera
    { s: Session -> if (ArDiag.cameraPref != "filtered") s.cameraConfig else runCatching { s.getSupportedCameraConfigs(com.google.ar.core.CameraConfigFilter(s).setTargetFps(java.util.EnumSet.of(com.google.ar.core.CameraConfig.TargetFps.TARGET_FPS_30))
        .setDepthSensorUsage(java.util.EnumSet.of(com.google.ar.core.CameraConfig.DepthSensorUsage.DO_NOT_USE)).setStereoCameraUsage(java.util.EnumSet.of(com.google.ar.core.CameraConfig.StereoCameraUsage.DO_NOT_USE))).first() }.getOrElse { s.cameraConfig } },
    sessionConfiguration, null, null,
    // SceneView 2.3.0 switches autofocus back on every time the session resumes; this runs after it and puts the chosen focus back (and the torch, if wanted)
    { s: Session -> runCatching { s.configure(s.config.apply { focusMode = ArDiag.focus(); flashMode = if (ArDiag.torchWanted) Config.FlashMode.TORCH else Config.FlashMode.OFF }) }; ArDiag.readSettings(s) },
    null, onSessionFailed, null, onGestureListener, null, null) {
    private var dead = false; private var last = 0L; private var prev = 0L
    init {
        // SceneView's light estimator builds a new lighting object on every camera picture and never frees it; our pictures are not lit by it, so it goes
        runCatching { lightEstimator?.destroy() }; lightEstimator = null
    }
    private var gone = false; private var work = 0f
    override fun onFrame(frameTimeNanos: Long) { if (dead || gone) return
        if (prev != 0L && frameTimeNanos - prev > 50_000_000L) ArDiag.stalls++; prev = frameTimeNanos
        if (frameTimeNanos - last < ArDiag.minFrameNanos) return; last = frameTimeNanos
        val t0 = System.nanoTime()
        try { ArGl.current(); super.onFrame(frameTimeNanos) } catch (e: Exception) { dead = true; runCatching { session?.pause() }; if (!gone) onFault(e) }
        work = work * 0.9f + (System.nanoTime() - t0) / 1e6f * 0.1f; ArDiag.workMs = work; ArDiag.drawn++ }
    /**
     * ARCore closes on a background thread and takes a few seconds; nothing new may start until it has. The frame that was already queued
     * when the view was destroyed must do nothing: the 0.75 report fits such a frame running once more against a dead engine and being counted as a fault.
     */
    override fun destroy() { if (gone) return; gone = true; dead = true; ArDiag.closing = true; runCatching { super.destroy() }
        Thread { var n = 0; while (runCatching { session != null }.getOrDefault(false) && n++ < 150) Thread.sleep(100); ArDiag.closing = false }.start() }
}

/**
 * One drawing engine and one graphics context for the life of the app. Making and destroying them every time AR opened was where a
 * closing session and an opening one could trip over each other (the 0.75 report shows Filament "double free" lines and then
 * EGL_BAD_CONTEXT on a session's first update, which is what that would look like).
 */
internal object ArGl {
    private var display: android.opengl.EGLDisplay? = null; private var surface: android.opengl.EGLSurface? = null; private var context: android.opengl.EGLContext? = null; private var eng: com.google.android.filament.Engine? = null
    fun engine(): com.google.android.filament.Engine { eng?.let { current(); return it }
        val d = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY); EGL14.eglInitialize(d, null, 0, null, 0)
        val configs = arrayOfNulls<android.opengl.EGLConfig>(1); val n = IntArray(1)
        EGL14.eglChooseConfig(d, intArrayOf(EGL14.EGL_RENDERABLE_TYPE, 0x40, EGL14.EGL_NONE), 0, configs, 0, 1, n, 0)
        val c = EGL14.eglCreateContext(d, configs[0], EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE), 0)
        val sf = EGL14.eglCreatePbufferSurface(d, configs[0], intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE), 0)
        check(EGL14.eglMakeCurrent(d, sf, sf, c)) { "The graphics context could not be made current." }
        display = d; surface = sf; context = c
        return io.github.sceneview.SceneView.createEngine(c).also { eng = it } }
    /** ARCore draws the camera picture through whichever graphics context is current on this thread: make sure it is ours. */
    fun current() { val c = context ?: return; if (EGL14.eglGetCurrentContext() != c) EGL14.eglMakeCurrent(display, surface, surface, c) }
}

/** Nothing that uses the camera starts until the last user has let go of it: a closing ARCore session takes seconds, and Compass AR's camera a moment. */
@Composable
private fun ArGate(tenths: Int, content: @Composable () -> Unit) {
    fun busy() = ArDiag.closing || System.currentTimeMillis() < ArDiag.cameraFreeAt
    var ready by remember { mutableStateOf(!busy()) }
    LaunchedEffect(Unit) { var n = 0; while (busy() && n++ < tenths) delay(100); ready = true }
    if (ready) content() else Column(Modifier.fillMaxSize().background(Color(0xFF0A0A14)).padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("Getting the camera ready", color = Gold, fontSize = 20.sp); Text("The last AR view is still letting go of the camera. This takes a few seconds.", color = Color.White, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp)) }
}

/** A line of live readings, refreshed once a second, so slowness can be seen as numbers and not guessed at. */
@Composable
private fun ArHud() { var t by remember { mutableStateOf("readings start in a second") }
    LaunchedEffect(Unit) { var d0 = ArDiag.drawn; var c0 = ArDiag.camFrames; var t0 = System.nanoTime()
        while (true) { delay(1000); val now = System.nanoTime(); val sec = (now - t0) / 1e9f
            t = "drawn %.0f/s · camera %.0f/s · work %.1f ms · stalls %d · jumps %d · floors %d · %s%s · light %s · focus %s".format((ArDiag.drawn - d0) / sec, (ArDiag.camFrames - c0) / sec, ArDiag.workMs, ArDiag.stalls, ArDiag.jumps, ArDiag.planes,
                ArDiag.tracking, if (ArDiag.problem != "none") " (${ArDiag.problem})" else "", if (ArDiag.light < 0f) "?" else "%.2f".format(ArDiag.light), ArDiag.focusPref)
            d0 = ArDiag.drawn; c0 = ArDiag.camFrames; t0 = now } }
    Text(t, color = Color(0xFF9BE8A0), fontSize = 11.sp, lineHeight = 14.sp) }

@Composable
private fun SafeARScene(modifier: Modifier, engine: com.google.android.filament.Engine, materialLoader: io.github.sceneview.loaders.MaterialLoader, childNodes: List<Node>, planeRenderer: Boolean,
    sessionConfiguration: (Session, Config) -> Unit, onSessionFailed: (Exception) -> Unit, onTrackingFailureChanged: (TrackingFailureReason?) -> Unit, onSessionUpdated: (Session, Frame) -> Unit,
    onTouchEvent: (MotionEvent, io.github.sceneview.collision.HitResult?) -> Boolean, onView: (android.view.SurfaceView) -> Unit, onFault: (Throwable) -> Unit) {
    val modelLoader = rememberModelLoader(engine); val environmentLoader = rememberEnvironmentLoader(engine); val cameraStream = rememberARCameraStream(materialLoader)
    val view = rememberView(engine) { io.github.sceneview.SceneView.createView(engine).apply { antiAliasing = com.google.android.filament.View.AntiAliasing.NONE; dithering = com.google.android.filament.View.Dithering.NONE } }; val renderer = rememberRenderer(engine); val scene = rememberScene(engine); val environment = rememberAREnvironment(engine)
    val mainLightNode = rememberMainLightNode(engine); val cameraNode = rememberARCameraNode(engine); val collisionSystem = rememberCollisionSystem(view); val gestures = rememberOnGestureListener()
    val activity = LocalContext.current as? androidx.activity.ComponentActivity; val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    val made = remember { arrayOfNulls<SafeARSceneView>(1) }
    AndroidView(modifier = modifier, factory = { c -> SafeARSceneView(c, activity, lifecycle, engine, modelLoader, materialLoader, environmentLoader, scene, view, renderer, cameraNode, mainLightNode, environment,
            collisionSystem, cameraStream, sessionConfiguration, onSessionFailed, gestures, onFault).also { made[0] = it; onView(it) } },
        update = { v -> v.childNodes = childNodes; v.planeRenderer.isEnabled = planeRenderer; v.onTrackingFailureChanged = onTrackingFailureChanged; v.onSessionUpdated = onSessionUpdated; v.onTouchEvent = onTouchEvent },
        onReset = {}, onRelease = { v -> v.destroy() })
    // declared last so it is undone first: the view (and its ARCore session) stops before the loaders, camera stream and scene it draws with are destroyed
    DisposableEffect(Unit) { onDispose { made[0]?.destroy() } }
}

@Composable
private fun ArStudioBody(onBack: () -> Unit, note: String, recover: Boolean, onLite: () -> Unit, restart: () -> Unit, onFault: (Throwable, String) -> Unit) {
    val ctx = LocalContext.current; val view = LocalView.current
    var granted by remember { mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(Unit) { if (!granted) ask.launch(Manifest.permission.CAMERA) }
    if (!granted) { Column(Modifier.fillMaxSize().background(Color.Black).padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("The AR studio needs the camera to see the room. Nothing is recorded or sent.", color = Color.White)
        Button({ ask.launch(Manifest.permission.CAMERA) }, Modifier.padding(top = 12.dp)) { Text("Allow the camera") }
        TextButton(onBack) { Text("Back") } }; return }

    val engine = remember { ArGl.engine() }; val materialLoader = rememberMaterialLoader(engine); val nodes = rememberNodes()
    val core = remember { CoreDb.get(ctx) }
    val compass = remember { Compass(ctx, fast = false) }        // the slower rate is plenty for finding East and leaves the motion sensors to ARCore
    DisposableEffect(Unit) { compass.start(); onDispose { compass.stop() } }
    val declination = remember { runCatching { GeomagneticField(Settings.current.lat.toFloat(), Settings.current.lon.toFloat(), 0f, System.currentTimeMillis()).declination.toDouble() }.getOrDefault(0.0) }
    val north = remember { ArSpace.Mean() }
    val cam = remember { FloatArray(4) }                         // camera x, y, z in the AR world and the bearing the operator faces
    val frameRef = remember { arrayOfNulls<Frame>(1) }; val sessionRef = remember { arrayOfNulls<Session>(1) }
    // Pictures already made, most recently used last; at most about 70 MB is kept (dropped ones are simply made again when wanted).
    val cache = remember { java.util.Collections.synchronizedMap(LinkedHashMap<String, Bitmap>(32, 0.75f, true)) }
    fun art(key: String, make: () -> Bitmap?): Bitmap? = cache[key] ?: make()?.also { b -> synchronized(cache) { cache[key] = b
        var total = cache.values.sumOf { it.allocationByteCount.toLong() }; val it = cache.entries.iterator()
        while (total > 70L * 1048576 && it.hasNext()) { val e = it.next(); if (e.key != key) { total -= e.value.allocationByteCount; it.remove() } } } }
    val crumb = remember { ArDiag.load(ctx.getSharedPreferences("ar_studio", Context.MODE_PRIVATE)); ArDiag.reset(); arrayOf("just opened, nothing placed") }

    // ---- what is laid out ----
    var placed by remember { mutableStateOf<AnchorNode?>(null) }
    var pivot by remember { mutableStateOf<Node?>(null) }            // child of the anchor; its -Z axis is turned to East
    var east by remember { mutableDoubleStateOf(0.0) }               // bearing of East in the AR world
    var eastBy by remember { mutableStateOf("") }
    val layers = remember { mutableMapOf<String, List<Node>>() }
    val items = remember { mutableStateListOf<AnchorNode>() }
    var status by remember { mutableStateOf(note.ifBlank { "Move the phone slowly over the floor until it is found, then tap the spot where you will stand." }) }
    var headingText by remember { mutableStateOf("") }
    val sp = remember { ctx.getSharedPreferences("ar_studio", Context.MODE_PRIVATE) }      // the studio opens as you left it
    var tab by remember { mutableStateOf(sp.getString("tab_full", "Circle") ?: "Circle") }; var showPanel by remember { mutableStateOf(true) }
    LaunchedEffect(tab) { sp.edit().putString("tab_full", tab).apply() }   // the studio opens on the tab it was left on
    var triangle by remember { mutableIntStateOf(sp.getInt("triangle", 0)) }           // the Goetia's triangle: quarter it lies towards (0 East .. 3 North), -1 none
    var sky by remember { mutableStateOf(sp.getBoolean("sky", false)) }; var skyShift by remember { mutableIntStateOf(0) }   // minutes from now for the sky ring
    var circle by remember { mutableStateOf(sp.getString("circle", "art") ?: "art") }; var feet by remember { mutableFloatStateOf(sp.getFloat("feet", CircleOfArt.FEET.toFloat())) }
    var quarters by remember { mutableStateOf(sp.getString("quarters", "none") ?: "none") }; var rite by remember { mutableStateOf(sp.getString("rite", "lesser") ?: "lesser") }; var invoking by remember { mutableStateOf(sp.getBoolean("invoking", false)) }
    var element by remember { mutableStateOf(sp.getString("element", "Fire") ?: "Fire") }; var planet by remember { mutableStateOf(sp.getString("planet", "Saturn") ?: "Saturn") }; var reach by remember { mutableFloatStateOf(sp.getFloat("reach", 1.3f)) }; var names by remember { mutableStateOf(sp.getBoolean("names", true)) }
    LaunchedEffect(circle, feet, quarters, rite, invoking, element, planet, reach, names, triangle) { sp.edit().putString("circle", circle).putFloat("feet", feet).putString("quarters", quarters).putString("rite", rite).putBoolean("invoking", invoking)
        .putString("element", element).putString("planet", planet).putFloat("reach", reach).putBoolean("names", names).putInt("triangle", triangle).apply() }
    var tree by remember { mutableStateOf<ArSpace.Tree?>(null) }; var treeMode by remember { mutableStateOf("none") }; var treeScale by remember { mutableFloatStateOf(1f) }
    var doorSize by remember { mutableFloatStateOf(ctx.getSharedPreferences("ar_studio", Context.MODE_PRIVATE).getFloat("door_size", 0f)) }; var doorTitles by remember { mutableStateOf(ctx.getSharedPreferences("ar_studio", Context.MODE_PRIVATE).getBoolean("door_titles", true)) }
    var doors by remember { mutableStateOf(true) }; var walkPath by remember { mutableIntStateOf(32) }; var walkFrom by remember { mutableIntStateOf(10) }
    var zoneSeph by remember { mutableStateOf<Int?>(null) }; var zonePath by remember { mutableStateOf<Int?>(null) }
    var thing by remember { mutableStateOf<Thing?>(null) }; var thingCm by remember { mutableFloatStateOf(15f) }; var standUp by remember { mutableStateOf(false) }
    val tarot = remember { ArTarot(ctx, core) }; var deck by remember { mutableStateOf(ctx.getSharedPreferences("ar_studio", Context.MODE_PRIVATE).getString("deck", "gs") ?: "gs") }
    var tarotCard by remember { mutableStateOf("The Fool") }; var tarotHeight by remember { mutableFloatStateOf(2.0f) }; var tarotAt by remember { mutableStateOf<Triple<Float, Float, Double>?>(null) }
    var hud by remember { mutableStateOf(ctx.getSharedPreferences("ar_studio", Context.MODE_PRIVATE).getBoolean("lab_hud", true)) }; var focusPref by remember { ArDiag.load(ctx.getSharedPreferences("ar_studio", Context.MODE_PRIVATE)); mutableStateOf(ArDiag.focusPref) }
    var ratePref by remember { mutableIntStateOf(ArDiag.ratePref) }; var cameraPref by remember { mutableStateOf(ArDiag.cameraPref) }; val labScope = rememberCoroutineScope()
    var torchMode by remember { mutableStateOf(ctx.getSharedPreferences("ar_studio", Context.MODE_PRIVATE).getString("torch", "auto") ?: "auto") }; var torch by remember { mutableStateOf(torchMode == "on") }; val dimSince = remember { longArrayOf(0L) }; var hint by remember { mutableStateOf("") }; val eye = remember { ctx.getSharedPreferences("ar_studio", Context.MODE_PRIVATE).getFloat("lite_eye", 1.4f) }
    val live = remember { FloatArray(6) }                        // light, last x, y, z, last timestamp (s), speed
    var vision by remember { mutableStateOf<net.magnum.ui.VisionScene?>(null) }; var visionStep by remember { mutableIntStateOf(0) }; var visionAt by remember { mutableStateOf<Triple<Float, Float, Double>?>(null) }
    var working by remember { mutableStateOf<Working?>(null) }

    // ---- Liber 777 rows for the Tree (first value of each column; correspondences as printed, not identities) ----
    val rows = remember { (1..32).associateWith { n -> buildMap<String, String> { runCatching { core.t777Row(n.toString()) }.getOrDefault(emptyList()).forEach { putIfAbsent(it[0], it[2]) } } } }
    fun cell(n: Int, col: String) = rows[n]?.get(col)?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
    fun colour(n: Int, col: String): Long = runCatching { TreeOfLife.swatch(cell(n, col)).colors.firstOrNull() }.getOrNull() ?: 0xFF808080
    val sephColours = remember { (1..10).associateWith { colour(it, "XVI") } }; val pathColours = remember { (11..32).associateWith { colour(it, "XV") } }
    fun trump(p: Int) = cell(p, "XIV").substringBefore("—").trim()

    // ---- node helpers ----
    // floor pictures get a fixed drawing order and a centimetre between them, so overlapping ones cannot swap as you move
    fun flat(b: Bitmap, w: Float, h: Float, x: Float, z: Float, topBearing: Double, lift: Float = 0.01f, order: Int = 2) =
        ImageNode(materialLoader = materialLoader, bitmap = b, size = Size(w, 0f, h), normal = Direction(y = 1f)).apply { position = Position(x, lift, z); rotation = Rotation(y = ArSpace.floorYaw(topBearing)); runCatching { setPriority(order) } }
    /** An anchor's node: ARCore's small corrections are eased in; a jump of the whole world (over 5 cm) is taken at once instead of sliding, and counted. */
    fun anchorNode(an: Anchor): AnchorNode = AnchorNode(engine, an).apply { updateAnchorPose = false; smoothTransformSpeed = 6f
        onUpdated = { a -> if (a.trackingState == TrackingState.TRACKING) { val t = a.pose.translation; val wp = worldPosition; val d = hypot(hypot(t[0] - wp.x, t[1] - wp.y), t[2] - wp.z)
            if (d > 0.05f) ArDiag.jumps++; isSmoothTransformEnabled = d <= 0.05f; pose = a.pose } } }
    fun upright(b: Bitmap, w: Float, h: Float, x: Float, z: Float, yCentre: Float, faceBearing: Double) =
        ImageNode(materialLoader = materialLoader, bitmap = b, size = Size(w, h, 0f), normal = Direction(z = 1f)).apply { position = Position(x, yCentre, z); rotation = Rotation(y = ArSpace.faceYaw(faceBearing)) }
    /** Destroys a node, its children first, and then its material: SceneView's own destroy frees neither children nor the material instance. */
    fun kill(n: Node) { n.childNodes.toList().forEach { kill(it) }; val mi = runCatching { (n as? ImageNode)?.materialInstance }.getOrNull()
        runCatching { n.onFrame = null; n.destroy() }; mi?.let { runCatching { materialLoader.destroyMaterialInstance(it) } } }
    fun clearLayer(name: String) { layers.remove(name)?.forEach { kill(it) } }
    fun setLayer(name: String, parent: Node?, list: List<Node>) { clearLayer(name)
        if (parent == null) { list.forEach { kill(it) }; return }; list.forEach { parent.addChildNode(it) }; layers[name] = list }
    fun localCam(): Pair<Float, Float>? = placed?.let { a -> val p = a.worldPosition; (cam[0] - p.x) to (cam[2] - p.z) }
    fun compassSteady() = compass.available && north.count >= 30 && north.steadiness > 0.9
    fun alignByCompass() { if (compassSteady()) { east = ArSpace.norm(north.value + 90.0); eastBy = "compass" } else { east = cam[3].toDouble(); eastBy = "facing"
        status = "The compass is not steady here (metal or magnets nearby). East is set to where you face: turn to face East and press \"I am facing East\", or drag to turn." } }

    // ---- circle on the floor ----
    // the zodiac ring of the real sky round the circle; in pivot space East is bearing 0, so true North is at minus 90; redrawn each minute
    LaunchedEffect(pivot, sky, feet, skyShift) { val p = pivot; if (p == null || !sky) { clearLayer("sky"); return@LaunchedEffect }
        while (true) { val bmp = withContext(Dispatchers.Default) { runCatching { ArArt.skyRing(net.magnum.core.Sky.ring(net.magnum.core.Settings.current, java.time.ZonedDateTime.now(net.magnum.core.Settings.current.zone).plusMinutes(skyShift.toLong())), 2048) }.getOrNull() }
            val size = (feet * 0.3048f + 0.3f) / 0.67f
            if (bmp != null) setLayer("sky", p, listOf(flat(bmp, size, size, 0f, 0f, -90.0, 0.006f, 1)))
            delay(60_000) } }
    LaunchedEffect(pivot, circle, feet, triangle) { val p = pivot ?: return@LaunchedEffect; crumb[0] = "circle $circle, ${feet.toInt()} ft"
        synchronized(cache) { cache.keys.filter { it.startsWith("c:") && it != "c:$circle" }.forEach { cache.remove(it) } }
        val bmp = withContext(Dispatchers.Default) { when (circle) { "art" -> art("c:art") { CircleOfArt.bitmap(ctx, 2048) }; "heptameron" -> art("c:heptameron") { heptameronBitmap(ctx) }
            "nova" -> art("c:nova") { asset(ctx, "ar/nova_genesis.webp", 2048) }
            "goetia" -> art("c:goetia") { ArCircles.goetiaCircle(2048) }; "kos" -> art("c:kos") { ArCircles.keyOfSolomonCircle(2048) }; else -> ArExtra.find(ctx, circle)?.let { e -> art("c:$circle") { ArExtra.load(ctx, e) } } } }
        val tri = if (circle == "goetia" && triangle >= 0) withContext(Dispatchers.Default) { art("tri") { ArCircles.goetiaTriangle(1024) } } else null
        val ext = when (circle) { "goetia" -> ArCircles.GOETIA_EXTENT; "kos" -> ArCircles.KEY_EXTENT; else -> 1f }
        clearLayer("circle"); val m = feet * 0.3048f * ext
        // the triangle: three feet across for a nine-foot circle, its base two feet from the circle, its apex towards the spirit's quarter (The Goetia, "The Magical Triangle of Solomon")
        val triNode = tri?.let { t -> val u = feet / 9f * 0.3048f; val side = 3f * u; val dist = feet / 2f * 0.3048f + 2f * u + side * 0.2887f; val b = 90.0 * triangle; val (dx, dz) = ArSpace.dir(b)
            flat(t, side * ArCircles.TRIANGLE_EXTENT, side * ArCircles.TRIANGLE_EXTENT, dx * dist, dz * dist, b, 0.012f, 2) }
        setLayer("circle", p, listOfNotNull(bmp?.let { flat(it, m, m, 0f, 0f, 0.0) }, triNode))
        if (circle != "none" && bmp == null) status = "That circle is not in this build." }
    // ---- figures at the four quarters (pivot space: East is bearing 0). Each flame is three drawings shown in turn, so it flickers. ----
    LaunchedEffect(pivot, quarters, rite, invoking, element, planet, reach, names) { val p = pivot ?: return@LaunchedEffect; crumb[0] = "quarters $quarters $rite"
        // per quarter: a list of figures (left to right as the operator faces it), each a list of flicker frames
        val figs: List<List<List<Bitmap>>> = withContext(Dispatchers.Default) { when (quarters) {
            "pentagram" -> ArSpace.pentagramElements(rite, element).map { e -> listOfNotNull(
                if (rite == "supreme") Pentagram.spiritIsActive(e).let { act -> (0..2).mapNotNull { f -> art("sp:$act:$invoking:$f") { ArArt.spiritPentagram(act, invoking, 640, f) } } } else null,
                (0..2).mapNotNull { f -> art("p:$e:$invoking:$f") { ArArt.pentagram(e, invoking, 640, f) } }) }
            "hexagram" -> List(4) { listOf(listOfNotNull(art("h:$planet:$invoking") { ArArt.hexagram(planet, invoking, 768) })) }
            "lesserhex" -> LESSER_HEX.map { e -> listOf(listOfNotNull(art("lh:$e") { asset(ctx, "hexagrams/lesser_$e.webp", 768) })) }
            else -> emptyList() } }
        clearLayer("quarters"); val out = mutableListOf<Node>()
        figs.forEachIndexed { k, row -> val (x, z, bearing) = ArSpace.quarter(0.0, k, reach); val (lx, lz) = ArSpace.dir(bearing - 90.0)
            row.filter { it.isNotEmpty() }.let { shown -> shown.forEachIndexed { i, frames -> val off = (i - (shown.size - 1) / 2f) * 0.95f; val h = if (shown.size > 1) 0.9f else 1f
                val trio = frames.map { b -> upright(b, h * b.width / b.height, h, x - lx * off, z - lz * off, 1.35f, bearing + 180.0) }
                if (trio.size > 1) { trio.forEachIndexed { f, n -> n.isVisible = f == 0 }; val phase = k * 37 + i * 11
                    trio[0].onFrame = { t -> val show = ((t / 120_000_000L + phase) % trio.size).toInt(); trio.forEachIndexed { f, n -> if (n.isVisible != (f == show)) n.isVisible = f == show } } }
                out += trio } } }
        // the lesser ritual: the name vibrated at each quarter and the archangel who stands there (East, South, West, North), above the figure
        if (quarters == "pentagram" && rite == "lesser" && names) { val cards = withContext(Dispatchers.Default) { (0..3).map { k -> art("qn:$k") { ArArt.banner("${CircleOfArt.QUARTER_NAMES[k]}  ${CircleOfArt.QUARTER_LATIN[k]}",
                listOf("${ArSpace.QUARTERS[k]} · ${CircleOfArt.ARCHANGELS[k].first} ${CircleOfArt.ARCHANGELS[k].second}"), listOf(0xFFF2D94E, 0xFFE0402E, 0xFF3B6FE0, 0xFF8C8A3A)[k], 640, 300) } } }
            cards.forEachIndexed { k, b -> b ?: return@forEachIndexed; val (x, z, bearing) = ArSpace.quarter(0.0, k, reach); out += upright(b, 0.9f, 0.9f * b.height / b.width, x, z, 2.15f, bearing + 180.0) } }
        setLayer("quarters", p, out) }
    LaunchedEffect(pivot, east) { pivot?.rotation = Rotation(y = ArSpace.floorYaw(east)) }
    // ---- the Tree ----
    LaunchedEffect(placed, tree, doors, treeMode, deck, doorSize, doorTitles) { val a = placed ?: return@LaunchedEffect; val t = tree; ctx.getSharedPreferences("ar_studio", Context.MODE_PRIVATE).edit().putString("deck", deck).apply(); crumb[0] = "tree $treeMode" + (if (treeMode == "walk") " path $walkPath" else "") + (if (doors) " with doors" else "")
        if (t == null || treeMode == "none") { setLayer("tree", null, emptyList()); setLayer("doors", null, emptyList()); return@LaunchedEffect }
        val floor = withContext(Dispatchers.Default) { art("tree") { ArArt.treeFloor(sephColours, pathColours, 2048) } } ?: return@LaunchedEffect
        val shown = if (treeMode == "walk") listOf(walkPath) else TreeOfLife.PATHS.keys.toList()
        clearLayer("tree"); clearLayer("doors")
        val floorNode = if (treeMode == "walk") { val (sa, sb) = TreeOfLife.PATHS.getValue(walkPath); val pa = TreeOfLife.POS.getValue(sa); val pb = TreeOfLife.POS.getValue(sb)
            val x0 = (minOf(pa.first, pb.first) - 0.75f).coerceAtLeast(-1.9f); val x1 = (maxOf(pa.first, pb.first) + 0.75f).coerceAtMost(1.9f)
            val y0 = (minOf(pa.second, pb.second) - 0.75f).coerceAtLeast(ArSpace.FLOOR_TOP); val y1 = (maxOf(pa.second, pb.second) + 0.75f).coerceAtMost(ArSpace.FLOOR_TOP + ArSpace.FLOOR_H)
            val px = floor.width / ArSpace.FLOOR_W; val crop = withContext(Dispatchers.Default) { Bitmap.createBitmap(floor, ((x0 + 1.9f) * px).toInt().coerceAtLeast(0), ((y0 - ArSpace.FLOOR_TOP) * px).toInt().coerceAtLeast(0),
                ((x1 - x0) * px).toInt().coerceAtMost(floor.width - ((x0 + 1.9f) * px).toInt()), ((y1 - y0) * px).toInt().coerceAtMost(floor.height - ((y0 - ArSpace.FLOOR_TOP) * px).toInt())) }
            val c = t.world((x0 + x1) / 2, (y0 + y1) / 2); flat(crop, (x1 - x0) * t.scale, (y1 - y0) * t.scale, c.first, c.second, t.bearing, 0.022f, 3) }
        else t.centre.let { c -> flat(floor, ArSpace.FLOOR_W * t.scale, ArSpace.FLOOR_H * t.scale, c.first, c.second, t.bearing, 0.022f, 3) }
        setLayer("tree", a, listOf(floorNode))
        val dh = if (doorSize > 0f) doorSize else if (treeMode == "walk") 2.0f else (1.25f * t.scale).coerceIn(0.5f, 2.1f)
        val made = if (!doors) emptyList() else withContext(Dispatchers.Default) { shown.map { p -> p to art("d:$p:$treeMode:$deck") { (if (deck == "plain") null else tarot.bitmap(deck, tarot.trump(p), if (treeMode == "walk") 1104 else 552))
                ?: ArArt.trumpDoor(p, trump(p), listOf(cell(p, "II"), cell(p, "CLXXVII")).filter { it.isNotBlank() }.joinToString(" · "), pathColours[p] ?: 0xFF808080, if (treeMode == "walk") 1024 else 512) } } }
        // a card from a deck carries no name of its own, so its title and attribution stand on a strip under it (the drawn doors already have them)
        val caps = if (!doors || !doorTitles || deck == "plain") emptyMap() else withContext(Dispatchers.Default) { shown.associateWith { p -> art("dc:$p") { ArArt.banner(trump(p), listOf(listOf("Path $p", cell(p, "II"), cell(p, "CLXXVII")).filter { it.isNotBlank() }.joinToString(" · ")), pathColours[p] ?: 0xFF808080, 640, 220) } } }
        setLayer("doors", a, made.flatMap { (p, b) -> b ?: return@flatMap emptyList(); val d = t.door(p); val w = dh * b.width / b.height; val (ox, oz) = ArSpace.dir(d.third); val cap = caps[p]; val ch = if (cap != null) w * cap.height / cap.width else 0f
            // on the whole Tree each door has one face, towards the walker coming up from the higher-numbered Sephirah; a single walked path gets both faces
            listOfNotNull(upright(b, w, dh, d.first - ox * 0.01f, d.second - oz * 0.01f, ch + dh / 2, d.third + 180.0), if (treeMode == "walk") upright(b, w, dh, d.first + ox * 0.01f, d.second + oz * 0.01f, ch + dh / 2, d.third) else null,
                cap?.let { upright(it, w, ch, d.first - ox * 0.01f, d.second - oz * 0.01f, ch / 2, d.third + 180.0) }, if (treeMode == "walk") cap?.let { upright(it, w, ch, d.first + ox * 0.01f, d.second + oz * 0.01f, ch / 2, d.third) } else null) }) }
    // ---- inside a Sephirah: the names stand round you ----
    LaunchedEffect(placed, zoneSeph, tree) { val a = placed; val t = tree; val n = zoneSeph
        if (a == null || t == null || n == null) { setLayer("inside", null, emptyList()); return@LaunchedEffect }
        crumb[0] = "inside Sephirah $n ($treeMode)"
        val col = sephColours[n] ?: 0xFF808080
        val cards: List<Bitmap> = withContext(Dispatchers.Default) { listOf(
            Triple(cell(n, "II"), listOf(cell(n, "III"), cell(n, "VII")), "name"), Triple("Divine name", listOf(cell(n, "V")), "god"),
            Triple("Archangel", listOf(cell(n, "XCIX")), "arch"), Triple("Angels", listOf(cell(n, "C"), cell(n, "CI")), "choir"),
            Triple("Gods", listOf("Egyptian: " + cell(n, "XIX"), "Greek: " + cell(n, "XXXIV"), "Roman: " + cell(n, "XXXV")), "gods"),
            Triple("Magical image", listOf(cell(n, "CXX"), "Perfume: " + cell(n, "XLII"), "Stone: " + cell(n, "XL")), "image"))
            .mapNotNull { (title, lines, k) -> art("in:$n:$k") { ArArt.banner(title, lines.filter { it.isNotBlank() && !it.endsWith(": ") } + "Liber 777", col, 640, 400) } } +
            (SEPH_PLANET[n]?.let { pl -> listOf("seal", "intelligence", "daemon").mapNotNull { art("seal:$pl:$it") { asset(ctx, "seals/${pl}_$it.webp", 512) } } } ?: emptyList()) }
        clearLayer("inside"); val (sx, sz) = t.sephirah(n); val r = maxOf(1.1f, ArSpace.DISC * t.scale * 0.9f)
        setLayer("inside", a, cards.mapIndexed { i, b -> val bearing = t.bearing + i * 360.0 / cards.size; val (dx, dz) = ArSpace.dir(bearing); val w = 0.8f; val h = w * b.height / b.width
            upright(b, w, h, sx + dx * r, sz + dz * r, 1.45f, bearing + 180.0) }) }
    // ---- a vision standing before you, life-size: the same drawings as the ritual pages, one step at a time ----
    LaunchedEffect(placed, vision, visionStep, visionAt) { val a = placed; val sc = vision; val at = visionAt
        if (a == null || sc == null || at == null) { setLayer("vision", null, emptyList()); return@LaunchedEffect }
        crumb[0] = "vision ${sc.title} step $visionStep"
        val b = withContext(Dispatchers.Default) { synchronized(cache) { cache.keys.filter { it.startsWith("v:") }.forEach { cache.remove(it) } }
            art("v:${sc.title}:$visionStep") { val w = 900; val h = 1000; val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                CanvasDrawScope().draw(Density(2.2f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(android.graphics.Canvas(bmp)), androidx.compose.ui.geometry.Size(w.toFloat(), h.toFloat())) { sc.draw(this, visionStep.coerceIn(0, sc.steps.lastIndex), 0.6f) }; bmp } } ?: return@LaunchedEffect
        clearLayer("vision"); val (dx, dz) = ArSpace.dir(at.third); setLayer("vision", a, listOf(upright(b, 1.75f, 1.95f, at.first + dx * 2.2f, at.second + dz * 2.2f, 1.0f, at.third + 180.0))) }
    // ---- a Tarot card standing before you: door-sized to walk up to, or smaller to sit before ----
    LaunchedEffect(placed, tarotAt, tarotCard, tarotHeight, deck) { val a = placed; val at = tarotAt
        if (a == null || at == null) { setLayer("tarot", null, emptyList()); return@LaunchedEffect }
        crumb[0] = "tarot card $tarotCard, ${tarotHeight} m"
        val b = withContext(Dispatchers.Default) { art("card:$deck:$tarotCard") { tarot.bitmap(if (deck == "plain") "gs" else deck, tarotCard, 1104) } }
        if (b == null) { status = "That deck has no picture for $tarotCard."; setLayer("tarot", null, emptyList()); return@LaunchedEffect }
        clearLayer("tarot"); val w = tarotHeight * b.width / b.height; val (dx, dz) = ArSpace.dir(at.third); val dist = maxOf(1.2f, tarotHeight * 0.9f)
        setLayer("tarot", a, listOf(upright(b, w, tarotHeight, at.first + dx * dist, at.second + dz * dist, tarotHeight / 2 + (if (tarotHeight < 1f) 0.9f else 0.02f), at.third + 180.0))) }
    // ---- slow loop: compass read-out and where the operator stands on the Tree ----
    var sessionUp by remember { mutableStateOf(false) }; val lastTs = remember { longArrayOf(0L) }; var planeCount by remember { mutableIntStateOf(0) }; val beat = remember { intArrayOf(0) }; val arView = remember { arrayOfNulls<android.view.SurfaceView>(1) }
    val tried = remember { booleanArrayOf(false) }; val feetFn = remember { arrayOfNulls<() -> Boolean>(1) }
    LaunchedEffect(torch, sessionUp) { ArDiag.torchWanted = torch; val s = sessionRef[0]; if (s == null) { ArDiag.torchNote = if (torch) "asked for, session not ready" else "off"; return@LaunchedEffect }
        val err = runCatching { s.configure(s.config.apply { flashMode = if (torch) Config.FlashMode.TORCH else Config.FlashMode.OFF; focusMode = ArDiag.focus() }) }.exceptionOrNull()
        val got = runCatching { s.config.flashMode.name }.getOrDefault("?")
        val unit = runCatching { (ctx.getSystemService(Context.CAMERA_SERVICE) as android.hardware.camera2.CameraManager).getCameraCharacteristics(s.cameraConfig.cameraId).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) }.getOrNull()
        ArDiag.torch = got == "TORCH"; ArDiag.torchNote = (if (torch) "asked on" else "asked off") + ", ARCore reports $got" + (if (unit == false) ", this camera has no flash unit" else "") + (err?.let { ", error ${it.javaClass.simpleName}" } ?: "")
        if (torch && got != "TORCH") status = "ARCore did not switch the torch on (it reports $got). For now the fix for a dim room is a lamp; Compass AR needs no light."
        ArDiag.readSettings(s) }
    LaunchedEffect(Unit) { while (true) { delay(300)
        headingText = when { !compass.available -> "No compass in this phone: face East and press \"I am facing East\"."
            north.count < 30 -> "Reading the compass…"
            else -> { val h = ArSpace.norm(cam[3] - north.value); "Facing %.0f° %s · compass %s".format(h, cardinal(h), if (north.steadiness > 0.9 && compass.accuracy >= SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM) "steady" else "unsteady: move the phone in a figure of eight, away from metal") } }
        // light, torch, heat, and setting the layout back after a restart
        ArDiag.light = live[0]; ArDiag.speed = live[5]
        // Light on Auto: two seconds of dimness turns the torch on, and it stays on (switching it off again would only make it dim again)
        if (torchMode == "auto" && !torch) { if (live[0] in 0f..0.2f) { if (dimSince[0] == 0L) dimSince[0] = System.currentTimeMillis() else if (System.currentTimeMillis() - dimSince[0] > 2000) { torch = true; status = "The room is dim for AR, so the torch is on (Light: Auto). Tap Light to change it." } } else dimSince[0] = 0L }
        hint = when { ArDiag.tracking != "TRACKING" && ArDiag.frames > 60 -> "AR is finding its footing: move the phone slowly; point at things with detail, not a blank wall."
            live[0] in 0f..0.2f -> "It is dim for full AR (light %.1f). ARCore needs to see detail: a second lamp helps most, the torch helps some; move slowly. For candlelit work Compass AR needs no light.".format(live[0])
            planeCount == 0 && placed == null && ArDiag.floorWait > 6f && ArDiag.travel < 0.3f -> "No floor found yet, and the phone has hardly moved (%.0f cm). AR finds a floor only by seeing it from two places: point the phone down at the floor and take one slow step to the side.".format(ArDiag.travel * 100)
            planeCount == 0 && placed == null && ArDiag.floorWait > 6f && ArDiag.lookDown < 20f -> "No floor found yet: the phone is pointing too level (%.0f° down). Tilt it down at the floor, about halfway between level and straight down, and move slowly.".format(ArDiag.lookDown)
            planeCount == 0 && placed == null && ArDiag.floorWait > 18f -> "Still no floor after %.0f s and %.1f m of movement. A plain floor gives AR nothing to hold: lay a patterned cloth or a few sheets of paper where the circle will go, or tap to place the circle by the phone's height.".format(ArDiag.floorWait, ArDiag.travel)
            live[5] > 1.2f -> "The phone is moving fast for AR in this light: slow down and the overlays stay put."
            else -> "" }
        runCatching { val th = if (android.os.Build.VERSION.SDK_INT >= 29) (ctx.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager).currentThermalStatus else 0
            if (th >= 3 && hint.isBlank()) hint = "The phone is hot (thermal status $th): AR may stumble. Rest it a minute, or use Compass AR, which is far lighter." }
        if (recover && placed == null && !tried[0] && ArDiag.tracking == "TRACKING" && ArDiag.frames > 45) { tried[0] = true; feetFn[0]?.invoke() }
        if (beat[0]++ % 3 == 0) runCatching { val s = sessionRef[0] ?: return@runCatching
            val floors = s.getAllTrackables(Plane::class.java).filter { it.trackingState == TrackingState.TRACKING && it.subsumedBy == null && it.type == Plane.Type.HORIZONTAL_UPWARD_FACING }
            ArDiag.planes = floors.size; if (planeCount != floors.size) planeCount = floors.size
            if (floors.isEmpty() && ArDiag.tracking == "TRACKING") ArDiag.floorWait += 0.9f else if (floors.isNotEmpty()) ArDiag.floorWait = 0f
            val pn = placed
            if (pn != null && ArDiag.placedBy == "the phone's height" && ArDiag.tracking == "TRACKING") { val wp = pn.worldPosition
                val under = floors.filter { abs(it.centerPose.ty() - wp.y) < 0.5f && it.isPoseInPolygon(Pose.makeTranslation(wp.x, it.centerPose.ty(), wp.z)) }.minByOrNull { abs(it.centerPose.ty() - wp.y) }
                if (under != null) { val y = under.centerPose.ty(); val old = pn.anchor; pn.anchor = under.createAnchor(Pose.makeTranslation(wp.x, y, wp.z)); runCatching { old.detach() }
                    ArDiag.placedBy = "the phone's height, then settled on a found floor"; crumb[0] = "settled on a found floor"
                    status = "ARCore found the floor under your layout, so it now sits on it (%s by %.0f cm).".format(if (y > wp.y) "raised" else "lowered", abs(y - wp.y) * 100) } } }
        val t = tree; val lc = localCam()
        if (t != null && lc != null && treeMode != "none") { val s = t.sephirahAt(lc.first, lc.second); zoneSeph = s
            zonePath = if (s != null) null else t.pathAt(lc.first, lc.second, 0.35f)?.takeIf { treeMode != "walk" || it == walkPath } } else { zoneSeph = null; zonePath = null } } }

    fun layWalk(path: Int, from: Int) { val lc = localCam() ?: return; walkPath = path; walkFrom = from; treeMode = "walk"; tree = ArSpace.pathWalk(path, from, lc.first, lc.second, cam[3].toDouble())
        val to = TreeOfLife.PATHS.getValue(path).let { if (it.first == from) it.second else it.first }
        status = "Path $path, ${trump(path)}: from ${TreeOfLife.SEPHIROTH[from - 1]} walk through the door to ${TreeOfLife.SEPHIROTH[to - 1]}, ${"%.1f".format(ArSpace.WALK)} m ahead." }
    /** Fixes the spot the operator stands on, and turns the layout to East. Poses are eased so small corrections by ARCore do not show as jitter. */
    fun place(an: Anchor, how: String) { val node = anchorNode(an); val pv = Node(engine); node.addChildNode(pv); nodes += node
        alignByCompass(); pv.rotation = Rotation(y = ArSpace.floorYaw(east)); placed = node; pivot = pv; ArDiag.placedBy = how; crumb[0] = "placed by $how"
        status = (if (how == "a found floor") "Placed on the floor ARCore found" else "Placed by the phone's height, no surface needed (set for ${"%.2f".format(eye)} m; change it under Compass AR, Adjust)") +
            (if (eastBy == "compass") " and turned to true East by the compass (declination %.1f°).".format(declination) else ".") + " Drag sideways to fine-tune." }
    /** No surface needed: the floor is taken to be the phone's height below the camera, straight down. */
    fun placeAtFeet(): Boolean { val s = sessionRef[0] ?: return false
        if (ArDiag.tracking != "TRACKING") { status = "AR has not found its footing yet: move the phone slowly from side to side over something with detail."; return false }
        val an = runCatching { s.createAnchor(Pose.makeTranslation(cam[0], cam[1] - eye, cam[2])) }.getOrNull() ?: return false; place(an, "the phone's height"); return true }
    feetFn[0] = { placeAtFeet() }
    /** Where a tap points when no surface is found: the point about a metre along that line of sight (ARCore's instant placement). */
    fun rayPoint(f: Frame, e: MotionEvent): FloatArray? = runCatching { f.hitTestInstantPlacement(e.x, e.y, 1.0f).firstOrNull()?.hitPose?.translation }.getOrNull()
    fun anchorAt(hit: HitResult): Anchor? = runCatching { val pose = Pose.makeTranslation(hit.hitPose.translation)
        (hit.trackable as? Plane)?.createAnchor(pose) ?: sessionRef[0]?.createAnchor(pose) }.getOrNull()
    fun tap(e: MotionEvent) { val f = frameRef[0] ?: return; val hits = runCatching { f.hitTest(e) }.getOrDefault(emptyList())
        val setting = (tab == "Table" && thing != null) || (tab == "Candle" && working != null)
        if (setting) { val hit = hits.firstOrNull { h -> (h.trackable as? Plane)?.isPoseInPolygon(h.hitPose) ?: true }
            val an = (if (hit != null) anchorAt(hit) else rayPoint(f, e)?.let { pt -> runCatching { sessionRef[0]?.createAnchor(Pose.makeTranslation(pt)) }.getOrNull() }) ?: run { status = "AR has not found its footing there yet: move the phone slowly over it."; return }
            val node = anchorNode(an); val facing = cam[3].toDouble()
            val wall = standUp; crumb[0] = if (tab == "Candle") "setting a candle card" else "setting ${thing?.title} at ${thingCm.toInt()} cm"
            if (tab == "Candle") { val w = working!!; val b = ArArt.candleGuide(w.name, w.lines, 0xFFE8C878, 1024); node.addChildNode(upright(b, 0.25f, 0.5f, 0f, 0f, 0.25f, facing + 180.0)) }
            else { val th = thing!!; val b = art("t:${th.key}") { th.make(ctx) } ?: run { status = "That figure could not be opened."; kill(node); return }
                val w = thingCm / 100f; val h = w * b.height / b.width
                node.addChildNode(if (wall) upright(b, w, h, 0f, 0f, h / 2, facing + 180.0) else flat(b, w, h, 0f, 0f, facing, 0.002f)) }
            nodes += node; items += node; status = (if (hit != null) "Set down on the surface." else "No surface found there, so it is set about a metre along your line of sight. More light gives exact placing.") + " Tap again for another; \"Clear\" lifts them all."; return }
        if (placed != null) return
        val hit = hits.firstOrNull { h -> (h.trackable as? Plane)?.let { p -> p.type == Plane.Type.HORIZONTAL_UPWARD_FACING && p.isPoseInPolygon(h.hitPose) } == true }
        if (hit != null) { anchorAt(hit)?.let { place(it, "a found floor") } ?: run { status = "AR lost its footing just then: move the phone slowly and tap again." }; return }
        // no floor found under the tap: take the floor to be the phone's height below the camera and put the spot where the tap points on it
        val pt = rayPoint(f, e); val dy = if (pt != null) pt[1] - cam[1] else 0f
        if (pt == null || dy > -0.15f) { status = "Aim the phone down at the floor and tap, or press \"Place at my feet\"."; return }
        val k = eye / -dy; val an = runCatching { sessionRef[0]?.createAnchor(Pose.makeTranslation(cam[0] + (pt[0] - cam[0]) * k, cam[1] - eye, cam[2] + (pt[2] - cam[2]) * k)) }.getOrNull() ?: run { status = "AR has not found its footing yet: move the phone slowly from side to side, then tap again."; return }
        place(an, "the phone's height") }

    val down = remember { FloatArray(3) }   // x at touch down, last x, dragging flag
    Box(Modifier.fillMaxSize()) {
        SafeARScene(modifier = Modifier.fillMaxSize(), engine = engine, materialLoader = materialLoader, childNodes = nodes, planeRenderer = planeCount > 0 && (placed == null || tab == "Table" || tab == "Candle"),
            // The lightest session that does the job: floors and tables only, no depth map, plain light estimate. Our pictures are unlit, and
            // nothing uses depth yet, so the heavier modes only cost memory and battery.
            sessionConfiguration = { _, config ->
                config.planeFindingMode = Config.PlaneFindingMode.HORIZONTAL
                config.lightEstimationMode = Config.LightEstimationMode.AMBIENT_INTENSITY
                config.depthMode = Config.DepthMode.DISABLED
                ArDiag.deviceFocus = config.focusMode.name; config.focusMode = ArDiag.focus()                                 // autofocus changes the lens while ARCore measures with it; fixed focus is what tracking wants
                config.instantPlacementMode = Config.InstantPlacementMode.LOCAL_Y_UP       // lets a tap be placed along its line of sight when no surface is found
                config.updateMode = Config.UpdateMode.LATEST_CAMERA_IMAGE },
            onSessionFailed = { e -> status = "AR could not start: ${e.message ?: e.javaClass.simpleName}. Check that Google Play Services for AR is installed and up to date." },
            onFault = { e -> onFault(e, crumb[0]) }, onView = { arView[0] = it },
            onTrackingFailureChanged = { r: TrackingFailureReason? -> ArDiag.problem = r?.name ?: "none"; if (r != null && r != TrackingFailureReason.NONE) status = when (r) {
                TrackingFailureReason.INSUFFICIENT_LIGHT -> "Too dark to see the room: add light."
                TrackingFailureReason.EXCESSIVE_MOTION -> "Move more slowly."
                TrackingFailureReason.INSUFFICIENT_FEATURES -> "The surface is too plain to track: a rug or a few objects help."
                else -> "Tracking lost: hold still a moment." } },
            onSessionUpdated = { session: Session, f: Frame -> frameRef[0] = f; sessionRef[0] = session; if (!sessionUp) sessionUp = true; ArDiag.frames++; ArDiag.tracking = f.camera.trackingState.name
                if (ArDiag.firstTracked == 0L && f.camera.trackingState == TrackingState.TRACKING) ArDiag.firstTracked = System.currentTimeMillis()
                if (f.camera.trackingState == TrackingState.TRACKING) { val p = f.camera.displayOrientedPose; val x = p.xAxis; val y = p.yAxis; val z = p.zAxis
                    val look = -z[0] to -z[2]
                    val top = when (view.display?.rotation ?: 0) { 1 -> -x[0] to -x[2]; 2 -> -y[0] to -y[2]; 3 -> x[0] to x[2]; else -> y[0] to y[2] }
                    val facing = if (hypot(look.first, look.second) >= 0.5f) look else top
                    run { val d = hypot(hypot(p.tx() - cam[0], p.ty() - cam[1]), p.tz() - cam[2]); if (ArDiag.travel >= 0f && d < 0.3f && (cam[0] != 0f || cam[2] != 0f)) ArDiag.travel += d }; ArDiag.lookDown = Math.toDegrees(kotlin.math.asin(z[1].coerceIn(-1f, 1f)).toDouble()).toFloat()
                    cam[0] = p.tx(); cam[1] = p.ty(); cam[2] = p.tz(); cam[3] = ArSpace.bearing(facing.first, facing.second).toFloat()
                    if (compass.has) north.add(ArSpace.northBearing(look, top, ArSpace.heading(compass.matrix), declination))
                    val dt = if (lastTs[0] == 0L) 0f else (f.timestamp - lastTs[0]) / 1e9f      // whole nanoseconds: as Float seconds the stamps were too coarse, which miscounted pictures and blurred the speed
                    if (dt > 0.02f && dt < 0.5f) { val v = hypot(hypot(p.tx() - live[1], p.ty() - live[2]), p.tz() - live[3]) / dt; live[5] = live[5] * 0.8f + v * 0.2f }
                    live[1] = p.tx(); live[2] = p.ty(); live[3] = p.tz(); lastTs[0] = f.timestamp
                    if (dt > 0.001f) { ArDiag.camFrames++
                        if (ArDiag.camFrames % 10 == 0) runCatching { val le = f.lightEstimate; if (le.state == com.google.ar.core.LightEstimate.State.VALID) live[0] = le.pixelIntensity }
                        if (ArDiag.camFrames % 15 == 0) runCatching { val md = f.imageMetadata
                            val shot = "%.0f/%d/%.2f/%d".format(md.getLong(com.google.ar.core.ImageMetadata.SENSOR_EXPOSURE_TIME) / 1e6, md.getInt(com.google.ar.core.ImageMetadata.SENSOR_SENSITIVITY), md.getFloat(com.google.ar.core.ImageMetadata.LENS_FOCUS_DISTANCE), md.getInt(com.google.ar.core.ImageMetadata.CONTROL_AF_STATE))
                            synchronized(ArDiag.shots) { ArDiag.shots.addLast(shot); while (ArDiag.shots.size > 12) ArDiag.shots.removeFirst() } } } } },
            onTouchEvent = { e: MotionEvent, _: io.github.sceneview.collision.HitResult? -> when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { down[0] = e.x; down[1] = e.x; down[2] = 0f }
                MotionEvent.ACTION_MOVE -> { if (abs(e.x - down[0]) > 24f) down[2] = 1f
                    if (down[2] == 1f && pivot != null && (tab == "Circle" || tab == "Quarters")) { east = ArSpace.norm(east + (e.x - down[1]) * 0.2); eastBy = "hand" }; down[1] = e.x }
                MotionEvent.ACTION_UP -> if (down[2] == 0f) tap(e) }
                true })

        Column(Modifier.align(Alignment.TopCenter).fillMaxWidth().background(Color(0xAA000000)).statusBarsPadding().padding(horizontal = 10.dp, vertical = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("AR studio", color = Gold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                TextButton({ torchMode = when (torchMode) { "auto" -> "on"; "on" -> "off"; else -> "auto" }; torch = torchMode == "on"; dimSince[0] = 0L
                    ctx.getSharedPreferences("ar_studio", Context.MODE_PRIVATE).edit().putString("torch", torchMode).apply() }) { Text("Light: " + torchMode.replaceFirstChar { it.uppercase() }) }; TextButton(onLite) { Text("Compass") }; TextButton({ showPanel = !showPanel }) { Text(if (showPanel) "Hide" else "Controls") }; TextButton(onBack) { Text("Close") } }
            Text(status, color = Color.White, fontSize = 13.sp); if (headingText.isNotBlank()) Text(headingText, color = Color(0xFFBFD4FF), fontSize = 12.sp)
            if (hint.isNotBlank()) Text(hint, color = Color(0xFFFFD27A), fontSize = 13.sp)
            if (hud) ArHud()
            if (placed != null) TextButton({ val v = arView[0]; if (v == null || v.width == 0) { status = "The picture is not ready yet." } else runCatching {
                    val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
                    android.view.PixelCopy.request(v, bmp, { r -> if (r != android.view.PixelCopy.SUCCESS) status = "The photo could not be taken (code $r)." else labScope.launch { status = withContext(Dispatchers.IO) { runCatching {
                        val name = "Hyparxis-AR-" + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".jpg"
                        val values = android.content.ContentValues().apply { put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, name); put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                            if (android.os.Build.VERSION.SDK_INT >= 29) put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Hyparxis") }
                        val uri = ctx.contentResolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: error("the gallery refused the file")
                        ctx.contentResolver.openOutputStream(uri)!!.use { bmp.compress(Bitmap.CompressFormat.JPEG, 93, it) }; "Photo saved to your gallery, in Pictures/Hyparxis: $name" }.getOrElse { "The photo could not be saved: ${it.message}" } } } },
                        android.os.Handler(android.os.Looper.getMainLooper())) }.onFailure { status = "The photo could not be taken: ${it.message}" } }, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)) { Text("Save a photo of the scene", fontSize = 13.sp) }
            val zs = zoneSeph; val zp = zonePath
            if (!showPanel) Unit else if (zs != null) ZoneCard("${zs}. ${TreeOfLife.SEPHIROTH[zs - 1]} · ${cell(zs, "II")}", listOf("Meaning" to cell(zs, "III"), "Sphere" to cell(zs, "VII"), "Divine name" to cell(zs, "V"), "Archangel" to cell(zs, "XCIX"),
                "Angels" to listOf(cell(zs, "C"), cell(zs, "CI")).filter { it.isNotBlank() }.joinToString(", "), "Egyptian gods" to cell(zs, "XIX"), "Greek gods" to cell(zs, "XXXIV"), "Roman gods" to cell(zs, "XXXV"),
                "Magical image" to cell(zs, "CXX"), "Weapon" to cell(zs, "XLI"), "Perfume" to cell(zs, "XLII"), "Stone" to cell(zs, "XL"), "Plants" to cell(zs, "XXXIX"), "Animals" to cell(zs, "XXXVIII"), "Vision" to cell(zs, "XLV")))
            else if (zp != null) ZoneCard("Path $zp · ${cell(zp, "II")} · ${trump(zp)}", listOf("Letter means" to cell(zp, "III"), "Attribution" to cell(zp, "CLXXVII"), "Trump title" to cell(zp, "CLXXX"), "Design" to cell(zp, "CLXXXI"),
                "Egyptian gods" to cell(zp, "XIX"), "Greek gods" to cell(zp, "XXXIV"), "Roman gods" to cell(zp, "XXXV"), "Weapon" to cell(zp, "XLI"), "Perfume" to cell(zp, "XLII"), "Stone" to cell(zp, "XL"), "Power" to cell(zp, "XLV")))
        }

        if (showPanel) Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color(0xCC000000)).navigationBarsPadding().padding(8.dp)) {
            Row(Modifier.horizontalScroll(rememberScrollState())) { listOf("Circle", "Quarters", "Tree", "Tarot", "Vision", "Table", "Candle", "Lab").forEach { t -> FilterChip(tab == t, { tab = t
                if (t == "Table" || t == "Candle") status = "Choose one below, then tap the table, altar or wall where it should sit." }, { Text(t) }, Modifier.padding(2.dp)) } }
            val needSpot = placed == null && tab != "Table" && tab != "Candle" && tab != "Lab"
            if (needSpot) Row(verticalAlignment = Alignment.CenterVertically) { Button({ placeAtFeet() }, Modifier.padding(2.dp)) { Text("Place at my feet") }
                Text("or tap the floor where you will stand. No surface has to be found first.", color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(4.dp)) }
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
                    if (circle == "goetia") { Chips(listOf(0 to "Triangle East", 1 to "South", 2 to "West", 3 to "North", -1 to "No triangle"), triangle) { triangle = it }
                        Text("Mathers and Crowley, The Goetia, figures 153 and 154, in the book's colours. The size is the circle's own width (9 ft in the book); the pentagrams, where the candles stand, lie outside it. The triangle goes towards the quarter the spirit belongs to. The names run along the serpent in English letters as Mathers's note gives them.", color = Color(0xFFCFC6A8), fontSize = 12.sp) }
                    if (circle == "kos") Text("Mathers, The Key of Solomon, Book I ch. III and Figure 2, with the plate's Hebrew. The size is the ring's width; the squares and the four censer circles lie outside it, so it needs a room about ${"%.0f".format(feet * ArCircles.KEY_EXTENT)} ft across. The Key itself strikes the circle with a nine-foot cord.", color = Color(0xFFCFC6A8), fontSize = 12.sp)
                    Chips(listOf(6f, 7f, 9f, 11f).map { it to "${it.toInt()} ft" }, feet) { feet = it }
                    if (placed != null) Turner(east, eastBy, { east = it; eastBy = "hand" }, { alignByCompass() }, { east = cam[3].toDouble(); eastBy = "facing"; status = "East set to where you face." }) }
                "Quarters" -> { Chips(listOf("none" to "None", "pentagram" to "Pentagrams", "hexagram" to "Hexagrams", "lesserhex" to "Lesser hexagram forms"), quarters) { quarters = it }
                    if (quarters == "pentagram") { Chips(listOf("lesser" to "Lesser", "greater" to "Greater", "supreme" to "Supreme"), rite) { rite = it }
                        if (rite == "greater") Chips(listOf("Fire", "Water", "Air", "Earth").map { it to it }, element) { element = it }
                        if (rite == "supreme") Text("Each quarter shows two: first (left) the Spirit pentagram, active for Air and Fire, passive for Water and Earth, then (right) the element's own: East Air, South Fire, West Water, North Earth. Regardie, The Golden Dawn, pp. 493-495.", color = Color(0xFFCFC6A8), fontSize = 12.sp) }
                    if (quarters == "hexagram") Chips(listOf("Saturn", "Jupiter", "Mars", "Sun", "Venus", "Mercury", "Moon").map { it to it }, planet) { planet = it }
                    if (quarters == "lesserhex") Text("The four forms as printed in Regardie, The Golden Dawn: East Fire, South Earth, West Air, North Water.", color = Color(0xFFCFC6A8), fontSize = 12.sp)
                    if (quarters == "pentagram" || quarters == "hexagram") Chips(listOf(false to "Banishing", true to "Invoking"), invoking) { invoking = it }
                    if (quarters == "pentagram" && rite == "lesser") Chips(listOf(true to "With names and archangels", false to "Figures only"), names) { names = it }
                    if (quarters != "none") Chips(listOf(1.0f to "At arm's reach", 1.3f to "1.3 m", 2.0f to "2 m", feet * 0.1524f to "On the circle"), reach) { reach = it }
                    if (placed != null) Turner(east, eastBy, { east = it; eastBy = "hand" }, { alignByCompass() }, { east = cam[3].toDouble(); eastBy = "facing" }) }
                "Tree" -> { Chips(listOf("none" to "None", "whole" to "Whole Tree", "walk" to "Walk one path"), treeMode) { m -> if (placed != null) when (m) {
                        "none" -> { treeMode = m; tree = null }
                        "whole" -> { treeMode = m; tree = ArSpace.Tree(0f, 0f, cam[3].toDouble(), treeScale); status = "Malkuth is where you tapped; Kether lies ahead of where you were facing." }
                        else -> layWalk(32, 10) } }
                    if (treeMode == "whole") { Chips(listOf(0.45f to "Room, 4.5 m", 1f to "Hall, 10 m", 2f to "Field, 20 m"), treeScale) { s -> treeScale = s; tree = tree?.copy(scale = s) }
                        Row { OutlinedButton({ tree = tree?.copy(bearing = cam[3].toDouble()) }, Modifier.padding(2.dp)) { Text("Kether ahead of me") }; OutlinedButton({ tree = tree?.copy(bearing = east) }, Modifier.padding(2.dp)) { Text("Kether to the East") } }
                        if (treeScale >= 1f) Text("At this size the far end of the Tree is more than 8 m from where you stand, and ARCore lets far things swing a little. Walking one path keeps everything close.", color = Color(0xFFFFD27A), fontSize = 12.sp)
                        Text("Doors are full height only at field size. Indoors, \"Walk one path\" lays a single path with a door you can walk through.", color = Color(0xFFCFC6A8), fontSize = 12.sp) }
                    if (treeMode == "walk") { val here = zoneSeph ?: walkFrom
                        Text("From ${TreeOfLife.SEPHIROTH[here - 1]}: choose a path, face clear floor, and it is laid from where you stand.", color = Color.White, fontSize = 12.sp)
                        Row(Modifier.horizontalScroll(rememberScrollState())) { TreeOfLife.PATHS.filter { it.value.first == here || it.value.second == here }.forEach { (p, ends) -> val to = if (ends.first == here) ends.second else ends.first
                            FilterChip(p == walkPath && here == walkFrom, { layWalk(p, here) }, { Text("$p ${TreeOfLife.letter(p)} ${trump(p)} → ${TreeOfLife.SEPHIROTH[to - 1]}") }, Modifier.padding(2.dp)) } } }
                    if (treeMode != "none") { Chips(listOf(true to "Doors", false to "No doors"), doors) { doors = it }
                        if (doors) Chips(tarot.decks.map { it.first to "${it.second} cards" } + ("plain" to "Plain doors"), deck) { deck = it }
                        if (doors) Chips(listOf(0f to "Door size: as fits", 1f to "1 m", 1.5f to "1.5 m", 2f to "2 m"), doorSize) { doorSize = it; ctx.getSharedPreferences("ar_studio", Context.MODE_PRIVATE).edit().putFloat("door_size", it).apply() }
                        if (doors && deck != "plain") Chips(listOf(true to "Titles under the cards", false to "Cards alone"), doorTitles) { doorTitles = it; ctx.getSharedPreferences("ar_studio", Context.MODE_PRIVATE).edit().putBoolean("door_titles", it).apply() } } }
                "Tarot" -> TarotPicker(tarot, if (deck == "plain") "gs" else deck, tarotCard, tarotHeight, { deck = it }, { tarotCard = it }, { tarotHeight = it },
                    { if (placed == null && !placeAtFeet()) Unit else { tarotAt = localCam()?.let { Triple(it.first, it.second, cam[3].toDouble()) }; status = "$tarotCard stands before you." } },
                    if (tarotAt != null) ({ tarotAt = null }) else null)
                "Vision" -> { Chips(listOf<Pair<net.magnum.ui.VisionScene?, String>>(null to "None", QABALISTIC_CROSS to "Qabalistic Cross", MIDDLE_PILLAR to "Middle Pillar", LBRP to "Lesser pentagram ritual"), vision) { v ->
                        if (placed != null) { vision = v; visionStep = 0; visionAt = localCam()?.let { Triple(it.first, it.second, cam[3].toDouble()) }; if (v != null) status = "It stands 2 m ahead of where you were facing, life-size. Step through it below." } }
                    vision?.let { sc -> val (title, text) = sc.steps[visionStep.coerceIn(0, sc.steps.lastIndex)]
                        Text("${visionStep + 1} of ${sc.steps.size} · $title", color = Gold, fontSize = 14.sp); Text(text, color = Color.White, fontSize = 13.sp, maxLines = 5)
                        Row { OutlinedButton({ if (visionStep > 0) visionStep-- }, Modifier.padding(2.dp)) { Text("Back") }; Button({ if (visionStep < sc.steps.lastIndex) visionStep++ }, Modifier.padding(2.dp)) { Text("Next") }
                            OutlinedButton({ visionAt = localCam()?.let { Triple(it.first, it.second, cam[3].toDouble()) } }, Modifier.padding(2.dp)) { Text("Bring it before me") } }
                        Text(sc.source, color = Color(0xFF9A93B0), fontSize = 12.sp, maxLines = 2) } }
                "Table" -> { Chips(listOf(false to "Lay it flat", true to "Stand it up"), standUp) { standUp = it }
                    TablePanel(ctx, core, thing, thingCm, { thing = it }, { thingCm = it }, items.isNotEmpty()) { items.forEach { n -> nodes -= n; kill(n) }; items.clear() } }
                "Lab" -> { val labSp = ctx.getSharedPreferences("ar_studio", Context.MODE_PRIVATE)
                    Text("How the AR engine runs on this phone. Change one thing at a time and watch the green readings at the top. This phone's own default focus is ${ArDiag.deviceFocus}.", color = Color.White, fontSize = 12.sp)
                    Chips(listOf("device" to "Focus: phone's default", "auto" to "Focus: auto", "fixed" to "Focus: fixed"), focusPref) { focusPref = it; ArDiag.focusPref = it; labSp.edit().putString("lab_focus", it).apply()
                        sessionRef[0]?.let { s -> runCatching { s.configure(s.config.apply { focusMode = ArDiag.focus() }) }; ArDiag.readSettings(s) } }
                    Chips(listOf(60 to "Draw 60 a second", 30 to "Draw 30 a second"), ratePref) { ratePref = it; ArDiag.ratePref = it; ArDiag.minFrameNanos = if (it == 30) 32_000_000L else 15_500_000L; labSp.edit().putInt("lab_rate", it).apply() }
                    Chips(listOf("default" to "Camera: ARCore's choice", "filtered" to "Camera: 30 fps, no depth"), cameraPref) { cameraPref = it; ArDiag.cameraPref = it; labSp.edit().putString("lab_camera", it).apply(); status = "The camera set-up changes when AR starts again." }
                    Chips(listOf(true to "Readings shown", false to "Readings hidden"), hud) { hud = it; labSp.edit().putBoolean("lab_hud", it).apply() }
                    Row { OutlinedButton({ labScope.launch { val text = withContext(Dispatchers.IO) { ArDiag.report(ctx, IllegalStateException("No fault: this report was saved by hand"), crumb[0]) }
                            runCatching { (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("AR report", text)) }
                            status = "Report copied. Paste it into our chat; it is also kept with the app's fault reports." } }, Modifier.padding(2.dp)) { Text("Copy a report now") }
                        OutlinedButton(restart, Modifier.padding(2.dp)) { Text("Start AR again") } } }
                "Candle" -> CandlePanel(core, working, { working = it }, items.isNotEmpty()) { items.forEach { n -> nodes -= n; kill(n) }; items.clear() }
            }
            if (placed != null && tab != "Table" && tab != "Candle") TextButton({ layers.keys.toList().forEach { clearLayer(it) }; placed?.let { nodes -= it; kill(it) }
                placed = null; pivot = null; tree = null; treeMode = "none"; zoneSeph = null; zonePath = null; vision = null; visionAt = null; tarotAt = null; status = "Tap the floor where you will stand." }) { Text("Lift everything and place again") }
        }
    }
}

@Composable internal fun <T> Chips(options: List<Pair<T, String>>, selected: T, onPick: (T) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState())) { options.forEach { (v, label) -> FilterChip(v == selected, { onPick(v) }, { Text(label) }, Modifier.padding(2.dp)) } } }

/** Turning: the compass, "I am facing East", fine steps and a slider. Dragging sideways on the picture turns it too. */
@Composable private fun Turner(east: Double, by: String, set: (Double) -> Unit, compass: () -> Unit, facing: () -> Unit) {
    Text("East is at %.0f° of this session · set by %s · drag sideways on the picture to turn".format(east, by.ifBlank { "hand" }), color = Color.White, fontSize = 12.sp)
    Row(Modifier.horizontalScroll(rememberScrollState())) {
        Button(compass, Modifier.padding(2.dp)) { Text("Turn to compass East") }; OutlinedButton(facing, Modifier.padding(2.dp)) { Text("I am facing East") }
        listOf(-90.0, -15.0, -1.0, 1.0, 15.0, 90.0).forEach { d -> OutlinedButton({ set(ArSpace.norm(east + d)) }, Modifier.padding(2.dp)) { Text((if (d > 0) "+" else "") + d.toInt() + "°") } }
        OutlinedButton({ set(ArSpace.norm(east + 180.0)) }, Modifier.padding(2.dp)) { Text("Flip") } }
    Slider(east.toFloat(), { set(it.toDouble()) }, valueRange = 0f..359.9f)
}

/** What stands where you are on the Tree. Tap it to fold it down to its title, so it does not cover the view; tap again to open it. "Hide" in the top bar clears it away altogether. */
@Composable internal fun ZoneCard(title: String, rows: List<Pair<String, String>>) {
    val sp = LocalContext.current.getSharedPreferences("ar_studio", Context.MODE_PRIVATE); var open by remember { mutableStateOf(sp.getBoolean("info_open", true)) }
    Column(Modifier.padding(top = 6.dp).fillMaxWidth().heightIn(max = if (open) 210.dp else 40.dp).background(Color(if (open) 0xDD0C0C18 else 0x990C0C18)).border(1.dp, Gold.copy(alpha = 0.6f))
        .clickable { open = !open; sp.edit().putBoolean("info_open", open).apply() }.padding(horizontal = 10.dp, vertical = if (open) 10.dp else 6.dp).then(if (open) Modifier.verticalScroll(rememberScrollState()) else Modifier)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Text(title, color = Gold, fontSize = if (open) 17.sp else 14.sp, maxLines = if (open) 3 else 1, modifier = Modifier.weight(1f))
            Text(if (open) "Fold ▴" else "Details ▾", color = Color(0xFFBFD4FF), fontSize = 12.sp, modifier = Modifier.padding(start = 8.dp)) }
        if (open) { rows.filter { it.second.isNotBlank() }.forEach { (k, v) -> Text("$k: $v", color = Color.White, fontSize = 13.sp, lineHeight = 17.sp) }
            Text("Correspondences from Liber 777 as printed; they relate these things, they do not say they are the same.", color = Color(0xFF9A93B0), fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp)) } } }

@Composable private fun TablePanel(ctx: Context, core: CoreDb, thing: Thing?, cm: Float, pick: (Thing) -> Unit, size: (Float) -> Unit, any: Boolean, clear: () -> Unit) {
    val all = remember { val sigils = runCatching { val a = org.json.JSONArray(ctx.getSharedPreferences("intent_studio", Context.MODE_PRIVATE).getString("all", "[]"))
            List(a.length()) { a.getJSONObject(it).getString("text") } }.getOrDefault(emptyList()).filter { StatementSigil.cells(it).size >= 2 }
            .map { t -> Thing("Your sigils", "sigil:$t", t, "Intent studio: the reduction sigil of your statement") { sigilBitmap(t) } }
        val kameas = runCatching { core.kameaRows() }.getOrDefault(emptyList()).map { (planet, rows, page) -> Thing("Kameas (magic squares)", "kamea:$planet", "Kamea of $planet", "The planet's magic square as the app holds it, source page $page") { kameaBitmap(Kamea.parse(rows)) } }
        sigils + kameas + runCatching { loadPlates(ctx, core) }.getOrDefault(emptyList()).map { p -> Thing(p.group, p.file, p.title, p.source) { c -> asset(c, p.file, 1024) } } }
    val groups = remember { all.map { it.group }.distinct() }; var group by remember { mutableStateOf(thing?.group ?: groups.firstOrNull().orEmpty()) }
    Chips(groups.map { it to it }, group) { group = it }
    LazyRow { items(all.filter { it.group == group }, key = { it.key }) { t -> val thumb = remember(t.key) { if (t.key.startsWith("sigil:") || t.key.startsWith("kamea:")) t.make(ctx)?.let { Bitmap.createScaledBitmap(it, 160, 160, true) } else asset(ctx, t.key, 160) }
        Column(Modifier.padding(3.dp).width(72.dp).border(if (thing?.key?.startsWith(t.key) == true) 2.dp else 0.dp, if (thing?.key?.startsWith(t.key) == true) Gold else Color.Transparent).clickable { pick(t) }, horizontalAlignment = Alignment.CenterHorizontally) {
            if (thumb != null) Image(thumb.asImageBitmap(), t.title, Modifier.size(64.dp).background(Color.White)); Text(t.title, color = Color.White, fontSize = 12.sp, maxLines = 1) } } }
    if (thing != null && thing.key.startsWith("kamea:")) { val planet = thing.key.split(":")[1]; var name by remember(planet) { mutableStateOf(thing.key.split(":").getOrElse(2) { "" }) }
        OutlinedTextField(name, { v -> name = v; val rows = runCatching { core.kameaRows() }.getOrDefault(emptyList()).firstOrNull { it.first == planet }
            if (rows != null) pick(Thing(thing.group, "kamea:$planet:$v", if (v.isBlank()) "Kamea of $planet" else "Sigil of $v on the kamea of $planet", thing.source) { kameaBitmap(Kamea.parse(rows.second), 1024, v) }) },
            Modifier.fillMaxWidth(), singleLine = true, label = { Text("A name or word to trace as a sigil on this square") }) }
    if (thing != null) Text("${thing.title} · ${thing.source}", color = Color(0xFFCFC6A8), fontSize = 12.sp, maxLines = 2)
    Chips(listOf(6f to "6 cm", 15f to "15 cm", 30f to "30 cm", 60f to "60 cm", 120f to "1.2 m"), cm, size)
    if (any) TextButton(clear) { Text("Clear what is set down") }
}

@Composable private fun CandlePanel(core: CoreDb, working: Working?, pick: (Working) -> Unit, any: Boolean, clear: () -> Unit) {
    val all = remember { runCatching { core.mined("candle", "spells", 600) }.getOrDefault(emptyList()).mapNotNull { n -> runCatching { val j = org.json.JSONObject(n.body); val steps = j.optJSONArray("steps") ?: return@runCatching null
        fun list(k: String) = j.optJSONArray(k)?.let { a -> List(a.length()) { a.optString(it) } }?.joinToString(", ").orEmpty()
        Working(j.optString("name"), listOfNotNull(j.optString("purpose").takeIf { it.isNotBlank() }, j.optString("timing").takeIf { it.isNotBlank() && !it.startsWith("none") }?.let { "When: $it" }, list("materials").takeIf { it.isNotBlank() }?.let { "You need: $it" }) +
            List(steps.length()) { "${it + 1}. ${steps.optString(it)}" } + "From ${n.book}, p. ${j.optString("page")}. Never leave a flame unattended.") }.getOrNull() }.filter { it.name.isNotBlank() } }
    var q by remember { mutableStateOf("") }
    OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Find a candle working (${all.size} from your books)") })
    LazyRow { items(all.filter { q.isBlank() || it.name.contains(q, true) || it.lines.firstOrNull()?.contains(q, true) == true }.take(80)) { w -> FilterChip(working == w, { pick(w) }, { Text(w.name, maxLines = 1) }, Modifier.padding(2.dp)) } }
    if (working != null) Text(working.lines.take(2).joinToString(" · "), color = Color(0xFFCFC6A8), fontSize = 12.sp, maxLines = 3)
    Text("Choose a working, then tap beside your candle: its guide card stands there.", color = Color.White, fontSize = 12.sp)
    if (any) TextButton(clear) { Text("Clear what is set down") }
}
