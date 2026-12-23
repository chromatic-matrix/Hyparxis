package net.magnum.arcana

import net.magnum.ui.FilterChip
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.*
import net.magnum.ui.*

/** I Ching: each line cast at the querent's release, by three coins or by the yarrow stalks counted out (core/Casting.kt); changing lines, primary and relating hexagrams, looked up in Skinner Y1. */
@Composable
fun IChingScreen(core: CoreDb, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val udb = remember { UserDb(ctx) }
    val y1 = remember { core.skinnerTable("Y1").groupBy { it[1] } }          // "Hexagram N" -> cells
    fun field(n: Int, col: String) = y1["Hexagram $n"]?.firstOrNull { it[2].endsWith(col) }?.get(3).orEmpty()
    val byPair = remember(y1) { y1.mapNotNull { (e, cs) -> val u = cs.firstOrNull { it[2].endsWith("Upper Trigram") }?.get(3); val l = cs.firstOrNull { it[2].endsWith("Lower Trigram") }?.get(3)
        if (u != null && l != null) (u to l) to e.removePrefix("Hexagram ").toInt() else null }.toMap() }
    var question by rememberSaveable { mutableStateOf("") }
    var lines by remember { mutableStateOf<List<Int>?>(null) }
    var saved by rememberSaveable { mutableStateOf(false) }
    val pool = rememberPool()
    var yarrow by rememberSaveable { mutableStateOf(false) }
    var manual by rememberSaveable { mutableStateOf(false) }                  // lines from your own coins or stalks, entered by hand
    val built = remember { mutableStateListOf<Int>() }                 // the lines as they are cast, bottom first
    val how = remember { mutableStateListOf<String>() }
    fun again() { built.clear(); how.clear(); lines = null; saved = false }
    fun castLine() {
        if (built.size >= 6) return
        if (yarrow) { val y = Casting.yarrowLine(pool); built += y.value
            how += "Line ${built.size}: divided with ${y.left.joinToString(", ")} stalks to the left; ${y.aside.joinToString(", ")} laid aside; ${49 - y.aside.sum()} remain, ${y.value} fours" }
        else { val c = Casting.coinLine(pool); built += c.value; how += "Line ${built.size}: ${c.heads.joinToString(", ") { if (it) "heads" else "tails" }} = ${c.value}" }
        if (built.size == 6) { lines = built.toList(); saved = false }
    }
    LazyColumn(Modifier.stirTouches(pool), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("I Ching", "Coins or yarrow stalks · Skinner Y1", onBack = onBack) }
        item { Column(Modifier.padding(horizontal = 14.dp)) {
            OutlinedTextField(question, { question = it }, Modifier.fillMaxWidth(), label = { Text("Your question (optional)") })
            Row { FilterChip(!yarrow && !manual, { yarrow = false; manual = false; again() }, { Text("Three coins") }, Modifier.padding(2.dp))
                FilterChip(yarrow && !manual, { yarrow = true; manual = false; again() }, { Text("Yarrow stalks") }, Modifier.padding(2.dp))
                FilterChip(manual, { manual = true; again() }, { Text("My own") }, Modifier.padding(2.dp)) }
            if (manual) { Text("Cast with your own coins or stalks and enter each line as it falls, bottom line first: 6 old yin (changing), 7 young yang, 8 young yin, 9 old yang (changing).", fontSize = 12.sp, color = Dim)
                if (built.size < 6) Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.Center) {
                    listOf(6, 7, 8, 9).forEach { v -> OutlinedButton({ built += v; how += "Line ${built.size}: $v (entered)"; if (built.size == 6) { lines = built.toList(); saved = false } }, Modifier.padding(3.dp)) { Text("$v") } } } }
            else {
            Text(if (yarrow) "Forty-nine stalks. For each line the bundle is divided three times at the instant you release, one stalk is taken from the right heap, both heaps are counted off by fours and the remainders laid aside; what is left, in fours, is the line. Odds of 6, 7, 8, 9: 1, 5, 7 and 3 in 16."
                else "Three coins thrown for each line at the instant you release: heads 3, tails 2. Odds of 6, 7, 8, 9: 1, 3, 3 and 1 in 8.", fontSize = 12.sp, color = Dim)
            if (built.size < 6) Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.Center) {
                HoldToCast(pool, "Line ${built.size + 1} of 6. Hold, then release to " + (if (yarrow) "divide the stalks" else "throw the coins")) { castLine() } }
            Row { if (built.size < 6) TextButton(onClick = { pool.stir(System.nanoTime()); while (built.size < 6) castLine() }) { Text(if (built.isEmpty()) "Cast all six for me" else "Cast the rest for me") } } }
            if (built.isNotEmpty()) TextButton(onClick = { again() }) { Text("Begin again") }
            how.forEach { Text(it, fontSize = 12.sp, color = Dim) }
            if (built.isNotEmpty() && built.size < 6) Text("Lines so far, bottom first: ${built.joinToString(" ")}", fontSize = 13.sp)
        } }
        lines?.let { v ->
            val p = IChing.primary(v); val r = IChing.relating(v); val ch = IChing.changing(v)
            val n1 = byPair[p]; val n2 = if (ch.isEmpty()) null else byPair[r]
            item { HexFigure(v) }
            if (n1 != null) item { net.magnum.ui.FlowPicture("hexagram__%02d".format(n1)) }
            item { Section(if (n1 != null) "${IChing.glyph(n1)}  $n1. ${field(n1, "Wade-Giles & Pinyin)")}" else "Hexagram not found") {
                if (n1 != null) { KV("Meaning", field(n1, "Literal Meaning in English")); KV("Other meanings", field(n1, "Other Meanings"))
                    KV("Trigrams", "${p.first} above ${p.second}") }
                KV("Lines (bottom to top)", v.joinToString(" "))
                KV("Changing lines", if (ch.isEmpty()) "none" else ch.joinToString())
            } }
            if (n2 != null) item { Section("Becomes ${IChing.glyph(n2)}  $n2. ${field(n2, "Wade-Giles & Pinyin)")}") {
                KV("Meaning", field(n2, "Literal Meaning in English")); KV("Other meanings", field(n2, "Other Meanings")); KV("Trigrams", "${r.first} above ${r.second}") } }
            item { Row(Modifier.padding(12.dp)) {
                if (!saved) TextButton(onClick = {
                    udb.add(LedgerEntry(0, java.time.LocalDateTime.now().toString().take(16), "I Ching", "${n1 ?: "?"}" + (n2?.let { " → $it" } ?: ""), question, "",
                        "Lines ${v.joinToString(" ")}; changing ${ch.joinToString().ifBlank { "none" }}\n${if (manual) "Own coins or stalks, entered by hand" else if (yarrow) "Yarrow stalks" else "Three coins"}. ${how.joinToString("; ")}", "")); saved = true }) { Text("Save to journal") }
                else Text("Saved", color = Gold) } }
            item { Text("6 and 9 are changing lines (old yin, old yang). Names and meanings: Skinner, Complete Magician's Tables Y1 (book pp. 290-293), which checks out as 64 distinct trigram pairs. For full judgements use a translation such as Legge or Wilhelm. The yarrow-stalk counting is the traditional method as standardised by Zhu Xi; it is not taken from a book in your library.",
                Modifier.padding(14.dp), fontSize = 12.sp, color = Dim) }
        }
    }
}

