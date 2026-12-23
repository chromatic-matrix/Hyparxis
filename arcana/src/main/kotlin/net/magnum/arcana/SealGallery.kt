package net.magnum.arcana

import net.magnum.ui.FilterChip
import androidx.compose.runtime.saveable.rememberSaveable
import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.CoreDb
import net.magnum.core.Settings
import net.magnum.ui.*
import org.json.JSONArray
import org.json.JSONObject

/** One printed figure already in the app, with where it was printed. Nothing here is redrawn: these are the source images. */
data class Plate(val group: String, val file: String, val title: String, val planet: String?, val source: String)

/** Every seal, sigil, character, pentacle, hexagram and letter image the apps hold, read from their own manifests and tables. */
fun loadPlates(ctx: Context, core: CoreDb): List<Plate> {
    fun json(p: String) = runCatching { JSONObject(ctx.assets.open(p).bufferedReader().readText()) }.getOrNull()
    val out = mutableListOf<Plate>()
    runCatching { core.goetia().forEach { g -> JSONArray(g[3]).let { a -> for (i in 0 until a.length()) { val s = a.getJSONObject(i)
        out += Plate("Goetia", s.getString("file"), "${g[0]}. ${g[1]}" + (s.optString("variant").takeIf { it.isNotBlank() && it != "null" }?.let { " ($it)" } ?: ""), null,
            "Goetia, Mathers/Crowley 1904, pdf p. ${s.optInt("pdf_page")}; rim reads ${s.optString("rim")}") } } } }
    runCatching { core.olympic().forEach { o -> out += Plate("Olympic spirits", o[3], o[0], o[1], o[5]) } }
    json("commons/commons.json")?.let { j -> val a = j.getJSONArray("images"); for (i in 0 until a.length()) { val o = a.getJSONObject(i)
        out += Plate("Plates: " + o.getString("group"), o.getString("file"), o.getString("title").removePrefix("File:").substringBeforeLast('.'), null, o.optString("credit") + " · " + o.optString("source")) } }
    json("owner_images/owner_images.json")?.let { j -> val a = j.getJSONArray("images"); for (i in 0 until a.length()) { val o = a.getJSONObject(i)
        out += Plate("Yours: " + o.getString("category"), o.getString("file"), "No. ${o.getInt("n")}", null, j.optString("source")) } }
    json("seals/seals.json")?.let { j -> val a = j.getJSONArray("seals"); for (i in 0 until a.length()) { val s = a.getJSONObject(i)
        out += Plate("Agrippa's seals", s.getString("file"), "${s.optString("caption")} · ${s.optString("role")}", s.optString("planet"), "Agrippa II.22, Purdue tr.") } }
    runCatching { core.pentacles().forEach { p -> out += Plate("Pentacles of Solomon", "pentacles/${p.planet.lowercase()}_${p.num}.webp", "${p.planet} ${p.num}: ${p.title}", p.planet, "Key of Solomon, Mathers plates (SOL-0033)") } }
    json("hexagrams/hexagrams.json")?.let { j -> val f = j.getJSONObject("figures"); f.keys().forEach { k -> val o = f.getJSONObject(k)
        val pl = net.magnum.core.CHALDEAN.firstOrNull { k.startsWith(it.lowercase()) }
        out += Plate("Hexagrams", o.getString("file"), o.optString("caption", k), pl, "Regardie, The Golden Dawn, pdf p. ${o.optInt("pdf_page")}") } }
    json("enochian/alphabet.json")?.let { j -> val a = j.getJSONArray("letters"); for (i in 0 until a.length()) { val l = a.getJSONObject(i)
        out += Plate("Enochian letters", l.getString("file"), "${l.getString("name")} (${l.optString("latin")})", null, "Dee, Sloane MS 3188 fol. 64v") } }
    json("scripts/scripts.json")?.let { j -> val s = j.getJSONObject("scripts"); s.keys().forEach { name -> val letters = s.getJSONObject(name)
        letters.keys().forEach { k -> val files = letters.getJSONArray(k); for (i in 0 until files.length())
            out += Plate("Scripts: ${name.replaceFirstChar { it.uppercase() }}", files.getString(i), k, null, "Agrippa III.29-30, Purdue tr.") } } }
    return out.filter { runCatching { ctx.assets.open(it.file).close(); true }.getOrDefault(false) }
}

/** Ink to light: dark printed lines become opaque in [tint], paper becomes transparent. */
fun inkToLight(tint: Color): ColorFilter {
    val r = tint.red * 255f; val g = tint.green * 255f; val b = tint.blue * 255f; val k = -1f / 3f
    return ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(0f, 0f, 0f, 0f, r, 0f, 0f, 0f, 0f, g, 0f, 0f, 0f, 0f, b, k, k, k, 0f, 255f)))
}

