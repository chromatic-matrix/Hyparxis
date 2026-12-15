package net.magnum.ui

import android.content.Context
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject

/** One day of Dee's Heptarchia: its King and Prince, their offices and forms, and the 42 ministers' letters (six rows of seven). */
data class HeptarchDay(val day: String, val planet: String, val king: String, val prince: String, val page: String,
                       val kingOffice: String, val kingOfficePage: String, val princeOffice: String, val princeOfficePage: String,
                       val kingForm: String, val kingFormPage: String, val princeForm: String, val princeFormPage: String,
                       val ministers: List<String>, val shown: String, val ministersPage: String, val invitation: String)
data class Heptarchia(val days: List<HeptarchDay>, val spanMinisters: String, val carmara: String, val notes: List<String>)

/** Reads assets/heptarchia.json; null if missing or damaged. */
fun loadHeptarchia(ctx: Context): Heptarchia? = runCatching {
    val o = JSONObject(ctx.assets.open("heptarchia.json").bufferedReader().use { it.readText() })
    val a = o.getJSONArray("days")
    Heptarchia((0 until a.length()).map { a.getJSONObject(it) }.map { d ->
        HeptarchDay(d.getString("day"), d.getString("planet"), d.getString("king"), d.getString("prince"), d.optString("page"),
            d.optString("king_office"), d.optString("king_office_page"), d.optString("prince_office"), d.optString("prince_office_page"),
            d.optString("king_form"), d.optString("king_form_page"), d.optString("prince_form"), d.optString("prince_form_page"),
            d.getJSONArray("ministers").let { m -> (0 until m.length()).map { m.getString(it) } }, d.optString("shown"), d.optString("ministers_page"), d.optString("invitation")) },
        o.optString("span_ministers"), o.optString("carmara_note"), o.getJSONArray("disagreements").let { n -> (0 until n.length()).map { n.getString(it) } })
}.getOrNull()

/** The day the owner last picked on a Heptarchia card (null = the planetary day now). */
object HeptarchiaState { val pick = mutableStateOf<String?>(null); val open = mutableStateOf(false) }

/**
 * Dee's Heptarchia for the planetary day: the King and Prince who govern it, what Dee records of their office and appearance,
 * and the table of their 42 ministers. [planet] is the planetary day's ruler as the app already computes it (from sunrise).
 */
@Composable
fun HeptarchiaCard(planet: String, accent: Color = Gold) {
    val ctx = LocalContext.current
    val h = remember { loadHeptarchia(ctx) } ?: return
    var pick by HeptarchiaState.pick; var open by HeptarchiaState.open
    val d = h.days.firstOrNull { it.planet == (pick ?: planet) } ?: return
    val pc = (PLANET_COLOR[d.planet] ?: accent).legibleOnPanel()
    Section("Heptarchia · ${d.day}", pc, Modifier.animateContentSize()) {
        Text("King ${d.king}", color = pc, fontSize = 16.sp)
        Text("Prince ${d.prince}", color = pc, fontSize = 15.sp)
        if (d.kingOffice.isNotBlank()) Text("The King: ${d.kingOffice}  (p. ${d.kingOfficePage})", fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
        Text(if (d.princeOffice.isNotBlank()) "The Prince: ${d.princeOffice}  (p. ${d.princeOfficePage})" else "Dee records no office for this Prince.", fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
        TextButton({ open = !open }, Modifier.semantics { contentDescription = if (open) "Hide the forms and the 42 ministers" else "Show the forms and the 42 ministers" }) {
            Text(if (open) "▾ Forms and the 42 ministers" else "▸ Forms and the 42 ministers") }
        if (open) {
            if (d.kingForm.isNotBlank()) KV("The King appeared", "${d.kingForm} (p. ${d.kingFormPage})")
            if (d.princeForm.isNotBlank()) KV("The Prince appeared", "${d.princeForm} (p. ${d.princeFormPage})")
            Text("THE 42 MINISTERS", Modifier.padding(top = 8.dp), color = Gold, fontSize = 12.sp, letterSpacing = 1.5.sp)
            Column(Modifier.padding(top = 4.dp).background(Raised, RoundedCornerShape(8.dp)).padding(8.dp)
                .semantics { contentDescription = "Table of the 42 ministers of ${d.day}: " + d.ministers.joinToString(", ") }) {
                d.ministers.forEach { row -> Row { row.forEach { ch -> Text(ch.toString(), Modifier.width(26.dp), color = Ink, fontSize = 16.sp, fontFamily = FontFamily.Monospace) } } }
            }
            Text("${d.shown} (p. ${d.ministersPage}). Dee: the King and Prince govern the whole day, ${h.spanMinisters}; he does not say where the day's six parts begin.", fontSize = 12.sp, color = Dim)
            if (d.day == "Monday" || d.day == "Friday") Text("Carmara: ${h.carmara}", fontSize = 12.sp, color = Dim, modifier = Modifier.padding(top = 4.dp))
            if (d.invitation.isNotBlank()) Text("Dee's invitation for the day is in Rituals: \"${d.invitation}\".", fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
        }
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            h.days.forEach { x -> FilterChip(x.planet == d.planet, { pick = if (x.planet == planet) null else x.planet }, { Text(x.day.take(3)) }, Modifier.padding(2.dp)) } }
        Text("John Dee, Compendium Heptarchiae Mysticae (1582-88; public domain), English version.", fontSize = 12.sp, color = Dim)
    }
}
