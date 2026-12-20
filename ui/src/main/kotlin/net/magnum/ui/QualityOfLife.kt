package net.magnum.ui

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import net.magnum.core.Favourites
import net.magnum.core.Kept
import net.magnum.core.Recents
import net.magnum.core.SearchHistory
import net.magnum.core.WhatsNew

// ---- Scroll places kept on the phone (owner, 20 Dec 2026, second pass) ----

/** The place a screen stands for ("g:3|Tree", "c:tab2", "o:daily"); lists inside it keep their scroll on the phone under it.
 *  Null outside such a place: lists then behave as before (kept while the app runs only). */
val LocalPlaceKey = staticCompositionLocalOf<String?> { null }

/** A LazyListState kept within the run (rememberSaveable) and on the phone under [LocalPlaceKey] and this call's position. */
@Composable
fun rememberKeptListState(): LazyListState {
    val place = LocalPlaceKey.current
    val k = place?.let { "$it|${currentCompositeKeyHash.toString(36)}" }
    val ctx = LocalContext.current
    val target = remember(k) { k?.let { Kept.Store(ctx).scroll(it) } ?: (0 to 0) }
    val st = rememberSaveable(saver = LazyListState.Saver) { LazyListState(target.first, target.second) }
    if (k != null) LaunchedEffect(st, k) {
        // A list whose rows load a moment later starts empty and falls back to the top: go to the kept row once there are rows.
        if (target.first > 0) withTimeoutOrNull(4000) { snapshotFlow { st.layoutInfo.totalItemsCount }.first { it > target.first } }?.let {
            if (st.firstVisibleItemIndex == 0) st.scrollToItem(target.first, target.second) }
        val store = Kept.Store(ctx)
        snapshotFlow { st.firstVisibleItemIndex to st.firstVisibleItemScrollOffset }.collectLatest { (i, o) -> delay(600); store.setScroll(k, i, o) }
    }
    return st
}

/** A ScrollState kept the same way, for screens that are one long column. */
@Composable
fun rememberKeptScrollState(): ScrollState {
    val place = LocalPlaceKey.current
    val k = place?.let { "$it|${currentCompositeKeyHash.toString(36)}" }
    val ctx = LocalContext.current
    val target = remember(k) { k?.let { Kept.Store(ctx).scroll(it).first } ?: 0 }
    val st = rememberSaveable(saver = ScrollState.Saver) { ScrollState(target) }
    if (k != null) LaunchedEffect(st, k) {
        if (target > 0) withTimeoutOrNull(4000) { snapshotFlow { st.maxValue }.first { it >= target } }
        if (target > 0 && st.value < target) st.scrollTo(target.coerceAtMost(st.maxValue))
        val store = Kept.Store(ctx)
        snapshotFlow { st.value }.collectLatest { v -> delay(600); store.setScroll(k, v, 0) }
    }
    return st
}

// ---- Recently opened ----

object RecentsState {
    val tick = mutableIntStateOf(0)
    /** Note that [label] was opened; [ref] is what reopens it (see Recents.Entry). */
    fun opened(ctx: Context, kind: String, ref: String, label: String) { runCatching { Recents.Store(ctx).add(kind, ref, label) }; tick.intValue++ }
    /** Set by the suite: reopens an entry's ref. */
    var reopen: (String) -> Unit = {}
    val open = mutableStateOf(false)
}

@Composable
fun RecentsScreen(accent: Color, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val tick by RecentsState.tick
    val list = remember(tick) { Recents.Store(ctx).all() }
    val now = remember(tick) { System.currentTimeMillis() }
    androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxSize()) {
        item { TopBar("Recently opened", "The last ${Recents.MAX} things you opened", accent, onBack) }
        if (list.isEmpty()) item { EmptyLine("Nothing opened yet. Rituals, prayers, practice items, readings, books and chart pages you open will be listed here.") }
        items(list.size) { i -> val e = list[i]
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).clickableRow { RecentsState.reopen(e.ref) }.padding(vertical = 8.dp)) {
                    Text(e.label, color = Ink, fontSize = 16.sp)
                    Text(Recents.kindName(e.kind) + " · " + Recents.ago(e.at, now), color = Dim, fontSize = 12.sp) }
            } }
        if (list.isNotEmpty()) item { TextButton({ Recents.Store(ctx).clear(); RecentsState.tick.intValue++ }, Modifier.padding(12.dp)) { Text("Clear this list") } }
    }
}

