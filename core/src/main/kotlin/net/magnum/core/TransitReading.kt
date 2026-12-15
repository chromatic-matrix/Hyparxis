package net.magnum.core

import kotlin.math.abs

/**
 * What a transit means for practice (owner request 14 Dec 2026). Composed from the traditional significations of the planets and of
 * the aspects (benefic/malefic, harmonious/hard), the natal point's own matters and its house; offered as working guidance, labelled
 * as composed, not quoted. Your books' own readings are shown beside it where they exist.
 *
 * Second part (same day): the ranked daily transit list. From natal longitudes (planets, Ascendant, Midheaven), whole-sign houses
 * from the Ascendant, and the transiting longitudes with their daily speeds, it finds each Ptolemaic aspect in orb, says whether it is
 * applying or separating (retrograde motion included), estimates the days to or since exact, places it in the houses, weighs it for
 * ranking and composes a reading. Pure Kotlin: the caller supplies the positions (see [Moving]).
 */
object TransitReading {
    val NATURE = mapOf(
        "Sun" to "vitality, will, honour, the centre of the self", "Moon" to "the body, moods, habits, the people and the public",
        "Mercury" to "mind, speech, study, letters, trade and travel", "Venus" to "love, beauty, pleasure, art, harmony and money that comes easily",
        "Mars" to "drive, courage, conflict, cutting and heat", "Jupiter" to "growth, favour, faith, teachers, abundance",
        "Saturn" to "limits, time, duty, endurance, loss and structure", "Uranus" to "sudden change, liberation, the unexpected",
        "Neptune" to "dissolving, dreams, vision, confusion and devotion", "Pluto" to "deep transformation, power, endings and renewal",
        "Ascendant" to "the body and how you meet the world", "Midheaven" to "career, standing and life's direction")
    private val BENEFIC = setOf("Venus", "Jupiter"); private val MALEFIC = setOf("Mars", "Saturn")
    private val HARD = setOf("square", "opposite", "opposition"); private val SOFT = setOf("trine", "sextile")
    data class Meaning(val headline: String, val meaning: String, val practice: String, val tone: Int)  // tone: +1 easy, 0 mixed, -1 hard
    fun read(transiting: String, aspect: String, natal: String, applying: Boolean): Meaning {
        val a = aspect.lowercase(); val conj = a.startsWith("conj")
        val tone = when { a in SOFT -> if (transiting in MALEFIC) 0 else 1; a in HARD -> if (transiting in BENEFIC) 0 else -1; conj -> when (transiting) { in BENEFIC -> 1; in MALEFIC -> -1; else -> 0 }; else -> 0 }
        val tn = NATURE[transiting] ?: transiting.lowercase(); val nn = NATURE[natal] ?: natal.lowercase()
        val how = when { conj -> "joins and colours"; a in SOFT -> "flows easily into"; a in HARD -> "presses on and tests"; else -> "touches" }
        val headline = "$transiting ${if (applying) "coming to" else "leaving"} ${a.replaceFirstChar { it.uppercase() }} your $natal"
        val meaning = "The transiting planet of $tn $how your natal $natal ($nn). " + when (tone) {
            1 -> "A help: what $natal signifies is supported now."
            -1 -> "A strain: what $natal signifies meets resistance; it rewards patience and care rather than force."
            else -> "Mixed: real movement, with something to manage." } + if (applying) " Applying: building toward exact." else " Separating: the peak has passed."
        val practice = when {
            tone == 1 && transiting in BENEFIC -> "Good time for rites of $transiting and of $natal (planetary invocation, talisman, petition) in their hours, especially toward exact."
            tone == 1 -> "Work with the flow: rites of $natal in its hour; study and plan the matters of $transiting."
            tone == -1 && transiting == "Saturn" -> "Banishing and protection (LBRP, Saturn's virtue of patience); avoid new talismans for $natal's matters until it separates; let structure and discipline be the work."
            tone == -1 && transiting == "Mars" -> "Banish before work; no rites of anger or binding now; channel the heat into a Mars rite for courage done with full protection, or into physical practice."
            tone == -1 -> "Keep to banishing, cleansing and steady daily practice; put elections for $natal's matters after the aspect separates."
            transiting in setOf("Uranus", "Neptune", "Pluto") -> "A long passage: keep a journal of what shifts in $natal's matters; divination and meditation over petitioning."
            else -> "Note what rises in $natal's matters; act on it in the hour of $natal or $transiting." }
        return Meaning(headline, meaning, practice, tone)
    }

