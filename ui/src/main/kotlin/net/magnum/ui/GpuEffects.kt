package net.magnum.ui

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.delay
import net.magnum.core.Settings

/**
 * GPU environments (AGSL, Android 13+; the Galaxy S24 runs Android 14+). Each is one full-screen pass, no textures, lit in
 * the planetary hour's colours (c1 hour, c2 next hour, c3 day ruler), with the Moon's real illumination and day/night fed in.
 * Decorative only: none of these encodes data you need to read. Heavy fields render at half resolution and are scaled up
 * (soft fields lose nothing visible); frame rate is capped at 30 fps (60 with "Smooth motion"), and Adaptive lowers or stops it.
 */
object GpuEffects {
    private const val COMMON = """
uniform float2 res; uniform float t; uniform float moon; uniform float night;
layout(color) uniform half4 c1; layout(color) uniform half4 c2; layout(color) uniform half4 c3; layout(color) uniform half4 base;
float hash(float2 p) { return fract(sin(dot(p, float2(127.1, 311.7))) * 43758.5453); }
float2 hash2(float2 p) { return fract(sin(float2(dot(p, float2(127.1, 311.7)), dot(p, float2(269.5, 183.3)))) * 43758.5453); }
float noise(float2 p) { float2 i = floor(p); float2 f = fract(p); float2 u = f * f * (3.0 - 2.0 * f);
  return mix(mix(hash(i), hash(i + float2(1, 0)), u.x), mix(hash(i + float2(0, 1)), hash(i + float2(1, 1)), u.x), u.y); }
float fbm(float2 p) { float v = 0.0; float a = 0.5; for (int i = 0; i < 5; i++) { v += a * noise(p); p = p * 2.03 + float2(17.0, 9.0); a *= 0.5; } return v; }
half3 pal(float x) { x = fract(x); return x < 0.333 ? mix(c1.rgb, c2.rgb, x * 3.0) : (x < 0.666 ? mix(c2.rgb, c3.rgb, x * 3.0 - 1.0) : mix(c3.rgb, c1.rgb, x * 3.0 - 2.0)); }
float vig(float2 xy) { return smoothstep(1.3, 0.2, length(xy / res - 0.5) * 1.6); }
half3 stars(float2 xy, float scale, float density) { float2 g = floor(xy / scale); float2 h = hash2(g); float b = step(1.0 - density, h.x);
  float2 c = (g + 0.2 + 0.6 * h) * scale; float d = length(xy - c); return half3(b * smoothstep(2.2, 0.0, d) * (0.5 + 0.5 * h.y)); }
"""

    /** Curtains of light along the top of the sky; brighter when the Moon is dark (as real aurora are easier to see). */
    private const val AURORA = COMMON + """
half4 main(float2 xy) {
  float2 uv = xy / res.y; float s = t * 6.2831; half3 col = base.rgb * 0.8 + stars(xy, 7.0, 0.06) * 0.8;
  for (int i = 0; i < 3; i++) { float fi = float(i);
    float foot = 0.30 + 0.13 * fi + 0.07 * sin(uv.x * (1.6 + fi * 0.5) + s * (0.08 + 0.03 * fi) + fi * 2.0) + 0.06 * (fbm(float2(uv.x * 1.5 + fi * 7.0, s * 0.04)) - 0.5);
    float up = foot - uv.y;                                   // height above the curtain's lower edge
    float rays = 0.35 + 0.65 * pow(noise(float2(uv.x * 46.0 + fi * 13.0 + s * 0.15, fi)), 2.0);
    float curtain = smoothstep(-0.012, 0.004, up) * exp(-max(up, 0.0) * (5.5 + fi)) * rays;
    half3 cc = i == 0 ? c2.rgb : (i == 1 ? c1.rgb : c3.rgb);
    col += mix(cc, half3(1.0), 0.15 * smoothstep(0.02, 0.0, abs(up))) * curtain * (0.8 - 0.35 * moon); }
  return half4(col * vig(xy), 1.0);
}"""

