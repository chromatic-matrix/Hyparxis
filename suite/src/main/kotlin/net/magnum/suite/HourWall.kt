package net.magnum.suite

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.os.Handler
import android.os.HandlerThread
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.AstroEngine
import net.magnum.core.CHALDEAN
import net.magnum.core.PlanetaryHour
import net.magnum.core.Settings
import net.magnum.ui.*
import java.time.ZonedDateTime

private val CLOCK = java.time.format.DateTimeFormatter.ofPattern("h:mm a")

/**
 * The wallpaper of the hour (owner, 25 Dec 2026: "Yes"): the talisman or card of the planet that rules the hour, changing by itself. As a living wallpaper the phone asks for the picture only when the screen is
 * looked at, so it is always the right one and costs no waking; for a lock screen that will not take a living wallpaper a still picture can be set at each new hour instead.
 */
object HourWall {
    private fun sp(ctx: Context) = ctx.getSharedPreferences("hour_wall", Context.MODE_PRIVATE)
    /** Which pictures may come: his talismans, his oracle cards, or both in turn. */
    enum class From(val label: String) { MINE("My talismans; a card where I have none"), BOTH("Talismans and cards in turn"), CARDS("My oracle cards only") }
    fun from(ctx: Context) = From.entries.firstOrNull { it.name == sp(ctx).getString("from", "MINE") } ?: From.MINE
    fun setFrom(ctx: Context, f: From) = sp(ctx).edit().putString("from", f.name).apply()
    fun words(ctx: Context) = sp(ctx).getBoolean("words", true); fun setWords(ctx: Context, on: Boolean) = sp(ctx).edit().putBoolean("words", on).apply()
    /** Pieces he has himself set under a planet (a statement sigil has no planet of its own). */
    fun given(ctx: Context, planet: String): Set<String> = sp(ctx).getStringSet("p_$planet", emptySet()).orEmpty().toSet()
    fun give(ctx: Context, planet: String, piece: String, on: Boolean) = sp(ctx).edit().putStringSet("p_$planet", given(ctx, planet).let { if (on) it + piece else it - piece }).apply()

    class Shown(val hour: PlanetaryHour, val waxing: Boolean, val title: String, val why: String, val load: (Context, Int) -> Bitmap?)
    private val HOUR_CARDS = mapOf("Sun" to "Helios", "Moon" to "Selene", "Mars" to "Ares", "Mercury" to "Hermes", "Jupiter" to "Zeus", "Venus" to "Aphrodite", "Saturn" to "Kronos")

    /** The pictures an hour may show, in a fixed order. His rotation rule stands: talismans while the Moon waxes, amulets while it wanes; what he set under the planet himself comes in either. */
    fun pool(ctx: Context, planet: String, waxing: Boolean): List<Triple<String, String, (Context, Int) -> Bitmap?>> {
        val all = MyPieces.loadAll(ctx).pieces; val f = from(ctx); val own = given(ctx, planet)
        val mine = if (f == From.CARDS) emptyList() else (MyPieces.forHour(all, planet, waxing) + all.filter { it.id in own }).distinctBy { it.id }.ifEmpty { if (f == From.BOTH) emptyList() else all.filter { planet in it.planets && it.kind !in (MyPieces.TALISMAN_KINDS + MyPieces.AMULET_KINDS) } }
            .map { p -> Triple(p.title, if (p.id in own) "set by you under $planet" else "your ${p.kind} of $planet", { c: Context, n: Int -> MyPieces.bitmap(c, p, p.images.wallpaper, n) ?: MyPieces.bitmap(c, p, p.gazeImage, n) }) }
        if (f == From.MINE && mine.isNotEmpty()) return mine
        val deck = FlowDeck.load(ctx) ?: return mine; val m = FlowDeck.meanings(ctx)
        val cards = deck.cards.filter { c -> c.id !in m.apart && (c.title.endsWith("Hour of ${HOUR_CARDS[planet]}") || c.title.contains("Olympic Spirit of ") && c.title.endsWith(planet)) }.sortedByDescending { it.title.contains("Planetary Hour") }
            .map { c -> Triple(c.title, "your oracle card of $planet", { x: Context, _: Int -> FlowDeck.bitmap(x, c.pics[FlowDeck.chosen(x, c)], false) }) }
        return if (f == From.MINE) cards else mine + cards }

