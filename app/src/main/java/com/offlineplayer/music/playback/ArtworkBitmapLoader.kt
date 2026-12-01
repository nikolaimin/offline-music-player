package com.offlineplayer.music.playback

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.offlineplayer.music.R
import com.offlineplayer.music.data.ArtworkLoader
import java.util.concurrent.Executors

/** Адрес обложки трека внутри приложения: по нему загрузчик находит нужный трек. */
const val ArtworkUriScheme = "planix-art"

fun artworkUriFor(trackId: Long): Uri = Uri.parse("$ArtworkUriScheme://track/$trackId")

/**
 * Даёт уведомлению и экрану блокировки обложку трека: встроенную из файла или, если её нет,
 * логотип Planix. Обычный загрузчик Media3 с обложками из памяти телефона не справляется.
 */
@UnstableApi
class ArtworkBitmapLoader(context: Context) : BitmapLoader {

    private val appContext = context.applicationContext
    private val executor = MoreExecutors.listeningDecorator(Executors.newSingleThreadExecutor())

    override fun supportsMimeType(mimeType: String): Boolean = true

    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> =
        executor.submit<Bitmap> {
            BitmapFactory.decodeByteArray(data, 0, data.size)
                ?: throw IllegalArgumentException("Не удалось разобрать изображение")
        }

    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> =
        executor.submit<Bitmap> {
            val trackId = if (uri.scheme == ArtworkUriScheme) uri.lastPathSegment?.toLongOrNull() else null
            val cover = trackId?.let { ArtworkLoader.loadCached(appContext, it) }
            scaled(cover ?: fallbackLogo())
        }

    private fun fallbackLogo(): Bitmap =
        BitmapFactory.decodeResource(appContext.resources, R.drawable.planix_logo)

    /** Крупные картинки по каналу уведомлений передавать нельзя: ужимаем до 512 пикселей. */
    private fun scaled(bitmap: Bitmap): Bitmap {
        val longest = maxOf(bitmap.width, bitmap.height)
        if (longest <= MaxSidePx) return bitmap
        val k = MaxSidePx.toFloat() / longest
        return Bitmap.createScaledBitmap(
            bitmap, (bitmap.width * k).toInt().coerceAtLeast(1), (bitmap.height * k).toInt().coerceAtLeast(1), true
        )
    }

    private companion object {
        const val MaxSidePx = 512
    }
}
