package com.offlineplayer.music.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Значок эквалайзера: три вертикальные линии с бегунками на разной высоте. */
@Composable
fun EqualizerIcon(
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val stroke = w * 0.075f
        val columns = listOf(0.22f, 0.5f, 0.78f)
        val knobs = listOf(0.62f, 0.34f, 0.52f)

        columns.forEachIndexed { i, x ->
            drawLine(color, Offset(w * x, w * 0.14f), Offset(w * x, w * 0.86f), stroke, StrokeCap.Round)
            drawCircle(color, radius = w * 0.11f, center = Offset(w * x, w * knobs[i]))
        }
    }
}
