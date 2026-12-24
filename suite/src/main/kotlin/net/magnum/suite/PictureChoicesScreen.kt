package net.magnum.suite

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.ui.*

/** Every picture that has two versions, side by side: tap the one the app should show; remove either. The place to set the pictures exactly as he wants them. */
object PictureChoices {
    data class Pair2(val key: String, val title: String, val group: String, val first: String, val up: String, val item: SeeItem)
    /** All pictures with a first version and a new one on the phone, neither removed. */
    fun pairs(ctx: android.content.Context): List<Pair2> { val out = ArrayList<Pair2>()
        fun add(title: String, group: String, path: String, item: SeeItem) { val k = Upgrades.key(path) ?: return
            if (Upgrades.hasUp(ctx, k) && !Upgrades.firstGone(ctx, k, path)) out += Pair2(k, title, group, path, Upgrades.upPath(k), item) }
        PaintedPictures.index?.let { idx -> idx.pictures.values.forEach { p -> add(p.name.ifBlank { p.caption.trimEnd('.') }, idx.sets[p.set] ?: p.set, p.path, SacredView.of(p)) } }
        ArtSkin.manifest?.let { m -> listOf("Pieces" to m.pieces, "Plates" to m.plates, "Medallions" to m.medallions).forEach { (g, map) -> map.values.forEach { a -> add(a.credit.title.ifBlank { a.key }, g, a.path, SacredView.of(a)) } } }
        return out.distinctBy { it.key }.sortedWith(compareBy({ it.group }, { it.title })) }
}

@Composable
fun PictureChoicesScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val gen = Packs.generation.intValue; val tick = Hidden.tick.intValue
    LaunchedEffect(Unit) { PaintedPictures.ensure(ctx); ArtSkin.ensure(ctx) }
    val idx = PaintedPictures.index; val man = ArtSkin.manifest
    val all = remember(gen, tick, idx, man) { PictureChoices.pairs(ctx) }; var group by rememberSaveable { mutableStateOf("") }; var only by rememberSaveable { mutableStateOf("All") }
    val groups = remember(all) { all.map { it.group }.distinct() }
    val list = all.filter { (group.isBlank() || it.group == group) && when (only) { "Showing the first" -> !Upgrades.showsUp(ctx, it.first); "Showing the new" -> Upgrades.showsUp(ctx, it.first); "Set by me" -> Upgrades.choice(ctx, it.first) != null; else -> true } }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("Choose your pictures", if (all.size == 1) "1 picture with two versions" else "${all.size} pictures with two versions", Gold, back) }
        item { Text(if (all.isEmpty()) "No picture has two versions on this phone yet. The new versions come by picture pack; the first ones are in the app or in the pack The painted pictures. Settings lists the packs and which are missing." else "Tap the version the app should show for each picture. The one with the gold edge is shown now. Remove takes that version away and keeps the other. Your choices stay through updates.", Modifier.padding(16.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }
        if (all.isNotEmpty()) {
            item { Row(Modifier.padding(horizontal = 12.dp)) { OutlinedButton({ Upgrades.clearChoices(ctx); Upgrades.set(ctx, true) }, Modifier.padding(end = 8.dp)) { Text("All new versions") }; OutlinedButton({ Upgrades.clearChoices(ctx); Upgrades.set(ctx, false) }) { Text("All first pictures") } } }
            item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { listOf("All", "Showing the new", "Showing the first", "Set by me").forEach { o -> FilterChip(only == o, { only = o }, { Text(o) }, Modifier.padding(end = 6.dp)) } } }
            item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { groups.forEach { g -> FilterChip(group == g, { group = if (group == g) "" else g }, { Text(g) }, Modifier.padding(end = 6.dp)) } } }
            item { Text("${list.size} shown here", Modifier.padding(horizontal = 16.dp, vertical = 4.dp), color = Dim, fontSize = 12.sp) } }
        items(list, key = { it.key }) { p -> val up = Upgrades.showsUp(ctx, p.first); val mine = Upgrades.choice(ctx, p.first) != null
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text(p.title, color = Ink, fontSize = 16.sp); Text(p.group + (if (mine) " · set by you" else " · by the general rule"), color = Dim, fontSize = 12.sp)
                Row(Modifier.padding(top = 4.dp)) { listOf(Triple(false, p.first, "First picture"), Triple(true, p.up, "New version")).forEach { (isUp, path, label) -> val bmp by rememberAssetBitmap(path, 2)
                    Column(Modifier.weight(1f).padding(4.dp)) {
                        Box(Modifier.fillMaxWidth().aspectRatio(1f).border(if (isUp == up) 3.dp else 1.dp, if (isUp == up) Gold else Color(0x33FFFFFF)).clickable(onClickLabel = "Show the ${label.lowercase()} of ${p.title}") { Upgrades.choose(ctx, p.first, isUp) }.semantics { contentDescription = "Choose the ${label.lowercase()} of ${p.title}" }) {
                            bmp?.let { Image(it, "$label of ${p.title}", Modifier.fillMaxSize().padding(3.dp), contentScale = ContentScale.Crop) } }
                        Text(if (isUp == up) "$label · shown" else label, color = if (isUp == up) Gold else Soft, fontSize = 13.sp)
                        Row { TextButton({ SacredView.wantFirst = !isUp; SacredView.show(p.item) }) { Text("See large", fontSize = 13.sp) }
                            TextButton({ if (isUp) Hidden.hideVersion(ctx, "${p.key}#up", "${p.title} (the new version)", Packs.file(ctx, p.up)) else Hidden.hideVersion(ctx, "${p.key}#first", "${p.title} (the first version)", null) }) { Text("Remove", color = Warn, fontSize = 13.sp) } } } } } } }
        item { Spacer(Modifier.height(24.dp)) } }
}
