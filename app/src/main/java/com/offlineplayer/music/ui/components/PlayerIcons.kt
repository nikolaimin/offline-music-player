package com.offlineplayer.music.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp

// Кнопки плеера по присланным дизайнам. Нарисованы кодом, поэтому остаются чёткими
// при любом размере и красятся в нужный цвет.

// Две планки паузы и те же две части, сложенные в треугольник воспроизведения.
// Точки в одном порядке (верх-лево, верх-право, низ-право, низ-лево), поэтому фигуры плавно перетекают.
private val PauseLeft = listOf(.18f to .14f, .32f to .14f, .32f to .86f, .18f to .86f)
private val PauseRight = listOf(.68f to .14f, .82f to .14f, .82f to .86f, .68f to .86f)
private val PlayLeft = listOf(.18f to .14f, .50f to .3258f, .50f to .6742f, .18f to .86f)
private val PlayRight = listOf(.56f to .3606f, .80f to .50f, .80f to .50f, .56f to .6394f)

/** Пауза и воспроизведение: планки плавно превращаются в треугольник и обратно. */
@Composable
fun PlayPauseIcon(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    size: Dp = 24.dp
) {
    // 0 — пауза (две планки, трек играет), 1 — треугольник (можно запустить).
    val progress by animateFloatAsState(
        targetValue = if (isPlaying) 0f else 1f,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "playPauseMorph"
    )

    Canvas(modifier = modifier.size(size)) {
        // Треугольник чуть сдвигаем вправо: так он выглядит по центру кнопки.
        val shiftX = this.size.width * 0.02f * progress
        drawMorph(PauseLeft, PlayLeft, progress, color, shiftX)
        drawMorph(PauseRight, PlayRight, progress, color, shiftX)
    }
}

private fun DrawScope.drawMorph(
    from: List<Pair<Float, Float>>,
    to: List<Pair<Float, Float>>,
    t: Float,
    color: Color,
    shiftX: Float
) {
    val w = this.size.width
    val path = Path()
    for (i in from.indices) {
        val x = lerp(from[i].first, to[i].first, t) * w + shiftX
        val y = lerp(from[i].second, to[i].second, t) * w
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    // Заливка и контур одним цветом со скруглёнными стыками дают мягкие углы.
    drawPath(path, color, style = Fill)
    drawPath(path, color, style = Stroke(width = w * 0.08f, join = StrokeJoin.Round))
}

/** Перемотка вперёд: два контурных треугольника, направленных вправо. */
@Composable
fun FastForwardIcon(
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    size: Dp = 24.dp
) {
    DoubleTriangleIcon(mirrored = false, modifier = modifier, color = color, size = size)
}

/** Перемотка назад: те же треугольники, направленные влево. */
@Composable
fun RewindIcon(
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    size: Dp = 24.dp
) {
    DoubleTriangleIcon(mirrored = true, modifier = modifier, color = color, size = size)
}

@Composable
private fun DoubleTriangleIcon(mirrored: Boolean, modifier: Modifier, color: Color, size: Dp) {
    Canvas(modifier = modifier.size(size)) {
        // Рисунок задан на сетке 50×50.
        val k = this.size.width / 50f
        fun px(x: Float) = (if (mirrored) 49f - x else x) * k
        fun py(y: Float) = (y + 0.5f) * k

        val path = Path().apply {
            moveTo(px(4f), py(9f))
            lineTo(px(4f), py(40.5f))
            lineTo(px(24.5f), py(24.75f))
            close()
            moveTo(px(24.5f), py(9f))
            lineTo(px(24.5f), py(40.5f))
            lineTo(px(47.5f), py(24.75f))
            close()
        }
        drawPath(path, color, style = Stroke(width = 2.2f * k, join = StrokeJoin.Miter))
    }
}
