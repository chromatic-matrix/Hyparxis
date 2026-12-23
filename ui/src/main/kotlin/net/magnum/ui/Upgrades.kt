package net.magnum.ui

import android.content.Context
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Better versions of the app's own art (owner, 22 Dec 2026: "upgrade a ton of the old assets"). A pack brings art/flow/up__<name>.webp; wherever the app
 * draws the old picture of that name it draws the new one instead. The old file stays in the app, one switch or one tap away. Museum works, printed
 * figures, seals, squares and scripts have no upgrade name: they are evidence, not decoration.
 */
object Upgrades {
    private const val PREF = "upgraded_art"
    private val ART = Regex("art/(painted2/[a-z0-9_]+|pieces|medallions|plates)/([A-Za-z0-9_]+)\\.webp")
    /** art/painted2/decans/decan_leo_1_picatrix.webp -> up__decan_leo_1_picatrix; art/pieces/ankh.webp -> up__pieces_ankh; null where no upgrade may stand in. */
    fun key(path: String): String? { val m = ART.matchEntire(path) ?: return null; val (dir, name) = m.destructured
        return "up__" + (if (dir.startsWith("painted2/")) name else "${dir}_$name").lowercase() }
    /** Whether the new versions stand in for the first pictures. Off unless he turns it on: the first, matching pictures are the display and the others are alternates (owner, 23 Dec 2026). */
    fun on(ctx: Context) = ctx.getSharedPreferences("magnum_settings", Context.MODE_PRIVATE).getBoolean(PREF, false)
    /** The alternate of a first picture when a pack holds one, whichever of the two is on display; null when there is none. */
    fun alt(ctx: Context, i: SeeItem): SeeItem? { val k = key(i.path) ?: return null; val up = "art/flow/$k.webp"; if (Packs.file(ctx, up) == null) return null
        return i.copy(path = up, hi = k, credit = "A new version made for this app, not a historical picture. The first version: " + i.credit, first = i) }
    fun set(ctx: Context, v: Boolean) { ctx.getSharedPreferences("magnum_settings", Context.MODE_PRIVATE).edit().putBoolean(PREF, v).apply(); ArtSkin.forget(); Packs.generation.intValue++ }
    fun count(ctx: Context): Int = java.io.File(Packs.root(ctx), "art/flow").list { _, n -> n.startsWith("up__") }?.size ?: 0
    /** The path to draw for [path]: its upgrade when a pack holds one and upgrades are on. */
    fun path(ctx: Context, path: String): String { val k = key(path) ?: return path; val p = "art/flow/$k.webp"
        return if (Packs.file(ctx, p) != null && on(ctx)) p else path }
    /** For the large viewer: the upgraded picture, with a way back to the first version; null when there is none. */
    fun item(ctx: Context, i: SeeItem): SeeItem? { val p = i.path ?: return null; val up = path(ctx, p); if (up == p) return null
        return i.copy(path = up, hi = key(p)!!, credit = "A new version made for this app, not a historical picture. The first version: " + i.credit, first = i) }
}

/** A tool's own wide scene (Flow job scene__<tool id>) at the head of its screen, moving a little as the phone is tilted. False when no pack holds it. */
@Composable
fun SceneHeader(): Boolean {
    val id = LocalToolPicture.current ?: return false; val p = FlowArt.find(paintedIndex(), "scene__$id") ?: return false
    val ctx = LocalContext.current; val moving = remember(Packs.generation.intValue) { FlowArt.moving(ctx) }; val tilt by rememberTilt(moving)
    val img by rememberArtImage(p.path, 1080, 608)
    Box(Modifier.fillMaxWidth().aspectRatio(1.9f).clipToBounds().tapToSee("See this scene large") { SacredView.show(p) }.semantics { contentDescription = p.caption }) {
        img?.let { Image(it, null, Modifier.fillMaxSize().graphicsLayer { scaleX = 1.1f; scaleY = 1.1f; translationX = tilt.x * size.width * .045f; translationY = tilt.y * size.height * .045f }, contentScale = ContentScale.Crop) }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha = .35f), .3f to Color.Transparent, .62f to Color.Transparent, 1f to Night)))
    }
    return true
}

/** The painted ring dragon of [planet] (null: the dragon of seven colours), or null while no pack holds it. Its body's middle line is a circle of 40 percent of the picture's width. */
@Composable
fun rememberRingDragon(planet: String?): ImageBitmap? {
    val p = FlowArt.find(paintedIndex(), "dragon__ring-" + (planet?.lowercase() ?: "seven"))
    val img by rememberArtImage(p?.path, 1024, 1024); return if (p == null) null else img
}
/** Draws the painted dragon so that its body lies on the circle of radius [r] round [c]; false when there is none, and the drawn dragon should be used. */
fun DrawScope.paintedDragon(img: ImageBitmap?, c: Offset, r: Float): Boolean { if (img == null) return false; val s = (r / 0.40f).roundToInt()
    drawImage(img, IntOffset.Zero, IntSize(img.width, img.height), IntOffset((c.x - s / 2f).roundToInt(), (c.y - s / 2f).roundToInt()), IntSize(s, s), filterQuality = FilterQuality.High); return true }
