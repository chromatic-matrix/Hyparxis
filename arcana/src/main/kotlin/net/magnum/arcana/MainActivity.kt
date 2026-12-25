package net.magnum.arcana

import net.magnum.ui.FilterChip
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.animation.core.*
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.*
import net.magnum.ui.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        net.magnum.ui.AppStyle.defaultTitle = "im_fell"
        super.onCreate(savedInstanceState)
        Settings.load(this)
        route.value = intent?.data
        setContent { ArcanaApp(route) }
        Thread { PracticeWidget.render(applicationContext) }.start()
    }
    override fun onNewIntent(intent: android.content.Intent) { super.onNewIntent(intent); route.value = intent.data }
    private val route = mutableStateOf<android.net.Uri?>(null)
}

/** The ten Sephiroth in their numbers (Daath has none and no painting). */
private val SEPH_ORDER = listOf("Kether", "Chokmah", "Binah", "Chesed", "Geburah", "Tiphareth", "Netzach", "Hod", "Yesod", "Malkuth")

private val KIND_NAME = mapOf("PLA" to "Planets", "ZOD" to "Zodiac", "DEC" to "Decans", "SHM" to "Shem ha-Mephorash", "GOE" to "Goetia",
    "ARC" to "Archangels", "ANG" to "Angels of the days", "INT" to "Planetary intelligences", "SPI" to "Planetary spirits", "OLY" to "Olympic spirits",
    "NAME" to "Divine names", "SEP" to "Sephiroth", "QLI" to "Qliphoth", "HEB" to "Hebrew letters", "MAN" to "Lunar mansions")

/** Screens without arguments, by name, so the one on top can be restored after Android closes the app in the background (audit F-02). */
private val RESTORABLE: Map<String, Screen> by lazy { listOf<Screen>(Screen.T777, Screen.Hymns, Screen.TarotHome, Screen.Geo, Screen.Pents, Screen.Prefs, Screen.Kameas, Screen.TarotGallery, Screen.OpenKey, Screen.Tree, Screen.Lang, Screen.Treasure, Screen.Skinner, Screen.Goetia, Screen.Olympic, Screen.Materia, Screen.IChing, Screen.Dreams, Screen.Seals, Screen.Runes, Screen.Sigil, Screen.Library, Screen.Symbols, Screen.Media, Screen.Psalter, Screen.Concord, Screen.FullTexts, Screen.Stars, Screen.Scrying, Screen.Amulets, Screen.Daniel, Screen.Circle, Screen.Genius, Screen.Telesmatic, Screen.PsalmFind, Screen.OrphicPair, Screen.Cube, Screen.Orrery, Screen.Armillary, Screen.Study, Screen.AstroTools, Screen.Spreads, Screen.DivJournal, Screen.Audio, Screen.Recite, Screen.FourWorlds, Screen.Hekate, Screen.Meso, Screen.Spirits, Screen.Luck, Screen.Variants, Screen.Figures, Screen.Journal, Screen.AngelSquares, Screen.Talisman, Screen.SourceDiff).associateBy { it.toString() } }

sealed interface Screen {
    data object Home : Screen
    data class Kind(val kind: String) : Screen
    data class Ent(val id: String) : Screen
    data class Rit(val id: String) : Screen
    data class Book(val id: String, val title: String) : Screen
    data object T777 : Screen
    data object Hymns : Screen
    data object TarotHome : Screen
    data object Geo : Screen
    data object Pents : Screen
    data object Prefs : Screen
    data object Kameas : Screen
    data class Pent(val planet: String, val num: Int) : Screen
    data class GeoFig(val name: String) : Screen
    data class Card(val name: String, val reversed: Boolean) : Screen
    data class Booklet(val page: Int) : Screen
    data object TarotGallery : Screen
    data object OpenKey : Screen
    data object Tree : Screen
    data object Lang : Screen
    data object Treasure : Screen
    data object Skinner : Screen
    data object Goetia : Screen
    data object Olympic : Screen
    data object Materia : Screen
    data object IChing : Screen
    data object Dreams : Screen
    data object Seals : Screen
    data object Runes : Screen
    data object Sigil : Screen
    data object Library : Screen
    data object Symbols : Screen
    data object Media : Screen
    data object Psalter : Screen
    data object Concord : Screen
    data object FullTexts : Screen
    data object Stars : Screen
    data object Scrying : Screen
    data object Amulets : Screen
    data object Daniel : Screen
    data object Circle : Screen
    data object Genius : Screen
    data object Telesmatic : Screen
    data object PsalmFind : Screen
    data object OrphicPair : Screen
    /** The Psalms place opened on one psalm. */
    data class PsalmAt(val n: Int) : Screen
    data object Cube : Screen
    data object Orrery : Screen
    data object Armillary : Screen
    data object Study : Screen
    data object AstroTools : Screen
    data object Spreads : Screen
    data object DivJournal : Screen
    data object Audio : Screen
    data object Recite : Screen
    data object FourWorlds : Screen
    data object Hekate : Screen
    data object Meso : Screen
    data object Spirits : Screen
    data object Luck : Screen
    data object Variants : Screen
    data object Figures : Screen
    data object Journal : Screen
    data object AngelSquares : Screen
    data object Talisman : Screen
    data class Spirit(val n: Int) : Screen
    data class SkinnerTbl(val code: String) : Screen
    data object SourceDiff : Screen
    data class Hymn(val num: Int) : Screen
    data class T777Row(val row: String, val label: String) : Screen
    data class T777Col(val col: String) : Screen
}

