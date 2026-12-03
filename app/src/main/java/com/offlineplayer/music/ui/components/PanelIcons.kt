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

// Значки панели редактирования профиля. Рисуются сами, без набора иконок.

/** Крестик закрытия. */
@Composable
fun CloseIcon(
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val stroke = w * 0.1f
        drawLine(color, Offset(w * 0.2f, w * 0.2f), Offset(w * 0.8f, w * 0.8f), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.8f, w * 0.2f), Offset(w * 0.2f, w * 0.8f), stroke, StrokeCap.Round)
    }
}

/** Фотоаппарат. */
@Composable
fun CameraIcon(
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val stroke = Stroke(width = w * 0.075f, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Корпус с выступом видоискателя сверху.
        val body = Path().apply {
            moveTo(w * 0.1f, w * 0.34f)
            lineTo(w * 0.3f, w * 0.34f)
            lineTo(w * 0.37f, w * 0.2f)
            lineTo(w * 0.63f, w * 0.2f)
            lineTo(w * 0.7f, w * 0.34f)
            lineTo(w * 0.9f, w * 0.34f)
            lineTo(w * 0.9f, w * 0.8f)
            lineTo(w * 0.1f, w * 0.8f)
            close()
        }
        drawPath(body, color, style = stroke)
        // Объектив.
        drawCircle(color, radius = w * 0.17f, center = Offset(w * 0.5f, w * 0.54f), style = stroke)
    }
}

/** Корзина. */
@Composable
fun TrashIcon(
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
    size: Dp = 24.dp
) {
    LineTrashIcon(modifier = modifier, color = color, size = size)
}
