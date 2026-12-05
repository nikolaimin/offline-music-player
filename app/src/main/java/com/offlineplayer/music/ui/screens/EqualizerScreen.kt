package com.offlineplayer.music.ui.screens

import com.offlineplayer.music.ui.theme.BlockShape
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.offlineplayer.music.data.CustomPreset
import com.offlineplayer.music.playback.EqualizerPresets
import com.offlineplayer.music.playback.ExtraEffectMax
import com.offlineplayer.music.playback.EqualizerState
import com.offlineplayer.music.ui.components.appBackground
import com.offlineplayer.music.ui.theme.Accent
import com.offlineplayer.music.ui.theme.Background
import com.offlineplayer.music.ui.theme.CardColor
import com.offlineplayer.music.ui.theme.SecondaryFont
import com.offlineplayer.music.ui.theme.SecondaryText
import java.util.Locale
import kotlin.math.roundToInt
import com.offlineplayer.music.R
import androidx.compose.ui.res.stringResource

/** Шаг ползунка полосы: полдецибела. */
private const val StepMb = 50

@Composable
fun EqualizerScreen(
    state: EqualizerState,
    onClose: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onPreset: (Int) -> Unit,
    onBandChange: (band: Int, levelMb: Int) -> Unit,
    onBandChangeFinished: () -> Unit,
    onBassChange: (Int) -> Unit,
    onVirtualizerChange: (Int) -> Unit,
    onLoudnessChange: (Int) -> Unit,
    onReset: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .appBackground()
            .systemBarsPadding()
            .padding(horizontal = 24.dp)
    ) {
        // Верхняя строка: закрыть, заголовок, переключатель
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoundButton(text = "⌄", size = 44.dp, textSize = 26, onClick = onClose)
            Text(
                text = stringResource(R.string.eq_title),
                color = Accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 2.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = state.enabled,
                onCheckedChange = onToggle,
                enabled = state.available,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = Accent,
                    uncheckedThumbColor = SecondaryText,
                    uncheckedTrackColor = CardColor,
                    uncheckedBorderColor = SecondaryText
                )
            )
        }

        if (!state.available) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.eq_unavailable),
                    color = SecondaryText,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
            }
            return@Column
        }

        // Пока эквалайзер выключен, элементы приглушены и не реагируют на нажатия.
        val controlsAlpha = if (state.enabled) 1f else 0.4f

        Column(
            modifier = Modifier
                .weight(1f)
                .graphicsLayer { alpha = controlsAlpha }
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Пресеты
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                itemsIndexed(EqualizerPresets) { index, preset ->
                    PresetChip(
                        text = preset.title,
                        selected = state.preset == index,
                        onClick = { if (state.enabled) onPreset(index) }
                    )
                }
                if (state.preset == CustomPreset) {
                    item { PresetChip(text = stringResource(R.string.eq_custom), selected = true, onClick = {}) }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Полосы частот
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(BlockShape)
                    .background(CardColor)
                    .padding(horizontal = 8.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    state.levelsMb.forEachIndexed { band, level ->
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(52.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = formatGain(level),
                                color = SecondaryText,
                                fontFamily = SecondaryFont,
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            BandSlider(
                                levelMb = level,
                                minMb = state.minLevelMb,
                                maxMb = state.maxLevelMb,
                                enabled = state.enabled,
                                onChange = { onBandChange(band, it) },
                                onChangeFinished = onBandChangeFinished,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = formatFrequency(state.bandFreqsHz.getOrNull(band) ?: 0),
                                color = SecondaryText,
                                fontFamily = SecondaryFont,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            // Дополнительные эффекты: показываются только те, что поддерживает телефон.
            if (state.bassSupported || state.virtualizerSupported || state.loudnessSupported) {
                Spacer(modifier = Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(BlockShape)
                        .background(CardColor)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    if (state.bassSupported) {
                        EffectSlider(stringResource(R.string.eq_bass), state.bass, 0, ExtraEffectMax, "${state.bass / 10}%", state.enabled, onBassChange, onBandChangeFinished)
                    }
                    if (state.virtualizerSupported) {
                        EffectSlider(stringResource(R.string.eq_surround), state.virtualizer, 0, ExtraEffectMax, "${state.virtualizer / 10}%", state.enabled, onVirtualizerChange, onBandChangeFinished)
                    }
                    if (state.loudnessSupported) {
                        EffectSlider(stringResource(R.string.eq_loudness), state.loudnessMb, 0, ExtraEffectMax, stringResource(R.string.db_plus, String.format(Locale.US, "%.1f", state.loudnessMb / 100f)), state.enabled, onLoudnessChange, onBandChangeFinished)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            if (state.enabled) {
                HeaderPillButton(text = stringResource(R.string.reset), onClick = onReset)
            } else {
                Text(stringResource(R.string.eq_off), color = SecondaryText, fontSize = 13.sp)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

/** Горизонтальный ползунок дополнительного эффекта: название слева, значение справа. */
@Composable
private fun EffectSlider(
    title: String,
    value: Int,
    min: Int,
    max: Int,
    valueText: String,
    enabled: Boolean,
    onChange: (Int) -> Unit,
    onFinished: () -> Unit
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Text(valueText, color = SecondaryText, fontFamily = SecondaryFont, fontSize = 12.sp)
        }
        androidx.compose.material3.Slider(
            value = value.toFloat(),
            onValueChange = { if (enabled) onChange(it.roundToInt()) },
            onValueChangeFinished = onFinished,
            valueRange = min.toFloat()..max.toFloat(),
            enabled = enabled,
            colors = androidx.compose.material3.SliderDefaults.colors(
                thumbColor = Accent,
                activeTrackColor = Accent,
                inactiveTrackColor = Color.White.copy(alpha = 0.12f)
            ),
            modifier = Modifier.height(28.dp)
        )
    }
}

/** Пилюля пресета; выбранная подсвечена акцентным цветом. */
@Composable
private fun PresetChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(BlockShape)
            .background(if (selected) Accent.copy(alpha = 0.24f) else CardColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) Accent else Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * Вертикальный ползунок полосы: перетаскивание и нажатие. Посередине риска нуля,
 * цветная часть тянется от нуля до бегунка.
 */
@Composable
private fun BandSlider(
    levelMb: Int,
    minMb: Int,
    maxMb: Int,
    enabled: Boolean,
    onChange: (Int) -> Unit,
    onChangeFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnChange by rememberUpdatedState(onChange)
    val currentOnFinished by rememberUpdatedState(onChangeFinished)

    Canvas(
        modifier = modifier
            .pointerInput(enabled, minMb, maxMb) {
                if (!enabled) return@pointerInput
                val pad = ThumbRadius.toPx()
                fun valueAt(y: Float): Int {
                    val h = (size.height - 2 * pad).coerceAtLeast(1f)
                    val fraction = 1f - ((y - pad) / h).coerceIn(0f, 1f)
                    val raw = minMb + fraction * (maxMb - minMb)
                    return ((raw / StepMb).roundToInt() * StepMb).coerceIn(minMb, maxMb)
                }
                detectVerticalDragGestures(
                    onDragStart = { currentOnChange(valueAt(it.y)) },
                    onDragEnd = { currentOnFinished() },
                    onDragCancel = { currentOnFinished() },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        currentOnChange(valueAt(change.position.y))
                    }
                )
            }
            .pointerInput(enabled, minMb, maxMb) {
                if (!enabled) return@pointerInput
                val pad = ThumbRadius.toPx()
                detectTapGestures(
                    onTap = { offset ->
                        val h = (size.height - 2 * pad).coerceAtLeast(1f)
                        val fraction = 1f - ((offset.y - pad) / h).coerceIn(0f, 1f)
                        val raw = minMb + fraction * (maxMb - minMb)
                        currentOnChange(((raw / StepMb).roundToInt() * StepMb).coerceIn(minMb, maxMb))
                        currentOnFinished()
                    }
                )
            }
    ) {
        val pad = ThumbRadius.toPx()
        val x = size.width / 2f
        val top = pad
        val bottom = size.height - pad
        val span = (maxMb - minMb).coerceAtLeast(1)

        fun yFor(levelMb: Int): Float =
            top + (1f - (levelMb - minMb).toFloat() / span) * (bottom - top)

        val trackWidth = 4.dp.toPx()
        val thumbY = yFor(levelMb.coerceIn(minMb, maxMb))
        val zeroY = yFor(0.coerceIn(minMb, maxMb))

        // Основа дорожки
        drawLine(
            color = Color.White.copy(alpha = 0.12f),
            start = Offset(x, top),
            end = Offset(x, bottom),
            strokeWidth = trackWidth,
            cap = StrokeCap.Round
        )
        // Риска нуля
        drawLine(
            color = Color.White.copy(alpha = 0.3f),
            start = Offset(x - 10.dp.toPx(), zeroY),
            end = Offset(x + 10.dp.toPx(), zeroY),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )
        // Цветная часть от нуля до бегунка
        drawLine(
            color = Accent,
            start = Offset(x, zeroY),
            end = Offset(x, thumbY),
            strokeWidth = trackWidth,
            cap = StrokeCap.Round
        )
        // Бегунок
        drawCircle(color = Accent, radius = ThumbRadius.toPx(), center = Offset(x, thumbY))
    }
}

private val ThumbRadius = 10.dp

/** 600 мДБ -> "+6", -250 -> "-2.5" (без лишнего ".0"), 0 -> "0". */
private fun formatGain(levelMb: Int): String {
    val db = levelMb / 100f
    if (levelMb == 0) return "0"
    return if (levelMb % 100 == 0) {
        String.format(Locale.US, "%+d", db.roundToInt())
    } else {
        String.format(Locale.US, "%+.1f", db)
    }
}

/** 60 -> "60", 3600 -> "3.6k", 14000 -> "14k". */
private fun formatFrequency(hz: Int): String =
    if (hz < 1000) {
        hz.toString()
    } else if (hz % 1000 == 0) {
        "${hz / 1000}k"
    } else {
        String.format(Locale.US, "%.1fk", hz / 1000f)
    }