@Composable
fun ArcanaApp(route: MutableState<android.net.Uri?> = mutableStateOf(null)) {
    val ctx = LocalContext.current
    val core = remember { CoreDb.get(ctx) }
    var tab by net.magnum.ui.rememberKeptInt("arc:tab", 0)            // kept on the phone too (owner, 20 Dec 2026, second pass)
    // The back stack lives for the whole run of the app, not in this composable: leaving the Grimoire for another area or an overlay
    // used to drop it, so every return started over at the hall (owner, 20 Dec 2026).
    val stack = ArcanaNav.stack
    remember { ArcanaNav.loadKept(ctx) }                 // the whole stack as it was when the app was last closed
    // written to the phone on every move, so closing the app keeps the whole back stack (owner, 20 Dec 2026, second pass)
    val stackNow = stack.toList()
    LaunchedEffect(stackNow) { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { net.magnum.core.Kept.Store(ctx).setStack("GRIMOIRE", stackNow.map(ArcanaNav::encode)) } } }
    LaunchedEffect(stackNow.lastOrNull()) { stackNow.lastOrNull()?.let { t -> kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { ArcanaNav.noteOpened(ctx, core, t) } } } }
    fun push(s: Screen) { stack.add(s); if (stack.size > 40) stack.removeRange(0, stack.size - 40) }   // back history capped at 40 screens: hundreds of pages opened in one session kept every one alive
    LaunchedEffect(ArcanaNav.req.value) { ArcanaNav.req.value?.let { push(it); ArcanaNav.req.value = null } }
    // Deep links: arcana://ritual/<id>, arcana://entity/<id>, arcana://today, arcana://rituals, arcana://library
    LaunchedEffect(route.value) {
        route.value?.let { u ->
            val id = u.pathSegments.firstOrNull()
            when (u.host) {
                "ritual" -> if (id != null && core.ritual(id) != null) { stack.clear(); push(Screen.Rit(id)) }
                "entity" -> if (id != null && core.entity(id) != null) { stack.clear(); push(Screen.Ent(id)) }
                "kind" -> if (id != null && id.uppercase() in KIND_NAME) { stack.clear(); push(Screen.Kind(id.uppercase())) }
                "today" -> { stack.clear(); tab = 0 }
                "rituals" -> { stack.clear(); tab = 1 }
                "notes" -> { stack.clear(); tab = 2 }
                "777" -> { stack.clear(); push(Screen.T777) }
                "tree" -> { stack.clear(); push(Screen.Tree) }
                "mesopotamia" -> { stack.clear(); push(Screen.Meso) }
                "spirits" -> { stack.clear(); push(Screen.Spirits) }
                "lang" -> { stack.clear(); push(Screen.Lang) }
                "tarot" -> { stack.clear(); push(Screen.TarotHome) }
                "geomancy" -> { stack.clear(); push(Screen.Geo) }
                "pentacles" -> { stack.clear(); push(Screen.Pents) }
                "kamea" -> { stack.clear(); push(Screen.Kameas) }
                "psalms" -> { stack.clear(); id?.toIntOrNull()?.takeIf { it in 1..150 }?.let { push(Screen.PsalmAt(it)) } ?: push(Screen.PsalmFind) }
                "orphic" -> { stack.clear(); push(Screen.OrphicPair) }
                "hymn" -> { stack.clear(); id?.toIntOrNull()?.let { if (core.hymn(it) != null) push(Screen.Hymn(it)) } ?: push(Screen.Hymns) }
                "library" -> { stack.clear(); tab = 3 }
                "study" -> { stack.clear(); push(Screen.Study) }
                "astrotools" -> { stack.clear(); push(Screen.AstroTools) }
                "spreads" -> { stack.clear(); push(Screen.Spreads) }
                "divjournal" -> { stack.clear(); push(Screen.DivJournal) }
                "audio" -> { stack.clear(); push(Screen.Audio) }
                "recite" -> { stack.clear(); push(Screen.Recite) }
                "armillary" -> { stack.clear(); push(Screen.Armillary) }
                "orrery" -> { stack.clear(); push(Screen.Orrery) }
            }
            route.value = null
        }
    }
    val arcAccent = remember(stack.size) { runCatching { AstroEngine().let { e -> themeAccent(e.dayRuler(Daily.planetaryDate(e, java.time.ZonedDateTime.now(Settings.current.zone)))) } }.getOrDefault(Gold) }
    // declared before any early return, so an overlay (aftercare) opening over the stack does not drop every screen's saved place
    val holder = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    MagnumTheme(arcAccent) {
        Surface(Modifier.fillMaxSize(), color = Base) {
            // Aftercare offered by the ritual player after a rite from a book that gives rest periods (DISCOVERED_FEATURES_UPDATE 2026-12-14 #7)
            if (net.magnum.ui.AftercareState.open.value) { BackHandler { net.magnum.ui.AftercareState.open.value = false }; net.magnum.ui.AftercareScreen(arcAccent) { net.magnum.ui.AftercareState.open.value = false }; return@Surface }
            val top = stack.lastOrNull()
            // Each place in the stack keeps its own saved state (scroll position, rememberSaveable values) while other screens are on top of it,
            // so Back returns to where you were, not to the top of a fresh screen.
            fun pop() { if (stack.isNotEmpty()) { val k = "${stack.lastIndex}|${stack.last()}"; stack.removeAt(stack.lastIndex); holder.removeState(k); net.magnum.core.Kept.Store(ctx).forget("g:$k|") } }
            if (top != null) {
                BackHandler { pop() }
                val back = { pop() }
                holder.SaveableStateProvider("${stack.lastIndex}|$top") {
                CompositionLocalProvider(net.magnum.ui.LocalPlaceKey provides "g:${stack.lastIndex}|$top") {
                Box(Modifier.fillMaxSize()) {
                when (top) {
                    is Screen.Kind -> KindList(core, top.kind, back) { push(Screen.Ent(it)) }
                    is Screen.Ent -> EntityPage(core, top.id, back, { push(Screen.Ent(it)) }, { push(Screen.Rit(it)) }, { push(Screen.Hymn(it)) }, onSpirit = { push(Screen.Spirit(it)) }) { id, t -> push(Screen.Book(id, t)) }
                    is Screen.Rit -> RitualDetail(core, top.id, back) { push(Screen.Rit(it)) }
                    is Screen.Book -> BookPage(core, top.id, top.title, back)
                    is Screen.Kameas -> KameaScreen(core, back)
                    is Screen.Prefs -> SettingsScreen(false, back) { Thread { PracticeWidget.render(ctx.applicationContext) }.start() }
                    is Screen.Pents -> PentacleList(core, back) { p, n -> push(Screen.Pent(p, n)) }
                    is Screen.Pent -> PentaclePage(core, top.planet, top.num, back)
                    is Screen.Geo -> GeomancyScreen(core, back) { push(Screen.GeoFig(it)) }
                    is Screen.GeoFig -> GeoFigurePage(core, top.name, back)
                    is Screen.TarotHome -> TarotHome(core, back, { push(Screen.TarotGallery) }, { push(Screen.OpenKey) }) { n, r -> push(Screen.Card(n, r)) }
                    is Screen.Olympic -> OlympicScreen(core, back)
                    is Screen.Materia -> MateriaScreen(core, back)
                    is Screen.IChing -> IChingScreen(core, back)
                    is Screen.Seals -> SealGallery(core, back)
                    is Screen.Runes -> RunesScreen(core, back)
                    is Screen.Sigil -> StatementSigilScreen(back)
                    is Screen.Library -> MyLibraryScreen(core, back)
                    is Screen.Symbols -> SymbolsScreen(back)
                    is Screen.Media -> MediaScreen(back)
                    is Screen.Concord -> ConcordanceScreen(core, back)
                    is Screen.FullTexts -> PdLibraryScreen(core, back)
                    is Screen.Stars -> BehenianScreen(Color(0xFFC9A45C), back)
                    is Screen.Scrying -> ScryingScreen(Color(0xFFC9A45C), back) { push(Screen.Rit(it)) }
                    is Screen.Daniel -> net.magnum.ui.DanielAlmanacScreen(Gold, back)
                    is Screen.Circle -> net.magnum.ui.HeptameronCircleScreen(Gold, back)
                    is Screen.Genius -> net.magnum.ui.GeniusScreen(Gold, back)
                    is Screen.Telesmatic -> net.magnum.ui.TelesmaticScreen(Gold, back)
                    is Screen.PsalmFind -> net.magnum.ui.PsalmsScreen(onBack = back)
                    is Screen.PsalmAt -> net.magnum.ui.PsalmsScreen(startPsalm = top.n, onBack = back)
                    is Screen.OrphicPair -> net.magnum.ui.OrphicPairScreen(onPray = { push(Screen.Rit(it)) }, onBack = back)
                    is Screen.Cube -> net.magnum.ui.CubeOfSpaceScreen(Gold, back)
                    is Screen.Orrery -> net.magnum.ui.Orrery3DScreen(Gold, back)
                    is Screen.Armillary -> net.magnum.ui.ArmillaryScreen(Gold, back)
                    is Screen.Study -> net.magnum.ui.StudyScreen(core, Gold, back)
                    is Screen.AstroTools -> net.magnum.ui.AstroToolsScreen(Gold, back)
                    is Screen.DivJournal -> net.magnum.ui.DivinationJournalScreen(Gold, back)
                    is Screen.Audio -> net.magnum.ui.AudioStudioScreen(Gold, back)
                    is Screen.Recite -> net.magnum.ui.RecitationScreen(Gold, back)
                    is Screen.Spreads -> SpreadsScreen(core, back, { n, r -> push(Screen.Card(n, r)) }) { push(Screen.Rit(it)) }
                    is Screen.FourWorlds -> net.magnum.ui.FourWorldsScreen(core, Gold, back)
                    is Screen.Hekate -> net.magnum.ui.HekateMonthScreen(Gold, back)
                    is Screen.Meso -> net.magnum.ui.MesopotamiaScreen(onBack = back)
                    is Screen.Spirits -> net.magnum.ui.SpiritFinderScreen(onBack = back)
                    is Screen.Luck -> net.magnum.ui.LuckScreen(Gold, back)
                    is Screen.Variants -> net.magnum.ui.VariantsScreen(Gold, back)
                    is Screen.Figures -> net.magnum.ui.FigureGalleryScreen(Gold, back)
                    is Screen.Journal -> net.magnum.ui.PracticeLogScreen(Gold, onBack = back)
                    is Screen.Amulets -> net.magnum.ui.AmuletsScreen(Color(0xFFC9A45C), back)
                    is Screen.AngelSquares -> AngelSquaresScreen(core, Color(0xFFC9A45C), back)
                    is Screen.Talisman -> TalismanScreen(Color(0xFFC9A45C), back)
                    is Screen.Psalter -> PsalterScreen(back) { n -> PsalmUses(n) }
                    is Screen.Dreams -> DreamJournal(core, appVersion(LocalContext.current), back)
                    is Screen.Goetia -> GoetiaScreen(core, back) { push(Screen.Spirit(it)) }
                    is Screen.Spirit -> GoetiaSpirit(core, top.n, back) { push(Screen.Ent(it)) }
                    is Screen.Skinner -> SkinnerScreen(core, back, { push(Screen.SkinnerTbl(it)) }) { push(Screen.SourceDiff) }
                    is Screen.SourceDiff -> SourceDiffScreen(core, back) { push(Screen.SkinnerTbl(it)) }
                    is Screen.SkinnerTbl -> SkinnerTableScreen(core, top.code, back)
                    is Screen.Treasure -> TreasureScreen(core, back)
                    is Screen.Lang -> LanguageScreen(core, back) { push(Screen.Card(it, false)) }
                    is Screen.Tree -> TreeScreen(core, back, { r, l -> push(Screen.T777Row(r, l)) }) { push(Screen.Card(it, false)) }
                    is Screen.OpenKey -> OpeningKeyScreen(core, back) { push(Screen.Card(it, false)) }
                    is Screen.TarotGallery -> TarotGallery(core, back) { push(Screen.Card(it, false)) }
                    is Screen.Card -> CardPage(core, top.name, top.reversed, back) { push(Screen.Booklet(it)) }
                    is Screen.Booklet -> BookletPage(top.page, back)
                    is Screen.Hymns -> HymnList(core, back) { push(Screen.Hymn(it)) }
                    is Screen.Hymn -> HymnPage(core, top.num, back)
                    is Screen.T777 -> Table777(core, back, { r, l -> push(Screen.T777Row(r, l)) }) { push(Screen.T777Col(it)) }
                    is Screen.T777Row -> Row777(core, top.row, top.label, back) { push(Screen.T777Col(it)) }
                    is Screen.T777Col -> Col777(core, top.col, back)
                    else -> {}
                }
                remember(top) { ArcanaNav.favOf(core, top) }?.let { (kind, label) -> Box(Modifier.align(Alignment.TopEnd).padding(top = 14.dp, end = 6.dp)) {
                    if (top is Screen.Rit) RitualStar(top.id, label) else net.magnum.ui.FavStar(kind, ArcanaNav.ref(top), label) } }
                }
                }
                }
                return@Surface
            }
            holder.SaveableStateProvider("home") {
            CompositionLocalProvider(net.magnum.ui.LocalPlaceKey provides "g:home$tab") {
            Scaffold(containerColor = Base, bottomBar = { BottomTabs(listOf("Grimoire", "Rituals", "Notes", "Library"), tab) { tab = it } }) { pad ->
                Box(Modifier.padding(pad)) {
                    when (tab) {
                        0 -> Grimoire(core, { push(Screen.Rit(it)) }, { push(Screen.Goetia) }, { push(Screen.Skinner) }, { push(Screen.Treasure) }, { push(Screen.Lang) }, { push(Screen.Tree) }, { push(Screen.T777) }, { n -> push(if (n < 0) Screen.Hymns else Screen.Hymn(n)) }, { push(Screen.TarotHome) }, { push(Screen.Geo) }, { push(Screen.Pents) }, { push(Screen.Prefs) }, { push(Screen.Kameas) }, { push(Screen.Olympic) }, { push(Screen.Materia) }, { push(Screen.IChing) }, { push(Screen.Dreams) }, { push(Screen.Seals) }, { push(Screen.Runes) }, { push(Screen.Sigil) }, { push(Screen.Library) }, { push(Screen.Symbols) }) { push(Screen.Kind(it)) }
                        1 -> RitualList(core) { push(Screen.Rit(it)) }
                        2 -> Notes(core) { id, t -> push(Screen.Book(id, t)) }
                        else -> Library(core) { id, t -> push(Screen.Book(id, t)) }
                    }
                }
            }
            }
            }
        }
    }
}

