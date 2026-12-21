package net.magnum.ui

import android.provider.Settings.Global
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import net.magnum.core.AstroEngine
import net.magnum.core.Daily
import net.magnum.core.Palette
import net.magnum.core.Settings
import java.time.Duration
import java.time.ZonedDateTime
import kotlin.math.cos
import kotlin.math.sin

/** What the glass theme needs at this moment: hour ruler, next ruler, day ruler, how far the hour has run. */
data class Cosmos(val on: Boolean, val hour: String = "Sun", val next: String = "Venus", val day: String = "Sun", val fraction: Double = 0.0,
                  val glass: Palette.Glass = Palette.glass("Sun", "Venus", "Sun", 0.0, true), val moonLit: Float = 0.5f, val moonWaxing: Boolean = true)

val LocalCosmos = compositionLocalOf { Cosmos(false) }

fun Long.c() = Color(this.toInt())

/** Background colour screens should use: transparent over the nebula or an art backdrop (ArtSkin.kt), Night otherwise. */
val Base: Color @Composable get() = if (LocalCosmos.current.on || LocalArtBackdrop.current) Color.Transparent else Night

/** Title faces (all SIL Open Font License; licences in assets/licenses). */
private val FACES: Map<String, FontFamily> by lazy {
    mapOf("cinzel" to R.font.cinzel, "cinzel_decorative" to R.font.cinzel_decorative, "uncial" to R.font.uncial, "im_fell" to R.font.im_fell,
        "unifraktur" to R.font.unifraktur, "medieval_sharp" to R.font.medieval_sharp, "almendra" to R.font.almendra,
        "orbitron" to R.font.orbitron, "exo2" to R.font.exo2, "rajdhani" to R.font.rajdhani, "pirataone" to R.font.pirataone, "grenze" to R.font.grenze,
        "noto_serif_display" to R.font.noto_serif_display, "metamorphous" to R.font.metamorphous, "eagle_lake" to R.font.eagle_lake,
        "fondamento" to R.font.fondamento, "new_rocker" to R.font.new_rocker).mapValues { FontFamily(Font(it.value)) }
}
val TITLE_FACE_NAMES = listOf("cinzel" to "Cinzel", "cinzel_decorative" to "Cinzel Decorative", "uncial" to "Uncial Antiqua", "im_fell" to "IM Fell English",
    "unifraktur" to "Unifraktur (blackletter)", "medieval_sharp" to "MedievalSharp", "almendra" to "Almendra",
    "orbitron" to "Orbitron (HUD)", "exo2" to "Exo 2 (HUD)", "rajdhani" to "Rajdhani (HUD)", "pirataone" to "Pirata One (gothic)",
    "grenze" to "Grenze Gotisch (gothic)", "noto_serif_display" to "Noto Serif Display", "metamorphous" to "Metamorphous (esoteric)",
    "eagle_lake" to "Eagle Lake (calligraphic)", "fondamento" to "Fondamento (manuscript)", "new_rocker" to "New Rocker (arcane)")
/** Each app's own style when the title face is "auto": Astra hologram (Orbitron), Arcana grimoire (IM Fell), Magus observatory (Cinzel). */
object AppStyle { @Volatile var defaultTitle = "cinzel" }
val TitleFont: FontFamily get() = FACES[if (Settings.titleFont == "auto") AppStyle.defaultTitle else Settings.titleFont] ?: FACES.getValue("cinzel")
val SymbolFont: FontFamily by lazy { FontFamily(Font(R.font.noto_symbols)) }

/** Recomputes the planetary hour every 30 s off the main thread. */
fun bodyFamily(key: String): FontFamily? = when (key) { "cormorant" -> FontFamily(Font(R.font.cormorant)); "spectral" -> FontFamily(Font(R.font.spectral)); else -> null }

