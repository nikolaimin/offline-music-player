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
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Значки нижней панели по присланным дизайнам (рисуются кодом, красятся цветом вкладки).

private const val NoteData =
    "M21.563,0.17L10.453,3.569C9.107,3.953,8.016,5.357,8.016,6.703V18.26c0,0,0,0.158,0,0.162" +
        "c0,0-0.805-0.543-2.598-0.289c-2.633,0.374-4.768,2.395-4.768,4.515s2.135,3.419,4.768,3.045" +
        "c2.635-0.372,4.566-2.331,4.566-4.452c0,0,0-9.066,0-10.006s1.13-1.343,1.13-1.343l9.823-3.079" +
        "c0,0,1.087-0.365,1.087,0.641s0,8.031,0,8.031s0,0.002,0,0.006c0,0-1.001-0.576-2.794-0.358" +
        "c-2.633,0.319-4.768,2.298-4.768,4.417c0,2.121,2.135,3.463,4.768,3.143c2.635-0.319,4.77-2.297,4.77-4.418" +
        "V1.912C24,0.566,22.908-0.214,21.563,0.17z"

/** Музыка: нота. */
@Composable
fun MusicTabIcon(
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
    size: Dp = 30.dp
) {
    val path = PathParser().parsePathString(NoteData).toPath()
    Canvas(modifier = modifier.size(size)) {
        val k = this.size.width / 26f
        val scaled = Path().apply { addPath(path); transform(Matrix().apply { scale(k, k) }) }
        drawPath(scaled, color)
    }
}

/** Избранное: контурная закладка. */
@Composable
fun FavoriteTabIcon(
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
    size: Dp = 30.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val k = this.size.width / 24f
        val path = Path().apply {
            moveTo(6f * k, 3f * k)
            lineTo(18f * k, 3f * k)
            lineTo(18f * k, 21f * k)
            lineTo(12f * k, 16.5f * k)
            lineTo(6f * k, 21f * k)
            close()
        }
        drawPath(path, color, style = Stroke(width = 2f * k, join = StrokeJoin.Round))
    }
}

/** Плейлисты: экран с треугольником воспроизведения и двумя линиями сверху. */
@Composable
fun PlaylistTabIcon(
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
    size: Dp = 30.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val k = this.size.width / 24f
        val stroke = Stroke(width = 2f * k, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = color,
            topLeft = Offset(3f * k, 8f * k),
            size = Size(18f * k, 12f * k),
            cornerRadius = CornerRadius(2f * k),
            style = stroke
        )
        drawLine(color, Offset(6f * k, 4f * k), Offset(18f * k, 4f * k), strokeWidth = 2f * k, cap = StrokeCap.Round)
        val tri = Path().apply {
            moveTo(10f * k, 11.2f * k)
            lineTo(15f * k, 14f * k)
            lineTo(10f * k, 16.8f * k)
            close()
        }
        drawPath(tri, color, style = Stroke(width = 1.6f * k, join = StrokeJoin.Round))
    }
}
