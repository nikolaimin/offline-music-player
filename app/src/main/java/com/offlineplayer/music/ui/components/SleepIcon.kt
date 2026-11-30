package com.offlineplayer.music.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Значок режима сна: полумесяц. */
@Composable
fun SleepIcon(
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val moon = Path().apply {
            addOval(Rect(Offset(w * 0.46f, w * 0.54f), w * 0.32f))
        }
        val bite = Path().apply {
            addOval(Rect(Offset(w * 0.64f, w * 0.38f), w * 0.28f))
        }
        val crescent = Path.combine(PathOperation.Difference, moon, bite)
        drawPath(crescent, color)
    }
}
