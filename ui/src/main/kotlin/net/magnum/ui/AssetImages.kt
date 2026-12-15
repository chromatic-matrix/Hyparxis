package net.magnum.ui

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Bundled images decoded off the main thread and kept in a memory cache (1/8 of the app's heap), so lists scroll without stalls. */
object AssetImages {
    private val cache = object : LruCache<String, ImageBitmap>((Runtime.getRuntime().maxMemory() / 8 / 1024).toInt()) {
        override fun sizeOf(key: String, value: ImageBitmap) = (value.width * value.height * 4 / 1024).coerceAtLeast(1)
    }
    fun cached(path: String, sample: Int = 1): ImageBitmap? = cache.get("$path@$sample")
    /** Blocking decode (call from a background thread); null if the asset is missing. */
    fun load(ctx: android.content.Context, path: String, sample: Int = 1): ImageBitmap? = cached(path, sample) ?: runCatching {
        ctx.assets.open(path).use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }?.asImageBitmap()
    }.getOrNull()?.also { cache.put("$path@$sample", it) }
}

/** The image at an asset path, decoded on a background thread; null until ready (or if missing). */
@Composable
fun rememberAssetBitmap(path: String?, sample: Int = 1): State<ImageBitmap?> {
    val ctx = LocalContext.current
    return produceState(path?.let { AssetImages.cached(it, sample) }, path, sample) {
        if (path != null && value == null) value = withContext(Dispatchers.IO) { AssetImages.load(ctx, path, sample) }
    }
}