@Composable
fun GlowPlate(ctx: Context, file: String, tint: Color, glow: Boolean, size: androidx.compose.ui.unit.Dp, pulse: Float = 1f) {
    val bmp = net.magnum.ui.rememberAssetBitmap(file).value ?: return
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        if (file.startsWith("owner_images/") || file.startsWith("commons/")) Image(bmp, null, Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Fit)   // coloured artwork: shown as it is
        else if (glow) {
            Image(bmp, null, Modifier.fillMaxSize().blur(10.dp), contentScale = ContentScale.Fit, colorFilter = inkToLight(tint), alpha = 0.55f * pulse)
            Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit, colorFilter = inkToLight(Color.White.copy(alpha = 1f).let { androidx.compose.ui.graphics.lerp(tint, it, 0.55f) }))
        } else Image(bmp, null, Modifier.fillMaxSize().background(Color(0xFFF3EBD8), RoundedCornerShape(8.dp)).padding(4.dp), contentScale = ContentScale.Fit)
    }
}

@Composable
fun SealGallery(core: CoreDb, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val plates = remember { loadPlates(ctx, core) }
    val groups = remember { plates.map { it.group }.distinct() }
    var group by remember { mutableStateOf(groups.firstOrNull() ?: "") }
    var glow by rememberSaveable { mutableStateOf(true) }
    var open by remember { mutableStateOf<Plate?>(null) }
    val still = Settings.effects != "full" || reducedMotion()
    val pulse by if (still) remember { mutableFloatStateOf(1f) } else rememberInfiniteTransition(label = "pulse").animateFloat(0.75f, 1f, infiniteRepeatable(tween(2600), RepeatMode.Reverse), label = "p")
    val gold = Gold
    fun tint(p: Plate) = p.planet?.let { PLANET_COLOR[it] } ?: if (p.group == "Enochian letters") Color(0xFF46A6B9) else gold
    open?.let { p ->
        androidx.activity.compose.BackHandler { open = null }
        Column(Modifier.fillMaxSize().background(Base)) {
            TopBar(p.title, p.group, onBack = { open = null })
            Box(Modifier.fillMaxWidth().padding(16.dp).tapToSee { SacredView.showFile(p.file, p.title, p.source) }, contentAlignment = Alignment.Center) { GlowPlate(ctx, p.file, tint(p), glow, 340.dp, pulse) }
            Section("Source") { Text(p.source, fontSize = 13.sp); Text("The printed image itself, recoloured for display only when 'Glow' is on. Switch to Ink to see it as printed.", fontSize = 12.sp, color = Dim) }
            Row(Modifier.padding(horizontal = 16.dp)) { FilterChip(glow, { glow = true }, { Text("Glow") }); Spacer(Modifier.width(8.dp)); FilterChip(!glow, { glow = false }, { Text("Ink") }) }
        }
        return
    }
    Column(Modifier.fillMaxSize().background(Base)) {
        TopBar("Seal gallery", "${plates.size} printed seals, sigils, pentacles and letters", onBack = onBack)
        LazyRow(Modifier.padding(horizontal = 8.dp)) { items(groups) { g -> FilterChip(g == group, { group = g }, { Text("$g · ${plates.count { it.group == g }}", fontSize = 12.sp) }, Modifier.padding(2.dp)) } }
        Row(Modifier.padding(horizontal = 12.dp)) { FilterChip(glow, { glow = true }, { Text("Glow") }); Spacer(Modifier.width(8.dp)); FilterChip(!glow, { glow = false }, { Text("Ink") }) }
        val shown = plates.filter { it.group == group }
        LazyVerticalGrid(GridCells.Adaptive(104.dp), Modifier.fillMaxSize(), contentPadding = PaddingValues(8.dp)) {
            items(shown) { p ->
                val t = tint(p)
                Column(Modifier.padding(5.dp).border(1.dp, Brush.sweepGradient(listOf(t.copy(alpha = .7f), Color.White.copy(alpha = .25f), t.copy(alpha = .7f))), RoundedCornerShape(14.dp))
                    .background(Panel.copy(alpha = 0.55f), RoundedCornerShape(14.dp)).clickable { open = p }.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    GlowPlate(ctx, p.file, t, glow, 88.dp, pulse)
                    Text(p.title, fontSize = 12.sp, maxLines = 2, textAlign = TextAlign.Center, color = Ink)
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) { Text("Images are the printed figures from your books (private use). Glow recolours them for display; Ink shows them as printed.", Modifier.padding(8.dp), fontSize = 12.sp, color = Dim) }
        }
    }
}