private fun Modifier.clickableRow(onClick: () -> Unit) = this.clickable(onClick = onClick)

/** One plain line in place of an empty list: why it is empty and what to do. */
@Composable
fun EmptyLine(text: String, modifier: Modifier = Modifier) = Text(text, modifier.padding(horizontal = 16.dp, vertical = 12.dp), color = Dim, fontSize = 14.sp)

// ---- Favourites (one page; rituals and daily practice keep their own stars, read here) ----

object FavState {
    val tick = mutableIntStateOf(0)
    val open = mutableStateOf(false)
    fun has(ctx: Context, ref: String): Boolean = Favourites.Store(ctx).has(ref)
    fun toggle(ctx: Context, kind: String, ref: String, label: String) {
        val st = Favourites.Store(ctx); val was = st.has(ref); st.toggle(Favourites.Fav(kind, ref, label)); tick.intValue++
        if (was) UndoState.offer("Removed from favourites. Undo") { st.toggle(Favourites.Fav(kind, ref, label)); tick.intValue++ }
    }
    /** Rituals' and practice items' stars, read from their own stores (set by the suite, which knows the labels). */
    var extra: (Context) -> List<Favourites.Fav> = { emptyList() }
    var unstarExtra: (Context, Favourites.Fav) -> Unit = { _, _ -> }
}

/** A star button for anything with a ref. */
@Composable
fun FavStar(kind: String, ref: String, label: String, accent: Color = Gold) {
    val ctx = LocalContext.current
    val tick by FavState.tick
    val on = remember(tick, ref) { FavState.has(ctx, ref) }
    IconButton({ FavState.toggle(ctx, kind, ref, label) }, Modifier.semantics { contentDescription = if (on) "Remove $label from favourites" else "Add $label to favourites" }) {
        Text(if (on) "★" else "☆", color = if (on) accent else Dim, fontSize = 22.sp) }
}

@Composable
fun FavouritesScreen(accent: Color, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val tick by FavState.tick
    val groups = remember(tick) { Favourites.grouped(Favourites.Store(ctx).all() + runCatching { FavState.extra(ctx) }.getOrDefault(emptyList())) }
    androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxSize()) {
        item { TopBar("Favourites", "Everything you starred, by kind", accent, onBack) }
        if (groups.isEmpty()) item { EmptyLine("No favourites yet. Tap ☆ on a ritual, spirit, card, book, correspondence row or practice item to keep it here.") }
        groups.forEach { (kind, favs) ->
            item { Text(Recents.kindName(kind), Modifier.padding(start = 16.dp, top = 14.dp, bottom = 4.dp), color = accent, fontSize = 15.sp) }
            items(favs.size) { i -> val f = favs[i]
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(f.label, Modifier.weight(1f).clickableRow { RecentsState.reopen(f.ref) }.padding(vertical = 8.dp), color = Ink, fontSize = 16.sp)
                    TextButton({ if (Favourites.Store(ctx).has(f.ref)) FavState.toggle(ctx, f.kind, f.ref, f.label)
                        else { FavState.unstarExtra(ctx, f); FavState.tick.intValue++; UndoState.offer("Removed from favourites. Undo") { FavState.unstarExtra(ctx, f); FavState.tick.intValue++ } } }) { Text("Remove") } } }
        }
    }
}

// ---- Undo ----

/** "Deleted. Undo" for five seconds after a delete. Shown by [UndoHost], which the suite puts over every screen. */
object UndoState {
    data class Offer(val text: String, val undo: () -> Unit, val expire: () -> Unit, val id: Long = System.nanoTime())
    val current = mutableStateOf<Offer?>(null)
    /** [expire] runs when the five seconds pass or another delete replaces this one (e.g. a recording's kept copy is removed for good). */
    fun offer(text: String = "Deleted. Undo", expire: () -> Unit = {}, undo: () -> Unit) { current.value?.let { runCatching { it.expire() } }; current.value = Offer(text, undo, expire) }
}

