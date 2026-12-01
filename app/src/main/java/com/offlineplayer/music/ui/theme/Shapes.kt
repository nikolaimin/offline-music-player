package com.offlineplayer.music.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Единое скругление блоков приложения: как у карточки трека. Кнопки, чипы, карточки, панели
 * и диалоги берут форму отсюда, поэтому радиус меняется в одном месте.
 */
val BlockCorner = 10.dp

val BlockShape = RoundedCornerShape(BlockCorner)

/** Диалоги и крупные окна Material тоже получают форму блока. */
val AppShapes = Shapes(
    large = BlockShape,
    extraLarge = BlockShape
)
