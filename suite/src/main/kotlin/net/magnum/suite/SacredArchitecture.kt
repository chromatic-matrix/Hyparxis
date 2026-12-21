package net.magnum.suite

import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.ui.*
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.min

/*
 * Sacred architecture: a study browser over what the ARS SACRA research atlas (reports 07, 08, 09) says about temples, pyramids,
 * cathedrals, stone circles and their acoustics. Content: assets/sacred_architecture.json, written by tools/gen_sacred_architecture.py,
 * which checks every number against the cited report section. Each claim keeps the report's own epistemic tag and its citation,
 * laid out as Established / Claimed / Quarantined. Nothing here plays sound or claims an effect on the body.
 */

private class SaClaim(val text: String, val tag: String, val scope: String, val bucket: String, val reason: String, val cite: String)
private class SaShape(val t: String, val n: DoubleArray, val pts: List<Pair<Double, Double>>, val s: String, val accent: Boolean, val dash: Boolean, val closed: Boolean)
private class SaDiagram(val caption: String, val units: String, val cite: String, val shapes: List<SaShape>, val computed: List<String>)
private class SaTopic(val id: String, val group: String, val title: String, val summary: String, val claims: List<SaClaim>, val diagram: SaDiagram?, val plate: String)
private class SaData(val buckets: Map<String, String>, val tagsNote: String, val source: String, val topics: List<SaTopic>)

private fun JSONArray.objs(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }

private fun saParse(raw: String): SaData {
    val root = JSONObject(raw); val legend = root.getJSONObject("legend"); val b = legend.getJSONObject("buckets")
    val topics = root.getJSONArray("topics").objs().map { t ->
        val d = t.optJSONObject("diagram")
        SaTopic(t.getString("id"), t.getString("group"), t.getString("title"), t.getString("summary"),
            t.getJSONArray("claims").objs().map { c -> SaClaim(c.getString("text"), c.getString("tag"), c.optString("scope"), c.getString("bucket"), c.optString("reason"), c.getString("cite")) },
            d?.let { dd -> SaDiagram(dd.getString("caption"), dd.getString("units"), dd.getString("cite"),
                dd.getJSONArray("shapes").objs().map { s ->
                    val kind = s.getString("t")
                    val n = when (kind) {
                        "rect" -> doubleArrayOf(s.getDouble("x"), s.getDouble("y"), s.getDouble("w"), s.getDouble("h"))
                        "circle" -> doubleArrayOf(s.getDouble("cx"), s.getDouble("cy"), s.getDouble("r"))
                        "line" -> doubleArrayOf(s.getDouble("x1"), s.getDouble("y1"), s.getDouble("x2"), s.getDouble("y2"))
                        "text" -> doubleArrayOf(s.getDouble("x"), s.getDouble("y"))
                        else -> DoubleArray(0)
                    }
                    val pts = s.optJSONArray("pts")?.let { a -> (0 until a.length()).map { i -> val p = a.getJSONArray(i); p.getDouble(0) to p.getDouble(1) } } ?: emptyList()
                    SaShape(kind, n, pts, s.optString("s"), s.optBoolean("accent"), s.optBoolean("dash"), s.optBoolean("closed", true))
                }, dd.optJSONArray("computed")?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList()) },
            t.getString("plate"))
    }
    return SaData(b.keys().asSequence().associateWith { b.getString(it) }, legend.optString("tags"), legend.optString("source"), topics)
}

/** Chip colour by the tag's leading family; anything speculative is shown in the warning colour whatever else it carries. */
private fun saTagColor(tag: String): Color {
    val u = tag.uppercase()
    return when {
        u.contains("SPEC") -> Warn
        u.startsWith("EMP") -> Color(0xFF81C784)
        u.startsWith("MATH") -> Color(0xFF64B5F6)
        u.startsWith("HIST") -> Color(0xFFFFB74D)
        u.startsWith("SYMB") -> Color(0xFFB39DDB)
        u.startsWith("RIT") -> Color(0xFFF48FB1)
        u.startsWith("TECH") -> Color(0xFF4DB6AC)
        else -> Color(0xFF9E9E9E)
    }
}

@Composable
private fun SaChip(text: String, color: Color) {
    Box(Modifier.padding(end = 6.dp, bottom = 3.dp).background(color.copy(alpha = 0.18f), RoundedCornerShape(50)).border(1.dp, color, RoundedCornerShape(50))
        .padding(horizontal = 8.dp, vertical = 2.dp)) { Text(text, fontSize = 11.sp, color = color) }
}