@Composable
fun Grimoire(core: CoreDb, onRitual: (String) -> Unit, onGoetia: () -> Unit, onSkinner: () -> Unit, onTreasure: () -> Unit, onLang: () -> Unit, onTree: () -> Unit, on777: () -> Unit, onHymn: (Int) -> Unit, onTarot: () -> Unit, onGeo: () -> Unit, onPents: () -> Unit, onPrefs: () -> Unit, onKameas: () -> Unit, onOlympic: () -> Unit, onMateria: () -> Unit, onIChing: () -> Unit, onDreams: () -> Unit, onSeals: () -> Unit, onRunes: () -> Unit, onSigil: () -> Unit, onLibrary: () -> Unit, onSymbols: () -> Unit, onKind: (String) -> Unit) {
    val kinds = remember { core.kinds() }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { net.magnum.ui.ChapterHero("Grimoire", "Arcana Magnum · the living grimoire · ${kinds.sumOf { it.second }} entries",
            "Ars longa, vita brevis · the art is long, life is short", net.magnum.core.DAY_RULER[java.time.LocalDate.now(net.magnum.core.Settings.current.zone).dayOfWeek] ?: "Sun") }
        item { VisualShelf(listOf(
            ShelfCard("pentacles/" + dayPlanet() + "_1.webp", "Pentacles", "Key of Solomon, 1889", onPents),
            ShelfCard("seals/" + dayPlanet() + "_seal.webp", "Planetary seals", "Agrippa's tables", onSeals),
            ShelfCard("goetia/" + "%02d".format(java.time.LocalDate.now().dayOfYear % 72 + 1) + ".webp", "Goetia", "the 72 seals", onGoetia),
            ShelfCard("olympic/" + listOf("och", "phul", "phaleg", "ophiel", "bethor", "hagith", "aratron")[java.time.LocalDate.now().dayOfWeek.value % 7] + ".webp", "Olympic spirits", "Arbatel 1575", onOlympic),
            ShelfCard(net.magnum.ui.FigureAtlas.all(LocalContext.current).firstOrNull { it.asset.isNotBlank() }?.asset ?: "pentacles/sun_1.webp", "Figure Atlas", "exact plates from your books", { ArcanaNav.req.value = Screen.Figures }))) }
        item { CrashNotice() }
        // The daily cards sit under one foldable heading, so the halls are one tap away (audit: home hierarchy)
        item { TodayFold { TodayPractice(core, onRitual); HymnOfTheDay(core, onHymn); DailyDevotions(core, onRitual, { onHymn(it) }); EmblemOfTheDay(); WheelOfYearCard() } }
        item { GrimoireHalls(listOf(
            Tile("⛤", "Seal gallery", "seals · sigils · pentacles", onSeals), Tile("ᚠ", "Runes", "Elder Futhark wheel", onRunes),
            Tile("✺", "Tree of Life", "interactive", onTree), Tile("🜍", "Symbol atlas", "planets · signs · alchemy", onSymbols),
            Tile("♄", "Magic squares", "kameas · sigils", onKameas), Tile("✡", "44 pentacles", "Mathers · Mastros", onPents),
            Tile("☿", "Olympic spirits", "Arbatel 1575", onOlympic), Tile("☉", "Goetia", "the 72 seals", onGoetia),
            Tile("♫", "Orphic hymns", "Taylor 1792", { onHymn(-1) }), Tile("✶", "Tarot", "Golden Serpent · Book T", onTarot),
            Tile("∷", "Geomancy", "Greer", onGeo), Tile("☷", "I Ching", "Skinner Y", onIChing),
            Tile("א", "Languages", "gematria · scripts", onLang), Tile("☽", "Dream journal", "your prompt", onDreams),
            Tile("✎", "Statement sigil", "letter method", onSigil), Tile("🜔", "Materia", "incense · plants", onMateria),
            Tile("▦", "Skinner tables", "Complete Magician's", onSkinner), Tile("Ⅶ", "Liber 777", "Crowley 1909", on777),
            Tile("♈\uFE0E", "Treasure-House", "Liber 963", onTreasure), Tile("📖\uFE0E", "My library", "your own books", onLibrary),
            Tile("◉", "Scrying", "Mirror · crystal · tattva door", { ArcanaNav.req.value = Screen.Scrying }), Tile("✡", "Hebrew amulets", "Swart: 212 kameot, seals, squares", { ArcanaNav.req.value = Screen.Amulets }), Tile("☾", "Daniel's almanac", "Lunar day · year · sky omens", { ArcanaNav.req.value = Screen.Daniel }), Tile("⊚", "Heptameron circle", "The circle for this hour (Barrett)", { ArcanaNav.req.value = Screen.Circle }), Tile("✶", "Talismans for your chart", "Warnock's natal test · genius name", { ArcanaNav.req.value = Screen.Genius }), Tile("☥", "Telesmatic image", "A figure from a Hebrew name (GD)", { ArcanaNav.req.value = Screen.Telesmatic }), Tile("✡\uFE0E", "Psalms", "Uses by need from five books, side by side", { ArcanaNav.req.value = Screen.PsalmFind }), Tile("♫\uFE0E", "Orphic hymns: two translations", "Taylor 1824 and Mastros, hymn by hymn", { ArcanaNav.req.value = Screen.OrphicPair }), Tile("⬛\uFE0E", "Cube of Space", "22 letters in three dimensions", { ArcanaNav.req.value = Screen.Cube }), Tile("☉\uFE0E", "Orrery in 3D", "Real planet positions, turn and travel in time", { ArcanaNav.req.value = Screen.Orrery }), Tile("✎\uFE0E", "Study", "Flashcards, curriculum and quizzes from your sources", { ArcanaNav.req.value = Screen.Study }), Tile("❂", "Daily recitations", "Litanies, psalms, names and calls with their counts; a tap counter", { ArcanaNav.req.value = Screen.Recite }), Tile("♫", "Audio studio", "Practice bells, soundscapes, your own recordings", { ArcanaNav.req.value = Screen.Audio }), Tile("☍\uFE0E", "Divination journal", "Every reading in one place; what came of it; compare", { ArcanaNav.req.value = Screen.DivJournal }), Tile("✦", "Spreads and readings", "Your books' spreads, your own, physical cards, compare", { ArcanaNav.req.value = Screen.Spreads }), Tile("♈\uFE0E", "Astrology toolkit", "Solar and lunar returns, horary, synastry", { ArcanaNav.req.value = Screen.AstroTools }), Tile("⊕\uFE0E", "Armillary sphere", "The celestial rings; the Sun on today's degree", { ArcanaNav.req.value = Screen.Armillary }), Tile("⚶\uFE0E", "The Four Worlds", "Four Trees in 3D, Liber 777 colour scales", { ArcanaNav.req.value = Screen.FourWorlds }), Tile("✶\uFE0E", "Encyclopedia of Spirits", "Illes: 1,360 spirits by need, planet, day", { ArcanaNav.req.value = Screen.Spirits }), Tile("𒀭", "Gods of Mesopotamia", "Symbols, beasts, protectors: Black and Green", { ArcanaNav.req.value = Screen.Meso }), Tile("☾\uFE0E", "Hekate's lunar month", "Phase goddess, epithet of the night, Deipnon", { ArcanaNav.req.value = Screen.Hekate }), Tile("✦\uFE0E", "Luck and games of chance", "Lucky days, Sun hours, charms, seals", { ArcanaNav.req.value = Screen.Luck }), Tile("⇄\uFE0E", "Both versions", "Verified disagreements in your books", { ArcanaNav.req.value = Screen.Variants }), Tile("◈\uFE0E", "Figure Atlas", "Exact talismans, seals and plates from your books", { ArcanaNav.req.value = Screen.Figures }), Tile("✎\uFE0E", "Practice journal", "Sessions with the sky, streaks, results", { ArcanaNav.req.value = Screen.Journal }), Tile("▦", "Angel squares", "Shadrach: 2,865 name squares", { ArcanaNav.req.value = Screen.AngelSquares }), Tile("⛤", "Talisman election", "Warnock: when to make it", { ArcanaNav.req.value = Screen.Talisman }), Tile("✶", "Fifteen stars", "Behenian: Hermes, Enoch, Thebit, Agrippa", { ArcanaNav.req.value = Screen.Stars }), Tile("📜\uFE0E", "Full texts", "Barrett · Abramelin · Hermes", { ArcanaNav.req.value = Screen.FullTexts }), Tile("⌕", "Library concordance", "where your books mention it", { ArcanaNav.req.value = Screen.Concord }), Tile("ש", "The Psalter", "150 psalms in full · magical uses", { ArcanaNav.req.value = Screen.Psalter }), Tile("▶", "Watch and listen", "your playlist, by planet", { ArcanaNav.req.value = Screen.Media }), Tile("⚙", "Settings", "themes · universe · fonts", onPrefs))) }
        item { Text("THE BOOK OF CORRESPONDENCES", Modifier.padding(start = 16.dp, top = 18.dp, bottom = 6.dp), color = Gold, fontFamily = TitleFont, fontSize = 13.sp, letterSpacing = 2.sp) }
        items(kinds) { (k, n) -> KindRow(core, k, KIND_NAME[k] ?: k, n) { onKind(k) } }
    }
}

object ArcanaNav { val req = mutableStateOf<Screen?>(null); val stack = mutableStateListOf<Screen>()
    /** The screen on top as a kept place (inner key, plain label), for "Back to where you were" on Today. */
    fun place(core: CoreDb): Pair<String, String>? = when (val t = stack.lastOrNull()) { null -> null
        is Screen.Rit -> "ritual/${t.id}" to (core.ritual(t.id)?.name ?: "a rite")
        else -> t.toString().takeIf { RESTORABLE.containsKey(it) }?.let { it to it.replace(Regex("(?<=[a-z0-9])(?=[A-Z0-9])"), " ").lowercase().replaceFirstChar { c -> c.uppercase() } } }
    fun restore(inner: String) { (if (inner.startsWith("ritual/")) Screen.Rit(inner.removePrefix("ritual/")) else RESTORABLE[inner])?.let { if (stack.lastOrNull() != it) req.value = it } }

    /** A screen as plain strings for the phone (name, then fields), and back; null for a name no longer known. */
    fun encode(s: Screen): List<String> = when (s) {
        is Screen.Kind -> listOf("Kind", s.kind); is Screen.Ent -> listOf("Ent", s.id); is Screen.Rit -> listOf("Rit", s.id)
        is Screen.Book -> listOf("Book", s.id, s.title); is Screen.Pent -> listOf("Pent", s.planet, s.num.toString()); is Screen.GeoFig -> listOf("GeoFig", s.name)
        is Screen.Card -> listOf("Card", s.name, s.reversed.toString()); is Screen.Booklet -> listOf("Booklet", s.page.toString()); is Screen.Spirit -> listOf("Spirit", s.n.toString())
        is Screen.SkinnerTbl -> listOf("SkinnerTbl", s.code); is Screen.Hymn -> listOf("Hymn", s.num.toString()); is Screen.PsalmAt -> listOf("PsalmAt", s.n.toString())
        is Screen.T777Row -> listOf("T777Row", s.row, s.label); is Screen.T777Col -> listOf("T777Col", s.col)
        else -> listOf(s.toString())
    }
    fun decode(l: List<String>): Screen? = runCatching { when (l[0]) {
        "Kind" -> Screen.Kind(l[1]); "Ent" -> Screen.Ent(l[1]); "Rit" -> Screen.Rit(l[1]); "Book" -> Screen.Book(l[1], l[2]); "Pent" -> Screen.Pent(l[1], l[2].toInt())
        "GeoFig" -> Screen.GeoFig(l[1]); "Card" -> Screen.Card(l[1], l[2].toBoolean()); "Booklet" -> Screen.Booklet(l[1].toInt()); "Spirit" -> Screen.Spirit(l[1].toInt())
        "SkinnerTbl" -> Screen.SkinnerTbl(l[1]); "Hymn" -> Screen.Hymn(l[1].toInt()); "PsalmAt" -> Screen.PsalmAt(l[1].toInt()); "T777Row" -> Screen.T777Row(l[1], l[2]); "T777Col" -> Screen.T777Col(l[1])
        "Home" -> Screen.Home
        else -> RESTORABLE[l[0]]
    } }.getOrNull()
    /** The route that reopens one screen, for Recently opened and Favourites ("g:" then the screen as JSON). */
    fun ref(s: Screen): String = "g:" + net.magnum.core.Kept.stackJson(listOf(encode(s)))
    fun ofRef(ref: String): Screen? = if (!ref.startsWith("g:")) null else net.magnum.core.Kept.stackOf(ref.removePrefix("g:")).firstOrNull()?.let(::decode)

    private var loaded = false
    /** Once a run: the whole back stack kept from the last run, under whatever was opened before it (a route, "Back to where you were"). */
    fun loadKept(ctx: android.content.Context) { if (loaded) return; loaded = true
        val kept = runCatching { net.magnum.core.Kept.Store(ctx).stack("GRIMOIRE").mapNotNull(::decode) }.getOrDefault(emptyList())
        if (kept.isNotEmpty()) { val now = stack.toList(); stack.clear(); stack.addAll(kept.takeLast(40)); now.forEach { if (stack.lastOrNull() != it) stack.add(it) } } }
    /** Tests: the next ArcanaApp starts clean. */
    fun forget() { stack.clear(); loaded = true }

