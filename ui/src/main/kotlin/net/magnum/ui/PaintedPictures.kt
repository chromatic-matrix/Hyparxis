package net.magnum.ui

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject

/*
 * The second batch of painted pictures (21 Dec 2026), cut by tools/gen_art_skin.py (stage "batch2") into assets/art/painted2 and indexed in
 * art/painted2.json: the decan faces as the Picatrix (II.11) and Agrippa (II.37) describe them, Agrippa's images of the planets, a tile for
 * each tool and a header for each kind of daily practice; then the 28 lunar mansions in three streams (Picatrix, Agrippa, Jackson), 24 Neteru
 * (Clark), 26 Orphic hymn shrines (Taylor's epithets), the ten Sephiroth (Skinner after Liber 777), and the "extras": the Tree plate whose ten
 * sockets the generator found and numbered as the Tree of Life, the Regulus medallion and two shrines. Every picture carries its caption and
 * the source it was painted from, exactly as the prompt pack gives them (the work alone where the pack gives no page). Part of the art skin: nothing shows unless the skin is on (so never under the Robolectric runner), and a missing
 * index or image draws nothing.
 */

/** One painted picture and where it comes from. [sourceLine]: "Painted from the description in <source>, <page>" (or the interface-art note). */
data class PaintedPicture(val key: String, val path: String, val set: String, val caption: String, val sourceWork: String, val sourcePage: String,
                          val stream: String, val sourceLine: String, val w: Int, val h: Int, val sign: String = "", val n: Int = 0, val planet: String = "",
                          val tool: String = "", val practice: String = "",
                          /** a Neter's, an Orphic hymn's or a Sephirah's name, as its caption gives it */ val name: String = "",
                          /** the Tree plate's sockets: Sephirah number to centre and radius (fractions of width, height, width) */ val sockets: List<Socket> = emptyList()) {
    /** As a credit for the gallery viewer: the caption as title, the source line and the painting note as its licence line. */
    fun credit(note: String): ArtCreditInfo = ArtCreditInfo(caption, "", "21 Dec 2026", "", "", "", sourceLine.trimEnd('.') + ". " + note.trimEnd('.'), painted = true)
}

/** One socket of a painted plate: [n] the Sephirah laid in it; [x], [r] fractions of the plate's width, [y] of its height. */
data class Socket(val n: Int, val x: Float, val y: Float, val r: Float)

/** art/painted2.json. */
class PaintedIndex(val pictures: Map<String, PaintedPicture>, val sets: Map<String, String>, val streams: List<String>, val note: String) {
    private fun streamRank(s: String) = streams.indexOf(s).let { if (it < 0) streams.size else it }
    /** The pictures of decan [n] (1-3) of [sign], one per scheme, in the index's stream order (Picatrix, Agrippa, then any later scheme). */
    fun decan(sign: String, n: Int): List<PaintedPicture> = pictures.values.filter { it.set == "decans" && it.sign.equals(sign.trim(), true) && it.n == n }
        .sortedWith(compareBy<PaintedPicture>({ streamRank(it.stream) }, { it.stream }))
    /** Agrippa's images of [planet], in his order. */
    fun planet(planet: String): List<PaintedPicture> = pictures.values.filter { it.set == "planet_images" && it.planet.equals(planet.trim(), true) }.sortedBy { it.n }
    /** The tile picture of a tool (Workshop and Archive ids). */
    fun tool(id: String?): PaintedPicture? = id?.let { pictures["tile_$it"] }
    /** The header picture of a kind of daily practice (morning, bedtime, prayer, affirmation, breathwork, meditation, yoga, qigong). */
    fun practice(key: String?): PaintedPicture? = key?.let { pictures["practice_$it"] }
    /** The images of lunar mansion [n] (1-28), one per stream, in the index's stream order (Picatrix, Agrippa, Jackson). */
    fun mansion(n: Int): List<PaintedPicture> = pictures.values.filter { it.set == "mansions" && it.n == n }
        .sortedWith(compareBy<PaintedPicture>({ streamRank(it.stream) }, { it.stream }))
    /** The painted Neter whose name is exactly [name] word for word (case, hyphens and spaces aside: "Het-Her" = "het her"), else null.
     *  No guessing: "Younger Heru" or "Heru Ur" do not take Heru's picture, nor "Khonshu Neferhotep" Khons's. */
    fun neter(name: String?): PaintedPicture? { val t = ArtMath.nameTokens(name ?: return null); if (t.isEmpty()) return null
        return pictures.values.firstOrNull { it.set == "neteru" && ArtMath.nameTokens(it.name) == t } }
    /** The shrine of Orphic hymn [n] (Dunn's and Taylor's numbering), else null. */
    fun orphic(n: Int?): PaintedPicture? = n?.let { h -> pictures.values.firstOrNull { it.set == "orphic" && it.n == h } }
    /** The magical image of Sephirah [n] (1 Kether ... 10 Malkuth), else null. */
    fun sephirah(n: Int?): PaintedPicture? = n?.let { k -> pictures.values.firstOrNull { it.set == "sephiroth" && it.n == k } }
    /** The Tree plate with its ten sockets, when it is in this build. */
    val treePlate: PaintedPicture? get() = pictures["plate_tree_v2"]?.takeIf { it.sockets.size == 10 }
    /** One of the extras (plate_tree_v2, star_regulus, shrine_hekate, shrine_djehuti). */
    fun extra(key: String): PaintedPicture? = pictures[key]?.takeIf { it.set == "extras" }
    /** Every picture of a set in a reading order: decans from Aries by face and scheme, planets in the Chaldean order, the rest by key. */
    fun inSet(set: String): List<PaintedPicture> = pictures.values.filter { it.set == set }.sortedWith(compareBy<PaintedPicture>(
        { ArtSkin.ZODIAC.indexOf(it.sign.lowercase()).let { i -> if (i < 0) 99 else i } }, { it.n },
        { PLANET_ORDER.indexOf(it.planet).let { i -> if (i < 0) 99 else i } }, { streamRank(it.stream) }, { it.key }))

