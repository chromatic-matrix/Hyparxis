package net.magnum.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
fun RitualPlayer(name: String, riteId: String?, steps: List<String>, accent: Color, onClose: () -> Unit) {
    val ctx = LocalContext.current; val view = LocalView.current
    DisposableEffect(Unit) { view.keepScreenOn = true; onDispose { view.keepScreenOn = false } }
    val started = remember { System.currentTimeMillis() }
    var i by remember { mutableIntStateOf(0) }; var count by remember(i) { mutableIntStateOf(0) }
    var timer by remember(i) { mutableIntStateOf(0) }; var running by remember(i) { mutableStateOf(false) }
    var done by remember { mutableStateOf<String?>(null) }
    val step = steps.getOrElse(i) { "" }; val reps = StepCues.reps(step); val mins = StepCues.minutes(step)
    LaunchedEffect(running, i) { while (running && timer > 0) { delay(1000); timer-- }; if (timer == 0) running = false }
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Night).clickable(MutableInteractionSource(), null) { if (reps != null || done == null) count++ }.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name, Modifier.weight(1f), color = accent, fontSize = 15.sp, maxLines = 2); TextButton(onClose) { Text("Close") } }
            LinearProgressIndicator({ (i + 1f) / steps.size.coerceAtLeast(1) }, Modifier.fillMaxWidth().padding(vertical = 8.dp), color = accent)
            Text("Step ${i + 1} of ${steps.size}", color = Dim, fontSize = 13.sp)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 16.dp), verticalArrangement = Arrangement.Center) {
                Text(step, fontSize = 22.sp, lineHeight = 31.sp, color = Ink)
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
            if (reps != null || count > 0) Text("Tap anywhere to count", Modifier.fillMaxWidth(), textAlign = TextAlign.Center, fontSize = 12.sp, color = Dim)
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                if (timer > 0 || running) Text("%d:%02d".format(timer / 60, timer % 60), fontSize = 26.sp, color = accent, modifier = Modifier.padding(end = 12.dp))
                (listOfNotNull(mins) + listOf(1, 3, 5).filter { it != mins }).take(3).forEach { m -> OutlinedButton({ timer = m * 60; running = true }, Modifier.padding(horizontal = 3.dp)) { Text("$m min") } }
                if (running) TextButton({ running = false }) { Text("Pause") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                OutlinedButton({ if (i > 0) i-- }, enabled = i > 0, modifier = Modifier.height(56.dp).weight(1f)) { Text("Back") }
                Spacer(Modifier.width(12.dp))
                Button({ if (i < steps.size - 1) i++ else { val m = ((System.currentTimeMillis() - started) / 60_000).toInt()
                    val e = PracticeLog.log(ctx, name, riteId, m); PracticeLogState.reset(); done = "Logged in your practice journal: hour of ${e.hourRuler}, Moon in ${e.moonSign}, $m min." } },
                    Modifier.height(56.dp).weight(1f)) { Text(if (i < steps.size - 1) "Next" else "Finish") }
            }
            done?.let { Text(it, Modifier.padding(top = 10.dp), color = accent, fontSize = 13.sp) }
            if (done != null) AftercareOffer(riteId, name, accent, compact = true, onOpen = onClose)
        }
    }
}