    /** The kind of favourite and its label for screens that can be starred; null for the rest. */
    fun favOf(core: CoreDb, s: Screen): Pair<String, String>? = when (s) {
        is Screen.Rit -> "ritual" to (core.ritual(s.id)?.name ?: s.id)
        is Screen.Ent -> (core.entity(s.id)?.let { (if (it.kind.contains("SPIRIT", true) || it.kind.contains("ANGEL", true) || it.kind.contains("DEMON", true)) "spirit" else "corr") to it.name }) ?: ("corr" to s.id)
        is Screen.Spirit -> "spirit" to (runCatching { core.goetia().firstOrNull { it[0] == s.n.toString() }?.get(1) }.getOrNull() ?: "Goetia spirit ${s.n}")
        is Screen.Card -> "card" to s.name
        is Screen.Book -> "book" to s.title
        is Screen.T777Row -> "corr" to "777: ${s.label}"
        is Screen.Hymn -> "prayer" to (runCatching { core.hymn(s.num)?.get(1) }.getOrNull()?.let { "Hymn ${s.num}: $it" } ?: "Hymn ${s.num}")
        else -> null
    }
    /** Notes a page in Recently opened (rituals, prayers, books, cards, spirits, correspondences). */
    fun noteOpened(ctx: android.content.Context, core: CoreDb, s: Screen) {
        favOf(core, s)?.let { (kind, label) -> net.magnum.ui.RecentsState.opened(ctx, kind, ref(s), label) }
    }
}

/** The ritual star on a rite's page: the same star as in the ritual library (one store, RitualBrowserState). */
@Composable
private fun RitualStar(id: String, label: String) {
    val ctx = LocalContext.current
    val st = net.magnum.ui.RitualBrowserState
    remember { st.load(ctx) }
    val on = id in st.favourites
    IconButton({ st.toggleFavourite(ctx, id); net.magnum.ui.FavState.tick.intValue++ }, Modifier.semantics { contentDescription = if (on) "Remove $label from favourites" else "Add $label to favourites" }) {
        Text(if (on) "★" else "☆", color = if (on) Gold else net.magnum.ui.Dim, fontSize = 22.sp) }
}

data class ShelfCard(val image: String, val title: String, val sub: String, val go: () -> Unit)
/** The planet ruling today's weekday (lower-case asset key). */
fun dayPlanet(): String = listOf("moon", "mars", "mercury", "jupiter", "venus", "saturn", "sun")[java.time.LocalDate.now().dayOfWeek.value - 1]

/** A horizontal shelf of large image cards from the real plates (today's planet where it applies), softly lit. */
@Composable
fun VisualShelf(cards: List<ShelfCard>) {
    val ctx = LocalContext.current
    val anim = net.magnum.core.Settings.effects == "full"
    val pulse by rememberInfiniteTransition(label = "shelf").animateFloat(0.35f, 0.85f, infiniteRepeatable(tween(2600), RepeatMode.Reverse), label = "glow")
    val glow = if (anim) pulse else 0.7f; val metal = net.magnum.ui.artSkinOn()   // the seals cut in gold
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 6.dp)) {
        cards.forEach { c ->
            val bmp = net.magnum.ui.rememberAssetBitmap(c.image, 2).value
            Box(Modifier.padding(end = 10.dp).size(150.dp, 196.dp).clip(RoundedCornerShape(18.dp))
                .background(if (metal) Brush.linearGradient(listOf(Color(0xFFFFE7A6), Color(0xFFD9A94E), Color(0xFFB37D2C), Color(0xFFE9C173))) else Brush.verticalGradient(listOf(Color(0xFFF6F1E4), Color(0xFFE4D8B8))))
                .border(1.5.dp, Brush.sweepGradient(listOf(Gold.copy(alpha = glow), Color(0x66FFFFFF), Gold.copy(alpha = glow * 0.6f))), RoundedCornerShape(18.dp))
                .clickable(onClick = c.go).semantics { contentDescription = c.title }) {
                if (bmp != null) { val at = Modifier.fillMaxSize().padding(14.dp, 12.dp, 14.dp, 52.dp); if (metal) net.magnum.ui.EngravedFigure(bmp, at) else androidx.compose.foundation.Image(bmp, null, at) }
                Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xE6120E22), Color(0xFF120E22)))).padding(10.dp)) {
                    Text(c.title, fontFamily = TitleFont, fontSize = 14.sp, color = Gold, maxLines = 1); Text(c.sub, fontSize = 12.sp, color = Color(0xFFD9D2C0), maxLines = 1)
                }
            }
        }
    }
}

data class Tile(val glyph: String, val title: String, val sub: String, val go: () -> Unit)

/** Grimoire contents as a grid of glass tiles (two per row), each with its emblem. */
@Composable
fun GrimoireTiles(tiles: List<Tile>) {
    // art skin (ui ArtSkin.kt): picture tiles, each with a work chosen for the tool (same titles, lines and actions)
    if (net.magnum.ui.artSkinOn()) { Column(Modifier.padding(horizontal = 5.dp, vertical = 4.dp)) {
        tiles.chunked(2).forEach { row -> Row {
            row.forEach { t -> val w = net.magnum.ui.ArtSkin.toolWork(t.title, "grimoire")
                if (w != null) net.magnum.ui.ArtTile(w.key, t.title, t.sub, t.go, Modifier.weight(1f), t.glyph.replace("\uFE0E", ""), height = 150.dp)
                else Spacer(Modifier.weight(1f)) }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        } } }; return }
    Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        tiles.chunked(2).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { t -> Row(Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                .background(Brush.verticalGradient(listOf(Color(0x2EFFFFFF), Color(0x0DFFFFFF))))
                .border(1.dp, Brush.sweepGradient(listOf(Gold.copy(alpha = .7f), Color(0x55FFFFFF), Gold.copy(alpha = .4f))), RoundedCornerShape(16.dp))
                .tileCorners(Gold.copy(alpha = 0.75f))
                .clickable(onClick = t.go).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.foundation.Canvas(Modifier.size(42.dp)) { sigilMedallion(5 + (t.title.hashCode() and 0x7fffffff) % 8, t.glyph.replace("\uFE0E", ""), Gold) }
                Column(Modifier.padding(start = 10.dp)) { Text(t.title, fontFamily = TitleFont, fontSize = 14.sp, lineHeight = 16.sp, color = Ink, maxLines = 2); Text(t.sub, fontSize = 12.sp, lineHeight = 13.sp, color = Dim, maxLines = 2) }
            } }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        } }
    }
}

/** Engraved corner marks on a tile: a short bracket in each corner, like the fittings of a bound book. */
private fun Modifier.tileCorners(c: Color): Modifier = this.drawWithContent {
    drawContent()
    val i = 5.dp.toPx(); val l = 9.dp.toPx(); val w = size.width; val h = size.height; val st = 1.4f
    fun mark(x: Float, y: Float, dx: Float, dy: Float) { drawLine(c, androidx.compose.ui.geometry.Offset(x, y), androidx.compose.ui.geometry.Offset(x + dx * l, y), st); drawLine(c, androidx.compose.ui.geometry.Offset(x, y), androidx.compose.ui.geometry.Offset(x, y + dy * l), st) }
    mark(i, i, 1f, 1f); mark(w - i, i, -1f, 1f); mark(i, h - i, 1f, -1f); mark(w - i, h - i, -1f, -1f)
}

private val KIND_EMBLEM = mapOf("PLA" to "☉", "ZOD" to "♈\uFE0E", "DEC" to "Ⅲ", "SHM" to "72", "GOE" to "⛧", "ARC" to "✠", "ANG" to "☩", "INT" to "✧",
    "SPI" to "✦", "OLY" to "☿", "NAME" to "יהוה", "SEP" to "✺", "QLI" to "☾", "HEB" to "א", "MAN" to "☽")

/** What each emblem's lettering says, in English (the emblems are decorative; this is their meaning). */
private val KIND_GLOSS = mapOf("ARC" to "Emblem: אל, El, “God”, the ending of the archangels' names", "INT" to "Emblem: שכל, Sekhel, “intelligence”",
    "SPI" to "Emblem: רוח, Ruach, “spirit”", "SHM" to "Emblem: שם, Shem, “the Name”", "NAME" to "Emblem: יהוה, the Tetragrammaton",
    "HEB" to "Emblem: א, Aleph, the first letter", "DEC" to "Emblem: the 36 decans round the zodiac", "MAN" to "Emblem: the Moon's 28 stations",
    "GOE" to "Emblem: the triangle and circle of the Goetia", "SEP" to "Emblem: the Tree of Life", "QLI" to "Emblem: the Tree reversed",
    "ANG" to "Emblem: the seven planets round a cross", "PLA" to "Emblem: the seven planets", "ZOD" to "Emblem: the twelve signs", "OLY" to "Emblem: the seven-pointed star and the Sun")

/** Each kind's metal: the planets' gold, the angels' silver-blue, the Goetia's bronze, the mansions' moon-silver, and so on. */
private val KIND_TINT = mapOf("PLA" to Color(0xFFD4AF37), "ZOD" to Color(0xFFD9B45A), "DEC" to Color(0xFFC9A45C), "SHM" to Color(0xFFE8D08A), "GOE" to Color(0xFFB0703A),
    "ARC" to Color(0xFFB9C8E8), "ANG" to Color(0xFFA9C0E0), "INT" to Color(0xFF9FD4B0), "SPI" to Color(0xFFC08AC8), "OLY" to Color(0xFFE0C070),
    "NAME" to Color(0xFFF2D27A), "SEP" to Color(0xFFE8D08A), "QLI" to Color(0xFF9A4A5A), "HEB" to Color(0xFFD9C08A), "MAN" to Color(0xFFC8D2E6))

@Composable
fun KindRow(core: CoreDb, k: String, name: String, n: Int, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).clip(RoundedCornerShape(16.dp))
        .background(Brush.horizontalGradient(listOf(Color(0x24FFFFFF), Color.Transparent)))
        .border(1.dp, Brush.horizontalGradient(listOf(Gold.copy(alpha = .5f), Color.Transparent)), RoundedCornerShape(16.dp))
        .clickable(onClick = onClick).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
        KindEmblem(k, 50.dp, KIND_TINT[k] ?: Gold)
        Column(Modifier.weight(1f).padding(start = 14.dp)) { Text(name, fontSize = 17.sp, fontFamily = TitleFont, color = Ink)
            KIND_GLOSS[k]?.let { Text(it, fontSize = 12.sp, color = Dim, maxLines = 2) } }
        Text("$n", color = Gold, fontSize = 16.sp)
    }
}

@Composable
fun KindList(core: CoreDb, kind: String, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val list = remember(kind) { core.entitiesInOrder(kind) }
    val faces = remember(kind) { core.dossierFaces(kind) }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar(KIND_NAME[kind] ?: kind, "${list.size} entries · seals, correspondences, prayers", onBack = onBack) }
        if (kind == "NAME") item { Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            // Rosarium Planetarum: the seven names as the sides of a heptagon, their Theban forms as the heptagram within
            Box(Modifier.size(380.dp), contentAlignment = Alignment.Center) {
                val cal = rememberCalligraphy(); val th = remember { cal.theban(Color.White) }
                val ring = net.magnum.ui.rememberRingDragon(null)
                androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) { if (!paintedDragon(ring, center, size.minDimension * 0.455f)) dracoOuroboros(center, size.minDimension * 0.455f, size.minDimension * 0.075f, null, th) }
                RosariumPlanetarum(300.dp) { p -> list.firstOrNull { e -> faces[e.id]?.second == p }?.let { onOpen(it.id) } } }
            if (net.magnum.ui.rememberRingDragon(null) == null) Text(Draco.CAPTION, color = Soft, fontSize = 12.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(horizontal = 18.dp))
            Text("What it says: the sides, in Hebrew, are the seven divine names (Saturn " + listOf("Saturn", "Jupiter", "Mars", "Sun", "Venus", "Mercury", "Moon").joinToString("; ") { p -> (if (p == "Saturn") "" else "$p ") + "“${SacredNames.ENGLISH[p]}”" } +
                "); the star inside repeats them in Theban letters; the centre is יהוה, the Name; the outer ring, in Theban, reads Astra inclinant, non necessitant: the stars incline, they do not compel.",
                color = Soft, fontSize = 12.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(horizontal = 18.dp))
            Text(SacredNames.SOURCE, color = Dim, fontSize = 12.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)) } }
        items(list) { e -> EntryRow(e, core, faces[e.id]) { onOpen(e.id) } }
    }
}

