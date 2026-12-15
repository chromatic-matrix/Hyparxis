package net.magnum.core
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.ZonedDateTime
class DailyTest {
    private val eng = AstroEngine()
    private val pr = PracticeRef("RIT-002", "Lesser Banishing Ritual of the Pentagram", "ARCHIVE-BOOK-GDQ-0417", "full", "arcana://ritual/RIT-002")
    private val out = File(System.getProperty("daily.out") ?: "build/daily").apply { mkdirs() }
    @Test fun icsIsStableAndComplete() {
        for (d in listOf(LocalDate.of(2026, 11, 22), LocalDate.of(2027, 3, 14), LocalDate.of(2026, 11, 1))) {
            val a = Daily.ics(eng, d, pr); val b = Daily.ics(eng, d, pr)
            assertEquals("regeneration must be identical", a, b)
            assertEquals(24, Regex("UID:ph-").findAll(a).count())
            assertEquals(Regex("BEGIN:VEVENT").findAll(a).count(), Regex("UID:").findAll(a).map { it.range.first }.count())
            assertTrue(a.lines().all { it.toByteArray().size <= 76 })
            val starts = Regex("UID:ph-.*?DTSTART:(\\d{8}T\\d{6}Z)\\r\\nDTEND:(\\d{8}T\\d{6}Z)", RegexOption.DOT_MATCHES_ALL).findAll(a).map { it.groupValues[1] to it.groupValues[2] }.toList()
            assertEquals(24, starts.size)
            for (i in 0 until 23) assertEquals("hours must be contiguous", starts[i].second, starts[i + 1].first)
            File(out, "planetary_hours_$d.ics").writeText(a)
        }
    }
    @Test fun snapshotAndPdf() {
        val now = ZonedDateTime.of(2026, 11, 22, 9, 30, 0, 0, HOME.zone)
        val j = Daily.snapshotJson(eng, now, pr, "core-test")
        assertTrue(j.contains("\"planetaryDay\":\"Sun\"")); File(out, "daily_snapshot_2026-11-22.json").writeText(j)
        File(out, "daily_snapshot_null_practice.json").writeText(Daily.snapshotJson(eng, now, null, "core-test"))
        // before sunrise the planetary day is still the previous day
        val early = ZonedDateTime.of(2026, 11, 22, 3, 0, 0, 0, HOME.zone)
        assertTrue(Daily.snapshotJson(eng, early, null, "core-test").contains("\"planetaryDay\":\"Saturn\""))
        val pdf = Daily.pdf(Daily.reportLines(eng, now, pr, "core-test", listOf("Test note with (parentheses) and a very long line " + "word ".repeat(40))), "Astra Operandi")
        assertTrue(String(pdf, 0, 8, Charsets.ISO_8859_1).startsWith("%PDF-1.4")); File(out, "daily_report_2026-11-22.pdf").writeBytes(pdf)
    }
}
