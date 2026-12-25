package net.magnum.ui

import android.content.Context
import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import net.magnum.core.AstroEngine
import net.magnum.core.CoreDb
import net.magnum.core.CourseOfPractice
import net.magnum.core.DailyPractice
import net.magnum.core.PracticeLog
import net.magnum.core.Settings
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Opens the Daily practice place (from the Today card, the command palette). */
object DailyPracticeState { val open = mutableStateOf(false)
    /** Set by Recently opened and Favourites: the item to open. */
    val request = mutableStateOf<String?>(null) }

/**
 * What the owner sets and gives in Daily practice, kept on this phone (store "daily_practice"): ratings, the adult switch, the time budget,
 * and the day's chosen sets (so a set does not change when the screen is reopened; a rating steers tomorrow's choice, not today's).
 */
object DailyPracticeStore {
    private fun p(ctx: Context) = ctx.getSharedPreferences("daily_practice", Context.MODE_PRIVATE)
    /** Average stars by item id. */
    fun ratings(ctx: Context): Map<String, Double> = p(ctx).all.mapNotNull { (k, v) ->
        if (!k.startsWith("rating:")) null else (v as? String)?.split(',')?.let { a -> val s = a[0].toDoubleOrNull(); val n = a.getOrNull(1)?.toDoubleOrNull()
            if (s != null && n != null && n > 0) k.removePrefix("rating:") to s / n else null } }.toMap()
    fun rate(ctx: Context, id: String, stars: Int) {
        val a = (p(ctx).getString("rating:$id", "0,0") ?: "0,0").split(','); val s = (a[0].toIntOrNull() ?: 0) + stars; val n = (a.getOrNull(1)?.toIntOrNull() ?: 0) + 1
        p(ctx).edit().putString("rating:$id", "$s,$n").putInt("last:$id", stars).apply()
    }
    fun lastRating(ctx: Context, id: String): Int? = p(ctx).getInt("last:$id", 0).takeIf { it in 1..5 }
    fun adult(ctx: Context) = p(ctx).getBoolean("adult", false)
    fun setAdult(ctx: Context, on: Boolean) = p(ctx).edit().putBoolean("adult", on).apply()
    /** Whether Browse lists flagged workings (harm, binding, compelling); off unless the owner turns it on (ruling of 16 Dec 2026). */
    fun showFlagged(ctx: Context) = p(ctx).getBoolean("show_flagged", true)   /* on unless he turns it off (owner, 23 Dec 2026: nothing of the books is to be hidden) */
    fun setShowFlagged(ctx: Context, on: Boolean) = p(ctx).edit().putBoolean("show_flagged", on).apply()
    fun budget(ctx: Context) = p(ctx).getInt("budget", 15).takeIf { it in DailyPractice.BUDGETS } ?: 15
    /** Starred items (string set "favourites"). [favTick] changes when a star does, so lists read them again. */
    val favTick = mutableIntStateOf(0)
    fun favourites(ctx: Context): Set<String> = p(ctx).getStringSet("favourites", emptySet())?.toSet() ?: emptySet()
    fun setFavourite(ctx: Context, id: String, on: Boolean) {
        val now = favourites(ctx).let { if (on) it + id else it - id }; p(ctx).edit().putStringSet("favourites", now).apply(); favTick.intValue++
    }
    /** English, Original or Both on the item screen (remembered). */
    fun tongue(ctx: Context) = runCatching { DailyPractice.Tongue.valueOf(p(ctx).getString("tongue", null) ?: "ENGLISH") }.getOrDefault(DailyPractice.Tongue.ENGLISH)
    fun setTongue(ctx: Context, t: DailyPractice.Tongue) = p(ctx).edit().putString("tongue", t.name).apply()
    /** Whether Read aloud also says the lines the record marks as transliteration (off unless the owner turns it on). */
    fun readTranslit(ctx: Context) = p(ctx).getBoolean("read_translit", false)
    fun setReadTranslit(ctx: Context, on: Boolean) = p(ctx).edit().putBoolean("read_translit", on).apply()
    fun setBudget(ctx: Context, b: Int) = p(ctx).edit().putInt("budget", b).apply()

