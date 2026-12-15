package net.magnum.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.Arabic
import net.magnum.core.Lang
import net.magnum.core.Latin

/** A planet's name in the four languages of the books, each with the number its letters make. The numbers are counted here from the spellings shown. */
data class PlanetNames(val planet: String, val hebrew: String, val hebrewSaid: String, val greek: String, val greekSaid: String, val latin: String, val arabic: String, val arabicSaid: String)

val PLANET_NAMES = listOf(
    PlanetNames("Sun", "שמש", "Shemesh", "ΗΛΙΟΣ", "Hēlios", "Sol", "الشمس", "al-Shams"),
    PlanetNames("Moon", "לבנה", "Levanah", "ΣΕΛΗΝΗ", "Selēnē", "Luna", "القمر", "al-Qamar"),
    PlanetNames("Mars", "מאדים", "Madim", "ΑΡΗΣ", "Arēs", "Mars", "المريخ", "al-Mirrīkh"),
    PlanetNames("Mercury", "כוכב", "Kokab", "ΕΡΜΗΣ", "Hermēs", "Mercurius", "عطارد", "ʿUṭārid"),
    PlanetNames("Jupiter", "צדק", "Tzedek", "ΖΕΥΣ", "Zeus", "Iuppiter", "المشتري", "al-Mushtarī"),
    PlanetNames("Venus", "נוגה", "Nogah", "ΑΦΡΟΔΙΤΗ", "Aphroditē", "Venus", "الزهرة", "al-Zuhara"),
    PlanetNames("Saturn", "שבתאי", "Shabbathai", "ΚΡΟΝΟΣ", "Kronos", "Saturnus", "زحل", "Zuḥal"))

/** Each row: language, name as written, how it is said, the number and the method that gives it. */
fun planetInTongues(planet: String): List<List<String>> = PLANET_NAMES.firstOrNull { it.planet == planet }?.let { p -> listOf(
    listOf("Hebrew", p.hebrew, p.hebrewSaid, Lang.gematria(p.hebrew).toString(), "gematria"),
    listOf("Greek", p.greek, p.greekSaid, Lang.isopsephy(p.greek).toString(), "isopsephy"),
    listOf("Latin", p.latin, p.latin, Latin.agrippaSum(p.latin).toString(), "Agrippa II.20"),
    listOf("Arabic", p.arabic, p.arabicSaid, Arabic.abjad(p.arabic).toString(), "abjad, eastern")) } ?: emptyList()

@Composable
fun PlanetInTongues(planet: String, accent: Color = Gold) {
    val rows = planetInTongues(planet); if (rows.isEmpty()) return
    rows.forEach { r ->
        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.width(64.dp)) { Text(r[0], fontSize = 12.sp, color = Dim) }
            Text(r[1], Modifier.width(110.dp), fontSize = 20.sp, color = Ink)
            Column(Modifier.weight(1f)) { Text(r[2], fontSize = 13.sp, color = Ink); Text(r[4], fontSize = 12.sp, color = Dim) }
            Text(r[3], fontSize = 16.sp, color = accent)
        }
    }
    Text("The usual names of the planet in each language; the numbers are counted from the spellings shown, each by its own tradition's method. Four numbers for one planet are four traditions, not one sum.", fontSize = 12.sp, color = Dim, lineHeight = 14.sp)
}
