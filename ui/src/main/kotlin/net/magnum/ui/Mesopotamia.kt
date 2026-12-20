package net.magnum.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.CoreDb
import kotlin.math.cos
import kotlin.math.sin

/*
 * Tabulae Mesopotamiae: the gods, demons and symbols of ancient Mesopotamia from J. Black and A. Green, "Gods, Demons
 * and Symbols of Ancient Mesopotamia" (British Museum Press, 1992), as mined into the book tables (archive id
 * ARCHIVE-BOOK-REF-0012; extracted facts with pages, for private study). Each room is one of the book's own tables.
 * The few emblems drawn here are simplified drawings of symbols the book names for each god (crescent, eight-pointed
 * star, solar disc, spade, stylus, forked lightning); they are labelled as drawings, not reproductions of any object.
 * Where the book gives no planet for a god (Mars and Saturn have none), nothing is filled in.
 */
const val MESO_ID = "ARCHIVE-BOOK-REF-0012"
private val BASALT = Color(0xFF2A2622); private val SANDSTONE = Color(0xFFB99A6A); private val CLAY = Color(0xFF8C5A3C)

private data class MesoRoom(val key: String, val title: String, val match: String)
private val ROOMS = listOf(
    MesoRoom("sky", "Gods of the sky", "Star, planet and number"), MesoRoom("kudurru", "Symbols on the stones", "Symbols on kudurrus"),
    MesoRoom("symbols", "All divine symbols", "Divine symbols and emblems"), MesoRoom("beasts", "Beasts of the gods", "Beasts of the gods"),
    MesoRoom("guard", "Protectors and demons", "Protective figures, demons"), MesoRoom("zodiac", "Babylonian zodiac", "zodiacal constellations"),
    MesoRoom("numbers", "Numbers of the gods", "Numbers associated"), MesoRoom("index", "Every entry", "Index of gods"))

/** Which drawn emblem (if any) stands for a god named in a row, by the symbol the book gives that god. */
fun mesoEmblemFor(text: String): String? {
    val t = text.lowercase()
    return when {
        listOf("sin (", "nanna", "suen", "crescent").any { it in t } -> "crescent"
        listOf("inana", "ištar", "istar", "venus", "eight-pointed").any { it in t } -> "star"
        listOf("šamaš", "samas", "utu", "solar disc").any { it in t } -> "sun"
        listOf("marduk", "spade", "marru").any { it in t } -> "spade"
        listOf("nabû", "nabu", "stylus", "wedge").any { it in t } -> "stylus"
        listOf("adad", "iškur", "lightning").any { it in t } -> "lightning"
        else -> null
    }
}

