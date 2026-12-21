package net.magnum.ui

import androidx.compose.runtime.saveable.rememberSaveable
import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject

/** One psalm in full: King James English and the Hebrew of the Leningrad Codex (both public domain). */
data class Psalm(val n: Int, val kjv: List<String>, val he: List<String>)

object Psalter {
    @Volatile private var cache: List<Psalm>? = null
    var source = ""; private set
    fun all(ctx: Context): List<Psalm> = cache ?: runCatching {
        val j = JSONObject(ctx.assets.open("psalms.json").bufferedReader().readText()); source = j.optString("source"); val a = j.getJSONArray("psalms")
        fun l(o: JSONObject, k: String): List<String> = o.getJSONArray(k).let { x -> List(x.length()) { x.getString(it) } }
        List(a.length()) { i -> val o = a.getJSONObject(i); Psalm(o.getInt("n"), l(o, "kjv"), l(o, "he")) }
    }.getOrDefault(emptyList()).also { if (it.isNotEmpty()) cache = it }
    fun get(ctx: Context, n: Int) = all(ctx).getOrNull(n - 1)
    /** Psalm numbers named in a text such as "19 (the heavens declare)" or "Psalms 8 and 19". */
    fun numbersIn(text: String): List<Int> = Regex("\\b(1[0-4][0-9]|150|[1-9][0-9]?)\\b").findAll(text).map { it.value.toInt() }.distinct().toList()
    /** Hebrew without cantillation (keeps vowels): U+0591-U+05AF removed. */
    fun plain(he: String) = he.filter { it.code !in 0x0591..0x05AF }
}

/** A psalm in full: Hebrew (right to left, accents optional), then every verse of the KJV. */
@Composable
fun PsalmText(p: Psalm, showHebrew: Boolean = true) {
    val ctx = LocalContext.current
    var accents by rememberSaveable { mutableStateOf(false) }
    var heb by remember { mutableStateOf(showHebrew) }
    Row { FilterChip(heb, { heb = !heb }, { Text("Hebrew") }); Spacer(Modifier.width(6.dp)); if (heb) FilterChip(accents, { accents = !accents }, { Text("Cantillation") })
        Spacer(Modifier.width(6.dp)); TextButton({ copyText(ctx, "Psalm ${p.n}", p.kjv.mapIndexed { i, v -> "${i + 1} $v" }.joinToString("\n")) }) { Text("Copy") } }
    if (heb) CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) { p.he.forEachIndexed { i, v ->
            Text("${i + 1} " + (if (accents) v else Psalter.plain(v)), Modifier.fillMaxWidth().padding(vertical = 3.dp), fontSize = 20.sp, lineHeight = 32.sp, color = Ink,
                style = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl, textAlign = TextAlign.Start)) } }
    }
    val illum = LocalIlluminated.current   // inside an illuminated page: rubric verse numbers in the margin, the first verse's initial, line-fillers
    p.kjv.forEachIndexed { i, v -> Row(Modifier.padding(vertical = 3.dp)) { Text("${i + 1}", color = if (illum) Rubric else Gold, fontSize = 12.sp, modifier = Modifier.width(26.dp))
        if (illum) IlluminatedText(v, fontSize = 16.sp, lineHeight = 24.sp, fontFamily = BookFont, color = Ink, initial = i == 0) else Text(v, fontSize = 16.sp, lineHeight = 24.sp, fontFamily = BookFont, color = Ink) } }
    Text(Psalter.source, fontSize = 12.sp, color = Dim, modifier = Modifier.padding(top = 6.dp))
}

/** The day's psalm(s) for a planet, from the planet table's "Psalm" entry, in full. */
@Composable
fun DailyPsalm(planetPsalm: String?, planet: String) {
    val ctx = LocalContext.current
    val nums = remember(planetPsalm) { planetPsalm?.let { Psalter.numbersIn(it.substringBefore("(")) }.orEmpty() }
    if (nums.isEmpty()) return
    var open by remember(planet) { mutableStateOf(false) }
    Column(Modifier.padding(vertical = 4.dp)) {
        Text("Psalm of the day: ${nums.joinToString(", ")}  ${planetPsalm?.substringAfter("(", "")?.trimEnd(')')?.let { "($it)" } ?: ""}", color = Gold, fontFamily = TitleFont, fontSize = 13.sp)
        TextButton({ open = !open }) { Text(if (open) "Hide the psalm" else "Read the full psalm") }
        if (open) nums.forEach { n -> Psalter.get(ctx, n)?.let { Text("Psalm $n", color = PLANET_COLOR[planet] ?: Gold, fontFamily = TitleFont, fontSize = 15.sp); PsalmText(it, showHebrew = false) } }
    }
}

/** All 150 psalms; tap one to read it in full. [extra] renders anything an app adds per psalm (e.g. its magical uses). */
@Composable
fun PsalterScreen(onBack: () -> Unit, extra: @Composable (Int) -> Unit = {}) {
    val ctx = LocalContext.current
    val all = remember { Psalter.all(ctx) }
    var open by remember { mutableStateOf<Int?>(null) }
    var q by rememberSaveable { mutableStateOf("") }
    open?.let { n -> androidx.activity.compose.BackHandler { open = null }
        val p = all[n - 1]
        LazyColumn(state = net.magnum.ui.rememberKeptListState()) { item { TopBar("Psalm $n", "${p.kjv.size} verses · KJV and Hebrew", onBack = { open = null }) }
            item { Section("Psalm $n") { PsalmText(p) } }; item { extra(n) }
            item { Row(Modifier.padding(12.dp)) { if (n > 1) TextButton({ open = n - 1 }) { Text("‹ Psalm ${n - 1}") }; Spacer(Modifier.weight(1f)); if (n < 150) TextButton({ open = n + 1 }) { Text("Psalm ${n + 1} ›") } } } }
        return
    }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("The Psalter", "150 psalms in full · King James and Hebrew", onBack = onBack) }
        item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(12.dp), label = { Text("Number or words") }, singleLine = true, trailingIcon = { net.magnum.ui.ClearButton(q) { q = "" } }) }
        items(all.filter { q.isBlank() || it.n.toString() == q.trim() || it.kjv.any { v -> v.contains(q, true) } }) { p ->
            Row(Modifier.fillMaxWidth().clickable { open = p.n }.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text("${p.n}", color = Gold, fontFamily = TitleFont, fontSize = 18.sp, modifier = Modifier.width(48.dp))
                Text(p.kjv.first(), fontSize = 14.sp, maxLines = 2, color = Ink)
            }
        }
    }
}
