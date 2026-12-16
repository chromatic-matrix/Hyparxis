package net.magnum.suite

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
    fun reset() { area.value = Area.TODAY; arcanaRoute.value = null; astraRoute.value = null; WorkshopState.reset(); ArchiveState.reset() }
}

/** Hyparxis (formerly Magus Suite; renamed by the owner 8 Dec 2026): the Cosmos, the Grimoire, the Workshop and the Archive in one app, opened on Today. Package id unchanged so updates keep the data. */
class SuiteActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        net.magnum.ui.AppStyle.defaultTitle = "cinzel"
        super.onCreate(savedInstanceState)
        Settings.load(this)
        // The suite starts what the three apps started: Astra's hour chimes and Magus's hour reminders and widgets.
        net.magnum.astra.Chimes.channels(this); net.magus.app.Notify.channels(this)
        if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)
        Thread { runCatching { net.magnum.astra.Chimes.arm(applicationContext) }; runCatching { net.magus.app.Notify.schedule(applicationContext) } }.start()
        openArea(intent)
        // Move the old web pages' stored data into the native stores once (copy-first; WebImport)
        if (!net.magnum.core.WebImport.done(this)) window.decorView.postDelayed({ runCatching { net.magnum.ui.WebStorageImporter.run(this) } }, 4000)
        setContent { var tick by remember { mutableIntStateOf(0) }
            MagnumTheme(Gold) { key(tick) { SuiteApp(this) { tick++ } } } }
    }
    override fun onNewIntent(intent: android.content.Intent) { super.onNewIntent(intent); openArea(intent) }
    /** Shortcuts and the Quick Settings tile pass "area" (TODAY, COSMOS, GRIMOIRE, WORKSHOP, ARCHIVE, the old SKY, LIBRARY, PRACTICE, SEARCH, or JOURNAL). */
    private fun openArea(i: android.content.Intent?) {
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
    CommandPalette()
    if (ArCircleState.open.value) { androidx.activity.compose.BackHandler { ArCircleState.open.value = false }; ArCircleScreen { ArCircleState.open.value = false }; return }
    if (DataDeskState.open.value) { androidx.activity.compose.BackHandler { DataDeskState.open.value = false }; DataDeskScreen { DataDeskState.open.value = false }; return }
    if (CandleState.open.value) { androidx.activity.compose.BackHandler { CandleState.open.value = false }; CandleScreen { CandleState.open.value = false }; return }
    if (net.magnum.ui.DailyPracticeState.open.value) { androidx.activity.compose.BackHandler { net.magnum.ui.DailyPracticeState.open.value = false }; net.magnum.ui.DailyPracticeScreen(Gold) { net.magnum.ui.DailyPracticeState.open.value = false }; return }
    Column(Modifier.fillMaxSize().background(Night)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            holder.SaveableStateProvider(area.name) {
                when (area) {
                    Area.TODAY -> TodayScreen()
                    Area.COSMOS -> net.magnum.astra.AstraApp(SuiteNav.astraRoute)
                    Area.GRIMOIRE -> net.magnum.arcana.ArcanaApp(SuiteNav.arcanaRoute)
                    Area.WORKSHOP -> WorkshopScreen(act, refresh)
                    Area.ARCHIVE -> SearchScreen(refresh)
                }
            }
        }
        SacredNavBar(area) { area = it }
    }
}

/** The destination bar: five drawn emblems over an engraved guilloche rule, the selected one gilt with a halo. */
@Composable
fun SacredNavBar(area: Area, onSelect: (Area) -> Unit) {
    Column(Modifier.fillMaxWidth().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(net.magnum.ui.Obsidian, Night))).navigationBarsPadding()) {
        net.magnum.ui.GuillocheBand(Gold, height = 6.dp)
        // the Today emblem carries a live ring: how far through the present planetary hour we are, in the hour ruler's colour
        val hour by androidx.compose.runtime.produceState<Pair<Float, androidx.compose.ui.graphics.Color>?>(null) { while (true) {
            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { runCatching { val e = net.magnum.core.AstroEngine(); val now = java.time.ZonedDateTime.now(e.place.zone)
                val h = e.currentHour(now); val tot = java.time.Duration.between(h.start, h.end).seconds.coerceAtLeast(1)
                (java.time.Duration.between(h.start, now).seconds.toFloat() / tot).coerceIn(0f, 1f) to (net.magnum.ui.PLANET_COLOR[h.ruler] ?: Gold) }.getOrNull() }
            kotlinx.coroutines.delay(60_000) } }
        Row(Modifier.fillMaxWidth().height(62.dp)) {
            Area.entries.forEach { a -> val sel = a == area
                Column(Modifier.weight(1f).fillMaxHeight().clickable { onSelect(a) }
                    .semantics { contentDescription = a.label; role = androidx.compose.ui.semantics.Role.Tab; selected = sel },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    NavEmblem(a, sel, if (a == Area.TODAY) hour else null)
                    Text(a.label, fontSize = 12.sp, color = if (sel) Gold else net.magnum.ui.Soft, fontFamily = net.magnum.ui.TitleFont, maxLines = 1)
                }
            }
        }
    }
}