@Composable
private fun HexFigure(v: List<Int>) {
    Canvas(Modifier.magnify("Hexagram", "I Ching").fillMaxWidth().height(200.dp).padding(vertical = 12.dp)) {
        val w = size.width * .5f; val x0 = (size.width - w) / 2; val gap = size.height / 6.5f; val th = gap * .45f
        v.forEachIndexed { i, x ->
            val y = size.height - (i + 0.75f) * gap; val col = if (x == 6 || x == 9) Color(0xFFD4AF37) else Color(0xFFE9E4FF)
            if (IChing.yang(x) == 1) drawLine(col, Offset(x0, y), Offset(x0 + w, y), th) else {
                drawLine(col, Offset(x0, y), Offset(x0 + w * .42f, y), th); drawLine(col, Offset(x0 + w * .58f, y), Offset(x0 + w, y), th) }
            if (x == 9) drawCircle(Color(0xFFD4AF37), th * .55f, Offset(x0 + w + th * 1.5f, y)) else if (x == 6) {
                drawLine(Color(0xFFD4AF37), Offset(x0 + w + th, y - th * .5f), Offset(x0 + w + th * 2f, y + th * .5f), 4f); drawLine(Color(0xFFD4AF37), Offset(x0 + w + th, y + th * .5f), Offset(x0 + w + th * 2f, y - th * .5f), 4f) }
        }
    }
}