@Composable
fun EntityPage(core: CoreDb, id: String, onBack: () -> Unit, onEntity: (String) -> Unit, onRitual: (String) -> Unit = {}, onHymn: (Int) -> Unit = {}, onSpirit: (Int) -> Unit = {}, onBook: (String, String) -> Unit) {
    val e = remember(id) { core.entity(id) } ?: return
    val dossier = remember(id) { core.dossier(id) }
    val attrs = remember(id) { core.attrs(id) }
    val links = remember(id) { core.links(id) }
    val books = remember(id) { core.mentions(id) }
    val notes = remember(id) { core.mined("\"${e.name}\"", null, 12).ifEmpty { core.mined("\"${e.name} ", null, 12) } }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar(e.name, "${KIND_NAME[e.kind] ?: e.kind} · layer ${e.layer}", onBack = onBack) }
        item { EntryHero(e, core, dossier) }
        // art skin: the painted faces of a decan (Picatrix and Agrippa side by side) and Agrippa's painted images of a planet
        if (e.kind == "DEC") item { DecanPaintings(e.name.substringBefore(' '), when (e.name.substringAfter(' ').trim()) { "II", "2" -> 2; "III", "3" -> 3; else -> 1 }) }
        if (e.kind == "PLA") item { PlanetPaintings(e.name) }
        // the images of a lunar mansion (Picatrix, Agrippa, Jackson side by side) and the magical image of a Sephirah, painted
        if (e.kind == "MAN") e.name.substringBefore(' ').toIntOrNull()?.takeIf { it in 1..28 }?.let { n -> item { net.magnum.ui.MansionPaintings(n) } }
        if (e.kind == "SEP") SEPH_ORDER.indexOf(e.name.trim()).takeIf { it >= 0 }?.let { i -> item { net.magnum.ui.SephirahPainting(i + 1) } }
        // The 144 (Moone): the Shem angel's seal and psalm verse with its Goetia pair, or the spirit's enn with its Shem pair
        item { val ctx = androidx.compose.ui.platform.LocalContext.current
            when (e.kind) {
                "SHM" -> e.name.substringBefore(' ').toIntOrNull()?.let { n -> net.magnum.ui.The144.byNumber(ctx, n) }?.let { p -> net.magnum.ui.The144Section(p, true, Color(0xFFE8D08A)) { onSpirit(p.n) } }
                "GOE" -> (core.goetia().firstOrNull { it[1].substringBefore(",").trim().equals(e.name.trim(), true) }?.get(0)?.toIntOrNull()?.let { net.magnum.ui.The144.byNumber(ctx, it) }
                    ?: net.magnum.ui.The144.byGoetiaName(ctx, e.name))?.let { p -> net.magnum.ui.The144Section(p, false, Color(0xFFC9A45C)) { shemEntityId(core, p.n)?.let(onEntity) } }
                else -> {}
            } }
        if (e.kind in listOf("PLA", "ANG", "ARC")) dossier.firstOrNull { it.section == "Planet" }?.value.let { p -> (p ?: e.name.takeIf { e.kind == "PLA" })?.let { item { HeptameronCard(it) } } }
        item { DossierSections(dossier, onRitual, onHymn) }
        item { val sq = remember(id) { core.squares(e.name.substringBefore(" (").trim()) }
            if (sq.isNotEmpty()) Section("Name squares (Shadrach)", Color(0xFFC9A45C)) { SquarePicker(sq, Color(0xFFC9A45C)); Text("Value ${sq.first().value}; Occult Encyclopedia of Magic Squares, numbers as printed and re-checked.", fontSize = 12.sp, color = Dim) } }
        item { LibraryMentions(core, e.name.substringBefore(" (").trim()) }
        dossier.firstOrNull { it.section == "Planet" }?.value.let { p -> (p ?: e.name.takeIf { e.kind == "PLA" })?.let { pl ->
            val kinds = when (e.kind) { "PLA" -> null; "OLY" -> setOf("olympic"); "INT" -> setOf("intelligence"); "ARC", "ANG" -> setOf("prayer", "archangel", "heptameron", "angels"); "SEP" -> setOf("tree", "angels"); else -> setOf("hymn", "tree") }
            item { PlanetMedia(pl, kinds) } } }
        if (attrs.isNotEmpty()) item { Section("Attributes") { attrs.forEach { (k, v) -> KV(k.replace('_', ' '), v) } } }
        if (links.isNotEmpty()) item {
            Section("Connections (correspondence ≠ identity)") {
                SigilChips(links.map { l -> Triple("${l.rel.replace('_', ' ')} · ${l.other.name}", if (l.outgoing) "→" else "←") { onEntity(l.other.id) } })
            }
        }
        if (notes.isNotEmpty()) item {
            Section("Mined from your books") { notes.forEach { n -> NoteRow(n) { onBook(n.archiveId, n.book) } } }
        }
        if (books.isNotEmpty()) item {
            Section("In your library") {
                books.forEach { b -> EnamelCard(b.title, "Pages " + b.pages.joinToString(", ") + " · ${b.hits} mentions", Gold, emblem = { ToolEmblem(8, Gold, 38.dp, "❦") }) { onBook(b.archiveId, b.title) } }
            }
        }
    }
}

@Composable
fun Library(core: CoreDb, onBook: (String, String) -> Unit) {
    var q by rememberSaveable { mutableStateOf("") }
    val list = remember(q) { core.sources(q) }
    Column {
        TopBar("Library", "Your uploaded books, by value")
        OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp), label = { Text("Search title, author, subject") }, singleLine = true, trailingIcon = { net.magnum.ui.ClearButton(q) { q = "" } })
        LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
            items(list) { (id, t, cat) ->
                Column(Modifier.fillMaxWidth().clickable { onBook(id, t) }.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text(t, fontSize = 15.sp); Text("$cat · $id", color = Dim, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun BookPage(core: CoreDb, id: String, title: String, onBack: () -> Unit) {
    val ol = remember(id) { core.outline(id) }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar(title, id, onBack = onBack) }
        if (ol.isEmpty()) item { Text("No outline yet (book cards cover the top 500).", Modifier.padding(16.dp)) }
        items(ol) { (t, p) -> Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) { Text(t, Modifier.weight(1f), fontSize = 14.sp); Text(p?.toString() ?: "", color = Gold) } }
    }
}


/** The practice of the day: source-linked, opens the guided ritual, and can be marked done (saved in this app's journal). */
@Composable
fun TodayPractice(core: CoreDb, onRitual: (String) -> Unit) {
    val ctx = LocalContext.current
    val udb = remember { UserDb(ctx) }
    var codex by remember { mutableStateOf<Codex?>(null) }
    LaunchedEffect(Unit) { codex = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
        runCatching { CodexBuilder.build(AstroEngine(), core, java.time.ZonedDateTime.now(Settings.current.zone)) }.getOrNull() } }
    val c = codex
    Section("Practice of the day") {
        if (c == null) { Text("Calculating…"); return@Section }
        val p = remember(c.date) { c.practiceRef(core) }
        if (p == null) { Text("No practice selected."); return@Section }
        val day = c.date.toString()
        var done by remember { mutableStateOf(udb.list().filter { it.kind == "Practice" && it.title == p.title }) }
        Text(p.title, fontSize = 17.sp, color = Gold)
        Text("Day of ${c.dayRuler} · ${c.currentHour.ruler} hour · Moon ${c.moon.phaseName.lowercase()} in ${c.moon.sign}${if (c.moon.voidNow) " · void of course" else ""}", fontSize = 13.sp)
        Text("Source: ${p.sourceId ?: "not recorded"} · ${p.completeness}", fontSize = 12.sp, color = Dim)
        Row {
            TextButton(onClick = { onRitual(p.practiceId) }) { Text("Begin") }
            if (done.any { it.at.startsWith(day) }) Text("✓ Done today", Modifier.padding(12.dp), color = Gold)
            else TextButton(onClick = {
                udb.add(LedgerEntry(0, "$day ${c.now.toLocalTime().toString().take(5)}", "Practice", p.title, p.practiceId,
                    "Day ${c.dayRuler}; hour ${c.currentHour.ruler}; Moon ${c.moon.phaseName} ${c.moon.illuminatedPercent}% in ${c.moon.sign}${if (c.moon.voidNow) "; void" else ""}", "", ""))
                done = udb.list().filter { it.kind == "Practice" && it.title == p.title }
            }) { Text("Mark done") }
        }
        if (done.isNotEmpty()) Text("Done ${done.size} time${if (done.size == 1) "" else "s"}; last ${done.first().at}", fontSize = 12.sp, color = Dim)
    }
}


@Composable
fun NoteRow(n: MinedNote, onBook: () -> Unit) {
    val (head, lines, page) = remember(n) { runCatching { n.parts() }.getOrDefault(Triple(n.body, emptyList(), "")) }
    Column(Modifier.fillMaxWidth().clickable { onBook() }.padding(vertical = 6.dp)) {
        Text(head, fontSize = 14.sp)
        lines.take(8).forEach { Text(it, fontSize = 12.sp, color = net.magnum.ui.Soft) }
        Text("${n.section.replace('_', ' ')} · ${n.book}${if (page.isNotBlank()) " · p. $page" else ""}", fontSize = 12.sp, color = Gold)
    }
}

/** Search everything deep-mined from the books: every note names its book and page. */
@Composable
fun Notes(core: CoreDb, onBook: (String, String) -> Unit) {
    val sections = remember { core.minedSections() }
    var q by rememberSaveable { mutableStateOf("") }
    var sec by remember { mutableStateOf<String?>(null) }
    val hits = remember(q, sec) { if (q.length < 2 && sec == null) emptyList() else core.mined(q, sec, 150) }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Notes from your books", "${sections.sumOf { it.second }} mined notes, each with book and page") }
        item {
            OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp), label = { Text("Search: Jupiter, frankincense, Hekate, waxing…") }, singleLine = true, trailingIcon = { net.magnum.ui.ClearButton(q) { q = "" } })
            androidx.compose.foundation.lazy.LazyRow(Modifier.padding(horizontal = 8.dp)) {
                items(sections) { (s, n) -> FilterChip(sec == s, { sec = if (sec == s) null else s }, { Text("${s.replace('_', ' ')} $n", fontSize = 12.sp) }, Modifier.padding(2.dp)) }
            }
            Text("Paraphrased notes from in-copyright books; wording from public-domain texts may be verbatim. A correspondence is one source's claim, not an identity.",
                Modifier.padding(horizontal = 14.dp, vertical = 4.dp), fontSize = 12.sp, color = Dim)
        }
        if (hits.isEmpty()) item { Text(if (q.length < 2 && sec == null) "Type at least two letters or pick a kind." else "Nothing found.", Modifier.padding(16.dp)) }
        items(hits) { n -> Box(Modifier.padding(horizontal = 14.dp)) { NoteRow(n) { onBook(n.archiveId, n.book) } }; HorizontalDivider(color = Color(0x22FFFFFF)) }
    }
}


