package com.offlineplayer.music.ui.screens

import com.offlineplayer.music.ui.theme.BlockShape
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.heightIn
import com.offlineplayer.music.ui.components.QueueItemHeight
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.media3.common.Player
import com.offlineplayer.music.playback.SleepTimer
import com.offlineplayer.music.playback.PlayerState
import com.offlineplayer.music.playback.QueueState
import com.offlineplayer.music.ui.components.Artwork
import com.offlineplayer.music.ui.components.EqualizerIcon
import com.offlineplayer.music.ui.components.FastForwardIcon
import com.offlineplayer.music.ui.components.PlayPauseIcon
import com.offlineplayer.music.ui.components.QueueItemCard
import com.offlineplayer.music.ui.components.RewindIcon
import com.offlineplayer.music.ui.components.SleepIcon
import com.offlineplayer.music.ui.components.appBackground
import com.offlineplayer.music.ui.components.LyricsIcon
import com.offlineplayer.music.ui.components.LyricsPanel
import com.offlineplayer.music.ui.components.WaveformSeekBar
import com.offlineplayer.music.ui.components.LineRepeatIcon
import com.offlineplayer.music.ui.components.LineHeartIcon
import com.offlineplayer.music.ui.components.LineQueueIcon
import com.offlineplayer.music.ui.components.LineChevronDownIcon
import com.offlineplayer.music.ui.components.LineShuffleIcon
import com.offlineplayer.music.ui.components.scrollingText
import com.offlineplayer.music.data.EmbeddedLyrics
import com.offlineplayer.music.data.LyricsData
import com.offlineplayer.music.data.LyricsFetcher
import com.offlineplayer.music.data.LyricsResult
import com.offlineplayer.music.data.LyricsStore
import com.offlineplayer.music.data.parseLrc
import com.offlineplayer.music.ui.components.LyricsStatus
import com.offlineplayer.music.ui.theme.Accent
import com.offlineplayer.music.ui.theme.Accent as ThemeAccent
import com.offlineplayer.music.ui.util.CoverPalette
import com.offlineplayer.music.ui.util.coverPalette
import com.offlineplayer.music.data.ArtworkLoader
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.produceState
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.offlineplayer.music.ui.theme.Background
import com.offlineplayer.music.ui.theme.CardColor
import com.offlineplayer.music.ui.theme.SecondaryFont
import com.offlineplayer.music.ui.theme.SecondaryText
import com.offlineplayer.music.ui.theme.TrackTitleFont
import com.offlineplayer.music.ui.util.formatDuration
import kotlinx.coroutines.delay
import com.offlineplayer.music.R
import androidx.compose.ui.res.stringResource
import com.offlineplayer.music.ui.util.blurredCover
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap

// Высота пяти строк очереди (строка 74 dp) и промежутки между ними.
private val QueueSpacing = 10.dp
private val VisibleQueueHeight = QueueItemHeight * 5 + QueueSpacing * 4

