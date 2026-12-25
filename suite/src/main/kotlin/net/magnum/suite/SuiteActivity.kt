package net.magnum.suite

import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.role
import androidx.compose.ui.Alignment
import androidx.compose.foundation.clickable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.Settings
import net.magnum.ui.carvedTile
import net.magnum.ui.Gold
import net.magnum.ui.MagnumTheme
import net.magnum.ui.Night

/** The five destinations of the Suite (OMNI-ARTIFEX taxonomy). [legacy] keeps the old names working for shortcuts, the tile and saved state. */
enum class Area(val label: String, val legacy: String, val hint: String) {
    TODAY("Today", "TODAY", "The present moment"), COSMOS("Cosmos", "SKY", "Charts, hours, elections, sky"),
    GRIMOIRE("Grimoire", "LIBRARY", "Rites, names, seals, tarot, Qabalah"), WORKSHOP("Workshop", "PRACTICE", "Talismans, circles, recitation, studio"),
    ARCHIVE("Archive", "SEARCH", "Search, books, study, journals, settings");
    companion object { fun of(name: String?): Area? = entries.firstOrNull { it.name == name || it.legacy == name } }
}

object SuiteNav {
    val area = mutableStateOf(Area.TODAY)
    val arcanaRoute = mutableStateOf<Uri?>(null)
    val astraRoute = mutableStateOf<String?>(null)
    /** Open a place in the Library (arcana://ritual/<id>, arcana://entity/<id>, arcana://library ...). */
    fun library(uri: String) { arcanaRoute.value = Uri.parse(uri); area.value = Area.GRIMOIRE }
    /** Search the whole archive for [q] (used by the planet inspector on Today and by dossiers). */
    fun search(q: String) { SearchState.query.value = q; ArchiveState.reset(); area.value = Area.ARCHIVE }
    /** The place kept from the last run, offered once on Today after a cold start ("Back to where you were"); cleared once the owner moves. */
    val resume = mutableStateOf<net.magnum.core.Kept.Place?>(null)
    private var readOnce = false
    fun readResume(ctx: android.content.Context) { if (readOnce) return; readOnce = true; resume.value = net.magnum.core.Kept.Store(ctx).place()?.takeIf { net.magnum.core.Kept.placeLine(it) != null } }
    /** Go back to a kept place: its area, and in the Grimoire the screen that was open. */
    fun goTo(p: net.magnum.core.Kept.Place) { resume.value = null
        if (p.area == "GRIMOIRE" && p.inner.isNotBlank()) net.magnum.arcana.ArcanaNav.restore(p.inner)
        if (p.area == "ARCHIVE" && p.inner.isNotBlank()) ArchiveState.room.value = p.inner
        if (p.area == "WORKSHOP" && p.inner.isNotBlank()) WorkshopState.tool.value = p.inner
        Area.of(p.area)?.let { area.value = it } }
    /** Reopen what a Recently opened or Favourites entry names (see net.magnum.core.Recents.Entry.ref). */
    fun reopen(ctx: android.content.Context, ref: String) {
        net.magnum.ui.RecentsState.open.value = false; net.magnum.ui.FavState.open.value = false
        when {
            ref.startsWith("g:") -> net.magnum.arcana.ArcanaNav.ofRef(ref)?.let { net.magnum.arcana.ArcanaNav.loadKept(ctx)
                if (net.magnum.arcana.ArcanaNav.stack.lastOrNull() != it) net.magnum.arcana.ArcanaNav.req.value = it; area.value = Area.GRIMOIRE }
            ref.startsWith("p:") -> { net.magnum.ui.DailyPracticeState.request.value = ref.removePrefix("p:"); net.magnum.ui.DailyPracticeState.open.value = true }
            ref.startsWith("r:") -> ref.removePrefix("r:").toLongOrNull()?.let { id -> net.magnum.arcana.ArcanaNav.loadKept(ctx)
                if (net.magnum.arcana.ArcanaNav.stack.lastOrNull() != net.magnum.arcana.Screen.Spreads) net.magnum.arcana.ArcanaNav.req.value = net.magnum.arcana.Screen.Spreads
                net.magnum.arcana.SpreadsNav.open.value = id; area.value = Area.GRIMOIRE }
            ref.startsWith("c:") -> { astraRoute.value = ref.removePrefix("c:"); area.value = Area.COSMOS }
        }
    }
    /** Stars kept by the ritual library and Daily practice, read into the one Favourites page. */
    fun extraFavourites(ctx: android.content.Context): List<net.magnum.core.Favourites.Fav> {
        val core = net.magnum.core.CoreDb.get(ctx)
        net.magnum.ui.RitualBrowserState.load(ctx)
        val rites = net.magnum.ui.RitualBrowserState.favourites.map { id -> net.magnum.core.Favourites.Fav("ritual", net.magnum.arcana.ArcanaNav.ref(net.magnum.arcana.Screen.Rit(id)), core.ritual(id)?.name ?: id) }
        val practice = net.magnum.ui.DailyPracticeStore.favourites(ctx).map { id -> net.magnum.core.Favourites.Fav("practice", "p:$id", runCatching { core.dailyPracticeItem(id)?.title }.getOrNull() ?: id) }
        return rites + practice
    }
    fun toggleExtra(ctx: android.content.Context, f: net.magnum.core.Favourites.Fav) {
        if (f.ref.startsWith("p:")) { val id = f.ref.removePrefix("p:"); net.magnum.ui.DailyPracticeStore.setFavourite(ctx, id, id !in net.magnum.ui.DailyPracticeStore.favourites(ctx)) }
        else (net.magnum.arcana.ArcanaNav.ofRef(f.ref) as? net.magnum.arcana.Screen.Rit)?.let { net.magnum.ui.RitualBrowserState.toggleFavourite(ctx, it.id) }
    }
    fun reset() { area.value = Area.TODAY; arcanaRoute.value = null; astraRoute.value = null; WorkshopState.reset(); ArchiveState.reset() }
}

