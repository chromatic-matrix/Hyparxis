package net.magnum.suite

import androidx.test.ext.junit.runners.AndroidJUnit4
import net.magnum.ui.ArtManifest
import net.magnum.ui.ArtMath
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The art skin's pure parts: manifest parsing, nine-slice geometry, cover crop, sample size and contrast (ui ArtSkin.kt). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ArtSkinTest {
    private val json = """{"version":1,
      "backdrops":{"today":{"path":"backdrops/today.webp","image":"G_met458971","scrim":0.3,"title":"The Creation","maker":"Giovanni di Paolo","date":"1445","museum":"The Metropolitan Museum of Art","url":"https://example.org/1","licence":"public domain (CC0) per museum"}},
      "frames":{"gilt":{"path":"frames/gilt.webp","slice":[0.15,0.12,0.15,0.12],"pad":[0.15,0.12,0.15,0.12],"w":800,"h":1000,"title":"Frame"}},
      "plates":{"today":{"path":"plates/today.webp","hole":[0.25,0.28,0.75,0.75],"text":[0.25,0.28,0.75,0.75],"w":940,"h":1400,"shape":"rect","title":"frame today","licence":"Painted for this app","painted":true}},
      "medallions":{"painted_sun":{"path":"medallions/painted_sun.webp","title":"med sun","painted":true}},
      "area_bands":{"today":"shamsa"},"area_medallions":{"today":"creation"},"tool_art":{"talisman":"F_met458263"},"area_tiles":{"workshop":"F_met366817"},
      "works":{"F_met458263":{"category":"F","tile":"tiles/F_met458263.webp","gallery":"gallery/F_met458263.webp","w":1400,"h":1086,"scrim":0.62,"hero":false,"title":"Amulet","maker":"","date":"18th century","museum":"The Metropolitan Museum of Art"}},
      "categories":{"F":"Alchemy and magic"}}"""

    @Test fun parsesTheManifest() {
        val m = ArtManifest.parse(json)
        val bd = m.backdrops.getValue("today")
        assertEquals("art/backdrops/today.webp", bd.path); assertEquals(0.3f, bd.scrim, 1e-6f)
        assertEquals("The Creation, Giovanni di Paolo, 1445. The Metropolitan Museum of Art. Public domain", bd.credit.line)
        assertEquals(listOf(0.15f, 0.12f, 0.15f, 0.12f), m.frames.getValue("gilt").slice)
        assertEquals(4, m.plates.getValue("today").text.size); assertTrue(m.plates.getValue("today").credit.painted)
        assertEquals("F_met458263", m.toolArt["talisman"]); assertEquals("art/tiles/F_met458263.webp", m.works.getValue("F_met458263").tile)
        assertEquals("Alchemy and magic", m.categories["F"]); assertTrue(m.bands.isEmpty())
        assertTrue(runCatching { ArtManifest.parse("not json") }.isFailure)
    }

    @Test fun nineSliceKeepsCornersAndTilesEdges() {
        val cells = ArtMath.nineSlice(800, 1000, listOf(0.15f, 0.12f, 0.15f, 0.12f), 1000f, 400f, 40f)
        // corners: 120x120 source px at one scale (border / mean inset = 40 / 120), so a corner keeps its aspect
        val tl = cells[0]; assertEquals(120, tl.sw); assertEquals(120, tl.sh); assertEquals(40f, tl.dw, 0.01f); assertEquals(40f, tl.dh, 0.01f)
        val br = cells[3]; assertEquals(1000f, br.dx + br.dw, 0.01f); assertEquals(400f, br.dy + br.dh, 0.01f)
        // the top edge is tiled in whole tiles that exactly fill the span between the corners
        val top = cells.filter { it.sy == 0 && it.sx == 120 }
        assertTrue(top.isNotEmpty()); assertEquals(1000f - 80f, top.sumOf { it.dw.toDouble() }.toFloat(), 0.05f)
        assertEquals(ArtMath.tiles(920f, 560f / 3f), top.size)
        // a box smaller than two corners: corners shrink and never overlap
        val small = ArtMath.nineSlice(800, 1000, listOf(0.15f, 0.12f, 0.15f, 0.12f), 50f, 50f, 40f)
        assertTrue(small[0].dw + small[1].dw <= 50.01f)
        assertTrue(ArtMath.nineSlice(0, 10, listOf(0.1f, 0.1f, 0.1f, 0.1f), 10f, 10f, 2f).isEmpty())
    }

    @Test fun coverCropAndSampleSize() {
        val r = ArtMath.coverRect(1080, 2400, 1080, 1200)
        assertEquals(0, r[0]); assertEquals(600, r[1]); assertEquals(1080, r[2]); assertEquals(1200, r[3])
        val w = ArtMath.coverRect(2000, 1000, 500, 500, 0f, 0.5f); assertEquals(0, w[0]); assertEquals(1000, w[2])
        assertEquals(1, ArtMath.sampleSize(1000, 1000, 0, 0)); assertEquals(2, ArtMath.sampleSize(1600, 1600, 700, 700)); assertEquals(1, ArtMath.sampleSize(1600, 1600, 900, 900))
    }

    @Test fun contrastFollowsWcag() {
        assertEquals(21.0, ArtMath.contrast(ArtMath.relLum(255, 255, 255), ArtMath.relLum(0, 0, 0)), 0.01)
        val ivory = ArtMath.relLum(0xF3, 0xEA, 0xD3)
        // ivory text over mid grey under the void scrim at 0.7 reaches 7:1
        val under = ArtMath.lumUnderScrim(Triple(128, 128, 128), Triple(9, 9, 11), 0.7f)
        assertTrue(ArtMath.contrast(ivory, under) >= 7.0)
        assertTrue(ArtMath.contrast(ivory, ArtMath.relLum(128, 128, 128)) < 7.0)
    }
}
