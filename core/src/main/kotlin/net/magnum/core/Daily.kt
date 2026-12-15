package net.magnum.core

import java.io.ByteArrayOutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/** A practice chosen for the day, with its provenance (contracts/practice_reference). */
data class PracticeRef(val practiceId: String, val title: String, val sourceId: String?, val completeness: String, val deepLink: String?)

/**
 * Shared daily data for all three apps: snapshot JSON (contracts/daily_snapshot.schema.json v1.0),
 * an ICS calendar for one day, and a text daily report rendered to PDF.
 * Pure Kotlin so it runs in JVM unit tests. All astronomy comes from [AstroEngine]; nothing is invented here.
 */
object Daily {
    fun ordinalSuffix(n: Int) = when { n % 100 in 11..13 -> "th"; n % 10 == 1 -> "st"; n % 10 == 2 -> "nd"; n % 10 == 3 -> "rd"; else -> "th" }
    const val ENGINE_VERSION = "AstroEngine/1 (Astronomy Engine, vendored)"
    private val UTC = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")
    private val ISO = DateTimeFormatter.ISO_INSTANT
    private val HM = DateTimeFormatter.ofPattern("h:mm a")
    private val DAY = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy")

    /** The planetary day containing [now] (it starts at sunrise, not midnight). */
    fun planetaryDate(eng: AstroEngine, now: ZonedDateTime): LocalDate =
        now.toLocalDate().let { if (now.isBefore(eng.sunEvent(it, true))) it.minusDays(1) else it }

    private fun q(s: String?) = if (s == null) "null" else "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\""
    private fun iso(z: ZonedDateTime) = ISO.format(z.toInstant().truncatedTo(java.time.temporal.ChronoUnit.SECONDS))

    fun snapshotJson(eng: AstroEngine, now: ZonedDateTime, practice: PracticeRef?, coreVersion: String, locationMode: String = "manual"): String {
        val date = planetaryDate(eng, now)
        val h = eng.currentHour(now)
        val m = eng.moon(now)
        val p = practice?.let {
            """{"practiceId":${q(it.practiceId)},"title":${q(it.title)},"sourceId":${q(it.sourceId)},"completeness":${q(it.completeness)},"deepLink":${q(it.deepLink)}}"""
        } ?: "null"
        return """{"schemaVersion":"1.0","snapshotId":${q("snap-$date-${eng.place.zone}")},"dateLocal":"$date","timeZone":${q(eng.place.zone.id)},""" +
            """"generatedAtUtc":"${iso(now)}","freshness":"fresh","locationMode":${q(locationMode)},"planetaryDay":${q(eng.dayRuler(date))},""" +
            """"planetaryHour":{"ruler":${q(h.ruler)},"startUtc":"${iso(h.start)}","endUtc":"${iso(h.end)}","calculationStatus":"verified"},""" +
            """"moon":{"phaseName":${q(m.phaseName)},"elongationDeg":${"%.2f".format(java.util.Locale.US, m.elongation)},"calculationStatus":"verified"},""" +
            """"practice":$p,"sourceVersions":{"engine":${q(ENGINE_VERSION)},"core":${q(coreVersion)}}}"""
    }

    private fun esc(s: String) = s.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace("\n", "\\n")
    private fun fold(line: String): String {
        // RFC 5545: lines at most 75 octets, continuation lines start with a space
        val out = StringBuilder(); var cur = StringBuilder(); var len = 0
        for (ch in line) {
            val n = ch.toString().toByteArray(Charsets.UTF_8).size
            if (len + n > 74) { out.append(cur).append("\r\n "); cur = StringBuilder(); len = 1 }
            cur.append(ch); len += n
        }
        return out.append(cur).toString()
    }

