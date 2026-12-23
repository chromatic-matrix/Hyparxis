package net.magnum.suite

import net.magnum.ui.FilterChip
import android.content.Context
import android.view.WindowManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import net.magnum.core.LedgerEntry
import net.magnum.core.UserDb
import net.magnum.ui.*

/**
 * Taking on a god-form and leaving it again. Two procedures, kept apart: Frater S.L.L., "The God-forms of High Magic" (after the Ciceros, pp. 4-5;
 * record GDQ-0416) and the short web paper "Assumption and Divestment of God Forms" (p. 1; record GDQ-0020). Both insist on leaving the form and
 * banishing, so once the form is entered the only way on is out: the entry time is kept until "I have left the form", even if the app is closed.
 */
object GodForm {
    data class Stage(val id: String, val title: String, val lines: List<String>)
    data class Way(val key: String, val name: String, val source: String, val stages: List<Stage>)
    val LONG = Way("long", "The longer way", "Frater S.L.L., The God-forms of High Magic, after the Ciceros, pp. 4-5", listOf(
        Stage("look", "Study the image", listOf("Look at the picture until you can see it with your eyes closed: crown, face, dress, colours, what the hands hold.", "Hide it, build it in your mind, then uncover it and see what you missed.")),
        Stage("open", "Clear and strengthen", listOf("Do the banishings and invocations that gather your thoughts on this purpose. For Thoth the paper gives a general banishing, then an invocation of Mercury.", "Do the Middle Pillar to strengthen the central line of the aura.")),
        Stage("name", "Kindle the Name", listOf("In your heart see the letters or the symbol of the god flare up in fiery white light.", "Breathe in life from everything round you. Vibrate the Name with force. White brilliance comes down from the crown into the heart, and the white letters glow red.", "Let the vibration set the heart spinning like a ball of force. Repeat for a number that belongs to the god. If the heart still lacks power, do the same number again.")),
        Stage("project", "Send the form out", listOf("After the last vibration step forward in the Sign of the Enterer: both arms straight ahead to the place where the form will stand, often the East.", "Send a red ray from the heart. It builds the god there, perfect in every detail, until eyes and skin burn with power.", "Give the Sign of Silence to cut the ray and close the aura. The paper calls this very important.")),
        Stage("enter", "Ask, and enter", listOf("Walk round behind the form and wait. Silently ask leave to enter. Go in only if all feels well or the answer is yes.", "Feel your subtle body take the shape of the god. Three or four soft out-breaths help. Your mind gives the form life as you breathe.")),
        Stage("within", "Within the form", listOf("Speak as the god, in words you prepared from the myths and attributes.", "Meditate, standing or seated within the form. Other work may be done while you wear it.")),
        Stage("leave", "Leave the form", listOf("Breathe in deeply and out sharply, and blow the form off. See it dissolve and go back.", "See your own subtle body take its shape again, the twin of your body, and your aura whole, with no ray running out.", "You may give the Sign of Silence once more.")),
        Stage("banish", "Banish", listOf("Finish with a banishing, such as the Lesser Banishing Ritual of the Pentagram. The paper says to do this after every magical work."))))
    val SHORT = Way("short", "The shorter way", "Assumption and Divestment of God Forms, web paper, author not named, p. 1", listOf(
        Stage("look", "Study the image", listOf("Study the picture closely: appearance, dress, every detail, and what belongs to the god.", "Note the colour of the force you are calling, and its flashing opposite.")),
        Stage("name", "Build the form", listOf("Close your eyes and build the god before you, colossal and towering.", "Clothe the form in the colour of the force, lit with the opposite colour. Finish every detail.")),
        Stage("enter", "Step in", listOf("Give the Sign of the Enterer, take one step forward, and enter.", "Vibrate the god's Name several times while the form surrounds your whole aura.")),
        Stage("within", "Become one with it", listOf("Join yourself to the god without hurry. The call you make now comes from the god, not from your own will.")),
        Stage("leave", "Leave the form", listOf("Close your eyes and feel the form round you again, with all its details and colours.", "Take one step backward, out of it, and separate yourself completely.", "Give the Sign of Silence and stay in it. See the god towering before you, then slowly dissolving until nothing is left.")),
        Stage("banish", "Banish", listOf("Banish the forces you invoked."))))
    val WAYS = listOf(LONG, SHORT)
    /** The forms of the Neophyte hall with the Coptic name to vibrate (Frater YShY, Adept Magic in the Golden Dawn Tradition, pp. 80-82; checked against the
     *  page). [neter]: the painted Neter who is the same god. The Evil Triad (p. 81) is not offered for taking on. */
    data class HallForm(val god: String, val station: String, val coptic: String, val neter: String = "")
    const val HALL_SOURCE = "Frater YShY, Adept Magic in the Golden Dawn Tradition, pp. 80-82. He vibrates the Coptic name only, three times; some temples once for each Coptic letter."
    val HALL = listOf(HallForm("Isis-Hathor, the Great Mother", "Above the eastern throne", "Ahathoor"), HallForm("Osiris", "East, Hierophant", "Aeshoorist", "Asar"), HallForm("Arouris", "East, Immediate Past Hierophant", "Aroo-ouerist"),
        HallForm("Maat", "Between the pillars, Hegemon", "Thmaa-ett", "Maat"), HallForm("Horus", "West, Hierus", "Hoor", "Heru"), HallForm("Isis", "East, Praemonstrator", "Eeisest", "Auset"),
        HallForm("Nephthys", "East, Imperator", "Neuphthusest", "Nebt-Het"), HallForm("Thoth", "East, Cancellarius", "Tho-oth", "Djehuti"), HallForm("Thoum Ash-Nieth", "South, Dadouchos", "Thaum-Aesch-Nia-eet"),
        HallForm("Aramouth", "North, Stolistes", "Aura-Mo-Ooth"), HallForm("Anubis of the East", "Inner door, Kerux", "Ano-Oobist Empe-Eeb-Te", "Anpu"), HallForm("Anubis of the West", "Outside the temple, Sentinel", "Ano-Oobi Em-Pemen-Te", "Anpu"),
        HallForm("Harpocrates", "Between the Hegemon and the Evil Triad", "Hoor-Po-Krattist"))
    /** The picture for a chosen name: a painted god of that name, or the Neter behind a Coptic name of the hall. */
    fun picture(gods: List<PaintedPicture>, name: String, ix: PaintedIndex? = null): PaintedPicture? = gods.firstOrNull { it.name == name } ?: HALL_FILE[name]?.let { FlowArt.find(ix, "vis__hall-$it") } ?: HALL.firstOrNull { it.coptic == name && it.neter.isNotEmpty() }?.let { h -> gods.firstOrNull { it.name == h.neter } }
    /** The vision commission's picture of each hall form, exactly in Regardie's colours, by Coptic name. */
    val HALL_FILE = mapOf("Ahathoor" to "hathor", "Thmaa-ett" to "hegemon", "Hoor" to "hierus", "Eeisest" to "praemonstrator", "Neuphthusest" to "imperator", "Tho-oth" to "cancellarius", "Thaum-Aesch-Nia-eet" to "dadouchos", "Aura-Mo-Ooth" to "stolistes", "Ano-Oobist Empe-Eeb-Te" to "kerux", "Ano-Oobi Em-Pemen-Te" to "sentinel", "Hoor-Po-Krattist" to "harparkrat")

