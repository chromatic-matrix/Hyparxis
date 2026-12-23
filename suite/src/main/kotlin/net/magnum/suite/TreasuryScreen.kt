package net.magnum.suite

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.ui.*
import org.json.JSONObject

/**
 * The Treasury: shrines, sacred things and places made for this app (tools/treasury/intake.py -> treasury.json and treasury/). A piece that carries writing is
 * here only when its inscription was read letter by letter against its source line. Each piece says what it is made from and where that stands in the books.
 */
object Treasury {
    data class Piece(val code: String, val title: String, val group: String, val file: String, val thumb: String, val inscription: String, val script: String, val direction: String, val source: String, val facts: List<Pair<String, String>>, val checked: String, val note: String, val factsSource: String = "", val flag: String = "", val shows: String = "", val facsimile: Boolean = false) { val place: Boolean get() = group.startsWith("Pyramids") || group.startsWith("Temples") || group.startsWith("As they were"); val wide: Boolean get() = place || facsimile }
    fun parse(json: String): List<Piece> = JSONObject(json).getJSONArray("pieces").let { a -> (0 until a.length()).map { a.getJSONObject(it).let { o -> val f = o.getJSONArray("facts")
        Piece(o.getString("code"), o.getString("title"), o.getString("group"), o.getString("file"), o.getString("thumb"), o.optString("inscription"), o.optString("script"), o.optString("direction"), o.optString("source"),
            (0 until f.length()).map { f.getJSONArray(it).let { p -> p.getString(0) to p.getString(1) } }, o.optString("checked"), o.optString("note"), o.optString("facts_source"), o.optString("flag"), o.optString("shows"), o.optBoolean("facsimile")) } } }
    @Volatile private var kept: List<Piece>? = null
    fun load(ctx: android.content.Context): List<Piece> = kept ?: runCatching { parse(ctx.assets.open("treasury.json").bufferedReader().use { it.readText() }) }.getOrDefault(emptyList()).also { kept = it }
    /** What the viewer says of a piece: its inscription and where the spelling stands, then what it is dressed with, cell by cell. */
    /** True when the Treasury pack is on the phone: the viewer then shows the full-size picture, otherwise the app's own smaller one. */
    fun full(ctx: android.content.Context, p: Piece): Boolean = Packs.file(ctx, p.file) != null
    fun item(p: Piece, full: Boolean = true): SeeItem = SeeItem("treasury_${p.code}", p.title, p.group,
        credit = (if (p.facsimile) "A facsimile from your own copy of the book: the real thing with its real writing, nothing generated." else if (p.place) "A picture of a real place, made for this app; it is not a photograph." else if (p.inscription.isBlank()) "A new piece made for this app; it carries no writing." else "A new piece made for this app, not a historical object.") + (if (p.note.isNotBlank()) " ${p.note}" else "") + (if (p.flag.isNotBlank()) " Marked: ${p.flag}" else "") + (if (!full) " This is the smaller picture that comes with the app; add the Treasury pack to see it at full size." else ""),
        sections = listOfNotNull(
            if (p.inscription.isNotBlank()) SeeSection("The inscription", listOf(SeeFact("Reads", p.inscription + " (${p.script}, ${p.direction})", p.source), SeeFact("Checked", p.checked, "")).filter { it.value.isNotBlank() }) else null,
            if (p.facts.isNotEmpty()) SeeSection("What it is dressed with", p.facts.map { (k, v) -> SeeFact(k, v, p.factsSource) }) else null,
            if (p.inscription.isBlank() && (p.source.isNotBlank() || p.shows.isNotBlank())) SeeSection(if (p.facsimile) "About this plate" else if (p.place) "About this place" else "About this piece", listOfNotNull(if (p.shows.isNotBlank()) SeeFact("What is shown", p.shows, "") else null, if (p.source.isNotBlank()) SeeFact(if (p.place) "Standing of these facts" else "Sources", p.source, "") else null)) else null),
        load = { c -> runCatching { (Packs.file(c, p.file)?.inputStream() ?: c.assets.open(p.thumb)).use { BitmapFactory.decodeStream(it) } }.getOrNull() })
}

@Composable
fun TreasuryScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val tick = Hidden.tick.intValue; val all = remember(tick) { Treasury.load(ctx).filter { !Hidden.isHidden(ctx, "treasury_${it.code}") } }; val groups = remember(all) { all.groupBy { it.group } }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("The Treasury", "${all.size} shrines, sacred things and places", Gold, back) }
        if (all.isEmpty()) item { Text("No pieces are in this build yet.", Modifier.padding(16.dp), color = Dim) }
        groups.forEach { (g, ps) ->
            item(key = "g$g") { Text(g, Modifier.padding(start = 16.dp, top = 14.dp, bottom = 4.dp), color = Gold, fontSize = 17.sp) }
            val wide = ps.first().wide
            items(ps.chunked(if (wide) 1 else 2), key = { it.first().code }) { pair -> Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)) {
                pair.forEach { p -> val bmp by rememberAssetBitmap(p.thumb)
                    Column(Modifier.weight(1f).padding(4.dp).clickable { SacredView.show(Treasury.item(p, Treasury.full(ctx, p))) }) {
                        Box(Modifier.fillMaxWidth().aspectRatio(if (wide) 1.78f else 0.8f)) { bmp?.let { Image(it, p.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } }
                        Text(p.title, Modifier.padding(top = 4.dp), color = Ink, fontSize = 14.sp, lineHeight = 18.sp)
                        if (p.inscription.isNotBlank()) Text(p.inscription, color = Soft, fontSize = 13.sp); if (p.flag.isNotBlank()) Text("Kept for study", color = Warn, fontSize = 12.sp) } }
                if (pair.size == 1 && !wide) Spacer(Modifier.weight(1f)) } }
        }
        item { Text("Every piece is new, made for this app from what your books say belongs together. Where a piece carries writing, the spelling was read against the page before the piece came in; a piece whose writing is wrong stays out.", Modifier.padding(16.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) }
        item { Spacer(Modifier.height(24.dp)) }
    }
}