@Composable
fun UndoHost(modifier: Modifier = Modifier) {
    val o = UndoState.current.value ?: return
    LaunchedEffect(o.id) { delay(5000); if (UndoState.current.value?.id == o.id) { runCatching { o.expire() }; UndoState.current.value = null } }
    Snackbar(modifier.padding(12.dp), action = { TextButton({ runCatching { o.undo() }; UndoState.current.value = null }) { Text("Undo", color = Gold) } },
        containerColor = Panel, contentColor = Ink) { Text(o.text.removeSuffix(" Undo").removeSuffix(".") + ".") }
}

// ---- Search history ----

/** The last searches in box [box], shown under an empty search field; tap one to search again. */
@Composable
fun SearchHistoryChips(box: String, visible: Boolean, onPick: (String) -> Unit) {
    if (!visible) return
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val past = remember(box, tick) { SearchHistory.Store(ctx, box).all() }
    if (past.isEmpty()) return
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Recent:", color = Dim, fontSize = 12.sp, modifier = Modifier.padding(end = 6.dp))
        past.forEach { q -> AssistChip({ onPick(q) }, { Text(q, maxLines = 1) }, Modifier.padding(end = 4.dp)) }
        TextButton({ SearchHistory.Store(ctx, box).clear(); tick++ }) { Text("Clear", fontSize = 12.sp) }
    }
}

/** Remember [q] in [box] once the owner has stopped typing for a moment. */
@Composable
fun RememberSearch(box: String, q: String) {
    val ctx = LocalContext.current
    LaunchedEffect(q) { if (q.trim().length >= 2) { delay(2500); SearchHistory.Store(ctx, box).add(q) } }
}

/** The ✕ at the end of a search field. */
@Composable
fun ClearButton(q: String, onClear: () -> Unit) { if (q.isNotEmpty()) IconButton(onClear, Modifier.semantics { contentDescription = "Clear the search" }) { Text("✕", color = Dim) } }

// ---- What's new ----

@Composable
fun WhatsNewSheet(current: String) {
    val ctx = LocalContext.current
    val st = remember { Kept.Store(ctx) }
    // a fresh install has nothing to compare with: it is marked seen without showing anything
    var notes by remember { mutableStateOf(if (st.string("seen_version") == null && isFreshInstall(ctx)) { st.putString("seen_version", current); emptyList() }
        else WhatsNew.toShow(st.string("seen_version"), current)) }
    if (notes.isEmpty()) return
    AlertDialog({ notes = emptyList(); st.putString("seen_version", current) }, title = { Text("What's new") },
        text = { Column(Modifier.verticalScroll(rememberScrollState())) { notes.reversed().forEach { n -> Text("Version ${n.version}", color = Gold, fontSize = 15.sp, modifier = Modifier.padding(top = 6.dp))
            n.lines.forEach { Text("· $it", fontSize = 14.sp, modifier = Modifier.padding(top = 3.dp)) } } } },
        confirmButton = { TextButton({ notes = emptyList(); st.putString("seen_version", current) }) { Text("Got it") } })
}

private fun isFreshInstall(ctx: Context): Boolean = runCatching {
    val i = ctx.packageManager.getPackageInfo(ctx.packageName, 0); i.firstInstallTime == i.lastUpdateTime }.getOrDefault(false)

// ---- A light buzz ----

/** A short vibration (end of a timer). Quiet failure where the phone has no vibrator. */
fun buzz(ctx: Context, ms: Long = 120) { runCatching {
    val v = if (android.os.Build.VERSION.SDK_INT >= 31) (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as android.os.VibratorManager).defaultVibrator
        else @Suppress("DEPRECATION") (ctx.getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator)
    v.vibrate(android.os.VibrationEffect.createOneShot(ms, android.os.VibrationEffect.DEFAULT_AMPLITUDE)) } }