    /** Pictures the app holds for the form, by index key and name; the first group Egyptian, the second Greek. */
    fun gods(ix: PaintedIndex?): List<PaintedPicture> = ix?.pictures?.values?.filter { it.set in setOf("neteru", "orphic") && it.name.isNotBlank() && it.name !in setOf("Fates", "Muses") && !it.key.startsWith("up__") }?.sortedWith(compareBy({ it.set }, { it.name })) ?: emptyList()

    private fun sp(ctx: Context) = ctx.getSharedPreferences("godform", Context.MODE_PRIVATE)
    /** The form he is still wearing: name, way and since when (ms), or null. */
    data class Worn(val name: String, val way: String, val since: Long)
    fun worn(ctx: Context): Worn? = sp(ctx).let { p -> p.getString("worn", null)?.let { Worn(it, p.getString("way", "long")!!, p.getLong("since", 0)) } }
    fun enter(ctx: Context, name: String, way: String, now: Long = System.currentTimeMillis()) = sp(ctx).edit().putString("worn", name).putString("way", way).putLong("since", now).apply()
    fun left(ctx: Context) = sp(ctx).edit().remove("worn").remove("since").apply()
    fun speech(ctx: Context, name: String) = sp(ctx).getString("speech_$name", "").orEmpty()
    fun setSpeech(ctx: Context, name: String, t: String) = sp(ctx).edit().putString("speech_$name", t).apply()
    /** Where the way may go from stage [i]: once entered, never back before "enter", and never past "leave" without leaving. */
    fun mayGoBack(w: Way, i: Int, entered: Boolean) = i > 0 && !(entered && w.stages[i].id in setOf("within", "leave")) && w.stages[i].id != "banish"
}

private const val GF_CARE = "The short paper: do not begin until you are at ease with calling and banishing forces, and leave every form before you banish, or over time it can feed inflation. The longer one: not for beginners, and dangerous for anyone in the habit of idolising images or not yet settled in themselves."

