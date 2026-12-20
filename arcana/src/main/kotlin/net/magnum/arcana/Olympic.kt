package net.magnum.arcana

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.*
import net.magnum.ui.*

private val OlDim: androidx.compose.ui.graphics.Color get() = Dim
private val OlPaper = Color(0xFFFDFAF2)

/** The seven Olympic spirits of the Arbatel: the 1575 printed character, Turner's 1655 English, sources and printing differences. */
@Composable
fun OlympicScreen(core: CoreDb, onBack: () -> Unit) {
    val rows = remember { core.olympic() }
    val today = remember { listOf("Sun", "Moon", "Mars", "Mercury", "Jupiter", "Venus", "Saturn")[java.time.LocalDate.now().dayOfWeek.value % 7] }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Olympic spirits", "Arbatel 1575 · Turner 1655", onBack = onBack) }
        item { Text("Each governor appears in the first hour of his planet's day (Aphorism 17). Today is a $today day.", Modifier.padding(horizontal = 14.dp, vertical = 4.dp), fontSize = 12.sp, color = OlDim) }
        item { val now = java.time.ZonedDateTime.now(Settings.current.zone); val age = remember { OlympicTime.age(now.year) }
            Section("When to call") {
                age?.let { a -> Text("Ruler of the age: ${a.governor} (${a.from}–${a.to})" + if (a.stated) " · as stated" else "", fontSize = 13.sp)
                    if (!a.stated) Text("The Arbatel's list ends with Hagith, 1410–1900. ${a.governor} is the next name in the book's order of governors: a continuation, not the text's own statement.", fontSize = 12.sp, color = OlDim) }
                val f = java.time.format.DateTimeFormatter.ofPattern("EEE d MMM, h:mm a")
                OlympicTime.PLANET.keys.forEach { sp -> val w = remember(sp) { runCatching { OlympicTime.nextWindow(sp, now, Settings.current) }.getOrNull() }
                    if (w != null) Text("$sp (${OlympicTime.PLANET[sp]}): ${w.start.format(f)} – ${w.end.format(java.time.format.DateTimeFormatter.ofPattern("h:mm a"))}", fontSize = 12.sp) }
                Text("The first planetary hour of the governor's day, from sunrise where you are (${Settings.current.name}). Keep a spirit no longer than an hour (Aphorism 21).", fontSize = 12.sp, color = OlDim) } }
        items(rows) { r ->
            Section("${r[0]} · ${r[1]}" + if (r[1] == today) "  · today" else "") {
                Column {
                    Box(Modifier.fillMaxWidth().background(OlPaper, RoundedCornerShape(10.dp)).padding(10.dp)) { CardImage(r[3], false, 150.dp, 1) }
                    Text("Provinces: ${r[2]}", Modifier.padding(top = 6.dp), fontSize = 12.sp, color = OlDim)
                    SelectionContainer { Text(r[4], Modifier.padding(vertical = 6.dp), fontSize = 14.sp) }
                    if (r[7].isNotBlank()) Text("Printings differ: ${r[7]}", fontSize = 12.sp, color = OlDim)
                    Text("Character: ${r[5]}. Text: ${r[6]}.", Modifier.padding(top = 4.dp), fontSize = 12.sp, color = OlDim)
                }
            }
        }
        item { Text("Characters are cropped from the 1575 Latin printing as reproduced in the owner's Peterson edition; each sits directly under the caption naming its spirit, and Peterson's English page repeats it. Rowe's 1999 redraws were compared but not copied.", Modifier.padding(12.dp), fontSize = 12.sp, color = OlDim) }
    }
}
