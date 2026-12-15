package net.magnum.ui

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.toArgb

/**
 * GPU nebula (Android 13+, AGSL RuntimeShader): domain-warped fractal noise lit in the three hour/paint colours, with a
 * slow drift. One full-screen pass, no textures. Older phones fall back to the Canvas nebula. Decorative only.
 */
private const val NEBULA_AGSL = """
uniform float2 res; uniform float t; layout(color) uniform half4 c1; layout(color) uniform half4 c2; layout(color) uniform half4 c3; layout(color) uniform half4 base;
float hash(float2 p) { return fract(sin(dot(p, float2(127.1, 311.7))) * 43758.5453); }
float noise(float2 p) { float2 i = floor(p); float2 f = fract(p); float2 u = f * f * (3.0 - 2.0 * f);
  return mix(mix(hash(i), hash(i + float2(1, 0)), u.x), mix(hash(i + float2(0, 1)), hash(i + float2(1, 1)), u.x), u.y); }
float fbm(float2 p) { float v = 0.0; float a = 0.5; for (int i = 0; i < 5; i++) { v += a * noise(p); p = p * 2.03 + float2(17.0, 9.0); a *= 0.5; } return v; }
half4 main(float2 xy) {
  float2 uv = xy / res.y; float s = t * 6.2831;
  float2 q = float2(fbm(uv * 1.6 + float2(0.0, s * 0.05)), fbm(uv * 1.6 + float2(5.2, 1.3 - s * 0.04)));
  float2 r = float2(fbm(uv * 1.6 + 3.0 * q + float2(1.7, 9.2) + s * 0.03), fbm(uv * 1.6 + 3.0 * q + float2(8.3, 2.8)));
  float f = fbm(uv * 1.6 + 3.5 * r);
  half3 col = mix(base.rgb, c1.rgb, clamp(f * f * 2.2, 0.0, 1.0));
  col = mix(col, c2.rgb, clamp(length(q) * 0.55, 0.0, 1.0) * 0.6);
  col = mix(col, c3.rgb, clamp(r.x * r.x * 0.9, 0.0, 1.0) * 0.45);
  col *= 0.35 + 0.75 * f;
  float vig = smoothstep(1.25, 0.25, length(xy / res - 0.5) * 1.6);
  return half4(col * vig, 1.0);
}
"""

@Composable
fun ShaderNebula(t: Float, colours: List<Color>, base: Color): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
    return ShaderNebula33(t, colours, base)
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun ShaderNebula33(t: Float, colours: List<Color>, base: Color): Boolean {
    val shader = remember { runCatching { RuntimeShader(NEBULA_AGSL) }.getOrNull() } ?: return false   // compile failure: fall back, never crash
    val c = (colours + List(3) { Gold }).take(3)
    Canvas(Modifier.fillMaxSize()) {
        shader.setFloatUniform("res", size.width, size.height); shader.setFloatUniform("t", t)
        listOf("c1", "c2", "c3").forEachIndexed { i, n -> shader.setColorUniform(n, c[i].toArgb()) }
        shader.setColorUniform("base", base.toArgb())
        drawRect(ShaderBrush(shader))
    }
    return true
}
