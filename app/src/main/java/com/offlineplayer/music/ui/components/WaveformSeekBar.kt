package com.offlineplayer.music.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.sin

private val PlayedStart = Color(0xFFA875FF)
private val PlayedEnd = Color(0xFFC5A2FF)
private val Unplayed = Color(0xFF29213D)
private val ThumbColor = Color(0xFFE3D3FF)

private const val BarCount = 64

/**
 * Правдоподобная «форма звука»: детерминированно строится из идентификатора трека,
 * поэтому у каждого трека своя дорожка, и она не меняется между открытиями плеера.
 */
internal fun waveformHeights(seed: String, count: Int = BarCount): FloatArray {
    var h = seed.hashCode().toLong() and 0xFFFFFFFFL
    fun next(): Float {
        h = (h * 1664525L + 1013904223L) and 0xFFFFFFFFL
        return (h ushr 8).toFloat() / (1L shl 24).toFloat()
    }
    val phase1 = next() * 6.28f
    val phase2 = next() * 6.28f
    return FloatArray(count) { i ->
        val t = i / count.toFloat()
        val envelope = 0.55f + 0.25f * sin(t * 6.28f * 1.5f + phase1) + 0.15f * sin(t * 6.28f * 4f + phase2)
        (envelope * (0.45f + 0.55f * next())).coerceIn(0.12f, 1f)
    }
}

/**
 * Полоса перемотки в виде waveform. [progress] — 0..1; касание и перетаскивание
 * сообщают новую долю через [onScrub], а [onScrubEnd] вызывается при отпускании.
 */
@Composable
fun WaveformSeekBar(
    progress: Float,
    seed: String,
    enabled: Boolean,
    onScrub: (Float) -> Unit,
    onScrubEnd: (Float) -> Unit,
    modifier: Modifier = Modifier,
    /** Цвет проигранной части; по умолчанию — лиловый Planix. */
    playedColor: Color? = null
) {
    val playedStart = playedColor?.let { lerp(it, Color.Black, 0.12f) } ?: PlayedStart
    val playedEnd = playedColor ?: PlayedEnd
    val thumbColor = playedColor?.let { lerp(it, Color.White, 0.6f) } ?: ThumbColor
    val heights = remember(seed) { waveformHeights(seed) }
    val scrub by rememberUpdatedState(onScrub)
    val scrubEnd by rememberUpdatedState(onScrubEnd)
    val fraction = progress.coerceIn(0f, 1f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { pos ->
                    val f = (pos.x / size.width).coerceIn(0f, 1f)
                    scrub(f)
                    scrubEnd(f)
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                var last = 0f
                detectDragGestures(
                    onDragStart = { pos ->
                        last = (pos.x / size.width).coerceIn(0f, 1f)
                        scrub(last)
                    },
                    onDragEnd = { scrubEnd(last) },
                    onDragCancel = { scrubEnd(last) }
                ) { change, _ ->
                    change.consume()
                    last = (change.position.x / size.width).coerceIn(0f, 1f)
                    scrub(last)
                }
            }
    ) {
        val n = heights.size
        val slot = size.width / n
        val barW = slot * 0.58f
        val maxH = size.height * 0.86f
        val cx = size.height / 2f
        val playedBrush = Brush.horizontalGradient(
            colors = listOf(playedStart, playedEnd),
            startX = 0f,
            endX = size.width
        )
        val x = fraction * size.width
        for (i in 0 until n) {
            val bh = heights[i] * maxH
            val left = i * slot + (slot - barW) / 2f
            val topLeft = Offset(left, cx - bh / 2f)
            val sz = Size(barW, bh)
            val r = CornerRadius(barW / 2f, barW / 2f)
            val center = left + barW / 2f
            if (center <= x) {
                drawRoundRect(brush = playedBrush, topLeft = topLeft, size = sz, cornerRadius = r)
            } else {
                drawRoundRect(color = Unplayed, topLeft = topLeft, size = sz, cornerRadius = r)
            }
        }
        if (enabled) {
            val tx = x.coerceIn(0f, size.width)
            drawCircle(playedEnd.copy(alpha = 0.18f), radius = 14.dp.toPx(), center = Offset(tx, cx))
            drawCircle(playedEnd.copy(alpha = 0.32f), radius = 9.dp.toPx(), center = Offset(tx, cx))
            drawCircle(thumbColor, radius = 5.dp.toPx(), center = Offset(tx, cx))
        }
    }
}
