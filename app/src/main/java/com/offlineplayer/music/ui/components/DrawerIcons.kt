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
    LineGearIcon(modifier = modifier, color = color, size = size)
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

/** Редактирование: карандаш. */
@Composable
fun PencilIcon(
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
    size: Dp = 24.dp
) {
    LineEditIcon(modifier = modifier, color = color, size = size)
}

/** Итоги года: четырёхлучевая звезда-искра и маленькая искра рядом. */
@Composable
fun RecapIcon(
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val k = this.size.width / 24f
        fun spark(cx: Float, cy: Float, r: Float) {
            val p = androidx.compose.ui.graphics.Path().apply {
                moveTo(cx * k, (cy - r) * k)
                quadraticTo(cx * k, cy * k, (cx + r) * k, cy * k)
                quadraticTo(cx * k, cy * k, cx * k, (cy + r) * k)
                quadraticTo(cx * k, cy * k, (cx - r) * k, cy * k)
                quadraticTo(cx * k, cy * k, cx * k, (cy - r) * k)
                close()
            }
            drawPath(p, color, style = Stroke(width = 1.8f * k, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        }
        spark(10f, 13f, 8f)
        spark(19f, 5f, 3.5f)
    }
}
