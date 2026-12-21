package net.magnum.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Sydan Moone, "The 144 of the Left & Right Hand of God" (2021), from the owner's copy: the 72 Goetia seals with their
 * enns and the 72 Shem ha-Mephorash seals with their psalm verse (in the author's Hebrew transliteration), paired by the
 * author (Goetia n with Shem angel n). In copyright; shown for the owner's private use (owner ruling). Assets are built by
 * tools/gen_the144.py from the book's own contents pages.
 */
object The144 {
    data class Pair144(val n: Int, val goetia: String, val shem: String, val enn: String, val psalm: String, val goetiaPage: Int, val shemPage: Int)
    @Volatile private var cache: List<Pair144>? = null
    fun all(ctx: android.content.Context): List<Pair144> = cache ?: runCatching {
        val a = JSONObject(ctx.assets.open("the144.json").bufferedReader().use { it.readText() }).getJSONArray("items")
        (0 until a.length()).map { a.getJSONObject(it).let { o -> Pair144(o.getInt("n"), o.getString("goetia"), o.getString("shem"), o.getString("enn"),
            o.getString("psalm_translit"), o.getInt("goetia_page"), o.getInt("shem_page")) } }
    }.getOrDefault(emptyList()).also { if (it.isNotEmpty()) cache = it }
    fun byNumber(ctx: android.content.Context, n: Int): Pair144? = all(ctx).firstOrNull { it.n == n }
    /** The pair whose Goetia spirit has this name (book spelling; Glasya-Labolas, Caim/Camio and the like by prefix). */
    fun byGoetiaName(ctx: android.content.Context, name: String): Pair144? {
        val k = name.lowercase().filter { it.isLetter() }
        return all(ctx).firstOrNull { val g = it.goetia.lowercase().filter { c -> c.isLetter() }; g == k || (k.length >= 4 && g.startsWith(k.take(4))) }
    }
    const val SOURCE = "Sydan Moone, The 144 of the Left & Right Hand of God (2021)"
    /** The author's method, paraphrased (pp. 4-5), with the app's no-harm binding. */
    val METHOD = listOf(
        "Choose the pair. Perform a standard banishing such as the LBRP.",
        "Light the incense. Open to the pair: Goetia seal on the left, the Shem angel's seal on the right.",
        "Chant the psalm verse under the angel's seal three times; gaze into the seal until it seems to move. Call the angel by name and welcome it.",
        "Chant the enn under the spirit's seal three times; gaze into the seal the same way. Call the spirit by name and welcome it.",
        "Set a tea light between the seals and trace the author's two-handed invoking pentagram over them.",
        "Give the task, then the licence to depart (the app binds every evocation to depart without harm to anyone).",
        "Close with the LBRP.")
}

/** A seal image from the app's assets, round, on paper or ink as printed. */
@Composable
fun AssetSeal(path: String, size: Dp, dark: Boolean) {
    val ctx = LocalContext.current
    val bmp by produceState<android.graphics.Bitmap?>(null, path) { value = withContext(Dispatchers.IO) { runCatching { ctx.assets.open(path).use { BitmapFactory.decodeStream(it) } }.getOrNull() } }
    Box(Modifier.size(size).clip(CircleShape).background(if (dark) Color.Black else Color.White).tapToSee { SacredView.showFile(path, "Seal", The144.SOURCE.takeIf { path.startsWith("the144/") } ?: "") }, contentAlignment = Alignment.Center) {
        bmp?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize()) } ?: Text("…", color = Color.Gray)
    }
}

/**
 * The pair from The 144 on a Goetia spirit's page ([fromShem] false) or a Shem angel's page ([fromShem] true): both seals as
 * the book prints them, the enn and the psalm verse to chant, the author's method, and a way to open the other of the pair.
 */
@Composable
fun The144Section(p: The144.Pair144, fromShem: Boolean, accent: Color, onOpenOther: (() -> Unit)? = null) {
    Folio("The 144: ${if (fromShem) "seal, psalm and its Goetia pair" else "enn, seal and its Shem pair"}", accent, initiallyOpen = true, key = "the144-$fromShem-${p.n}",
        summary = "Pair ${p.n}: ${p.goetia} · ${p.shem}") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) { AssetSeal("the144/g_%02d.webp".format(p.n), 140.dp, true); Text(p.goetia, color = Ink, fontFamily = TitleFont, fontSize = 14.sp); Text("left hand · p. ${p.goetiaPage}", color = Dim, fontSize = 12.sp) }
            Column(horizontalAlignment = Alignment.CenterHorizontally) { AssetSeal("the144/s_%02d.webp".format(p.n), 140.dp, false); Text(p.shem, color = Ink, fontFamily = TitleFont, fontSize = 14.sp); Text("right hand · p. ${p.shemPage}", color = Dim, fontSize = 12.sp) }
        }
        Spacer(Modifier.height(10.dp))
        Text("Psalm verse of ${p.shem} (chant three times)", color = accent, fontSize = 13.sp, fontFamily = TitleFont)
        SelectionContainer { Text(p.psalm, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) }
        Text("Enn of ${p.goetia} (chant three times)", color = accent, fontSize = 13.sp, fontFamily = TitleFont)
        SelectionContainer { Text(p.enn, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) }
        Text("The psalm verse is given only in the author's Hebrew transliteration; the enn is as the author prints it.", fontSize = 12.sp, color = Dim)
        onOpenOther?.let { TextButton(it) { Text(if (fromShem) "Open ${p.goetia} →" else "Open ${p.shem} →") } }
        Text("The author's method", color = accent, fontSize = 13.sp, fontFamily = TitleFont, modifier = Modifier.padding(top = 6.dp))
        The144.METHOD.forEachIndexed { i, s -> Text("${i + 1}. $s", fontSize = 13.sp, color = Soft, modifier = Modifier.padding(vertical = 1.dp)) }
        SourceBadge(The144.SOURCE, "${p.goetiaPage}-${p.shemPage}", "in copyright · owner's private use", accent)
    }
}
