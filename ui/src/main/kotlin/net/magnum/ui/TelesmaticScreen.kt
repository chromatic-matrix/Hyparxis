package net.magnum.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import net.magnum.core.Kamea
import net.magnum.core.Telesmatic
import org.json.JSONObject

object TelesmaticState { val open = mutableStateOf(false); val name = mutableStateOf(listOf<String>()); fun reset() { open.value = false; name.value = emptyList() } }

fun loadTelesmatic(ctx: android.content.Context): Map<String, Telesmatic.Letter>? = runCatching {
    val a = JSONObject(ctx.assets.open("telesmatic.json").bufferedReader().use { it.readText() }).getJSONArray("letters")
    (0 until a.length()).map { a.getJSONObject(it) }.associate { o -> o.getString("name") to Telesmatic.Letter(o.getString("name"), if (o.isNull("attribute")) null else o.getString("attribute"), o.getString("king_colour")) }
}.getOrNull()

/** An approximate screen colour for a King-scale colour name (the names are the book's; the swatches are only a guide). */
fun swatch(name: String): Color { val n = name.lowercase()
    return when { n.contains("pale yellow") -> Color(0xFFFFF59D); n.contains("orange scarlet") -> Color(0xFFFF5722); n.contains("red orange") -> Color(0xFFFF6E40)
        n.contains("yellow, greenish") -> Color(0xFFD4E157); n.contains("green, yellowish") -> Color(0xFFAED581); n.contains("green blue") || n.contains("blue-green") -> Color(0xFF26A69A)
        n.contains("emerald") -> Color(0xFF2E9E5B); n.contains("deep blue") -> Color(0xFF1A3A9A); n.contains("indigo") -> Color(0xFF3F3AA0); n.contains("crimson") -> Color(0xFFB0124A)
        n.contains("scarlet") -> Color(0xFFE53935); n.contains("amber") -> Color(0xFFFFB300); n.contains("violet") -> Color(0xFF8E44AD); n.contains("orange") -> Color(0xFFFF9800)
        n.contains("yellow") -> Color(0xFFFFEB3B); n.contains("blue") -> Color(0xFF2F6FD8); n.contains("white") -> Color(0xFFEEEEEE); n.contains("citrine") -> Color(0xFFB5A642)
        else -> Color(0xFF9E9E9E) } }

