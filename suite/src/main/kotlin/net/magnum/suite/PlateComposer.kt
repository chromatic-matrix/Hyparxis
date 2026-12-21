package net.magnum.suite

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.magnum.core.Kamea
import net.magnum.ui.*

/** The last five compositions, kept as their one-line codes (PlateSpec.encode) in the app's preferences. */
object PlateRecents {
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("plate_composer", Context.MODE_PRIVATE)
    fun list(ctx: Context): List<String> = prefs(ctx).getString("recent", "").orEmpty().split("\n").filter { it.isNotBlank() }
    fun push(ctx: Context, code: String) { prefs(ctx).edit().putString("recent", (listOf(code) + list(ctx).filter { it != code }).take(5).joinToString("\n")).apply() }
}

/** The planet's square as the app holds it (Rankine's numbers, checked), or a constructed square when the book's cannot be read. */
private fun plateKamea(core: net.magnum.core.CoreDb, planet: String): Pair<List<List<Int>>, String> {
    val order = PlateGeometry.PLANET_ORDER[planet] ?: 6; val m = PlateGeometry.magicConstant(order)
    val held = runCatching { core.kameaRows() }.getOrDefault(emptyList()).firstOrNull { it.first == planet }?.let { (_, rows, page) ->
        runCatching { Kamea.parse(rows) }.getOrNull()?.takeIf { it.size == order && PlateGeometry.isMagic(it) }?.let { g ->
            g to "Square of $planet: numbers as printed in David Rankine, Conjuring the Planetary Intelligences (Sloane MS 3821), p. $page. Checked by the app: every row, column and both diagonals sum to $m." } }
    return held ?: (PlateGeometry.constructSquare(order) to "Square of $planet: the book's square could not be read here, so the app built one of order $order by a standard construction " +
        "(de la Loubère for odd orders, the complement method for 4 and 8, Strachey's for 6). Every line sums to $m, but the arrangement may differ from the traditional square.")
}

