package com.offlineplayer.music.ui.util

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

private val cache = LruCache<String, ImageBitmap>(60)

/** Картинка по ссылке (обложки рекомендаций). Небольшой кэш в памяти, без сторонних библиотек. */
@Composable
fun rememberRemoteImage(url: String): ImageBitmap? {
    val image by produceState(initialValue = cache.get(url), url) {
        if (value != null || url.isBlank()) return@produceState
        value = withContext(Dispatchers.IO) {
            runCatching {
                val c = URL(url).openConnection() as HttpURLConnection
                c.connectTimeout = 8000
                c.readTimeout = 8000
                try {
                    c.inputStream.use { BitmapFactory.decodeStream(it) }?.asImageBitmap()
                } finally {
                    c.disconnect()
                }
            }.getOrNull()
        }?.also { cache.put(url, it) }
    }
    return image
}
