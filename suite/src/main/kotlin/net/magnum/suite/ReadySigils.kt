package net.magnum.suite

import net.magnum.ui.FilterChip
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.RectF
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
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

/**
 * Ready statements by purpose (assets/statements.json, tools/flow/statements.py: written for the app, about his own life only). Each is joined to his binding, reduced by
 * the app's rule and drawn on the 5 x 5 grid: always the exact figure, never a painted guess. With the Flow plates in, the figure is engraved into the plate's empty face.
 */
object ReadySigils {
    data class St(val text: String, val file: String); data class Cat(val name: String, val planet: String, val items: List<St>)
    /** The empty face is 52 percent of the plate's width (gen_works.py); the figure keeps inside it. */
    const val FACE = .52f
    fun parse(s: String): List<Cat> { val a = JSONArray(s); return (0 until a.length()).map { a.getJSONObject(it) }.map { c -> val i = c.getJSONArray("items"); Cat(c.getString("c"), c.getString("planet"), (0 until i.length()).map { i.getJSONObject(it) }.map { St(it.getString("t"), it.getString("f")) }) } }
    fun load(ctx: Context) = parse(ctx.assets.open("statements.json").bufferedReader().use { it.readText() })
    fun letters(statement: String): String = SigilBench.reduce("$statement ${SigilBench.DEFAULT_BINDING}", SigilBench.Rule.VOWELS_AND_REPEATS)
    fun prims(statement: String, planet: String, ground: Boolean): List<SigilFigure.Prim> { val full = "$statement ${SigilBench.DEFAULT_BINDING}"
        val plan = SigilFigure.plan(SigilFigure.Method.GRID, letters(statement), full, null, SigilFigure.Numerals.WESTERN, emptyList(), true) ?: return emptyList()
        val st = SigilFigure.Style(SigilFigure.Line.MEDIUM, SigilFigure.Terminal.CIRCLE_BAR, if (ground) SigilFigure.Enclosure.BAND else SigilFigure.Enclosure.NONE, if (ground) SigilFigure.Colourway.PLANET else SigilFigure.Colourway.PARCHMENT, planet)
        return SigilFigure.build(plan, st, full).let { l -> if (ground) l else l.filter { it !is SigilFigure.Prim.Fill } } }
    /** The figure, [px] square: engraved into [plate] when there is one, else on black with the words round it. */
    fun picture(statement: String, planet: String, plate: Bitmap?, px: Int): Bitmap { if (plate == null) return SigilFigure.bitmap(prims(statement, planet, true), px)
        val out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888); val c = Canvas(out); c.drawBitmap(plate, null, RectF(0f, 0f, px.toFloat(), px.toFloat()), android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
        val s = px * FACE * .92f; val o = (px - s) / 2; val cut = prims(statement, planet, false)
        fun shade(col: Int) = cut.map { when (it) { is SigilFigure.Prim.Poly -> it.copy(color = col); is SigilFigure.Prim.Circle -> it.copy(color = col); else -> it } }
        val d = px * .0022f; for ((dx, col) in listOf(d to 0xB0FFFFFF.toInt(), -d to 0xC0000000.toInt(), 0f to 0xFF1B120A.toInt())) { c.save(); c.translate(o + dx, o + dx); SigilFigure.paint(c, s, shade(col)); c.restore() }   // a lit lower edge, a dark upper edge, then the cut itself
        return out }
}

@Composable
fun ReadySigilsScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val all by produceState<List<ReadySigils.Cat>?>(null) { value = withContext(Dispatchers.IO) { runCatching { ReadySigils.load(ctx) }.getOrDefault(emptyList()) } }
    var cat by rememberSaveable { mutableStateOf("Wealth") }; var gaze by remember { mutableStateOf<GazeSpec?>(null) }; val c = all?.firstOrNull { it.name == cat }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TopBar("Ready sigils", "Your statement, reduced to its exact figure", Gold, back)
        LazyRow(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(all.orEmpty(), key = { it.name }) { x -> FilterChip(cat == x.name, { cat = x.name }, { Text(x.name, fontSize = 15.sp) }) } }
        if (c != null) key(cat) { LazyVerticalGrid(GridCells.Fixed(2), contentPadding = PaddingValues(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            items(c.items, key = { it.file }) { s -> val plate = FlowArt.find(paintedIndex(), s.file); val img = plate?.let { rememberArtImage(it.path, 1024, 1024).value }
                val pic by produceState<Bitmap?>(null, s, img) { value = withContext(Dispatchers.Default) { runCatching { ReadySigils.picture(s.text, c.planet, img?.asAndroidBitmap(), 720) }.getOrNull() } }
                Column(Modifier.clickable { pic?.let { gaze = GazeSpec(ReadySigils.picture(s.text, c.planet, img?.asAndroidBitmap(), 1600), "Sigil", s.text, SigilBench.DEFAULT_BINDING) } }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth().aspectRatio(1f)) { pic?.let { Image(it.asImageBitmap(), s.text, Modifier.fillMaxSize()) } }
                    Text(s.text, color = Ink, fontSize = 15.sp, lineHeight = 20.sp, textAlign = TextAlign.Center); Text(ReadySigils.letters(s.text), color = Dim, fontSize = 13.sp, textAlign = TextAlign.Center) } } } }
    }
    gaze?.let { g -> Dialog({ gaze = null }, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) { GazingMode(g) { gaze = null } } }
}