    // ── The ranked daily list ───────────────────────────────────────────────────────────────────────────────────────────

    /** A transiting body: ecliptic longitude (degrees), speed in degrees per day (negative = retrograde), and the speed a day later
     *  (used only to tell which way a station turns; defaults to the same speed). */
    data class Moving(val lon: Double, val speed: Double, val speedNext: Double = speed)

    /** One transit to the natal chart. [days] is the estimated days to exact (applying) or since exact (separating), from the present
     *  speed (a straight-line estimate); null when the body is at a station and the estimate would mislead. */
    data class Hit(val transiting: String, val aspect: String, val natal: String, val angle: Double, val orb: Double, val applying: Boolean, val days: Double?,
                   val retrograde: Boolean, val stationary: Boolean, val transitLon: Double, val transitHouse: Int, val natalLon: Double, val natalHouse: Int,
                   val ruledHouses: List<Int>, val weight: Double, val tone: Int, val headline: String, val reading: String, val practice: String) {
        val tight: Boolean get() = orb <= TIGHT
    }

    /** An ingress (sign and, with whole-sign houses, natal house change) or a station. [days]: until it happens (negative = already happened). */
    data class Flag(val kind: String, val body: String, val days: Double, val text: String)

    /** The five Ptolemaic aspects. */
    val ASPECTS = listOf(0.0 to "conjunct", 60.0 to "sextile", 90.0 to "square", 120.0 to "trine", 180.0 to "opposite")
    /**
     * Orb in degrees by transiting body. Tighter for the fast bodies, whose contacts form and pass within hours or days; wider for
     * Jupiter and Saturn, whose contacts are felt over weeks; the outer planets are kept at 2° because at their speed even that spans
     * months. The Moon is also counted within orb when its contact perfects within [MOON_WINDOW_DAYS] of the moment, so a day's
     * lunar contacts are not missed at a single instant.
     */
    val ORB = mapOf("Moon" to 1.5, "Mercury" to 1.5, "Venus" to 1.5, "Sun" to 2.0, "Mars" to 2.0, "Jupiter" to 3.0, "Saturn" to 3.0,
        "Uranus" to 2.0, "Neptune" to 2.0, "Pluto" to 2.0)
    const val MOON_WINDOW_DAYS = 0.5
    /** "Tight" in the screen's filter: within one degree. */
    const val TIGHT = 1.0
    /** Mean daily motion (degrees/day), for station detection: a planet is stationary when slower than a tenth of it. */
    val MEAN_SPEED = mapOf("Mercury" to 1.383, "Venus" to 1.2, "Mars" to 0.524, "Jupiter" to 0.083, "Saturn" to 0.034, "Uranus" to 0.012, "Neptune" to 0.006, "Pluto" to 0.004)
    /** Ranking: slower transiting bodies count for more (their transits last longer and mark longer chapters). */
    val SLOWNESS = mapOf("Pluto" to 10.0, "Neptune" to 9.0, "Uranus" to 8.0, "Saturn" to 7.0, "Jupiter" to 6.0, "Mars" to 4.0, "Sun" to 3.0,
        "Venus" to 2.5, "Mercury" to 2.5, "Moon" to 1.0)
    /** Ranking: the luminaries and the angles count for more as natal points. */
    val POINT_WEIGHT = mapOf("Sun" to 1.5, "Moon" to 1.5, "Ascendant" to 1.5, "Midheaven" to 1.5)
    val ASPECT_WEIGHT = mapOf("conjunct" to 1.25, "opposite" to 1.15, "square" to 1.15, "trine" to 1.0, "sextile" to 0.85)

