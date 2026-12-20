package net.magnum.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.AstroEngine
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

data class LuckData(val days: List<Triple<String, String, String>>, val incense: List<Triple<String, String, String>>, val charms: List<Triple<String, String, String>>, val seals: List<JSONObject>)
fun loadLuck(ctx: android.content.Context): LuckData? = runCatching {
    val o = JSONObject(ctx.assets.open("luck_compilation.json").bufferedReader().use { it.readText() })
    fun list(k: String, a: String, b: String) = o.getJSONArray(k).let { x -> (0 until x.length()).map { x.getJSONObject(it) }.map { Triple(it.optString(a), it.optString(b), it.optString("page")) } }
    LuckData(list("days", "sign", "day"), list("incense", "day", "times"), list("charms", "item", "use"), o.getJSONArray("seals").let { x -> (0 until x.length()).map { x.getJSONObject(it) } })
}.getOrNull()

/** The weekday a sign's table entry names, or null. */
fun luckyWeekday(d: LuckData, sign: String): DayOfWeek? = d.days.firstOrNull { it.first.equals(sign, true) }?.second?.let { n -> DayOfWeek.values().firstOrNull { it.name.equals(n, true) } }
fun nextOn(day: DayOfWeek, from: LocalDate): LocalDate = (0..6).map { from.plusDays(it.toLong()) }.first { it.dayOfWeek == day }

object LuckState { val sign = mutableStateOf("Aries"); val open = mutableStateOf<String?>(null); fun reset() { sign.value = "Aries"; open.value = null } }
private val SIGNS = net.magnum.core.SIGNS

/** Luck and games of chance: the Compilation's sign-to-day table and incense hours, the true hours of the Sun today, charms, and the verified Moses seals. */
@Composable
fun LuckScreen(accent: Color, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val d = remember { loadLuck(ctx) }
    var sign by LuckState.sign; var open by LuckState.open
    val today = remember { LocalDate.now() }
    val sunHours = remember { runCatching { AstroEngine().planetaryHours(today).filter { it.ruler == "Sun" } }.getOrDefault(emptyList()) }
    val hm = DateTimeFormatter.ofPattern("HH:mm"); val dd = DateTimeFormatter.ofPattern("EEE d MMM")
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Luck and games of chance", "Folk tables, hours of the Sun, charms and seals", accent, onBack) }
        if (d == null) { item { Section("Not available", accent) { Text("The luck tables are missing from this build.") } }; return@LazyColumn }
        item { Section("Your sign's lucky day", accent) {
            Row(Modifier.horizontalScroll(rememberScrollState())) { SIGNS.forEach { s -> FilterChip(sign == s, { sign = s }, { Text(s) }, Modifier.padding(2.dp)) } }
            val wd = luckyWeekday(d, sign)
            if (wd != null) { KV(sign, wd.getDisplayName(TextStyle.FULL, Locale.getDefault())); KV("Next", nextOn(wd, today).format(dd)) } else Text("The table gives no day for $sign.")
            Text("The table (p. 8) names Monday to Saturday; Sunday has no sign.", fontSize = 12.sp, color = Dim)
        } }
        item { Section("Today's incense hours", accent) {
            val dn = today.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
            d.incense.firstOrNull { it.first.equals(dn, true) }?.let { KV("The book's times ($dn)", it.second) }
            if (sunHours.isNotEmpty()) KV("Hours of the Sun here today", sunHours.joinToString("  ") { it.start.format(hm) + "-" + it.end.format(hm) })
            Text("The book lights sandalwood for luck at fixed clock times. They fall on the hours of the Sun if the planetary day starts at 6 AM with equal hours; the second line gives the true unequal hours for your place (Chaldean order from sunrise).", fontSize = 12.sp, color = Dim)
        } }
        if (d.seals.isNotEmpty()) item { Section("Seals of fortune (Sixth and Seventh Books of Moses, 1910)", accent) {
            d.seals.forEach { s -> val n = s.optString("name")
                TextButton({ open = if (open == n) null else n }) { Text((if (open == n) "▾ " else "▸ ") + n + (s.optString("figure").takeIf { it.isNotBlank() }?.let { " ($it)" } ?: "")) }
                if (open == n) Column(Modifier.padding(start = 12.dp)) {
                    FigureStrip(FigureAtlas.all(ctx).filter { it.obj == n || (s.optString("figure").isNotBlank() && it.aid == "ARCHIVE-WIT-67MOSES-1910" && it.caption.contains(Regex("Fig\\.?\\s*" + Regex("\\d+").find(s.optString("figure"))?.value + "\\b"))) }, accent)
                    KV("Purpose", s.optString("purpose")); KV("Spirit", s.optString("spirit")); KV("Names on the plate", s.optString("plate_names"))
                    Text("Conjuration (1910 text, public domain):", fontSize = 12.sp, color = accent); Text(s.optString("conjuration_verbatim"), fontSize = 13.sp)
                    KV("Compilation page", s.optString("compilation_page")); KV("Match", s.optString("match")); if (s.optString("differences").isNotBlank()) KV("Differences", s.optString("differences"))
                }
            }
        } }
        item { Section("Charms (hoodoo folk tradition)", accent) { d.charms.forEach { KV(it.first, it.second + " (p. " + it.third + ")") } } }
        item { Text("Compilation on Spells, Talismans and Orations (Mon San Diego, c.2017), pp. 8, 27-30; evidence level: folk tradition. These are traditional luck practices, not a betting system.", Modifier.padding(16.dp), fontSize = 12.sp, color = Dim) }
        item { Spacer(Modifier.height(40.dp)) }
    }
}
