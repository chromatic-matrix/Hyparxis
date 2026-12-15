package net.magnum.ui

import android.content.Context
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject

/** One of al-Buni's number squares as the owner's copy of The Divine Secrets gives it, re-added by the generator. */
data class BuniSquare(val name: String, val order: Int, val cells: List<List<Int>>, val constant: Int?, val magic: Boolean, val normal: Boolean,
                      val purpose: String, val timing: String, val page: String, val readFrom: String, val note: String, val traditional: String)

/** Reads assets/buni_squares.json; a missing or damaged file gives an empty list (the section then hides itself). */
fun loadBuniSquares(ctx: Context): List<BuniSquare> = runCatching {
    val a = JSONObject(ctx.assets.open("buni_squares.json").bufferedReader().use { it.readText() }).getJSONArray("squares")
    (0 until a.length()).map { a.getJSONObject(it) }.map { o ->
        val c = o.getJSONArray("cells"); val cells = (0 until c.length()).map { i -> c.getJSONArray(i).let { r -> (0 until r.length()).map { r.getInt(it) } } }
        BuniSquare(o.getString("name"), o.getInt("order"), cells, if (o.isNull("constant")) null else o.getInt("constant"), o.optBoolean("magic"), o.optBoolean("normal"),
            o.optString("purpose"), o.optString("timing"), o.optString("page"), o.optString("read_from"), o.optString("note"), o.optString("traditional")) }
}.getOrDefault(emptyList())

/** al-Buni's number squares: pick one, see it drawn, its checked sum, what the book says it is for, and how it compares with the traditional planetary square. */
@Composable
fun BuniSquaresSection(accent: Color) {
    val ctx = LocalContext.current
    val sq = remember { loadBuniSquares(ctx) }
    if (sq.isEmpty()) return
    var i by remember { mutableIntStateOf(0) }
    Section("al-Būnī's number squares (The Divine Secrets)", accent) {
        Text("${sq.size} squares from your copy of al-Asrār al-Rabbāniyyah whose every cell could be read. Each was added up again when this build was made.", fontSize = 12.sp, color = Dim)
        Row(Modifier.horizontalScroll(rememberScrollState())) { sq.forEachIndexed { k, s ->
            FilterChip(i == k, { i = k }, { Text("${s.order}×${s.order}" + (if (sq.count { it.order == s.order } > 1) " (${sq.take(k + 1).count { it.order == s.order }})" else "")) }, Modifier.padding(2.dp)) } }
        val s = sq[i]
        Text(s.name, color = accent, fontSize = 15.sp, modifier = Modifier.padding(top = 4.dp))
        SquareGrid(s.cells, accent)
        Text(if (s.magic) "✓ every row, column and both diagonals add to ${s.constant}" + (if (s.normal) "; the numbers 1 to ${s.order * s.order} each occur once" else "") else "✗ does not add up as read (kept as read, not corrected)",
            fontSize = 12.sp, color = if (s.magic) accent else Warn)
        Text(s.traditional, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
        if (s.purpose.isNotBlank()) KV("The book's claim", s.purpose)
        if (s.timing.isNotBlank()) KV("When", s.timing)
        Text("pdf p. ${s.page} · read from the ${s.readFrom}. Purposes are the book's historical claims, in paraphrase. A matching arrangement does not show a shared source: a modern editor may have set the standard square.", fontSize = 12.sp, color = Dim)
        if (s.note.isNotBlank()) Text(s.note, fontSize = 12.sp, color = Dim, modifier = Modifier.padding(top = 4.dp))
    }
}
