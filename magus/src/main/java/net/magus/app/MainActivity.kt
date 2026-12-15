package net.magus.app

import android.Manifest
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import net.magnum.core.Settings
import net.magnum.ui.AppStyle
import net.magnum.ui.Brass
import net.magnum.ui.MagnumTheme
import android.app.AlertDialog
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import java.time.Instant

class MainActivity : ComponentActivity() {
    private lateinit var web: WebView
    private var speech: SpeechBridge? = null
    private val handler = Handler(Looper.getMainLooper())
    private var status by mutableStateOf<DeckStatus?>(null)
    private var page by mutableStateOf("practice.html")

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Notify.channels(this)
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        AppStyle.defaultTitle = "cinzel"; Settings.load(this)
        web = WebView(this).apply {
            settings.javaScriptEnabled = true; settings.domStorageEnabled = true; settings.allowFileAccess = false   // bundled pages load from android_asset without it (audit F-03)
            settings.databaseEnabled = true; webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                // Audit F-03: only the bundled pages may load here, because this view carries the speech and sky bridges.
                // Any other address (the pages link to three outside sites) opens in the phone's browser instead.
                override fun shouldOverrideUrlLoading(view: WebView, request: android.webkit.WebResourceRequest): Boolean {
                    val u = request.url ?: return true
                    if (u.toString().startsWith("file:///android_asset/")) return false
                    if (u.scheme == "https" || u.scheme == "http") runCatching { startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, u).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    return true
                }
                override fun onPageFinished(view: WebView, url: String?) {   // nebula glass theme layer (assets/magus_theme.js); pages unchanged
                    url?.let { u -> page = u.substringAfterLast('/').substringBefore('#') }
                    val js = runCatching { assets.open("magus_theme.js").bufferedReader().readText() }.getOrNull() ?: return
                    view.evaluateJavascript(js, null)
                }
            }
            setBackgroundColor(Color.TRANSPARENT)
            // explicit full size: inside Compose an AndroidView defaults to WRAP_CONTENT, and a wrap-content WebView reports
            // a wrong viewport height, so pages sized in vh (Tree of Life, Memory graph 3D, Solar system, Mind map) collapsed (1.20.1)
            layoutParams = android.view.ViewGroup.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.MATCH_PARENT)
        }
        speech = SpeechBridge(this, web).also { web.addJavascriptInterface(it, "MagusTTS") }
        web.addJavascriptInterface(CosmosBridge(), "MagusCosmos")
        setContent { MagnumTheme(Brass) { Column(Modifier.fillMaxSize().statusBarsPadding()) {
            InstrumentDeck(status, page, PAGES, { web.loadUrl("file:///android_asset/$it") }, doors(), menu())
            AndroidView({ web }, Modifier.fillMaxWidth().weight(1f))
        } } }
        web.loadUrl("file:///android_asset/" + (linkPage(intent) ?: getSharedPreferences("magus", Context.MODE_PRIVATE).getString("page", "practice.html")))
        Notify.schedule(this)
        if (intent?.data?.host == "abramelin") startActivity(android.content.Intent(this, RegimenActivity::class.java))
        if (intent?.data?.host == "grades") startActivity(android.content.Intent(this, GradeActivity::class.java))
        if (intent?.data?.host == "bardon") startActivity(android.content.Intent(this, StepsActivity::class.java))
        if (intent?.data?.host == "brief") web.post { briefDialog() }
        tick()
    }

    /** Deep links: magus://practice, magus://cosmos, magus://clock, magus://sigils. */
    private fun linkPage(i: android.content.Intent?): String? = when (i?.data?.host) { "practice" -> "practice.html"; "cosmos" -> "cosmos.html"; "clock" -> "clock.html"; "sigils" -> "sigil.html"; else -> null }
    override fun onNewIntent(intent: android.content.Intent) { super.onNewIntent(intent); if (intent.data?.host == "abramelin") startActivity(android.content.Intent(this, RegimenActivity::class.java)); if (intent.data?.host == "grades") startActivity(android.content.Intent(this, GradeActivity::class.java)); if (intent.data?.host == "bardon") startActivity(android.content.Intent(this, StepsActivity::class.java)); if (intent.data?.host == "brief") briefDialog(); linkPage(intent)?.let { web.loadUrl("file:///android_asset/$it") } }

    /** Mini briefing for today from the shared engine: day, hour, Moon, void of course. */
    private fun briefDialog() {
        val text = try {
            val s = Hours.settings(this); val now = Instant.now(); val (day, i) = Hours.at(now, s); val h = day.hours[i]; val m = Hours.moon(now, s)
            val free = day.hours.filter { it.end.isAfter(now) && Hours.isFree(it.start, s) }.take(6).joinToString("\n") { "  ${Hours.hm(it.start, s.zone)}  ${Hours.GL[it.planet]} ${it.planet}: ${Hours.USE[it.planet]}" }
            "Day of ${day.ruler}: ${Hours.WORD[day.ruler]}\nNow: ${h.planet} hour until ${Hours.hm(h.end, s.zone)}\n" +
            "Moon: ${m.phaseName}, ${m.illuminatedPercent}% lit, in ${m.sign}\n" +
            (m.void?.let { v -> "Void of course: ${Hours.hm(v.start.toInstant(), s.zone)} to ${Hours.hm(v.end.toInstant(), s.zone)}${if (m.voidNow) " (now: avoid starting new work)" else ""}\n" } ?: "") +
            "\nTransits to your chart:\n" + net.magnum.core.Natal.transits(Hours.engine(s), now.atZone(s.zone)).take(4).joinToString("\n") { "  ${it.transiting} ${it.aspect} natal ${it.natal} (%.1f°, ${if (it.applying) "applying" else "separating"})".format(it.orb) } +
            "\n\n" + Brief.lines(Hours.engine(s), now.atZone(s.zone), Brief.trackers(this)).drop(2).joinToString("\n") +
            "\n\nNext free hours:\n$free"
        } catch (e: Exception) { "Today's data is unavailable (${e.javaClass.simpleName})." }
        AlertDialog.Builder(this).setTitle("Today").setMessage(text).setPositiveButton("OK", null).show()
    }

    private fun tick() {
        status = runCatching { val s = Hours.settings(this); val now = Instant.now(); val (day, i) = Hours.at(now, s); val h = day.hours[i]
            DeckStatus(day.ruler, Hours.WORD[day.ruler] ?: "", h.planet, ((h.end.epochSecond - now.epochSecond) / 60).toInt(),
                ((now.epochSecond - h.start.epochSecond).toFloat() / (h.end.epochSecond - h.start.epochSecond).coerceAtLeast(1)), Hours.isFree(now, s),
                day.hours.getOrNull(i + 1)?.planet) }.getOrNull()
        handler.removeCallbacksAndMessages(null); handler.postDelayed({ tick() }, 30_000)
    }

    private fun open(link: String) = try { startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(link))) }
        catch (e: Exception) { android.widget.Toast.makeText(this, "That app is not installed.", android.widget.Toast.LENGTH_SHORT).show() }
    private fun go(cls: Class<*>, book: String? = null) = startActivity(android.content.Intent(this, cls).apply { book?.let { putExtra("book", it) } })
    /** Quick doors shown as glass chips under the page tabs. */
    private fun doors(): List<Door> = listOf(
        Door("☉", "Brief") { briefDialog() }, Door("✧", "Astra: sky") { open("astra://today") }, Door("✠", "Arcana") { open("arcana://today") },
        Door("✡", "Abramelin") { go(RegimenActivity::class.java) }, Door("△", "Grades") { go(GradeActivity::class.java) },
        Door("ᛟ", "Nine Doors") { go(GradeActivity::class.java, "ninedoors") }, Door("◈", "Bardon") { go(StepsActivity::class.java) }, Door("📜\uFE0E", "Full texts") { go(TextsActivity::class.java) }, Door("⛤", "Talisman") { go(TalismanActivity::class.java) }, Door("◉", "Scry") { go(ScryActivity::class.java) }, Door("✡", "Amulets") { go(AmuletActivity::class.java) })
    private fun menu(): List<Door> = listOf(
        Door("⌂", "Observatory (home)") { startActivity(android.content.Intent(this, ObservatoryActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP)) },
        Door("⏾", "Chimes and work hours") { settingsDialog() }, Door("⇩", "Backup and restore") { backupDialog() })

    override fun onPause() { super.onPause(); web.url?.let { u -> getSharedPreferences("magus", Context.MODE_PRIVATE).edit().putString("page", u.substringAfterLast('/').substringBefore('#')).apply() } }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { if (web.canGoBack()) web.goBack() else super.onBackPressed() }

    private fun settingsDialog() {
        val p = getSharedPreferences("magus", Context.MODE_PRIVATE)
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(40, 20, 40, 0) }
        fun field(hint: String, v: String) = EditText(this).apply { this.hint = hint; setText(v); box.addView(this) }
        val lat = field("Latitude", p.getFloat("lat", net.magnum.core.HOME.lat.toFloat()).toString())
        val lon = field("Longitude", p.getFloat("lon", net.magnum.core.HOME.lon.toFloat()).toString())
        val zone = field("Time zone", p.getString("zone", "America/New_York") ?: "")
        val days = field("Work days (0=Sun..6=Sat)", p.getString("workdays", "1,2,3,4,5") ?: "")
        val from = field("Work from (HH:MM)", "%02d:%02d".format(p.getInt("workFrom", 750) / 60, p.getInt("workFrom", 750) % 60))
        val to = field("Work to (HH:MM)", "%02d:%02d".format(p.getInt("workTo", 1230) / 60, p.getInt("workTo", 1230) % 60))
        val en = CheckBox(this).apply { text = "Chime at each planetary hour"; isChecked = p.getBoolean("enabled", true); box.addView(this) }
        val fo = CheckBox(this).apply { text = "Only in free time (silent at work)"; isChecked = p.getBoolean("freeOnly", true); box.addView(this) }
        fun mins(s: String) = s.split(":").let { (it[0].toIntOrNull() ?: 0) * 60 + (it.getOrNull(1)?.toIntOrNull() ?: 0) }
        AlertDialog.Builder(this).setTitle("Magus settings").setView(box).setPositiveButton("Save") { _, _ ->
            p.edit().putFloat("lat", lat.text.toString().toFloatOrNull() ?: net.magnum.core.HOME.lat.toFloat()).putFloat("lon", lon.text.toString().toFloatOrNull() ?: net.magnum.core.HOME.lon.toFloat())
                .putString("zone", zone.text.toString()).putString("workdays", days.text.toString())
                .putInt("workFrom", mins(from.text.toString())).putInt("workTo", mins(to.text.toString()))
                .putBoolean("enabled", en.isChecked).putBoolean("freeOnly", fo.isChecked).apply()
            Notify.schedule(this); tick()
        }.setNegativeButton("Cancel", null).show()
    }

    private fun backupDialog() {
        AlertDialog.Builder(this).setTitle("Backup and restore")
            .setMessage("Saves your trackers, logs and settings to a zip file you choose (keep a copy in Google Drive). Restoring replaces the current data and closes the app.")
            .setPositiveButton("Back up") { _, _ -> startActivityForResult(android.content.Intent(android.content.Intent.ACTION_CREATE_DOCUMENT).addCategory(android.content.Intent.CATEGORY_OPENABLE)
                .setType("application/zip").putExtra(android.content.Intent.EXTRA_TITLE, "magus-backup-${java.time.LocalDate.now()}.zip"), 41) }
            .setNeutralButton("Restore…") { _, _ -> startActivityForResult(android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT).addCategory(android.content.Intent.CATEGORY_OPENABLE).setType("*/*"), 42) }
            .setNegativeButton("Cancel", null).show()
    }
    @Deprecated("platform API") override fun onActivityResult(req: Int, res: Int, data: android.content.Intent?) {
        super.onActivityResult(req, res, data)
        val uri = data?.data ?: return
        if (res != RESULT_OK) return
        val msg = runCatching { if (req == 41) "Saved ${net.magnum.core.DataBackup.export(this, uri)} files." else "Restored ${net.magnum.core.DataBackup.restore(this, uri)} files. The app will close; reopen it." }
            .getOrElse { "Failed: ${it.message}" }
        AlertDialog.Builder(this).setMessage(msg).setPositiveButton("OK") { _, _ -> if (req == 42 && msg.startsWith("Restored")) { finishAffinity(); android.os.Process.killProcess(android.os.Process.myPid()) } }.show()
    }
    override fun onDestroy() { speech?.shutdown(); super.onDestroy() }
}
