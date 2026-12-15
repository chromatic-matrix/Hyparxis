package net.magnum.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.Natal
import org.json.JSONObject

/** One of Ashman's 36 zones (Sun Signs and Past Lives, 2001): the sign's ten-day thirds by birth date, each with a zone ruler of the same element. */
data class PastLifeZone(val zone: String, val from: Pair<Int, Int>, val to: Pair<Int, Int>, val ruler: String, val field: String, val formula: String,
                        val scan: String, val themes: String, val roadmap: String, val patterns: List<Triple<String, String, String>>)

/** The zone holding a month and day. Zones may run across a month end; Capricorn's first zone runs across the year end. */
fun pastLifeZoneFor(zones: List<PastLifeZone>, month: Int, day: Int): PastLifeZone? {
    val d = month * 100 + (if (month == 2 && day == 29) 29 else day)
    return zones.firstOrNull { z -> val a = z.from.first * 100 + z.from.second; val b = z.to.first * 100 + z.to.second
        if (a <= b) d in a..b else d >= a || d <= b }
}

/** Reads assets/pastlife.json (made by tools/gen_pastlife.py); a missing or damaged file gives an empty list and the section hides. */
fun loadPastLife(ctx: android.content.Context): List<PastLifeZone> {
    val out = ArrayList<PastLifeZone>()
    try {
        val a = JSONObject(ctx.assets.open("pastlife.json").bufferedReader().use { it.readText() }).getJSONArray("zones")
        for (i in 0 until a.length()) { val o = a.getJSONObject(i); val f = o.getJSONArray("from"); val t = o.getJSONArray("to"); val ps = o.getJSONArray("patterns")
            out.add(PastLifeZone(o.getString("zone"), f.getInt(0) to f.getInt(1), t.getInt(0) to t.getInt(1), o.optString("ruler"), o.optString("field"), o.optString("formula"),
                o.optString("current_life_scan"), o.optString("past_life_key_themes"), o.optString("roadmap_to_empowerment"),
                (0 until ps.length()).map { k -> val p = ps.getJSONObject(k); Triple(p.getString("name"), p.optString("pattern"), p.optString("remedy")) })) }
    } catch (e: Exception) { out.clear() }
    return out
}

/** The owner's zone from the birth date on file, or any date chosen here; each pattern opens to its remedy. */
@Composable
fun PastLifeSection(accent: Color) {
    val ctx = LocalContext.current
    val zones = remember { loadPastLife(ctx) }
    if (zones.size != 36) return
    val birth = remember { if (Natal.isSet) Natal.BIRTH.monthValue to Natal.BIRTH.dayOfMonth else null }
    var md by remember { mutableStateOf(birth ?: (java.time.LocalDate.now().monthValue to java.time.LocalDate.now().dayOfMonth)) }
    var open by remember { mutableStateOf<String?>(null) }
    val z = pastLifeZoneFor(zones, md.first, md.second) ?: return
    Section("Past-life zone (Ashman)", accent) {
        Text("${z.zone} · ${z.from.first}/${z.from.second} to ${z.to.first}/${z.to.second}" + if (birth == md) " · your birthday" else "", fontSize = 15.sp, color = accent)
        KV("Zone ruler", "${z.ruler} · ${z.field}"); KV("Formula", z.formula)
        if (z.themes.isNotBlank()) KV("Key themes", z.themes)
        Text("Patterns (tap one for its remedy)", Modifier.padding(top = 8.dp), fontSize = 13.sp, color = accent)
        z.patterns.forEach { (n, p, r) -> Column(Modifier.fillMaxWidth().clickable { open = if (open == n) null else n }.padding(vertical = 6.dp)) {
            Text((if (open == n) "▾ " else "▸ ") + n, fontSize = 14.sp)
            if (open == n) { if (p.isNotBlank()) Text(p, fontSize = 13.sp, color = Dim); if (r.isNotBlank()) Text("Remedy: $r", Modifier.padding(top = 4.dp), fontSize = 13.sp) } } }
        if (z.roadmap.isNotBlank()) KV("Roadmap", z.roadmap)
        Row(Modifier.padding(top = 6.dp)) {
            TextButton({ val i = zones.indexOf(z); val p = zones[(i + 35) % 36]; md = p.from }) { Text("◂ previous zone") }
            TextButton({ val i = zones.indexOf(z); val n = zones[(i + 1) % 36]; md = n.from }) { Text("next zone ▸") }
            if (birth != null && birth != md) TextButton({ md = birth }) { Text("mine") }
        }
        Text("Bernie Ashman, Sun Signs and Past Lives (2001), restated: the author's teaching. Zones go by birth date as the book prints them; in common years 29 February reads as 1 March.", fontSize = 12.sp, color = Dim)
    }
}