    /** What the transiting planet does to what it touches (keywords, traditional and, for the outer three, modern). */
    val DOES = mapOf("Sun" to "illuminates, brings to notice and gives vitality to", "Moon" to "stirs the feelings and the daily round around",
        "Mercury" to "brings talk, news, errands and thought to", "Venus" to "softens, pleases and draws people and comforts toward",
        "Mars" to "heats, hurries, sharpens and provokes", "Jupiter" to "enlarges, blesses and opens doors for",
        "Saturn" to "slows, tests, weighs and gives form to", "Uranus" to "jolts, frees and suddenly changes",
        "Neptune" to "dissolves, idealises and blurs", "Pluto" to "deepens, empowers and transforms at the root")
    /** The nature of each aspect as the tradition reads it. */
    val ASPECT_NATURE = mapOf(
        "conjunct" to "By conjunction the two natures fuse and act as one, for good or ill according to the planets involved.",
        "sextile" to "By sextile an opportunity opens: a door that asks a small effort to walk through.",
        "square" to "By square there is friction: a crisis of action that asks to be met rather than avoided.",
        "trine" to "By trine support flows with ease; the tradition counts it fortunate, best used deliberately.",
        "opposite" to "By opposition the matter comes face to face, often through other people, and asks for balance.")
    /** Weekday of each of the seven planets (the planetary days). */
    val DAY = mapOf("Sun" to "Sunday", "Moon" to "Monday", "Mars" to "Tuesday", "Mercury" to "Wednesday", "Jupiter" to "Thursday", "Venus" to "Friday", "Saturn" to "Saturday")
    val SEVEN = setOf("Sun", "Moon", "Mercury", "Venus", "Mars", "Jupiter", "Saturn")
    val ANGLES = setOf("Ascendant", "Midheaven")

    fun norm(x: Double) = ((x % 360) + 360) % 360
    /** Signed difference a − b in (−180, 180]. */
    fun diff(a: Double, b: Double): Double { val d = norm(a - b); return if (d > 180) d - 360 else d }
    fun signIndex(lon: Double) = (norm(lon) / 30).toInt() % 12
    fun house(lon: Double, asc: Double) = (signIndex(lon) - signIndex(asc) + 12) % 12 + 1
    fun ord(n: Int) = n.toString() + when { n in 11..13 -> "th"; n % 10 == 1 -> "st"; n % 10 == 2 -> "nd"; n % 10 == 3 -> "rd"; else -> "th" }

    /** Whole-sign houses whose sign [point] rules by domicile (traditional seven only; the outer planets and the angles rule none). */
    fun ruledHouses(point: String, asc: Double): List<Int> = (1..12).filter { h -> Dignities.DOMICILE_LORD[(signIndex(asc) + h - 1) % 12] == point }

    fun isStationary(body: String, speed: Double): Boolean = MEAN_SPEED[body]?.let { abs(speed) < it * 0.1 } ?: false

    /** Ranking weight: slowness × point × aspect × tightness (orb against the orb allowed) × applying bonus × station bonus. */
    fun weight(transiting: String, natal: String, aspect: String, orb: Double, allowed: Double, applying: Boolean, stationary: Boolean): Double =
        (SLOWNESS[transiting] ?: 1.0) * (POINT_WEIGHT[natal] ?: 1.0) * (ASPECT_WEIGHT[aspect] ?: 1.0) *
            (0.4 + 0.6 * (1 - (orb / allowed).coerceIn(0.0, 1.0))) * (if (applying) 1.1 else 1.0) * (if (stationary) 1.3 else 1.0)

