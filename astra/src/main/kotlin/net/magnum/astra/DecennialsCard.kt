package net.magnum.astra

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
import net.magnum.ui.*
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/** Decennials from both starting points, labelled (owner's decision, 3 Dec 2026). */
@Composable
fun DecennialsCard(accent: Color, today: LocalDate) {
    val eng = remember { AstroEngine() }
    val lon = remember { val t = eng.time(Natal.BIRTH); Decennials.MINOR.keys.associateWith { eng.longitude(it, t) } }
    val F = remember { DateTimeFormatter.ofPattern("d MMM yyyy") }
    Section("Decennials (planetary decades)", accent) {
        for (start in listOf("Sun", "Moon")) {
            val p = remember(start) { Decennials.periods(Natal.BIRTH.toLocalDate(), lon, start) }
            val now = Decennials.at(p, today)
            if (now != null) KV("Counted from the $start", "${GLYPH[now.first.lord] ?: ""} ${now.first.lord} decade to ${now.first.end.minusDays(1).format(F)} · ${now.second.lord} to ${now.second.end.minusDays(1).format(F)}",
                ) }
        PlanetaryYear.at(Natal.BIRTH.toLocalDate(), today).let { (y, pl) -> KV("Planetary year of life", "year $y, ${GLYPH[pl] ?: ""} $pl (Zalewski: the first year the Sun's, then in the order of the hours)") }
        Text("Each decade is 129 months of 30 days, in the zodiacal order of the planets from the starting one; each divides by the planets' minor years in months. Your two exports differ only in where they start, so both are shown. Both match every date in your exports.",
            fontSize = 12.sp, color = Dim)
    }
}

/** The three points the exports call Lilith, each by its full name (owner's decision). */
@Composable
fun LilithCard(accent: Color, now: ZonedDateTime) {
    val eng = remember { AstroEngine() }
    val t = eng.time(now); val b = eng.time(Natal.BIRTH)
    Section("Lilith: three different points", accent, Modifier.semantics { contentDescription = "Lilith card" }) {
        KV("Mean Black Moon", "now ${Natal.format(Lilith.mean(t))} · at birth ${Natal.format(Lilith.mean(b))}")
        KV("True (osculating) Black Moon", "now ${Natal.format(Lilith.osculating(t))} · at birth ${Natal.format(Lilith.osculating(b))}")
        KV("Asteroid 1181 Lilith", "not computed here: it needs an asteroid ephemeris this app does not carry")
        Text("Mean: the Moon's mean apogee (Meeus); chart sites using the Swiss Ephemeris can differ by up to about 0.2°. True: the apogee of the Moon's orbit at that moment, which can swing about 30° from the mean.", fontSize = 12.sp, color = Dim)
    }
}
