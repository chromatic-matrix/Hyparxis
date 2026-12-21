package net.magnum.core

import android.content.Context
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZoneId

/** When you are free to work: whole days off, and on other days the hours outside work (from [dayStart]). Pure, unit-tested. */
data class FreeTime(val offDays: Set<DayOfWeek>, val workStart: LocalTime, val workEnd: LocalTime, val dayStart: LocalTime = LocalTime.of(6, 0)) {
    fun isFree(h: PlanetaryHour): Boolean {
        val a = h.start.toLocalTime(); val b = h.end.toLocalTime()
        if (a.isBefore(dayStart) && b.isBefore(dayStart) && !b.isBefore(a)) return false
        if (h.start.dayOfWeek in offDays) return !a.isBefore(dayStart) || b.isAfter(dayStart)
        val beforeWork = !a.isBefore(dayStart) && !b.isAfter(workStart) && b.isAfter(a)
        val afterWork = !a.isBefore(workEnd)
        return beforeWork || afterWork
    }
    companion object {
        /** The owner's schedule from the plan: Monday and Tuesday off; other days work 11:15 to 21:45. */
        val DEFAULT = FreeTime(setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY), LocalTime.of(11, 15), LocalTime.of(21, 45))
    }
}

/**
 * Shared settings for Astra Operandi and Arcana Magnum (each app keeps its own copy in "magnum_settings").
 * [load] is called by every activity, widget and receiver before calculating, so [current] is never stale.
 */
object Settings {
    @Volatile var current: Place = HOME
    @Volatile var transitOrb = 3.0
    @Volatile var modernVoid = false
    @Volatile var free = FreeTime.DEFAULT
    @Volatile var chimes = true
    @Volatile var voidAlerts = true
    @Volatile var phaseAlerts = true
    @Volatile var briefHour = 6
    @Volatile var font = "system"   // body text: "system" or "garamond"; titles always use Cinzel
    @Volatile var palette = "lumiere"   // "lumiere" = glass panels, nebula and the owner's Lumiere Celestial paints; "classic" = plain night theme
    @Volatile var effects = "full"      // "full" (moving nebula, twinkling stars), "calm" (still nebula), "off" (plain background)
    @Volatile var titleFont = "auto"  // cinzel, cinzel_decorative, uncial, im_fell, unifraktur, medieval_sharp, almendra
    @Volatile var universe = "nebula"   // backdrop world: nebula, aether, crystallum, viridarium, hyperion, kemet, logos (hour colours still tint the glass)
    @Volatile var pack = "midnight"     // base colours: a ThemePacks key
    @Volatile var theme = "ruler"   // "ruler" = colour of the day's planet; otherwise a planet name for a fixed colour
    /** What the activity already multiplied its own text size by (so dialogs grow too); the theme divides it out before applying [textScale]. */
    @Volatile var contextTextScale = 1f
    /** The size for anyone who has not chosen one: 1.2 on a phone since 1.13 (the owner found the text small), 1.0 in tests. */
    val defaultTextScale: Float get() = if (android.os.Build.FINGERPRINT.contains("robolectric")) 1f else 1.2f
    @Volatile var textScale = 1.0f      // larger text: 1.0, 1.15, 1.3, 1.5 (multiplies the phone's own font size)
    @Volatile var journalLock = false   // fingerprint, face or screen lock before journals open
    @Volatile var lockHour = false      // a silent, pinned "Hour of ..." notification shown on the lock screen
    @Volatile var figureEnhanced = true // Figure Atlas shows AI-enhanced versions where they exist (originals one tap away)
    @Volatile var effectsAuto = true
    @Volatile var hiFps = false          // GPU environments at 60 fps instead of 30
    @Volatile var material = "glass"     // card material layer: glass, frosted, brass, stone, crystal, liquid, plain
    @Volatile var ornament = "none"      // decoration layer: none, sacred, hud, deco, kemet, grimoire
    @Volatile var accentHour = false     // headings take the planetary hour's colour    // lower effects automatically on battery saver or when the phone runs hot
    /** The pack used until the owner chooses one (the Suite sets "maxgold" before loading; a stored choice always wins). */
    @Volatile var defaultPack = "midnight"
    @Volatile var nightPack = ""        // colours for the night planetary hours ("" = same as day); [pack] is the day colours

