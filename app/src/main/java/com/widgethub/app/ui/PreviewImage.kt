package com.widgethub.app.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * v2.1: the 108 preview PNGs are large (up to a few hundred KB each)
 * and the home grid + detail screen used to decode them on the main
 * thread every time they composed — part of the lag Jeetu reported
 * when scrolling. This loads them asynchronously (IO dispatcher,
 * never scaled) and caches the decoded bitmaps in an 8 MB LRU so
 * scrolling back is free. While a preview loads, a plain surface box
 * shows — no blank flash, no blocking the list.
 */
private val previewCache = object : LruCache<Int, Bitmap>(24 * 1024 * 1024) {
    override fun sizeOf(key: Int, bitmap: Bitmap): Int = bitmap.byteCount
}

@Composable
fun PreviewImage(
    drawableRes: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
) {
    val context = LocalContext.current
    var bitmap by remember(drawableRes) { mutableStateOf(previewCache.get(drawableRes)) }
    LaunchedEffect(drawableRes) {
        if (bitmap != null) return@LaunchedEffect
        val decoded = withContext(Dispatchers.IO) {
            try {
                val bounds = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                    inScaled = false
                }
                BitmapFactory.decodeResource(context.resources, drawableRes, bounds)
                var sample = 1
                while (bounds.outWidth / sample > 480 || bounds.outHeight / sample > 480) {
                    sample *= 2
                }
                BitmapFactory.decodeResource(
                    context.resources,
                    drawableRes,
                    BitmapFactory.Options().apply {
                        inScaled = false
                        inSampleSize = sample
                    },
                )
            } catch (_: Throwable) {
                null
            }
        }
        if (decoded != null) {
            previewCache.put(drawableRes, decoded)
            bitmap = decoded
        }
    }
    val loaded = bitmap
    if (loaded != null) {
        Image(
            bitmap = loaded.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
        )
    } else {
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
        )
    }
}