@Composable
fun PlateComposerScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val core = remember { net.magnum.core.CoreDb.get(ctx) }
    var code by rememberSaveable { mutableStateOf(PlateRecents.list(ctx).firstOrNull() ?: PlateSpec().encode()) }
    val spec = remember(code) { PlateSpec.decode(code) }
    fun set(s: PlateSpec) { code = s.encode() }
    var big by rememberSaveable { mutableStateOf(false) }
    var status by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var recents by remember { mutableStateOf(PlateRecents.list(ctx)) }
    val scope = rememberCoroutineScope()

    val psalms = remember { Psalter.all(ctx) }
    val hasHebrew = psalms.isNotEmpty() && psalms.all { it.he.isNotEmpty() }
    val texts: List<RingText?> = remember(spec.rings, psalms) { spec.rings.map { r ->
        val p = psalms.getOrNull(r.psalm - 1)
        when (r.kind) {
            "kjv" -> p?.kjv?.getOrNull(r.verse - 1)?.let { RingText(it.uppercase(java.util.Locale.ROOT), false, "Psalm ${r.psalm}:${r.verse}, King James Version, in capitals", Psalter.source) }
            "he" -> p?.he?.getOrNull(r.verse - 1)?.let { RingText(Psalter.plain(it), true,
                "Psalm ${r.psalm}, verse ${r.verse} as numbered in the Hebrew (cantillation marks left out, vowels kept). No English is set beside it: Hebrew verse numbers count the title, so they can run one ahead of the English.", Psalter.source) }
            else -> null
        } } }
    val rings = remember(spec, texts) { PlateRenderer.layout(spec, texts) }
    val kamea = remember(spec.planet) { plateKamea(core, spec.planet) }

    fun render(px: Int): Bitmap {
        val w = if (spec.portrait) px * 2 / 3 else px
        val b = Bitmap.createBitmap(w, px, Bitmap.Config.ARGB_8888)
        PlateRenderer.draw(android.graphics.Canvas(b), w.toFloat(), px.toFloat(), spec, rings, if (spec.centre == "kamea") kamea.first else null)
        return b
    }
    fun stamp() = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))
    fun save() { busy = true; status = "Drawing the plate…"; val px = if (big) 4096 else 2048; val c = code
        scope.launch { status = withContext(Dispatchers.Default) { runCatching {
            val bmp = render(px)
            val name = "Hyparxis-Plate-${stamp()}.png"
            val values = android.content.ContentValues().apply { put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, name); put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (android.os.Build.VERSION.SDK_INT >= 29) put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Hyparxis") }
            val uri = ctx.contentResolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: error("the gallery refused the file")
            val dims = "${bmp.width} × ${bmp.height} px"
            ctx.contentResolver.openOutputStream(uri)!!.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }; bmp.recycle()
            PlateRecents.push(ctx, c)
            "Saved to your gallery, in Pictures/Hyparxis: $name ($dims)" }.getOrElse { "The plate could not be saved: ${it.message ?: it.javaClass.simpleName}" } }
            recents = PlateRecents.list(ctx); busy = false } }
    fun share() { busy = true; status = "Drawing the plate to share…"; val c = code
        scope.launch { status = withContext(Dispatchers.Default) { runCatching {
            val bmp = render(2048); val f = FigureTools.png(ctx, bmp, "Hyparxis-Plate-${stamp()}"); bmp.recycle()
            PlateRecents.push(ctx, c); FigureTools.share(ctx, f, "image/png", "Sacred plate"); "" }.getOrElse { "The plate could not be shared: ${it.message ?: it.javaClass.simpleName}" } }
            recents = PlateRecents.list(ctx); busy = false } }

    @Composable fun chips(options: List<Pair<String, String>>, sel: String, pick: (String) -> Unit) {
        Row(Modifier.horizontalScroll(rememberScrollState())) { options.forEach { (k, t) -> FilterChip(sel == k, { pick(k) }, { Text(t, fontSize = 12.sp) }, Modifier.padding(2.dp)) } }
    }

    LazyColumn(Modifier.fillMaxSize()) {
        item { TopBar("Sacred plate composer", "Geometry, planetary squares and psalm rings, saved as an image", Gold, onBack) }
        item {
            Canvas(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).aspectRatio(if (spec.portrait) 2f / 3f else 1f)) {
                drawIntoCanvas { PlateRenderer.draw(it.nativeCanvas, size.width, size.height, spec, rings, if (spec.centre == "kamea") kamea.first else null) }
            }
        }
        item { Section("What the plate holds", Gold) {
            val label = PlateSpec.ARMATURES.firstOrNull { it.first == spec.armature }?.second ?: spec.armature
            Text("Armature: $label, constructed exactly by the app.", fontSize = 13.sp, color = Ink)
            Text("Centre: " + when (spec.centre) { "kamea" -> kamea.second; "medallion" -> "a rosette of compass circles, no letters."; else -> "a black void." }, fontSize = 13.sp, color = Ink, modifier = Modifier.padding(top = 4.dp))
            spec.rings.forEachIndexed { i, r ->
                if (r.kind == "none") return@forEachIndexed
                val out = rings[i]; val t = texts[i]
                val head = "Ring ${i + 1}" + (if (i == 0) " (outermost)" else "") + ": "
                val body = when {
                    out == null -> "empty."
                    !out.ok -> out.note
                    r.kind == "cont" -> "continues the ring above: \"${out.text}\""
                    t != null -> "${t.label}. It reads: \"${out.text}\"" + (if (out.text != t.text) " (the rest continues on the next ring)" else "") + (if (out.note.isNotEmpty()) " ${out.note}" else "")
                    else -> out.note
                }
                Text(head + body, fontSize = 13.sp, color = if (out != null && !out.ok) Gold else Ink, modifier = Modifier.padding(top = 4.dp))
            }
            if (spec.rings.any { it.kind == "kjv" || it.kind == "he" } && Psalter.source.isNotBlank()) Text("Psalter: ${Psalter.source}", fontSize = 12.sp, color = Dim, modifier = Modifier.padding(top = 6.dp))
            if (rings.any { it != null && !it.ok && it.note.startsWith("Too long") }) Row(Modifier.padding(top = 4.dp)) {
                if (!spec.small) TextButton({ set(spec.copy(small = true)) }) { Text("Allow smaller letters") }
                val i = rings.indexOfFirst { it != null && !it.ok && it.note.startsWith("Too long") }
                if (i in 0..1) TextButton({ set(spec.copy(rings = spec.rings.mapIndexed { j, r -> if (j == i + 1) r.copy(kind = "cont") else r })) }) { Text("Continue on ring ${i + 2}") }
            }
        } }
        item { Section("Save", Gold) {
            Row { FilterChip(!big, { big = false }, { Text("2048 px") }, Modifier.padding(2.dp)); FilterChip(big, { big = true }, { Text("4096 px") }, Modifier.padding(2.dp)) }
            Row { Button({ save() }, enabled = !busy, modifier = Modifier.padding(2.dp)) { Text(if (busy) "Working…" else "Save to gallery") }
                OutlinedButton({ share() }, enabled = !busy, modifier = Modifier.padding(2.dp)) { Text("Share") } }
            if (status.isNotBlank()) Text(status, fontSize = 12.sp, color = Soft)
            if (recents.isNotEmpty()) {
                Text("Recent compositions", fontSize = 13.sp, color = Gold, modifier = Modifier.padding(top = 8.dp))
                Row(Modifier.horizontalScroll(rememberScrollState())) { recents.forEachIndexed { i, rc -> val s = PlateSpec.decode(rc)
                    FilterChip(rc == code, { code = rc }, { Text("${i + 1}. " + (PlateSpec.ARMATURES.firstOrNull { it.first == s.armature }?.second ?: "") + " · ${s.planet}", fontSize = 12.sp) }, Modifier.padding(2.dp)) } }
            }
        } }
        item { Section("Shape", Gold) {
            Row { FilterChip(!spec.portrait, { set(spec.copy(portrait = false)) }, { Text("Square") }, Modifier.padding(2.dp)); FilterChip(spec.portrait, { set(spec.copy(portrait = true)) }, { Text("Portrait 2:3") }, Modifier.padding(2.dp)) }
            Text("Frame", fontSize = 12.sp, color = Soft); chips(PlateSpec.FRAMES, spec.frame) { set(spec.copy(frame = it)) }
            Text("Armature", fontSize = 12.sp, color = Soft); chips(PlateSpec.ARMATURES, spec.armature) { set(spec.copy(armature = it)) }
            Text("Centre", fontSize = 12.sp, color = Soft); chips(PlateSpec.CENTRES, spec.centre) { set(spec.copy(centre = it)) }
            Text("Planet (square and accent colour)", fontSize = 12.sp, color = Soft); chips(PlateSpec.PLANETS.map { it to "${GLYPH[it] ?: ""} $it" }, spec.planet) { set(spec.copy(planet = it)) }
            Text("Colourway", fontSize = 12.sp, color = Soft); chips(PlateSpec.COLOURS, spec.colour) { set(spec.copy(colour = it)) }
            Text("Stroke weight ${"%.1f".format(spec.stroke)}", fontSize = 12.sp, color = Soft)
            Slider(spec.stroke, { set(spec.copy(stroke = (Math.round(it * 10) / 10f))) }, valueRange = 0.4f..3f)
            Text("Density: ${spec.density} bands of rules and beads", fontSize = 12.sp, color = Soft)
            Slider(spec.density.toFloat(), { set(spec.copy(density = Math.round(it))) }, valueRange = 0f..6f, steps = 5)
        } }
        items(3) { i -> val r = spec.rings[i]
            Section("Inscription ring ${i + 1}" + (if (i == 0) " (outermost)" else ""), Gold) {
                val kinds = PlateSpec.RING_KINDS.filter { (k, _) -> (k != "he" || hasHebrew) && (k != "cont" || i > 0) && ((k != "kjv" && k != "he") || psalms.isNotEmpty()) }
                chips(kinds, r.kind) { k -> set(spec.copy(rings = spec.rings.mapIndexed { j, x -> if (j == i) x.copy(kind = k) else x })) }
                if (r.kind == "kjv" || r.kind == "he") {
                    val p = psalms.getOrNull(r.psalm - 1); val count = (if (r.kind == "he") p?.he?.size else p?.kjv?.size) ?: 1
                    fun upd(ps: Int, v: Int) = set(spec.copy(rings = spec.rings.mapIndexed { j, x -> if (j == i) x.copy(psalm = ps, verse = v) else x }))
                    Text("Psalm ${r.psalm}", fontSize = 12.sp, color = Soft)
                    Row { TextButton({ upd((r.psalm - 1).coerceAtLeast(1), 1) }) { Text("−") }
                        Slider(r.psalm.toFloat(), { upd(Math.round(it).coerceIn(1, 150), 1) }, valueRange = 1f..150f, modifier = Modifier.weight(1f))
                        TextButton({ upd((r.psalm + 1).coerceAtMost(150), 1) }) { Text("+") } }
                    Text("Verse ${r.verse.coerceAtMost(count)} of $count", fontSize = 12.sp, color = Soft)
                    Row { TextButton({ upd(r.psalm, (r.verse - 1).coerceAtLeast(1)) }) { Text("−") }
                        if (count > 1) Slider(r.verse.coerceAtMost(count).toFloat(), { upd(r.psalm, Math.round(it).coerceIn(1, count)) }, valueRange = 1f..count.toFloat(), modifier = Modifier.weight(1f)) else Spacer(Modifier.weight(1f))
                        TextButton({ upd(r.psalm, (r.verse + 1).coerceAtMost(count)) }) { Text("+") } }
                }
            }
        }
        item { Text("Geometry is drawn exactly by the app. Texts are from the sources named. No decorative lettering is ever invented.", fontSize = 12.sp, color = Dim,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) }
        item { EngravedDivider(Gold, Modifier.padding(horizontal = 40.dp, vertical = 10.dp)) }
        item { Spacer(Modifier.height(24.dp)) }
    }
}