    fun now(ctx: Context, at: ZonedDateTime? = null): Shown? = runCatching { Settings.load(ctx); val t = at ?: ZonedDateTime.now(Settings.current.zone); val e = AstroEngine(); val h = e.currentHour(t); val wax = e.moon(t).waxing
        val p = pool(ctx, h.ruler, wax); val k = if (p.isEmpty()) null else p[Math.floorMod(h.start.toLocalDate().toEpochDay() + (if (h.isDay) 0 else 12) + h.index, p.size.toLong()).toInt()]   // the same picture all through one hour, another at the planet's next hour
        if (k == null) Shown(h, wax, "Hour of ${named(h.ruler)}", "no picture of ${h.ruler} yet") { _, _ -> null } else Shown(h, wax, k.first, k.second, k.third) }.getOrNull()

    /** Paints the hour on a screen of [w] by [h]: the picture whole, its own colours spread dark behind it, and below it the twelve hours of this day or night as beads. */
    fun paint(ctx: Context, c: Canvas, w: Int, h: Int, s: Shown?) { c.drawColor(Color.BLACK); if (s == null) return
        val smooth = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG); val b = s.load(ctx, maxOf(w, h)); val foot = if (words(ctx)) h * .15f else 0f
        if (b != null) { val tiny = Bitmap.createScaledBitmap(Bitmap.createScaledBitmap(b, 48, 48 * b.height / b.width.coerceAtLeast(1) + 1, true), 12, 24, true); val z0 = minOf(w.toFloat() / b.width, (h - foot) / b.height); val k = Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = LightingColorFilter(0xFF4A4A4A.toInt(), 0) }; if (b.height * z0 > h * .6f) c.drawBitmap(tiny, null, RectF(0f, 0f, w.toFloat(), h.toFloat()), k)   // a square plate keeps its own dark ground
            val z = minOf(w.toFloat() / b.width, (h - foot) / b.height); val dw = b.width * z; val dh = b.height * z; val y = ((h - foot) - dh) / 2f; c.drawBitmap(b, null, RectF((w - dw) / 2, y, (w + dw) / 2, y + dh), smooth) }
        val gold = 0xFFD9B45B.toInt(); val g = GLYPH[s.hour.ruler] ?: ""
        if (b == null) { val t = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gold; textAlign = Paint.Align.CENTER; textSize = w * .5f }; c.drawText(g, w / 2f, h * .5f, t) }
        if (words(ctx)) { val y = h - foot * .62f; val gap = w * .8f / 11f
            for (i in 0..11) { val x = w * .1f + gap * i; val on = i == beadOf(s.hour); val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gold; style = if (on) Paint.Style.FILL else Paint.Style.STROKE; strokeWidth = w * .003f; alpha = if (on) 255 else 150 }; c.drawCircle(x, y, if (on) w * .016f else w * .009f, p) }
            val t = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF1E6C8.toInt(); textAlign = Paint.Align.CENTER; textSize = w * .038f; typeface = Typeface.SERIF; setShadowLayer(w * .01f, 0f, 0f, Color.BLACK) }
            c.drawText("$g  Hour of ${named(s.hour.ruler)} until ${s.hour.end.format(CLOCK)}", w / 2f, y + w * .075f, t) } }
    fun named(p: String) = if (p == "Sun" || p == "Moon") "the $p" else p
    /** Which of the twelve hours of its day or its night this is, from 0 (the engine counts 1 to 24 from sunrise). */
    fun beadOf(h: PlanetaryHour): Int = Math.floorMod(h.index - 1, 12)

    fun chooser(ctx: Context) { val one = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, ComponentName(ctx, HourWallService::class.java)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(one) }.recoverCatching { ctx.startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure { android.widget.Toast.makeText(ctx, "This phone offers no living wallpapers. Use the still picture below.", android.widget.Toast.LENGTH_LONG).show() } }
    fun isLive(ctx: Context) = runCatching { WallpaperManager.getInstance(ctx).wallpaperInfo?.serviceName == HourWallService::class.java.name }.getOrDefault(false)

    // ── the still picture, set anew at each hour ───────────────────────────────────────────────────────────────────
    /** 0 off, else the wallpaper manager's own flags: home, lock, or both. */
    fun still(ctx: Context) = sp(ctx).getInt("still", 0)
    fun setStill(ctx: Context, which: Int) { sp(ctx).edit().putInt("still", which).apply(); if (which == 0) arm(ctx) else Thread { fire(ctx) }.start() }
    private fun pi(ctx: Context) = PendingIntent.getBroadcast(ctx, 7321, Intent(ctx, HourWallReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    fun arm(ctx: Context) { val am = ctx.getSystemService(AlarmManager::class.java); am.cancel(pi(ctx)); if (still(ctx) == 0) return
        runCatching { Settings.load(ctx); val at = AstroEngine().currentHour(ZonedDateTime.now(Settings.current.zone)).end.plusSeconds(20).toInstant().toEpochMilli()
            if (ReshAlerts.exactAllowed(ctx)) am.setExactAndAllowWhileIdle(AlarmManager.RTC, at, pi(ctx)) else am.setAndAllowWhileIdle(AlarmManager.RTC, at, pi(ctx)) } }
    fun fire(ctx: Context) { val which = still(ctx); if (which != 0) runCatching { val m = ctx.resources.displayMetrics; val b = Bitmap.createBitmap(m.widthPixels, m.heightPixels, Bitmap.Config.ARGB_8888); paint(ctx, Canvas(b), b.width, b.height, now(ctx)); WallpaperManager.getInstance(ctx).setBitmap(b, null, true, which) }; arm(ctx) }
}

class HourWallReceiver : BroadcastReceiver() { override fun onReceive(ctx: Context, i: Intent) { val r = goAsync(); Thread { try { CrashLog.guard(ctx, "Wallpaper of the hour") { if (i.action != null && HourWall.still(ctx) == 0) Unit else HourWall.fire(ctx) } } finally { r.finish() } }.start() } }

/** The living wallpaper: it paints when it becomes visible and again when the hour turns, and does nothing between. */
class HourWallService : WallpaperService() {
    override fun onCreateEngine(): Engine = E()
    private inner class E : Engine() {
        private var t: HandlerThread? = null; private var h: Handler? = null; private var last = ""
        private val again = Runnable { draw() }
        override fun onCreate(holder: SurfaceHolder?) { super.onCreate(holder); t = HandlerThread("hourwall").also { it.start(); h = Handler(it.looper) } }
        override fun onDestroy() { h?.removeCallbacksAndMessages(null); t?.quitSafely(); super.onDestroy() }
        override fun onVisibilityChanged(visible: Boolean) { h?.removeCallbacks(again); if (visible) h?.post(again) }
        override fun onSurfaceChanged(holder: SurfaceHolder?, format: Int, w: Int, hh: Int) { super.onSurfaceChanged(holder, format, w, hh); last = ""; h?.removeCallbacks(again); h?.post(again) }
        override fun onSurfaceDestroyed(holder: SurfaceHolder?) { h?.removeCallbacksAndMessages(null); super.onSurfaceDestroyed(holder) }
        private fun draw() { val s = HourWall.now(this@HourWallService); val key = "${s?.hour?.start}|${s?.title}|${HourWall.words(this@HourWallService)}"
            if (key != last) { var c: Canvas? = null; try { c = surfaceHolder.lockCanvas(); if (c != null) { HourWall.paint(this@HourWallService, c, c.width, c.height, s); last = key } } catch (e: Exception) { CrashLog.save(this@HourWallService, e, "wallpaper of the hour") } finally { c?.let { runCatching { surfaceHolder.unlockCanvasAndPost(it) } } } }
            val wait = s?.let { java.time.Duration.between(ZonedDateTime.now(), it.hour.end).toMillis() + 1500 }?.coerceIn(2000, 7_200_000) ?: 600_000; h?.removeCallbacks(again); if (isVisible) h?.postDelayed(again, wait) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HourWallScreen(back: () -> Unit) {
    val ctx = LocalContext.current; var tick by remember { mutableIntStateOf(0) }; var planet by rememberSaveable { mutableStateOf("") }; val pieces = remember { runCatching { MyPieces.loadAll(ctx).pieces }.getOrDefault(emptyList()) }
    val shown by produceState<HourWall.Shown?>(null, tick) { value = withContext(Dispatchers.IO) { HourWall.now(ctx) } }
    val look by produceState<Bitmap?>(null, shown) { value = withContext(Dispatchers.IO) { shown?.let { s -> runCatching { Bitmap.createBitmap(540, 1170, Bitmap.Config.ARGB_8888).also { HourWall.paint(ctx, Canvas(it), it.width, it.height, s) } }.getOrNull() } } }
    val coming by produceState<List<Pair<PlanetaryHour, String>>>(emptyList(), tick) { value = withContext(Dispatchers.IO) { runCatching { var t = ZonedDateTime.now(Settings.current.zone); List(7) { val s = HourWall.now(ctx, t)!!; t = s.hour.end.plusSeconds(30); s.hour to s.title } }.getOrDefault(emptyList()) } }
    val live = remember(tick) { HourWall.isLive(ctx) }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("Wallpaper of the hour", "Your talisman changes with the planetary hour", Gold, back) }
        item { Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) { look?.let { Image(it.asImageBitmap(), "How the wallpaper looks this hour: ${shown?.title}", Modifier.height(430.dp).border(1.dp, Gold.copy(alpha = .6f)), contentScale = ContentScale.Fit) }
            shown?.let { Text(it.title, Modifier.padding(top = 8.dp), color = Ink, fontSize = 17.sp, lineHeight = 23.sp); Text(it.why, color = Soft, fontSize = 13.sp) }
            Button({ HourWall.chooser(ctx); tick++ }, Modifier.padding(top = 10.dp)) { Text(if (live) "It is your wallpaper. Change where it shows" else "Use it as my wallpaper") }
            Text("Your phone opens its own page, where you choose the home screen, the lock screen or both. It changes by itself from then on.", Modifier.padding(horizontal = 8.dp, vertical = 6.dp), color = Soft, fontSize = 13.sp, lineHeight = 19.sp) } }
        item { Section("Which pictures", Gold) { HourWall.From.entries.forEach { f -> Row(Modifier.fillMaxWidth().clickable { HourWall.setFrom(ctx, f); tick++ }, verticalAlignment = Alignment.CenterVertically) { RadioButton(remember(tick) { HourWall.from(ctx) } == f, { HourWall.setFrom(ctx, f); tick++ }); Text(f.label, color = Ink, fontSize = 15.sp, lineHeight = 21.sp) } }
            Row(verticalAlignment = Alignment.CenterVertically) { Switch(remember(tick) { HourWall.words(ctx) }, { HourWall.setWords(ctx, it); tick++ }); Spacer(Modifier.width(10.dp)); Text("Show the hour and its twelve beads", color = Ink, fontSize = 14.sp) }
            Text("Your rule stands: talismans while the Moon waxes, amulets while it wanes.", Modifier.padding(top = 4.dp), color = Soft, fontSize = 13.sp, lineHeight = 19.sp) } }
        if (coming.isNotEmpty()) item { Section("The next hours", Gold) { coming.forEach { (h, t) -> Text("${h.start.format(CLOCK)}  ${GLYPH[h.ruler] ?: ""} ${h.ruler}: $t", Modifier.padding(vertical = 3.dp), color = Ink, fontSize = 14.sp, lineHeight = 20.sp) } } }
        item { Section("Set a piece under a planet", Gold) { Text("Your statement sigils belong to no planet yet. Choose a planet, then tap the pieces that should appear in its hours.", color = Soft, fontSize = 13.sp, lineHeight = 19.sp)
            FlowRow { CHALDEAN.forEach { p -> FilterChip(planet == p, { planet = if (planet == p) "" else p }, { Text("${GLYPH[p] ?: ""} $p") }, Modifier.padding(end = 6.dp)) } } } }
        if (planet.isNotBlank()) items(pieces.sortedBy { planet !in it.planets }, key = { "w" + it.id + it.dir }) { p -> val own = remember(tick, planet) { p.id in HourWall.given(ctx, planet) }; val already = planet in p.planets
            Row(Modifier.fillMaxWidth().clickable(enabled = !already) { HourWall.give(ctx, planet, p.id, !own); tick++ }.padding(16.dp, 2.dp), verticalAlignment = Alignment.CenterVertically) { Checkbox(already || own, { if (!already) { HourWall.give(ctx, planet, p.id, it); tick++ } }, enabled = !already); Text(p.title + if (already) "  (made for $planet)" else "", color = Ink, fontSize = 15.sp, lineHeight = 21.sp) } }
        item { Section("If your lock screen will not take it", Gold) { Text("Some phones allow a living wallpaper on the home screen only. Then let the app set a still picture at each new hour. The phone may be a few minutes late with it, and the screen can flicker as it changes.", color = Soft, fontSize = 13.sp, lineHeight = 19.sp)
            val st = remember(tick) { HourWall.still(ctx) }; FlowRow { listOf(0 to "Off", WallpaperManager.FLAG_LOCK to "Lock screen", WallpaperManager.FLAG_SYSTEM to "Home screen", (WallpaperManager.FLAG_LOCK or WallpaperManager.FLAG_SYSTEM) to "Both").forEach { (v, l) -> FilterChip(st == v, { HourWall.setStill(ctx, v); tick++ }, { Text(l) }, Modifier.padding(end = 6.dp)) } } } }
        item { Spacer(Modifier.height(40.dp)) }
    }
}
