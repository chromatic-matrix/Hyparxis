package net.magnum.suite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.AstroEngine
import net.magnum.core.Natal
import net.magnum.core.Nakshatra
import net.magnum.core.VedicDay
import net.magnum.ui.*
import org.json.JSONObject
import java.time.ZonedDateTime
import kotlin.math.cos
import kotlin.math.sin

/** The Aztec Calendar Stone read ring by ring, the world ages in their rival tellings, and the five directions: all from Alexander's 1920 volume, each with its page. The wheel is the app's own plain diagram of the key, not a copy of the stone. */
@Composable
fun SunStoneScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val o = remember { runCatching { JSONObject(ctx.assets.open("sunstone.json").bufferedReader().use { it.readText() }) }.getOrNull() }; var pick by rememberSaveable { mutableIntStateOf(0) }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("The Sun Stone", "The twenty day signs, the Suns before this one, the five directions", Gold, back) }
        if (o == null) { item { Text("The Sun Stone could not be opened.", Modifier.padding(16.dp), color = Soft) }; return@LazyColumn }
        val signs = o.getJSONArray("signs"); val ages = o.getJSONArray("ages"); val dirs = o.getJSONArray("directions")
        item { Text("From ${o.getString("book")}. The ring of twenty day signs is read from the lettered key on pdf ${o.getString("signs_page")}, counterclockwise from Cipactli. That book prints an English name for only some of the signs and no patron gods or meanings for any, so none are added here. Its scholarship is of 1920. The wheel below is a plain diagram of the key drawn by the app.", Modifier.padding(16.dp, 8.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }
        item { Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) { Canvas(Modifier.size(330.dp)) { val c = Offset(size.width / 2, size.height / 2); val r = size.minDimension / 2 - 4
            drawCircle(Gold, r, c, style = Stroke(3f)); drawCircle(Gold, r * .72f, c, style = Stroke(2f)); drawCircle(Gold, r * .36f, c, style = Stroke(2f))
            val p = android.graphics.Paint().apply { isAntiAlias = true; textAlign = android.graphics.Paint.Align.CENTER; textSize = r * .1f }
            for (i in 0 until 20) { val a0 = Math.toRadians(-90.0 - i * 18.0 + 9); drawLine(Gold.copy(alpha = .6f), Offset(c.x + (r * .72f * cos(a0)).toFloat(), c.y + (r * .72f * sin(a0)).toFloat()), Offset(c.x + (r * cos(a0)).toFloat(), c.y + (r * sin(a0)).toFloat()), 1.5f)
                val a = Math.toRadians(-90.0 - i * 18.0); p.color = if (pick == i + 1) android.graphics.Color.rgb(226, 184, 87) else android.graphics.Color.rgb(232, 224, 208); p.isFakeBoldText = pick == i + 1
                drawContext.canvas.nativeCanvas.drawText("${i + 1}", c.x + (r * .86f * cos(a)).toFloat(), c.y + (r * .86f * sin(a)).toFloat() + p.textSize * .35f, p) }
            p.color = android.graphics.Color.rgb(226, 184, 87); p.textSize = r * .11f; drawContext.canvas.nativeCanvas.drawText("4 Olin", c.x, c.y + p.textSize * .35f, p)
            p.textSize = r * .075f; p.color = android.graphics.Color.rgb(200, 190, 170)
            listOf("4 Ocelotl" to -135.0, "4 Eecatl" to -45.0, "4 Quiauitl" to 135.0, "4 Atl" to 45.0).forEach { (t, deg) -> val a = Math.toRadians(deg); drawContext.canvas.nativeCanvas.drawText(t, c.x + (r * .54f * cos(a)).toFloat(), c.y + (r * .54f * sin(a)).toFloat(), p) } } } }
        item { Text("The centre is the present Sun, Four Olin (Motion). The four names round it are the earlier Suns, as lettered in the key; which corner each one holds on the stone is not stated in the record, so their places in this diagram are not the stone's. The date at the top of the stone reads 13 Acatl.", Modifier.padding(16.dp, 4.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) }
        item { Section("The twenty day signs", Gold) { for (i in 0 until signs.length()) { val s = signs.getJSONObject(i); val n = s.getInt("n")
            Row(Modifier.fillMaxWidth().clickable(onClickLabel = "Mark this sign on the wheel") { pick = if (pick == n) 0 else n }.padding(vertical = 4.dp)) { Text("$n", Modifier.width(34.dp), color = Gold, fontSize = 15.sp)
                Column { Text(s.getString("name"), color = if (pick == n) Gold else Ink, fontSize = 16.sp); Text(s.getString("english").ifBlank { "No English name is printed for it in this book" }, color = if (s.getString("english").isBlank()) Dim else Soft, fontSize = 13.sp) } } } } }
        item { Section("The Suns before this one: ${ages.length()} tellings that do not agree", Gold) { Text("Each early source orders the ages differently and ends them differently. They are set side by side, each under its own name; none is laid over another.", color = Soft, fontSize = 13.sp, lineHeight = 19.sp)
            for (i in 0 until ages.length()) { val a = ages.getJSONObject(i); Text(a.getString("source"), Modifier.padding(top = 10.dp), color = Gold, fontSize = 15.sp); Text(a.getString("tale"), color = Ink, fontSize = 15.sp, lineHeight = 22.sp); Text("Alexander, pdf ${a.getString("page")}", color = Dim, fontSize = 12.sp) } } }
        item { Section("The five directions", Gold) { for (i in 0 until dirs.length()) { val d = dirs.getJSONObject(i); Column(Modifier.padding(vertical = 5.dp)) { Text("${d.getString("quarter")}: ${d.getString("colour")}", color = Ink, fontSize = 16.sp); Text(d.getString("symbol"), color = Soft, fontSize = 14.sp, lineHeight = 19.sp); Text("Gods: ${d.getString("gods")}", color = Soft, fontSize = 14.sp) } }
            Text("From the first sheet of Codex Fejérváry-Mayer as Seler reads it; Alexander, pdf ${o.getString("directions_page")}. ${o.getString("directions_note").replaceFirstChar { it.uppercase() }}.", Modifier.padding(top = 6.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
        item { Section("Picture it", Gold) { val clip = androidx.compose.ui.platform.LocalClipboardManager.current; var copied by remember { mutableStateOf(false) }
            OutlinedButton({ clip.setText(androidx.compose.ui.text.AnnotatedString(net.magnum.core.PicturePrompt.of("The five directions of the world, after the first sheet of Codex Fejervary-Mayer", "a cross-shaped map of the world with a red eastern arm, a blue western arm, a yellow northern arm and a green southern arm, a tree with a bird on it in each quarter, and the fire god at the centre with four streams of blood flowing to him", "Carved and painted stone relief under museum light.", ""))); copied = true }) { Text(if (copied) "Prompt copied" else "Copy a picture prompt for the five directions") }
            Text("Made from the book's description of the sheet; a picture made from it is the app's own, not the codex.", Modifier.padding(top = 4.dp), color = Dim, fontSize = 12.sp) } }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

/** Raman's tests of today against the birth star: tarabala, panchaka, Rahu Kala. A reading is one possible expression the book names, never a forecast. */
@Composable
fun VedicDayScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val nk = remember { runCatching { Nakshatra.load(ctx) }.getOrNull() }; val tb = remember { runCatching { VedicDay.load(ctx) }.getOrNull() }
    data class Day(val tithi: Int, val dark: Boolean, val star: Int, val rising: Int, val weekday: Int, val dayName: String, val birthStar: Int?, val ay: Double, val sunrise: ZonedDateTime)
    val day by produceState<Day?>(null) { value = withContext(Dispatchers.Default) { runCatching { val d = nk!!; if (!Natal.isSet) Natal.load(ctx); val eng = AstroEngine(); val now = ZonedDateTime.now(); val sr = eng.sunEvent(now.toLocalDate(), true); val t = eng.time(sr); val ay = d.raman(now.year)
        val sun = eng.longitude("Sun", t); val moon = eng.longitude("Moon", t); val (ti, dark) = VedicDay.tithi(sun, moon); val dow = now.dayOfWeek
        val birth = if (Natal.isSet) { val be = AstroEngine(net.magnum.core.Place(Natal.placeName, Natal.lat, Natal.lon, Natal.BIRTH.zone)); VedicDay.star(be.longitude("Moon", be.time(Natal.BIRTH)) - d.raman(Natal.BIRTH.year)) } else null
        Day(ti, dark, VedicDay.star(moon - ay), (d.sidereal(net.magnum.core.Angles.ascMc(eng, sr).first, ay) / 30).toInt() + 1, dow.value % 7 + 1, dow.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH), birth, ay, sr) }.getOrNull() } }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("The day by Raman's tests", "Tarabala, panchaka and Rahu Kala for today", Gold, back) }
        item { Text("Three quick tests of a day from B. V. Raman, Hindu Predictive Astrology (pdf 126-127), reckoned at today's sunrise where you are, in the sidereal zodiac by Raman's own ayanamsa since the rules are his. The words beside each result are the book's. They name one way a day of that kind may show itself; they are not a forecast and nothing here is certain. Below them are his lists of days for particular undertakings.", Modifier.padding(16.dp, 8.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }
        val d = day
        if (d == null || nk == null || tb == null) item { Text("Working it out…", Modifier.padding(16.dp), color = Soft) }
        else { item { Section("Today at sunrise", Gold) { Text("${d.dayName}. Lunar day ${d.tithi} of the ${if (d.dark) "dark" else "bright"} half. The Moon's star: ${d.star}. ${nk.list[d.star - 1].name}. Rising sign at sunrise: ${net.magnum.core.Dignities.SIGNS[d.rising - 1]} (sidereal).", color = Ink, fontSize = 15.sp, lineHeight = 22.sp)
                Text("Sunrise ${d.sunrise.toLocalTime().toString().take(5)}; Raman's ayanamsa ${d.ay.toInt()}° ${Math.round((d.ay - d.ay.toInt()) * 60)}'.", color = Dim, fontSize = 12.sp) } }
            item { Section("Tarabala: today's star against your birth star", Gold) { val b = d.birthStar
                if (b == null) Text("No birth profile is set yet: enter it in Settings, Your birth data.", color = Soft, fontSize = 14.sp)
                else { val count = ((d.star - b) % 27 + 27) % 27 + 1; val r = VedicDay.taraRemainder(b, d.star); val t = tb.tara[r]
                    Text("${t?.first ?: ""}: ${t?.second ?: ""}", color = Ink, fontSize = 18.sp, lineHeight = 25.sp)
                    Text("Your birth star is ${b}. ${nk.list[b - 1].name} (by Raman's ayanamsa). Counting from it to today's star, both included, gives $count; divided by nine the remainder is $r.", Modifier.padding(top = 4.dp), color = Soft, fontSize = 13.sp, lineHeight = 19.sp)
                    Text("A possible expression the book names, not a guarantee. Raman, pdf 126.", color = Dim, fontSize = 12.sp) } } }
            item { Section("Panchaka", Gold) { val r = VedicDay.panchakaRemainder(d.tithi, d.weekday, d.star, d.rising); val p = tb.panchaka[r]
                Text(if (p == null || p.first.isBlank()) "Good: no panchaka" else "${p.first}: ${p.second}", color = Ink, fontSize = 18.sp, lineHeight = 25.sp)
                Text("Lunar day ${d.tithi} + weekday ${d.weekday} (Sunday is 1) + star ${d.star} + rising sign ${d.rising} = ${d.tithi + d.weekday + d.star + d.rising}; the remainder by nine is $r. The book's own example is reckoned at sunrise, and so is this. A possible expression, not a guarantee. Raman, pdf 126.", Modifier.padding(top = 4.dp), color = Soft, fontSize = 13.sp, lineHeight = 19.sp) } }
            item { Section("Rahu Kala", Gold) { val r = tb.rahu[d.dayName]
                Text(if (r == null) "Not in the table" else "${r.first} to ${r.second}", color = Ink, fontSize = 18.sp)
                Text("The hour and a half the book says to avoid for beginnings on a ${d.dayName}. Its table is printed for a sunrise at 6 a.m. and it gives no rule for other sunrises, so the times are shown as printed, not shifted to your sunrise. Raman, pdf 127.", Modifier.padding(top = 4.dp), color = Soft, fontSize = 13.sp, lineHeight = 19.sp) } } }
        if (nk != null) { item { DaysForActs(nk) } }
        item { Spacer(Modifier.height(24.dp)) }
    }
}


/** Raman's days for undertakings (pdf 124-127): choose one and see which of the coming days pass every test the day itself can be put to. */
@Composable
private fun DaysForActs(nk: Nakshatra.Data) {
    val ctx = LocalContext.current; val acts = remember { runCatching { VedicDay.loadActs(ctx) }.getOrDefault(emptyList()) }; var pick by rememberSaveable { mutableStateOf("") }; var dir by rememberSaveable { mutableStateOf("East") }
    val days by produceState<List<VedicDay.Found>?>(null) { value = withContext(Dispatchers.Default) { runCatching { VedicDay.ahead(AstroEngine(), java.time.LocalDate.now(), 60, nk) }.getOrDefault(emptyList()) } }
    Section("Days for an undertaking", Gold) {
        Text("Choose what you mean to do. The next sixty days are tested at sunrise by weekday, star and lunar day, as his lists give them.", color = Soft, fontSize = 14.sp, lineHeight = 20.sp)
        @OptIn(ExperimentalLayoutApi::class) FlowRow(Modifier.sideways().padding(top = 6.dp)) { acts.forEach { a -> FilterChip(pick == a.name, { pick = if (pick == a.name) "" else a.name }, { Text(a.name + (if (a.adult) " (adult)" else "")) }, Modifier.padding(end = 6.dp)) } }
        val a = acts.firstOrNull { it.name == pick } ?: return@Section
        if ("" !in a.days && a.days.isNotEmpty()) Row(Modifier.sideways().padding(top = 4.dp)) { a.days.keys.forEach { d -> FilterChip(dir == d, { dir = d }, { Text(d) }, Modifier.padding(end = 6.dp)) } }
        if (a.name == "Taking medicines") Text("Take what a doctor has prescribed when it is due. Do not wait for a day from this list.", Modifier.padding(top = 8.dp), color = Gold, fontSize = 14.sp, lineHeight = 20.sp)
        if (a.stars.isEmpty() && a.days.isEmpty()) Text("He gives only rising signs and places of the planets for this, which the day alone cannot test.", Modifier.padding(top = 8.dp), color = Ink, fontSize = 15.sp, lineHeight = 21.sp)
        else { val all = days; if (all == null) Text("Reckoning sixty sunrises…", Modifier.padding(top = 8.dp), color = Soft) else { val good = all.filter { a.against(it.weekday, it.star, it.tithi, it.dark, dir).isEmpty() }
            Text(if (good.isEmpty()) "None of the next sixty days passes every test." else "${good.size} of the next sixty days pass:", Modifier.padding(top = 8.dp), color = Gold, fontSize = 15.sp)
            good.take(12).forEach { g -> Text(g.date.format(java.time.format.DateTimeFormatter.ofPattern("EEEE d MMMM", java.util.Locale.ENGLISH)), Modifier.padding(top = 4.dp), color = Ink, fontSize = 16.sp); Text("Star ${nk.list[g.star - 1].name}, lunar day ${g.tithi} of the ${if (g.dark) "dark" else "bright"} half", color = Soft, fontSize = 13.sp) } } }
        Text("His other conditions, to weigh yourself: ${a.printed}.", Modifier.padding(top = 8.dp), color = Soft, fontSize = 13.sp, lineHeight = 19.sp)
        Text("Raman, pdf ${a.page}. The star and lunar day can change later in the day. A day that passes is one his tradition favours; it promises nothing.", color = Dim, fontSize = 12.sp, lineHeight = 17.sp) }
}