private const val NOTE_777 = "Liber 777, 1909 first edition (public domain), read from your PDF. Hebrew was decoded from the PDF's font and is marked for checking against the page. A shared row is a correspondence, not an identity."

/** Liber 777: pick a Key Scale row, or search every cell. */
@Composable
fun Table777(core: CoreDb, onBack: () -> Unit, onRow: (String, String) -> Unit, onCol: (String) -> Unit) {
    val rows = remember { core.t777Rows() }
    var q by rememberSaveable { mutableStateOf("") }
    val hits = remember(q) { if (q.length < 2) emptyList() else core.t777Search(q) }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Liber 777", "${rows.size} rows of the Key Scale", onBack = onBack) }
        item {
            OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp), label = { Text("Search cells: Mars, ruby, Horus, almond…") }, singleLine = true, trailingIcon = { net.magnum.ui.ClearButton(q) { q = "" } })
            Text(NOTE_777, Modifier.padding(horizontal = 14.dp, vertical = 4.dp), fontSize = 12.sp, color = Dim)
        }
        if (q.length >= 2) {
            if (hits.isEmpty()) item { Text("Nothing found.", Modifier.padding(16.dp)) }
            items(hits) { h ->
                Column(Modifier.fillMaxWidth().clickable { onRow(h[4], h[0]) }.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text(h[3], fontSize = 14.sp); Text("${h[0]} · Col. ${h[1]} ${h[2]}", fontSize = 12.sp, color = Gold)
                }
            }
        } else items(rows) { (k, label) ->
            Text(label, Modifier.fillMaxWidth().clickable { onRow(k, label) }.padding(horizontal = 16.dp, vertical = 12.dp), fontSize = 15.sp)
        }
    }
}

/** One Key Scale row across all its columns. Tap a column to read it down every row. */
@Composable
fun Row777(core: CoreDb, row: String, label: String, onBack: () -> Unit, onCol: (String) -> Unit) {
    val cells = remember(row) { core.t777Row(row) }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar(label, "${cells.size} columns · tap a column to compare rows", onBack = onBack) }
        items(cells) { c ->
            Column(Modifier.fillMaxWidth().clickable { onCol(c[0]) }.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text("Col. ${c[0]} · ${c[1]}", fontSize = 12.sp, color = Gold)
                Text(c[2], fontSize = 15.sp)
                Text("p. ${c[3]}${if (c[4].isNotBlank()) " · ⚠ " + c[4] else ""}", fontSize = 12.sp, color = net.magnum.ui.Dim)
            }
        }
        item { Text(NOTE_777, Modifier.padding(14.dp), fontSize = 12.sp, color = Dim) }
    }
}

/** One column read down the Key Scale. */
@Composable
fun Col777(core: CoreDb, col: String, onBack: () -> Unit) {
    val cells = remember(col) { core.t777Col(col) }
    val title = remember(col) { core.t777ColTitle(col) }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Col. $col", title, onBack = onBack) }
        items(cells) { c ->
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                Text(c[0], fontSize = 12.sp, color = Gold)
                Text(c[1], fontSize = 15.sp)
                if (c[3].isNotBlank()) Text("⚠ " + c[3], fontSize = 12.sp, color = net.magnum.ui.Dim)
            }
        }
    }
}


private const val NOTE_HYMNS = "Hymn text: Thomas Taylor's translation (1792, public domain), as printed in your copy of Dunn's The Orphic Hymns. Numbering, purposes and the incense notes from Dunn (2018) are paraphrased. Hymn of the day uses Dunn's Sephirothic table (p. 49)."

/** Hymn for the ruler of the current planetary day (Dunn p. 49), with its incense and the full Taylor text one tap away. */
@Composable
fun HymnOfTheDay(core: CoreDb, onHymn: (Int) -> Unit) {
    val eng = remember { AstroEngine() }
    val ruler = remember { eng.dayRuler(Daily.planetaryDate(eng, java.time.ZonedDateTime.now(eng.place.zone))) }
    val h = remember(ruler) { core.hymnForPlanet(ruler) } ?: return
    Section("Orphic hymn for the day of $ruler") {
        Text("${h[0]}. ${h[1]}", fontSize = 17.sp, color = Gold)
        Text("Incense: ${h[3].ifBlank { "none stated" }} (Dunn) · ${h[4].removePrefix("The ").ifBlank { "none given" }} (Taylor)", fontSize = 12.sp, color = net.magnum.ui.Soft)
        Text("Dunn's table pairs this hymn with $ruler (p. ${h[10]}). A pairing is a correspondence, not an identity.", fontSize = 12.sp, color = Dim)
        Row { TextButton(onClick = { onHymn(h[0].toInt()) }) { Text("Read the hymn") }; TextButton(onClick = { onHymn(-1) }) { Text("All hymns") } }
    }
}

@Composable
fun HymnList(core: CoreDb, onBack: () -> Unit, onOpen: (Int) -> Unit) {
    val all = remember { core.hymns() }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Orphic Hymns", "${all.size} hymns · Dunn numbering", onBack = onBack) }
        item { TextButton({ ArcanaNav.req.value = Screen.OrphicPair }, Modifier.padding(horizontal = 8.dp)) { Text("Two translations side by side: Taylor 1824 and Mastros ›") } }
        items(all) { h ->
            Column(Modifier.fillMaxWidth().clickable { onOpen(h[0].toInt()) }.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text("${h[0]}. ${h[1]}${if (h[9].isNotBlank()) "  ·  ${GLYPH[h[9]] ?: ""} ${h[9]}" else ""}", fontSize = 15.sp)
                Text("Incense: ${h[3].ifBlank { "none stated" }}${if (h[6].isBlank()) " · no Taylor text" else ""}", fontSize = 12.sp, color = Dim)
            }
        }
        item { Text(NOTE_HYMNS, Modifier.padding(14.dp), fontSize = 12.sp, color = Dim) }
    }
}

@Composable
fun HymnPage(core: CoreDb, num: Int, onBack: () -> Unit) {
    val h = remember(num) { core.hymn(num) } ?: return
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("${h[0]}. ${h[1]}", h[5].ifBlank { "Orphic hymn" }, onBack = onBack) }
        item { net.magnum.ui.OrphicHymnPainting(h[0].toIntOrNull()) }   // art skin: the shrine painted from this hymn's epithets (Taylor)
        item {
            Section("Use") {
                Text(h[2], fontSize = 13.sp)
                KV("Incense (Dunn)", h[3].ifBlank { "none stated" }); KV("Incense (Taylor)", h[4].ifBlank { "none given" })
                if (h[9].isNotBlank()) KV("Planet (Dunn p. ${h[10]})", h[9])
                KV("Pages in your copy", h[8])
            }
        }
        item {
            Section("Hymn · Thomas Taylor, 1792") {
                if (h[6].isBlank()) Text("Taylor's text for this hymn was not captured. Read it in the book (pages above).", fontSize = 13.sp)
                else androidx.compose.foundation.text.selection.SelectionContainer { Text(h[6], fontSize = 16.sp, lineHeight = 24.sp) }
            }
        }
        item { Text(NOTE_HYMNS, Modifier.padding(14.dp), fontSize = 12.sp, color = Dim) }
    }
}


private const val NOTE_GEO = "Method and meanings: John Michael Greer, The Art and Practice of Geomancy (in copyright: paraphrased, with your copy's page numbers). The chart arithmetic is Greer's; the app only does the sums."

@Composable
fun GeoDots(f: List<Int>, size: Int = 14) {
    Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) { f.forEach { Text(if (it == 1) "●" else "●  ●", fontSize = size.sp, color = Gold, lineHeight = (size + 4).sp) } }
}

