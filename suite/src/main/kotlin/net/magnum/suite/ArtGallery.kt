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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    val p2 = paintedIndex()   // the second painted batch (decans, planets, tiles, practice; mansions, Neteru, Orphic, Sephiroth, extras); art skin only
    LazyColumn(Modifier.fillMaxSize(), state = rememberKeptListState()) {
        item { TopBar("Sacred art gallery", if (m == null) "The art is not in this build" else "${m.works.size} museum works in the public domain · ${m.plates.size} plates painted for the app", Gold, back) }
        item { PacksPanel() }
        if (m == null) { item { Column { EmptyEmblem(); Text("This build carries no art skin: the app keeps its drawn look.", Modifier.padding(16.dp), color = Dim) } }; return@LazyColumn }
        item { Text("The pictures behind the app's look. The museum works were placed in the public domain by their museums (The Metropolitan Museum of Art Open Access, CC0; the Art Institute of Chicago). " +
            "The plates were painted for this app with an AI image model, without lettering. Tap a picture to see it whole, read where it comes from, or set it behind a tab.",
            Modifier.padding(horizontal = 16.dp, vertical = 4.dp), fontSize = 12.sp, color = Dim) }
        if (m.plates.values.any { it.category != "plates" }) {
            item { GalleryHeading("Painted for this app") }
            val plates = m.plates.values.filter { it.category != "plates" }
            plates.chunked(2).forEach { row -> item { Row(Modifier.fillMaxWidth().padding(horizontal = 7.dp)) {
                row.forEach { p -> PlateThumb(p, Modifier.weight(1f)) { GalleryItem(p.key, p.path, p.credit, "", false).see() } }
                if (row.size == 1) Spacer(Modifier.weight(1f)) } } }
        }
        val backs = m.backdrops.filterKeys { it.startsWith("painted_") }
        if (backs.isNotEmpty()) { item { GalleryHeading("Behind the halls") }
            backs.values.sortedBy { it.key }.chunked(2).forEach { row -> item { Row(Modifier.fillMaxWidth().padding(horizontal = 7.dp)) {
                row.forEach { p -> PlateThumb(p, Modifier.weight(1f), title = p.key.removePrefix("painted_").replaceFirstChar { it.uppercase() }) { GalleryItem(p.key, p.path, p.credit, "", false).see() } }
                if (row.size == 1) Spacer(Modifier.weight(1f)) } } } }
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
                row.forEach { p -> PlateThumb(p, Modifier.weight(1f), if (per == 3) 116.dp else 176.dp) { GalleryItem(p.key, p.path, p.credit, "", false, seal = p.key in seals).see() } }
                repeat(per - row.size) { Spacer(Modifier.weight(1f)) } } } }
        }
        // the second painted batch, each picture with its caption and the source it was painted from
        if (p2 != null) listOf("decans", "mansions", "planet_images", "sephiroth", "neteru", "orphic", "behenian", "archangels", "hekate_month", "mesopotamian", "great", "tiles", "practice_headers", "extras").let { own -> own + p2.sets.keys.filter { it !in own }.sorted() }.forEach { set ->
            val list = p2.inSet(set); if (list.isEmpty()) return@forEach
            item { GalleryHeading(p2.sets[set] ?: set) }
            item { Text((if (set == "extras") "Painted for this app with an AI image model from the owner's account, 21 Dec 2026; no lettering" else p2.note) + ".",
                Modifier.padding(horizontal = 16.dp), fontSize = 11.sp, color = Dim) }
            val per = if (set == "tiles" || set == "mansions") 3 else 2   // mansions: one row per mansion, its three streams
            list.chunked(per).forEach { row -> item { Row(Modifier.fillMaxWidth().padding(horizontal = 7.dp)) {
                row.forEach { pic -> val a = ArtAsset(pic.key, pic.path, pic.credit(p2.note), w = pic.w, h = pic.h)
                    Column(Modifier.weight(1f)) {
                        PlateThumb(a, Modifier.fillMaxWidth(), if (per == 3) 116.dp else 176.dp, title = when (set) { "decans" -> pic.stream; "mansions" -> "${pic.n} · ${pic.stream}"
                            "orphic" -> "Hymn ${pic.n} · ${pic.name}"; "neteru", "sephiroth" -> pic.name.ifBlank { pic.caption }; else -> pic.caption }) {
                            GalleryItem(pic.key, pic.path, a.credit, "", false).see() }
                        Text(pic.caption, Modifier.padding(horizontal = 6.dp), fontSize = 14.sp, lineHeight = 18.sp, color = Soft, maxLines = 4)
                        Text(pic.sourceLine, Modifier.padding(horizontal = 6.dp), fontSize = 12.sp, lineHeight = 15.sp, color = Dim, maxLines = 4) } }
                repeat(per - row.size) { Spacer(Modifier.weight(1f)) } } } }
        }
        val byCat = m.works.values.groupBy { it.category }.toSortedMap()
        byCat.forEach { (cat, works) ->
            item { GalleryHeading(m.categories[cat] ?: cat) }
            works.sortedWith(compareByDescending<ArtWork> { it.hero }.thenBy { it.credit.title }).chunked(2).forEach { row -> item { Row(Modifier.fillMaxWidth().padding(horizontal = 7.dp)) {
                row.forEach { w -> ArtTile(w.key, w.credit.title, listOf(w.credit.maker, w.credit.date).filter { it.isNotBlank() }.joinToString(", "),
                    { GalleryItem(w.key, w.gallery, w.credit, w.credit.culture, true).see() }, Modifier.weight(1f), height = 150.dp, icon = "") }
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

/** Shows a gallery picture in the app's viewer, with "Use as backdrop for..." and the seal-stone choice under its summary. */
private fun GalleryItem.see() {
    val w = if (isWork) ArtSkin.manifest?.works?.get(key) else null
    val p = PaintedPictures.index?.pictures?.get(key)
    if (w != null) SacredView.show(SacredView.of(w) { BackdropChoice(key) })
    else if (p != null) SacredView.show(p)
    else if (seal) SacredView.show(SeeItem(key, credit.title, "Scarab", path, key, credit.licence + ".") { SealChoice(key) })
    else if (ArtSkin.piece(key) != null) SacredView.showPiece(key)
    else SacredView.show(SeeItem(key, credit.title.replaceFirstChar { it.uppercase() }, "Painted for this app", path, if (path.contains("/plates/")) "plate_$key" else if (path.contains("/backdrops/")) "back_$key" else key, credit.licence + "."))
}

@Composable
private fun BackdropChoice(key: String) {
    val ctx = LocalContext.current; var note by remember(key) { mutableStateOf("") }
    Column { Text("Use as backdrop for…", Modifier.padding(top = 12.dp), color = Gold, fontSize = 18.sp, fontFamily = TitleFont)
        LazyRow { items(ArtSkin.AREAS) { (area, label) -> FilterChip(ArtSkin.backdropSetting(area) == key, { ArtSkin.setBackdrop(ctx, area, key); note = "Set behind $label. Settings → Look and feel → Backdrop puts the tab's own back (Auto)." }, { Text(label) }, Modifier.padding(2.dp)) } }
        if (note.isNotBlank()) Text(note, fontSize = 14.sp, color = Gold)
        if (!ArtSkin.switchedOn) Text("The art skin is off: switch it on in Settings → Look and feel to see backdrops.", fontSize = 14.sp, color = Dim) }
}

@Composable
private fun SealChoice(key: String) {
    val ctx = LocalContext.current; val chosen = (ArtSkin.seal.ifBlank { "scarab_hero" }) == key
    FilterChip(chosen, { ArtSkin.setSeal(ctx, if (key == "scarab_hero") "" else key) }, { Text(if (chosen) "Your seal stone" else "Use as seal stone") }, Modifier.padding(top = 6.dp))
}
