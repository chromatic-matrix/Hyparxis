package net.magnum.suite

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.material3.Surface
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.magnum.ui.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Opens every Workshop tool and every Archive room, waits, and lists any that crash, stay empty, or show one of the app's own failure messages.
 * Written after the owner found (25 Dec 2026) that no picture of My talismans had ever shown and no test had looked.
 */
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk = [34], qualifiers = "w360dp-h780dp-xhdpi")
class OpenEverythingTest {
    @get:Rule val rule = createAndroidComposeRule<SuiteActivity>()
    private val bad = Regex("could not be (opened|read)|not in this build|is not in it|No picture|not built yet|This build carries no|Exception|null pointer", RegexOption.IGNORE_CASE)
    private fun busy(s: String) = s.length < 60 && (s.endsWith("…") || s.endsWith("..."))
    private fun texts(): List<String> = runCatching { rule.onAllNodes(SemanticsMatcher("any") { true }, useUnmergedTree = true).fetchSemanticsNodes().flatMap { n -> n.config.getOrNull(SemanticsProperties.Text)?.map { it.text }.orEmpty() } }.getOrDefault(emptyList())
    private fun shot(name: String) = rule.runOnUiThread { val v = rule.activity.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(android.graphics.Canvas(b))
        val s = Bitmap.createScaledBitmap(b, v.width / 2, v.height / 2, true); File("/home/claude/ship/screens/every").apply { mkdirs() }.let { File(it, "$name.jpg") }.outputStream().use { s.compress(Bitmap.CompressFormat.JPEG, 78, it) } }

    /** Every picture of every built-in piece decodes. */
    @Test fun everyTalismanPictureOpens() { val a = MyPieces.loadBuiltIn(rule.activity).first; assertTrue(a.size >= 50)
        val gone = a.flatMap { p -> (listOf(p.images.front, p.images.back, p.images.gazing, p.images.wallpaper) + p.images.extra).filter { it.isNotBlank() }.distinct().filter { MyPieces.bitmap(rule.activity, p, it, 600) == null }.map { p.id + ":" + it } }
        assertEquals("pictures that do not open", emptyList<String>(), gone); assertNull(MyPieces.bitmap(rule.activity, a[0], "no_such_file.jpg", 600)) }

    @Test fun everyToolAndRoomOpens() { val out = StringBuilder(); var n = 0
        val all = ALL_TOOLS.map { "w" to it.id } + ARCHIVE_ROOMS.map { "a" to it.id }
        for ((area, id) in all) { n++
            val err = runCatching {
                rule.runOnUiThread { if (area == "w") { ArchiveState.room.value = null; WorkshopState.tool.value = id; SuiteNav.area.value = Area.WORKSHOP } else { WorkshopState.tool.value = null; ArchiveState.room.value = id; SuiteNav.area.value = Area.ARCHIVE } }
                var t = emptyList<String>(); val end = System.currentTimeMillis() + 20000
                do { rule.mainClock.advanceTimeBy(400); Thread.sleep(350); t = texts() } while (System.currentTimeMillis() < end && (t.size < 12 || t.any { busy(it) }))
                shot("${area}_$id")
                val f = t.filter { bad.containsMatchIn(it) }; val wait = t.filter { busy(it) }
                listOfNotNull(if (t.size < 9) "nearly empty (${t.size} texts): ${t.joinToString(" / ").take(160)}" else null, if (f.isNotEmpty()) "says: ${f.joinToString(" | ") { it.take(160) }}" else null, if (wait.isNotEmpty()) "still waiting: ${wait.joinToString(" | ").take(120)}" else null).joinToString("; ")
            }.getOrElse { "CRASH ${it.javaClass.simpleName}: ${it.message?.take(160)} at ${generateSequence(it) { x -> x.cause }.last().stackTrace.filter { f -> f.className.startsWith("net.mag") }.take(3)}" }
            if (err.isNotBlank()) out.append("$area/$id: $err\n")
            File("/tmp/every.txt").writeText("$n of ${all.size}\n$out") }
        File("/tmp/every.txt").writeText("DONE $n of ${all.size}\n$out") }
}