    // --- Courses (one per book): "course:<archive id>:budget" the daily minutes chosen at the start; "course:<archive id>:done" the days
    // done as "n@date,n@date"; "course_last" the book last worked on. [courseTick] changes when any of them does.
    val courseTick = mutableIntStateOf(0)
    /** The daily minutes of the book's course, or null when no course of it is started. */
    fun courseBudget(ctx: Context, aid: String): Int? = p(ctx).getInt("course:$aid:budget", 0).takeIf { it in DailyPractice.BUDGETS }
    fun startCourse(ctx: Context, aid: String, budget: Int) {
        p(ctx).edit().putInt("course:$aid:budget", budget).remove("course:$aid:done").putString("course_last", aid).apply(); courseTick.intValue++ }
    /** Days done in the book's course, with the date each was marked. */
    fun courseDone(ctx: Context, aid: String): Map<Int, LocalDate> = (p(ctx).getString("course:$aid:done", "") ?: "").split(',').mapNotNull { e ->
        val n = e.substringBefore('@').toIntOrNull(); val d = runCatching { LocalDate.parse(e.substringAfter('@')) }.getOrNull()
        if (n != null && d != null) n to d else null }.toMap()
    fun markDayDone(ctx: Context, aid: String, n: Int, date: LocalDate) {
        val now = courseDone(ctx, aid) + (n to date)
        val dates = (p(ctx).getStringSet("course_dates", emptySet()) ?: emptySet()) + date.toString()
        p(ctx).edit().putString("course:$aid:done", now.entries.sortedBy { it.key }.joinToString(",") { "${it.key}@${it.value}" }).putString("course_last", aid)
            .putStringSet("course_dates", dates).apply()
        courseTick.intValue++
    }
    fun resetCourse(ctx: Context, aid: String) {
        p(ctx).edit().remove("course:$aid:budget").remove("course:$aid:done").apply(); courseTick.intValue++ }
    /** Archive ids of the books with a course started, the one last worked on first. */
    fun startedCourses(ctx: Context): List<String> {
        val last = p(ctx).getString("course_last", null)
        val ids = p(ctx).all.keys.filter { it.startsWith("course:") && it.endsWith(":budget") }.map { it.removePrefix("course:").removeSuffix(":budget") }.sorted()
        return ids.sortedBy { if (it == last) 0 else 1 }
    }
    /** Every date on which a course day was marked done, in any book (for the streak; kept when a course is reset). */
    fun allDoneDates(ctx: Context): List<LocalDate> = (p(ctx).getStringSet("course_dates", emptySet()) ?: emptySet()).mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }

    /** The [set] for [day]: the one chosen earlier today for this budget and switch if there is one, else a new choice, which is kept. */
    fun setFor(ctx: Context, items: List<DailyPractice.Item>, day: DailyPractice.Day, set: DailyPractice.SetKind, budget: Int, adult: Boolean): List<DailyPractice.Chosen> {
        val key = "set:${set.name}:${day.date}:$budget:$adult"; val ratings = ratings(ctx); val favs = favourites(ctx)
        val byId = items.associateBy { it.id }
        p(ctx).getString(key, null)?.let { saved ->
            val ids = saved.split(',').filter { it.isNotBlank() }
            if (ids.all { it in byId }) return ids.map { id -> val it = byId.getValue(id); DailyPractice.Chosen(it, DailyPractice.minutesFor(it), DailyPractice.reasons(it, day, set, ratings, favs)) }
        }
        val chosen = DailyPractice.build(items, day, set, budget, ratings, adult, favs)
        val e = p(ctx).edit()
        p(ctx).all.keys.filter { it.startsWith("set:") && it.split(':').getOrNull(2)?.let { d -> runCatching { LocalDate.parse(d).isBefore(day.date) }.getOrDefault(true) } == true }.forEach { e.remove(it) }
        e.putString(key, chosen.joinToString(",") { it.item.id }).apply()
        return chosen
    }
}

