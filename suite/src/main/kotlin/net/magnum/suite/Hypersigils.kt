package net.magnum.suite

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.RectF
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.ui.*
import org.json.JSONArray
import org.json.JSONObject

/** Hypersigils: one wish told in five plates (seed, root, field, crown, whole), with the owner's own statement cut into the plain face of every plate and his own words kept beside each stage. */
object Hypersigils {
    data class Story(val key: String, val title: String, val planet: String, val story: String)
    val STAGES = listOf("seed" to "The seed. State the wish as if it were already so, and look at the plate until the sigil stays when you close your eyes.",
        "root" to "The root. Write down what already feeds this wish: people, skills, places, small events.", "field" to "The field. The turning point. Write the next real step, and take it before you open the crown.",
        "crown" to "The crown. Write the wish as a finished scene: where you are, who is there, what you hear.", "whole" to "The whole. Tell the story from first to last in a few lines. Then close it and leave it alone.")
    fun parse(s: String): List<Story> { val a = JSONArray(s); return List(a.length()) { a.getJSONObject(it).let { o -> Story(o.getString("k"), o.getString("t"), o.getString("p"), o.getString("s")) } } }
    fun load(ctx: Context) = parse(ctx.assets.open("hypersigils.json").bufferedReader().use { it.readText() })
    fun plate(key: String, stage: Int) = "hyper__$key-${stage + 1}-${STAGES[stage].first}"
    /** Where the plain face of a plate lies: centre x, centre y and radius as parts of its width. */
    fun faces(ctx: Context): Map<String, FloatArray> = runCatching { JSONObject(Packs.file(ctx, "data/plain_faces.json")!!.readText()).let { j -> j.keys().asSequence().associateWith { k -> j.getJSONArray(k).let { a -> FloatArray(3) { i -> a.getDouble(i).toFloat() } } } } }.getOrDefault(emptyMap())
    /** The plate with the sigil of [statement] engraved in its face; the sigil stays inside the circle. */
    fun engrave(plate: Bitmap, face: FloatArray?, statement: String, planet: String): Bitmap { val out = plate.copy(Bitmap.Config.ARGB_8888, true); if (face == null || statement.isBlank()) return out
        val c = Canvas(out); val w = out.width.toFloat(); val cx = face[0] * w; val cy = face[1] * out.width; val s = face[2] * w * 2.5f                   // the figure fills the middle half of its square, so it stays well inside the circle
        val px = (cx.toInt() + (face[2] * w * .8f).toInt()).coerceIn(0, out.width - 1); val bg = out.getPixel(px, cy.toInt().coerceIn(0, out.height - 1)); val dark = ((bg shr 16 and 255) * 3 + (bg shr 8 and 255) * 6 + (bg and 255)) / 10 < 105
        val cut = ReadySigils.prims(statement, planet, false); fun shade(col: Int) = cut.map { when (it) { is SigilFigure.Prim.Poly -> it.copy(color = col); is SigilFigure.Prim.Circle -> it.copy(color = col); else -> it } }
        val d = w * .0018f; val ink = if (dark) 0xFFF6DA9A.toInt() else 0xFF20140A.toInt(); val lit = if (dark) 0xC0000000.toInt() else 0xA0FFFFFF.toInt()
        for ((dx, col) in listOf(d to lit, 0f to ink)) { c.save(); c.translate(cx - s / 2 + dx, cy - s / 2 + dx); SigilFigure.paint(c, s, shade(col)); c.restore() }
        return out }
    private fun sp(c: Context) = c.getSharedPreferences("hypersigils", Context.MODE_PRIVATE)
    fun word(c: Context, key: String, what: String) = sp(c).getString("$key/$what", "") ?: ""
    fun keep(c: Context, key: String, what: String, t: String) = sp(c).edit().putString("$key/$what", t).apply()
}

