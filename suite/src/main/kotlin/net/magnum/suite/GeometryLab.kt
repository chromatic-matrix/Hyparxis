package net.magnum.suite

import net.magnum.ui.FilterChip
import android.graphics.Bitmap
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.magnum.ui.*
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/*
 * Geometry lab: the ARS SACRA constructions played one step at a time (GeometryConstructions.kt holds the maths).
 * Each step shows the data's own instruction, what the app measured, and the figure so far; Play steps on a timer the user stops.
 * Name, family, historical status, epistemic tag and the record's notes come from data/geometry_constructions.json unchanged.
 */

/** The data's legend for historical_status (geometry_constructions.json, historical_status_legend), verbatim. */
private val GEO_STATUS_LEGEND = mapOf(
    "historically_witnessed" to "pattern/method attested in period sources/artefacts",
    "historically_witnessed_pattern_name_modern" to "pattern old, current name modern",
    "reconstructed" to "method inferred from artefacts, no period manual",
    "modern_devised" to "20th/21st-c invention",
    "newly_devised" to "ARS SACRA composition from historical motifs",
    "mathematical_theorem" to "classification/proof, cultures exemplified instances without necessarily theorising them")

private fun geoTagColor(tag: String): Color = when (tag.lowercase()) {
    "mathematical" -> Color(0xFF64B5F6); "historical" -> Color(0xFFFFB74D); "symbolic" -> Color(0xFFB39DDB)
    "ritual" -> Color(0xFFF48FB1); "empirical" -> Color(0xFF81C784); else -> Color(0xFF9E9E9E)
}

@Composable
private fun GeoChip(text: String, color: Color) {
    Box(Modifier.padding(end = 6.dp, bottom = 4.dp).background(color.copy(alpha = 0.18f), RoundedCornerShape(50)).border(1.dp, color, RoundedCornerShape(50))
        .padding(horizontal = 8.dp, vertical = 2.dp)) { Text(text, fontSize = 11.sp, color = color) }
}

/** Draws a built figure up to step `upto` onto an Android canvas (screen and saved image share this). Maths y-up is flipped here. */
private object GeoLabRender {
    private val PALETTE = intArrayOf(0xFF4DB6AC.toInt(), 0xFFE57399.toInt(), 0xFF9575CD.toInt(), 0xFF81C784.toInt(), 0xFFFFB74D.toInt(), 0xFF64B5F6.toInt())

    private fun tone(p: GeoPrim): Int = when (p) { is GeoPrim.Dot -> p.tone; is GeoPrim.Seg -> p.tone; is GeoPrim.Circ -> p.tone; is GeoPrim.Arc -> p.tone; is GeoPrim.Poly -> p.tone }
    private fun withAlpha(c: Int, a: Float): Int = (((c ushr 24) * a).toInt().coerceIn(0, 255) shl 24) or (c and 0x00FFFFFF)

