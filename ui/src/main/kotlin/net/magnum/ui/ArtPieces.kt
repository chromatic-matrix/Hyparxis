package net.magnum.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.min
import kotlin.math.roundToInt

/*
 * The second painted set in use (owner, 21 Dec 2026: "better sacred icons, sacred lettering for headers and titles ... egyptian scarabs").
 * Pieces cut by tools/gen_art_skin.py (stage "pieces") into assets/art/pieces: painted dividers, banners (ribbon, cartouche, label plates),
 * textures, Egyptian statuettes, archangel figures, scarabs and zodiac medallions. Every one draws nothing when the skin is off or the piece
 * is missing, so the app looks as before; all are decorative (no semantics) unless they can be chosen (the seal stones).
 */

/** The highest alpha a texture fill is drawn at, under what the generator proved keeps 7:1 body text and 4.5:1 labels (ArtSkinTest checks it). */
const val TEXTURE_MAX_ALPHA = 0.16f

private fun parseHex(s: String): Color? = if (s.isBlank()) null else runCatching { Color(android.graphics.Color.parseColor(s)) }.getOrNull()

/** A piece fitted into whatever box [modifier] gives it (rows of statuettes, angels). */
@Composable
private fun PieceFill(key: String, modifier0: Modifier, alignment: Alignment = Alignment.BottomCenter) {
    val modifier = modifier0.tapToSee { SacredView.showPiece(key) }
    val a = ArtSkin.piece(key) ?: return
    val img by rememberArtImage(a.path, 256, 512)
    Box(modifier) { img?.let { Image(it, null, Modifier.fillMaxSize(), alignment = alignment, contentScale = ContentScale.Fit) } }
}

/** The painted parchment, tiled, as the page of the light theme. False when it is not in this build. */
@Composable
fun ParchmentGround(modifier: Modifier = Modifier): Boolean {
    val a = ArtSkin.piece("tex_parchment") ?: return false
    val img by rememberArtImage(a.path, 512, 512)
    val alpha = (if (a.alpha > 0f) a.alpha else 0.85f).coerceAtMost(0.9f)
    Box(modifier.fillMaxSize().drawWithCache {
        val b = img
        val brush = b?.let { ShaderBrush(ImageShader(it, TileMode.Repeated, TileMode.Repeated)) }
        onDrawBehind { if (brush != null) drawRect(brush, alpha = alpha) }
    })
    return true
}

/** A low-contrast texture fill (lapis or gold leaf) behind a card of [shape], at most [maxAlpha] (and never above [TEXTURE_MAX_ALPHA]). */
@Composable
fun Modifier.artTexture(key: String, shape: Shape, maxAlpha: Float = TEXTURE_MAX_ALPHA): Modifier {
    val a = if (artSkinOn() && !LightPage) ArtSkin.piece(key) else null
    val img = rememberArtImage(a?.path, 256, 256).value
    if (a == null || img == null) return this
    val alpha = min(min(maxAlpha, TEXTURE_MAX_ALPHA), if (a.alpha > 0f) a.alpha else TEXTURE_MAX_ALPHA)
    return this.drawWithCache {
        val brush = ShaderBrush(ImageShader(img, TileMode.Repeated, TileMode.Repeated))
        val outline = shape.createOutline(size, layoutDirection, this)
        onDrawBehind { drawOutline(outline, brush, alpha = alpha) }
    }
}

/** The painted divider bar of [area] (or [key]) across the width, at most [maxHeight] tall. False when there is none. */
@Composable
fun PaintedDivider(area: String, modifier: Modifier = Modifier, maxHeight: Dp = 22.dp, key: String? = null): Boolean {
    val a = if (artSkinOn()) ArtSkin.piece(key ?: ArtSkin.dividerKey(area)) else null
    if (a == null || a.w <= 0 || a.h <= 0) return false
    val img by rememberArtImage(a.path, 720, (720 * a.h / a.w).coerceAtLeast(1))
    Box(modifier.fillMaxWidth().height(maxHeight).clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
        img?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) } }
    return true
}

