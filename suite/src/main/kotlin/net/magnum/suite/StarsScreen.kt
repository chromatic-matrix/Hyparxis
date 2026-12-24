package net.magnum.suite

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.BradyStars
import net.magnum.core.Natal
import net.magnum.ui.*

/** Brady's stars: her meaning, the older writers beside her under their own names, the book's printed figures as printed, and a place from a modern star list. */
@Composable
fun StarsScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val d = remember { runCatching { BradyStars.load(ctx) }.getOrNull() }; var open by rememberSaveable { mutableStateOf<String?>(null) }; var q by rememberSaveable { mutableStateOf("") }
    val today = remember { java.time.LocalDate.now() }
    androidx.activity.compose.BackHandler(enabled = open != null) { open = null }
    val near by produceState<List<Triple<BradyStars.Star, String, Double>>>(emptyList()) { value = withContext(Dispatchers.Default) { runCatching { if (d == null) emptyList() else { if (!Natal.isSet) Natal.load(ctx)
        if (!Natal.isSet) emptyList() else { val eng = net.magnum.core.AstroEngine(net.magnum.core.Place(Natal.placeName, Natal.lat, Natal.lon, Natal.BIRTH.zone))
            BradyStars.near(d, Natal.positions(eng).filterKeys { it in net.magnum.core.CHALDEAN } + ("Ascendant" to Natal.ASC), Natal.BIRTH.toLocalDate()) } } }.getOrDefault(emptyList()) } }
    var forToday by rememberSaveable { mutableStateOf(false) }
    val parans by produceState<List<net.magnum.core.Parans.Paran>?>(null, forToday) { value = null; value = withContext(Dispatchers.Default) { runCatching { if (d == null) null else if (forToday) { val pl = net.magnum.core.Settings.current
            net.magnum.core.Parans.find(java.time.ZonedDateTime.now(pl.zone).toLocalDate().atStartOfDay(pl.zone), pl.lat, pl.lon, d.stars) }
        else { if (!Natal.isSet) Natal.load(ctx); if (!Natal.isSet) null else net.magnum.core.Parans.find(Natal.BIRTH.toLocalDate().atStartOfDay(Natal.BIRTH.zone), Natal.lat, Natal.lon, d.stars) } }.getOrNull() } }
    val atBirth by produceState<List<Triple<String, net.magnum.core.Parans.Angle, Double>>>(emptyList()) { value = withContext(Dispatchers.Default) { runCatching { if (d == null) emptyList() else { if (!Natal.isSet) Natal.load(ctx)
        if (!Natal.isSet) emptyList() else { val start = Natal.BIRTH.toLocalDate().atStartOfDay(Natal.BIRTH.zone); net.magnum.core.Parans.onAngles(start, Natal.lat, Natal.lon, d.stars, java.time.Duration.between(start, Natal.BIRTH).toSeconds() / 60.0) } } }.getOrDefault(emptyList()) } }
    val star = open?.let { n -> d?.stars?.firstOrNull { it.name == n } }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        if (d == null) { item { TopBar("Stars", "Brady's Book of Fixed Stars", Gold, back) }; item { Text("The star file could not be opened.", Modifier.padding(16.dp), color = Soft) }; return@LazyColumn }
        if (star != null) {
            item { TopBar(star.name, listOf(star.designation, star.constellation).filter { it.isNotBlank() }.distinct().joinToString(", "), Gold) { open = null } }
            item { Section("Brady", Gold) { Text(star.meaning, color = Ink, fontSize = 16.sp, lineHeight = 23.sp); Text("${d.book}, pdf ${star.pages}. Restated in the app's words.", Modifier.padding(top = 4.dp), color = Dim, fontSize = 12.sp) } }
            if (star.earlier.isNotEmpty()) item { Section("The older writers, each in his own name", Gold) { star.earlier.forEach { Text("• $it", Modifier.padding(bottom = 3.dp), color = Ink, fontSize = 14.sp, lineHeight = 20.sp) }
                Text("As Brady reports them. These are old judgments, some of them harsh; they are what those writers said of the star, not a verdict on a person.", Modifier.padding(top = 4.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
            item { Section("Where it is", Gold) {
                val l = BradyStars.longitudeOn(star, today)
                if (l != null) { Text("Today: ${BradyStars.place(l)}", color = Ink, fontSize = 16.sp); Text("In 2000: ${BradyStars.place(star.lon2000!!)}, latitude ${"%.2f".format(star.lat2000)}°. From ${d.catalogue}" + (if (star.catalogueName != star.name) ", where it is listed as ${star.catalogueName}" else "") + "; moved to today by precession only.", color = Soft, fontSize = 13.sp, lineHeight = 19.sp) }
                else Text("This star or cluster is not in the modern list the app carries, so no place is computed for it.", color = Soft, fontSize = 14.sp)
                val pd = star.pedDiff; if (pd != null && pd > 1.0) Text("The book's projected degree differs from the computed longitude by ${"%.1f".format(pd)}°. The app shows both and uses the computed one.", Modifier.padding(top = 4.dp), color = Gold, fontSize = 13.sp, lineHeight = 19.sp) } }
            item { Section("As the book prints it", Gold) { star.printed.forEach { (k, v) -> KV(k, v) }; Text("Data page pdf ${star.dataPage}. Shown as printed and not used for any reckoning." + (if (star.note.isNotBlank()) " Note from the reading: ${star.note}." else ""), Modifier.padding(top = 4.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
        } else {
            item { TopBar("Stars", "${d.stars.size} stars from Brady, with the older writers beside her", Gold, back) }
            item { Text("Each star has Brady's meaning, what Ptolemy, Robson, Ebertin and Rigor said of it as she reports them, the figures the book prints, and a place computed from a modern star list. Brady's own method is parans: a star and a planet standing on the horizon or meridian at the same moment somewhere in the day. They are reckoned below; contacts by zodiac degree, the older custom, follow them.", Modifier.padding(16.dp, 8.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }
            item { Row(Modifier.padding(horizontal = 12.dp)) { FilterChip(!forToday, { forToday = false }, { Text("Parans of your birth day") }, Modifier.padding(end = 6.dp)); FilterChip(forToday, { forToday = true }, { Text("Parans of today, here") }) } }
            if (!forToday && atBirth.isNotEmpty()) item { Section("On an angle at the moment of your birth", Gold) { atBirth.forEach { (n, a, gap) -> Text("$n ${a.of}  ·  ${"%.1f".format(gap)} min from exact", Modifier.fillMaxWidth().clickable(onClickLabel = "Open this star") { open = n }.padding(vertical = 5.dp), color = Ink, fontSize = 15.sp) }
                Text("Brady: a star on an angle at the birth moment is active through the whole life (pdf 59-60, 66). This one depends on your birth time to the minute.", color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
            val ps = parans
            if (ps == null) item { Text(if (!forToday && !Natal.isSet) "No birth profile is set yet: enter it in Settings, Your birth data." else "Turning the sky through the day…", Modifier.padding(16.dp, 6.dp), color = Soft, fontSize = 14.sp) }
            else { net.magnum.core.Parans.Angle.values().forEach { a -> val of = ps.filter { it.starAngle == a && it.exact }
                    if (of.isNotEmpty()) item { Section("Stars ${a.of}", Gold) { Text("Brady: ${net.magnum.core.Parans.season(a)} (pdf 65-71).", color = Dim, fontSize = 12.sp)
                        of.forEach { p -> Text("${p.star} ${a.past} as ${p.planet} ${p.planetAngle.past}  ·  ${"%.1f".format(p.apart)} min apart", Modifier.fillMaxWidth().clickable(onClickLabel = "Open this star") { open = p.star }.padding(vertical = 5.dp), color = Ink, fontSize = 15.sp) } } } }
                val nearOnes = ps.filter { !it.exact }
                if (nearOnes.isNotEmpty()) item { Section("Near ones, two to four minutes apart", Gold) { nearOnes.forEach { p -> Text("${p.star} ${p.starAngle.past} as ${p.planet} ${p.planetAngle.past}  ·  ${"%.1f".format(p.apart)} min", Modifier.fillMaxWidth().clickable(onClickLabel = "Open this star") { open = p.star }.padding(vertical = 3.dp), color = Soft, fontSize = 14.sp) }
                    Text("Outside her orb of 30' as the app measures it, but several of her own printed contacts fall here.", color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
                item { Text("How this is reckoned: the whole calendar day at the place, midnight to midnight; Sun to Saturn; the true horizon at the body's centre, with no refraction; stars from a modern catalogue with their proper motion; her orb of 30' taken as two minutes of the sky's turning (the book does not say how it is measured). Two checks. Against her own printed lists for three charts: 26 of 29 contacts are found within four minutes and 24 within two; of the other three, one cannot be a paran as printed (the two bodies are hours apart) and two are in the chart whose birth data the book gives inconsistently. With a refracted horizon only 7 of the 29 fall within her orb, which is why the true horizon is used. Against a second reckoning made with a different astronomy library and method: the two agree to within a third of a minute at five places from the Arctic to the equator and the south. Her clusters (Facies, Acumen, Aculeus, Capulus) are not placed, so contacts with them are missing.", Modifier.padding(16.dp, 6.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
            if (near.isNotEmpty()) item { Section("Stars within one degree of your chart's points", Gold) { near.forEach { (s, p, sep) -> Text("${s.name} with your $p (${"%.1f".format(sep)}°)", Modifier.fillMaxWidth().clickable(onClickLabel = "Open this star") { open = s.name }.padding(vertical = 5.dp), color = Ink, fontSize = 15.sp) }
                Text("By longitude at your birth. A contact by degree is the older custom, not Brady's.", color = Dim, fontSize = 12.sp) } }
            item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(16.dp, 4.dp), label = { Text("Find a star") }, singleLine = true) }
            items(d.stars.filter { q.isBlank() || it.name.contains(q.trim(), true) || it.constellation.contains(q.trim(), true) }, key = { it.name }) { s ->
                Column(Modifier.fillMaxWidth().clickable(onClickLabel = "Open this star") { open = s.name }.padding(16.dp, 7.dp)) { Text(s.name, color = Ink, fontSize = 16.sp)
                    Text(listOfNotNull(s.constellation.ifBlank { null }, BradyStars.longitudeOn(s, today)?.let { BradyStars.place(it) }).joinToString("  ·  "), color = Soft, fontSize = 13.sp); Text(s.meaning, color = Dim, fontSize = 13.sp, maxLines = 2) } }
        }
        item { Spacer(Modifier.height(40.dp)) }
    }
}