@Composable
fun NowPlayingScreen(
    state: PlayerState,
    queue: QueueState,
    getPositionMs: () -> Long,
    onClose: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onQueueItemClick: (Int) -> Unit,
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    equalizerEnabled: Boolean = false,
    onOpenEqualizer: () -> Unit = {},
    skipSilence: Boolean = false,
    onSpeedChange: (Float) -> Unit = {},
    onSkipSilenceChange: (Boolean) -> Unit = {},
    coverColors: Boolean = true,
    blurCover: Boolean = true
) {
    var showQueue by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }
    val appContext = androidx.compose.ui.platform.LocalContext.current.applicationContext

    // Цвет под обложку: считается в фоне при смене трека и плавно перетекает.
    val coverTrackId = state.mediaId?.toLongOrNull()
    val palette by produceState<CoverPalette?>(initialValue = null, coverTrackId, coverColors) {
        value = if (!coverColors || coverTrackId == null) null else withContext(Dispatchers.Default) {
            ArtworkLoader.loadThumbCached(appContext, coverTrackId)?.let { runCatching { coverPalette(it) }.getOrNull() }
        }
    }
    val Accent by animateColorAsState(palette?.accent ?: ThemeAccent, tween(700), label = "coverAccent")
    val glow by animateColorAsState(palette?.glow ?: Color.Transparent, tween(700), label = "coverGlow")

    // Размытая обложка на фоне: при смене трека старая плавно растворяется в новой.
    var blurNow by remember { mutableStateOf<ImageBitmap?>(null) }
    var blurBefore by remember { mutableStateOf<ImageBitmap?>(null) }
    val blurMix = remember { Animatable(1f) }
    LaunchedEffect(coverTrackId, blurCover) {
        val next = if (!blurCover || coverTrackId == null) null else withContext(Dispatchers.Default) {
            ArtworkLoader.loadThumbCached(appContext, coverTrackId)
                ?.let { runCatching { blurredCover(it).asImageBitmap() }.getOrNull() }
        }
        if (next === blurNow) return@LaunchedEffect
        blurBefore = blurNow
        blurNow = next
        blurMix.snapTo(0f)
        blurMix.animateTo(1f, tween(900))
        blurBefore = null
    }
    // Медленное «дыхание» фона: лёгкое приближение и смещение, цикл ~20 секунд.
    val drift = rememberInfiniteTransition(label = "coverDrift")
    val driftScale by drift.animateFloat(1.15f, 1.35f, infiniteRepeatable(tween(20_000), RepeatMode.Reverse), label = "driftScale")
    val driftShift by drift.animateFloat(-1f, 1f, infiniteRepeatable(tween(14_000), RepeatMode.Reverse), label = "driftShift")
    val lyricsStore = remember { LyricsStore(appContext) }
    var showSleepMenu by remember { mutableStateOf(false) }
    var showSpeedMenu by remember { mutableStateOf(false) }
    val sleep by SleepTimer.state.collectAsState()
    var position by remember { mutableLongStateOf(0L) }
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }

    // Позиция обновляется несколько раз в секунду, пока открыт экран.
    LaunchedEffect(Unit) {
        while (true) {
            if (!dragging) position = getPositionMs()
            delay(250)
        }
    }

    val duration = state.durationMs
    val maxValue = if (duration > 0) duration.toFloat() else 1f
    val shownValue = (if (dragging) dragValue else position.toFloat()).coerceIn(0f, maxValue)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .appBackground()
            .drawBehind {
                fun DrawScope.cover(image: ImageBitmap, alpha: Float) {
                    val side = maxOf(size.width, size.height) * driftScale
                    val dx = (size.width - side) / 2f + driftShift * size.width * 0.04f
                    val dy = (size.height - side) / 2f - driftShift * size.height * 0.03f
                    drawImage(
                        image = image,
                        dstOffset = IntOffset(dx.toInt(), dy.toInt()),
                        dstSize = IntSize(side.toInt(), side.toInt()),
                        alpha = alpha,
                        filterQuality = FilterQuality.Medium
                    )
                }
                val base = 0.55f
                blurBefore?.let { cover(it, base * (1f - blurMix.value)) }
                blurNow?.let { cover(it, base * if (blurBefore != null) blurMix.value else 1f) }
                if (blurNow != null || blurBefore != null) {
                    // Затемнение, чтобы текст и кнопки читались на любой обложке.
                    drawRect(Brush.verticalGradient(listOf(Background.copy(alpha = 0.35f), Background.copy(alpha = 0.85f))))
                }
            }
            .drawBehind {
                // Мягкое свечение цвета обложки сверху, растворяющееся к кнопкам.
                drawRect(Brush.verticalGradient(listOf(glow.copy(alpha = glow.alpha * 0.75f), Color.Transparent), endY = size.height * 0.75f))
            }
            .systemBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp)
    ) {
        // Верхняя строка: закрыть, заголовок, очередь
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconRoundButton(size = 44.dp, onClick = onClose) { LineChevronDownIcon(color = Color.White, size = 26.dp) }
            Text(
                text = stringResource(R.string.now_playing),
                color = Accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 2.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            // Текст песни: показывается вместо обложки.
            IconRoundButton(
                size = 44.dp,
                onClick = {
                    showLyrics = !showLyrics
                    if (showLyrics) showQueue = false
                }
            ) {
                LyricsIcon(color = if (showLyrics) Accent else Color.White)
            }
            IconRoundButton(
                size = 44.dp,
                onClick = {
                    showQueue = !showQueue
                    if (showQueue) showLyrics = false
                }
            ) {
                LineQueueIcon(color = if (showQueue) Accent else Color.White, size = 24.dp)
            }
        }

        // Центр: обложка или очередь; смена плавная (появление с лёгким подъёмом).
        AnimatedContent(
            targetState = if (showQueue) 1 else if (showLyrics) 2 else 0,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            transitionSpec = {
                (fadeIn(tween(350, delayMillis = 100)) +
                    slideInVertically(tween(450, easing = FastOutSlowInEasing)) { it / 8 } +
                    scaleIn(tween(450), initialScale = 0.96f))
                    .togetherWith(fadeOut(tween(200)))
            },
            label = "playerCenter"
        ) { mode ->
            if (mode == 2) {
                val lyricsTrackId = state.mediaId?.toLongOrNull()
                var lyrics by remember(lyricsTrackId) {
                    mutableStateOf(lyricsTrackId?.let { lyricsStore.get(it) } ?: LyricsData())
                }
                var lyricsStatus by remember(lyricsTrackId) { mutableStateOf(LyricsStatus.Idle) }
                var retryTick by remember(lyricsTrackId) { mutableStateOf(0) }
                val syncedLines = remember(lyrics.synced) { parseLrc(lyrics.synced) }

                // Автопоиск: при открытии текста у трека, где его ещё нет.
                LaunchedEffect(lyricsTrackId, retryTick, state.durationMs) {
                    val id = lyricsTrackId ?: return@LaunchedEffect
                    if (!lyrics.isEmpty || lyrics.userMade) return@LaunchedEffect
                    if (state.durationMs <= 0L) return@LaunchedEffect
                    // Сначала текст, встроенный в сам файл: без интернета и всегда точный.
                    lyricsStatus = LyricsStatus.Searching
                    EmbeddedLyrics.read(appContext, id)?.let { found ->
                        lyricsStore.saveFound(id, found.plain, found.synced)
                        lyrics = lyricsStore.get(id)
                        lyricsStatus = LyricsStatus.Idle
                        return@LaunchedEffect
                    }
                    if (retryTick == 0 && lyricsStore.recentlyNotFound(id)) {
                        lyricsStatus = LyricsStatus.NotFound
                        return@LaunchedEffect
                    }
                    lyricsStatus = LyricsStatus.Searching
                    when (val r = LyricsFetcher.find(state.title, state.artist, state.album, (state.durationMs / 1000).toInt())) {
                        is LyricsResult.Found -> {
                            lyricsStore.saveFound(id, r.plain, r.synced)
                            lyrics = lyricsStore.get(id)
                            lyricsStatus = LyricsStatus.Idle
                        }
                        LyricsResult.NotFound -> {
                            lyricsStore.markNotFound(id)
                            lyricsStatus = LyricsStatus.NotFound
                        }
                        LyricsResult.NetworkError -> lyricsStatus = LyricsStatus.NetworkError
                    }
                }

                LyricsPanel(
                    plain = lyrics.plain,
                    synced = syncedLines,
                    status = lyricsStatus,
                    positionMs = shownValue.toLong(),
                    onSave = {
                        if (lyricsTrackId != null) {
                            lyricsStore.saveUser(lyricsTrackId, it)
                            lyrics = lyricsStore.get(lyricsTrackId)
                            lyricsStatus = LyricsStatus.Idle
                        }
                    },
                    onSeekTo = { ms ->
                        onSeek(ms)
                        position = ms
                    },
                    onRetry = {
                        if (lyricsTrackId != null) lyricsStore.clearNotFound(lyricsTrackId)
                        retryTick++
                    },
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            } else if (mode == 1) {
                val listState = rememberLazyListState()

                LaunchedEffect(queue.currentIndex) {
                    if (queue.currentIndex >= 0) listState.scrollToItem(queue.currentIndex)
                }

                // Видно не больше пяти треков, остальные доступны прокруткой.
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.heightIn(max = VisibleQueueHeight),
                        verticalArrangement = Arrangement.spacedBy(QueueSpacing)
                    ) {
                        itemsIndexed(queue.items, key = { index, item -> "${index}_${item.mediaId}" }) { index, item ->
                            QueueItemCard(
                                trackId = item.mediaId.toLongOrNull() ?: -1L,
                                index = index,
                                title = item.title,
                                artist = item.artist,
                                isCurrent = index == queue.currentIndex,
                                isPlaying = state.isPlaying,
                                onClick = { onQueueItemClick(index) }
                            )
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Artwork(
                        trackId = state.mediaId?.toLongOrNull(),
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(BlockShape)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.title,
                    color = Color.White,
                    fontFamily = TrackTitleFont,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    modifier = Modifier.scrollingText()
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = listOf(state.artist, state.album).filter { it.isNotBlank() }.joinToString(" • "),
                    color = SecondaryText,
                    fontSize = 13.sp,
                    maxLines = 1,
                    modifier = Modifier.scrollingText()
                )
            }

            // Открыть эквалайзер; подсвечен, пока эквалайзер включён.
            IconRoundButton(size = 48.dp, onClick = onOpenEqualizer) {
                EqualizerIcon(
                    color = if (equalizerEnabled) Accent else SecondaryText,
                    size = 26.dp
                )
            }

            // Режим сна; подсвечен, пока таймер запущен.
            IconRoundButton(size = 48.dp, onClick = { showSleepMenu = true }) {
                SleepIcon(color = if (sleep.active) Accent else SecondaryText, size = 26.dp)
            }

            // Добавить текущий трек в избранное или убрать из него.
            IconRoundButton(size = 48.dp, onClick = onToggleFavorite) {
                LineHeartIcon(color = if (isFavorite) Accent else SecondaryText, size = 26.dp, filled = isFavorite)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Полоса перемотки (waveform) между отметками времени
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(formatDuration(shownValue.toLong()), color = SecondaryText, fontFamily = SecondaryFont, fontSize = 12.sp)
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f)) {
                WaveformSeekBar(
                    progress = if (duration > 0) shownValue / maxValue else 0f,
                    seed = state.mediaId ?: state.title,
                    enabled = duration > 0,
                    playedColor = if (palette != null) Accent else null,
                    onScrub = {
                        dragging = true
                        dragValue = it * maxValue
                    },
                    onScrubEnd = {
                        val target = (it * maxValue).toLong()
                        onSeek(target)
                        position = target
                        dragging = false
                    }
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(formatDuration(duration), color = SecondaryText, fontFamily = SecondaryFont, fontSize = 12.sp)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (sleep.active) {
                Text(
                    text = if (sleep.untilTrackEnd) stringResource(R.string.sleep_chip_end)
                    else stringResource(R.string.sleep_chip, formatDuration(sleep.remainingMs)),
                    color = Accent,
                    fontFamily = SecondaryFont,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.width(12.dp))
            }
            // Скорость воспроизведения: подсвечена, если отличается от обычной.
            Text(
                text = "${formatSpeed(state.speed)}×",
                color = if (state.speed != 1f || skipSilence) Accent else SecondaryText,
                fontFamily = SecondaryFont,
                fontSize = 12.sp,
                modifier = Modifier
                    .clip(BlockShape)
                    .background(Accent.copy(alpha = 0.14f))
                    .clickable { showSpeedMenu = true }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Основные кнопки
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconRoundButton(size = 48.dp, onClick = onToggleShuffle) {
                LineShuffleIcon(color = if (state.shuffle) Accent else SecondaryText, size = 26.dp)
            }
            IconRoundButton(size = 52.dp, onClick = onPrevious) { RewindIcon(size = 28.dp) }

            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Accent)
                    .clickable(onClick = onTogglePlay),
                contentAlignment = Alignment.Center
            ) {
                PlayPauseIcon(isPlaying = state.isPlaying, color = Color.Black, size = 30.dp)
            }

            IconRoundButton(size = 52.dp, onClick = onNext) { FastForwardIcon(size = 28.dp) }
            IconRoundButton(size = 48.dp, onClick = onCycleRepeat) {
                LineRepeatIcon(
                    color = if (state.repeatMode == Player.REPEAT_MODE_OFF) SecondaryText else Accent,
                    size = 26.dp,
                    one = state.repeatMode == Player.REPEAT_MODE_ONE
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    if (showSpeedMenu) {
        SpeedDialog(
            speed = state.speed,
            skipSilence = skipSilence,
            onSpeedChange = onSpeedChange,
            onSkipSilenceChange = onSkipSilenceChange,
            onDismiss = { showSpeedMenu = false }
        )
    }

    if (showSleepMenu) {
        SleepDialog(
            active = sleep.active,
            onDismiss = { showSleepMenu = false }
        )
    }
}

private val SpeedOptions = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)

/** 1.0 -> «1», 1.25 -> «1.25», 0.5 -> «0.5»: без лишних нулей. */
private fun formatSpeed(speed: Float): String =
    if (speed % 1f == 0f) speed.toInt().toString() else speed.toString().trimEnd('0')

/** Скорость воспроизведения и пропуск тишины. */
@Composable
private fun SpeedDialog(
    speed: Float,
    skipSilence: Boolean,
    onSpeedChange: (Float) -> Unit,
    onSkipSilenceChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(BlockShape)
                .background(Color(0xFF1D1D25))
                .padding(vertical = 12.dp)
        ) {
            Text(
                text = stringResource(R.string.playback),
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
            )
            SpeedOptions.forEach { option ->
                val selected = option == speed
                SleepOption(
                    text = if (option == 1f) stringResource(R.string.speed_normal) else "${formatSpeed(option)}×",
                    color = if (selected) Accent else Color.White
                ) {
                    onSpeedChange(option)
                    onDismiss()
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSkipSilenceChange(!skipSilence) }
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.skip_silence),
                    color = Color.White,
                    fontSize = 16.sp,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = skipSilence,
                    onCheckedChange = onSkipSilenceChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Accent,
                        uncheckedThumbColor = SecondaryText,
                        uncheckedTrackColor = CardColor,
                        uncheckedBorderColor = SecondaryText
                    )
                )
            }
        }
    }
}

