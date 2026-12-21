package net.magnum.suite

import org.junit.Assert.*
import org.junit.Test

class PlateTilesTest {
    @Test fun tilesCoverThePlateWithTenMillimetreOverlaps() {
        for (inches in listOf(8.0, 12.0, 36.0, 60.0, 108.0)) for (paper in listOf(PlateTiles.A4, PlateTiles.LETTER)) for (portrait in listOf(false, true)) {
            val w = inches * 25.4; val h = if (portrait) w * 1.5 else w
            val lay = PlateTiles.layout(w, h, paper)
            val aw = lay.sheetWMm - 2 * PlateTiles.MARGIN_MM; val ah = lay.sheetHMm - 2 * PlateTiles.MARGIN_MM
            assertEquals(lay.rows * lay.cols, lay.tiles.size)
            lay.tiles.forEach { t -> assertTrue(t.wMm <= aw + 1e-9 && t.hMm <= ah + 1e-9); assertTrue(t.xMm >= 0 && t.yMm >= 0) }
            val xs = PlateTiles.starts(w, aw); val ys = PlateTiles.starts(h, ah)
            assertEquals(0.0, xs.first(), 1e-9); assertEquals(w, xs.last() + minOf(aw, w), 1e-6)      // first starts at the edge, last ends at the edge
            for (i in 1 until xs.size) assertTrue("$inches in", xs[i - 1] + aw - xs[i] >= PlateTiles.OVERLAP_MM - 1e-9)   // neighbours share at least 10 mm
            for (i in 1 until ys.size) assertTrue(ys[i - 1] + ah - ys[i] >= PlateTiles.OVERLAP_MM - 1e-9)
            if (xs.size > 2) assertEquals(PlateTiles.OVERLAP_MM, xs[0] + aw - xs[1], 1e-9)              // inner joins exactly 10 mm
        }
    }

    @Test fun counts() {
        assertEquals(1, PlateTiles.layout(150.0, 150.0, PlateTiles.A4).tiles.size)
        assertTrue(PlateTiles.fitsOneSheet(150.0, 150.0, PlateTiles.A4)); assertFalse(PlateTiles.fitsOneSheet(203.2, 203.2, PlateTiles.A4))
        val big = PlateTiles.layout(108 * 25.4, 108 * 25.4, PlateTiles.A4)
        assertTrue(big.tiles.size in 150..200)
        assertEquals(72.0, PlateTiles.pt(25.4), 1e-12)
    }
}