    /**
     * Every transit in orb, heaviest first. [natal]: natal longitudes by name (planets, and "Ascendant"/"Midheaven" if wanted);
     * [asc]: the natal Ascendant (for whole-sign houses); [sky]: transiting bodies with speeds.
     */
    fun transits(natal: Map<String, Double>, asc: Double, sky: Map<String, Moving>): List<Hit> = buildList {
        for ((t, m) in sky) {
            val station = isStationary(t, m.speed)
            val allowed = maxOf(ORB[t] ?: 2.0, if (t == "Moon") abs(m.speed) * MOON_WINDOW_DAYS else 0.0)
            for ((n, nl) in natal) {
                var best: Triple<Double, String, Double>? = null   // (signed delta to exact, aspect name, angle)
                for ((ang, name) in ASPECTS) for (s in if (ang == 0.0 || ang == 180.0) listOf(1.0) else listOf(1.0, -1.0)) {
                    val d = diff(m.lon, nl + s * ang)
                    if (abs(d) <= allowed && (best == null || abs(d) < abs(best.first))) best = Triple(d, name, ang)
                }
                val (d, name, ang) = best ?: continue
                val orb = abs(d); val moving = abs(m.speed) > 1e-9
                val applying = moving && d * m.speed < 0
                val days = if (!moving || station) null else orb / abs(m.speed)
                add(hit(t, m, n, nl, asc, name, ang, orb, applying, days, station, weight(t, n, name, orb, allowed, applying, station)))
            }
        }
    }.sortedWith(compareByDescending<Hit> { it.weight }.thenBy { it.orb })

    private fun hit(t: String, m: Moving, n: String, nl: Double, asc: Double, aspect: String, angle: Double, orb: Double, applying: Boolean, days: Double?,
                    station: Boolean, w: Double): Hit {
        val tone = read(t, aspect, n, applying).tone
        val th = house(m.lon, asc); val nh = house(nl, asc); val ruled = if (n in SEVEN) ruledHouses(n, asc) else emptyList()
        val headline = "$t ${if (m.speed < 0) "(retrograde) " else ""}$aspect your $n"
        return Hit(t, aspect, n, angle, orb, applying, days, m.speed < 0, station, m.lon, th, nl, nh, ruled, w, tone, headline,
            compose(t, aspect, n, applying, days, m.speed < 0, station, th, nh, ruled, tone), practice(t, aspect, n, applying, tone, asc))
    }

    /** "about 3 days", "about 5 hours", "about 2 months". */
    fun span(days: Double): String = when {
        days < 1.0 / 24 -> "under an hour"; days < 1 -> "about ${Math.round(days * 24).coerceAtLeast(1)} hour${if (Math.round(days * 24) > 1) "s" else ""}"
        days < 45 -> "about ${Math.round(days)} day${if (Math.round(days) > 1) "s" else ""}"
        days < 730 -> "about ${Math.round(days / 30.44)} months"; else -> "more than two years" }

    /** The composed reading: what the transiting planet does, the aspect's nature, what the natal point signifies, the houses, the timing. */
    fun compose(t: String, aspect: String, n: String, applying: Boolean, days: Double?, retro: Boolean, station: Boolean, th: Int, nh: Int, ruled: List<Int>, tone: Int): String {
        val topics = NatalReading.HOUSE_TOPICS
        val nPart = if (n in ANGLES) "your $n (${NATURE[n]})" else "your natal $n, significator of ${NATURE[n] ?: n.lowercase()}"
        val sb = StringBuilder("Transiting $t${if (retro) ", moving retrograde," else ""} ${DOES[t] ?: "touches"} $nPart. ")
        sb.append(ASPECT_NATURE[aspect] ?: "").append(' ')
        sb.append("$t is passing through your ${ord(th)} house (${topics[th - 1]}), where the matter shows itself; ")
        sb.append(when {
            n == "Ascendant" -> "the Ascendant is the cusp of your 1st house, the body and the self."
            n == "Midheaven" -> "the Midheaven falls in your ${ord(nh)} whole-sign house (${topics[nh - 1]}), the summit of the chart: career and standing."
            ruled.isEmpty() -> "your $n stands in your ${ord(nh)} (${topics[nh - 1]}); it rules no house in the traditional scheme, so it speaks through its sign and house."
            else -> "your $n stands in your ${ord(nh)} (${topics[nh - 1]}) and rules your ${ruled.joinToString(" and ") { "${ord(it)} (${topics[it - 1]})" }}, so these are the matters touched." })
        sb.append(' ').append(when (tone) { 1 -> "The tradition counts this a help to what $n signifies."
            -1 -> "The tradition counts this a strain on what $n signifies: it rewards patience and care over force."
            else -> "Mixed in nature: real movement, with something to manage." })
        sb.append(' ').append(when {
            station -> "$t is at a station, nearly motionless: the tradition reads a station on a natal point as long and emphatic; timing is uncertain."
            days == null -> ""
            applying -> "Applying: ${span(days)} to exact, building."
            else -> "Separating: exact ${span(days)} ago, waning." })
        return sb.toString().trim()
    }