/** Hyparxis (formerly Magus Suite; renamed by the owner 8 Dec 2026): the Cosmos, the Grimoire, the Workshop and the Archive in one app, opened on Today. Package id unchanged so updates keep the data. */
class SuiteActivity : ComponentActivity() {
    /** The chosen text size reaches dialogs and sheets too: the activity's own configuration carries it (the theme divides it out again). */
    override fun attachBaseContext(base: android.content.Context) {
        if (android.os.Build.FINGERPRINT.contains("robolectric")) { super.attachBaseContext(base); return }
        val k = base.getSharedPreferences("magnum_settings", MODE_PRIVATE).getFloat("text_scale", Settings.defaultTextScale)
        val c = android.content.res.Configuration(base.resources.configuration); c.fontScale = (c.fontScale * k).coerceAtMost(2f)
        Settings.contextTextScale = c.fontScale / base.resources.configuration.fontScale
        super.attachBaseContext(base.createConfigurationContext(c))
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        net.magnum.ui.AppStyle.defaultTitle = "cinzel"
        super.onCreate(savedInstanceState)
        if (!android.os.Build.FINGERPRINT.contains("robolectric")) SuiteIcons.adoptPaintedOnce(this)   // painted launcher icon, once (1.11)
        Settings.defaultPack = "maxgold"   // the bold look for everyone who has not chosen a pack (a stored choice still wins)
        Settings.load(this)
        // The suite starts what the three apps started: Astra's hour chimes and Magus's hour reminders and widgets.
        net.magnum.astra.Chimes.channels(this); net.magus.app.Notify.channels(this)
        if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)
        Thread { runCatching { net.magnum.astra.Chimes.arm(applicationContext) }; runCatching { net.magus.app.Notify.schedule(applicationContext) }
            // once per database build: move favourites, ratings, recents and recordings saved under old Daily practice ids (audit D-17)
            runCatching { net.magnum.core.PracticeIdMigration.runOnce(applicationContext, net.magnum.core.CoreDb.get(applicationContext)) } }.start()
        SuiteNav.readResume(this)
        openArea(intent)
        // Move the old web pages' stored data into the native stores once (copy-first; WebImport)
        if (!net.magnum.core.WebImport.done(this)) window.decorView.postDelayed({ runCatching { net.magnum.ui.WebStorageImporter.run(this) } }, 4000)
        net.magnum.ui.SigilHooks.screen = { b -> SigilBenchScreen(b) }
        net.magnum.ui.RecentsState.reopen = { SuiteNav.reopen(this, it) }
        net.magnum.ui.FavState.extra = { SuiteNav.extraFavourites(it) }; net.magnum.ui.FavState.unstarExtra = { c, f -> SuiteNav.toggleExtra(c, f) }
        val version = runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull() ?: ""
        setContent { var tick by remember { mutableIntStateOf(0) }
            MagnumTheme(Gold) { key(tick) { Box(Modifier.fillMaxSize().nestedScroll(net.magnum.ui.HeaderScroll.connection)) {
                val dens = androidx.compose.ui.platform.LocalDensity.current; val reading = net.magnum.ui.ReadingMode.on.value
                androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(dens.density, dens.fontScale * (if (reading) 1.15f else 1f))) { SuiteApp(this@SuiteActivity) { tick++ } }
                net.magnum.ui.SacredViewHost(); net.magnum.ui.PackInstallHost()
                net.magnum.ui.UndoHost(Modifier.align(Alignment.BottomCenter).padding(bottom = 72.dp))
                if (version.isNotBlank()) net.magnum.ui.WhatsNewSheet(version) } } } }
    }
    override fun onNewIntent(intent: android.content.Intent) { super.onNewIntent(intent); openArea(intent) }
    /** Shortcuts and the Quick Settings tile pass "area" (TODAY, COSMOS, GRIMOIRE, WORKSHOP, ARCHIVE, the old SKY, LIBRARY, PRACTICE, SEARCH, or JOURNAL). */
    private fun openArea(i: android.content.Intent?) {
        // a pack opened from the files app or a download
        if (i?.action == android.content.Intent.ACTION_VIEW && i.data?.scheme == "content") { net.magnum.ui.PackInstall.pending.value = i.data; return }
        when (val a = i?.getStringExtra("area")) { null -> Unit
            "JOURNAL" -> { SuiteNav.area.value = Area.TODAY; TodayState.journal.value = true }
            else -> Area.of(a)?.let { SuiteNav.area.value = it } }
    }
}

