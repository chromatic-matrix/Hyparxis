package net.magnum.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** The next Seven Spheres cycle (Rufus Opus): one sphere every five days, each on its own weekday, with the Moon's phase for each. */
@Composable
fun SevenSpheresCard(accent: Color, today: LocalDate = LocalDate.now(Settings.current.zone)) {
    val c = remember(today) { runCatching { SevenSpheres.cycle(today, AstroEngine()) }.getOrNull() } ?: return
    val F = remember { DateTimeFormatter.ofPattern("EEE d MMM") }
    Section("Seven Spheres cycle", accent, Modifier.semantics { contentDescription = "Seven Spheres cycle" }) {
        c.forEach { d -> val pc = (PLANET_COLOR[d.planet] ?: accent).legibleOnPanel()
            Row(Modifier.padding(vertical = 2.dp)) {
                Text("${GLYPH[d.planet] ?: ""} ${d.planet}", Modifier.width(110.dp), color = pc, fontSize = 14.sp)
                Text(d.date.format(F) + (if (d.optional) " (optional)" else ""), Modifier.width(140.dp), fontSize = 14.sp)
                Text(when (d.waxing) { true -> "Moon waxing"; false -> "Moon waning"; null -> "" }, fontSize = 12.sp, color = Dim) } }
        Text("Begin with Jupiter on a Thursday, then the next sphere every five days. Waxing suits increase; waning suits decrease, banishing and ascent. Rufus Opus, Seven Spheres (2014), pp. 72-74, 86-87, paraphrased.", fontSize = 12.sp, color = Dim)
    }
}