@Composable
fun GodFormScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val gods = GodForm.gods(paintedIndex())
    val worn0 = remember { GodForm.worn(ctx) }
    var way by rememberSaveable { mutableStateOf(worn0?.way ?: "long") }; var name by rememberSaveable { mutableStateOf(worn0?.name.orEmpty()) }
    val w = GodForm.WAYS.first { it.key == way }
    var at by rememberSaveable { mutableIntStateOf(if (worn0 != null) w.stages.indexOfFirst { it.id == "leave" } else -1) }
    var entered by rememberSaveable { mutableStateOf(worn0 != null) }; var returned by rememberSaveable { mutableStateOf(worn0 != null) }
    val view = androidx.compose.ui.platform.LocalView.current
    DisposableEffect(at >= 0) { val win = (view.context as? android.app.Activity)?.window; if (at >= 0) win?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); onDispose { win?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) } }
    if (at < 0) { GfChoose(gods, way, { way = it }, name, { name = it }, back) { at = 0 }; return }
    val pic = GodForm.picture(gods, name, paintedIndex()); val st = w.stages[at]
    androidx.activity.compose.BackHandler { if (GodForm.mayGoBack(w, at, entered)) at-- else if (entered) at = w.stages.indexOfFirst { it.id == "leave" } else at = -1 }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TopBar(st.title, "$name · step ${at + 1} of ${w.stages.size}", Gold) { if (entered) at = w.stages.indexOfFirst { it.id == "leave" } else back() }
        LazyColumn(Modifier.weight(1f), state = androidx.compose.foundation.lazy.rememberLazyListState()) {
            if (returned && st.id == "leave") item { Section("You did not leave this form last time") { Text("You entered the form of $name and the app was closed before you left it. Leave it now, then banish.", color = Ink, fontSize = 16.sp) } }
            if (st.id != "banish") item { key(at) { GfPicture(pic, st.id) } }
            item { Column(Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) { st.lines.forEach { Text(it, Modifier.padding(vertical = 6.dp), color = Ink, fontSize = 18.sp, lineHeight = 25.sp) } } }
            if (st.id == "name" || (way == "short" && st.id == "enter")) item { GfCount(name) }
            if (st.id == "within") item { GfWithin(name) }
            if (st.id == "banish") item { GfNote(name) { at = -1; name = "" } }
            item { Text(w.source, Modifier.padding(18.dp), color = Dim, fontSize = 13.sp) }
        }
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (GodForm.mayGoBack(w, at, entered)) OutlinedButton({ at-- }) { Text("Back") }
            if (st.id != "banish") Button({
                when (st.id) { "enter" -> { GodForm.enter(ctx, name, way); entered = true }; "leave" -> { GodForm.left(ctx); entered = false; returned = false } }
                at++ }, Modifier.weight(1f)) { Text(when (st.id) { "enter" -> "I am within the form"; "within" -> "Begin to leave"; "leave" -> "I have left the form"; else -> "Next" }, fontSize = 16.sp) }
            if (st.id == "enter") OutlinedButton({ at = w.stages.indexOfFirst { it.id == "banish" } }) { Text("Not today") }
        }
    }
}

@Composable
private fun GfChoose(gods: List<PaintedPicture>, way: String, setWay: (String) -> Unit, name: String, setName: (String) -> Unit, back: () -> Unit, begin: () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TopBar("God-forms", "To take on the form of a god, and to leave it again", Gold, back)
        LazyColumn(state = rememberKeptListState()) {
            item { Section("Before you begin") { Text(GF_CARE, color = Ink, fontSize = 16.sp, lineHeight = 22.sp) } }
            item { Section("The way") { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { GodForm.WAYS.forEach { FilterChip(way == it.key, { setWay(it.key) }, { Text(it.name) }) } }
                Text(GodForm.WAYS.first { it.key == way }.source, color = Dim, fontSize = 13.sp) } }
            if (gods.isNotEmpty()) for ((set, title) in listOf("neteru" to "Neteru", "orphic" to "Gods of the Orphic hymns")) {
                item { Text(title, Modifier.padding(start = 18.dp, top = 12.dp), color = Gold, fontSize = 17.sp, fontFamily = TitleFont) }
                item { LazyRow(contentPadding = PaddingValues(horizontal = 12.dp)) { items(gods.filter { it.set == set }, key = { it.key }) { g ->
                    val img by rememberArtImage(g.path, 320, 320); val on = g.name == name
                    Column(Modifier.padding(6.dp).width(124.dp).clickable { setName(g.name) }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(118.dp).clip(RoundedCornerShape(12.dp)).border(if (on) 3.dp else 1.dp, if (on) Gold else Dim, RoundedCornerShape(12.dp))) { img?.let { Image(it, g.caption, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } }
                        Text(g.name, color = if (on) Gold else Ink, fontSize = 15.sp) } } } }
            }
            item { Folio("Forms of the Golden Dawn hall, with their Coptic names", Gold, key = "gf_hall", summary = "Thirteen forms and their stations") {
                GodForm.HALL.forEach { h -> Row(Modifier.fillMaxWidth().clickable { setName(h.coptic) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(h.god, color = if (name == h.coptic) Gold else Ink, fontSize = 16.sp); Text(h.station, color = Soft, fontSize = 13.sp) }; Text(h.coptic, Modifier.weight(1f), color = Gold, fontSize = 16.sp, textAlign = TextAlign.End) } }
                Text(GodForm.HALL_SOURCE, color = Dim, fontSize = 13.sp) } }
            item { OutlinedTextField(name, setName, Modifier.fillMaxWidth().padding(16.dp), label = { Text("The god's name, as you will vibrate it") }, singleLine = true) }
            item { Button(begin, Modifier.fillMaxWidth().padding(16.dp), enabled = name.isNotBlank()) { Text("Begin", fontSize = 17.sp) } }
        }
    }
}