/** Draws a diagram (maths y-up, flipped here) fitted to the canvas, with text labels centred on their points. */
private fun saDraw(cv: android.graphics.Canvas, w: Float, h: Float, d: SaDiagram, ink: Int, accent: Int) {
    val xs = ArrayList<Double>(); val ys = ArrayList<Double>()
    for (s in d.shapes) when (s.t) {
        "rect" -> { xs += s.n[0]; xs += s.n[0] + s.n[2]; ys += s.n[1]; ys += s.n[1] + s.n[3] }
        "circle" -> { xs += s.n[0] - s.n[2]; xs += s.n[0] + s.n[2]; ys += s.n[1] - s.n[2]; ys += s.n[1] + s.n[2] }
        "line" -> { xs += s.n[0]; xs += s.n[2]; ys += s.n[1]; ys += s.n[3] }
        "text" -> { xs += s.n[0]; ys += s.n[1] }
        "poly" -> s.pts.forEach { xs += it.first; ys += it.second }
    }
    if (xs.isEmpty()) return
    val x0 = xs.min(); val x1 = xs.max(); val y0 = ys.min(); val y1 = ys.max()
    val bw = max(x1 - x0, 1e-9); val bh = max(y1 - y0, 1e-9)
    val padX = w * 0.16f; val padY = h * 0.1f
    val sc = min((w - 2 * padX) / bw, (h - 2 * padY) / bh)
    val ox = (w - bw * sc) / 2 - x0 * sc; val oy = (h + bh * sc) / 2 + y0 * sc
    fun x(v: Double) = (ox + v * sc).toFloat()
    fun y(v: Double) = (oy - v * sc).toFloat()
    val hair = max(1.4f, min(w, h) / 420f)
    val st = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND }
    val tx = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = max(11f, min(w, h) / 30f); textAlign = Paint.Align.CENTER; typeface = android.graphics.Typeface.SERIF }
    val dash = DashPathEffect(floatArrayOf(hair * 4, hair * 3), 0f)
    for (s in d.shapes) {
        st.color = if (s.accent) accent else ink; st.strokeWidth = if (s.accent) hair * 1.7f else hair; st.pathEffect = if (s.dash) dash else null
        when (s.t) {
            "rect" -> cv.drawRect(x(s.n[0]), y(s.n[1] + s.n[3]), x(s.n[0] + s.n[2]), y(s.n[1]), st)
            "circle" -> cv.drawCircle(x(s.n[0]), y(s.n[1]), (s.n[2] * sc).toFloat(), st)
            "line" -> cv.drawLine(x(s.n[0]), y(s.n[1]), x(s.n[2]), y(s.n[3]), st)
            "poly" -> if (s.pts.isNotEmpty()) { val p = Path(); p.moveTo(x(s.pts[0].first), y(s.pts[0].second))
                for (i in 1 until s.pts.size) p.lineTo(x(s.pts[i].first), y(s.pts[i].second)); if (s.closed) p.close(); cv.drawPath(p, st) }
            "text" -> cv.drawText(s.s, x(s.n[0]), y(s.n[1]) + tx.textSize / 3, tx)
        }
    }
}

