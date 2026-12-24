package net.magnum.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import net.magnum.core.PracticeLog

/** What a step asks for, read from its own words: a repetition count and a duration in minutes. */
object StepCues {
    private val WORDS = mapOf("once" to 1, "twice" to 2, "thrice" to 3, "one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5, "six" to 6, "seven" to 7,
        "eight" to 8, "nine" to 9, "ten" to 10, "eleven" to 11, "twelve" to 12, "thirteen" to 13, "twenty-one" to 21, "forty" to 40, "seventy-two" to 72, "hundred" to 100)
    fun reps(step: String): Int? {
        val s = step.lowercase()
        Regex("""\b(\d{1,3})\s*(?:x\b|times\b)""").find(s)?.let { return it.groupValues[1].toInt() }
        Regex("""\b(once|twice|thrice)\b""").find(s)?.let { return WORDS[it.value] }
        Regex("""\b([a-z-]+)\s+times\b""").find(s)?.let { WORDS[it.groupValues[1]]?.let { n -> return n } }
        return null
    }
    fun minutes(step: String): Int? = Regex("""\b(\d{1,3})\s*(?:min|minutes)\b""").find(step.lowercase())?.groupValues?.get(1)?.toInt()
}

/** Full-screen ritual player (owner choice B3): one step at a time, a repetition counter (tap anywhere), a timer,
 *  the screen kept on; finishing logs the session with the sky. The full page stays available behind it. */
