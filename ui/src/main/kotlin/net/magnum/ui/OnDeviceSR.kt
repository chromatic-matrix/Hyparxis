package net.magnum.ui

import android.content.Context
import android.graphics.Bitmap
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

/**
 * On-device 4x super-resolution: Real-ESRGAN general x4v3 (BSD-3, xinntao; LiteRT build), 128 px tiles with feathered
 * overlap. Input NHWC 0..1, output NCHW 0..1 (checked against the desktop ONNX model: mean difference 0.00001).
 * Used for figures rendered from the owner's own copies, which cannot ship pre-enhanced. Blank paper tiles skip the model.
 */
object OnDeviceSR {
    private const val T = 128; private const val OV = 16; private const val STEP = T - 2 * OV
    @Volatile private var interp: Interpreter? = null

    private fun model(ctx: Context): MappedByteBuffer = ctx.assets.openFd("sr/realesr_general_x4v3.tflite").use { fd ->
        FileInputStream(fd.fileDescriptor).channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength) }

    fun available(ctx: Context): Boolean = runCatching { get(ctx) != null }.getOrDefault(false)

    @Synchronized private fun get(ctx: Context): Interpreter? = interp ?: runCatching {
        Interpreter(model(ctx), Interpreter.Options().setNumThreads(4).setUseXNNPACK(true)).also { interp = it }
    }.getOrNull()

    /** 4x upscale. Large inputs are first reduced so the result stays within [maxOut] on the long side. */
    fun upscale(ctx: Context, src0: Bitmap, maxOut: Int = 2400): Bitmap? {
        val ip = get(ctx) ?: return null
        val src = FigureTools.scaled(src0, maxOut / 4)
        val w = src.width; val h = src.height
        val px = IntArray(w * h); src.getPixels(px, 0, w, 0, 0, w, h)
        val W = w * 4; val H = h * 4
        val acc = FloatArray(W * H * 3); val wt = FloatArray(W * H)
        val input = ByteBuffer.allocateDirect(T * T * 3 * 4).order(ByteOrder.nativeOrder())
        val output = ByteBuffer.allocateDirect(3 * T * 4 * T * 4 * 4).order(ByteOrder.nativeOrder())
        val ramp = FloatArray(T * 4) { i -> val r = OV * 4; when { i < r -> 0.05f + 0.95f * i / r; i >= T * 4 - r -> 0.05f + 0.95f * (T * 4 - 1 - i) / r; else -> 1f } }
        fun clampPx(x: Int, y: Int): Int { val xx = if (x < 0) -x else if (x >= w) 2 * w - 2 - x else x; val yy = if (y < 0) -y else if (y >= h) 2 * h - 2 - y else y
            return px[yy.coerceIn(0, h - 1) * w + xx.coerceIn(0, w - 1)] }
        var ty = -OV
        while (ty < h - OV) {
            var tx = -OV
            while (tx < w - OV) {
                input.rewind(); var minL = 255
                for (y in 0 until T) for (x in 0 until T) { val c = clampPx(tx + x, ty + y)
                    val r = c shr 16 and 255; val g = c shr 8 and 255; val b = c and 255; minL = minOf(minL, (r + g + b) / 3)
                    input.putFloat(r / 255f); input.putFloat(g / 255f); input.putFloat(b / 255f) }
                val blank = minL > 238
                if (!blank) { output.rewind(); input.rewind(); ip.run(input, output); output.rewind() }
                val fo = output.asFloatBuffer(); val plane = T * 4 * T * 4
                for (oy in 0 until T * 4) { val gy = ty * 4 + oy; if (gy < 0 || gy >= H) continue
                    for (ox in 0 until T * 4) { val gx = tx * 4 + ox; if (gx < 0 || gx >= W) continue
                        val k = ramp[ox] * ramp[oy]; val gi = gy * W + gx
                        if (blank) { val c = clampPx(tx + ox / 4, ty + oy / 4); acc[gi * 3] += k * (c shr 16 and 255) / 255f; acc[gi * 3 + 1] += k * (c shr 8 and 255) / 255f; acc[gi * 3 + 2] += k * (c and 255) / 255f }
                        else { val o = oy * T * 4 + ox; acc[gi * 3] += k * fo.get(o); acc[gi * 3 + 1] += k * fo.get(plane + o); acc[gi * 3 + 2] += k * fo.get(2 * plane + o) }
                        wt[gi] += k } }
                tx += STEP
            }
            ty += STEP
        }
        val out = IntArray(W * H) { i -> val d = wt[i].coerceAtLeast(1e-6f)
            fun ch(v: Float) = (v / d * 255f + 0.5f).toInt().coerceIn(0, 255)
            (0xFF shl 24) or (ch(acc[i * 3]) shl 16) or (ch(acc[i * 3 + 1]) shl 8) or ch(acc[i * 3 + 2]) }
        return Bitmap.createBitmap(out, W, H, Bitmap.Config.ARGB_8888)
    }
}