    private fun p(ctx: Context) = ctx.getSharedPreferences("magnum_settings", Context.MODE_PRIVATE)
    fun load(ctx: Context): Settings {
        val s = p(ctx)
        current = runCatching { Place(s.getString("place_name", HOME.name)!!, s.getFloat("lat", HOME.lat.toFloat()).toDouble(),
            s.getFloat("lon", HOME.lon.toFloat()).toDouble(), ZoneId.of(s.getString("zone", HOME.zone.id))) }.getOrDefault(HOME)
        transitOrb = s.getFloat("orb", 3f).toDouble(); modernVoid = s.getBoolean("modern_void", false)
        free = runCatching { FreeTime(s.getString("off_days", "1,2")!!.split(",").filter { it.isNotBlank() }.map { DayOfWeek.of(it.trim().toInt()) }.toSet(),
            LocalTime.parse(s.getString("work_start", "11:15")), LocalTime.parse(s.getString("work_end", "21:45"))) }.getOrDefault(FreeTime.DEFAULT)
        chimes = s.getBoolean("chimes", true); voidAlerts = s.getBoolean("void_alerts", true); phaseAlerts = s.getBoolean("phase_alerts", true)
        briefHour = s.getInt("brief_hour", 6); theme = s.getString("theme", "ruler")!!; font = s.getString("font", "system")!!
        palette = s.getString("palette", "lumiere")!!; effects = s.getString("effects", "full")!!; titleFont = s.getString("title_font", "auto")!!
        universe = s.getString("universe", "nebula")!!; pack = s.getString("pack", null) ?: defaultPack
        textScale = s.getFloat("text_scale", defaultTextScale); journalLock = s.getBoolean("journal_lock", false); nightPack = s.getString("night_pack", "")!!; lockHour = s.getBoolean("lock_hour", false)
        figureEnhanced = s.getBoolean("figure_enhanced", true); effectsAuto = s.getBoolean("effects_auto", true)
        hiFps = s.getBoolean("hi_fps", false); material = s.getString("material", "glass")!!; ornament = s.getString("ornament", "none")!!; accentHour = s.getBoolean("accent_hour", false)
        Natal.load(ctx)
        return this
    }
    fun putFloat(ctx: Context, k: String, v: Float) = p(ctx).edit().putFloat(k, v).apply()
    fun putBool(ctx: Context, k: String, v: Boolean) = p(ctx).edit().putBoolean(k, v).apply()
    fun putString(ctx: Context, k: String, v: String) = p(ctx).edit().putString(k, v).apply()
    fun savePlace(ctx: Context, pl: Place) { p(ctx).edit().putString("place_name", pl.name).putFloat("lat", pl.lat.toFloat()).putFloat("lon", pl.lon.toFloat()).putString("zone", pl.zone.id).apply(); current = pl }
    fun put(ctx: Context, key: String, v: Any) { p(ctx).edit().apply { when (v) { is Boolean -> putBoolean(key, v); is Int -> putInt(key, v); is Float -> putFloat(key, v); is Double -> putFloat(key, v.toFloat()); else -> putString(key, v.toString()) } }.apply(); load(ctx) }

    /** Validates a manual place. Returns an error message, or null if it is usable. */
    fun check(lat: Double?, lon: Double?, zone: String): String? = when {
        lat == null || lat !in -66.0..66.0 -> "Latitude must be between -66 and 66 (planetary hours need a sunrise and sunset every day)."
        lon == null || lon !in -180.0..180.0 -> "Longitude must be between -180 and 180."
        runCatching { ZoneId.of(zone) }.isFailure -> "Unknown time zone. Use a name like America/New_York or Europe/London."
        else -> null
    }
}
