package net.magnum.suite

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.ui.*

/** What the gallery's viewer shows: a museum work, or a plate painted for the app. */
private data class GalleryItem(val key: String, val path: String, val credit: ArtCreditInfo, val culture: String, val isWork: Boolean, val seal: Boolean = false)

/** The second painted set's categories in the gallery, in order (manifest piece_categories gives the headings). */
private val PIECE_ORDER = listOf("icons", "letters", "scarabs", "deities", "angels", "zodiac", "planets", "plates", "banners", "dividers", "textures")

/**
 * The sacred art gallery (Workshop): every work of the art skin by category, and the plates painted for the app.
 * Tap one to see it whole (pinch to zoom, double-tap to reset) with its title, maker, date, culture, museum and link,
 * and to use it as the backdrop of a tab (stored in the settings; Settings -> Look and feel -> Backdrop puts it back).
 */
@Composable
fun ArtGalleryScreen(back: () -> Unit) {
    val ctx = LocalContext.current
    remember { ArtSkin.ensure(ctx); 0 }
    val m = ArtSkin.manifest
    var open by remember { mutableStateOf<GalleryItem?>(null) }
    val p2 = paintedIndex()   // the second painted batch (decans, planets, tiles, practice; mansions, Neteru, Orphic, Sephiroth, extras); art skin only
    open?.let { item -> BackHandler { open = null }; GalleryViewer(item) { open = null }; return }
    LazyColumn(Modifier.fillMaxSize(), state = rememberKeptListState()) {
        item { TopBar("Sacred art gallery", if (m == null) "The art is not in this build" else "${m.works.size} museum works in the public domain · ${m.plates.size} plates painted for the app", Gold, back) }
        if (m == null) { item { Column { EmptyEmblem(); Text("This build carries no art skin: the app keeps its drawn look.", Modifier.padding(16.dp), color = Dim) } }; return@LazyColumn }
        item { Text("The pictures behind the app's look. The museum works were placed in the public domain by their museums (The Metropolitan Museum of Art Open Access, CC0; the Art Institute of Chicago). " +
            "The plates were painted for this app with an AI image model, without lettering. Tap a picture to see it whole, read where it comes from, or set it behind a tab.",
            Modifier.padding(horizontal = 16.dp, vertical = 4.dp), fontSize = 12.sp, color = Dim) }
        if (m.plates.values.any { it.category != "plates" }) {
            item { GalleryHeading("Painted for this app") }
            val plates = m.plates.values.filter { it.category != "plates" }
            plates.chunked(2).forEach { row -> item { Row(Modifier.fillMaxWidth().padding(horizontal = 7.dp)) {
                row.forEach { p -> PlateThumb(p, Modifier.weight(1f)) { open = GalleryItem(p.key, p.path, p.credit, "", false) } }
                if (row.size == 1) Spacer(Modifier.weight(1f)) } } }
        }
        // the second painted set (21 Dec 2026), by category, each with its provenance line; the planets are the painted medallions,
        // the plates the second set's (round centres) with the Tree and Temple plates shown whole
        val seals = sealStoneKeys().toSet() + "scarab_hero"
        PIECE_ORDER.forEach { cat ->
            val list = when (cat) {
                "planets" -> m.medallions.values.filter { it.key.startsWith("painted_") }
                "plates" -> m.plates.values.filter { it.category == "plates" } + m.pieces.values.filter { it.category == "plates" }
                else -> m.pieces.values.filter { it.category == cat }
            }.sortedBy { it.key }
            if (list.isEmpty()) return@forEach
            item { GalleryHeading(m.pieceCategories[cat] ?: cat.replaceFirstChar { it.uppercase() }) }
            item { Text(list.first().credit.licence.substringBefore(";") + ".", Modifier.padding(horizontal = 16.dp), fontSize = 11.sp, color = Dim) }
            val per = if (cat in setOf("icons", "letters", "zodiac", "scarabs", "planets")) 3 else 2
            list.chunked(per).forEach { row -> item { Row(Modifier.fillMaxWidth().padding(horizontal = 7.dp)) {
                row.forEach { p -> PlateThumb(p, Modifier.weight(1f), if (per == 3) 104.dp else 150.dp) { open = GalleryItem(p.key, p.path, p.credit, "", false, seal = p.key in seals) } }
                repeat(per - row.size) { Spacer(Modifier.weight(1f)) } } } }
        }
        // the second painted batch, each picture with its caption and the source it was painted from
        if (p2 != null) listOf("decans", "mansions", "planet_images", "sephiroth", "neteru", "orphic", "behenian", "archangels", "hekate_month", "mesopotamian", "great", "tiles", "practice_headers", "extras").forEach { set ->
            val list = p2.inSet(set); if (list.isEmpty()) return@forEach
            item { GalleryHeading(p2.sets[set] ?: set) }
            item { Text((if (set == "extras") "Painted for this app with an AI image model from the owner's account, 21 Dec 2026; no lettering" else p2.note) + ".",
                Modifier.padding(horizontal = 16.dp), fontSize = 11.sp, color = Dim) }
            val per = if (set == "tiles" || set == "mansions") 3 else 2   // mansions: one row per mansion, its three streams
            list.chunked(per).forEach { row -> item { Row(Modifier.fillMaxWidth().padding(horizontal = 7.dp)) {
                row.forEach { pic -> val a = ArtAsset(pic.key, pic.path, pic.credit(p2.note), w = pic.w, h = pic.h)
                    Column(Modifier.weight(1f)) {
                        PlateThumb(a, Modifier.fillMaxWidth(), if (per == 3) 104.dp else 150.dp, title = when (set) { "decans" -> pic.stream; "mansions" -> "${pic.n} · ${pic.stream}"
                            "orphic" -> "Hymn ${pic.n} · ${pic.name}"; "neteru", "sephiroth" -> pic.name.ifBlank { pic.caption }; else -> pic.caption }) {
                            open = GalleryItem(pic.key, pic.path, a.credit, "", false) }
                        Text(pic.caption, Modifier.padding(horizontal = 6.dp), fontSize = 10.5.sp, lineHeight = 13.sp, color = Soft, maxLines = 4)
                        Text(pic.sourceLine, Modifier.padding(horizontal = 6.dp), fontSize = 10.sp, lineHeight = 12.sp, color = Dim, maxLines = 4) } }
                repeat(per - row.size) { Spacer(Modifier.weight(1f)) } } } }
        }
        val byCat = m.works.values.groupBy { it.category }.toSortedMap()
        byCat.forEach { (cat, works) ->
            item { GalleryHeading(m.categories[cat] ?: cat) }
            works.sortedWith(compareByDescending<ArtWork> { it.hero }.thenBy { it.credit.title }).chunked(2).forEach { row -> item { Row(Modifier.fillMaxWidth().padding(horizontal = 7.dp)) {
                row.forEach { w -> ArtTile(w.key, w.credit.title, listOf(w.credit.maker, w.credit.date).filter { it.isNotBlank() }.joinToString(", "),
                    { open = GalleryItem(w.key, w.gallery, w.credit, w.credit.culture, true) }, Modifier.weight(1f), height = 150.dp, icon = "") }
                if (row.size == 1) Spacer(Modifier.weight(1f)) } } }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun GalleryHeading(t: String) {
    Text(t.uppercase(), Modifier.padding(start = 16.dp, top = 14.dp, bottom = 2.dp), color = Gold, fontFamily = ArtTitleFont, fontSize = 13.sp, letterSpacing = 2.sp)
}

/** A painted plate shown whole on the void, as a tile. */
@Composable
private fun PlateThumb(p: ArtAsset, modifier: Modifier, h: androidx.compose.ui.unit.Dp = 180.dp, title: String = p.credit.title, onClick: () -> Unit) {
    val px = with(LocalDensity.current) { h.roundToPx() }
    val img by rememberArtImage(p.path, px, px)
    Column(modifier.padding(5.dp).clip(RoundedCornerShape(12.dp)).background(StyleBible.VoidBlack).clickable(onClick = onClick)
        .semantics(mergeDescendants = true) { role = Role.Button; contentDescription = title }.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().height(h), contentAlignment = Alignment.Center) { img?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) } }
        Text(title, color = Ink, fontFamily = ArtTitleFont, fontSize = 13.sp, maxLines = 1)
    }
}