    companion object {
        private val PLANET_ORDER = listOf("Saturn", "Jupiter", "Mars", "Sun", "Venus", "Mercury", "Moon")
        /** Parses the index; throws on text that is not JSON (the loader catches it). */
        fun parse(json: String): PaintedIndex {
            val o = JSONObject(json); val pj = o.optJSONObject("pictures") ?: JSONObject()
            val pics = pj.keys().asSequence().mapNotNull { k -> val e = pj.optJSONObject(k) ?: return@mapNotNull null
                val path = e.optString("path"); if (path.isBlank()) return@mapNotNull null
                k to PaintedPicture(k, "art/$path", e.optString("set"), e.optString("caption"), e.optString("source_work"), e.optString("source_page"),
                    e.optString("stream"), e.optString("source_line"), e.optInt("w"), e.optInt("h"), e.optString("sign"), e.optInt("n"), e.optString("planet"),
                    e.optString("tool"), e.optString("practice"), e.optString("name"), sockets(e)) }.toMap()
            val sj = o.optJSONObject("sets"); val sets = sj?.keys()?.asSequence()?.associateWith { sj.optString(it) } ?: emptyMap()
            val st = o.optJSONArray("streams"); val streams = if (st == null) listOf("Picatrix", "Agrippa") else (0 until st.length()).map { st.optString(it) }
            return PaintedIndex(pics, sets, streams, o.optString("note"))
        }
        private fun sockets(e: JSONObject): List<Socket> { val a = e.optJSONArray("sockets") ?: return emptyList()
            return (0 until a.length()).mapNotNull { i -> a.optJSONObject(i)?.let { s -> Socket(s.optInt("n"), s.optDouble("x").toFloat(), s.optDouble("y").toFloat(), s.optDouble("r").toFloat()) } }
                .filter { it.n in 1..10 && it.x in 0f..1f && it.y in 0f..1f && it.r > 0f } }
    }
}

/** The index, read once off the main thread. */
object PaintedPictures {
    private val state = mutableStateOf<PaintedIndex?>(null)
    @Volatile private var requested = false
    val index: PaintedIndex? get() = state.value
    fun ensure(ctx: Context) {
        if (requested) return; requested = true; val app = ctx.applicationContext
        Thread { val i = runCatching { app.assets.open("art/painted2.json").bufferedReader().use { PaintedIndex.parse(it.readText()) } }.getOrNull()
            if (i != null) android.os.Handler(android.os.Looper.getMainLooper()).post { state.value = i } }.apply { isDaemon = true; name = "art-painted2" }.start()
    }
}