/** The text colour that sits on banner [key] (checked at 4.5:1 by the generator), or null when the banner is not drawn. */
@Composable
fun artBannerInk(key: String): Color? = if (artSkinOn()) ArtSkin.piece(key)?.let { parseHex(it.ink) } else null

/**
 * A painted banner (ribbon, cartouche or label plate) behind [content]: its ends at their own aspect, only the middle stretched; the glaze
 * the generator chose laid over the face. Set the content's text in [artBannerInk]. Without the piece: the content alone.
 */
@Composable
fun ArtBanner(key: String, modifier: Modifier = Modifier, height: Dp = 40.dp, content: @Composable () -> Unit) {
    val a = if (artSkinOn()) ArtSkin.piece(key) else null
    if (a == null || a.w <= 0 || a.h <= 0) { Box(modifier) { content() }; return }
    val img by rememberArtImage(a.path, a.w / 2, a.h / 2)
    val caps = if (a.caps > 0f) a.caps else 0.2f
    val capDp = height * (caps * a.w / a.h)
    val glaze = parseHex(a.glaze)?.copy(alpha = a.alpha.coerceIn(0f, 0.9f))
    Box(modifier.heightIn(min = height).drawWithCache {
        val b = img
        onDrawBehind {
            if (b != null) {
                val sh = b.height; val sw = b.width; val cw = (caps * sw).roundToInt().coerceIn(1, (sw / 2 - 1).coerceAtLeast(1))
                val dw = size.width.roundToInt(); val dh = size.height.roundToInt().coerceAtLeast(1)
                val dcw = (cw * size.height / sh).roundToInt().coerceIn(1, (dw / 2).coerceAtLeast(1))
                drawImage(b, IntOffset(0, 0), IntSize(cw, sh), IntOffset(0, 0), IntSize(dcw, dh), filterQuality = FilterQuality.Medium)
                drawImage(b, IntOffset(sw - cw, 0), IntSize(cw, sh), IntOffset(dw - dcw, 0), IntSize(dcw, dh), filterQuality = FilterQuality.Medium)
                if (dw - 2 * dcw > 0 && sw - 2 * cw > 0) drawImage(b, IntOffset(cw, 0), IntSize(sw - 2 * cw, sh), IntOffset(dcw, 0), IntSize(dw - 2 * dcw, dh), filterQuality = FilterQuality.Medium)
                if (glaze != null && glaze.alpha > 0f) drawRect(glaze, Offset(dcw.toFloat(), size.height * 0.25f), Size((dw - 2 * dcw).coerceAtLeast(0).toFloat(), size.height * 0.5f))
            }
        }
    }, contentAlignment = Alignment.Center) {
        Box(Modifier.padding(start = capDp + 4.dp, end = capDp + 4.dp, top = 6.dp, bottom = 6.dp)) { content() }
    }
}

/** The zodiac medallion of [sign] (an English name or a glyph) at [size]. False when there is none. */
@Composable
fun SignMedallion(sign: String?, size: Dp = 48.dp, modifier: Modifier = Modifier): Boolean =
    PaintedPiece(ArtSkin.zodiacKey(sign), size, size, modifier.tapToSee { SacredView.showPiece(ArtSkin.zodiacKey(sign)) })

/** The painted statuette of the Neter named [name] (Thoth/Djehuty, Isis/Auset, Osiris/Asar, Horus/Heru, Anubis/Anpu, Hathor/Het-Her, Maat, Ra, Sekhmet), [height] tall. */
@Composable
fun DeityStatue(name: String?, height: Dp = 160.dp, modifier: Modifier = Modifier): Boolean {
    val k = if (artSkinOn()) ArtSkin.deityKey(name) else null
    val a = ArtSkin.piece(k) ?: return false
    val w = if (a.w > 0 && a.h > 0) height * (a.w.toFloat() / a.h) else height * 0.5f
    return PaintedPiece(k, w, height, modifier.tapToSee { SacredView.showPiece(k) })
}