    fun draw(cv: android.graphics.Canvas, w: Float, h: Float, b: GeoBuild, upto: Int, ink: Int, accent: Int, bg: Int?) {
        if (bg != null) cv.drawColor(bg)
        val box = GeometryConstructions.bbox(b.allPrims())
        val bw = max(box[2] - box[0], 1e-9); val bh = max(box[3] - box[1], 1e-9)
        val pad = 0.07f * min(w, h)
        val sc = min((w - 2 * pad) / bw, (h - 2 * pad) / bh)
        val ox = (w - bw * sc) / 2 - box[0] * sc; val oy = (h + bh * sc) / 2 + box[1] * sc
        fun x(v: Double) = (ox + v * sc).toFloat()
        fun y(v: Double) = (oy - v * sc).toFloat()
        val hair = max(1.4f, min(w, h) / 520f)
        val st = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND }
        val fl = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val tx = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = max(11f, min(w, h) / 42f); typeface = android.graphics.Typeface.SERIF }
        val dash = DashPathEffect(floatArrayOf(hair * 4, hair * 3), 0f)
        for (si in 0..min(upto, b.steps.size - 1)) {
            val step = b.steps[si]; val now = si == upto; val dotR = if (step.prims.size > 300) hair * 1.3f else hair * 2.2f
            for (p in step.prims) {
                val t = tone(p)
                var col = when (t) { 0 -> ink; 1 -> accent; 2 -> withAlpha(ink, 0.35f); else -> PALETTE[(t - 3) % PALETTE.size] }
                if (!now && t != 2) col = withAlpha(col, 0.78f)
                val weight = if (now && t != 2) hair * 1.6f else hair
                st.color = col; fl.color = col; st.pathEffect = null; st.strokeCap = Paint.Cap.ROUND; st.strokeWidth = weight
                when (p) {
                    is GeoPrim.Dot -> { cv.drawCircle(x(p.p.x), y(p.p.y), dotR, fl)
                        if (p.label.isNotEmpty()) { tx.color = col; cv.drawText(p.label, x(p.p.x) + dotR * 2.2f, y(p.p.y) - dotR * 2.2f, tx) } }
                    is GeoPrim.Seg -> { if (p.dashed) st.pathEffect = dash
                        if (p.width > 0) { st.strokeWidth = max(hair, (p.width * sc).toFloat()); st.strokeCap = Paint.Cap.BUTT }
                        cv.drawLine(x(p.a.x), y(p.a.y), x(p.b.x), y(p.b.y), st) }
                    is GeoPrim.Circ -> { if (p.dashed) st.pathEffect = dash; cv.drawCircle(x(p.c.x), y(p.c.y), (p.r * sc).toFloat(), st) }
                    is GeoPrim.Arc -> { val pts = GeometryConstructions.arcPoints(p); val path = Path(); path.moveTo(x(pts[0].x), y(pts[0].y))
                        for (i in 1 until pts.size) path.lineTo(x(pts[i].x), y(pts[i].y)); cv.drawPath(path, st) }
                    is GeoPrim.Poly -> { if (p.pts.isEmpty()) continue
                        val path = Path(); path.moveTo(x(p.pts[0].x), y(p.pts[0].y)); for (i in 1 until p.pts.size) path.lineTo(x(p.pts[i].x), y(p.pts[i].y)); if (p.closed) path.close()
                        if (p.fill) { fl.color = withAlpha(col, 0.85f); cv.drawPath(path, fl) } else {
                            if (p.dashed) st.pathEffect = dash
                            if (p.width > 0) { st.strokeWidth = max(hair, (p.width * sc).toFloat()); st.strokeCap = Paint.Cap.SQUARE; st.strokeJoin = Paint.Join.MITER }
                            cv.drawPath(path, st); st.strokeJoin = Paint.Join.ROUND } }
                }
            }
        }
    }
}

/** Slider range: the data's min..max, narrowed to a tenth..ten times the default for scale-only "user units" and very wide ranges. */
private fun geoRange(p: GeoParam): Pair<ClosedFloatingPointRange<Float>, Boolean> {
    val d = p.def.toDoubleOrNull() ?: p.min
    var lo = p.min; var hi = p.max; var narrowed = false
    if ((p.unit == "user units" || hi - lo > 1000) && d > 0) { val nl = max(lo, d / 10); val nh = min(hi, d * 10); narrowed = nl > lo || nh < hi; lo = nl; hi = nh }
    if (hi <= lo) hi = lo + 1
    return (lo.toFloat()..hi.toFloat()) to narrowed
}

@Composable
fun GeometryLabScreen(back: () -> Unit) {
    var sel by remember { mutableStateOf<String?>(null) }
    val c = sel?.let { GeometryConstructions.byId(it) }
    if (c == null) { GeoLabList(back) { sel = it }; return }
    androidx.activity.compose.BackHandler { sel = null }
    GeoLabDetail(c) { sel = null }
}

@Composable
private fun GeoLabList(back: () -> Unit, open: (String) -> Unit) {
    val drawn = remember { GeometryConstructions.all.filter { GeometryConstructions.isDrawn(it.id) } }
    val rest = remember { GeometryConstructions.all.filter { !GeometryConstructions.isDrawn(it.id) } }
    LazyColumn(Modifier.fillMaxSize()) {
        item { TopBar("Geometry lab", "The ARS SACRA constructions, drawn step by step from the lab's own data", Gold, back) }
        item { Text("${GeometryConstructions.all.size} records in data/geometry_constructions.json. ${drawn.size} are fully specified and drawn here; the rest are listed with what the data lacks.",
            fontSize = 13.sp, color = Soft, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) }
        item { Section("Drawn (${drawn.size})", Gold) { drawn.forEach { r -> GeoRow(r, true) { open(r.id) } } } }
        item { Section("Listed, not drawn (${rest.size})", Gold) {
            Text("The rating is the forensic one (proj/ARS_SACRA_DATA_FORENSICS_2026-12-21.md, section 3): \"partly\" means the steps leave something unstated, \"no\" means the data the figure needs is absent.", fontSize = 12.sp, color = Dim)
            rest.forEach { r -> GeoRow(r, false) { open(r.id) } } } }
        item { EngravedDivider(Gold, Modifier.padding(horizontal = 40.dp, vertical = 10.dp)) }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun GeoRow(r: GeoConstruction, drawn: Boolean, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 6.dp)) {
        Text(r.name, fontSize = 14.sp, color = Ink)
        Row(verticalAlignment = Alignment.CenterVertically) {
            GeoChip(r.tag, geoTagColor(r.tag))
            Text(r.family.replace('_', ' ') + (if (drawn) "" else " · ${r.rating}: ${r.missing}"), fontSize = 11.sp, color = Dim)
        }
    }
}