/** One picture whole: pinch to zoom, double-tap to reset; its credit, its link, and "Use as backdrop for…". */
@Composable
private fun GalleryViewer(item: GalleryItem, close: () -> Unit) {
    val ctx = LocalContext.current
    val px = with(LocalDensity.current) { 420.dp.roundToPx() }
    val img by rememberArtImage(item.path, px, px)
    var scale by remember(item.key) { mutableFloatStateOf(1f) }; var off by remember(item.key) { mutableStateOf(Offset.Zero) }
    val st = rememberTransformableState { z, pan, _ -> scale = (scale * z).coerceIn(1f, 6f); off = if (scale <= 1f) Offset.Zero else off + pan }
    var note by remember(item.key) { mutableStateOf("") }
    Column(Modifier.fillMaxSize().background(StyleBible.VoidBlack)) {
        TopBar(item.credit.title.ifBlank { "Picture" }, if (item.isWork) "Public domain" else "Painted for this app", Gold, close)
        Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(4.dp)).transformable(st)
            .pointerInput(item.key) { detectTapGestures(onDoubleTap = { scale = 1f; off = Offset.Zero }) }, contentAlignment = Alignment.Center) {
            img?.let { Image(it, item.credit.title, Modifier.fillMaxSize().padding(8.dp).graphicsLayer(scaleX = scale, scaleY = scale, translationX = off.x, translationY = off.y), contentScale = ContentScale.Fit) }
                ?: Text("Loading…", color = Dim, fontSize = 12.sp)
        }
        Column(Modifier.fillMaxWidth().heightIn(max = 300.dp).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)) {
            SelectionContainer { Column {
                Text(item.credit.title, color = Ink, fontFamily = ArtTitleFont, fontSize = 16.sp)
                if (item.isWork) {
                    KV("Maker", item.credit.maker); KV("Date", item.credit.date); KV("Culture", item.culture); KV("Museum", item.credit.museum)
                    if (item.credit.url.isNotBlank()) KV("Link", item.credit.url)
                    Text("Public domain (CC0) per the museum.", fontSize = 12.sp, color = Dim)
                } else Text(item.credit.licence + ".", fontSize = 12.sp, color = Dim)
            } }
            if (item.isWork) {
                Text("Use as backdrop for…", Modifier.padding(top = 8.dp), color = Gold, fontSize = 13.sp, fontFamily = TitleFont)
                LazyRow { items(ArtSkin.AREAS) { (area, label) -> FilterChip(ArtSkin.backdropSetting(area) == item.key,
                    { ArtSkin.setBackdrop(ctx, area, item.key); note = "Set behind $label. Settings → Look and feel → Backdrop puts the tab's own back (Auto)." }, { Text(label) }, Modifier.padding(2.dp)) } }
                if (note.isNotBlank()) Text(note, fontSize = 12.sp, color = Gold)
                if (!ArtSkin.switchedOn) Text("The art skin is off: switch it on in Settings → Look and feel to see backdrops.", fontSize = 12.sp, color = Dim)
            }
            if (item.seal) {   // a scarab: choose it as the seal stone shown in the Amulets tool (decoration only)
                val chosen = (ArtSkin.seal.ifBlank { "scarab_hero" }) == item.key
                FilterChip(chosen, { ArtSkin.setSeal(ctx, if (item.key == "scarab_hero") "" else item.key) }, { Text(if (chosen) "Your seal stone" else "Use as seal stone") }, Modifier.padding(top = 6.dp)) }
            TextButton(close) { Text("Close") }
        }
    }
}