private val DpWarn = Color(0xFFE0A070)
private val FlagRed = Color(0xFFC62828)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyPracticeScreen(accent: Color, onBack: () -> Unit) {
    val ctx = LocalContext.current; val core = remember { CoreDb.get(ctx) }
    // The tab, the open item, its course and a running counter are kept on the phone too (owner, 20 Dec 2026)
    var tab by rememberKeptText("dp:tab", "morning")
    var budget by rememberSaveable { mutableIntStateOf(DailyPracticeStore.budget(ctx)) }
    var adult by rememberSaveable { mutableStateOf(DailyPracticeStore.adult(ctx)) }
    var openId by rememberKept("dp:open")
    var openWhy by rememberKeptText("dp:why")
    var counterId by rememberKept("dp:counter")
    var courseFor by rememberKept("dp:course")
    val items by produceState<List<DailyPractice.Item>?>(null) { value = withContext(Dispatchers.IO) {
        runCatching { net.magnum.core.PracticeIdMigration.runOnce(ctx, core) }   // old ids moved first (audit D-17); a no-op once done for this build
        runCatching { core.dailyPracticeItems() }.getOrDefault(emptyList()) } }
    val today by produceState<DailyPractice.Day?>(null) { value = withContext(Dispatchers.Default) { runCatching {
        val now = ZonedDateTime.now(Settings.current.zone); val m = AstroEngine().moon(now); DailyPractice.day(now.toLocalDate(), m.phaseName, m.waxing) }.getOrNull() } }

    LaunchedEffect(DailyPracticeState.request.value) { DailyPracticeState.request.value?.let { openId = it; openWhy = ""; counterId = null; courseFor = null; DailyPracticeState.request.value = null } }
    LaunchedEffect(openId, items) { val id = openId ?: return@LaunchedEffect; items?.firstOrNull { it.id == id }?.let { RecentsState.opened(ctx, "practice", "p:$id", it.title) } }
    val counterFor = counterId?.let { cid -> items?.firstOrNull { it.id == cid } }
    counterFor?.let { it -> BackHandler { counterId = null }
        val view = androidx.compose.ui.platform.LocalView.current
        DisposableEffect(Unit) { view.keepScreenOn = true; onDispose { view.keepScreenOn = false } }   // counting a practice: the screen stays on
        CounterScreen(accent, initialText = it.words.firstOrNull()?.take(120) ?: it.title, initialGoal = it.count, countKey = "dp:" + it.id) { counterId = null }; return }
    openId?.let { id -> BackHandler { openId = null }
        DailyPracticeItemScreen(core, id, openWhy.split('\n').filter { it.isNotBlank() }, accent, onCounter = { counterId = it.id }) { openId = null }; return }
    fun open(id: String, why: List<String>) { openWhy = why.joinToString("\n"); openId = id }
    val loaded = items
    if (courseFor != null && loaded != null) { val aid = courseFor!!; BackHandler { courseFor = null }
        CourseScreen(loaded, aid, accent, onOpen = { open(it, emptyList()) }) { courseFor = null }; return }

    val set = if (tab == "bedtime") DailyPractice.SetKind.BEDTIME else DailyPractice.SetKind.MORNING
    val all = items; val d = today
    val favTick by DailyPracticeStore.favTick
    val favs = remember(favTick) { DailyPracticeStore.favourites(ctx) }
    val chosen = remember(all, d, set, budget, adult, tab) { if (all.isNullOrEmpty() || d == null || tab == "browse" || tab == "books") emptyList() else DailyPracticeStore.setFor(ctx, all, d, set, budget, adult) }
    val courseTick by DailyPracticeStore.courseTick
    /** The course to continue: the book last worked on first; (archive id, book, day). */
    val cont = remember(all, courseTick) { if (all.isNullOrEmpty()) null else DailyPracticeStore.startedCourses(ctx).firstNotNullOfOrNull { aid ->
        val b = DailyPracticeStore.courseBudget(ctx, aid) ?: return@firstNotNullOfOrNull null
        val c = CourseOfPractice.course(all.filter { it.archiveId == aid }, b)
        CourseOfPractice.currentDay(c, DailyPracticeStore.courseDone(ctx, aid).keys)?.let { n -> Triple(aid, c.book.ifBlank { aid }, n) } } }
    val bookStats = remember(all, adult, tab == "books") { if (tab != "books" || all == null) emptyList() else CourseOfPractice.bookStats(all, adult) }
    val streak = remember(courseTick) { CourseOfPractice.streak(DailyPracticeStore.allDoneDates(ctx), LocalDate.now(Settings.current.zone)) }
    Column(Modifier.fillMaxSize()) {
        TopBar("Daily practice", "Things to say, pray, breathe and do, from your books", accent, onBack)
        LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
            item { Text(DailyPractice.NOTICE, color = Soft, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) }
            item { FlowRow(Modifier.padding(horizontal = 12.dp)) {
                listOf("morning" to "Morning", "bedtime" to "Bedtime", "browse" to "Browse the library", "books" to "Books").forEach { (k, l) ->
                    FilterChip(tab == k, { tab = k }, { Text(l) }, Modifier.padding(3.dp)) } } }
            item { Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Show sexual practices (adult)", color = Soft, fontSize = 13.sp, modifier = Modifier.weight(1f))
                Switch(adult, { adult = it; DailyPracticeStore.setAdult(ctx, it) }, Modifier.semantics { contentDescription = "Show sexual practices (adult)" }) } }
            when {
                all == null -> item { OuroborosLoader("Opening the library…") }
                all.isEmpty() -> item { Text("This build carries no daily practice table (tools/gen_daily_practice.py has not been run).", color = DpWarn, modifier = Modifier.padding(16.dp)) }
                tab == "browse" -> item { DailyPracticeBrowser(core, all, adult, accent) { open(it, emptyList()) } }
                tab == "books" -> {
                    val stats = bookStats
                    item(key = "books:head") { Text("${stats.size} books. ${CourseOfPractice.RATING_NOTE} Tap a book for its course." +
                        (if (streak > 0) " Course streak: $streak day${if (streak == 1) "" else "s"} in a row." else ""),
                        color = Dim, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) }
                    items(stats, key = { "book:" + it.archiveId }) { b ->
                        val started = DailyPracticeStore.courseBudget(ctx, b.archiveId)?.let { m -> "course started, $m min a day, ${DailyPracticeStore.courseDone(ctx, b.archiveId).size} days done" }
                        BookRow(b, started, accent) { courseFor = b.archiveId } }
                }
                else -> {
                    item { FlowRow(Modifier.padding(horizontal = 12.dp)) {
                        Text("Time you have:", color = Soft, fontSize = 13.sp, modifier = Modifier.align(Alignment.CenterVertically).padding(end = 6.dp))
                        DailyPractice.BUDGETS.forEach { b -> FilterChip(budget == b, { budget = b; DailyPracticeStore.setBudget(ctx, b) }, { Text("$b min") }, Modifier.padding(3.dp)) } } }
                    item(key = "header:${set.name}") { PracticeHeaderPicture(if (set == DailyPractice.SetKind.BEDTIME) "bedtime" else "morning") }   // art skin
                    if (d == null) item { OuroborosLoader("Reading the day…") }
                    else {
                        item { Text("${set.label} set for ${DailyPractice.weekdayName(d.date.dayOfWeek)}, day of ${d.ruler}; the Moon is ${d.moonWords}. " +
                            "${chosen.size} item${if (chosen.size == 1) "" else "s"}, ${DailyPractice.total(chosen)} of $budget min. The set stays the same all day; nothing in it comes back tomorrow.",
                            color = Dim, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) }
                        if (set == DailyPractice.SetKind.MORNING && cont != null) item(key = "continue") {
                            Text("Continue: ${cont.second}, day ${cont.third}", color = accent, fontSize = 15.sp,
                                modifier = Modifier.fillMaxWidth().clickable { courseFor = cont.first }.padding(horizontal = 16.dp, vertical = 8.dp)) }
                        if (chosen.isEmpty()) item { Text("Nothing in the library fits $budget minutes for this set today. Try a longer time.", color = DpWarn, modifier = Modifier.padding(16.dp)) }
                        if (chosen.isNotEmpty()) item(key = "voice:${set.name}") { MyVoiceSetPlayer(chosen.map { it.item.id }, bedtime = set == DailyPractice.SetKind.BEDTIME, accent) }
                        items(chosen, key = { it.item.id }) { c -> DpRow(c.item, c.minutes.note, c.why.firstOrNull(), accent, c.item.id in favs) { open(c.item.id, c.why) } }
                    }
                }
            }
            item { Spacer(Modifier.height(32.dp)) }
        }
    }
}

/** The painted practice header for each kind of practice in the library (art/painted2/practice); kinds with no picture have none. */
private val PRACTICE_HEADER = mapOf("prayer" to "prayer", "affirmation" to "affirmation", "autosuggestion" to "affirmation", "self_talk" to "affirmation",
    "breath" to "breathwork", "meditation" to "meditation", "posture" to "yoga", "movement" to "qigong", "energy" to "qigong")

