package net.magnum.core

import io.github.cosinekitty.astronomy.*
import org.junit.Test
import java.io.File
import java.time.ZoneOffset
import java.time.ZonedDateTime

/** Writes every paran the app finds for three days and places, so a second, independent reckoning can be laid beside it (tools/stars/check_parans.py). */
class ParansDumpTest {
    @Test fun dump() {
        val stars = BradyStars.parse(File("build-assets/brady_stars.json").readText()).stars
        val cases = listOf(Triple("braunau_1889", ZonedDateTime.of(1889, 4, 19, 23, 8, 0, 0, ZoneOffset.UTC), 48.25 to 13.033), Triple("london_1889", ZonedDateTime.of(1889, 4, 16, 0, 0, 0, 0, ZoneOffset.UTC), 51.517 to -0.1),
            Triple("sydney_2026", ZonedDateTime.of(2026, 6, 20, 14, 0, 0, 0, ZoneOffset.UTC), -33.87 to 151.21), Triple("tromso_2026", ZonedDateTime.of(2026, 12, 23, 23, 0, 0, 0, ZoneOffset.UTC), 69.65 to 18.96), Triple("quito_2000", ZonedDateTime.of(2000, 3, 20, 5, 14, 0, 0, ZoneOffset.UTC), -0.18 to -78.47))
        val sb = StringBuilder()
        for ((name, z, ll) in cases) for (p in Parans.find(z, ll.first, ll.second, stars)) sb.append("$name\t${p.star}\t${p.starAngle}\t${p.planet}\t${p.planetAngle}\t${"%.3f".format(p.minute)}\t${"%.3f".format(p.apart)}\n")
        File("/tmp/parans_kotlin.tsv").writeText(sb.toString())
    }
}