private val KEMET_ORDER = listOf("god_thoth", "god_isis", "god_osiris", "god_horus", "god_ra", "god_anubis", "god_hathor", "god_maat", "god_sekhmet")

/** The Kemet header: the nine painted statuettes in a row, the winged scarab in their midst (decorative). False without the art. */
@Composable
fun KemetHeaderArt(modifier: Modifier = Modifier, height: Dp = 96.dp): Boolean {
    if (!artSkinOn() || KEMET_ORDER.none { ArtSkin.piece(it) != null }) return false
    Row(modifier.fillMaxWidth().height(height).padding(horizontal = 6.dp), verticalAlignment = Alignment.Bottom) {
        KEMET_ORDER.take(4).forEach { PieceFill(it, Modifier.weight(1f).fillMaxHeight()) }
        if (ArtSkin.piece("scarab_hero") != null) PieceFill("scarab_hero", Modifier.weight(1.5f).fillMaxHeight().padding(bottom = 8.dp), Alignment.Center)
        KEMET_ORDER.drop(4).forEach { PieceFill(it, Modifier.weight(1f).fillMaxHeight()) }
    }
    return true
}

/** The Angels header: the four painted archangel figures, unlabelled (the paintings are generic). False without the art. */
@Composable
fun AngelsHeaderArt(modifier: Modifier = Modifier, height: Dp = 124.dp): Boolean {
    val keys = listOf("angel_sword", "angel_lily", "angel_staff", "angel_book")
    if (!artSkinOn() || keys.none { ArtSkin.piece(it) != null }) return false
    Row(modifier.fillMaxWidth().height(height).padding(horizontal = 10.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        keys.forEach { PieceFill(it, Modifier.weight(1f).fillMaxHeight().padding(horizontal = 2.dp)) } }
    return true
}

/** The nine scarabs of the sheet, the seal stones the owner can choose among (Amulets header, gallery). */
fun sealStoneKeys(): List<String> = ArtSkin.manifest?.pieces?.values?.filter { it.category == "scarabs" && it.key.startsWith("scarab_") && !it.key.startsWith("scarab_hero") }
    ?.map { it.key }?.sorted() ?: emptyList()

/**
 * The scarab header (Amulets; protection): the chosen seal stone large (the winged scarab until one is chosen) and, below, the nine scarabs to
 * choose from. The choice is decoration only, kept in the settings. False without the art.
 */
@Composable
fun ScarabHeader(modifier: Modifier = Modifier): Boolean {
    val ctx = LocalContext.current
    if (!artSkinOn() || ArtSkin.piece("scarab_hero") == null) return false
    val stones = sealStoneKeys()
    val chosen = ArtSkin.seal.takeIf { ArtSkin.piece(it) != null } ?: "scarab_hero"
    Column(modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        PaintedPiece(chosen, 190.dp, 168.dp, Modifier.tapToSee { SacredView.showPiece(chosen) })
        if (stones.isNotEmpty()) {
            Text("Seal stone", Modifier.padding(top = 4.dp), color = Dim, fontSize = 11.sp, fontFamily = ArtTitleFont)
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
                (listOf("scarab_hero") + stones).forEach { k -> val sel = k == chosen
                    val title = ArtSkin.piece(k)?.credit?.title ?: k
                    Box(Modifier.padding(3.dp).size(44.dp).then(if (sel) Modifier.border(1.5.dp, StyleBible.GoldLight, CircleShape) else Modifier)
                        .clickable { ArtSkin.setSeal(ctx, if (k == "scarab_hero") "" else k) }
                        .semantics { contentDescription = "Seal stone: $title"; role = Role.Button; selected = sel }, contentAlignment = Alignment.Center) {
                        PaintedPiece(k, 36.dp) } }
            }
        }
    }
    return true
}