/** The painted index when the art skin is on (and the index is in this build), else null. Under Robolectric the skin is off: always null. */
@Composable
fun paintedIndex(): PaintedIndex? {
    if (!artSkinOn()) return null
    val ctx = LocalContext.current; remember { PaintedPictures.ensure(ctx); 0 }
    return PaintedPictures.index
}

/** The Workshop or Archive tool whose screen is open: its TopBar shows the tool's painted tile as a header picture. */
val LocalToolPicture = compositionLocalOf<String?> { null }

/** One painted picture: an optional [label] over it (the scheme), the picture at [size], its caption and source under it. Tap: the picture large. */
@Composable
fun PaintedPictureCard(p: PaintedPicture, size: Dp, modifier: Modifier = Modifier, label: String? = null, captions: Boolean = true) {
    var big by remember(p.key) { mutableStateOf(false) }
    val px = with(LocalDensity.current) { size.roundToPx() }
    val img by rememberArtImage(p.path, px, px)
    Column(modifier.width(size).padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (label != null) Text(label, color = Gold, fontSize = 12.sp, fontFamily = TitleFont, textAlign = TextAlign.Center, modifier = Modifier.padding(bottom = 2.dp))
        Box(Modifier.size(size).clip(RoundedCornerShape(10.dp)).background(StyleBible.VoidBlack).clickable { big = true }
            .semantics { role = Role.Button; contentDescription = p.caption }, contentAlignment = Alignment.Center) {
            img?.let { Image(it, null, Modifier.size(size), contentScale = ContentScale.Fit) } }
        if (captions) {
            Text(p.caption, color = Soft, fontSize = 11.5.sp, lineHeight = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 3.dp))
            Text(p.sourceLine, color = Dim, fontSize = 10.5.sp, lineHeight = 13.sp, textAlign = TextAlign.Center)
        }
    }
    if (big) PaintedPictureDialog(p) { big = false }
}

/** A painted picture large, with its caption and source. */
@Composable
fun PaintedPictureDialog(p: PaintedPicture, close: () -> Unit) {
    val px = with(LocalDensity.current) { 360.dp.roundToPx() }
    val img by rememberArtImage(p.path, px, px)
    AlertDialog(onDismissRequest = close, confirmButton = { TextButton(close) { Text("Close") } },
        title = { Text(p.caption, fontSize = 15.sp) },
        text = { Column(Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().heightIn(min = 200.dp), contentAlignment = Alignment.Center) {
                img?.let { Image(it, p.caption, Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth) } }
            Text(p.sourceLine + (if (p.sourceLine.endsWith(".")) "" else "."), fontSize = 12.sp, color = Dim, modifier = Modifier.padding(top = 6.dp))
            PaintedPictures.index?.note?.takeIf { it.isNotBlank() }?.let { Text("$it.", fontSize = 11.sp, color = Dim) }
        } })
}

/**
 * The painted faces of decan [n] (1-3) of [sign], one per scheme side by side and labelled (Picatrix, Agrippa; a later scheme joins the row),
 * each with its caption and source. Draws nothing and returns false when the skin is off or no picture exists.
 */
@Composable
fun DecanPaintings(sign: String, n: Int, modifier: Modifier = Modifier, size: Dp = 148.dp): Boolean {
    val list = paintedIndex()?.decan(sign, n).orEmpty()
    if (list.isEmpty()) return false
    Row(modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
        list.forEach { p -> PaintedPictureCard(p, size, label = p.stream.ifBlank { null }) }
    }
    return true
}

