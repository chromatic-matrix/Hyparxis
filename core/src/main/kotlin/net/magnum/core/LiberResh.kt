package net.magnum.core

import java.time.LocalDate
import java.time.ZonedDateTime

/**
 * Liber Resh vel Helios (DISCOVERED_FEATURES_UPDATE 2026-12-14, build-next #1; record ARCHIVE-BOOK-SOL-0077, app_features#3, rituals#34,
 * correspondences#98, #106, #108, #110, #112). The four daily adorations of the Sun: dawn facing East, noon facing South, sunset facing West,
 * midnight facing North. The adoration words are Crowley's (The Equinox I:6, 1911, public domain) as Savedow reprints them, The Magician's
 * Workbook pp. 247-249; the god-form for each station is Savedow's footnote; the god-form descriptions are his Appendix B, pp. 242-246.
 * Only the reprint's footnote marks are dropped from the words.
 */
object LiberResh {
    const val SOURCE = "Steve Savedow, The Magician's Workbook, pp. 247-249 (Crowley's Liber Resh vel Helios, The Equinox I:6, 1911, public domain)"
    data class Station(val key: String, val name: String, val at: ZonedDateTime, val facing: String, val adored: String, val words: String,
                       val godForm: String, val godFormLook: String, val sign: String, val note: String = "")
    private data class Fixed(val key: String, val name: String, val facing: String, val adored: String, val words: String, val godForm: String, val look: String, val sign: String, val note: String = "")
    private val FIXED = listOf(
        Fixed("dawn", "Dawn", "East", "Ra",
            "Let him greet the Sun at dawn, facing East, giving the sign of his grade. And let him say in a loud voice: Hail unto Thee who art Ra in Thy rising, even unto Thee who art Ra in Thy strength, who travellest over the Heavens in Thy bark at the Uprising of the Sun. Tahuti standeth in His splendour at the prow, and RaHoor abideth at the helm. Hail unto Thee from the Abodes of Night!",
            "Shu", "black nemyss bound at the brow with a gold band with a tall white feather; collar gold banded scarlet; white tunic to the feet; violet ornaments; indigo-blue eyes; dark purple beard",
            "the sign of Shu supporting the sky"),
        Fixed("noon", "Noon", "South", "Ahathoor",
            "Also at Noon, let him greet the Sun, facing South, giving the sign of his grade. And let him say in a loud voice: Hail unto Thee who art Ahathoor in Thy triumphing, even unto Thee who art Ahathoor in Thy beauty, who travellest over the heavens in Thy bark at the Mid-course of the Sun. Tahuti standeth in His splendour at the prow, and RaHoor abideth at the helm. Hail unto Thee from the Abodes of Morning!",
            "Thoum-aesh-neith", "red crown flanked by two feathers barred green and black over vulture headdress red and green; collar red and green; red tunic to the feet",
            "the sign of the goddess Thoum-aesh-neith", "Savedow's footnote gives this god-form as for the afternoon."),
        Fixed("sunset", "Sunset", "West", "Tum",
            "Also, at Sunset, let him greet the Sun, facing West, giving the sign of his grade. And let him say in a loud voice: Hail unto Thee who art Tum in Thy setting, even unto Thee who art Tum in Thy joy, who travellest over the heavens in Thy bark at the Down-going of the Sun. Tahuti standeth in His splendour at the prow, and RaHoor abideth at the helm. Hail unto Thee from the Abodes of Day!",
            "Auramoth", "blue crown with gold plume over vulture headdress orange and blue; collar orange and blue; blue tunic to the feet",
            "the sign of the goddess Auramoth"),
        Fixed("midnight", "Midnight", "North", "Khephra",
            "Lastly, at Midnight, let him greet the Sun, facing North, giving the sign of his grade, and let him say in a loud voice: Hail unto Thee who art Khephra in Thy hiding, even unto Thee who art Khephra in Thy silence, who travellest over the heavens in Thy bark at the Midnight hour of the Sun. Tahuti standeth in His splendour at the prow, and RaHoor abideth at the helm. Hail unto Thee from the Abodes of Evening!",
            "Apophis", "black reptilian head; nemyss olive-green and russet; collar russet and citrine; black body and tail; white apron striped russet; no ornaments",
            "the sign of Set fighting"),
    )
    /** Said after every station (Crowley's paragraphs 5 to 7). */
    const val AFTER = "And after each of these invocations thou shalt give the sign of silence [\"The sign of Harpocrates\"] and afterward thou shalt perform the adoration that is taught thee by thy Superior. And then do thou compose Thyself to holy meditation.\n\n" +
        "Also it is better if in these adorations thou assume the God-form of Whom thou adorest, as if thou didst unite with Him in the adoration of That which is beyond Him.\n\n" +
        "Thus shalt thou ever be mindful of the Great Work which thou hast undertaken to perform, and thus shalt thou be strengthened to pursue it unto the attainment of the Stone of the Wise, the Summum Bonum, True Wisdom and Perfect Happiness."
    /** Harpocrates, for the Sign of Silence (Appendix B, pp. 242-246). */
    const val HARPOCRATES = "translucent emerald green face and body, blue eyes, blue hair, tall double crown red and white, collar yellow and blue, waistcloth yellow and blue with mauve girdle, lion's tail; sign of Silence"
    /** What the record does not give, said once on screen. */
    const val NOT_GIVEN = "The record does not describe the grade signs or the adoration taught by a Superior; it gives the god-form signs by name only."

    /** The four stations of [date] at the engine's place: sunrise, the Sun on the meridian, sunset, and the Sun's lower transit after that sunset. */
    fun stations(eng: AstroEngine, date: LocalDate): List<Station> {
        val times = listOf(eng.sunEvent(date, true), eng.sunTransit(date, true), eng.sunEvent(date, false), eng.sunTransit(date, false))
        return FIXED.zip(times) { f, t -> Station(f.key, f.name, t, f.facing, f.adored, f.words, f.godForm, f.look, f.sign, f.note) }
    }

    /** The next station strictly after [now] (yesterday's midnight station may still lie ahead in the small hours). */
    fun next(eng: AstroEngine, now: ZonedDateTime): Station {
        val d = now.withZoneSameInstant(eng.place.zone).toLocalDate()
        return (-1L..1L).flatMap { stations(eng, d.plusDays(it)) }.filter { it.at.isAfter(now) }.minBy { it.at }
    }
}
