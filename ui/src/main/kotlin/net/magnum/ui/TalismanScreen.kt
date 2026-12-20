package net.magnum.ui

import androidx.compose.foundation.horizontalScroll

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.*
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/** Warnock's talisman election, checked now and searched for the next 30 days (core/Talisman.kt). */
@Composable
fun TalismanScreen(accent: Color, onBack: () -> Unit) {
    val eng = remember { AstroEngine() }
    var planet by remember { mutableStateOf(eng.dayRuler(java.time.LocalDate.now(eng.place.zone))) }
    val now = remember { ZonedDateTime.now(eng.place.zone) }
    val res = remember(planet) { runCatching { Talisman.check(eng, planet, now) }.getOrNull() }
    val wins by produceState<List<Pair<ZonedDateTime, ZonedDateTime>>?>(null, planet) {
        value = null; value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { runCatching { Talisman.windows(eng, planet, now, days = 30) }.getOrDefault(emptyList()) } }
    val fmt = DateTimeFormatter.ofPattern("EEE d MMM, h:mm a"); val hm = DateTimeFormatter.ofPattern("h:mm a")
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Talisman election", "Christopher Warnock's basic recipe · ${eng.place.name}", accent, onBack) }
        item { Row(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 8.dp)) { net.magnum.core.CHALDEAN.forEach { p ->
            FilterChip(planet == p, { planet = p }, { Text(p.take(3)) }, Modifier.padding(2.dp)) } } }
        item { Section("Now · ${now.format(fmt)}", accent) {
            res?.let { r -> Text(if (r.valid) "All conditions hold: a talisman of $planet can be made now." else "Not now: at least one condition fails.", color = if (r.valid) accent else Warn, fontSize = 15.sp)
                r.checks.forEach { c -> Row(Modifier.padding(vertical = 3.dp)) { Text(if (c.ok) "✓" else if (c.blocking) "✗" else "·", Modifier.width(22.dp), color = if (c.ok) accent else Warn)
                    Column { Text(c.label, fontSize = 14.sp, color = Ink); Text(c.detail, fontSize = 12.sp, color = Dim) } } } } } }
        item { Section("Next windows (30 days)", accent) {
            when (val w = wins) { null -> Text("Searching the sky in 10-minute steps…", color = Dim)
                else -> if (w.isEmpty()) Text("No window in the next 30 days at ${eng.place.name}: the planet must be on an angle in its own hour with no affliction to it or the Moon.", color = Dim)
                    else w.forEach { (a, b) -> KV(a.format(fmt), "until ${b.format(hm)} (make it inside the window; consecration may run past the end)") } } } }
        item { Text("Rules paraphrased from Warnock, Secrets of Planetary Magic (2012), pdf 32-35. Dignity by sign or exaltation is preferred, not required here; triplicity uses Lilly's rulers from the book's appendix. " +
            "South Node is the mean node; Algol at 26° Taurus as he gives it. Ascendant and Midheaven are computed (checked against your chart on file within 0.3°). " +
            "Agrippa allows term, face and succedent houses; the Key of Solomon requires both day and hour (see the book's disagreements).", Modifier.padding(14.dp), fontSize = 12.sp, color = Dim) }
    }
}
