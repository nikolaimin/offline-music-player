package com.offlineplayer.music.ui.util

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color

/** Цвета плеера, подобранные под обложку. */
data class CoverPalette(
    /** Светлый акцент: кнопки, подсветка, проигранная часть дорожки. */
    val accent: Color,
    /** Глубокий тон для свечения фона сверху. */
    val glow: Color
)

/** Оттенок, насыщенность и яркость (0..360, 0..1, 0..1). */
internal data class Hsv(val h: Float, val s: Float, val v: Float)

internal fun rgbToHsv(rgb: Int): Hsv {
    val r = ((rgb shr 16) and 0xFF) / 255f
    val g = ((rgb shr 8) and 0xFF) / 255f
    val b = (rgb and 0xFF) / 255f
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val d = max - min
    val h = when {
        d == 0f -> 0f
        max == r -> 60f * (((g - b) / d) % 6f)
        max == g -> 60f * (((b - r) / d) + 2f)
        else -> 60f * (((r - g) / d) + 4f)
    }.let { if (it < 0) it + 360f else it }
    return Hsv(h, if (max == 0f) 0f else d / max, max)
}

/**
 * Главный «цветной» тон картинки. Почти чёрные, почти белые и серые точки не учитываются,
 * сочные и яркие весят больше. Оттенки собираются в 12 секторов; побеждает самый весомый.
 * null — обложка почти бесцветная (ч/б фото, серый фон): тогда остаются цвета Planix.
 */
internal fun dominantHue(pixels: IntArray): Hsv? {
    val weight = FloatArray(12)
    val sumS = FloatArray(12)
    val sumH = FloatArray(12)
    for (p in pixels) {
        val c = rgbToHsv(p)
        if (c.v < 0.18f || c.s < 0.22f) continue
        val w = c.s * c.v
        val i = (c.h / 30f).toInt().coerceIn(0, 11)
        weight[i] += w
        sumS[i] += c.s * w
        sumH[i] += c.h * w
    }
    val best = weight.indices.maxBy { weight[it] }
    // Цвета должно быть заметно много, иначе случайная цветная деталь перекрасит весь плеер.
    if (weight[best] < pixels.size * 0.04f) return null
    return Hsv(sumH[best] / weight[best], sumS[best] / weight[best], 1f)
}

/** Палитра по обложке или null, если обложка бесцветная. Вызывать в фоне. */
fun coverPalette(bitmap: Bitmap): CoverPalette? {
    val small = Bitmap.createScaledBitmap(bitmap, 32, 32, true)
    val pixels = IntArray(32 * 32)
    small.getPixels(pixels, 0, 32, 0, 0, 32, 32)
    if (small !== bitmap) small.recycle()
    val tone = dominantHue(pixels) ?: return null
    return CoverPalette(
        // Акцент светлый и спокойный: на тёмном фоне читается так же, как лиловый Planix.
        accent = Color.hsv(tone.h, tone.s.coerceIn(0.30f, 0.55f), 0.95f),
        glow = Color.hsv(tone.h, tone.s.coerceIn(0.50f, 0.85f), 0.42f)
    )
}