    /** A kaleidoscopic field with six-fold (hexagonal) symmetry, slowly breathing: the psychedelic layer. */
    private const val FRACTAL = COMMON + """
float2 fold(float2 p, float n) { float a = atan(p.y, p.x); float r = length(p); float k = 3.14159 / n; a = mod(a, 2.0 * k); a = abs(a - k); return r * float2(cos(a), sin(a)); }
half4 main(float2 xy) {
  float2 p = (xy - res * 0.5) / res.y * 2.2; float s = t * 6.2831;
  float2 q = fold(p, 6.0);
  q = fold(q * 1.6 - float2(0.55, 0.0), 6.0);                 // second, smaller rosette: a mandala of mandalas
  float f = fbm(q * 2.4 + fbm(q * 1.7 + s * 0.03));
  float r = length(p);
  float rings = 0.5 + 0.5 * sin(r * 18.0 - s * 0.6 + f * 5.0);
  half3 col = pal(f * 1.6 + r * 0.45 - s * 0.03) * (0.25 + 0.75 * f) * (0.55 + 0.45 * rings);
  col = mix(base.rgb, col, 0.9) * (1.05 - 0.15 * night);
  return half4(col * vig(xy), 1.0);
}"""

    /** Voronoi crystal facets with prismatic (red/green/blue-split) edges that catch the hour's light. */
    private const val CRYSTAL = COMMON + """
float3 vor(float2 p, float s) { float2 g = floor(p); float2 f = fract(p); float d1 = 8.0; float d2 = 8.0; float id = 0.0;
  for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) { float2 o = float2(float(i), float(j)); float2 h = hash2(g + o);
    float2 c = o + 0.5 + 0.4 * sin(s * 0.05 + 6.2831 * h) - f; float d = dot(c, c);
    if (d < d1) { d2 = d1; d1 = d; id = hash(g + o); } else if (d < d2) { d2 = d; } }
  return float3(sqrt(d2) - sqrt(d1), id, d1); }
half4 main(float2 xy) {
  float2 uv = xy / res.y * 5.0; float s = t * 6.2831;
  float3 vr = vor(uv, s); float3 vg = vor(uv + float2(0.012, 0.0), s); float3 vb = vor(uv - float2(0.012, 0.0), s);
  half3 face = pal(vr.y * 0.9 + s * 0.005) * (0.30 + 0.35 * vr.y) * (1.0 - 0.6 * sqrt(vr.z));
  half3 edge = half3(smoothstep(0.06, 0.0, vr.x), smoothstep(0.06, 0.0, vg.x), smoothstep(0.06, 0.0, vb.x));
  half3 col = mix(base.rgb, face, 0.9) + edge * mix(half3(1.0), c1.rgb, 0.4) * 0.55;
  return half4(col * vig(xy), 1.0);
}"""

    /** Marbled flow, like hand-marbled book endpapers, in the hour's colours. */
    private const val FLUID = COMMON + """
half4 main(float2 xy) {
  float2 p = xy / res.y * 4.5; float s = t * 6.2831;
  for (int i = 1; i < 9; i++) { float fi = float(i); p += float2(0.6 / fi * sin(fi * p.y + s * 0.06 + 0.3 * fi), 0.5 / fi * cos(fi * p.x + s * 0.05)); }
  float v = 0.5 + 0.5 * sin(p.x * 3.0 + p.y * 1.7);
  float vein = smoothstep(0.035, 0.0, abs(sin(p.x * 3.0 + p.y * 1.7)));
  half3 col = pal(p.y * 0.12 + v * 0.35) * (0.25 + 0.6 * v) + half3(0.85, 0.75, 0.45) * vein * 0.25;
  col = mix(base.rgb, col, 0.85);
  return half4(col * vig(xy) * (1.0 - 0.12 * night), 1.0);
}"""

    /** Seven planetary orbits around a central light; bodies carry light trails behind them. */
    private const val ORBITS = COMMON + """
half4 main(float2 xy) {
  float2 p = (xy - res * 0.5) / res.y; p.y *= 1.55; float s = t * 6.2831;
  half3 col = base.rgb + stars(xy, 6.0, 0.05) * 0.7;
  float r = length(p); float a = atan(p.y, p.x);
  col += c3.rgb * 0.35 * exp(-r * 9.0) + half3(1.0, 0.9, 0.7) * 0.25 * exp(-r * 30.0);
  for (int i = 0; i < 7; i++) { float fi = float(i);
    float R = 0.07 + 0.058 * fi; float ring = exp(-abs(r - R) * 420.0);
    float speed = 0.9 / pow(R * 10.0, 1.5); float pa = s * speed * 0.4 + fi * 2.1;
    float da = mod(pa - a, 6.2831);                      // angle behind the body
    float trail = exp(-da * 2.2) * exp(-abs(r - R) * 260.0);
    float2 bp = R * float2(cos(pa), sin(pa)); float body = exp(-length(p - bp) * 160.0);
    half3 cc = (i - (i / 3) * 3) == 0 ? c1.rgb : ((i - (i / 3) * 3) == 1 ? c2.rgb : c3.rgb);
    col += cc * (ring * 0.18 + trail * 0.55) + half3(1.0) * body * 0.9; }
  return half4(col * vig(xy), 1.0);
}"""