@Composable
fun SuiteApp(act: ComponentActivity, refresh: () -> Unit) {
    val holder = rememberSaveableStateHolder()
    var area by SuiteNav.area
    val tctx = androidx.compose.ui.platform.LocalContext.current
    var tour by remember { mutableStateOf(!net.magnum.ui.Tour.seen(tctx) && System.getProperty("owner.profile") == null && !android.os.Build.FINGERPRINT.contains("robolectric")) }
    if (tour) { net.magnum.ui.TourScreen({ tour = false; ArchiveState.room.value = "settings"; SuiteNav.area.value = Area.ARCHIVE }) { tour = false }; return }
    if (net.magnum.ui.GuideState.open.value) { androidx.activity.compose.BackHandler { net.magnum.ui.GuideState.open.value = false }; net.magnum.ui.GuideScreen(Gold) { net.magnum.ui.GuideState.open.value = false }; return }
    net.magnum.ui.ArHooks.openCircle = { ArCircleState.open.value = true }
    MissingPacksNotice()
    LaunchedEffect(Unit) { net.magnum.core.RoseCross.load(tctx) }
    CommandPalette()
    // Overlays sit in the same state holder as the areas, each under its own key: closing one and opening it again finds the tab,
    // item, search and scroll it had (they used to start over, since nothing saved them once they left the screen).
    // "Ask about this screen": the screen is photographed as it stands (scaled to 1280 px, JPEG), then the reader opens over it
    LaunchedEffect(net.magnum.ui.AskDesk.capture.value) { val t = net.magnum.ui.AskDesk.capture.value ?: return@LaunchedEffect; net.magnum.ui.AskDesk.capture.value = null
        val img = runCatching { kotlinx.coroutines.withTimeoutOrNull(1500) { kotlinx.coroutines.suspendCancellableCoroutine<ByteArray?> { k -> val v = act.window.decorView; val b = android.graphics.Bitmap.createBitmap(v.width, v.height, android.graphics.Bitmap.Config.ARGB_8888)
            android.view.PixelCopy.request(act.window, b, { r -> k.resumeWith(Result.success(if (r == android.view.PixelCopy.SUCCESS) { val f = 1280f / maxOf(b.width, b.height); val q = if (f < 1f) android.graphics.Bitmap.createScaledBitmap(b, (b.width * f).toInt(), (b.height * f).toInt(), true) else b
                java.io.ByteArrayOutputStream().also { q.compress(android.graphics.Bitmap.CompressFormat.JPEG, 82, it) }.toByteArray() } else null)) }, android.os.Handler(android.os.Looper.getMainLooper())) } } }.getOrNull()
        net.magnum.ui.AskDesk.open.value = net.magnum.ui.AskAbout(t, "", "Explain what this screen is showing me now, what my books say about it, and how I can use it today.", img) }
    net.magnum.ui.AskDesk.open.value?.let { rq -> androidx.activity.compose.BackHandler { net.magnum.ui.AskDesk.open.value = null }; holder.SaveableStateProvider("o:ask${System.identityHashCode(rq)}") { AskAboutScreen(rq) { net.magnum.ui.AskDesk.open.value = null } }; return }
    if (ArCircleState.open.value) { androidx.activity.compose.BackHandler { ArCircleState.open.value = false }; holder.SaveableStateProvider("o:circle") { ArCircleScreen { ArCircleState.open.value = false } }; return }
    if (DataDeskState.open.value) { androidx.activity.compose.BackHandler { DataDeskState.open.value = false }; holder.SaveableStateProvider("o:desk") { DataDeskScreen { DataDeskState.open.value = false } }; return }
    net.magnum.ui.ReadingDesk.open.value?.let { rq -> androidx.activity.compose.BackHandler { net.magnum.ui.ReadingDesk.open.value = null }; holder.SaveableStateProvider("o:reader${rq.hashCode()}") { TarotReaderScreen(rq) { net.magnum.ui.ReadingDesk.open.value = null } }; return }
    if (CandleState.open.value) { androidx.activity.compose.BackHandler { CandleState.open.value = false }; holder.SaveableStateProvider("o:candle") { CandleScreen { CandleState.open.value = false } }; return }
    if (net.magnum.ui.RecentsState.open.value) { androidx.activity.compose.BackHandler { net.magnum.ui.RecentsState.open.value = false }; holder.SaveableStateProvider("o:recents") { net.magnum.ui.RecentsScreen(Gold) { net.magnum.ui.RecentsState.open.value = false } }; return }
    if (net.magnum.ui.FavState.open.value) { androidx.activity.compose.BackHandler { net.magnum.ui.FavState.open.value = false }; holder.SaveableStateProvider("o:favs") { net.magnum.ui.FavouritesScreen(Gold) { net.magnum.ui.FavState.open.value = false } }; return }
    if (net.magnum.ui.DailyPracticeState.open.value) { androidx.activity.compose.BackHandler { net.magnum.ui.DailyPracticeState.open.value = false }; holder.SaveableStateProvider("o:daily") { androidx.compose.runtime.CompositionLocalProvider(net.magnum.ui.LocalPlaceKey provides "o:daily") { net.magnum.ui.DailyPracticeScreen(Gold) { net.magnum.ui.DailyPracticeState.open.value = false } } }; return }
    if (net.magnum.ui.PsalmsState.open.value) { val close = { net.magnum.ui.PsalmsState.open.value = false; net.magnum.ui.PsalmsState.psalm.value = null }
        androidx.activity.compose.BackHandler { close() }; holder.SaveableStateProvider("o:psalms") { androidx.compose.runtime.CompositionLocalProvider(net.magnum.ui.LocalPlaceKey provides "o:psalms") {
            net.magnum.ui.PsalmsScreen(Gold, net.magnum.ui.PsalmsState.psalm.value) { close() } } }; return }
    if (net.magnum.ui.OrphicState.open.value) { val close = { net.magnum.ui.OrphicState.open.value = false }
        androidx.activity.compose.BackHandler { close() }; holder.SaveableStateProvider("o:orphic") { androidx.compose.runtime.CompositionLocalProvider(net.magnum.ui.LocalPlaceKey provides "o:orphic") {
            net.magnum.ui.OrphicPairScreen(Gold, net.magnum.ui.OrphicState.num.value, onPray = { id -> close(); SuiteNav.library("arcana://ritual/$id") }) { close() } } }; return }
    // Keep the last place on the phone, for the cold-start offer on Today
    val arcTop = net.magnum.arcana.ArcanaNav.stack.lastOrNull(); val room = ArchiveState.room.value; val tool = WorkshopState.tool.value
    LaunchedEffect(area, arcTop, room, tool) { if (area != Area.TODAY) SuiteNav.resume.value = null
        if (area == Area.TODAY && SuiteNav.resume.value != null) return@LaunchedEffect   // the kept place waits on Today until used or replaced
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching {
        val (inner, label) = when (area) { Area.GRIMOIRE -> net.magnum.arcana.ArcanaNav.place(net.magnum.core.CoreDb.get(tctx)) ?: ("" to "")
            Area.ARCHIVE -> (room ?: "") to (ARCHIVE_ROOMS.firstOrNull { it.id == room }?.title ?: "")
            Area.WORKSHOP -> (tool ?: "") to (WORKSHOP_TOOLS.firstOrNull { it.id == tool }?.title ?: ""); else -> "" to "" }
        net.magnum.core.Kept.Store(tctx).setPlace(net.magnum.core.Kept.Place(area.name, inner, area.label + if (label.isNotBlank()) " · $label" else "")) } } }
    Column(Modifier.fillMaxSize().background(Night)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            // art skin (ui ArtSkin.kt): each tab's painted or museum backdrop behind its screens; nothing drawn when off or missing
            val areaKey = area.name.lowercase()
            val artBack = net.magnum.ui.artSkinOn() && net.magnum.ui.ArtSkin.backdropFor(areaKey) != null
            if (artBack) net.magnum.ui.AreaBackdrop(areaKey)
            androidx.compose.runtime.CompositionLocalProvider(net.magnum.ui.LocalArtArea provides areaKey, net.magnum.ui.LocalArtBackdrop provides artBack) {
            holder.SaveableStateProvider(area.name) {
                // Lists in Today, the Workshop and the Archive keep their scroll on the phone under the room or tool open (Grimoire and Cosmos set their own)
                androidx.compose.runtime.CompositionLocalProvider(net.magnum.ui.LocalPlaceKey provides when (area) { Area.ARCHIVE -> "a:${room ?: "hall"}"; Area.WORKSHOP -> "w:${tool ?: "hall"}"; Area.TODAY -> "t:today"; else -> null }) {
                when (area) {
                    Area.TODAY -> TodayScreen()
                    Area.COSMOS -> net.magnum.astra.AstraApp(SuiteNav.astraRoute)
                    Area.GRIMOIRE -> net.magnum.arcana.ArcanaApp(SuiteNav.arcanaRoute)
                    Area.WORKSHOP -> WorkshopScreen(act, refresh)
                    Area.ARCHIVE -> SearchScreen(refresh)
                }
                }
            }
            }
        }
        SacredNavBar(area) { area = it }
    }
}

