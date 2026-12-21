package net.magnum.suite

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/**
 * How a plate printed at true size is split over sheets of paper: tiles in rows and columns that share a 10 mm strip with each
 * neighbour, each set on its sheet inside a margin that holds the crop marks and the tile's label. Pure arithmetic in millimetres.
 */
object PlateTiles {
    data class Paper(val id: String, val label: String, val wMm: Double, val hMm: Double)
    val A4 = Paper("a4", "A4", 210.0, 297.0)
    val LETTER = Paper("letter", "US Letter", 215.9, 279.4)
    fun paper(id: String): Paper = if (id == "letter") LETTER else A4

    const val OVERLAP_MM = 10.0
    /** Margin on every side of the sheet: room for crop marks and labels, and wider than most printers' unprintable edge. */
    const val MARGIN_MM = 12.0

    /** One tile: its row and column (from 0), where it starts on the plate and its size, all in mm. */
    data class Tile(val row: Int, val col: Int, val xMm: Double, val yMm: Double, val wMm: Double, val hMm: Double)

    /** The tiled layout: sheet size as used (landscape when that needs fewer sheets), the grid and the tiles in reading order. */
    data class Layout(val sheetWMm: Double, val sheetHMm: Double, val landscape: Boolean, val rows: Int, val cols: Int, val tiles: List<Tile>)

    /** Starts of the tiles along one side of [total] mm with [area] mm per sheet and [overlap] shared: the last tile ends exactly at [total]. */
    fun starts(total: Double, area: Double, overlap: Double = OVERLAP_MM): List<Double> {
        require(area > overlap) { "the printable area must be larger than the overlap" }
        if (total <= area + 1e-9) return listOf(0.0)
        val n = ceil((total - overlap) / (area - overlap) - 1e-9).toInt()
        return List(n) { i -> min(i * (area - overlap), total - area) }
    }

    fun layout(plateWMm: Double, plateHMm: Double, paper: Paper, overlap: Double = OVERLAP_MM, margin: Double = MARGIN_MM): Layout {
        fun build(sw: Double, sh: Double, land: Boolean): Layout {
            val aw = sw - 2 * margin; val ah = sh - 2 * margin
            val xs = starts(plateWMm, aw, overlap); val ys = starts(plateHMm, ah, overlap)
            val tiles = ys.flatMapIndexed { r, y -> xs.mapIndexed { c, x -> Tile(r, c, x, y, min(aw, plateWMm - x), min(ah, plateHMm - y)) } }
            return Layout(sw, sh, land, ys.size, xs.size, tiles)
        }
        val portrait = build(paper.wMm, paper.hMm, false); val landscape = build(paper.hMm, paper.wMm, true)
        return if (landscape.tiles.size < portrait.tiles.size) landscape else portrait
    }

    /** Millimetres to PDF points (1/72 inch). */
    fun pt(mm: Double): Double = mm / 25.4 * 72.0

    /** The widest a plate may be printed, in mm (108 inches). */
    val MAX_MM: Double get() = PlateSpec.MAX_PRINT_IN * 25.4

    /** A plate of this size fits one sheet without tiling. */
    fun fitsOneSheet(plateWMm: Double, plateHMm: Double, paper: Paper): Boolean {
        val a = min(paper.wMm, paper.hMm) - 2 * MARGIN_MM; val b = max(paper.wMm, paper.hMm) - 2 * MARGIN_MM
        return (plateWMm <= a && plateHMm <= b) || (plateWMm <= b && plateHMm <= a)
    }
}