    /**
     * One day's planetary hours, plus void-of-course and exact lunar phases that fall in that day.
     * Times are UTC instants. UIDs depend only on date and index, and DTSTAMP is the day's sunrise,
     * so regenerating the file gives identical events (importing twice updates, never duplicates).
     */
    fun ics(eng: AstroEngine, date: LocalDate, practice: PracticeRef? = null): String {
        val hours = eng.planetaryHours(date)
        val stamp = UTC.format(hours.first().start.withZoneSameInstant(ZoneOffset.UTC))
        val d = date.toString().replace("-", "")
        val L = mutableListOf("BEGIN:VCALENDAR", "VERSION:2.0", "PRODID:-//Magnum//Astra Operandi Daily//EN", "CALSCALE:GREGORIAN", "METHOD:PUBLISH",
            "X-WR-CALNAME:Planetary hours ${date}", "X-WR-TIMEZONE:${eng.place.zone.id}")
        fun ev(uid: String, a: ZonedDateTime, b: ZonedDateTime, summary: String, desc: String) {
            L += listOf("BEGIN:VEVENT", "UID:$uid@astra.magnum.net", "DTSTAMP:$stamp",
                "DTSTART:${UTC.format(a.withZoneSameInstant(ZoneOffset.UTC))}", "DTEND:${UTC.format(b.withZoneSameInstant(ZoneOffset.UTC))}",
                "SUMMARY:${esc(summary)}", "DESCRIPTION:${esc(desc)}", "TRANSP:TRANSPARENT", "END:VEVENT")
        }
        val ruler = eng.dayRuler(date)
        hours.forEach { h ->
            ev("ph-$d-%02d".format(h.index), h.start, h.end, "Hour of ${h.ruler}",
                "${if (h.isDay) "Day" else "Night"} hour ${(h.index - 1) % 12 + 1} of 12. Day of $ruler. ${eng.place.name}. Calculated by $ENGINE_VERSION.")
        }
        val a = hours.first().start; val b = eng.planetaryHours(date.plusDays(1)).first().start
        val v = eng.voidWindow(eng.time(a))
        if (v.start.isBefore(b) && v.end.isAfter(a))
            ev("voc-$d", v.start, v.end, "Moon void of course", "Traditional definition (Sun to Saturn). Last aspect: ${v.lastAspect ?: "none"}. Moon enters ${v.nextSign} at the end.")
        listOf(0.0 to "New Moon", 90.0 to "First Quarter", 180.0 to "Full Moon", 270.0 to "Last Quarter").forEach { (lon, name) ->
            val t = eng.nextPhase(a, lon)
            if (t.isBefore(b)) ev("phase-$d-${lon.toInt()}", t, t.plusMinutes(1), name, "Exact $name.")
        }
        practice?.let {
            ev("practice-$d", a, a.plusMinutes(30), "Practice: ${it.title}", "${it.practiceId}. Source: ${it.sourceId ?: "none recorded"}. Status: ${it.completeness}. ${it.deepLink ?: ""}")
        }
        L += "END:VCALENDAR"
        return L.joinToString("\r\n") { fold(it) } + "\r\n"
    }

    /** Lines of the daily report. Prefix "# " = heading, "## " = subheading, "" = blank line. */
    fun reportLines(eng: AstroEngine, now: ZonedDateTime, practice: PracticeRef?, coreVersion: String, notes: List<String> = emptyList()): List<String> {
        val date = planetaryDate(eng, now); val hours = eng.planetaryHours(date); val m = eng.moon(now); val h = eng.currentHour(now)
        return buildList {
            add("# Daily report: ${date.format(DAY)}")
            add("${eng.place.name} (${eng.place.zone.id}). Generated ${now.format(DateTimeFormatter.ofPattern("d MMM yyyy h:mm a"))}.")
            add("")
            add("## Day")
            add("Day of ${eng.dayRuler(date)}. Sunrise ${hours[0].start.format(HM)}, sunset ${hours[12].start.format(HM)}.")
            add("Hour at generation time: ${h.ruler} (${h.start.format(HM)} to ${h.end.format(HM)}).")
            add("")
            add("## Moon")
            add("${m.phaseName}, ${m.illuminatedPercent}% lit, ${if (m.waxing) "waxing" else "waning"}. ${"%.0f".format(m.degreeInSign)} deg ${m.sign}. Mansion ${m.mansion} (${m.mansionName}).")
            add(m.void?.let { "Void of course: ${it.start.format(HM)} to ${it.end.format(HM)} (${if (m.voidNow) "in effect now" else "not in effect now"}); then Moon enters ${it.nextSign}." }
                ?: "Void of course: not available.")
            add("")
            add("## Planetary hours")
            hours.forEach { add("%-5s %2d  %-8s %8s - %8s".format(if (it.isDay) "Day" else "Night", (it.index - 1) % 12 + 1, it.ruler, it.start.format(HM), it.end.format(HM))) }
            add("")
            add("## Practice")
            if (practice == null) add("No practice selected.")
            else {
                add(practice.title)
                add("ID ${practice.practiceId}. Source: ${practice.sourceId ?: "none recorded"}. Text status: ${practice.completeness}.")
            }
            if (notes.isNotEmpty()) { add(""); add("## Notes"); addAll(notes) }
            add("")
            add("## Provenance")
            add("Astronomy: $ENGINE_VERSION; unequal hours from true sunrise and sunset. Content database: $coreVersion.")
            add("Astrological and magical meanings are traditional symbolism, not physical causation.")
        }
    }

