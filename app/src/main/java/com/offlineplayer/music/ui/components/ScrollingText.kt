package com.offlineplayer.music.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MarqueeAnimationMode
import androidx.compose.foundation.basicMarquee
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Бегущая строка для длинного названия: текст плавно уезжает влево, только если не помещается.
 * Короткие названия стоят на месте. Пауза перед стартом и между кругами — чтобы успеть прочитать начало.
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.scrollingText(enabled: Boolean = true): Modifier =
    if (!enabled) this else this.basicMarquee(
        iterations = Int.MAX_VALUE,
        animationMode = MarqueeAnimationMode.Immediately,
        initialDelayMillis = 1500,
        repeatDelayMillis = 2000,
        spacing = androidx.compose.foundation.MarqueeSpacing(40.dp),
        velocity = 32.dp
    )
