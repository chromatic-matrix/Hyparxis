package net.magnum.suite

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.AstroEngine
import net.magnum.core.CHALDEAN
import net.magnum.core.Dignities
import net.magnum.core.Horary
import net.magnum.ui.*
import java.time.ZonedDateTime

/** The chart of the moment a question is asked, with the books' rules for weighing it laid side by side. */
internal fun horaryChart(eng: AstroEngine, z: ZonedDateTime): Horary.Chart { val t = eng.time(z); val a = eng.time(z.minusHours(12)); val b = eng.time(z.plusHours(12))
    val lon = CHALDEAN.associateWith { eng.longitude(it, t) }; val v = CHALDEAN.associateWith { ((eng.longitude(it, b) - eng.longitude(it, a) + 540) % 360) - 180 }
    val asc = net.magnum.core.Angles.ascMc(eng, z).first
    val hour = (eng.planetaryHours(z.toLocalDate()) + eng.planetaryHours(z.toLocalDate().minusDays(1))).firstOrNull { !z.isBefore(it.start) && z.isBefore(it.end) }?.ruler ?: "Sun"
    return Horary.Chart(lon, v, asc, hour, net.magnum.core.Condition.above(lon.getValue("Sun"), asc)) }

@Composable
fun HoraryScreen(back: () -> Unit) {
    var question by rememberSaveable { mutableStateOf("") }; var house by rememberSaveable { mutableIntStateOf(0) }; var asked by rememberSaveable { mutableStateOf(0L) }
    val chart by produceState<Horary.Chart?>(null, asked) { value = null; if (asked > 0) value = withContext(Dispatchers.Default) { runCatching { horaryChart(AstroEngine(), ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(asked), java.time.ZoneId.systemDefault())) }.getOrNull() } }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("Horary desk", "A question, the sky of its moment, and the books' rules", Gold, back) }
        item { Text("Horary is the old art of judging one sincere question from the chart of the moment it is asked. This desk casts that chart and lays out what the books say to look at, each rule with its page. It weighs testimonies; it does not hand down an answer, and the weighing is yours. It is not for medical, legal or money decisions, and it does not judge whether anyone is alive.", Modifier.padding(16.dp, 8.dp), color = Soft, fontSize = 13.sp, lineHeight = 19.sp) }
        item { OutlinedTextField(question, { question = it }, Modifier.fillMaxWidth().padding(16.dp, 4.dp), label = { Text("Your question, as you would ask it once") }, minLines = 2) }
        item { Text("What is it about?", Modifier.padding(16.dp, 6.dp), color = Gold, fontSize = 14.sp) }
        Horary.TOPICS.forEach { t -> item { Row(Modifier.fillMaxWidth().clickable(onClickLabel = "Choose this") { house = t.house }.padding(horizontal = 8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) { RadioButton(house == t.house, { house = t.house }); Text("${t.house}. ${t.label}", color = Ink, fontSize = 14.sp) } } }
        item { Button({ asked = System.currentTimeMillis() }, Modifier.padding(16.dp, 8.dp), enabled = question.isNotBlank() && house > 0) { Text(if (asked == 0L) "Ask now" else "Ask again, now") }
            Text("The moment you press is the moment of the question. The old rule is to ask a thing once.", Modifier.padding(horizontal = 16.dp), color = Dim, fontSize = 12.sp) }
        val c = chart
        if (asked > 0 && c == null) item { Text("Casting the chart…", Modifier.padding(16.dp), color = Soft) }
        if (c != null && house > 0) {
            item { Section("The chart of the question", Gold) { Text("Rising: ${net.magnum.core.BradyStars.place(c.asc)}. Lord of the hour: ${c.hourRuler}. A ${if (c.day) "day" else "night"} chart. Whole-sign places.", color = Ink, fontSize = 14.sp, lineHeight = 20.sp)
                CHALDEAN.forEach { p -> val l = c.lon.getValue(p); Text("$p  ${net.magnum.core.BradyStars.place(l)}  ·  place ${Horary.houseOf(c, l)}" + (if ((c.perDay[p] ?: 1.0) < 0) "  ·  retrograde" else ""), color = Soft, fontSize = 13.sp) } } }
            item { Section("Before judgment", Gold) { Horary.considerations(c).forEach { NoteLine(it) } } }
            item { Section("The testimonies", Gold) { Horary.testimonies(c, house).forEach { NoteLine(it) } } }
            item { Section("How strong each ruler stands", Gold) { listOf(Horary.ruler(Horary.sign(c.asc)), Horary.ruler(Horary.signOfHouse(c, house))).distinct().forEach { p ->
                val sky = CHALDEAN.associateWith { net.magnum.core.Strength.Body(c.lon.getValue(it), c.perDay[it] ?: 0.0) }
                Text(p + ":  " + net.magnum.core.Strength.Book.values().joinToString("   ") { b -> val s = net.magnum.core.Strength.score(b, p, sky, c.asc, c.day); "${b.label} ${if (s.total > 0) "+" else ""}${s.total}" }, color = Ink, fontSize = 14.sp, lineHeight = 21.sp) }
                Text("The four point tables of Planet strength. A strong ruler is able to do what it promises; a weak one promises more than it can.", color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
            item { Text("These are the rules as Anthony Louis's Horary Astrology gives them, with Lilly, Gadbury and Bonatti where he cites them. Where they disagree, both are shown. Rules he names but does not define (prohibition, frustration, refranation, besiegement) are not applied.", Modifier.padding(16.dp, 8.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) }
        }
        item { Spacer(Modifier.height(40.dp)) }
    }
}
@Composable private fun NoteLine(n: Horary.Note) { Column(Modifier.padding(vertical = 4.dp)) { Text((if (n.caution) "◆ " else "• ") + n.text, color = if (n.caution) Ink else Ink, fontSize = 14.sp, lineHeight = 21.sp); Text(n.source, color = Dim, fontSize = 11.sp) } }