    /** A deep-field sky: layered stars, the brightest with six-pointed diffraction spikes (as in James Webb images, from its hexagonal mirror segments), and dust lit in the hour's colours. */
    private const val DEEPFIELD = COMMON + """
half3 spiky(float2 xy, float scale) { float2 g = floor(xy / scale); half3 acc = half3(0.0);
  for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) { float2 gg = g + float2(float(i), float(j)); float2 h = hash2(gg);
    if (h.x > 0.80) { float2 c = (gg + 0.5 + 0.35 * (h - 0.5)) * scale; float2 d = xy - c; float r = length(d) + 0.001; float br = (h.x - 0.80) * 6.0;
      float an = atan(d.y, d.x); float spikes = pow(abs(cos(an * 3.0)), 70.0) + 0.5 * pow(abs(cos(an + 1.5708)), 160.0);
      acc += mix(half3(1.0), pal(h.y), 0.35) * br * (exp(-r * 0.3) * 1.4 + spikes * exp(-r * 0.025) * 0.9); } }
  return acc; }
half4 main(float2 xy) {
  float2 uv = xy / res.y; float s = t * 6.2831;
  float d = fbm(uv * 2.4 + float2(s * 0.01, 0.0)); float d2 = fbm(uv * 5.0 - float2(0.0, s * 0.008));
  half3 dust = mix(c1.rgb, c2.rgb, d2) * smoothstep(0.38, 0.75, d) * 0.85 + c3.rgb * smoothstep(0.5, 0.85, d2) * 0.45;
  half3 col = base.rgb + dust + stars(xy, 3.0, 0.08) * 0.6 + stars(xy + 31.0, 5.0, 0.05) * 0.8 + spiky(xy, 140.0);
  float2 m = xy - float2(res.x * 0.82, res.y * 0.12); col += half3(0.9, 0.92, 1.0) * moon * 0.22 * exp(-length(m) / (res.y * 0.06));
  return half4(col * vig(xy), 1.0);
}"""

    val SOURCES = mapOf("aurora" to AURORA, "fractal" to FRACTAL, "crystal" to CRYSTAL, "fluid" to FLUID, "orbits" to ORBITS, "deepfield" to DEEPFIELD)
    /** Fields soft enough to render at half resolution. */
    val HALF_RES = setOf("aurora", "fractal", "fluid")
    fun supported() = Build.VERSION.SDK_INT >= 33
}

/** Draws a GPU environment; false when the phone can't (caller shows the Canvas nebula instead). [still] freezes the clock. */
@Composable
fun GpuBackdrop(kind: String, colours: List<Color>, base: Color, moon: Float, night: Boolean, still: Boolean): Boolean {
    if (!GpuEffects.supported()) return false
    val src = GpuEffects.SOURCES[kind] ?: return false
    val shader = remember(kind) { runCatching { RuntimeShader(src) }.getOrNull() } ?: return false
    val fps = if (Settings.hiFps) 60 else 30
    var t by remember { mutableFloatStateOf(0.3f) }
    LaunchedEffect(still, fps) { if (!still) { val start = System.nanoTime() - (t * 180e9).toLong(); while (true) { t = (((System.nanoTime() - start) / 1e9) / 180.0 % 1.0).toFloat(); delay(1000L / fps) } } }
    val half = kind in GpuEffects.HALF_RES
    val cs = (colours + List(3) { Gold }).take(3)
    Box(Modifier.fillMaxSize()) {
        Canvas((if (half) Modifier.fillMaxWidth(0.5f).fillMaxHeight(0.5f).graphicsLayer { scaleX = 2f; scaleY = 2f; transformOrigin = TransformOrigin(0f, 0f) } else Modifier.fillMaxSize())) {
            shader.setFloatUniform("res", size.width, size.height); shader.setFloatUniform("t", t)
            shader.setFloatUniform("moon", moon); shader.setFloatUniform("night", if (night) 1f else 0f)
            shader.setColorUniform("c1", cs[0].toArgb()); shader.setColorUniform("c2", cs[1].toArgb()); shader.setColorUniform("c3", cs[2].toArgb())
            shader.setColorUniform("base", base.toArgb())
            drawRect(ShaderBrush(shader))
        }
    }
    return true
}
