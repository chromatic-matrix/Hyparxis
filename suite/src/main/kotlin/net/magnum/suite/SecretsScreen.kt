package net.magnum.suite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.ui.*
import org.json.JSONObject
import kotlin.math.cos
import kotlin.math.sin

/** Wellcome MS 4669 (1796), record GDQ-0008: the Heptacle with its verses, the seven angels of the nights, and the Book of Fate. */
@Composable fun SecretsScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val d = remember { JSONObject(ctx.assets.open("secrets1796.json").bufferedReader().use { it.readText() }) }
    val today = remember { java.time.LocalDate.now().dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.UK) }
    var tab by rememberSaveable { mutableStateOf(0) }; var day by rememberSaveable { mutableStateOf(today) }; var need by rememberSaveable { mutableStateOf(-1) }; var n by rememberSaveable { mutableStateOf(0) }; var typed by rememberSaveable { mutableStateOf("") }
    val o = d.getJSONObject("heptacle").getJSONArray("order").let { a -> (0 until 7).map { i -> a.getJSONArray(i).let { r -> (0..3).map(r::getString) } } }; val v = d.getJSONObject("heptacle").getJSONArray("verses"); val fate = d.getJSONObject("fate")
    @OptIn(ExperimentalLayoutApi::class) @Composable fun Days() = FlowRow { listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday").forEach { x -> FilterChip(day == x, { day = x }, { Text(x) }, Modifier.padding(2.dp)) } }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("Secrets of 1796", "Heptacle, night angels, Book of Fate", Gold, back); TabRow(tab) { listOf("Heptacle", "Night angel", "Book of Fate").forEachIndexed { i, t -> Tab(tab == i, { tab = i }, text = { Text(t) }) } } }
        when (tab) {
            0 -> { item { Section("The Heptacle", Gold) { Text("Choose the day of the planet that rules your need: its Name and angel turn to the top.", color = Soft); Days(); val top = o.indexOfFirst { it[1] == day }.coerceAtLeast(0); val ink = Ink.toArgb(); val gold = Gold
                    Canvas(Modifier.fillMaxWidth().aspectRatio(1f)) { val c = size.width / 2; val r = c * .97f; val w = 3f; fun pt(i: Double, q: Float) = androidx.compose.ui.geometry.Offset(c + q * sin(i * 2 * Math.PI / 7).toFloat(), c - q * cos(i * 2 * Math.PI / 7).toFloat())
                        drawCircle(gold, r, style = androidx.compose.ui.graphics.drawscope.Stroke(w)); val ap = r * cos(2 * Math.PI / 7).toFloat(); val hb = ap - r * .115f; val q = (hb / cos(Math.PI / 7)).toFloat()
                        for (i in 0..6) { drawLine(gold, pt(i.toDouble(), r), pt(i + 2.0, r), w); drawLine(gold, pt(i + .5, q), pt(i + 1.5, q), w) }
                        drawIntoCanvas { cv -> val p = android.graphics.Paint(1).apply { color = ink; textAlign = android.graphics.Paint.Align.CENTER; typeface = android.graphics.Typeface.SERIF }
                            for (i in 0..6) { cv.nativeCanvas.save(); cv.nativeCanvas.rotate(i * 360f / 7, c, c); val e = o[(i + top) % 7]; p.textSize = r * .082f; cv.nativeCanvas.drawText(e[3], c, c - ap + r * .085f, p); p.textSize = r * .072f; val l = e[2].split(" "); l.forEachIndexed { j, t -> cv.nativeCanvas.drawText(t, c, c - ap - r * (.03f + .075f * (l.size - 1 - j)), p) }; cv.nativeCanvas.restore() }
                            if (need >= 0) { p.textSize = r * .075f; val words = v.getJSONObject(need).getString("latin").split(" "); val rows = mutableListOf(""); words.forEach { t -> if (p.measureText(rows.last() + " " + t) > hb * 1.45f) rows += t else rows[rows.lastIndex] = (rows.last() + " " + t).trim() }; val f = minOf(1f, 11f / rows.size); p.textSize *= f; rows.forEachIndexed { k, t -> cv.nativeCanvas.drawText(t, c, c + (k - (rows.size - 1) / 2f) * p.textSize * 1.15f, p) } } } }
                    Text("Made of pure gold, pure silver or clean virgin wax (wax for illness). Begun before sunrise on this weekday, worked seven mornings facing east, finished on the eighth. Worn at the neck. Latin as the manuscript spells it.", color = Soft, fontSize = 14.sp) } }
                item { Text("Choose the need; its verse goes in the middle.", Modifier.padding(16.dp), color = Soft) }
                items(v.length()) { i -> val x = v.getJSONObject(i); TextButton({ need = if (need == i) -1 else i }, Modifier.fillMaxWidth()) { Column(Modifier.fillMaxWidth()) { Text(x.getString("need"), color = if (need == i) Gold else Ink); Text(x.getString("psalm"), color = Dim, fontSize = 13.sp); if (need == i) { Text(x.getString("latin"), color = Soft); if (x.getString("note").isNotBlank()) Text(x.getString("note"), color = Soft, fontSize = 14.sp); if (x.getString("group") == "Illness") Text("A prayer beside a doctor's care, not in place of it.", color = Dim, fontSize = 13.sp) } } } } }
            1 -> item { val a = d.getJSONArray("night"); val e = (0 until 7).map(a::getJSONObject).first { it.getString("day") == day }; Section(e.getString("angel") + ", angel of " + day, Gold) { Days(); Text(e.getString("title") + ": " + e.getString("english"), color = Ink, fontSize = 18.sp); Text(e.getString("planet"), color = Dim)
                Text("The prayer, in short: " + e.getString("prayer"), Modifier.padding(vertical = 8.dp), color = Ink); Text("Fast that day. At night cense the room, kneel with a blessed candle and pray. Write your question under his seal, lay it beneath the pillow, say his prayer and sleep.", color = Soft)
                Text("His seal is in the picture pack Star gems and seals. The same book names other angels for daytime prayer; it does not explain why.", color = Dim, fontSize = 13.sp) } }
            else -> item { Section("The Book of Fate", Gold) { Text(fate.getString("rules"), color = Soft); Text(fate.getString("prayer"), Modifier.padding(vertical = 8.dp), color = Ink); Text(fate.getString("names"), color = Gold)
                OutlinedTextField(typed, { t -> typed = t.filter { it.isDigit() }.take(3) }, label = { Text("Your number, 1 to 112") }, singleLine = true); Row { Button({ n = typed.toIntOrNull()?.takeIf { it in 1..112 } ?: 0 }) { Text("Read it") }; TextButton({ n = java.security.SecureRandom().nextInt(112) + 1; typed = "$n" }) { Text("Spin the pointer") } }
                if (n > 0) { val x = fate.getJSONArray("answers").getJSONObject(n - 1); Text("$n", color = Gold, fontSize = 34.sp); Text(when (x.getString("sense")) { "yes" -> "Favourable"; "wait" -> "Not yet, or with care"; else -> "Leave it" }, color = Dim); Text(x.getString("text"), color = Ink, fontSize = 20.sp) }
                Text("The old answers in our own plain words. A reading to think with, not a certainty.", Modifier.padding(top = 8.dp), color = Dim, fontSize = 13.sp) } }
        }
        item { Text(d.getString("source"), Modifier.padding(16.dp), color = Dim, fontSize = 12.sp) }
    }
}