    /** Minimal PDF writer: Letter pages, Courier (fixed width, so tables align), Latin-1 text, automatic wrap and page breaks. */
    fun pdf(lines: List<String>, footer: String = ""): ByteArray {
        val W = 612; val H = 792; val M = 54
        fun lat(s: String) = buildString { s.forEach { c -> append(when { c == '–' || c == '—' -> '-'; c == '°' -> '°'; c.code in 32..255 -> c; else -> '?' }) } }
        fun pe(s: String) = lat(s).replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)")
        data class Ln(val text: String, val size: Int, val bold: Boolean)
        val laid = mutableListOf<Ln>()
        for (raw in lines) {
            val (text, size, bold) = when {
                raw.startsWith("# ") -> Triple(raw.drop(2), 16, true)
                raw.startsWith("## ") -> Triple(raw.drop(3), 12, true)
                else -> Triple(raw, 10, false)
            }
            val maxChars = ((W - 2 * M) / (size * 0.6)).toInt()
            if (text.length <= maxChars) laid += Ln(text, size, bold)
            else {
                var cur = ""
                text.split(" ").forEach { w -> if ((cur + " " + w).trim().length > maxChars) { laid += Ln(cur, size, bold); cur = w } else cur = (cur + " " + w).trim() }
                if (cur.isNotEmpty()) laid += Ln(cur, size, bold)
            }
        }
        val pages = mutableListOf<StringBuilder>(); var y = 0; var sb = StringBuilder()
        fun newPage() { sb = StringBuilder(); pages += sb; y = H - M }
        newPage()
        for (l in laid) {
            val lead = (l.size * 1.4).toInt()
            if (y - lead < M + 20) newPage()
            y -= lead
            if (l.text.isNotEmpty()) sb.append("BT /${if (l.bold) "F2" else "F1"} ${l.size} Tf $M $y Td (${pe(l.text)}) Tj ET\n")
        }
        pages.forEachIndexed { i, p -> p.append("BT /F1 8 Tf $M 36 Td (${pe("$footer   Page ${i + 1} of ${pages.size}")}) Tj ET\n") }
        val out = ByteArrayOutputStream(); val off = mutableListOf<Int>()
        fun w(s: String) = out.write(s.toByteArray(Charsets.ISO_8859_1))
        fun obj(n: Int, body: String) { off += out.size(); w("$n 0 obj\n$body\nendobj\n") }
        w("%PDF-1.4\n%\u00e2\u00e3\u00cf\u00d3\n")
        val n = pages.size
        obj(1, "<< /Type /Catalog /Pages 2 0 R >>")
        obj(2, "<< /Type /Pages /Count $n /Kids [${(0 until n).joinToString(" ") { "${5 + it * 2} 0 R" }}] >>")
        obj(3, "<< /Type /Font /Subtype /Type1 /BaseFont /Courier /Encoding /WinAnsiEncoding >>")
        obj(4, "<< /Type /Font /Subtype /Type1 /BaseFont /Courier-Bold /Encoding /WinAnsiEncoding >>")
        pages.forEachIndexed { i, p ->
            val c = p.toString()
            obj(5 + i * 2, "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $W $H] /Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents ${6 + i * 2} 0 R >>")
            obj(6 + i * 2, "<< /Length ${c.toByteArray(Charsets.ISO_8859_1).size} >>\nstream\n${c}endstream")
        }
        val xref = out.size()
        w("xref\n0 ${off.size + 1}\n0000000000 65535 f \n"); off.forEach { w("%010d 00000 n \n".format(it)) }
        w("trailer\n<< /Size ${off.size + 1} /Root 1 0 R >>\nstartxref\n$xref\n%%EOF\n")
        return out.toByteArray()
    }
}
