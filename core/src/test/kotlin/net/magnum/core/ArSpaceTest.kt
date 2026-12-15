package net.magnum.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

class ArSpaceTest {
    /** Rotation matrix (device to East/North/Up) for a phone held upright in portrait, back camera looking along compass heading [h]. */
    private fun upright(h: Double): FloatArray { val r = Math.toRadians(h); val s = sin(r).toFloat(); val c = cos(r).toFloat()
        // device X (right of screen) = east-of-heading, device Y (top) = Up, device Z (out of screen, towards the user) = minus the look direction
        return floatArrayOf(c, 0f, -s, -s, 0f, -c, 0f, 1f, 0f) }
    /** Phone lying flat, screen up, top edge towards heading [h]: the camera looks straight down. */
    private fun flat(h: Double): FloatArray { val r = Math.toRadians(h); val s = sin(r).toFloat(); val c = cos(r).toFloat()
        return floatArrayOf(c, s, 0f, -s, c, 0f, 0f, 0f, 1f) }

    @Test fun bearingsRunClockwiseFromMinusZ() {
        assertEquals(0.0, ArSpace.bearing(0f, -1f), 1e-6); assertEquals(90.0, ArSpace.bearing(1f, 0f), 1e-6)
        assertEquals(180.0, ArSpace.bearing(0f, 1f), 1e-6); assertEquals(270.0, ArSpace.bearing(-1f, 0f), 1e-6)
        val (x, z) = ArSpace.dir(90.0); assertEquals(1f, x, 1e-6f); assertEquals(0f, z, 1e-6f)
    }
    @Test fun headingFromAnUprightPhone() { listOf(0.0, 37.0, 90.0, 200.0, 315.0).forEach { h ->
        val got = ArSpace.heading(upright(h)); assertEquals(h, got.magnetic, 1e-3); assertTrue(!got.byTopEdge) } }
    @Test fun headingFromAPhoneAimedAtTheFloorUsesItsTopEdge() { listOf(10.0, 123.0, 270.0).forEach { h ->
        val got = ArSpace.heading(flat(h)); assertEquals(h, got.magnetic, 1e-3); assertTrue(got.byTopEdge) } }
    @Test fun northIsFoundWhicheverWayTheSessionBegan() {
        // The session began looking at compass 250, so the world's -Z is 250 true. The phone now looks along AR bearing 40: compass 290.
        val look = ArSpace.dir(40.0); val h = ArSpace.Heading(290.0 - 5.0, false)   // declination +5: magnetic reads 285
        val north = ArSpace.northBearing(look, 0f to 0f, h, 5.0)
        assertEquals(110.0, north, 1e-3)                                           // 0 true = AR bearing (0 - 250) mod 360
        assertEquals(200.0, ArSpace.norm(north + 90.0), 1e-3)                      // east
    }
    @Test fun floorPictureTopTurnsToTheBearing() {
        // yaw -90 turns the node's -Z axis (the picture's top) to +X, bearing 90
        assertEquals(-90f, ArSpace.floorYaw(90.0), 1e-4f); assertEquals(90f, ArSpace.floorYaw(270.0), 1e-4f)
    }
    @Test fun aQuarterFigureFacesTheOperator() {
        val (x, z, b) = ArSpace.quarter(eastBearing = 200.0, index = 1, radius = 1.5f)       // South = bearing 290
        assertEquals(290.0, b, 1e-6); assertEquals(ArSpace.dir(290.0).first * 1.5f, x, 1e-5f); assertEquals(ArSpace.dir(290.0).second * 1.5f, z, 1e-5f)
        val yaw = Math.toRadians(ArSpace.faceYaw(b + 180.0).toDouble())                       // its face (+Z turned by yaw) must look back along -(x, z)
        assertEquals((-x / 1.5f).toDouble(), sin(yaw), 1e-5); assertEquals((-z / 1.5f).toDouble(), cos(yaw), 1e-5)
    }
    @Test fun meanCopesWithTheWrap() { val m = ArSpace.Mean(0.9); listOf(358.0, 2.0, 359.0, 1.0, 0.0, 3.0, 357.0).forEach { m.add(it) }
        assertTrue(ArSpace.signed(m.value) in -3.0..3.0); assertTrue(m.steadiness > 0.99) }
    @Test fun treeLayout() {
        val t = ArSpace.Tree(mx = 2f, mz = -1f, bearing = 90.0, scale = 0.5f)                 // Kether lies along +X
        val mal = t.sephirah(10); assertEquals(2f, mal.first, 1e-5f); assertEquals(-1f, mal.second, 1e-5f)
        val ket = t.sephirah(1); assertEquals(2f + 8.2f * 0.5f, ket.first, 1e-4f); assertEquals(-1f, ket.second, 1e-4f)
        val chok = t.sephirah(2)                                                               // right pillar: to the walker's right, which is +Z when walking +X
        assertEquals(-1f + 0.5f, chok.second, 1e-4f)
        val back = t.local(chok.first, chok.second); assertEquals(1f, back.first, 1e-4f); assertEquals(1f, back.second, 1e-4f)
        assertEquals(10, t.sephirahAt(2.05f, -1.05f)); assertNull(t.sephirahAt(2.6f, -1f))
        val d = t.door(32)                                                                      // Yesod to Malkuth, straight up the middle
        assertEquals(90.0, d.third, 1e-3); assertEquals(32, t.pathAt(d.first, d.second))
        val c = t.centre; assertEquals(2f + (8.2f - 4.1f) * 0.5f, c.first, 1e-4f)
    }
    @Test fun aPathWalkedOnItsOwnStartsUnderfootAndRunsStraightAhead() {
        listOf(Triple(32, 10, 9), Triple(29, 10, 7), Triple(25, 9, 6), Triple(14, 2, 3), Triple(26, 6, 8)).forEach { (path, from, to) ->
            val t = ArSpace.pathWalk(path, from, 1.5f, -2f, facing = 300.0)
            val s = t.sephirah(from); assertEquals(1.5f, s.first, 1e-3f); assertEquals(-2f, s.second, 1e-3f)
            val e = t.sephirah(to); val (dx, dz) = ArSpace.dir(300.0)
            assertEquals(1.5f + dx * ArSpace.WALK, e.first, 1e-3f); assertEquals(-2f + dz * ArSpace.WALK, e.second, 1e-3f)
            val d = t.door(path); assertEquals(1.5f + dx * ArSpace.WALK / 2, d.first, 1e-3f); assertEquals(from, t.sephirahAt(1.5f, -2f)); assertEquals(to, t.sephirahAt(e.first, e.second))
        }
    }
    @Test fun pentagramsByRite() {
        assertEquals(listOf("Earth", "Earth", "Earth", "Earth"), ArSpace.pentagramElements("lesser"))
        assertEquals(listOf("Air", "Fire", "Water", "Earth"), ArSpace.pentagramElements("supreme"))
        assertEquals(listOf("Fire", "Fire", "Fire", "Fire"), ArSpace.pentagramElements("greater", "Fire"))
    }
    // ---- Compass AR ----
    @Test fun lensPutsWhatIsAheadInTheMiddle() {
        val r = upright(0.0)                                                       // phone upright, camera looking north
        val mid = ArLens.project(ArLens.P(0f, 5f, 1.5f), r, 0f, 0f, 1.5f, 1000f, 540f, 1170f)!!
        assertEquals(540f, mid.first, 0.5f); assertEquals(1170f, mid.second, 0.5f)
        val right = ArLens.project(ArLens.P(1f, 5f, 1.5f), r, 0f, 0f, 1.5f, 1000f, 540f, 1170f)!!; assertEquals(740f, right.first, 0.5f)   // 1 m east at 5 m: f/5 to the right
        val high = ArLens.project(ArLens.P(0f, 5f, 2.5f), r, 0f, 0f, 1.5f, 1000f, 540f, 1170f)!!; assertEquals(970f, high.second, 0.5f)   // 1 m up: higher on the screen
        assertNull(ArLens.project(ArLens.P(0f, -5f, 1.5f), r, 0f, 0f, 1.5f, 1000f, 540f, 1170f))                                          // behind
        val east = ArLens.project(ArLens.P(5f, 0f, 1.5f), upright(90.0), 0f, 0f, 1.5f, 1000f, 540f, 1170f)!!; assertEquals(540f, east.first, 0.5f)
    }
    @Test fun lensLookingDownSeesTheFeet() {
        val p = ArLens.project(ArLens.P(0f, 0f, 0f), flat(0.0), 0f, 0f, 1.5f, 1000f, 540f, 1170f)!!; assertEquals(540f, p.first, 0.5f); assertEquals(1170f, p.second, 0.5f)
        val north = ArLens.project(ArLens.P(0f, 0.3f, 0f), flat(0.0), 0f, 0f, 1.5f, 1000f, 540f, 1170f)!!; assertTrue("north of the feet is towards the top edge, which points north", north.second < 1170f)
    }
    @Test fun lensFloorAndUprightCorners() {
        val f = ArLens.floor(0f, 0f, 2f, 2f, topBearing = 90.0)                    // top edge to the East, so the right edge is South
        assertEquals(1f, f[0].e, 1e-5f); assertEquals(1f, f[0].n, 1e-5f); assertEquals(1f, f[1].e, 1e-5f); assertEquals(-1f, f[1].n, 1e-5f); assertEquals(-1f, f[2].e, 1e-5f)
        val u = ArLens.upright(3f, 0f, 1.5f, 1f, 1f, faceBearing = 270.0)          // stands in the East, faces West, towards the operator
        assertEquals(0.5f, u[0].n, 1e-5f); assertEquals(-0.5f, u[1].n, 1e-5f); assertEquals(2f, u[0].u, 1e-5f); assertEquals(1f, u[2].u, 1e-5f)   // seen from the West: left is North, right is South
        val t = ArLens.tile(f, 0.5f, 0.5f, 1f, 1f); assertEquals(0f, t[0].e, 1e-5f); assertEquals(0f, t[0].n, 1e-5f); assertEquals(-1f, t[2].e, 1e-5f); assertEquals(-1f, t[2].n, 1e-5f)
        val (e, n) = ArLens.step(0f, 0f, 90.0, 0.7f); assertEquals(0.7f, e, 1e-5f); assertEquals(0f, n, 1e-5f)
        assertEquals(2340f * 5.4f / 9.6f, ArLens.focalPx(5.4f, 9.6f, 2340f), 1e-3f)
    }
}