@Composable
fun SacredArchitectureScreen(back: () -> Unit) {
    val ctx = LocalContext.current
    // the study pages are read and parsed off the main thread (audit D-13); the open topic survives leaving the Workshop (D-16)
    val loaded by produceState<Result<SaData>?>(null) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        runCatching { saParse(ctx.assets.open("sacred_architecture.json").bufferedReader().use { it.readText() }) } } }
    var sel by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
    val data = loaded
    val d = data?.getOrNull()
    val topic = d?.topics?.firstOrNull { it.id == sel }
    if (topic != null && d != null) { androidx.activity.compose.BackHandler { sel = null }; SaTopicPage(topic, d) { sel = null }; return }
    LazyColumn(Modifier.fillMaxSize()) {
        item { TopBar("Sacred architecture", "Temples, pyramids, cathedrals, stone circles: what the reports establish, claim and quarantine", Gold, back) }
        if (data == null) item { Text("Opening…", Modifier.padding(16.dp), color = Dim) }
        else if (d == null) item {
            Section("Not available", Gold) { Text("The study pages could not be read: ${data.exceptionOrNull()?.message ?: "unknown error"}.", fontSize = 13.sp, color = Warn) }
        } else {
            item {
                Section("How to read these pages", Gold) {
                    listOf("Established", "Claimed", "Quarantined").forEach { k -> d.buckets[k]?.let { Text("$k: $it", fontSize = 13.sp, color = Ink, modifier = Modifier.padding(vertical = 2.dp)) } }
                    Text(d.tagsNote, fontSize = 12.sp, color = Soft, modifier = Modifier.padding(top = 4.dp))
                    Text("Source: ${d.source}", fontSize = 12.sp, color = Dim, modifier = Modifier.padding(top = 4.dp))
                }
            }
            item { Section("Buildings and proportion", Gold) { d.topics.filter { it.group == "architecture" }.forEach { t -> SaRow(t) { sel = t.id } } } }
            item {
                Section("Acoustics", Gold) {
                    Text("Reported measurements with their status. Nothing here plays sound, and no page claims an effect on the body.", fontSize = 12.sp, color = Soft)
                    d.topics.filter { it.group == "acoustics" }.forEach { t -> SaRow(t) { sel = t.id } }
                }
            }
        }
        item { EngravedDivider(Gold, Modifier.padding(horizontal = 40.dp, vertical = 10.dp)) }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun SaRow(t: SaTopic, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 6.dp)) {
        Text(t.title, fontSize = 14.sp, color = Ink)
        val e = t.claims.count { it.bucket == "Established" }; val c = t.claims.count { it.bucket == "Claimed" }; val q = t.claims.count { it.bucket == "Quarantined" }
        Text("Established $e · Claimed $c · Quarantined $q" + (if (t.diagram != null) " · diagram" else ""), fontSize = 11.sp, color = Dim)
    }
}

@Composable
private fun SaTopicPage(t: SaTopic, d: SaData, close: () -> Unit) {
    val ink = Ink.toArgb(); val accent = Gold.toArgb()
    LazyColumn(Modifier.fillMaxSize()) {
        item { TopBar(t.title, if (t.group == "acoustics") "Acoustics: measurements and their status" else "Sacred architecture", Gold, close) }
        item { Section("In plain words", Gold) { Text(t.summary, fontSize = 14.sp, color = Ink) } }
        t.diagram?.let { dg ->
            item {
                Section("Proportional diagram", Gold) {
                    Canvas(Modifier.fillMaxWidth().aspectRatio(1.25f)) { drawIntoCanvas { saDraw(it.nativeCanvas, size.width, size.height, dg, ink, accent) } }
                    Text(dg.caption, fontSize = 13.sp, color = Ink, modifier = Modifier.padding(top = 6.dp))
                    Text("Units: ${dg.units}. Drawn only from the stated figures.", fontSize = 12.sp, color = Soft)
                    Text("Source: ${dg.cite}", fontSize = 11.sp, color = Dim)
                    dg.computed.forEach { Text("Computed or chosen by the app: $it", fontSize = 11.sp, color = Dim) }
                }
            }
        }
        for (bucket in listOf("Established", "Claimed", "Quarantined")) {
            val cs = t.claims.filter { it.bucket == bucket }
            if (cs.isEmpty()) continue
            item {
                Section("$bucket (${cs.size})", if (bucket == "Quarantined") Warn else Gold) {
                    d.buckets[bucket]?.let { Text(it, fontSize = 11.sp, color = Dim, modifier = Modifier.padding(bottom = 4.dp)) }
                    cs.forEach { c -> SaClaimBlock(c) }
                }
            }
        }
        item {
            Section("Use in a plate", Gold) {
                Text(t.plate, fontSize = 13.sp, color = Ink)
                Text("A suggestion in words only; the plate composer is not changed by this page.", fontSize = 11.sp, color = Dim, modifier = Modifier.padding(top = 4.dp))
            }
        }
        if (t.group == "acoustics") item {
            Text("Nothing on this page plays sound or claims an effect on the body.", fontSize = 12.sp, color = Dim, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp))
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun SaClaimBlock(c: SaClaim) {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SaChip(c.tag, saTagColor(c.tag))
            when (c.scope) {
                "section" -> Text("tag of the section", fontSize = 10.sp, color = Dim)
                "untagged" -> Text("the report gives no tag here", fontSize = 10.sp, color = Dim)
                else -> {}
            }
        }
        Text(c.text, fontSize = 13.sp, color = Ink)
        if (c.reason.isNotBlank()) Text("Why quarantined: ${c.reason}", fontSize = 12.sp, color = Warn, modifier = Modifier.padding(top = 2.dp))
        Text(c.cite, fontSize = 11.sp, color = Dim, modifier = Modifier.padding(top = 2.dp))
    }
}