/** The enamel of each area's tile in the bottom bar. */
private val TILE = mapOf(Area.TODAY to androidx.compose.ui.graphics.Color(0xFF6B4A1E), Area.COSMOS to androidx.compose.ui.graphics.Color(0xFF1E4A78), Area.GRIMOIRE to androidx.compose.ui.graphics.Color(0xFF5A3A24),
    Area.WORKSHOP to androidx.compose.ui.graphics.Color(0xFF8C1F22), Area.ARCHIVE to androidx.compose.ui.graphics.Color(0xFF3F4F63))

/** The destination bar: five carved enamel tiles, each with its painted or drawn emblems over an engraved guilloche rule, the selected one gilt with a halo. */
@Composable
fun SacredNavBar(area: Area, onSelect: (Area) -> Unit) {
    val nctx = androidx.compose.ui.platform.LocalContext.current   // five real slabs: carnelian, lapis, amethyst, red jasper, malachite
    val slabs = remember { if (!net.magnum.ui.ArtSkin.switchedOn) emptyMap() else mapOf(Area.TODAY to "Sun", Area.COSMOS to "Moon", Area.GRIMOIRE to "Jupiter", Area.WORKSHOP to "Mars", Area.ARCHIVE to "Venus").mapValues { (_, n) -> runCatching { nctx.assets.open("cube/$n.webp").use { android.graphics.BitmapFactory.decodeStream(it, null, android.graphics.BitmapFactory.Options().apply { inSampleSize = 2 })!!.asImageBitmap() } }.getOrNull() } }
    Column(Modifier.fillMaxWidth().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(net.magnum.ui.Obsidian, Night))).navigationBarsPadding()) {
        net.magnum.ui.GuillocheBand(Gold, height = 6.dp)
        // the Today emblem carries a live ring: how far through the present planetary hour we are, in the hour ruler's colour
        val hour by androidx.compose.runtime.produceState<Pair<Float, androidx.compose.ui.graphics.Color>?>(null) { while (true) {
            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { runCatching { val e = net.magnum.core.AstroEngine(); val now = java.time.ZonedDateTime.now(e.place.zone)
                val h = e.currentHour(now); val tot = java.time.Duration.between(h.start, h.end).seconds.coerceAtLeast(1)
                (java.time.Duration.between(h.start, now).seconds.toFloat() / tot).coerceIn(0f, 1f) to (net.magnum.ui.PLANET_COLOR[h.ruler] ?: Gold) }.getOrNull() }
            kotlinx.coroutines.delay(60_000) } }
        Row(Modifier.fillMaxWidth().height(70.dp).padding(horizontal = 3.dp, vertical = 3.dp)) {
            Area.entries.forEach { a -> val sel = a == area
                Column(Modifier.weight(1f).fillMaxHeight().padding(horizontal = 2.dp).carvedTile(TILE.getValue(a), sel, slabs[a]).clickable { onSelect(a) }
                    .semantics { contentDescription = a.label; role = androidx.compose.ui.semantics.Role.Tab; selected = sel },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Box(contentAlignment = Alignment.Center) {   // art skin: the area's painted emblem (sun over the sea, armillary, book, pentagram, temple)
                        val icon = if (net.magnum.ui.artSkinOn()) net.magnum.ui.ArtSkin.areaIconKey(a.name.lowercase()) else null
                        if (icon != null) {
                            if (a == Area.TODAY) hour?.let { (f, hc) -> androidx.compose.foundation.Canvas(Modifier.size(40.dp)) { val w = 2.dp.toPx()
                                drawArc(hc, -90f, 360f * f, false, androidx.compose.ui.geometry.Offset(w, w), androidx.compose.ui.geometry.Size(size.width - 2 * w, size.height - 2 * w),
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(w)) } }
                            net.magnum.ui.PaintedPiece(icon, if (sel) 38.dp else 33.dp, alpha = if (sel) 1f else 0.86f)
                        } else {
                        // art skin: the area's medallion glows faintly behind its drawn emblem
                        net.magnum.ui.Medallion(net.magnum.ui.ArtSkin.manifest?.areaMedallions?.get(a.name.lowercase()) ?: "", 34.dp, alpha = if (sel) 0.5f else 0.22f)
                        NavEmblem(a, sel, if (a == Area.TODAY) hour else null) } }
                    // the whole word always shows: it is set smaller until it fits its tile, whatever text size the phone uses
                    var fit by remember(a, androidx.compose.ui.platform.LocalDensity.current.fontScale) { mutableStateOf(12f) }
                    Text(a.label, fontSize = fit.sp, color = androidx.compose.ui.graphics.Color(if (sel) 0xFFFFE9AE else 0xFFE6DFCF), fontFamily = net.magnum.ui.TitleFont, maxLines = 1, softWrap = false, letterSpacing = 0.sp,
                        onTextLayout = { r -> if (r.didOverflowWidth && fit > 6f) fit -= 0.5f })
                }
            }
        }
    }
}

