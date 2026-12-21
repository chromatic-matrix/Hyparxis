package net.magnum.arcana

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.ui.*

/** A passage the booklet has that the owner's text lacks, kept verbatim with its page. */
data class GsExtra(val heading: String, val page: Int, val text: String)
/** One card of the Tarot of the Golden Serpent in the deck author's words (assets/tarot/gs_text.json, made by tools/gen_golden_serpent.py). */
data class GsCardText(val card: String, val heading: String, val subtitle: String, val page: Int, val paragraphs: List<String>, val extras: List<GsExtra>, val notes: List<String>)
/** A note shared by several cards (the Aces, the minors 2 to 10, the Court Cards, the booklet's introduction). */
data class GsNote(val id: String, val heading: String, val source: String, val page: Int, val paragraphs: List<String>, val pages: List<Int>, val extras: List<GsExtra>)

object GsText {
    @Volatile private var cards: Map<String, GsCardText>? = null
    @Volatile private var notes: Map<String, GsNote> = emptyMap()
    private fun strings(a: org.json.JSONArray?): List<String> = if (a == null) emptyList() else (0 until a.length()).map { a.getString(it) }
    private fun ints(a: org.json.JSONArray?): List<Int> = if (a == null) emptyList() else (0 until a.length()).map { a.getInt(it) }
    private fun extras(a: org.json.JSONArray?): List<GsExtra> = if (a == null) emptyList() else (0 until a.length()).map { a.getJSONObject(it) }
        .map { GsExtra(it.optString("heading"), it.optInt("page"), it.optString("text")) }

    /** Loaded once; empty when the asset is missing (the card page then falls back to the short summary). */
    fun all(ctx: Context): Map<String, GsCardText> = cards ?: synchronized(this) {
        cards ?: runCatching {
            val o = org.json.JSONObject(ctx.assets.open("tarot/gs_text.json").bufferedReader().readText())
            val n = o.getJSONObject("notes")
            notes = n.keys().asSequence().associateWith { k -> val j = n.getJSONObject(k)
                GsNote(k, j.optString("heading"), j.optString("source"), j.optInt("page"), strings(j.optJSONArray("paragraphs")), ints(j.optJSONArray("pages")), extras(j.optJSONArray("booklet_extra"))) }
            val a = o.getJSONArray("cards")
            (0 until a.length()).map { a.getJSONObject(it) }.associate { j ->
                j.getString("card") to GsCardText(j.getString("card"), j.optString("heading"), j.optString("subtitle"), j.optInt("page"),
                    strings(j.optJSONArray("paragraphs")), extras(j.optJSONArray("booklet_extra")), strings(j.optJSONArray("notes")))
            }
        }.getOrDefault(emptyMap()).also { cards = it }
    }
    fun card(ctx: Context, card: String): GsCardText? = all(ctx)[card]
    fun note(ctx: Context, id: String): GsNote? { all(ctx); return notes[id] }
}

/** A titled block that opens and closes; its state survives rotation and returning to the page. */
@Composable
fun GsFold(key: String, title: String, openAtFirst: Boolean, content: @Composable ColumnScope.() -> Unit) {
    var open by rememberSaveable(key) { mutableStateOf(openAtFirst) }
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(Modifier.fillMaxWidth().clickable { open = !open }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (open) "▾" else "▸", color = Gold, fontSize = 14.sp, modifier = Modifier.padding(end = 8.dp))
            Text(title, color = Gold, fontSize = 15.sp, fontStyle = FontStyle.Italic)
        }
        if (open) Column(Modifier.padding(start = 4.dp)) { content() }
    }
}

@Composable
private fun GsParas(paras: List<String>) {
    SelectionContainer { Column { paras.forEach { p -> Text(p, Modifier.padding(bottom = 8.dp), fontSize = 16.sp, lineHeight = 24.sp, fontFamily = BookFont, color = Ink) } } }
}

/** The whole Golden Serpent text for one card, in the card page: description, booklet-only passages, shared notes, and a link to the booklet page. */
@Composable
fun GsCardBody(t: GsCardText, onBooklet: (Int) -> Unit) {
    val ctx = LocalContext.current
    if (t.subtitle.isNotBlank()) Text("“${t.subtitle}”", color = Gold, fontSize = 17.sp, fontStyle = FontStyle.Italic, modifier = Modifier.padding(bottom = 6.dp))
    GsFold("gs:${t.card}:desc", "The image · ${t.heading.lowercase().replaceFirstChar { it.uppercase() }}", true) { GsParas(t.paragraphs) }
    t.extras.forEachIndexed { i, e ->
        GsFold("gs:${t.card}:x$i", "${e.heading} · p. ${e.page}", true) { GsParas(listOf(e.text)) }
    }
    t.notes.forEach { id -> GsText.note(ctx, id)?.let { n ->
        GsFold("gs:${t.card}:n:$id", n.heading, false) {
            GsParas(n.paragraphs)
            n.extras.forEach { e -> Text("${e.heading}, p. ${e.page}", fontSize = 12.sp, color = Dim); GsParas(listOf(e.text)) }
            val pages = n.pages.distinct()
            Text(if (n.source == "booklet") "From the booklet, pp. ${pages.firstOrNull() ?: n.page}–${pages.lastOrNull() ?: n.page}. The booklet copy is a set of page images and loses a few lines at some page breaks."
                 else "Booklet p. ${n.page}.", fontSize = 12.sp, color = Dim)
        } } }
    Text("The deck author's own words, from your copy of the deck (booklet p. ${t.page}), for private use. The author leaves divinatory meaning to the reader; the other tabs give three traditions.",
        Modifier.padding(top = 6.dp), fontSize = 12.sp, color = Dim)
    TextButton(onClick = { onBooklet(t.page) }) { Text("Open booklet at this page", fontSize = 12.sp) }
}