@Composable
private fun DpRow(it: DailyPractice.Item, minutes: String, why: String?, accent: Color, favourite: Boolean = false, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(DailyPractice.kindLabel(it.kind) + (if (it.family != "unclear") " · ${it.family}" else "") + " · $minutes", color = accent, fontSize = 12.sp)
        if (it.flagged) Text("flagged", color = Color.White, fontSize = 11.sp, modifier = Modifier.padding(vertical = 2.dp).background(FlagRed, RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 1.dp))
        val ctx = LocalContext.current; val dt by DoneToday.tick; val isDone = remember(dt, it.id) { it.id in DoneToday.all(ctx) }
        Text((if (isDone) "✓ " else "") + (if (favourite) "★ " else "") + it.title, color = Ink, fontSize = 16.sp)
        if (why != null) Text(why, color = Soft, fontSize = 13.sp)
        Text("${DailyPractice.SOURCE_LABEL}: ${it.sourceLine}" + (if (it.safetyLevel.isNotBlank()) " · safety: ${it.safetyLevel}" else "") + (if (it.adult) " · adult" else ""),
            color = Dim, fontSize = 12.sp, maxLines = 2)
        if (it.hasOriginal) Text("Original tongue: ${it.languages.joinToString(", ")}", color = Dim, fontSize = 12.sp)
        HorizontalDivider(Modifier.padding(top = 8.dp), color = Dim.copy(alpha = 0.25f))
    }
}

@Composable
private fun BookRow(b: CourseOfPractice.BookStats, started: String?, accent: Color, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(b.book.ifBlank { b.archiveId }, color = Ink, fontSize = 16.sp)
        if (b.author.isNotBlank()) Text(b.author, color = Dim, fontSize = 12.sp, maxLines = 1)
        Text("Usable in Morning or Bedtime sets: ${b.usable} of ${b.total} items", color = accent, fontSize = 14.sp)
        Text(b.byKind.joinToString(" · ") { (k, n) -> "${DailyPractice.kindLabel(k)} $n" }, color = Soft, fontSize = 12.sp)
        Text("Flagged workings (harm, binding, compelling): ${b.flagged}", color = if (b.flagged > 0) FlagRed else Dim, fontSize = 12.sp)
        Text("Original tongue: ${b.withOriginal} · flagged adult: ${b.adult} · withheld: ${b.withheld} · rights as recorded: " +
            b.rights.joinToString("; ") { CourseOfPractice.rightsWords(it) }, color = Dim, fontSize = 12.sp)
        Text("Course: ${b.inCourse} items" + (started?.let { "; $it" } ?: ""), color = Dim, fontSize = 12.sp)
        HorizontalDivider(Modifier.padding(top = 8.dp), color = Dim.copy(alpha = 0.25f))
    }
}

private val DayFmt = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