/** The god's picture; while studying it can be hidden to try the memory, and while building it starts hidden. */
@Composable
private fun GfPicture(p: PaintedPicture?, stage: String) {
    if (p == null) return
    var shown by remember { mutableStateOf(stage != "project" && stage != "within") }
    val img by rememberArtImage(p.path, 1080, 1080)
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).aspectRatio(1f).clip(RoundedCornerShape(14.dp)).background(Color.Black).clickable { shown = !shown }, contentAlignment = Alignment.Center) {
            if (shown) img?.let { Image(it, p.caption, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) } else Text("Build it in your mind.\nTouch to see the picture.", color = Dim, fontSize = 16.sp, textAlign = TextAlign.Center) }
        Row { TextButton({ shown = !shown }) { Text(if (shown) "Hide the picture" else "Show the picture") }; TextButton({ SacredView.show(p) }) { Text("Large, and about it") } }
    }
}

@Composable
private fun GfCount(name: String) {
    val haptic = LocalHapticFeedback.current; var n by rememberSaveable { mutableIntStateOf(0) }; var goal by rememberSaveable { mutableIntStateOf(if (GodForm.HALL.any { it.coptic == name }) 3 else 8) }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(190.dp).clip(CircleShape).background(Color(0xFF3A0F12)).border(3.dp, Gold, CircleShape).clickable { n++; haptic.performHapticFeedback(if (n % goal == 0) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove) }, contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) { Text(name, color = Color.White, fontSize = 24.sp, fontFamily = TitleFont, textAlign = TextAlign.Center); Text("$n of $goal", color = Gold, fontSize = 22.sp) } }
        Text("Touch once for each vibration. The number is yours to choose.", Modifier.padding(8.dp), color = Soft, fontSize = 14.sp)
        Row(verticalAlignment = Alignment.CenterVertically) { OutlinedButton({ if (goal > 1) goal-- }) { Text("Fewer") }; Spacer(Modifier.width(10.dp)); OutlinedButton({ goal++ }) { Text("More") }; TextButton({ n = 0 }) { Text("Start again") } }
    }
}

@Composable
private fun GfWithin(name: String) {
    val ctx = LocalContext.current; var t by rememberSaveable { mutableStateOf(GodForm.speech(ctx, name)) }; val since = remember { GodForm.worn(ctx)?.since ?: System.currentTimeMillis() }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }; LaunchedEffect(Unit) { while (true) { delay(1000); now = System.currentTimeMillis() } }
    val s = ((now - since) / 1000).coerceAtLeast(0)
    Column(Modifier.padding(horizontal = 18.dp)) {
        Text("%d:%02d within the form".format(s / 60, s % 60), color = Gold, fontSize = 20.sp)
        OutlinedTextField(t, { t = it; GodForm.setSpeech(ctx, name, it) }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("Your words as $name (kept for next time)") }, minLines = 3)
    }
}

@Composable
private fun GfNote(name: String, done: () -> Unit) {
    val ctx = LocalContext.current; var t by rememberSaveable { mutableStateOf("") }
    Column(Modifier.padding(horizontal = 18.dp)) {
        OutlinedTextField(t, { t = it }, Modifier.fillMaxWidth(), label = { Text("What happened") }, minLines = 4)
        Button({ UserDb(ctx).add(LedgerEntry(0, java.time.LocalDateTime.now().toString().take(16), "God-form", name, "", "", t, "")); done() }, Modifier.fillMaxWidth().padding(vertical = 10.dp)) { Text("Banished. Keep in my journal") }
        TextButton(done) { Text("Finish without a note") }
    }
}
