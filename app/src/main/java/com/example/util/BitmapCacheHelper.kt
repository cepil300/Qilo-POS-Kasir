package com.example.util

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import java.io.File

/**
 * Bounded in-memory bitmap cache keyed by resource/file identity so rapid orientation
 * changes and layout switches never re-decode bundled images or trigger OOM spikes.
 */
object QiloImageCache {
    private val maxCacheBytes: Int = run {
        val maxAppMemoryBytes = Runtime.getRuntime().maxMemory().coerceAtLeast(16L * 1024L * 1024L)
        (maxAppMemoryBytes / 16L).coerceIn(4L * 1024L * 1024L, 24L * 1024L * 1024L).toInt()
    }

    private val bitmapCache = object : LruCache<String, ImageBitmap>(maxCacheBytes) {
        override fun sizeOf(key: String, value: ImageBitmap): Int {
            val bytes = value.width.toLong() * value.height.toLong() * 4L
            return bytes.coerceIn(1L, Int.MAX_VALUE.toLong()).toInt()
        }
    }

    fun getOrDecodeResource(
        context: Context,
        @DrawableRes resId: Int,
        maxDimensionPx: Int = 1024
    ): ImageBitmap? {
        val safeMaxDim = maxDimensionPx.coerceAtLeast(64)
        val cacheKey = "res:$resId:$safeMaxDim"
        bitmapCache.get(cacheKey)?.let { return it }

        val appContext = context.applicationContext ?: context
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(appContext.resources, resId, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return null
            }

            val opts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, safeMaxDim, safeMaxDim)
            }
            val decoded = BitmapFactory.decodeResource(appContext.resources, resId, opts)?.asImageBitmap()
            if (decoded != null) {
                bitmapCache.put(cacheKey, decoded)
            }
            decoded
        } catch (_: Throwable) {
            null
        }
    }

    fun getOrDecodeFile(
        path: String,
        maxDimensionPx: Int = 1024
    ): ImageBitmap? {
        if (path.isBlank()) return null
        val safeMaxDim = maxDimensionPx.coerceAtLeast(64)
        return try {
            val file = File(path)
            if (!file.exists() || file.length() <= 0L) return null
            val cacheKey = "file:${file.absolutePath}:${file.lastModified()}:${file.length()}:$safeMaxDim"
            bitmapCache.get(cacheKey)?.let { return it }

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return null
            }

            val opts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, safeMaxDim, safeMaxDim)
            }
            val decoded = BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
            if (decoded != null) {
                bitmapCache.put(cacheKey, decoded)
            }
            decoded
        } catch (_: Throwable) {
            null
        }
    }

    fun trimHalf() {
        bitmapCache.trimToSize(maxCacheBytes / 2)
    }

    fun clear() {
        bitmapCache.evictAll()
    }

    private fun calculateInSampleSize(
        width: Int,
        height: Int,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }
}

@Composable
fun rememberCachedResourcePainter(
    @DrawableRes resId: Int,
    maxDimensionPx: Int = 1024
): Painter {
    if (LocalInspectionMode.current) {
        return painterResource(id = resId)
    }
    val context = LocalContext.current
    val cachedBitmap = remember(resId, maxDimensionPx) {
        QiloImageCache.getOrDecodeResource(context, resId, maxDimensionPx)
    }
    return if (cachedBitmap != null) {
        remember(cachedBitmap) { BitmapPainter(cachedBitmap) }
    } else {
        painterResource(id = resId)
    }
}
