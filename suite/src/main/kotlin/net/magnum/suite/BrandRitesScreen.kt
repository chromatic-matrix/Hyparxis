package net.magnum.suite

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.BrandRites
import net.magnum.ui.*

/** Brand's forty-nine Enochian rites as a course: where you are, each rite with its sigil from your own copy, and the ritual player. */
@Composable
fun BrandRitesScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val d = remember { runCatching { BrandRites.load(ctx) }.getOrNull() }; val sp = remember { ctx.getSharedPreferences("brand_rites", 0) }
    var tick by remember { mutableIntStateOf(0) }; var open by rememberSaveable { mutableStateOf<Int?>(null) }; var perform by remember { mutableStateOf<BrandRites.Rite?>(null) }
    // Each reads the counter, so whatever part of the screen shows a count is drawn again when a day is added or taken back.
    fun days(n: Int): Int { tick; return sp.getInt("days_$n", 0) }
    fun last(n: Int): String { tick; return sp.getString("last_$n", "") ?: "" }
    if (d == null) { Column(Modifier.fillMaxSize().statusBarsPadding()) { TopBar("The forty-nine rites", "", Gold, back); Text("The rites are not in this build.", Modifier.padding(16.dp), color = Dim) }; return }
    perform?.let { r -> RitualPlayer(r.name, "brand:${r.n}", BrandRites.steps(r), Gold) { perform = null } }
    androidx.activity.compose.BackHandler(enabled = open != null) { open = null }
    open?.let { n -> d.rites.firstOrNull { it.n == n }?.let { r -> val bmp = remember(r.n) { runCatching { ctx.assets.open(r.sigil).use { BitmapFactory.decodeStream(it) } }.getOrNull() }; val today = java.time.LocalDate.now().toString()
        LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) { item { TopBar(r.name, "Rite ${r.n} of 49 · your copy, pp. ${r.pages}", Gold) { open = null } }
            item { Section("What it is for", Gold) { Text(r.purpose, color = Ink, fontSize = 15.sp, lineHeight = 22.sp); if (r.timing.isNotBlank()) Text("When: ${r.timing}", color = Soft, fontSize = 13.sp) } }
            if (bmp != null) item { Image(bmp.asImageBitmap(), "The sigil of ${r.name}", Modifier.fillMaxWidth().padding(horizontal = 16.dp).aspectRatio(bmp.width.toFloat() / bmp.height)
                .clickable { SacredView.show(SeeItem("brand_${r.n}", "Sigil of ${r.name}", "From your own copy", credit = "${d.book}, p. ${r.sigilPage}. A picture from your own copy of the book, for your own use.", load = { c -> runCatching { c.assets.open(r.sigil).use { BitmapFactory.decodeStream(it) } }.getOrNull() })) })
                Text("The sigil, from your own copy (p. ${r.sigilPage}). Tap to see it large or print it to size.", Modifier.padding(horizontal = 16.dp, vertical = 4.dp), color = Dim, fontSize = 12.sp) }
            item { Section("The names", Gold) { r.powers.forEach { (k, v) -> Text("$k: $v", color = Ink, fontSize = 15.sp) }; if (r.say.isNotBlank()) Text(r.say, Modifier.padding(top = 6.dp), color = Gold, fontSize = 14.sp, lineHeight = 20.sp)
                Text("Names and how they are said are as the book prints them.", color = Dim, fontSize = 12.sp) } }
            item { Column(Modifier.padding(horizontal = 12.dp)) { Button({ perform = r }, Modifier.fillMaxWidth()) { Text("Perform it step by step", fontSize = 16.sp) }
                OutlinedButton({ if (last(r.n) != today) { sp.edit().putInt("days_${r.n}", days(r.n) + 1).putString("last_${r.n}", today).apply(); tick++ } }, Modifier.fillMaxWidth(), enabled = last(r.n) != today) { Text(if (last(r.n) == today) "Done today" else "I did it today") }
                Text("So far: ${BrandRites.standing(days(r.n))}." + (if (days(r.n) > 0) "  " else ""), color = Soft, fontSize = 13.sp)
                if (days(r.n) > 0) TextButton({ sp.edit().putInt("days_${r.n}", (days(r.n) - 1).coerceAtLeast(0)).putString("last_${r.n}", "").apply(); tick++ }) { Text("Take one day back") } } }
            item { Section("The rite, step by step", Gold) { BrandRites.steps(r).forEachIndexed { i, st -> Text("${i + 1}. $st", Modifier.padding(vertical = 4.dp), color = Ink, fontSize = 15.sp, lineHeight = 22.sp) }
                Text("The steps are restated from your copy; the words of the call are read from its page.", color = Dim, fontSize = 12.sp) } }
            if (r.why.isNotBlank()) item { Section("Why, as the book says", Gold) { Text(r.why, color = Soft, fontSize = 14.sp, lineHeight = 20.sp) } }
            item { Spacer(Modifier.height(24.dp)) } }; return } }
    val now = BrandRites.current(d) { days(it) }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), state = rememberKeptListState()) {
        item { TopBar("The forty-nine rites", "Brand's Enochian course, paced as his book says", Gold, back) }
        item { Section("Where you are", Gold) { if (now == null) Text("All forty-nine rites have had their three days.", color = Ink, fontSize = 16.sp) else { Text("Rite ${now.n}: ${now.name.substringAfter("– ").substringAfter("- ")}", color = Ink, fontSize = 18.sp, fontFamily = TitleFont)
                Text(BrandRites.standing(days(now.n)).replaceFirstChar { it.uppercase() } + ".", color = Soft, fontSize = 14.sp); Button({ open = now.n }, Modifier.fillMaxWidth().padding(top = 6.dp)) { Text("Open this rite") } }
            Text("${d.rites.count { days(it.n) >= BrandRites.LEAST }} of 49 done. One rite at a time, in the book's order, once a day: three days at least, seven as the rule, rest or move on after eleven (pp. 12-14, 41).", Modifier.padding(top = 6.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
        items(d.rites) { r -> Row(Modifier.fillMaxWidth().clickable { open = r.n }.padding(horizontal = 16.dp, vertical = 8.dp)) { Column(Modifier.weight(1f)) { Text(r.name, color = if (r.n == now?.n) Gold else Ink, fontSize = 15.sp)
            Text(r.purpose, color = Dim, fontSize = 12.sp, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) }; Text(if (days(r.n) > 0) "${days(r.n)} d" else "", color = if (days(r.n) >= BrandRites.LEAST) Gold else Soft, fontSize = 13.sp) } }
        item { Section("The book's rules for the course", Gold) { d.rules.forEach { Text("${it.topic.replaceFirstChar { c -> c.uppercase() }}: ${it.rule} (p. ${it.page})", Modifier.padding(vertical = 2.dp), color = Soft, fontSize = 13.sp, lineHeight = 19.sp) }
            d.safety.forEach { Text(it, Modifier.padding(vertical = 2.dp), color = Dim, fontSize = 12.sp) }
            Text("${d.book}. The sigils are pictures from your own copy, for your own use; they are not in the app's code on GitHub.", Modifier.padding(top = 6.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
        item { Spacer(Modifier.height(24.dp)) }
    }
}
