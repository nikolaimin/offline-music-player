package com.offlineplayer.music.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

private val Graphite = Color(0xFF15141A)
private val GraphiteDeep = Color(0xFF0F0E13)
private val MutedViolet = Color(0xFF2B2640)
private val VioletGlow = Color(0xFF5B3FA0)

/**
 * Фон приложения: гладкий графитовый градиент с приглушённым серо-фиолетовым оттенком
 * и едва заметным фиолетовым свечением по краям. Без текстур, шума и узоров.
 */
fun Modifier.appBackground(): Modifier = this.drawBehind {
    val w = size.width
    val h = size.height

    // Основа: от серо-фиолетового сверху к глубокому графиту снизу.
    drawRect(
        Brush.verticalGradient(
            0f to MutedViolet,
            0.45f to Graphite,
            1f to GraphiteDeep
        )
    )
    // Мягкое свечение справа и слева, чуть заметное.
    drawRect(
        Brush.radialGradient(
            colors = listOf(VioletGlow.copy(alpha = 0.22f), Color.Transparent),
            center = Offset(w * 1.05f, h * 0.18f),
            radius = w * 0.95f
        )
    )
    drawRect(
        Brush.radialGradient(
            colors = listOf(VioletGlow.copy(alpha = 0.14f), Color.Transparent),
            center = Offset(-w * 0.05f, h * 0.85f),
            radius = w * 0.9f
        )
    )
}
