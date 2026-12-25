package net.magnum.suite

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.*
import net.magnum.ui.*
import org.json.JSONObject
import java.time.Duration
import java.time.ZonedDateTime

/** The Names of this hour by Swart's tables, for a moment: which of the seven days (each from its sunset), night or day, and the hour in it. */
internal fun bannerNow(now: ZonedDateTime, e: AstroEngine = AstroEngine()): Pair<BannerHours.Now, Triple<Int, Boolean, Int>> {
    val d = now.toLocalDate(); val sr = e.sunEvent(d, true); val ss = e.sunEvent(d, false); fun num(x: java.time.LocalDate) = x.dayOfWeek.value % 7 + 1
    val (a, b, day) = when { now.isBefore(sr) -> Triple(e.sunEvent(d.minusDays(1), false), sr, num(d)); now.isBefore(ss) -> Triple(sr, ss, num(d)); else -> Triple(ss, e.sunEvent(d.plusDays(1), true), num(d.plusDays(1))) }
    val night = now.isBefore(sr) || !now.isBefore(ss); val h = (Duration.between(a, now).toMillis() * 12 / Duration.between(a, b).toMillis()).toInt().coerceIn(0, 11) + 1
    return BannerHours.at(day, night, h) to Triple(day, night, h) }

@OptIn(ExperimentalLayoutApi::class)
@Composable fun BannerScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val d = remember { JSONObject(ctx.assets.open("banners.json").bufferedReader().use { it.readText() }) }; val signs = d.getJSONArray("signs"); val way = d.getJSONArray("way")
    val sun by produceState(-1) { value = withContext(Dispatchers.Default) { runCatching { val e = AstroEngine(); (e.longitude("Sun", e.time(ZonedDateTime.now())) / 30).toInt() % 12 }.getOrDefault(0) } }
    val hour by produceState<Pair<BannerHours.Now, Triple<Int, Boolean, Int>>?>(null) { while (true) { value = withContext(Dispatchers.Default) { runCatching { bannerNow(ZonedDateTime.now(Settings.current.zone)) }.getOrNull() }; kotlinx.coroutines.delay(30000) } }
    var own by rememberSaveable { mutableIntStateOf(-1) }; val i = (if (own >= 0) own else sun).coerceAtLeast(0); val s = signs.getJSONObject(i)
    @Composable fun he(t: String, size: Int = 30) = Text(t, Modifier.fillMaxWidth().padding(vertical = 4.dp), color = Gold, fontSize = size.sp, lineHeight = (size * 1.4).sp, textAlign = TextAlign.Center)
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("Names of the month and hour", "The twelve turned Names, a seal for each sign, and the Names of this hour", Gold, back) }
        item { Section("${s.getString("sign")}${if (i == sun) ", where the Sun is now" else ""}", Gold) {
            val pic = remember(i) { runCatching { ctx.assets.open("banners/$i.webp").use { android.graphics.BitmapFactory.decodeStream(it) } }.getOrNull() }
            pic?.let { Image(it.asImageBitmap(), "Gold seal of ${s.getString("sign")}", Modifier.fillMaxWidth().aspectRatio(1f)) }
            he(s.getString("yhvh") + "   " + s.getString("ehyeh")); Text(s.getString("pair"), Modifier.fillMaxWidth(), color = Ink, fontSize = 17.sp, textAlign = TextAlign.Center)
            Text("Woven into one: " + s.getString("one"), Modifier.fillMaxWidth().padding(top = 6.dp), color = Ink, fontSize = 16.sp, textAlign = TextAlign.Center)
            Text("In the heart of the seal: " + s.getString("say"), Modifier.fillMaxWidth().padding(top = 6.dp), color = Ink, fontSize = 16.sp, textAlign = TextAlign.Center)
            Text("Round it: " + (0 until 6).joinToString(", ") { s.getJSONArray("sixsay").getString(it) } + ". Planet: ${s.getString("planet")}.", Modifier.padding(top = 8.dp), color = Soft, fontSize = 15.sp, lineHeight = 22.sp)
            Text("First verse, ${s.getString("verse")}: ${s.getString("verse_en")}." + s.getString("verse2").let { if (it.isBlank()) "" else " Second verse: $it." }, Modifier.padding(top = 6.dp), color = Soft, fontSize = 15.sp, lineHeight = 22.sp)
            Text("The fourteen letters of the sign", Modifier.padding(top = 10.dp), color = Dim, fontSize = 13.sp); he(BannerHours.signLetters(i), 22)
            FlowRow { for (k in 0 until 12) FilterChip(i == k, { own = k }, { Text(signs.getJSONObject(k).getString("sign")) }, Modifier.padding(end = 6.dp)) }
            Text("South of the equator the book uses the opposite sign. Swart, Immediate Magic Part 2, pdf 228-249. The gold medal is our choice; the seal and letters are the book's.", Modifier.padding(top = 8.dp), color = Dim, fontSize = 13.sp, lineHeight = 19.sp) } }
        item { Section("The morning working", Gold) { for (k in 0 until way.length()) Text("${k + 1}. ${way.getString(k)}", Modifier.padding(bottom = 7.dp), color = Soft, fontSize = 16.sp, lineHeight = 23.sp) } }
        item { Section("The Names of this hour", Gold) { val x = hour; if (x == null) Text("Working out the hour…", color = Dim) else { val (n, t) = x; val day = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")[t.first - 1]
            Text("${n.planet}, hour ${t.third} of the ${if (t.second) "night" else "day"} of $day", color = Ink, fontSize = 18.sp); Text("Angel of the hour: ${n.angel.first}", Modifier.padding(top = 4.dp), color = Ink, fontSize = 16.sp); he(n.angel.second, 26)
            Text(if (t.second) "The two turnings of Adonai" else "The turned YHVH and Ehyeh", color = Dim, fontSize = 13.sp); he(n.names.first + "   " + n.names.second)
            Text("The Name over this quarter of the day (${n.quarter} of 28 in the week)", color = Dim, fontSize = 13.sp); he(n.quarterName)
            Text("In this system each day begins at the sunset before, so Friday evening already belongs to Saturday. Said at their hours these Names are held to still the harm of the Moon's mansions. The book counts from six o'clock and says true sunrise and sunset are better; the app uses those. Swart, Part 2, pdf 280-294.", Modifier.padding(top = 8.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) } } }
    }
}