@Composable
fun HypersigilsScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val ix = paintedIndex(); val all = remember { runCatching { Hypersigils.load(ctx) }.getOrDefault(emptyList()) }
    val ready = remember(ix) { all.sortedByDescending { s -> (0..4).count { FlowArt.find(ix, Hypersigils.plate(s.key, it)) != null } } }
    var key by rememberSaveable { mutableStateOf<String?>(null) }; val st = all.firstOrNull { it.key == key } ?: ready.firstOrNull(); if (st == null) { TopBar("Hypersigils", "", Gold, back); return }
    val faces = remember(Packs.generation.intValue) { Hypersigils.faces(ctx) }; var stage by rememberSaveable(st.key) { mutableIntStateOf(0) }; var statement by remember(st.key) { mutableStateOf(Hypersigils.word(ctx, st.key, "statement").ifBlank { st.title }) }
    var gaze by remember { mutableStateOf<GazeSpec?>(null) }; val art = FlowArt.find(ix, Hypersigils.plate(st.key, stage)); val img = art?.let { rememberArtImage(it.path, 1400, 1400).value }
    val pic by produceState<Bitmap?>(null, art?.path, img, statement) { value = withContext(Dispatchers.Default) { runCatching { val n = Hypersigils.plate(st.key, stage).replace('-', '_'); img?.let { Hypersigils.engrave(it.asAndroidBitmap(), faces[n], statement, st.planet) } ?: ReadySigils.picture(statement, st.planet, null, 1000) }.getOrNull() } }
    LazyColumn(Modifier.fillMaxSize(), state = rememberKeptListState()) {
        item { TopBar("Hypersigils", "One wish, five plates, your own sigil in each", Gold, back) }
        item { LazyRow(contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { items(ready, key = { it.key }) { s -> FilterChip(s.key == st.key, { key = s.key }, { Text(s.key.replaceFirstChar { it.uppercase() }) }) } } }
        item { PlateTitle(st.title, PLANET_COLOR[st.planet] ?: Gold, Modifier.padding(top = 6.dp), size = if (st.title.length > 18) 20 else 28) }
        item { Box(Modifier.fillMaxWidth().padding(8.dp).aspectRatio(1f).clickable(enabled = pic != null) { pic?.let { gaze = GazeSpec(it, "Sigil", statement, SigilBench.DEFAULT_BINDING) } }) { pic?.let { Image(it.asImageBitmap(), "Plate ${stage + 1} of 5, ${Hypersigils.STAGES[stage].first}", Modifier.fillMaxSize()) } } }
        item { LazyRow(contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { items(5) { i -> FilterChip(stage == i, { stage = i }, { Text("${i + 1} ${Hypersigils.STAGES[i].first}") }) } } }
        item { Column(Modifier.padding(16.dp)) { Text(Hypersigils.STAGES[stage].second, color = Ink, fontSize = 17.sp, lineHeight = 24.sp)
            key("${st.key}/$stage") { var t by remember { mutableStateOf(Hypersigils.word(ctx, st.key, "stage$stage")) }
                OutlinedTextField(t, { t = it; Hypersigils.keep(ctx, st.key, "stage$stage", it) }, Modifier.fillMaxWidth().padding(top = 10.dp), label = { Text("Your words for this plate") }, minLines = 3) }
            OutlinedTextField(statement, { statement = it; Hypersigils.keep(ctx, st.key, "statement", it) }, Modifier.fillMaxWidth().padding(top = 12.dp), label = { Text("Your statement; its sigil is cut into every plate") })
            Text("Letters left after reduction: ${ReadySigils.letters(statement)}", color = Dim, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
            Text("The picture's story: ${st.story}.", color = Soft, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 10.dp))
            if (stage == 4) TextButton({ stage = 0 }) { Text("Back to the seed") } else TextButton({ stage++ }) { Text("Next plate") }
            Text("Five-plate form made for this app, after the modern idea of a hypersigil: a sigil that is also a story.", color = Dim, fontSize = 12.sp, textAlign = TextAlign.Start) } }
        item { Spacer(Modifier.height(40.dp)) }
    }
    gaze?.let { g -> Dialog({ gaze = null }, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) { GazingMode(g) { gaze = null } } }
}
