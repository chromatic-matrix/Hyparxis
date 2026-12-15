package net.magnum.core

import org.junit.Assert.assertTrue
import org.junit.Test

/** WCAG 2.2 contrast (V17 / UI-A11Y): body text 4.5:1 and secondary text and headings 3:1 on every surface of every theme pack. */
class ThemeContrastTest {
    private fun lin(c: Int): Double { val s = c / 255.0; return if (s <= 0.04045) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4) }
    private fun lum(argb: Long): Double = 0.2126 * lin(((argb shr 16) and 0xFF).toInt()) + 0.7152 * lin(((argb shr 8) and 0xFF).toInt()) + 0.0722 * lin((argb and 0xFF).toInt())
    fun ratio(a: Long, b: Long): Double { val x = lum(a); val y = lum(b); return (maxOf(x, y) + 0.05) / (minOf(x, y) + 0.05) }

    @Test fun everyPackIsReadable() {
        val bad = ArrayList<String>()
        for (p in ThemePacks.ALL) for ((sn, surf) in listOf("night" to p.night, "panel" to p.panel, "raised" to p.raised)) {
            ratio(p.ink, surf).let { if (it < 4.5) bad += "${p.key} ink/$sn %.2f".format(it) }
            ratio(p.dim, surf).let { if (it < 3.0) bad += "${p.key} dim/$sn %.2f".format(it) }
            ratio(p.gold, surf).let { if (it < 3.0) bad += "${p.key} gold/$sn %.2f".format(it) }
        }
        assertTrue(bad.joinToString("; "), bad.isEmpty())
    }
}
