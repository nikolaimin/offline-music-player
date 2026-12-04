package com.offlineplayer.music.ui.components

import androidx.compose.foundation.background
import com.offlineplayer.music.data.currentLrcIndex
import com.offlineplayer.music.data.LrcLine
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Canvas
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.offlineplayer.music.ui.theme.Accent
import com.offlineplayer.music.ui.theme.BlockShape
import com.offlineplayer.music.ui.theme.CardColor
import com.offlineplayer.music.ui.theme.SecondaryFont
import com.offlineplayer.music.ui.theme.SecondaryText
import com.offlineplayer.music.R
import androidx.compose.ui.res.stringResource
import com.offlineplayer.music.data.InstrumentalMarker

/** Значок «текст»: строки разной длины. */
@Composable
fun LyricsIcon(color: Color, size: Dp = 22.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val h = this.size.height / 12f
        val rows = listOf(2.5f to 1f, 5.5f to 0.78f, 8.5f to 1f)
        val extra = 11f to 0.5f
        (rows + extra).forEach { (y, frac) ->
            drawRoundRect(
                color = color,
                topLeft = Offset(this.size.width * 0.1f, y * h - h / 2f),
                size = Size(this.size.width * 0.8f * frac, h * 1.1f),
                cornerRadius = CornerRadius(h, h)
            )
        }
    }
}

/** Что показывает панель, пока текста нет. */
enum class LyricsStatus { Idle, Searching, NotFound, NetworkError }

/**
 * Текст песни текущего трека. С отметками времени ([synced]) строки подсвечиваются в такт
 * музыке, прокручиваются сами, а нажатие на строку перематывает трек ([onSeekTo]).
 * Без отметок показывается обычный текст. «Изменить» открывает редактор своего текста.
 */
@Composable
fun LyricsPanel(
    plain: String,
    synced: List<LrcLine>,
    status: LyricsStatus,
    positionMs: Long,
    onSave: (String) -> Unit,
    onSeekTo: (Long) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    var editing by remember { mutableStateOf(false) }
    var draft by remember(editing) { mutableStateOf(plain) }
    val hasText = plain.isNotBlank() || synced.isNotEmpty()

    Column(
        modifier = modifier
            .fillMaxSize()
            .clip(BlockShape)
            .background(CardColor.copy(alpha = 0.72f))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.lyrics),
                color = Accent,
                fontFamily = SecondaryFont,
                fontSize = 13.sp,
                modifier = Modifier.weight(1f)
            )
            if (editing) {
                PanelAction(stringResource(R.string.cancel), SecondaryText) { editing = false }
                Spacer(modifier = Modifier.size(8.dp))
                PanelAction(stringResource(R.string.save), Accent) {
                    onSave(draft)
                    editing = false
                }
            } else {
                PanelAction(if (hasText) stringResource(R.string.edit) else stringResource(R.string.add), Accent) { editing = true }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        when {
            editing -> BasicTextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                textStyle = TextStyle(color = Color.White, fontSize = 16.sp, lineHeight = 26.sp),
                cursorBrush = SolidColor(Accent),
                decorationBox = { inner ->
                    Box {
                        if (draft.isEmpty()) {
                            Text(stringResource(R.string.lyrics_hint), color = SecondaryText, fontSize = 16.sp)
                        }
                        inner()
                    }
                }
            )
            synced.isNotEmpty() -> SyncedLyrics(synced, positionMs, onSeekTo)
            plain.isNotBlank() -> Text(
                text = if (plain == InstrumentalMarker) stringResource(R.string.instrumental) else plain,
                color = Color.White,
                fontSize = 17.sp,
                lineHeight = 28.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            )
            else -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val message = when (status) {
                        LyricsStatus.Searching -> stringResource(R.string.lyrics_searching)
                        LyricsStatus.NetworkError -> stringResource(R.string.lyrics_network)
                        LyricsStatus.NotFound -> stringResource(R.string.lyrics_not_found)
                        LyricsStatus.Idle -> stringResource(R.string.lyrics_none)
                    }
                    Text(
                        text = message,
                        color = SecondaryText,
                        fontFamily = SecondaryFont,
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                        textAlign = TextAlign.Center
                    )
                    if (status == LyricsStatus.NotFound || status == LyricsStatus.NetworkError || status == LyricsStatus.Idle) {
                        Spacer(modifier = Modifier.height(12.dp))
                        PanelAction(stringResource(R.string.search_again), Accent, onRetry)
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncedLyrics(lines: List<LrcLine>, positionMs: Long, onSeekTo: (Long) -> Unit) {
    val current = currentLrcIndex(lines, positionMs + 250)
    val listState = rememberLazyListState()

    // Текущая строка держится примерно в верхней трети панели.
    LaunchedEffect(current) {
        if (current >= 0) listState.animateScrollToItem((current - 2).coerceAtLeast(0))
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        itemsIndexed(lines) { index, line ->
            val active = index == current
            val color by animateColorAsState(
                targetValue = if (active) Color.White else SecondaryText.copy(alpha = 0.75f),
                animationSpec = tween(250),
                label = "lyricColor"
            )
            Text(
                text = line.text.ifBlank { "♪" },
                color = color,
                fontSize = if (active) 20.sp else 17.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                lineHeight = 28.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(BlockShape)
                    .clickable { onSeekTo(line.timeMs) }
            )
        }
    }
}

@Composable
private fun PanelAction(label: String, color: Color, onClick: () -> Unit) {
    Text(
        text = label,
        color = color,
        fontFamily = SecondaryFont,
        fontSize = 13.sp,
        modifier = Modifier
            .clip(BlockShape)
            .background(color.copy(alpha = 0.14f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    )
}