/** A simplified drawn emblem in a fired-clay roundel; [kind] from [mesoEmblemFor], or the sign DINGIR ("god") when null. */
fun DrawScope.mesoEmblem(kind: String?, gold: Color) {
    val r = size.minDimension / 2; val c = center
    drawCircle(Brush.radialGradient(listOf(CLAY.copy(alpha = 0.95f), BASALT), c + Offset(-r * 0.2f, -r * 0.25f), r * 1.1f), r, c)
    drawCircle(SANDSTONE.copy(alpha = 0.7f), r * 0.94f, c, style = Stroke(r * 0.05f))
    val w = (r * 0.07f).coerceAtLeast(1.2f)
    fun p(deg: Double, rr: Float) = Offset(c.x + rr * cos(Math.toRadians(deg)).toFloat(), c.y - rr * sin(Math.toRadians(deg)).toFloat())
    when (kind) {
        "crescent" -> { val o = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c + Offset(0f, r * 0.1f), r * 0.5f)) }
            val b = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c + Offset(0f, -r * 0.12f), r * 0.44f)) }
            drawPath(Path.combine(PathOperation.Difference, o, b), gold) }
        "star" -> { for (i in 0 until 8) { val a = 90.0 + i * 45.0
                val path = Path().apply { moveTo(c.x, c.y); val l = p(a - 9, r * 0.22f); lineTo(l.x, l.y); val t = p(a, r * 0.66f); lineTo(t.x, t.y); val rr = p(a + 9, r * 0.22f); lineTo(rr.x, rr.y); close() }
                drawPath(path, gold) }
            drawCircle(gold, r * 0.7f, c, style = Stroke(w * 0.6f)) }
        "sun" -> { drawCircle(gold, r * 0.66f, c, style = Stroke(w))
            for (i in 0 until 4) { val a = 90.0 + i * 90.0; val path = Path().apply { moveTo(c.x, c.y); val l = p(a - 12, r * 0.16f); lineTo(l.x, l.y); val t = p(a, r * 0.6f); lineTo(t.x, t.y); val rr = p(a + 12, r * 0.16f); lineTo(rr.x, rr.y); close() }; drawPath(path, gold) }
            for (i in 0 until 4) { val a = 45.0 + i * 90.0; val path = Path(); val s = p(a, r * 0.12f); path.moveTo(s.x, s.y)
                for (k in 1..6) { val q = p(a + if (k % 2 == 0) 7 else -7, r * (0.12f + k * 0.08f)); path.lineTo(q.x, q.y) }; drawPath(path, gold, style = Stroke(w * 0.8f)) } }
        "spade" -> { drawLine(gold, Offset(c.x, c.y + r * 0.62f), Offset(c.x, c.y - r * 0.1f), w * 1.2f)
            drawPath(Path().apply { moveTo(c.x, c.y - r * 0.62f); lineTo(c.x + r * 0.26f, c.y - r * 0.1f); lineTo(c.x - r * 0.26f, c.y - r * 0.1f); close() }, gold) }
        "stylus" -> { drawLine(gold, Offset(c.x, c.y + r * 0.62f), Offset(c.x, c.y - r * 0.2f), w * 1.4f)
            drawPath(Path().apply { moveTo(c.x - r * 0.22f, c.y - r * 0.28f); lineTo(c.x + r * 0.22f, c.y - r * 0.28f); lineTo(c.x, c.y - r * 0.62f); close() }, gold) }
        "lightning" -> { for (s in listOf(-1f, 1f)) { val path = Path(); path.moveTo(c.x + s * r * 0.08f, c.y + r * 0.6f)
                path.lineTo(c.x + s * r * 0.18f, c.y + r * 0.15f); path.lineTo(c.x + s * r * 0.02f, c.y - r * 0.05f); path.lineTo(c.x + s * r * 0.3f, c.y - r * 0.6f); drawPath(path, gold, style = Stroke(w * 1.3f, join = StrokeJoin.Round)) } }
        else -> { // DINGIR, the cuneiform determinative for a god: four crossing wedge-strokes (drawn, simplified)
            for (i in 0 until 4) { val a = i * 45.0; val s = p(a, r * 0.56f); val e = p(a + 180, r * 0.56f)
                drawLine(gold, s, e, w)
                drawPath(Path().apply { val h = p(a, r * 0.62f); val l = p(a + 9, r * 0.44f); val rr = p(a - 9, r * 0.44f); moveTo(h.x, h.y); lineTo(l.x, l.y); lineTo(rr.x, rr.y); close() }, gold) } }
    }
}

@Composable
fun MesoEmblem(kind: String?, size: Dp, gold: Color = Color(0xFFE6CA90)) {
    Canvas(Modifier.size(size).semantics { contentDescription = "Drawn emblem: " + (kind ?: "the sign for a god") }) { mesoEmblem(kind, gold) }
}