@Composable
fun RitualPlayer(name: String, riteId: String?, steps: List<String>, accent: Color, /** drawn under the step counter: the figure a step has you look at, if it names one */ stepExtra: @Composable (String) -> Unit = {}, onClose: () -> Unit) {
    val ctx = LocalContext.current; val view = LocalView.current
    DisposableEffect(Unit) { view.keepScreenOn = true; onDispose { view.keepScreenOn = false } }
    val started = remember { System.currentTimeMillis() }
    // The step reached and a running timer are kept on the phone per ritual (owner, 20 Dec 2026); opening it again offers to continue.
    val kept = remember { net.magnum.core.Kept.Store(ctx) }; val keyR = riteId ?: name
    val left = remember { kept.ritual(keyR) }
    var offer by rememberSaveable { mutableStateOf(net.magnum.core.Kept.offer(left, steps.size, System.currentTimeMillis())) }
    var i by rememberSaveable { mutableIntStateOf(0) }; var count by rememberSaveable(i) { mutableIntStateOf(0) }
    var timer by rememberSaveable(i) { mutableIntStateOf(0) }; var running by rememberSaveable(i) { mutableStateOf(false) }
    var done by remember { mutableStateOf<String?>(null) }
    val step = steps.getOrElse(i) { "" }; val reps = StepCues.reps(step); val mins = StepCues.minutes(step)
    // Ritual mode (owner, 15 Dec 2026): three switches, all off until he turns them on, and remembered. Nothing here is automatic.
    val sp = remember { ctx.getSharedPreferences("ritual_mode", android.content.Context.MODE_PRIVATE) }
    var hands by remember { mutableStateOf(sp.getBoolean("hands", false)) }; var speak by remember { mutableStateOf(sp.getBoolean("speak", false)) }; var big by remember { mutableStateOf(sp.getBoolean("big", false)) }; var buzzOn by remember { mutableStateOf(sp.getBoolean("buzz", true)) }
    fun advance() { if (done != null) return
        if (i < steps.size - 1) i++ else { val m = ((System.currentTimeMillis() - started) / 60_000).toInt()
            val e = PracticeLog.log(ctx, name, riteId, m); PracticeLogState.reset(); kept.clearRitual(keyR); done = "Logged in your practice journal: hour of ${e.hourRuler}, Moon in ${e.moonSign}, $m min." } }
    fun back() { if (i > 0 && done == null) i-- }
    var resumeTimer by remember { mutableIntStateOf(0) }
    LaunchedEffect(i) { if (resumeTimer > 0) { timer = resumeTimer; resumeTimer = 0 } }
    fun keep() { if (done == null && offer == net.magnum.core.Kept.Offer.NONE && (i > 0 || timer > 0)) kept.saveRitual(net.magnum.core.Kept.RitualPlace(keyR, name, i, steps.size, timer, System.currentTimeMillis())) }
    LaunchedEffect(i, running, timer / 10, offer) { keep() }
    DisposableEffect(Unit) { onDispose { keep() } }
    LaunchedEffect(running, i) { var ticked = false; while (running && timer > 0) { delay(1000); timer--; ticked = true }; if (timer == 0) { running = false; if (ticked && buzzOn) buzz(ctx); if (ticked && hands) advance() } }
    // hands-free: a knock on the table beside the phone (felt by the accelerometer; no microphone)
    DisposableEffect(hands) { val sm = ctx.getSystemService(android.content.Context.SENSOR_SERVICE) as android.hardware.SensorManager; val det = net.magnum.core.KnockDetector()
        val l = object : android.hardware.SensorEventListener { override fun onSensorChanged(e: android.hardware.SensorEvent) { if (det.feed(e.timestamp / 1_000_000L, e.values[0], e.values[1], e.values[2])) advance() }
            override fun onAccuracyChanged(s: android.hardware.Sensor?, a: Int) {} }
        if (hands) sm.getDefaultSensor(android.hardware.Sensor.TYPE_ACCELEROMETER)?.let { sm.registerListener(l, it, android.hardware.SensorManager.SENSOR_DELAY_GAME) }
        onDispose { sm.unregisterListener(l) } }
    // read aloud in the phone's own voice; a name that carries a pronunciation note is shown, not spoken
    val tts = remember { arrayOfNulls<android.speech.tts.TextToSpeech>(1) }; var voice by remember { mutableStateOf(false) }
    DisposableEffect(speak) { if (speak) tts[0] = android.speech.tts.TextToSpeech(ctx.applicationContext) { st -> voice = st == android.speech.tts.TextToSpeech.SUCCESS }
        onDispose { runCatching { tts[0]?.stop(); tts[0]?.shutdown() }; tts[0] = null; voice = false } }
    LaunchedEffect(i, speak, voice) { if (speak && voice) { var t = step; net.magnum.core.StepGuide.guide(step).says.forEach { w -> t = t.replace(w.word, " , ", ignoreCase = true) }
        runCatching { tts[0]?.speak(t, android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "step$i") } } }
    val focus = remember { FocusRequester() }
    LaunchedEffect(hands) { if (hands) runCatching { focus.requestFocus() } }
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Night)
            .onPreviewKeyEvent { ev -> val k = ev.nativeKeyEvent; val vol = k.keyCode == android.view.KeyEvent.KEYCODE_VOLUME_DOWN || k.keyCode == android.view.KeyEvent.KEYCODE_VOLUME_UP
                if (!hands || !vol) false else { if (k.action == android.view.KeyEvent.ACTION_DOWN && k.repeatCount == 0) { if (k.keyCode == android.view.KeyEvent.KEYCODE_VOLUME_DOWN) advance() else back() }; true } }
            .focusRequester(focus).focusable()
            .clickable(MutableInteractionSource(), null) { if (hands && (reps == null || count >= reps)) advance() else if (reps != null || done == null) count++ }.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name, Modifier.weight(1f), color = accent, fontSize = 15.sp, maxLines = 2); TextButton(onClose) { Text("Close") } }
            if (offer != net.magnum.core.Kept.Offer.NONE && left != null) {
                val ago = ((System.currentTimeMillis() - left.leftAt) / 60_000).let { m -> if (m < 60) "$m min ago" else if (m < 1440) "${m / 60} h ago" else "${m / 1440} days ago" }
                Text("You left this rite at step ${left.step + 1} of ${steps.size}, $ago." + if (left.timerLeft > 0) " A timer had %d:%02d left.".format(left.timerLeft / 60, left.timerLeft % 60) else "", Modifier.padding(vertical = 12.dp), fontSize = 16.sp)
                val cont: @Composable () -> Unit = { Button({ if (left.step == i) timer = left.timerLeft else { resumeTimer = left.timerLeft; i = left.step }; offer = net.magnum.core.Kept.Offer.NONE }, Modifier.fillMaxWidth().padding(vertical = 4.dp)) { Text("Continue from step ${left.step + 1}") } }
                val again: @Composable () -> Unit = { OutlinedButton({ kept.clearRitual(keyR); i = 0; offer = net.magnum.core.Kept.Offer.NONE }, Modifier.fillMaxWidth().padding(vertical = 4.dp)) { Text("Start again") } }
                if (offer == net.magnum.core.Kept.Offer.START_AGAIN_FIRST) { again(); cont() } else { cont(); again() }
                return@Column }
            LinearProgressIndicator({ (i + 1f) / steps.size.coerceAtLeast(1) }, Modifier.fillMaxWidth().padding(vertical = 8.dp), color = accent)
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                FilterChip(hands, { hands = !hands; sp.edit().putBoolean("hands", hands).apply() }, { Text("Hands-free") }, Modifier.padding(end = 6.dp))
                FilterChip(speak, { speak = !speak; sp.edit().putBoolean("speak", speak).apply() }, { Text("Read aloud") }, Modifier.padding(end = 6.dp))
                FilterChip(big, { big = !big; sp.edit().putBoolean("big", big).apply() }, { Text("Large type") }, Modifier.padding(end = 6.dp))
                FilterChip(buzzOn, { buzzOn = !buzzOn; sp.edit().putBoolean("buzz", buzzOn).apply() }, { Text("Buzz when a timer ends") }) }
            if (hands) Text("Hands-free: tap anywhere, press volume down, or knock on the table beside the phone for the next step. Volume up goes back. A step's timer moves on by itself when it ends.", color = Dim, fontSize = 12.sp)
            if (speak) Text("Steps are read in the phone's own voice. Names that carry a pronunciation note are shown, not spoken.", color = Dim, fontSize = 12.sp)
            Text("Step ${i + 1} of ${steps.size}", color = Dim, fontSize = 13.sp)
            stepExtra(step)
            Column(Modifier.weight(1f).verticalScroll(net.magnum.ui.rememberKeptScrollState()).padding(vertical = 16.dp), verticalArrangement = Arrangement.Center) {
                if (illuminatedOn()) {   // illuminated reader: the step as a page, its corner medallions the day's planet (the player knows no planet of the rite)
                    val day = LocalCosmos.current.day
                    IlluminatedText(step, Modifier.illuminatedBorder(accent, legibleOnTheme(PLANET_COLOR[day] ?: accent), StoryKey(StoryKind.PLANET, day, "planet of the day")).padding(horizontal = 18.dp, vertical = 20.dp),
                        accent, if (big) 34.sp else 22.sp, if (big) 45.sp else 31.sp, fontFamily = null, color = Ink)
                } else Text(step, fontSize = if (big) 34.sp else 22.sp, lineHeight = if (big) 45.sp else 31.sp, color = Ink)
                val g = remember(step) { net.magnum.core.StepGuide.guide(step) }
                if (g.figure != null || g.poses.isNotEmpty() || g.says.isNotEmpty()) {
                    var open by remember(i) { mutableStateOf(false) }
                    TextButton({ open = !open }, Modifier.padding(top = 8.dp)) { Text(if (open) "Hide how to" else "How to · " + listOfNotNull(g.figure?.let { "diagram" }, g.poses.takeIf { it.isNotEmpty() }?.let { "pose" }, g.says.takeIf { it.isNotEmpty() }?.let { "pronounce" }).joinToString(" · ")) }
                    if (open) {
                        g.figure?.let { f -> if (f.kind == "pentagram") PentagramFigure(f.which.replaceFirstChar { it.uppercase() }, f.invoking, accent) else HexagramFigure(f.which, f.invoking, accent)
                            Text("${if (f.invoking) "Invoking" else "Banishing"} ${f.kind} of ${f.which}: follow the numbers and arrows.", fontSize = 13.sp, color = Dim) }
                        g.poses.forEach { p -> Text(p.name, Modifier.padding(top = 8.dp), color = accent, fontSize = 15.sp)
                            mapOf("Enterer" to "enterer", "Silence" to "silence", "Osiris Slain" to "cross", "Isis Mourning" to "l", "Apophis" to "v", "Osiris Risen" to "x").entries.firstOrNull { p.name.contains(it.key) }?.let { PoseCard(it.value, accent) }
                            Text(p.how, fontSize = 15.sp, lineHeight = 21.sp) }
                        val sc = visionsFor("", step).firstOrNull { step.lowercase().let { t -> (it == QABALISTIC_CROSS && (t.contains("qabalistic cross") || t.contains("ateh"))) || (it == MIDDLE_PILLAR && t.contains("middle pillar")) } }
                        sc?.let { Text("See it", Modifier.padding(top = 8.dp), color = accent, fontSize = 15.sp); VisionPlayer(it, accent) }
                        g.says.forEach { w -> Text("${w.word}: ${w.spoken}", Modifier.padding(top = 6.dp), color = accent, fontSize = 15.sp); Text(w.meaning, fontSize = 13.sp, color = Dim) }
                        Text("Postures and pronunciations as the Golden Dawn teaches them (tradition); your own book's wording comes first.", Modifier.padding(top = 8.dp), fontSize = 12.sp, color = Dim)
                    } }
            }
            if (reps != null || count > 0) Text(if (reps != null) "$count / $reps" else "$count", Modifier.fillMaxWidth(), textAlign = TextAlign.Center, fontSize = 40.sp,
                color = if (reps != null && count >= reps) accent else Ink)
            if (reps != null || count > 0) Text(if (hands && reps != null) "Tap to count; after the last, tap again to go on" else "Tap anywhere to count", Modifier.fillMaxWidth(), textAlign = TextAlign.Center, fontSize = 12.sp, color = Dim)
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                if (timer > 0 || running) Text("%d:%02d".format(timer / 60, timer % 60), fontSize = 26.sp, color = accent, modifier = Modifier.padding(end = 12.dp))
                (listOfNotNull(mins) + listOf(1, 3, 5).filter { it != mins }).take(3).forEach { m -> OutlinedButton({ timer = m * 60; running = true }, Modifier.padding(horizontal = 3.dp)) { Text("$m min") } }
                if (running) TextButton({ running = false }) { Text("Pause") } else if (timer > 0) TextButton({ running = true }) { Text("Resume") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                OutlinedButton({ back() }, enabled = i > 0, modifier = Modifier.height(56.dp).weight(1f)) { Text("Back") }
                Spacer(Modifier.width(12.dp))
                Button({ advance() },
                    Modifier.height(56.dp).weight(1f)) { Text(if (i < steps.size - 1) "Next" else "Finish") }
            }
            done?.let { Text(it, Modifier.padding(top = 10.dp), color = accent, fontSize = 13.sp) }
            if (done != null) AftercareOffer(riteId, name, accent, compact = true, onOpen = onClose)
        }
    }
}