/** One book's course: its items in book order, a few each day (CourseOfPractice). Progress is kept on this phone. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CourseScreen(all: List<DailyPractice.Item>, aid: String, accent: Color, onOpen: (String) -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val tick by DailyPracticeStore.courseTick
    val bookItems = remember(all, aid) { all.filter { it.archiveId == aid } }
    val budget = remember(tick, aid) { DailyPracticeStore.courseBudget(ctx, aid) }
    var pick by rememberSaveable(aid) { mutableIntStateOf(DailyPracticeStore.budget(ctx)) }
    val b = budget ?: pick
    val course = remember(bookItems, b) { CourseOfPractice.course(bookItems, b) }
    val done = remember(tick, aid) { DailyPracticeStore.courseDone(ctx, aid) }
    val today = remember { LocalDate.now(Settings.current.zone) }
    val streak = remember(tick) { CourseOfPractice.streak(DailyPracticeStore.allDoneDates(ctx), today) }
    val cur = if (budget == null) null else CourseOfPractice.currentDay(course, done.keys)
    val dayOf = remember(course) { course.days.flatMap { d -> d.items.map { it.id to d.n } }.toMap() }
    var shown by rememberSaveable(aid) { mutableStateOf<Int?>(null) }
    var askReset by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        TopBar("Course", course.book.ifBlank { aid }, accent, onBack)
        LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
            item(key = "intro") { Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                Text("The book's practices in the book's own order, a few each day. Every ${CourseOfPractice.REVIEW_EVERY}th day begins with a short look back at earlier items.",
                    color = Soft, fontSize = 13.sp)
                Text("${course.itemCount} items in ${course.days.size} days, up to $b min a day (an item longer than that has a day to itself). " +
                    "Lengths the book does not give are the app's estimate.", color = Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                Text("Not in the course: ${course.outCount}" + (if (course.out.isEmpty()) "" else " (" + course.out.entries.joinToString(", ") { "${it.key} ${it.value}" } + "); " +
                    "they stay in Browse the library."), color = Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
            } }
            if (budget == null) {
                item(key = "pick") { FlowRow(Modifier.padding(horizontal = 12.dp)) {
                    Text("Time each day:", color = Soft, fontSize = 13.sp, modifier = Modifier.align(Alignment.CenterVertically).padding(end = 6.dp))
                    DailyPractice.BUDGETS.forEach { m -> FilterChip(pick == m, { pick = m }, { Text("$m min") }, Modifier.padding(3.dp)) } } }
                item(key = "start") {
                    if (course.days.isEmpty()) Text("Nothing in this book can go in a course.", color = DpWarn, modifier = Modifier.padding(16.dp))
                    else Button({ DailyPracticeStore.startCourse(ctx, aid, pick) }, Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) { Text("Start the course") } }
            } else {
                item(key = "status") { Text((if (cur == null) "All ${course.days.size} days done." else "Day $cur of ${course.days.size}. ${done.size} day${if (done.size == 1) "" else "s"} done.") +
                    " Streak: $streak day${if (streak == 1) "" else "s"} in a row with a course day done (any book).",
                    color = accent, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) }
            }
            course.days.forEach { d ->
                val isCur = d.n == cur
                val open = isCur || shown == d.n || (budget == null && d.n == 1 && shown == null)
                item(key = "day:${d.n}") {
                    Text("Day ${d.n} · ${d.items.size} item${if (d.items.size == 1) "" else "s"} · ${d.minutes} min" +
                        (done[d.n]?.let { " · done ${it.format(DayFmt)}" } ?: "") + (if (CourseOfPractice.isReviewDay(d.n)) " · begins with a review" else "") +
                        (if (isCur) " · today" else ""),
                        color = if (isCur) accent else Soft, fontSize = 14.sp,
                        modifier = Modifier.fillMaxWidth().clickable { shown = if (shown == d.n) null else d.n }.padding(horizontal = 16.dp, vertical = 8.dp)) }
                if (open) {
                    val rev = CourseOfPractice.review(course, d.n)
                    if (rev.isNotEmpty()) {
                        item(key = "revhead:${d.n}") { Text("Review first: look back over these from earlier days.", color = Soft, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp)) }
                        items(rev, key = { "rev:${d.n}:${it.id}" }) { x -> DpRow(x, DailyPractice.minutesFor(x).note, "From day ${dayOf[x.id] ?: "?"}", accent) { onOpen(x.id) } }
                    }
                    items(d.items, key = { "item:${d.n}:${it.id}" }) { x -> DpRow(x, DailyPractice.minutesFor(x).note, null, accent) { onOpen(x.id) } }
                    if (isCur) item(key = "done:${d.n}") {
                        val already = done.values.any { it == today }
                        Button({ DailyPracticeStore.markDayDone(ctx, aid, d.n, today) }, Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                            Text(if (already) "Mark day ${d.n} done too" else "Done for today") } }
                }
            }
            if (budget != null) item(key = "reset") { TextButton({ askReset = true }, Modifier.padding(horizontal = 8.dp)) { Text("Reset this course", color = DpWarn) } }
            item(key = "end") { Spacer(Modifier.height(32.dp)) }
        }
    }
    if (askReset) AlertDialog(onDismissRequest = { askReset = false },
        title = { Text("Reset this course?") },
        text = { Text("The days marked done in this book are cleared, and you choose the daily time again. The streak is kept.") },
        confirmButton = { TextButton({ DailyPracticeStore.resetCourse(ctx, aid); askReset = false; shown = null }) { Text("Reset") } },
        dismissButton = { TextButton({ askReset = false }) { Text("Keep it") } })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyPracticeBrowser(core: CoreDb, all: List<DailyPractice.Item>, adult: Boolean, accent: Color, onOpen: (String) -> Unit) {
    var q by rememberKeptText("dp:q")
    var kind by rememberKept("dp:kind"); var family by rememberKept("dp:family")
    var time by rememberKept("dp:time"); var planet by rememberKept("dp:planet")
    var maxMin by rememberSaveable { mutableStateOf<Int?>(null) }
    var favOnly by rememberSaveable { mutableStateOf(false) }; var tongue by rememberSaveable { mutableStateOf<String?>(null) }
    var englishOnly by rememberSaveable { mutableStateOf(false) }
    val ctx = LocalContext.current; val favTick by DailyPracticeStore.favTick
    val favs = remember(favTick) { DailyPracticeStore.favourites(ctx) }
    val matching by produceState<Set<String>?>(null, q) { delay(250); value = if (q.trim().length < 2) null else withContext(Dispatchers.IO) { runCatching { core.dailyPracticeMatching(q) }.getOrDefault(emptySet()) } }
    var showFlagged by rememberSaveable { mutableStateOf(DailyPracticeStore.showFlagged(ctx)) }
    val hiddenFlagged = remember(all, adult) { all.count { it.flagged && (adult || !it.adult) } }
    val visible = remember(all, adult, showFlagged) { all.filter { (adult || !it.adult) && (showFlagged || !it.flagged) } }
    val kinds = remember(visible) { visible.groupingBy { it.kind }.eachCount() }
    val families = remember(visible, kind) { if (kind == null) emptyMap() else visible.filter { it.kind == kind }.groupingBy { it.family }.eachCount() }
    val tongues = remember(visible) { visible.flatMap { it.languages }.groupingBy { it }.eachCount() }
    val withTongue = remember(visible) { visible.count { it.hasOriginal } }
    val withEnglish = remember(visible) { visible.count { it.hasOriginal && it.hasEnglish } }
    val found = remember(visible, kind, family, time, planet, maxMin, matching, favOnly, favs, tongue, englishOnly) {
        DailyPractice.filter(visible, DailyPractice.Filter(kind, family, time, planet, maxMin, matching, adult, tongue, if (favOnly) favs else null, englishOnly, showFlagged)) }
    Column {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Show flagged workings (harm, binding, compelling)", color = Soft, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Switch(showFlagged, { showFlagged = it; DailyPracticeStore.setShowFlagged(ctx, it) }, Modifier.semantics { contentDescription = "Show flagged workings (harm, binding, compelling)" }) }
        Text(if (showFlagged) "$hiddenFlagged flagged workings are listed, each with a red tag. They are never put in a set or a course."
            else "$hiddenFlagged flagged workings are hidden. Turn the switch on to see them.", color = if (showFlagged) FlagRed else Dim, fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp))
        OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp), singleLine = true, label = { Text("Search words, books, traditions") }, trailingIcon = { ClearButton(q) { q = "" } })
        RememberSearch("practice", q); SearchHistoryChips("practice", q.isEmpty()) { q = it }
        @Composable fun label(t: String) = Text(t, color = Soft, fontSize = 12.sp, modifier = Modifier.padding(start = 16.dp, top = 8.dp))
        FlowRow(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
            FilterChip(favOnly, { favOnly = !favOnly }, { Text("★ Favourites · ${favs.count { f -> visible.any { it.id == f } }}", fontSize = 12.sp) }, Modifier.padding(2.dp))
            if (withTongue > 0) FilterChip(tongue == DailyPractice.ANY_TONGUE, { tongue = if (tongue == DailyPractice.ANY_TONGUE) null else DailyPractice.ANY_TONGUE },
                { Text("Has original tongue · $withTongue", fontSize = 12.sp) }, Modifier.padding(2.dp))
            if (withTongue > 0) FilterChip(englishOnly, { englishOnly = !englishOnly },
                { Text("Has English (the book's or the app's) · $withEnglish of these", fontSize = 12.sp) }, Modifier.padding(2.dp)) }
        if (tongues.size > 1) { label("Original tongue")
            FlowRow(Modifier.padding(horizontal = 12.dp)) { tongues.entries.sortedByDescending { it.value }.forEach { (l, n) ->
                FilterChip(tongue == l, { tongue = if (tongue == l) null else l }, { Text("$l · $n", fontSize = 12.sp) }, Modifier.padding(2.dp)) } } }
        label("Kind")
        FlowRow(Modifier.padding(horizontal = 12.dp)) {
            FilterChip(kind == null, { kind = null; family = null }, { Text("All") }, Modifier.padding(2.dp))
            DailyPractice.KIND_LABEL.keys.filter { it in kinds }.forEach { k -> FilterChip(kind == k, { kind = if (kind == k) null else k; family = null }, { Text("${DailyPractice.kindLabel(k)} · ${kinds[k]}", fontSize = 12.sp) }, Modifier.padding(2.dp)) } }
        // art skin: the painted header of the chosen kind of practice
        PracticeHeaderPicture(kind?.let { PRACTICE_HEADER[it] }, Modifier.padding(top = 4.dp))
        if (families.isNotEmpty()) { label("Family")
            FlowRow(Modifier.padding(horizontal = 12.dp)) { families.entries.sortedWith(compareBy({ it.key == "unclear" }, { it.key })).forEach { (f, n) ->
                FilterChip(family == f, { family = if (family == f) null else f }, { Text("$f · $n", fontSize = 12.sp) }, Modifier.padding(2.dp)) } } }
        label("Time of day the book gives")
        FlowRow(Modifier.sideways().padding(horizontal = 12.dp)) { DailyPractice.TIMES.forEach { t -> FilterChip(time == t, { time = if (time == t) null else t }, { Text(t, fontSize = 12.sp) }, Modifier.padding(2.dp)) } }
        label("Planet or its day")
        FlowRow(Modifier.sideways().padding(horizontal = 12.dp)) { DailyPractice.PLANETS.forEach { p -> FilterChip(planet == p, { planet = if (planet == p) null else p }, { Text(p, fontSize = 12.sp) }, Modifier.padding(2.dp)) } }
        label("Length")
        FlowRow(Modifier.sideways().padding(horizontal = 12.dp)) { DailyPractice.BUDGETS.forEach { b -> FilterChip(maxMin == b, { maxMin = if (maxMin == b) null else b }, { Text("up to $b min", fontSize = 12.sp) }, Modifier.padding(2.dp)) } }
        Text("${found.size} item${if (found.size == 1) "" else "s"}" + (if (found.size > SHOW) "; the first $SHOW are shown, narrow the search to see the rest" else "") +
            ". Lengths the book does not give are the app's estimate.", color = Dim, fontSize = 12.sp, modifier = Modifier.padding(16.dp, 8.dp))
        found.take(SHOW).forEach { DpRow(it, DailyPractice.minutesFor(it).note, null, accent, it.id in favs) { onOpen(it.id) } }
    }
}
private const val SHOW = 150

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyPracticeItemScreen(core: CoreDb, id: String, why: List<String>, accent: Color, onCounter: (DailyPractice.Item) -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val item by produceState<DailyPractice.Item?>(null, id) { value = withContext(Dispatchers.IO) { runCatching { core.dailyPracticeItem(id) }.getOrNull() } }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }; var ttsReady by remember { mutableStateOf(false) }; var speaking by remember { mutableStateOf(false) }
    DisposableEffect(Unit) { val t = TextToSpeech(ctx) { ttsReady = it == TextToSpeech.SUCCESS }; tts = t; onDispose { t.stop(); t.shutdown() } }
    var rated by remember(id) { mutableStateOf(DailyPracticeStore.lastRating(ctx, id)) }
    var logged by remember(id) { mutableStateOf(false) }
    var fav by remember(id) { mutableStateOf(id in DailyPracticeStore.favourites(ctx)) }
    var tongue by remember { mutableStateOf(DailyPracticeStore.tongue(ctx)) }
    var readTr by remember { mutableStateOf(DailyPracticeStore.readTranslit(ctx)) }
    val it = item
    val illum = illuminatedOn()
    Column(Modifier.fillMaxSize().then(readingGround())) {
        TopBar(it?.title ?: "Practice", it?.let { x -> DailyPractice.kindLabel(x.kind) + if (x.family != "unclear") " · ${x.family}" else "" }, accent, onBack)
        if (it == null) { OuroborosLoader("Opening…"); return@Column }
        val mins = DailyPractice.minutesFor(it)
        val offered = it.offer && !it.flagged
        LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
            if (it.flagged) item { Section("Warning: a flagged working", FlagRed) {
                Text("What the source says it does: " + it.flagReason.ifBlank { "it is aimed at harming, binding or compelling" } + ".", color = FlagRed, fontSize = 14.sp)
                if (it.purpose.isNotBlank()) Text("Its purpose, as recorded: ${it.purpose}", fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                if (it.safetyNotes.isNotBlank()) Text(it.safetyNotes, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                if (it.withheldNote.isNotBlank()) Text(it.withheldNote, color = DpWarn, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                Text(DailyPractice.FLAGGED_NOTE, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
            } }
            else if (!it.offer) item { Section("Not offered as a practice", DpWarn) {
                Text(DailyPractice.NOT_OFFERED_NOTE, color = DpWarn, fontSize = 14.sp) } }
            if (!it.flagged && !it.offer && (it.physical || it.safetyNotes.isNotBlank())) item { SafetySection(it) }
            item { Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                Text(DailyPractice.SOURCE_LABEL, color = Night, fontSize = 12.sp, modifier = Modifier.background(accent, RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 2.dp))
                Text(it.sourceLine, color = Ink, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
                Text(when (it.rights) {
                    "public domain" -> "The book is in the public domain; the record may give its own words."
                    "quoted public domain" -> "The book is in copyright; this is an older public-domain text it quotes, given as printed."
                    "paraphrase; words public domain" -> "Restated from the book in the reader's words; the words to say are an older public-domain text, as printed."
                    else -> "Restated from the book in the reader's words; short quotations only." },
                    color = Dim, fontSize = 12.sp)
                if (it.tradition.isNotBlank()) Text("Tradition: ${it.tradition}", color = Soft, fontSize = 13.sp)
                if (it.sameAs.isNotBlank()) { Text("Listed once: ${it.sameAsNote}.", color = Soft, fontSize = 13.sp)
                    TextButton({ DailyPracticeState.request.value = it.sameAs }) { Text("Open the original", color = accent) } }
                TextButton({ fav = !fav; DailyPracticeStore.setFavourite(ctx, id, fav) }, Modifier.semantics { contentDescription = if (fav) "Remove from favourites" else "Add to favourites" }) {
                    Text(if (fav) "★ In your favourites" else "☆ Add to favourites", color = accent) }
                val dt by DoneToday.tick; val isDone = remember(dt, id) { id in DoneToday.all(ctx) }
                FilterChip(isDone, { DoneToday.toggle(ctx, id) }, { Text(if (isDone) "✓ Done today" else "Mark done today") })
            } }
            if (why.isNotEmpty()) item { Section("Why this today", accent) { why.forEach { w -> Text("• $w", fontSize = 14.sp) } } }
            if (it.physical && (it.offer || it.flagged) && !(it.flagged && it.safetyLevel.isBlank() && it.safetyLoads.isBlank())) item { SafetySection(it) }
            // illuminated reader: the border tells the item's own correspondences (planet, sign, element, Moon, sephirah) in order
            val story = StoryKeys.of(it.planets, it.sign, it.element, it.lunarPhases, it.sephirah)
            if (it.purpose.isNotBlank() && !it.flagged) item { if (illum) IlluminatedPage(story, accent, Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    IlluminatedText(it.purpose, accent = accent, fontSize = 15.sp, fontFamily = BookFont) }
                else DropCapText(it.purpose, Modifier.padding(horizontal = 16.dp, vertical = 6.dp), accent, 15.sp, fontFamily = BookFont) }
            if (it.steps.isNotEmpty()) item { Section("Steps", accent, titleColor = if (illum) Rubric else accent) { it.steps.forEachIndexed { i, s ->
                if (illum) Text(rubricPrefix("${i + 1}. $s", Rubric), fontSize = 15.sp, fontFamily = BookFont, modifier = Modifier.padding(vertical = 3.dp))
                else Text("${i + 1}. $s", fontSize = 15.sp, fontFamily = BookFont, modifier = Modifier.padding(vertical = 3.dp)) } } }
            else if (it.withheld) item { Text("The method is withheld.", color = DpWarn, modifier = Modifier.padding(16.dp)) }
            val pics = PracticePictures.of(ctx, it.archiveId, it.page)
            if (pics.isNotEmpty()) item { Section("Pictures from the book", accent) { pics.forEach { p -> val bmp = remember(p.file) { PracticePictures.bitmap(ctx, p.file) }
                if (bmp != null) { androidx.compose.foundation.Image(bmp.asImageBitmap(), p.caption.ifBlank { "Picture from the book" }, Modifier.fillMaxWidth().padding(vertical = 6.dp).background(Color.White, RoundedCornerShape(8.dp)).padding(4.dp), contentScale = androidx.compose.ui.layout.ContentScale.FillWidth)
                    Text(listOf(p.caption, p.source).filter { s -> s.isNotBlank() }.joinToString(". ") + ". Shown as printed.", color = Dim, fontSize = 12.sp) } } } }
            val hasTongue = it.original.isNotEmpty() || it.translit.isNotEmpty()
            if (hasTongue) item { Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                Text("Show the words in", color = Soft, fontSize = 13.sp)
                Row { DailyPractice.Tongue.values().forEach { t -> FilterChip(tongue == t, { tongue = t; DailyPracticeStore.setTongue(ctx, t) }, { Text(t.label) }, Modifier.padding(2.dp)) } }
            } }
            DailyPractice.blocks(it, tongue).forEach { b -> item { CompositionLocalProvider(LocalPlate provides true) { Section(b.label, accent, titleColor = if (illum) Rubric else accent) {
                b.lines.forEachIndexed { li, w -> if (illum) IlluminatedText(w, Modifier.padding(vertical = 2.dp), accent, 15.sp, fontFamily = BookFont, initial = li == 0)
                    else Text(w, fontSize = 15.sp, fontFamily = BookFont, modifier = Modifier.padding(vertical = 2.dp)) }
                if (b.label.startsWith("Original")) Text("Kept whole, as the record gives it. The tongue is named by its letters (Hebrew letters may also write Aramaic).", color = Dim, fontSize = 12.sp)
            } } } }
            if (hasTongue && tongue == DailyPractice.Tongue.ENGLISH && it.english.isEmpty() && it.words.isEmpty() && it.englishApp.isEmpty())
                item { Text("The record holds no English for these words" + (if (it.appNote.isNotBlank()) ", and the app gives none (see the note)" else "") + ". Choose Original or Both.",
                    color = Dim, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp)) }
            item { Section("Details", accent) {
                KV("Length", mins.note); it.count?.let { c -> KV("Repetitions", "$c") }; KV("Said each time (as the record quotes it)", it.saying); KV("Time of day", it.timeOfDay.joinToString(", ")); KV("Posture", it.posture); KV("Breath", it.breath)
                KV("Planet", it.planets.joinToString(", ")); KV("Day", it.weekdays.joinToString(", ")); KV("Moon", it.lunarPhases.joinToString(", ")); KV("Element", it.element)
                KV("Sign", it.sign); KV("Sephirah", it.sephirah); if (it.lengthNote.isNotBlank() && !mins.fromBook) KV("Timing in the record", it.lengthNote)
                if (it.adult) Text("Sexual practice: recorded as the book gives it (law 6).", color = Dim, fontSize = 12.sp)
            } }
            if (it.flagged) item { Text("Read aloud, the counter, recording in your voice and logging are off for flagged workings.", color = Dim, fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) }
            if (!it.flagged) item { FlowRow(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                val say = DailyPractice.speakable(it, readTr)
                if (ttsReady) OutlinedButton({ if (speaking) { tts?.stop(); speaking = false } else { tts?.speak(say, TextToSpeech.QUEUE_FLUSH, null, it.id); speaking = true } }, Modifier.padding(3.dp)) {
                    Text(if (speaking) "Stop reading" else "Read aloud") }
                if (it.translit.isNotEmpty() || it.translitApp.isNotEmpty()) FilterChip(readTr, { readTr = !readTr; DailyPracticeStore.setReadTranslit(ctx, readTr) }, { Text("Read the transliteration too") }, Modifier.padding(3.dp))
                OutlinedButton({ onCounter(it) }, Modifier.padding(3.dp)) { Text("Counter" + (it.count?.let { c -> " ($c)" } ?: "")) }
                Button({ PracticeLog.log(ctx, it.title, minutes = mins.minutes, notes = "Daily practice · ${DailyPractice.SOURCE_LABEL}: ${it.sourceLine}"); PracticeLogState.tick.intValue++; logged = true },
                    Modifier.padding(3.dp), enabled = !logged) { Text(if (logged) "Logged" else "Log to journal") }
            } }
            if (!it.flagged && (hasTongue || it.words.isNotEmpty() || it.english.isNotEmpty())) item {
                Text("Read aloud uses the English" + (if (it.englishApp.isNotEmpty()) ", the app's translation included," else "") +
                    (if (it.translit.isNotEmpty() || it.translitApp.isNotEmpty()) " (and the transliteration if you choose)" else "") + ". Letters of the original are never spoken.",
                    color = Dim, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp)) }
            if (!it.flagged) item { MyVoiceSection(id, accent) }
            if (offered) item { Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                Text("After the practice: how was it? (1 to 5; it steers tomorrow's choice)", color = Soft, fontSize = 13.sp)
                Row { (1..5).forEach { s -> FilterChip(rated == s, { DailyPracticeStore.rate(ctx, id, s); rated = s }, { Text("$s") }, Modifier.padding(2.dp)) } }
                if (rated != null) Text("Saved on this phone.", color = Dim, fontSize = 12.sp)
            } }
            item { Tailpiece(1, accent) }
            item { Spacer(Modifier.height(32.dp)) }
        }
    }
}


/** Law 3: the safety fields, shown before the steps (and first of all for an item not offered as practice). */
@Composable
private fun SafetySection(it: DailyPractice.Item) = Section("Safety, before you begin", DpWarn) {
    if (it.withheldNote.isNotBlank() && !it.flagged) Text(it.withheldNote, color = DpWarn, fontSize = 14.sp)
    KV("Level", it.safetyLevel.ifBlank { "not rated" }); KV("Loads", it.safetyLoads)
    if (it.safetyNotFor.isNotBlank()) Text(it.safetyNotFor, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
    if (it.safetyGentler.isNotBlank()) Text(it.safetyGentler, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
    if (it.safetyNotes.isNotBlank() && !it.flagged) Text(it.safetyNotes, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
    if (it.safetyLevel.isNotBlank() && it.safetyNotFor.isBlank() && it.safetyNotes.isBlank()) Text("No caution is given in the record or by the plain rules; stop if anything hurts.", color = Dim, fontSize = 12.sp)
}

/** Pictures cut from the scanned book for an exercise (assets practice_img, made by tools/gen_practice_images.py). Matched by the record's id and the page the item cites. */
object PracticePictures {
    data class Pic(val archiveId: String, val page: String, val file: String, val caption: String, val source: String)
    @Volatile private var all: List<Pic>? = null
    private fun load(ctx: Context): List<Pic> = all ?: runCatching { val a = org.json.JSONArray(ctx.assets.open("practice_img/manifest.json").bufferedReader().use { it.readText() })
        (0 until a.length()).map { i -> val o = a.getJSONObject(i); Pic(o.optString("archive_id"), o.optString("page"), o.optString("file"), o.optString("caption"), o.optString("source")) } }.getOrDefault(emptyList()).also { all = it }
    fun of(ctx: Context, archiveId: String, page: String): List<Pic> = if (archiveId.isBlank() || page.isBlank()) emptyList() else load(ctx).filter { it.archiveId == archiveId && (it.page.trim() == page.trim() || (nums(it.page).isNotEmpty() && nums(it.page).last() == nums(page).lastOrNull())) }
    private fun nums(s: String) = Regex("\\d+").findAll(s).map { it.value }.toList()
    fun bitmap(ctx: Context, file: String): android.graphics.Bitmap? = runCatching { ctx.assets.open("practice_img/" + file.substringAfterLast('/')).use { android.graphics.BitmapFactory.decodeStream(it) } }.getOrNull()
}