/** The room: a kudurru-stone hero with the celestial triad, then the book's tables as rooms, a search, and page badges. */
@Composable
fun MesopotamiaScreen(accent: Color = Color(0xFFE6CA90), onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val ctx = LocalContext.current
    val tables by produceState<List<CoreDb.BookTable>?>(null) { value = withContext(Dispatchers.IO) { runCatching { CoreDb.get(ctx).bookTables(MESO_ID) }.getOrDefault(emptyList()) } }
    var room by rememberSaveable { mutableStateOf("sky") }
    var q by rememberSaveable { mutableStateOf("") }
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Gods and symbols of Mesopotamia", "Black and Green 1992 · as the book states", onBack = onBack) }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).clip(RoundedCornerShape(topStart = 60.dp, topEnd = 60.dp, bottomStart = 8.dp, bottomEnd = 8.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF4A423A), BASALT, Color(0xFF1C1916)))).damask(SANDSTONE, 0.06f, 28f)
                .border(1.5.dp, Brush.verticalGradient(listOf(SANDSTONE, CLAY.copy(alpha = 0.4f))), RoundedCornerShape(topStart = 60.dp, topEnd = 60.dp, bottomStart = 8.dp, bottomEnd = 8.dp))
                .padding(vertical = 18.dp, horizontal = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) { MesoEmblem("crescent", 58.dp); MesoEmblem("star", 58.dp); MesoEmblem("sun", 58.dp) }
                Spacer(Modifier.height(10.dp))
                Text("TABULAE MESOPOTAMIAE · TABLETS OF MESOPOTAMIA", color = accent, fontFamily = TitleFont, fontSize = 17.sp, letterSpacing = 3.sp)
                Text("Sin's crescent, Ištar's eight-pointed star and Šamaš's solar disc, each as the book gives the god's symbol. Simplified drawings, not copies of any stone.",
                    color = Soft, fontSize = 12.sp, textAlign = TextAlign.Center, fontFamily = BookFont, modifier = Modifier.padding(top = 4.dp))
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) { listOf("spade", "stylus", "lightning", null).forEach { MesoEmblem(it, 34.dp) } }
                Text("Marduk's spade · Nabû's stylus · Adad's lightning · the sign for 'god'", color = Dim, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
            }
        }
        item { SourceBadge("J. Black and A. Green, Gods, Demons and Symbols of Ancient Mesopotamia (1992)", "pages on each row", "extracted facts, private study", accent) }
        item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ROOMS.forEach { r -> FilterChip(room == r.key, { room = r.key }, { Text(r.title) }) } } }
        item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), label = { Text("Find a god, demon, symbol or beast") }, singleLine = true, trailingIcon = { net.magnum.ui.ClearButton(q) { q = "" } }) }
        val ts = tables
        if (ts == null) { item { Text("Opening the tablets…", Modifier.padding(16.dp), color = Dim) }; return@LazyColumn }
        if (ts.isEmpty()) { item { Text("The Mesopotamia tables are not in this build's database.", Modifier.padding(16.dp), color = Dim) }; return@LazyColumn }
        val r = ROOMS.first { it.key == room }
        val t = ts.firstOrNull { it.title.contains(r.match, ignoreCase = true) } ?: ts.first()
        val rows = t.rows.filter { row -> q.isBlank() || row.any { it.contains(q.trim(), ignoreCase = true) } }
        item { Text(t.title, Modifier.padding(horizontal = 16.dp, vertical = 6.dp), color = accent, fontFamily = TitleFont, fontSize = 14.sp) }
        if (room == "sky") item { Text("The book pairs no god with Mars or Saturn, and gives Mercury to Nabû only as possible; those gaps are left as the book leaves them.",
            Modifier.padding(horizontal = 16.dp), color = Soft, fontSize = 12.sp) }
        items(rows) { row -> MesoRow(t.cols, row, accent) }
        item { Text("${rows.size} of ${t.rows.size} rows", Modifier.padding(16.dp), color = Dim, fontSize = 12.sp) }
    }
}

@Composable
private fun MesoRow(cols: List<String>, row: List<String>, accent: Color) {
    val shape = RoundedCornerShape(12.dp)
    val pageIdx = cols.indexOfLast { it.contains("pdf page", true) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).clip(shape)
        .background(Brush.horizontalGradient(listOf(CLAY.copy(alpha = 0.22f), Panel.copy(alpha = 0.6f))))
        .border(1.dp, Brush.horizontalGradient(listOf(SANDSTONE.copy(alpha = 0.6f), Color.Transparent)), shape).padding(10.dp), verticalAlignment = Alignment.Top) {
        MesoEmblem(mesoEmblemFor(row.joinToString(" ")), 40.dp)
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(row.firstOrNull() ?: "", color = Ink, fontFamily = TitleFont, fontSize = 15.sp)
            row.drop(1).forEachIndexed { i, v -> val k = cols.getOrNull(i + 1) ?: ""
                if (v.isNotBlank() && i + 1 != pageIdx) Text((if (k.isNotBlank()) "$k: " else "") + v, color = Soft, fontSize = 12.5.sp, fontFamily = BookFont) }
        }
        if (pageIdx >= 0) row.getOrNull(pageIdx)?.takeIf { it.isNotBlank() }?.let { Text("pdf p. $it", Modifier.padding(start = 6.dp).border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp), color = accent, fontSize = 12.sp) }
    }
}