/** Agrippa's images of [planet] as painted, in a row with captions and sources; false (nothing drawn) when there are none or the skin is off. */
@Composable
fun PlanetPaintings(planet: String, modifier: Modifier = Modifier, size: Dp = 140.dp): Boolean {
    val list = paintedIndex()?.planet(planet).orEmpty()
    if (list.isEmpty()) return false
    Column(modifier.fillMaxWidth()) {
        Text("Images of $planet (Agrippa), painted", color = Gold, fontSize = 13.sp, fontFamily = TitleFont, modifier = Modifier.padding(start = 16.dp, top = 6.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            list.forEach { p -> PaintedPictureCard(p, size) } }
    }
    return true
}

/** The header picture of a kind of daily practice, centred with its caption; false when none or the skin is off. */
@Composable
fun PracticeHeaderPicture(key: String?, modifier: Modifier = Modifier, size: Dp = 168.dp): Boolean {
    val p = paintedIndex()?.practice(key) ?: return false
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { PaintedPictureCard(p, size) }
    return true
}

/** The painted tile of the open tool ([LocalToolPicture]) as a small gilt-edged picture for its TopBar; false when none or the skin is off. */
@Composable
fun ToolHeaderPicture(size: Dp = 64.dp, modifier: Modifier = Modifier): Boolean {
    val p = paintedIndex()?.tool(LocalToolPicture.current) ?: return false
    val px = with(LocalDensity.current) { size.roundToPx() }
    val img by rememberArtImage(p.path, px, px)
    Box(modifier.size(size).clip(RoundedCornerShape(8.dp)).border(1.dp, StyleBible.GoldShadow, RoundedCornerShape(8.dp)).semantics { contentDescription = p.caption }) {
        img?.let { Image(it, null, Modifier.size(size), contentScale = ContentScale.Crop) } }
    return true
}

/** The painted tile picture for a tool id (the emblem on its tile), or null when none or the skin is off. */
@Composable
fun toolTilePicture(id: String?): PaintedPicture? = paintedIndex()?.tool(id)

/**
 * The painted images of lunar mansion [n] (1-28), one per stream side by side and labelled (Picatrix, Agrippa, Jackson), each with its caption
 * and source, under an optional [heading]. [captions] false: the pictures and their stream labels only (for lists). Draws nothing and returns
 * false when the skin is off or no picture exists.
 */
@Composable
fun MansionPaintings(n: Int, modifier: Modifier = Modifier, size: Dp = 140.dp, captions: Boolean = true, heading: Boolean = true): Boolean {
    val list = paintedIndex()?.mansion(n).orEmpty()
    if (list.isEmpty()) return false
    Column(modifier.fillMaxWidth()) {
        if (heading) Text("Images of mansion $n, painted", color = Gold, fontSize = 13.sp, fontFamily = TitleFont, modifier = Modifier.padding(start = 16.dp, top = 6.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
            list.forEach { p -> PaintedPictureCard(p, size, label = p.stream.ifBlank { null }, captions = captions) } }
    }
    return true
}

/** The painted devotional image of the Neter named exactly [name] (see [PaintedIndex.neter]), centred with caption and source; false when none. */
@Composable
fun NeterPainting(name: String?, modifier: Modifier = Modifier, size: Dp = 200.dp): Boolean {
    val p = paintedIndex()?.neter(name) ?: return false
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { PaintedPictureCard(p, size) }
    return true
}

/** The painted thumbnail of a Neter for a list row (no captions, not tappable: the row opens the Neter's page); false when none. */
@Composable
fun NeterThumb(name: String?, size: Dp = 52.dp, modifier: Modifier = Modifier): Boolean {
    val p = paintedIndex()?.neter(name) ?: return false
    val px = with(LocalDensity.current) { size.roundToPx() }
    val img by rememberArtImage(p.path, px, px)
    Box(modifier.size(size).clip(RoundedCornerShape(8.dp)).background(StyleBible.VoidBlack).semantics { contentDescription = p.caption }) {
        img?.let { Image(it, null, Modifier.size(size), contentScale = ContentScale.Fit) } }
    return true
}

/** The shrine painted from the epithets of Orphic hymn [n], at the head of the hymn, with caption and source; false when none. */
@Composable
fun OrphicHymnPainting(n: Int?, modifier: Modifier = Modifier, size: Dp = 200.dp): Boolean {
    val p = paintedIndex()?.orphic(n) ?: return false
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { PaintedPictureCard(p, size) }
    return true
}

/** The painted magical image of Sephirah [n] (1 Kether ... 10 Malkuth), with caption and source; false when none. */
@Composable
fun SephirahPainting(n: Int?, modifier: Modifier = Modifier, size: Dp = 180.dp): Boolean {
    val p = paintedIndex()?.sephirah(n) ?: return false
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { PaintedPictureCard(p, size) }
    return true
}

/** One of the extras ([PaintedIndex.extra]) at the full width, in its own proportions, with caption and source line; false when none. */
@Composable
fun ExtraPainting(key: String, modifier: Modifier = Modifier, maxHeight: Dp = 240.dp): Boolean {
    val p = paintedIndex()?.extra(key) ?: return false
    var big by remember(p.key) { mutableStateOf(false) }
    val ratio = if (p.w > 0 && p.h > 0) p.w.toFloat() / p.h else 1f
    val px = with(LocalDensity.current) { (maxHeight * ratio).roundToPx() }
    val img by rememberArtImage(p.path, px, px)
    Column(modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.heightIn(max = maxHeight).aspectRatio(ratio).clip(RoundedCornerShape(10.dp)).background(StyleBible.VoidBlack).clickable { big = true }
            .semantics { role = Role.Button; contentDescription = p.caption }, contentAlignment = Alignment.Center) {
            img?.let { Image(it, null, Modifier.fillMaxWidth(), contentScale = ContentScale.Fit) } }
        Text(p.caption, color = Soft, fontSize = 11.5.sp, lineHeight = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 3.dp))
        Text(p.sourceLine, color = Dim, fontSize = 10.5.sp, lineHeight = 13.sp, textAlign = TextAlign.Center)
    }
    if (big) PaintedPictureDialog(p) { big = false }
    return true
}