@Composable
private fun GeoLabDetail(c: GeoConstruction, close: () -> Unit) {
    val ctx = LocalContext.current
    var values by remember(c.id) { mutableStateOf(mapOf<String, String>()) }
    val build = remember(c.id, values) { runCatching { GeometryConstructions.build(c, values) }.getOrNull() }
    val n = build?.steps?.size ?: 0
    var cur by remember(c.id) { mutableStateOf(0) }
    val at = cur.coerceIn(0, max(0, n - 1))     // parameters can shorten a figure; the shown step never runs past its end
    var playing by remember(c.id) { mutableStateOf(false) }
    var status by remember(c.id) { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val ink = Ink.toArgb(); val accent = Gold.toArgb(); val night = Night.toArgb()

    LaunchedEffect(playing, c.id) {
        if (playing) { while (cur < n - 1) { delay(1400); cur = min(cur + 1, n - 1) }; playing = false }
    }

    fun stamp() = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))
    fun save() {
        val b = build ?: return; val upto = n - 1; busy = true; status = "Drawing the figure…"
        val caption = "${c.name} · ${c.tag} · ${c.status.replace('_', ' ')}"
        scope.launch { status = withContext(Dispatchers.Default) { runCatching {
            val px = 2048
            val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
            val cv = android.graphics.Canvas(bmp); cv.drawColor(night)
            GeoLabRender.draw(cv, px.toFloat(), px * 0.93f, b, upto, ink, accent, null)
            val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = px / 48f; textAlign = Paint.Align.CENTER; typeface = android.graphics.Typeface.SERIF }
            cv.drawText(caption, px / 2f, px * 0.975f, tp)
            val name = "Hyparxis-Geometry-${c.id}-${stamp()}.png"
            val v = android.content.ContentValues().apply { put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, name); put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (android.os.Build.VERSION.SDK_INT >= 29) put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Hyparxis") }
            val uri = ctx.contentResolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v) ?: error("the gallery refused the file")
            val dims = "${bmp.width} × ${bmp.height} px"
            ctx.contentResolver.openOutputStream(uri)!!.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }; bmp.recycle()
            "Saved to your gallery, in Pictures/Hyparxis: $name ($dims), all ${n} steps drawn." }.getOrElse { "The figure could not be saved: ${it.message ?: it.javaClass.simpleName}" } }
            busy = false }
    }

    LazyColumn(Modifier.fillMaxSize()) {
        item { TopBar(c.name, c.family.replace('_', ' ') + " · " + c.status.replace('_', ' '), Gold, close) }
        if (build != null) {
            item {
                Canvas(Modifier.magnify("Sacred geometry", "Construction").fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).aspectRatio(1f)) {
                    drawIntoCanvas { GeoLabRender.draw(it.nativeCanvas, size.width, size.height, build, at, ink, accent, null) }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton({ playing = false; cur = max(0, at - 1) }, enabled = at > 0, modifier = Modifier.padding(2.dp)) { Text("Back") }
                    Button({ if (!playing && at >= n - 1) cur = 0; playing = !playing }, modifier = Modifier.padding(2.dp)) { Text(if (playing) "Stop" else "Play") }
                    OutlinedButton({ playing = false; cur = min(n - 1, at + 1) }, enabled = at < n - 1, modifier = Modifier.padding(2.dp)) { Text("Next") }
                    Spacer(Modifier.weight(1f))
                    Text("Step ${at + 1} of $n", fontSize = 13.sp, color = Soft)
                }
            }
            item {
                val s = build.steps[at]
                Section("Step ${at + 1}", Gold) {
                    Text("\u201C" + (c.steps.getOrNull(s.ref) ?: "") + "\u201D", fontSize = 14.sp, color = Ink, fontStyle = FontStyle.Italic)
                    Text("The data's step ${s.ref + 1} of ${c.steps.size}.", fontSize = 11.sp, color = Dim, modifier = Modifier.padding(top = 2.dp))
                    if (s.note.isNotBlank()) Text(s.note, fontSize = 13.sp, color = Soft, modifier = Modifier.padding(top = 6.dp))
                }
            }
        } else item {
            Section("Not drawn", Gold) {
                Text("Rated \"${c.rating}\" in the forensic table: ${c.missing}.", fontSize = 13.sp, color = Ink)
                Text("The record's steps are shown below as the data gives them.", fontSize = 12.sp, color = Dim, modifier = Modifier.padding(top = 4.dp))
            }
        }
        item {
            Section("Record", Gold) {
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    GeoChip("epistemic: ${c.tag}", geoTagColor(c.tag)); GeoChip(c.status.replace('_', ' '), Soft)
                }
                GEO_STATUS_LEGEND[c.status]?.let { Text("Status: $it.", fontSize = 12.sp, color = Dim) }
                Text("Family: ${c.family.replace('_', ' ')}. Symmetry: ${c.symmetry}.", fontSize = 13.sp, color = Ink, modifier = Modifier.padding(top = 4.dp))
                Text(c.notes, fontSize = 13.sp, color = Soft, modifier = Modifier.padding(top = 6.dp))
                build?.approx?.let { Text(it, fontSize = 13.sp, color = Gold, modifier = Modifier.padding(top = 6.dp)) }
                build?.warnings?.forEach { Text(it, fontSize = 12.sp, color = Warn, modifier = Modifier.padding(top = 4.dp)) }
            }
        }
        if (build != null && c.params.isNotEmpty()) item {
            Section("Parameters", Gold) {
                val args = GeoArgs(c, values)
                c.params.forEach { p ->
                    fun set(v: String) { values = values + (p.key to v) }
                    val label = p.key.replace('_', ' ') + (if (p.unit.isNotEmpty()) " (${p.unit})" else "")
                    when (p.kind) {
                        "number", "integer" -> {
                            val (range, narrowed) = geoRange(p); val isInt = p.kind == "integer"
                            val v = if (isInt) args.i(p.key).toDouble() else args.d(p.key)
                            Text("$label: ${GeometryConstructions.f(v)}" + (if (narrowed) "  (range narrowed for the screen; the data allows ${GeometryConstructions.f(p.min)}–${GeometryConstructions.f(p.max)})" else ""), fontSize = 12.sp, color = Soft)
                            if (p.desc.isNotEmpty()) Text(p.desc, fontSize = 11.sp, color = Dim)
                            val span = range.endInclusive - range.start
                            Slider(v.toFloat().coerceIn(range.start, range.endInclusive), { f -> set(if (isInt) Math.round(f).toString() else GeometryConstructions.f(f.toDouble(), 4)) },
                                valueRange = range, steps = if (isInt && span <= 60f) max(0, span.toInt() - 1) else 0)
                        }
                        "enum" -> {
                            Text(label, fontSize = 12.sp, color = Soft)
                            Row(Modifier.horizontalScroll(rememberScrollState())) {
                                p.options.forEach { o -> FilterChip(args.s(p.key) == o, { set(o) }, { Text(o.replace('_', ' '), fontSize = 12.sp) }, Modifier.padding(2.dp)) }
                            }
                        }
                        "boolean" -> Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(label, fontSize = 12.sp, color = Soft, modifier = Modifier.weight(1f)); Switch(args.b(p.key), { set(if (it) "true" else "false") })
                        }
                        else -> OutlinedTextField(args.s(p.key), { set(it) }, label = { Text(label) }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp))
                    }
                }
                TextButton({ values = emptyMap() }) { Text("Reset to the data's defaults") }
            }
        }
        if (build != null) item {
            Section("Save", Gold) {
                Button({ save() }, enabled = !busy) { Text(if (busy) "Working…" else "Save as image (2048 px)") }
                if (status.isNotBlank()) Text(status, fontSize = 12.sp, color = Soft)
            }
        }
        item {
            Section("The data's steps", Gold) {
                c.steps.forEachIndexed { i, s -> Text("${i + 1}. $s", fontSize = 13.sp, color = Ink, modifier = Modifier.padding(vertical = 2.dp)) }
            }
        }
        item { Text("Figures are drawn exactly by the app from the record's steps; where the app chose something the data leaves open, the step says so.", fontSize = 12.sp, color = Dim,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) }
        item { Spacer(Modifier.height(24.dp)) }
    }
}
