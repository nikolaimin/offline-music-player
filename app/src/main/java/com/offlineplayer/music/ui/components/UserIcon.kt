package com.offlineplayer.music.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Иконка пользователя (голова и плечи). Рисуется сама, без набора иконок. */
@Composable
fun UserIcon(
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val stroke = Stroke(width = w * 0.07f, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Скруглённая рамка.
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.12f, w * 0.12f),
            size = Size(w * 0.76f, w * 0.76f),
            cornerRadius = CornerRadius(w * 0.1f),
            style = stroke
        )
        // Силуэт: плечи, шея и голова одной линией, концы упираются в нижнюю грань рамки.
        val bust = Path().apply {
            moveTo(w * 0.22f, w * 0.88f)
            cubicTo(w * 0.26f, w * 0.78f, w * 0.38f, w * 0.76f, w * 0.42f, w * 0.67f)
            lineTo(w * 0.42f, w * 0.60f)
            cubicTo(w * 0.37f, w * 0.57f, w * 0.35f, w * 0.48f, w * 0.36f, w * 0.40f)
            cubicTo(w * 0.36f, w * 0.28f, w * 0.43f, w * 0.23f, w * 0.50f, w * 0.23f)
            cubicTo(w * 0.57f, w * 0.23f, w * 0.64f, w * 0.28f, w * 0.64f, w * 0.40f)
            cubicTo(w * 0.65f, w * 0.48f, w * 0.63f, w * 0.57f, w * 0.58f, w * 0.60f)
            lineTo(w * 0.58f, w * 0.67f)
            cubicTo(w * 0.62f, w * 0.76f, w * 0.74f, w * 0.78f, w * 0.78f, w * 0.88f)
        }
        drawPath(bust, color, style = stroke)
    }
}

/** Значок меню: три горизонтальные полоски. */
@Composable
fun MenuIcon(
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val stroke = w * 0.095f
        listOf(0.27f, 0.5f, 0.73f).forEach { fraction ->
            drawLine(
                color = color,
                start = Offset(w * 0.16f, w * fraction),
                end = Offset(w * 0.84f, w * fraction),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
    }
}