private val SleepMinutes = listOf(15, 30, 45, 60, 90)

/** Выбор времени для режима сна. */
@Composable
internal fun SleepDialog(active: Boolean, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(BlockShape)
                .background(Color(0xFF1D1D25))
                .padding(vertical = 12.dp)
        ) {
            Text(
                text = stringResource(R.string.drawer_sleep),
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
            )
            SleepMinutes.forEach { minutes ->
                SleepOption(stringResource(R.string.minutes_short, minutes)) {
                    SleepTimer.startMinutes(minutes)
                    onDismiss()
                }
            }
            SleepOption(stringResource(R.string.sleep_end_of_track)) {
                SleepTimer.startEndOfTrack()
                onDismiss()
            }
            if (active) {
                SleepOption(stringResource(R.string.sleep_off), color = Accent) {
                    SleepTimer.cancel()
                    onDismiss()
                }
            }
        }
    }
}

@Composable
private fun SleepOption(text: String, color: Color = Color.White, onClick: () -> Unit) {
    Text(
        text = text,
        color = color,
        fontSize = 16.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp)
    )
}

/** Круглая кнопка с нарисованной иконкой внутри. */
@Composable
private fun IconRoundButton(
    size: Dp,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(BlockShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
internal fun RoundButton(
    text: String,
    size: Dp,
    textSize: Int,
    onClick: () -> Unit,
    tint: Color = Color.White
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(BlockShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = tint, fontSize = textSize.sp)
    }
}