/**
 * The painted Tree of Life plate, [height] tall, with the magical image of each Sephirah laid in its socket (the generator found the ten
 * sockets and numbered them as the Tree is laid out facing the reader, refusing a plate that is not the Tree). [selected]: that socket is
 * ringed in gold. [onSephirah]: a tap on a socket gives its number (1 Kether ... 10 Malkuth). False (nothing drawn) when the skin is off or
 * the plate is not in this build; a socket whose image is missing stays empty, as painted.
 */
@Composable
fun TreeOfLifePlate(modifier: Modifier = Modifier, height: Dp = 420.dp, selected: Int? = null, onSephirah: ((Int) -> Unit)? = null): Boolean {
    val idx = paintedIndex() ?: return false
    val p = idx.treePlate ?: return false
    val ratio = if (p.w > 0 && p.h > 0) p.w.toFloat() / p.h else 0.74f
    val w = height * ratio
    val pxW = with(LocalDensity.current) { w.roundToPx() }; val pxH = with(LocalDensity.current) { height.roundToPx() }
    val plate by rememberArtImage(p.path, pxW, pxH)
    val names = listOf("Kether", "Chokmah", "Binah", "Chesed", "Geburah", "Tiphareth", "Netzach", "Hod", "Yesod", "Malkuth")
    Column(modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(w, height).clip(RoundedCornerShape(6.dp)).semantics { contentDescription = p.caption }) {
            plate?.let { Image(it, null, Modifier.size(w, height), contentScale = ContentScale.FillBounds) }
            p.sockets.forEach { s ->
                val d = w * (2 * s.r)
                val pic = idx.sephirah(s.n)
                val px = with(LocalDensity.current) { d.roundToPx() }
                val img by rememberArtImage(pic?.path, px, px)
                Box(Modifier.offset(w * s.x - d / 2, height * s.y - d / 2).size(d).clip(CircleShape)
                    .then(if (s.n == selected) Modifier.border(2.dp, Gold, CircleShape) else Modifier)
                    .then(if (onSephirah != null) Modifier.clickable { onSephirah(s.n) } else Modifier)
                    .semantics { role = Role.Button; contentDescription = "${s.n}. ${names[s.n - 1]}" }, contentAlignment = Alignment.Center) {
                    img?.let { Image(it, null, Modifier.size(d * 1.04f), contentScale = ContentScale.Fit) } }
            }
        }
        Text(p.caption, color = Soft, fontSize = 11.sp, lineHeight = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp))
        idx.sephirah(1)?.let { Text("In the sockets: the magical images of the Sephiroth. " + it.sourceLine.trimEnd('.') + ".", color = Dim, fontSize = 10.5.sp, lineHeight = 13.sp,
            textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 16.dp)) }
        Text(p.sourceLine, color = Dim, fontSize = 10.5.sp, lineHeight = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 16.dp))
    }
    return true
}
