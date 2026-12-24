package net.magnum.suite

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.DayTables
import net.magnum.ui.*

/** The Key of Solomon's hours with their names and angels, the seven letters of the days with their squares, and casting a number: each as its book gives it. */
@Composable
fun DayTablesScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val d = remember { runCatching { DayTables.load(ctx) }.getOrNull() }
    val now = remember { java.time.LocalDateTime.now() }; val today = DayTables.DAYS[now.dayOfWeek.value % 7]
    var tab by rememberSaveable { mutableStateOf("The Key's hours") }; var day by rememberSaveable { mutableStateOf(today) }; var num by rememberSaveable { mutableStateOf("") }; var asPrinted by rememberSaveable { mutableStateOf(false) }
    if (d == null) { Column(Modifier.fillMaxSize().statusBarsPadding()) { TopBar("Hours and letters of the days", "", Gold, back); Text("This part is not in this build.", Modifier.padding(16.dp), color = Dim) }; return }
    @Composable fun Days() { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { DayTables.DAYS.forEach { x -> FilterChip(day == x, { day = x }, { Text(if (x == today) "$x (today)" else x) }, Modifier.padding(end = 6.dp)) } } }
    @Composable fun Grid(g: List<List<String>>, other: List<List<String>>?) { Column(Modifier.padding(top = 6.dp)) { g.forEachIndexed { r, row -> Row { row.forEachIndexed { c, x -> val odd = other != null && other[r][c] != x
        Box(Modifier.size(40.dp).padding(1.dp).background(if (odd) Warn.copy(alpha = .22f) else Gold.copy(alpha = .10f)), contentAlignment = Alignment.Center) { Text(x, color = Ink, fontSize = 20.sp, textAlign = TextAlign.Center) } } } } } }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("Hours and letters of the days", "The Key of Solomon's hours; the seven letters; casting a number", Gold, back) }
        item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { listOf("The Key's hours", "Letters of the days", "Cast a number", "Rune tides").forEach { t -> FilterChip(tab == t, { tab = t }, { Text(t) }, Modifier.padding(end = 6.dp)) } } }
        when (tab) {
            "The Key's hours" -> { val hs = d.hours(day); val cur = if (day == today) d.hourAt(now.hour) else 0
                item { Days() }
                if (cur > 0) item { hs[cur - 1].let { h -> Section("This hour by the Key's table", Gold) { Text("Hour ${h.n}: ${h.name}", color = Ink, fontSize = 20.sp); Text("${h.planet} · the angel ${h.angel}", color = Gold, fontSize = 16.sp) } } }
                items(hs, key = { it.n }) { h -> Row(Modifier.fillMaxWidth().background(if (h.n == cur) Gold.copy(alpha = .12f) else androidx.compose.ui.graphics.Color.Transparent).padding(horizontal = 16.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${h.n}", Modifier.width(34.dp), color = Dim, fontSize = 14.sp); Column(Modifier.weight(1f)) { Text(h.name, color = Ink, fontSize = 16.sp); if (h.printed.isNotBlank()) Text("Corrected. Your copy prints ${h.printed} here.", color = Warn, fontSize = 12.sp) }
                    Text(h.planet, Modifier.width(78.dp), color = Soft, fontSize = 14.sp); Text(h.angel, Modifier.width(78.dp), color = Gold, fontSize = 14.sp) } }
                item { Text(d.keyNote, Modifier.padding(horizontal = 16.dp, vertical = 8.dp), color = Soft, fontSize = 13.sp, lineHeight = 19.sp) }
                item { Text("The hours here are counted by the clock from midnight, hour 1 from midnight to one, as this table is laid out. The app's own planetary hours elsewhere are the unequal hours counted from sunrise, so the two will often name different planets for the same moment. ${d.keySource}.", Modifier.padding(horizontal = 16.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
            "Letters of the days" -> { val l = d.letters.first { it.day == day }
                item { Days() }
                item { Section("${l.day}: the letter ${l.letterName}", Gold) { Text(l.letter, color = Gold, fontSize = 44.sp); Text("The Name ${l.name} · ${l.planet}", color = Ink, fontSize = 17.sp)
                    if (l.differs > 0) Row(Modifier.padding(top = 6.dp)) { FilterChip(!asPrinted, { asPrinted = false }, { Text("By the rule") }, Modifier.padding(end = 6.dp)); FilterChip(asPrinted, { asPrinted = true }, { Text("As your copy prints it") }) }
                    val shown = if (asPrinted && l.differs > 0) l.printed else l.square; Grid(shown, if (l.differs > 0) (if (asPrinted) l.square else l.printed) else null)
                    Text(if (l.differs == 0) "Your copy prints this square exactly so (p. ${l.page}). Shown as on the page: read each row from the right." else "${l.differs} of the 49 cells differ between the rule and the print (p. ${l.page}); they are shaded. Shown as on the page: read each row from the right.", Modifier.padding(top = 6.dp), color = Soft, fontSize = 13.sp, lineHeight = 19.sp) } }
                item { Text(d.lettersNote, Modifier.padding(horizontal = 16.dp, vertical = 6.dp), color = Soft, fontSize = 13.sp, lineHeight = 19.sp) }
                item { Text("These are the seven letters that do not occur in the Opening chapter of the Qur'an, each given to a day, a planet and a divine Name. ${d.lettersSource}.", Modifier.padding(horizontal = 16.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
            "Rune tides" -> { val yr = d.yearRune(now.toLocalDate()); val dr = d.dayRune(now.toLocalTime()); fun md(m: Int, dd: Int) = "$dd ${java.time.Month.of(m).getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH)}"
                fun clock(min: Int) = "%d:%02d".format(min / 60 % 24, min % 60)
                item { Section("Now", Gold) { Text("The rune of this tide of the year: ${yr.rune}", color = Ink, fontSize = 18.sp); Text("${md(yr.fromMonth, yr.fromDay)} to ${md(yr.toMonth, yr.toDay)}", color = Soft, fontSize = 14.sp)
                    Text("The rune of this tide of the day: ${dr.rune}", Modifier.padding(top = 8.dp), color = Ink, fontSize = 18.sp); Text("${clock(dr.begins)} to ${clock(dr.begins + 90)}", color = Soft, fontSize = 14.sp) } }
                items(d.tides, key = { it.rune }) { t -> Row(Modifier.fillMaxWidth().background(if (t == yr || t == dr) Gold.copy(alpha = .12f) else androidx.compose.ui.graphics.Color.Transparent).padding(horizontal = 16.dp, vertical = 5.dp)) {
                    Text(t.rune, Modifier.width(90.dp), color = Ink, fontSize = 16.sp); Text("${md(t.fromMonth, t.fromDay)} to ${md(t.toMonth, t.toDay)}", Modifier.weight(1f), color = Soft, fontSize = 14.sp); Text("${clock(t.begins)} to ${clock(t.begins + 90)}", color = Gold, fontSize = 14.sp) } }
                item { Text(d.runesNote + " " + d.runesSource + ".", Modifier.padding(16.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
            else -> { val n = num.toLongOrNull()
                item { OutlinedTextField(num, { v -> num = v.filter { it.isDigit() }.take(12) }, Modifier.fillMaxWidth().padding(horizontal = 12.dp), label = { Text("A number: the sum of a square, or of a name") }, singleLine = true) }
                if (n != null && n > 0) item { d.cast(n).let { c -> Section("$n, cast", Gold) {
                    listOf("By 12, the rising sign" to c.sign, "By 7, the day and its planet" to "${c.day}, ${c.planet}" + (if (c.king.isNotBlank()) "; the king ${c.king}" else ""), "By 28, the mansion of the Moon" to "mansion ${c.mansion} of 28", "By 4, the nature" to c.element, "By 3, the kind of incense" to c.incense).forEach { (k, v) ->
                        Row(Modifier.padding(vertical = 3.dp)) { Text(k, Modifier.weight(1f), color = Soft, fontSize = 14.sp); Text(v, Modifier.weight(1f), color = Ink, fontSize = 15.sp) } } } } }
                item { Text(d.castExample, Modifier.padding(horizontal = 16.dp, vertical = 8.dp), color = Soft, fontSize = 13.sp, lineHeight = 19.sp) }
                item { Text(d.castNote + " " + d.castSource + ".", Modifier.padding(horizontal = 16.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}
