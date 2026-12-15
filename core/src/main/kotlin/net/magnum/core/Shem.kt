package net.magnum.core

/**
 * Shem ha-Mephorash quinance (5°) for a zodiac longitude, in both counts the owner keeps side by side:
 * Golden Dawn count from 0° Leo (his chosen default) and Skinner's A24 count from 0° Aries.
 * The Goetic spirit paired with an angel is the spirit of the same number (the 72-and-72 pairing of the Lemegeton
 * tradition as in Rudd's Goetia, SOL-0065).
 */
object Shem {
    fun gd(lon: Double): Int = ((((lon - 120.0) % 360.0) + 360.0) % 360.0 / 5.0).toInt() + 1
    fun fromAries(lon: Double): Int = (((lon % 360.0) + 360.0) % 360.0 / 5.0).toInt() + 1
    /** 0-based decan index from 0° Aries (36 decans). */
    fun decan(lon: Double): Int = (((lon % 360.0) + 360.0) % 360.0 / 10.0).toInt()
    /**
     * The Goetic spirit of a quinance by the day-and-night-per-decan scheme: the first five degrees of each decan take a day spirit
     * (1-36), the second five its night spirit (37-72). The Golden Dawn count begins at 0° Leo (the owner's default, shown first);
     * Qliphotic Astrology (Duvendack 2020, pdf 94-96) counts from 0° Aries (Bael at 0° Aries).
     */
    fun goeticByDecan(lon: Double, fromLeo: Boolean): Int { val l = ((((lon - if (fromLeo) 120.0 else 0.0) % 360.0) + 360.0) % 360.0)
        val d = (l / 10.0).toInt(); return if ((l % 10.0) < 5.0) d + 1 else d + 37 }
}
