package net.magnum.suite

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import net.magnum.core.AstroEngine
import net.magnum.core.Settings
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/** Quick Settings tile: "Hour of Venus · until 3:42 PM"; tapping opens Today. Refreshed whenever the shade is opened. */
class HourTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        val t = qsTile ?: return
        runCatching { Settings.load(this); val now = ZonedDateTime.now(Settings.current.zone); val h = AstroEngine().currentHour(now)
            t.label = "Hour of ${h.ruler}"
            if (Build.VERSION.SDK_INT >= 29) t.subtitle = "until " + h.end.format(DateTimeFormatter.ofPattern("h:mm a"))
            t.state = Tile.STATE_ACTIVE; t.updateTile() }
    }
    override fun onClick() {
        super.onClick()
        val i = Intent(this, SuiteActivity::class.java).putExtra("area", "TODAY").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= 34) startActivityAndCollapse(PendingIntent.getActivity(this, 0, i, PendingIntent.FLAG_IMMUTABLE))
        else @Suppress("DEPRECATION") startActivityAndCollapse(i)
    }
}

/** Choose the launcher icon (owner choice C9): enables one icon alias and disables the others. */
object SuiteIcons {
    val ALL = listOf("Painted winged scarab" to "IconPaintedScarab", "Painted star and eye" to "IconPaintedStar", "Painted temple door" to "IconPaintedTemple", "Painted book and star" to "IconPaintedBook",
        "Hexagram" to "IconHexagram", "Crescent Moon" to "IconMoon", "Sun" to "IconSun", "Pentagram" to "IconPentagram", "Heptagram" to "IconHeptagram",
        "Tree of Life" to "IconTreeOfLife", "Seed of Life" to "IconSeedOfLife", "Winged sun disk" to "IconWingedDisk", "Enochian Un" to "IconEnochian")
    fun current(ctx: Context): String = ALL.firstOrNull { (_, a) -> ctx.packageManager.getComponentEnabledSetting(ComponentName(ctx, "net.magnum.suite.$a")).let {
        it == PackageManager.COMPONENT_ENABLED_STATE_ENABLED || (it == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && a == "IconHexagram") } }?.second ?: "IconHexagram"
    /** Once only (1.11): move to the painted scarab icon; the owner asked for the app icon to be upgraded. Any later choice in Settings stands. */
    fun adoptPaintedOnce(ctx: Context) {
        val p = ctx.getSharedPreferences("suite_icons", 0); if (p.getBoolean("painted_v1", false)) return
        runCatching { choose(ctx, "IconPaintedScarab"); p.edit().putBoolean("painted_v1", true).apply() }
    }
    fun choose(ctx: Context, alias: String) {
        ALL.forEach { (_, a) -> ctx.packageManager.setComponentEnabledSetting(ComponentName(ctx, "net.magnum.suite.$a"),
            if (a == alias) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP) }
    }
}