/** Cast a geomantic chart (Greer): 16 lines from random marks or entered by hand; shield chart, house chart, Index, Part of Fortune. */
@Composable
fun GeomancyScreen(core: CoreDb, onBack: () -> Unit, onFig: (String) -> Unit) {
    val ctx = LocalContext.current
    val udb = remember { UserDb(ctx) }
    val figs = remember { core.geoFigures() }
    fun name(f: List<Int>) = figs.firstOrNull { it.second == f }?.first ?: "?"
    fun attr(n: String, key: String) = figs.firstOrNull { it.first == n }?.third?.firstOrNull { it[0].startsWith(key) }?.get(1) ?: ""
    // the chart on the table outlives this screen: opening a figure's page and coming back finds the same chart (GeoSession)
    var question by GeoSession::question
    var quesited by GeoSession::quesited
    var lines by GeoSession::lines
    var chart by GeoSession::chart
    var saved by GeoSession::saved
    val rnd = rememberPool()
    var struck by GeoSession::struck                                  // points in each line made on the tray
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Geomancy", "Shield and house chart · Greer", onBack = onBack) }
        item {
            Section("Question") {
                OutlinedTextField(question, { question = it; saved = false }, Modifier.fillMaxWidth(), label = { Text("One clear question (Greer p. 73)") })
                Text("House of the matter asked about: $quesited", fontSize = 13.sp)
                androidx.compose.foundation.lazy.LazyRow { items(12) { i -> FilterChip(quesited == i + 1, { quesited = i + 1 }, { Text("${i + 1}") }, Modifier.padding(2.dp)) } }
                Text(core.geoHouse(quesited).firstOrNull { it.first.startsWith("governs") }?.second ?: "", fontSize = 12.sp, color = Dim)
            }
        }
        item {
            Section("Make the sixteen lines") {
                Text("Greer: count random marks for each line; odd gives one dot, even gives two. Make the marks yourself on the tray: one quick stroke for each of the sixteen lines, without counting. The app counts the points each stroke left.", fontSize = 12.sp, color = Dim)
                SandTray(rnd, struck) { c -> struck = c; if (c.size == 16) { lines = c; chart = Geomancy.cast(lines); saved = false } }
                Row { TextButton(onClick = { struck = emptyList(); chart = null }) { Text("Smooth the tray") }
                      TextButton(onClick = { rnd.stir(System.nanoTime()); lines = Casting.strikeLines(rnd); struck = lines; chart = Geomancy.cast(lines); saved = false }) { Text("Strike the lines for me") } }
                Text("Or set each line below from your own marks on paper or sand, or from dice, and cast from them.", fontSize = 12.sp, color = Dim)
                Row { TextButton(onClick = { chart = Geomancy.cast(lines); saved = false }) { Text("Cast from the lines below") } }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    (0 until 4).forEach { m -> Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                        Text("Mother ${m + 1}", fontSize = 12.sp)
                        (0 until 4).forEach { k -> val i = m * 4 + k
                            Text(if (lines[i] % 2 == 1) "●" else "●  ●", Modifier.clickable { lines = lines.toMutableList().also { it[i] = if (it[i] % 2 == 1) 2 else 1 }; chart = null }.padding(6.dp), color = Gold) }
                    } }
                }
            }
        }
        chart?.let { c ->
            val judge = name(c.judge)
            item {
                Section("Shield chart") {
                    @Composable fun row(label: String, fs: List<List<Int>>) {
                        Text(label, fontSize = 12.sp, color = Dim)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) { fs.reversed().forEach { f -> Column(Modifier.clickable { onFig(name(f)) }, horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) { GeoDots(f, 11); Text(name(f), fontSize = 12.sp) } } }
                    }
                    row("Daughters 4-1 · Mothers 4-1 (read right to left)", c.daughters + c.mothers)
                    row("Nieces 4-1", c.nieces)
                    row("Left and Right Witness", listOf(c.rightWitness, c.leftWitness))
                    row("Judge", listOf(c.judge))
                    Text("Judge: $judge — ${attr(judge, "divinatory meaning")}", fontSize = 14.sp)
                    Text("Right Witness (querent, past): ${name(c.rightWitness)} · Left Witness (matter, future): ${name(c.leftWitness)} · Reconciler: ${name(c.reconciler)}", fontSize = 12.sp)
                    Text("Favourable for: ${attr(judge, "favourable for")}", fontSize = 12.sp); Text("Unfavourable for: ${attr(judge, "unfavourable for")}", fontSize = 12.sp)
                }
            }
            item {
                Section("House chart") {
                    c.houses.forEachIndexed { i, f ->
                        val n = name(f)
                        Row(Modifier.fillMaxWidth().clickable { onFig(n) }.padding(vertical = 4.dp)) {
                            Text("${i + 1}", Modifier.width(28.dp), color = if (i + 1 == 1 || i + 1 == quesited) Gold else Dim)
                            Text(n, Modifier.width(120.dp), fontSize = 14.sp)
                            Text(core.geoHouse(i + 1).firstOrNull { it.first.startsWith("governs") }?.second?.take(60) ?: "", fontSize = 12.sp, color = Dim)
                        }
                    }
                    val q = name(c.houses[quesited - 1]); val me = name(c.houses[0])
                    Text("Querent (house 1): $me · Matter (house $quesited): $q", fontSize = 14.sp, color = Gold)
                    Text("Basic answer (p. 102): the figure in the house of the matter, $q — ${attr(q, "divinatory meaning")}", fontSize = 13.sp)
                    val passes = c.houses.withIndex().filter { (i, f) -> i != quesited - 1 && name(f) == q }.map { it.index + 1 }
                    if (passes.isNotEmpty()) Text("$q also falls in house ${passes.joinToString()}: an added factor (p. 102).", fontSize = 12.sp)
                    Text("End of the matter (house 4): ${name(c.houses[3])}", fontSize = 12.sp)
                    Text("Index (hidden factor): house ${c.index} · Part of Fortune: house ${c.partOfFortune}", fontSize = 12.sp)
                }
            }
            item {
                Row(Modifier.padding(horizontal = 12.dp)) {
                    if (!saved) TextButton(onClick = {
                        udb.add(LedgerEntry(0, java.time.LocalDateTime.now().toString().take(16), "Geomancy", "Judge $judge", question, "",
                            "Houses: " + c.houses.mapIndexed { i, f -> "${i + 1} ${name(f)}" }.joinToString(", ") + "; Witnesses ${name(c.rightWitness)} / ${name(c.leftWitness)}; Reconciler ${name(c.reconciler)}; Index ${c.index}; Part of Fortune ${c.partOfFortune}", ""))
                        saved = true }) { Text("Save to journal") } else Text("Saved", Modifier.padding(12.dp), color = Gold)
                }
            }
        }
        item { Text(NOTE_GEO, Modifier.padding(14.dp), fontSize = 12.sp, color = Dim) }
        item { Text("The sixteen figures", Modifier.padding(start = 16.dp, top = 8.dp), color = Gold, fontSize = 15.sp) }
        items(figs) { (n, rows, _) ->
            Row(Modifier.fillMaxWidth().clickable { onFig(n) }.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Box(Modifier.width(64.dp)) { GeoDots(rows, 10) }; Column { Text(n, fontSize = 15.sp); Text(attr(n, "translation") + " · " + attr(n, "keyword"), fontSize = 12.sp, color = Dim) }
            }
        }
    }
}

@Composable
fun GeoFigurePage(core: CoreDb, name: String, onBack: () -> Unit) {
    val f = remember(name) { core.geoFigures().firstOrNull { it.first == name } } ?: return
    val sk = remember(name) { core.skinnerFor("Geomantic figure $name") }
    val gdj = remember(name) { runCatching { core.minedCorrespondences("ARCHIVE-BOOK-GDQ-0418", "Geomantic figure $name") }.getOrDefault(emptyList()) }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar(f.first, f.third.firstOrNull { it[0] == "translation" }?.get(1) ?: "Geomantic figure", onBack = onBack) }
        item { Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = androidx.compose.ui.Alignment.Center) { GeoDots(f.second, 22) } }
        if (sk.isNotEmpty()) item { Section("Skinner, Complete Magician's Tables (default)") {
            sk.forEach { r -> Column(Modifier.padding(vertical = 3.dp)) { Text(r[1].substringAfter(' ').trimEnd('.'), fontSize = 12.sp, color = Gold); Text(r[2], fontSize = 14.sp) } }
            val zod = sk.filter { it[0] == "G4" }.map { it[2] }.toSet()
            if (zod.size > 1) Text("The four zodiac attributions disagree for this figure: all are shown, none is merged.", fontSize = 12.sp, color = Dim)
            Text("Book p. ${sk.map { it[3] }.distinct().joinToString(", ")}. OCR text checked by layout, not letter by letter: scripts (Greek, Hebrew, Enochian) not yet included.", fontSize = 12.sp, color = net.magnum.ui.Dim) } }
        val own = gdj.filter { it[0] == "Geomantic figure ${f.first}" }; val houses = gdj.filter { it[0].startsWith("Geomantic figure ${f.first} in house ") }
        if (own.isNotEmpty()) item { Section("Golden Dawn Journal I (Hensons, A. Forrest)") {
            own.forEach { r -> KV(r[1], r[2]) }
            if (houses.isNotEmpty()) { Text("In each house", Modifier.padding(top = 6.dp), fontSize = 13.sp, color = Gold)
                houses.sortedBy { it[0].substringAfterLast(' ').toIntOrNull() ?: 0 }.forEach { r -> KV("House ${r[0].substringAfterLast(' ')}", r[2]) } }
            Text("The Golden Dawn Journal I: Divination (your copy), paraphrased; ${own.map { it[3] }.distinct().take(3).joinToString("; ")}. Where it differs from Skinner, both are shown.", fontSize = 12.sp, color = net.magnum.ui.Dim) } }
        item { Text("Greer, Art and Practice of Geomancy", Modifier.padding(start = 16.dp, top = 8.dp), fontSize = 13.sp, color = Gold) }
        items(f.third) { a -> Column(Modifier.padding(horizontal = 16.dp, vertical = 5.dp)) {
            Text(a[0].replaceFirstChar { it.uppercase() }, fontSize = 12.sp, color = Gold); Text(a[1], fontSize = 14.sp); Text("p. ${a[2]}", fontSize = 12.sp, color = net.magnum.ui.Dim) } }
        item { Text(NOTE_GEO, Modifier.padding(14.dp), fontSize = 12.sp, color = Dim) }
    }
}


private const val NOTE_PENT = "Mathers, The Key of Solomon (1889, public domain) and Sara L. Mastros, The Sorcery of Solomon (2024, in copyright: paraphrased, names kept). Figures: Mathers' plates from your copy (public domain)."

private fun figNo(planet: String, n: Int): Int = 11 + listOf("Saturn" to 7, "Jupiter" to 7, "Mars" to 7, "Sun" to 7, "Venus" to 5, "Mercury" to 5, "Moon" to 6).takeWhile { it.first != planet }.sumOf { it.second } + n - 1

@Composable
fun PentacleList(core: CoreDb, onBack: () -> Unit, onOpen: (String, Int) -> Unit) {
    val all = remember { core.pentacles() }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Pentacles of Solomon", "${all.size} pentacles · seven planets", onBack = onBack) }
        var last = ""
        all.forEach { p ->
            if (p.planet != last) { last = p.planet; item { Text("${GLYPH[p.planet] ?: ""} ${p.planet}", Modifier.padding(start = 16.dp, top = 12.dp), color = PLANET_COLOR[p.planet] ?: Gold, fontSize = 17.sp) } }
            item {
                Row(Modifier.fillMaxWidth().clickable { onOpen(p.planet, p.num) }.padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                  Box(Modifier.size(64.dp)) { Thumb("pentacles/${p.planet.lowercase()}_${p.num}.webp") }
                  Column(Modifier.padding(start = 10.dp)) {
                    Text("${p.num}. ${p.title}", fontSize = 15.sp)
                    Text(if (p.flag.isNotBlank()) "Historical only: aimed at another person" else (p.mathers?.optString("purpose") ?: "").take(110), fontSize = 12.sp, color = Dim)
                  }
                }
            }
        }
        item { Text(NOTE_PENT, Modifier.padding(14.dp), fontSize = 12.sp, color = Dim) }
    }
}

@Composable
fun PentaclePage(core: CoreDb, planet: String, num: Int, onBack: () -> Unit) {
    val p = remember(planet, num) { core.pentacles().firstOrNull { it.planet == planet && it.num == num } } ?: return
    val ctx = LocalContext.current
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("${p.planet} ${p.num}: ${p.title}", "Pentacle of Solomon", onBack = onBack) }
        item { AssetFigure("pentacles/${p.planet.lowercase()}_${p.num}.webp", "Mathers, The Key of Solomon (1889, public domain), plate: Figure ${figNo(p.planet, p.num)}") }
        item { val v = remember(planet, num) { MediaIndex.load(ctx).first[planet]?.firstOrNull { it.kind == "pentacle" && it.num == num } }
            v?.let { Section("Meditation video") { MediaRow(it) } } }
        if (p.flag.isNotBlank()) item { Section("Historical only") { Text("The sources describe this pentacle's use against another person. It is recorded as history; no use instructions are given (${p.flag}).", fontSize = 13.sp) } }
        p.mathers?.let { m -> item {
            Section("Mathers, Key of Solomon (1889)") {
                if (p.flag.isBlank()) KV("Purpose", m.optString("purpose"))
                KV("Names", m.optString("names")); KV("Versicle", m.optString("verse")); KV("Material", m.optString("material"))
                KV("Timing", m.optString("timing")); KV("Consecration", m.optString("consecration")); KV("Page", m.optString("page"))
            }
        } }
        p.mastros?.let { m -> item {
            Section("Mastros, The Sorcery of Solomon (2024)") {
                if (p.flag.isBlank()) KV("Purpose", m.optString("purpose"))
                KV("Names on the figure", m.optString("names_on_figure")); KV("Versicle", m.optString("versicle"))
                KV("Material", m.optString("material")); KV("Timing", m.optString("timing"))
                if (p.flag.isBlank()) KV("Consecration", m.optString("consecration"))
                KV("Notes", m.optString("notes")); KV("Pages", m.optString("pages").ifBlank { m.optString("page") })
            }
        } }
        if (p.flag.isBlank()) item {
            Section("When to make it") {
                Text("Both books tie a pentacle to its planet's day and hour. Astra Operandi's election finder ranks the coming $planet hours by your books' rules.", fontSize = 13.sp)
                TextButton(onClick = {
                    runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("astra://elect/$planet")).setPackage("net.magnum.astra")) }
                        .onFailure { android.widget.Toast.makeText(ctx, "Astra Operandi is not installed.", android.widget.Toast.LENGTH_SHORT).show() }
                }) { Text("Find a $planet time in Astra Operandi") }
            }
        }
        item { Text(NOTE_PENT, Modifier.padding(14.dp), fontSize = 12.sp, color = Dim) }
    }
}