/** Said once per version when a picture pack this version uses is not on the phone: without it the app falls back to older pictures, which looks like work undone. */
@Composable
fun MissingPacksNotice() {
    val ctx = androidx.compose.ui.platform.LocalContext.current; val gen = net.magnum.ui.Packs.generation.intValue
    val sp = remember { ctx.getSharedPreferences("magnum_settings", android.content.Context.MODE_PRIVATE) }; val ver = remember { runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).let { if (android.os.Build.VERSION.SDK_INT >= 28) it.longVersionCode.toInt() else @Suppress("DEPRECATION") it.versionCode } }.getOrDefault(1) }
    val missing = remember(gen) { net.magnum.ui.Packs.known(ctx).filter { it.essential && (it.missing || it.grown) } }
    var show by remember(gen) { mutableStateOf(missing.isNotEmpty() && sp.getInt("packs_notice", 0) != ver && !android.os.Build.FINGERPRINT.contains("robolectric")) }
    if (!show) return
    fun done() { sp.edit().putInt("packs_notice", ver).apply(); show = false }
    androidx.compose.material3.AlertDialog(onDismissRequest = { done() },
        title = { androidx.compose.material3.Text("Some pictures are not on this phone") },
        text = { androidx.compose.material3.Text("These picture packs belong to this version and are missing or have grown. Until they are added, the app shows older pictures in their place:\n\n" +
            missing.joinToString("\n") { "• ${it.title}: ${it.without}" } + "\n\nNothing was removed from Hyparxis. Add the pack files in Settings, under Picture packs.") },
        confirmButton = { androidx.compose.material3.TextButton({ done(); ArchiveState.room.value = "settings"; SuiteNav.area.value = Area.ARCHIVE }) { androidx.compose.material3.Text("Open Settings") } },
        dismissButton = { androidx.compose.material3.TextButton({ done() }) { androidx.compose.material3.Text("Later") } })
}