/** Build a Golden Dawn telesmatic image from a Hebrew name, letter by letter, with a coloured figure from head to feet. */
@Composable
fun TelesmaticScreen(accent: Color, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val table = remember { loadTelesmatic(ctx) }
    var name by TelesmaticState.name
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Telesmatic image", "A figure from the letters of a Hebrew name (Golden Dawn)", accent, onBack) }
        if (table == null) { item { Section("Not available", accent) { Text("The letter table is missing from this build.") } }; return@LazyColumn }
        item { Section("The name", accent) {
            Text(if (name.isEmpty()) "Tap the letters in order, first letter first." else name.joinToString(" ") { l -> "${Kamea.HEBREW.first { it.name == l }.glyph} $l" }, fontSize = 14.sp)
            @OptIn(ExperimentalLayoutApi::class) FlowRow { Kamea.HEBREW.forEach { L -> OutlinedButton({ name = name + L.name }, Modifier.padding(2.dp), contentPadding = PaddingValues(6.dp)) { Text("${L.glyph} ${L.name}", fontSize = 12.sp) } } }
            Row { TextButton({ name = name.dropLast(1) }) { Text("Undo") }; TextButton({ name = emptyList() }) { Text("Clear") }
                TextButton({ name = listOf("Samekh", "Nun", "Daleth", "Lamed", "Peh", "Vav", "Nun") }) { Text("Example: Sandalphon") } }
        } }
        if (name.isNotEmpty()) {
            val im = Telesmatic.build(name, table)
            item { Section("The figure", accent) {
                Canvas(Modifier.magnify("Telesmatic figure", "Telesmatic image").fillMaxWidth().height(320.dp).semantics { contentDescription = "Telesmatic figure: " + im.parts.joinToString { "${it.body} ${it.colour}" } + ", ${im.sex}" }) {
                    val n = im.parts.size; val h = size.height / n; val cx = size.width / 2
                    im.parts.forEachIndexed { i, p -> val w = size.width * when (p.body) { "head" -> 0.16f; "neck" -> 0.10f; "shoulders" -> 0.42f; "chest and heart" -> 0.34f; "hips and thighs" -> 0.30f; "legs" -> 0.20f; "feet" -> 0.26f; else -> 0.3f }
                        drawRoundRect(swatch(p.colour), Offset(cx - w / 2, i * h + 2f), Size(w, h - 4f), CornerRadius(if (p.body == "head") w / 2 else 12f)) }
                    if (im.endings.any { it.contains("EL") }) { drawLine(accent, Offset(cx - size.width * 0.21f, h * 1.8f), Offset(cx - size.width * 0.42f, h * 0.4f), 6f); drawLine(accent, Offset(cx + size.width * 0.21f, h * 1.8f), Offset(cx + size.width * 0.42f, h * 0.4f), 6f) }
                }
                KV("Sex of the figure", "${im.sex} (masculine ${im.masculine}, feminine ${im.feminine})"); im.endings.forEach { Text(it.replaceFirstChar { c -> c.uppercase() } + ".", fontSize = 13.sp, color = accent) }
            } }
            item { Section("Rose-cross sigil of the name", accent) {
                var lay by remember { net.magnum.core.RoseCross.load(ctx); mutableStateOf(net.magnum.core.RoseCross.layout) }
                Row(Modifier.horizontalScroll(rememberScrollState())) { net.magnum.core.RoseCross.Layout.values().forEach { l -> FilterChip(lay == l, { net.magnum.core.RoseCross.choose(ctx, l); lay = l }, { Text(l.label, fontSize = 13.sp) }, Modifier.padding(end = 6.dp)) } }
                var once by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
                FilterChip(once, { once = !once }, { Text("Each petal once", fontSize = 13.sp) })
                val sg = remember(name, lay, once) { net.magnum.core.RoseCross.sigil(name, lay, once) }
                val ink = Ink; val dim = Dim
                Canvas(Modifier.fillMaxWidth().aspectRatio(1f).semantics { contentDescription = "Rose-cross sigil: " + sg.marks.joinToString { "${it.kind} at ${it.letter}" } }) {
                    val R = size.minDimension / 2 * 0.86f; val c = Offset(size.width / 2, size.height / 2)
                    fun at(sp: net.magnum.core.RoseCross.Spot) = Offset(c.x + R * sp.x.toFloat(), c.y + R * sp.y.toFloat())
                    listOf(1.0f, lay.r2.toFloat(), lay.r3.toFloat()).forEach { drawCircle(dim.copy(alpha = 0.35f), R * it, c, style = androidx.compose.ui.graphics.drawscope.Stroke(1.2f)) }
                    drawIntoCanvas { cv -> val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = dim.toArgb(); textSize = R * 0.09f; textAlign = android.graphics.Paint.Align.CENTER }
                        net.magnum.core.RoseCross.SPOTS.values.forEach { sp -> val o = at(sp); cv.nativeCanvas.drawText(Kamea.HEBREW.first { it.name == sp.letter }.glyph, o.x, o.y + R * 0.03f, p) } }
                    val pts = sg.path.map { at(it) }
                    pts.zipWithNext().forEach { (a, b) -> drawLine(accent, a, b, 5f) }
                    sg.marks.forEach { m -> val o = pts[m.at]
                        when { m.kind == "start circle" -> drawCircle(accent, R * 0.05f, o, style = androidx.compose.ui.graphics.drawscope.Stroke(4f))
                            m.kind == "end bar" && pts.size > 1 -> { val d = o - pts[pts.size - 2]; val l = kotlin.math.sqrt(d.x * d.x + d.y * d.y).coerceAtLeast(1f); val nv = Offset(-d.y / l, d.x / l) * (R * 0.06f); drawLine(accent, o - nv, o + nv, 5f) }
                            m.kind.startsWith("wave") -> drawCircle(accent, R * 0.07f, o, style = androidx.compose.ui.graphics.drawscope.Stroke(2.5f))
                            m.kind == "noose" -> drawCircle(accent, R * 0.04f, at(net.magnum.core.RoseCross.SPOTS.getValue(m.letter)), style = androidx.compose.ui.graphics.drawscope.Stroke(2.5f)) } }
                }
                Text(sg.marks.joinToString(" · ") { "${it.kind} (${it.letter})" }, fontSize = 12.sp)
                if (once) Text("Each petal once: a letter already used is not visited again, so Yod Daleth Yod Aleph Lamed runs Yod, Daleth, Aleph, Lamed. This is how The 360 Angels of Power draws its sigils: 33 of its 360 names repeat a letter, and every one of those figures passes each petal once.", fontSize = 12.sp, color = dim)
                Text("Outer ring the 12 single letters (Heh, Aries, at the top), middle the 7 doubles (Daleth over Libra), inner the 3 mothers (Aleph under the air arm). " + (if (lay == net.magnum.core.RoseCross.Layout.PRINTED) "Drawn as two of your books print it: the signs go down the left side, and Peh and Kaph stand either side of the upright (Echols, Ritual, p. 172; and every one of the 360 sigils of The 360 Angels of Power, which were checked against it). Until 24 Dec 2026 the app drew the mirror of this."
                    else "The app's first drawing, from Zalewski's account of Mathers' lamen (pp. 153-156), which does not say on which side the signs descend: drawn down the right side, the doubles as Peh, Resh, Beth, Daleth, Gimel, Kaph, Tav. It is the mirror of the printed rose, with Kaph and Tav changed about."), fontSize = 12.sp, color = dim)
            } }
            item { Section("Letter by letter", accent) { im.parts.forEach { p -> KV("${p.letter}: ${p.body}", "${p.attribute} · ${p.colour}") } } }
        }
        item { Text("Rule: Mathers, as Zalewski gives it in Talismans & Evocations of the Golden Dawn (2002), pp. 212-221, paraphrased; colours from the King scale, Liber 777 column XV. Mathers' table as printed has no entry for Daleth. Body parts between head and feet are spread evenly; the colour swatches are approximations of the colour names.",
            Modifier.padding(16.dp), fontSize = 12.sp, color = Dim) }
        item { Spacer(Modifier.height(40.dp)) }
    }
}
