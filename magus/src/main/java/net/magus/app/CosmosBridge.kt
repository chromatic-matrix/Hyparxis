package net.magus.app

import android.webkit.JavascriptInterface
import net.magnum.core.AstroEngine
import net.magnum.core.Daily
import net.magnum.core.Palette
import org.json.JSONArray
import org.json.JSONObject
import java.time.Duration
import java.time.ZonedDateTime

/** Gives Magus pages the planetary-hour colours for the nebula glass theme (same model as Astra/Arcana: core Palette). */
class CosmosBridge {
    @JavascriptInterface fun now(lumiere: Boolean): String = runCatching {
        val eng = AstroEngine(); val now = ZonedDateTime.now(eng.place.zone)
        val h = eng.currentHour(now); val n = eng.currentHour(h.end.plusSeconds(1)); val day = eng.dayRuler(Daily.planetaryDate(eng, now))
        val f = Duration.between(h.start, now).seconds.toDouble() / Duration.between(h.start, h.end).seconds.coerceAtLeast(1)
        val g = Palette.glass(h.ruler, n.ruler, day, f, lumiere)
        fun hex(c: Long) = "#%06X".format(c and 0xFFFFFF)
        JSONObject().put("hour", h.ruler).put("next", n.ruler).put("day", day).put("fraction", f)
            .put("tint", hex(g.tint)).put("edge", JSONArray(g.edge.map(::hex))).put("nebula", JSONArray(g.nebula.map(::hex)))
            .put("hourColour", hex(Palette.hourColour(h.ruler, n.ruler, f))).toString()
    }.getOrDefault("{}")
}
