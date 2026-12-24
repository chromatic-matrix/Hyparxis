package net.magnum.ui

import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.ui.unit.sp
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
    /** The general rule: the new versions are shown unless he turns that off (owner, 23 Dec 2026, late: "I want all of the upgraded assets"). Any one picture can be set its own way: see [choose]. */
    fun on(ctx: Context) = ctx.getSharedPreferences("magnum_settings", Context.MODE_PRIVATE).getBoolean(PREF, true)
    private fun choices(ctx: Context) = ctx.getSharedPreferences("art_choice", Context.MODE_PRIVATE)
    fun upPath(k: String) = "art/flow/$k.webp"
    /** True when a pack holds the new version of [k] and he has not removed it. */
    fun hasUp(ctx: Context, k: String) = Packs.file(ctx, upPath(k)) != null && !Hidden.isHidden(ctx, "$k#up")
    /** True when the first picture is not to be shown at all: he removed it, or it is not on the phone (its pack is not added). */
    fun firstGone(ctx: Context, k: String, path: String) = Hidden.isHidden(ctx, "$k#first") || !Packs.has(ctx, path)
    /** His own choice for one picture: true the new version, false the first, null no choice made (the general rule applies). */
    fun choice(ctx: Context, path: String): Boolean? = key(path)?.let { when (choices(ctx).getString(it, null)) { "up" -> true; "first" -> false; else -> null } }
    /** Sets which version of one picture the app shows everywhere; null clears the choice. */
    fun choose(ctx: Context, path: String, up: Boolean?) { val k = key(path) ?: return
        choices(ctx).edit().apply { if (up == null) remove(k) else putString(k, if (up) "up" else "first") }.apply(); ArtSkin.forget(); Packs.generation.intValue++ }
    fun clearChoices(ctx: Context) { choices(ctx).edit().clear().apply(); ArtSkin.forget(); Packs.generation.intValue++ }
    /** Which version of [path] is shown: the one he chose for it; else by the general rule. Where only one of the two is there to show, that one. */
    fun showsUp(ctx: Context, path: String): Boolean { val k = key(path) ?: return false; if (!hasUp(ctx, k)) return false; if (firstGone(ctx, k, path)) return true
        return choice(ctx, path) ?: on(ctx) }
    /** The other version of a first picture when there is one to offer; null when there is none, or he removed it. */
    fun alt(ctx: Context, i: SeeItem): SeeItem? { val k = key(i.path) ?: return null; if (!hasUp(ctx, k)) return null
        return i.copy(path = upPath(k), hi = k, credit = "A new version made for this app, not a historical picture. The first version: " + i.credit, first = i) }
    fun set(ctx: Context, v: Boolean) { ctx.getSharedPreferences("magnum_settings", Context.MODE_PRIVATE).edit().putBoolean(PREF, v).apply(); ArtSkin.forget(); Packs.generation.intValue++ }
    fun count(ctx: Context): Int = java.io.File(Packs.root(ctx), "art/flow").list { _, n -> n.startsWith("up__") }?.size ?: 0
    /** The path to draw for [path]: see [showsUp]. */
    fun path(ctx: Context, path: String): String = if (showsUp(ctx, path)) upPath(key(path)!!) else path
    /** For the large viewer: the upgraded picture, with a way back to the first version; null when there is none. */
    fun item(ctx: Context, i: SeeItem): SeeItem? { val p = i.path ?: return null; val up = path(ctx, p); if (up == p) return null
        return i.copy(path = up, hi = key(p)!!, credit = "A new version made for this app, not a historical picture. The first version: " + i.credit, first = i) }
}

/** A tool's own wide scene (Flow job scene__<tool id>) at the head of its screen, moving a little as the phone is tilted. False when no pack holds it. */
/** Whether the scene picture at the top of a tool's page is shown tall. Small is the rule (a strip), so that the page has room to scroll; the choice is one for all pages. */
object HeaderScene {
    val tall = androidx.compose.runtime.mutableStateOf(false); @Volatile private var loaded = false
    fun load(ctx: android.content.Context) { if (!loaded) { tall.value = ctx.getSharedPreferences("magnum_settings", android.content.Context.MODE_PRIVATE).getBoolean("header_scene_tall", false); loaded = true } }
    fun set(ctx: android.content.Context, on: Boolean) { tall.value = on; loaded = true; ctx.getSharedPreferences("magnum_settings", android.content.Context.MODE_PRIVATE).edit().putBoolean("header_scene_tall", on).apply() }
}

@Composable
fun SceneHeader(): Boolean {
    if (ReadingMode.on.value) return false
    val id = LocalToolPicture.current ?: return false; val p = FlowArt.find(paintedIndex(), "scene__$id") ?: return false
    val ctx = LocalContext.current; val moving = remember(Packs.generation.intValue) { FlowArt.moving(ctx) }; val tilt by rememberTilt(moving)
    val img by rememberArtImage(p.path, 1080, 608)
    /* Owner, 24 Dec 2026: "the image at the top takes up way too much space". The scene is a low strip unless he opens it; the choice is kept for every page. */
    val tall = HeaderScene.tall.value; LaunchedEffect(Unit) { HeaderScene.load(ctx) }
    val ratio by androidx.compose.animation.core.animateFloatAsState(if (tall) 1.9f else 5.2f, label = "scene")
    Box(Modifier.fillMaxWidth().aspectRatio(ratio).clipToBounds().tapToSee("See this scene large") { SacredView.show(p) }.semantics { contentDescription = p.caption }) {
        img?.let { Image(it, null, Modifier.fillMaxSize().graphicsLayer { scaleX = 1.1f; scaleY = 1.1f; translationX = tilt.x * size.width * .045f; translationY = tilt.y * size.height * .045f }, contentScale = ContentScale.Crop) }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha = .35f), .3f to Color.Transparent, .62f to Color.Transparent, 1f to Night)))
        androidx.compose.material3.Text(if (tall) "▴" else "▾", Modifier.align(Alignment.BottomEnd).padding(6.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Color.Black.copy(alpha = .45f))
            .clickable(onClickLabel = if (tall) "Make the picture at the top small" else "Show the picture at the top tall") { HeaderScene.set(ctx, !tall) }.padding(horizontal = 12.dp, vertical = 4.dp)
            .semantics { contentDescription = if (tall) "Make the picture at the top small" else "Show the picture at the top tall" }, color = Color.White, fontSize = 16.sp)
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