@Composable
fun Thumb(path: String) {
    val ctx = LocalContext.current
    val bmp = net.magnum.ui.rememberAssetBitmap(path, 4).value
    if (bmp != null) androidx.compose.foundation.Image(bmp, null, Modifier.fillMaxSize().background(Color(0xFFF6F1E4), androidx.compose.foundation.shape.CircleShape).padding(3.dp))
}


data class KameaRow(val planet: String, val rows: String, val page: String)

/** The seven planetary squares and a sigil tracer (Regardie's method). Sigils can be saved to the journal. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun KameaScreen(core: CoreDb, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val squares = remember { core.kameaRows().map { KameaRow(it.first, it.second, it.third) } }
    var planet by rememberSaveable { mutableStateOf("Saturn") }
    var hebrew by remember { mutableStateOf(listOf<Kamea.Letter>()) }
    var latin by rememberSaveable { mutableStateOf("") }
    var useHebrew by rememberSaveable { mutableStateOf(true) }
    var prep by remember { mutableStateOf(Kamea.Prep.ALL) }
    var kabbalah by rememberSaveable { mutableStateOf(false) }
    var full by rememberSaveable { mutableStateOf(true) }
    var saved by rememberSaveable { mutableStateOf(false) }
    val sq = squares.firstOrNull { it.planet == planet } ?: return
    val grid = remember(sq) { Kamea.parse(sq.rows) }
    val values = if (useHebrew) hebrew.map { it.value } else Kamea.prepare(latin, prep, if (kabbalah) Kamea::englishKabbalah else Kamea::western)
    val tr = remember(values, grid, full) { Kamea.trace(values, grid, full) }
    val col = PLANET_COLOR[planet] ?: Gold
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Magic squares", "Kamea of $planet · ${grid.size}×${grid.size} · every line sums to ${grid.size * (grid.size * grid.size + 1) / 2}", onBack = onBack) }
        item { androidx.compose.foundation.lazy.LazyRow(Modifier.padding(horizontal = 8.dp)) { items(CHALDEAN) { p -> FilterChip(planet == p, { planet = p; saved = false }, { Text("${GLYPH[p] ?: ""} $p") }, Modifier.padding(2.dp)) } } }
        item {
            androidx.compose.foundation.Canvas(Modifier.magnify("Magic square", "Kamea").fillMaxWidth().aspectRatio(1f).padding(12.dp)) {
                val n = grid.size; val cell = size.minDimension / n
                val paint = android.graphics.Paint().also { it.isAntiAlias = true; it.textAlign = android.graphics.Paint.Align.CENTER; it.textSize = cell * .38f; it.color = android.graphics.Color.rgb(207, 203, 230) }
                for (r in 0 until n) for (c in 0 until n) {
                    drawRect(col.copy(alpha = .35f), androidx.compose.ui.geometry.Offset(c * cell, r * cell), androidx.compose.ui.geometry.Size(cell, cell), style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f))
                    drawContext.canvas.nativeCanvas.drawText("${grid[r][c]}", c * cell + cell / 2, r * cell + cell / 2 + paint.textSize / 3, paint)
                }
                fun ctr(p: Pair<Int, Int>) = androidx.compose.ui.geometry.Offset(p.second * cell + cell / 2, p.first * cell + cell / 2)
                if (tr.cells.isNotEmpty()) {
                    drawCircle(Color.White, cell * .16f, ctr(tr.cells.first()), style = androidx.compose.ui.graphics.drawscope.Stroke(5f))
                    tr.cells.zipWithNext().forEach { (a, b) -> drawLine(Color.White, ctr(a), ctr(b), 6f, cap = androidx.compose.ui.graphics.StrokeCap.Round) }
                    val last = ctr(tr.cells.last()); val prev = if (tr.cells.size > 1) ctr(tr.cells[tr.cells.size - 2]) else last - androidx.compose.ui.geometry.Offset(1f, 0f)
                    val d = last - prev; val l = kotlin.math.sqrt(d.x * d.x + d.y * d.y).coerceAtLeast(1f); val nrm = androidx.compose.ui.geometry.Offset(-d.y / l, d.x / l) * (cell * .18f)
                    drawLine(Color.White, last - nrm, last + nrm, 6f)
                }
            }
        }
        if (planet == "Mercury") item { Text("Barrett's Magus (1801, and the 1896 reprint) prints this square with three pairs of cells swapped, so its rows and diagonals do not add up; the square shown is Agrippa's, which does (each line 260).",
            Modifier.padding(horizontal = 16.dp, vertical = 4.dp), fontSize = 12.sp, color = Dim) }
        item {
            val ctx2 = androidx.compose.ui.platform.LocalContext.current
            val sealList = remember(planet) { runCatching {
                val o = org.json.JSONObject(ctx2.assets.open("seals/seals.json").bufferedReader().readText()).getJSONArray("seals")
                (0 until o.length()).map { o.getJSONObject(it) }.filter { it.getString("planet") == planet } }.getOrDefault(emptyList()) }
            if (sealList.isNotEmpty()) Section("Agrippa's printed seals", col) {
                Text("As printed in Three Books II.22 (your copy, Purdue tr.). These are the historical forms; the trace below is the later Golden Dawn construction of the same names.", fontSize = 12.sp, color = Dim)
                androidx.compose.foundation.lazy.LazyRow { items(sealList) { o ->
                    Column(Modifier.padding(4.dp).width(150.dp), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                        Box(Modifier.background(Color(0xFFFDFAF2), androidx.compose.foundation.shape.RoundedCornerShape(8.dp)).padding(6.dp)) { CardImage(o.getString("file"), false, 130.dp, 1) }
                        Text(o.getString("caption"), fontSize = 12.sp, color = Gold)
                        if (!o.isNull("name")) Text(o.getString("name") + (if (!o.isNull("number")) " · " + o.getInt("number") else ""), fontSize = 12.sp)
                        if (o.optString("hebrew").isNotBlank()) Text(o.getString("hebrew"), fontSize = 18.sp)
                        Text("pdf p. ${o.getInt("pdf_page")}", fontSize = 12.sp, color = Dim)
                    } } }
            }
        }
        item {
            Section("Trace a name", col) {
                Row { FilterChip(useHebrew, { useHebrew = true; saved = false }, { Text("Hebrew letters") }, Modifier.padding(2.dp)); FilterChip(!useHebrew, { useHebrew = false; saved = false }, { Text("Western (A-Z)") }, Modifier.padding(2.dp)) }
                if (useHebrew) {
                    Text(if (hebrew.isEmpty()) "Tap letters in order (right to left as you would write them)." else hebrew.joinToString(" ") { "${it.glyph} ${it.name} ${it.value}" }, fontSize = 13.sp)
                    androidx.compose.foundation.layout.FlowRow { Kamea.HEBREW.forEach { L -> OutlinedButton(onClick = { hebrew = hebrew + L; saved = false }, Modifier.padding(2.dp), contentPadding = PaddingValues(6.dp)) { Text("${L.glyph} ${L.name}", fontSize = 12.sp) } } }
                    Row { TextButton(onClick = { hebrew = hebrew.dropLast(1); saved = false }) { Text("Undo") }; TextButton(onClick = { hebrew = emptyList(); saved = false }) { Text("Clear") } }
                } else { OutlinedTextField(latin, { latin = it; saved = false }, Modifier.fillMaxWidth(), label = { Text("Name, word or intention") }, singleLine = true)
                    androidx.compose.foundation.layout.FlowRow { Kamea.Prep.values().forEach { pp -> FilterChip(prep == pp, { prep = pp; saved = false }, { Text(pp.label, fontSize = 12.sp) }, Modifier.padding(2.dp)) } }
                    Row { FilterChip(!kabbalah, { kabbalah = false }, { Text("Pythagorean 1-9") }, Modifier.padding(2.dp)); FilterChip(kabbalah, { kabbalah = true }, { Text("A-I 1-9, J-R 10-90, S-Z 100-800") }, Modifier.padding(2.dp)) }
                    if (values.isNotEmpty()) Text("Numbers: " + values.joinToString(", "), fontSize = 12.sp, color = Dim)
                    Text("Consonants each once, and no number twice in a row, are the two ways Cortubí prepares a phrase (Creating Sigils with Planetary Magick Squares, pp. 24, 39-40); the book uses both.", fontSize = 12.sp, color = Dim) }
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) { Switch(full, { full = it; saved = false }); Text("  Drop every zero (his worked examples)", fontSize = 12.sp) }
                if (values.isNotEmpty()) {
                    Text("Numbers traced: ${tr.numbers.joinToString(" → ")}", fontSize = 14.sp, color = col)
                    if (tr.skipped.isNotEmpty()) Text("Not on this square: ${tr.skipped.joinToString()} (too large even after reduction).", fontSize = 12.sp, color = Color(0xFFFFB074))
                    if (!saved) TextButton(onClick = {
                        UserDb(ctx).add(LedgerEntry(0, java.time.LocalDateTime.now().toString().take(16), "Sigil", "Sigil on the $planet square",
                            if (useHebrew) hebrew.joinToString(" ") { it.name } else latin, "", "Numbers ${tr.numbers.joinToString("-")}; cells ${tr.cells.joinToString(" ") { "r${it.first + 1}c${it.second + 1}" }}", "")); saved = true
                    }) { Text("Save to journal") } else Text("Saved to journal", color = col)
                }
                Text("Start is the circle, end is the bar. Choose the square of the planet whose force you want (Regardie p. 38-41). Method: Regardie, How to Make and Use Talismans, pp. 31-42. Square: Rankine, p. ${sq.page}.", fontSize = 12.sp, color = Dim)
                Text("Regardie's text says Resh becomes 20 on Mars, but his Bartzabel example uses 2. The switch above lets you use either.", fontSize = 12.sp, color = Dim)
            }
        }
    }
}

/** The geomantic chart being read: kept while its figures' pages are opened, until the tray is smoothed or the app is closed. */
object GeoSession {
    var question by mutableStateOf("")
    var quesited by mutableIntStateOf(1)
    var lines by mutableStateOf(List(16) { 1 })
    var chart by mutableStateOf<Geomancy.Chart?>(null)
    var saved by mutableStateOf(false)
    var struck by mutableStateOf(listOf<Int>())
    fun reset() { question = ""; quesited = 1; lines = List(16) { 1 }; chart = null; saved = false; struck = emptyList() }
}

/** The entity id of the Shem ha-Mephorash angel numbered [n] (entity names begin with the two-digit number). */
fun shemEntityId(core: CoreDb, n: Int): String? = core.entities("SHM").firstOrNull { it.name.substringBefore(' ').toIntOrNull() == n }?.id
