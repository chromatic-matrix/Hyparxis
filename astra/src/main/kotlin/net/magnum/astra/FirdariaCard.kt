package net.magnum.astra

import net.magnum.ui.FilterChip
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.Firdaria
import net.magnum.core.Natal
import net.magnum.ui.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** What the owner last chose on the Firdaria card (null = follow the chart's own sect). */
object FirdariaState { val sect = mutableStateOf<Firdaria.Sect?>(null); val all = mutableStateOf(false) }

/** Firdaria: the period and sub-period in force, the next change, and the whole 75-year table on request. */
@Composable
fun FirdariaCard(accent: Color, dayChart: Boolean, today: LocalDate) {
    var chosen by FirdariaState.sect; var all by FirdariaState.all
    val sect = chosen ?: if (dayChart) Firdaria.Sect.DAY else Firdaria.Sect.NIGHT_NODES_AFTER_MARS
    val birth = Natal.BIRTH.toLocalDate()
    val now = remember(sect, today) { Firdaria.at(birth, sect, today) }
    val F = remember { DateTimeFormatter.ofPattern("d MMM yyyy") }
    Section("Firdaria (medieval planetary periods)", accent) {
        if (now == null) { Text("Not computable for this date.", color = Dim); return@Section }
        val p = now.period
        KV("Period", "${GLYPH[p.lord] ?: ""} ${p.lord}, ${p.years} years: ${p.start.format(F)} to ${p.end.minusDays(1).format(F)}")
        now.sub?.let { KV("Sub-period", "${GLYPH[it.lord] ?: ""} ${it.lord}: ${it.start.format(F)} to ${it.end.minusDays(1).format(F)}") }
            ?: Text("The Nodes' periods are not divided.", fontSize = 12.sp, color = Dim)
        now.nextSub?.let { KV("Next change", "${it.lord} sub-period from ${it.start.format(F)}") }
        now.nextPeriod?.let { KV("Next period", "${it.lord}, ${it.years} years, from ${it.start.format(F)}") }
        Row(Modifier.horizontalScroll(rememberScrollState())) { Firdaria.Sect.entries.forEach { s ->
            FilterChip(sect == s, { chosen = s }, { Text(s.label) }, Modifier.padding(2.dp)) } }
        Text((if (chosen == null) "Following the chart: ${if (dayChart) "a day birth begins from the Sun" else "a night birth begins from the Moon"}. " else "") +
            "Where the Nodes fall in a night chart is an old disagreement (after Mars, or at the end), so both are offered.", fontSize = 12.sp, color = Dim)
        TextButton({ all = !all }, Modifier.semantics { contentDescription = if (all) "Hide the whole Firdaria table" else "Show the whole Firdaria table" }) { Text(if (all) "▾ The whole table" else "▸ The whole table (75 years)") }
        if (all) remember(sect) { Firdaria.periods(birth, sect) }.forEach { per ->
            Text("${GLYPH[per.lord] ?: ""} ${per.lord}  ${per.start.format(F)} to ${per.end.minusDays(1).format(F)}  (${per.years} y)", Modifier.padding(top = 6.dp), color = if (per == p) accent else Gold, fontSize = 13.sp)
            per.subs.forEach { s -> Text("    ${s.lord}  from ${s.start.format(F)}", fontSize = 12.sp, color = if (s == now.sub) accent else Ink) }
        }
        Text("Lengths: Sun 10, Venus 8, Mercury 13, Moon 9, Saturn 11, Jupiter 12, Mars 7, North Node 3, South Node 2. Each planet's period has seven equal sub-periods, beginning with its own lord. " +
            "Checked against your own export: the period dates are identical; sub-period dates agree to within a day.", fontSize = 12.sp, color = Dim, modifier = Modifier.padding(top = 6.dp))
    }
}