    /** A short line for practice, in traditional planetary-magick terms, worded as what the tradition holds. */
    fun practice(t: String, aspect: String, n: String, applying: Boolean, tone: Int, asc: Double): String {
        val hard = aspect in HARD || (aspect == "conjunct" && t in MALEFIC)
        val natalTimes = when { n in SEVEN && n != t -> "; ${DAY[n]} and the hours of $n for your natal $n's own matters"
            n == "Ascendant" -> Dignities.DOMICILE_LORD[signIndex(asc)].let { r -> "; for the Ascendant the tradition also looks to the chart ruler, $r (${DAY[r]}, hours of $r)" }
            else -> "" }
        return when {
            t in MALEFIC && hard -> "The tradition counsels caution under a hard $t contact: banishing, protection and the virtue of $t (" +
                (if (t == "Saturn") "patience, measure, endurance" else "disciplined courage") + ") are held to suit better than new consecrations for $n's matters until it separates. " +
                "When $t itself is to be worked, ${DAY[t]} and the hours of $t are its traditional times."
            t in SEVEN -> "In planetary magick ${DAY[t]} and the hours of $t are held to suit working with $t$natalTimes." +
                when { tone == 1 && applying -> " The tradition prefers to begin while the aspect applies, before it is exact."
                    tone == -1 -> " The tradition would put new talismans for these matters after it separates."; else -> "" }
            else -> "The seven-day scheme gives $t no day or hour of its own; " + (if (n in SEVEN) "the passage is commonly worked through your $n's day and hours (${DAY[n]})"
                else "the passage is commonly worked through the day and hours of your chart ruler, ${Dignities.DOMICILE_LORD[signIndex(asc)]}") +
                ", with divination, meditation and a journal of what shifts."
        }
    }

    /** Ingresses: a transiting body changing sign (and so natal whole-sign house) within [within] days ahead, or within the last day. */
    fun ingresses(asc: Double, sky: Map<String, Moving>, within: Double = 3.0): List<Flag> = buildList {
        for ((t, m) in sky) {
            if (abs(m.speed) < 1e-9 || isStationary(t, m.speed)) continue
            val inSign = norm(m.lon) % 30; val s = signIndex(m.lon)
            val ahead = if (m.speed > 0) (30 - inSign) / m.speed else inSign / -m.speed
            val behind = if (m.speed > 0) inSign / m.speed else (30 - inSign) / -m.speed
            fun text(sign: Int, verb: String, at: String): String { val h = (sign - signIndex(asc) + 12) % 12 + 1
                return "$t $verb ${SIGNS[sign]}${if (m.speed < 0) " by retrograde motion" else ""}, your ${ord(h)} house (${NatalReading.HOUSE_TOPICS[h - 1]}), $at" }
            if (ahead <= within) { val ns = (s + if (m.speed > 0) 1 else 11) % 12; add(Flag("ingress", t, ahead, text(ns, "enters", "in ${span(ahead)}."))) }
            else if (behind <= 1.0) add(Flag("ingress", t, -behind, text(s, "has just entered", "${span(behind)} ago.")))
        }
    }.sortedBy { it.days }

    /** Stations: a planet nearly motionless (slower than a tenth of its mean motion), turning retrograde or direct. */
    fun stations(asc: Double, sky: Map<String, Moving>): List<Flag> = sky.filter { (t, m) -> isStationary(t, m.speed) }.map { (t, m) ->
        val turn = if (m.speedNext < m.speed) "turning retrograde" else "turning direct"; val h = house(m.lon, asc)
        Flag("station", t, 0.0, "$t is stationary, $turn, at ${"%.0f".format(norm(m.lon) % 30)}° ${SIGNS[signIndex(m.lon)]} in your ${ord(h)} house " +
            "(${NatalReading.HOUSE_TOPICS[h - 1]}). The tradition reads a station as the planet's matters held still and emphasised.")
    }
}