@Composable
fun rememberCosmos(): Cosmos {
    var cos by remember { mutableStateOf(Cosmos(Settings.palette == "lumiere")) }
    LaunchedEffect(Settings.palette) {
        while (true) {
            cos = withContext(Dispatchers.Default) {
                runCatching {
                    val eng = AstroEngine(); val now = ZonedDateTime.now(eng.place.zone)
                    val h = eng.currentHour(now); val n = eng.currentHour(h.end.plusSeconds(1)); val day = eng.dayRuler(Daily.planetaryDate(eng, now))
                    val f = Duration.between(h.start, now).seconds.toDouble() / Duration.between(h.start, h.end).seconds.coerceAtLeast(1)
                    val lum = Settings.palette == "lumiere"
                    val mn = runCatching { eng.moon(now) }.getOrNull()
                    val lit = mn?.let { it.illuminatedPercent / 100f } ?: 0.5f
                    ThemeState.hour.value = h.ruler
                    Cosmos(lum, h.ruler, n.ruler, day, f, Palette.glass(h.ruler, n.ruler, day, f, lum), lit, mn?.waxing ?: true)
                }.getOrDefault(Cosmos(Settings.palette == "lumiere"))
            }
            delay(30_000)
        }
    }
    return cos
}

/** True when the phone asks for reduced motion (animator duration scale 0). */
@Composable
fun reducedMotion(): Boolean { val ctx = LocalContext.current; return remember { runCatching { Global.getFloat(ctx.contentResolver, Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }.getOrDefault(false) } }

/**
 * Nebula backdrop: Galaxy base, four soft clouds in the hour's pearled colour, the day ruler, Blueshift Green and Galaxy,
 * drifting on slow orbits; seeded star field that twinkles. "calm" or reduced motion = still; "off" = nothing drawn.
 */
@Composable
fun CosmicBackdrop(c: Cosmos) {
    val level = rememberEffectsLevel()
    if (!c.on || level == "off") return
    val still = level == "calm" || reducedMotion()
    val t by if (still) remember { mutableFloatStateOf(0.3f) } else rememberInfiniteTransition(label = "nebula")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(90_000, easing = LinearEasing)), label = "drift")
    val tw by if (still) remember { mutableFloatStateOf(0.5f) } else rememberInfiniteTransition(label = "stars")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(4_000, easing = LinearEasing), RepeatMode.Reverse), label = "twinkle")
    val stars = remember { val r = java.util.Random(777L); List(150) { Triple(r.nextFloat(), r.nextFloat(), r.nextFloat()) } }
    val neb = c.glass.nebula.map { it.c() }
    val u = Settings.universe; val (base, nebAlpha) = universeBase(u); val seeds = remember { UniverseSeeds() }
    Box(Modifier.fillMaxSize()) {
        val gpu = (u == "shader" && ShaderNebula(t, neb, Color(0xFF07061A))) ||
            (u in GpuEffects.SOURCES && GpuBackdrop(u, neb, base[1], c.moonLit, ThemeState.isNight(), still))
        if (!gpu) Canvas(Modifier.fillMaxSize()) {   // no blur layer: radial gradients are already soft, and a full-screen blur redrawn every frame costs battery
            drawRect(Brush.verticalGradient(if (u == "nebula") listOf(Palette.GALAXY.c(), Night, Color(0xFF07061A)) else base))
            val w = size.width; val h = size.height; val a = t * 2 * Math.PI
            neb.forEachIndexed { i, col ->
                val ph = a + i * 1.7; val cx = w * (0.5f + 0.32f * cos(ph + i).toFloat()); val cy = h * (0.35f + 0.28f * sin(ph * 0.8 + i * 2).toFloat())
                drawCircle(Brush.radialGradient(listOf(col.copy(alpha = 0.34f * nebAlpha), col.copy(alpha = 0.10f * nebAlpha), Color.Transparent), Offset(cx, cy), w * (0.55f + 0.1f * i)), w * (0.55f + 0.1f * i), Offset(cx, cy))
            }
        }
        if (u != "nebula" && u != "shader" && u !in GpuEffects.SOURCES) Canvas(Modifier.fillMaxSize()) { drawUniverse(u, t, tw, neb.firstOrNull() ?: Gold, seeds) }
        if (u !in GpuEffects.SOURCES) Canvas(Modifier.fillMaxSize()) {
            stars.forEachIndexed { i, (x, y, b) ->
                val alpha = (0.25f + 0.6f * b) * (if (i % 3 == 0) (0.55f + 0.45f * tw) else 1f)
                drawCircle(Color.White.copy(alpha = alpha.coerceIn(0f, 1f)), 0.6f + 1.6f * b, Offset(x * size.width, y * size.height))
            }
        }
    }
}
