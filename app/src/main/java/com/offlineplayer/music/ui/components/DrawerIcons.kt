package com.offlineplayer.music.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

// Значки боковой панели. Контурные, линия 2/24 с круглыми концами, как у значков нижней панели
// (избранное и плейлисты берутся оттуда же).

/** Статистика: три столбика разной высоты. */
@Composable
fun StatsIcon(
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val k = this.size.width / 24f
        listOf(6f to 13f, 12f to 5f, 18f to 9f).forEach { (x, top) ->
            drawLine(color, Offset(x * k, 20f * k), Offset(x * k, top * k), 2f * k, StrokeCap.Round)
        }
    }
}

/** Настройки: шестерёнка (кольцо с зубцами и отверстием). */
@Composable
fun SettingsIcon(
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val k = this.size.width / 24f
        val center = Offset(12f * k, 12f * k)
        drawCircle(color, radius = 5.6f * k, center = center, style = Stroke(width = 2f * k))
        drawCircle(color, radius = 2f * k, center = center, style = Stroke(width = 2f * k))
        // Восемь зубцов вокруг кольца.
        for (i in 0 until 8) {
            val angle = Math.toRadians(i * 45.0)
            val dx = cos(angle).toFloat()
            val dy = sin(angle).toFloat()
            drawLine(
                color,
                Offset(center.x + dx * 7.8f * k, center.y + dy * 7.8f * k),
                Offset(center.x + dx * 9.8f * k, center.y + dy * 9.8f * k),
                2f * k,
                StrokeCap.Round
            )
        }
    }
}

/** О приложении: буква «i» в круге. */
@Composable
fun InfoIcon(
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val k = this.size.width / 24f
        drawCircle(color, radius = 9f * k, center = Offset(12f * k, 12f * k), style = Stroke(width = 2f * k))
        drawLine(color, Offset(12f * k, 11f * k), Offset(12f * k, 16.5f * k), 2f * k, StrokeCap.Round)
        drawCircle(color, radius = 1.1f * k, center = Offset(12f * k, 7.9f * k))
    }
}
