package com.offlineplayer.music.ui.components

import com.offlineplayer.music.ui.theme.BlockShape
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.offlineplayer.music.R
import com.offlineplayer.music.data.ArtworkLoader
import com.offlineplayer.music.playback.PlayerState
import com.offlineplayer.music.ui.theme.Accent
import com.offlineplayer.music.ui.theme.CardColor
import com.offlineplayer.music.ui.theme.SecondaryText
import com.offlineplayer.music.ui.theme.TrackTitleFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.height
import kotlinx.coroutines.delay
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect

/** Маска фона: слева изображение видно, к середине блока плавно исчезает, правая часть чистая. */
private val BackgroundFadeMask = Brush.horizontalGradient(
    colorStops = arrayOf(
        0.00f to Color.Black,
        0.12f to Color.Black.copy(alpha = 0.92f),
        0.30f to Color.Black.copy(alpha = 0.50f),
        0.42f to Color.Black.copy(alpha = 0.15f),
        0.52f to Color.Transparent,
        1.00f to Color.Transparent
    )
)

/** Лёгкая тень под текстом, чтобы он читался и поверх светлой обложки. */
private val TextOverImageShadow = Shadow(
    color = Color.Black.copy(alpha = 0.7f),
    offset = Offset(0f, 1f),
    blurRadius = 6f
)

@Composable
fun MiniPlayer(
    state: PlayerState,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    getPositionMs: () -> Long = { 0L }
) {
    // Прогресс трека: опрос раз в полсекунды, пока мини-плеер на экране.
    var progress by remember { mutableStateOf(0f) }
    LaunchedEffect(state.mediaId, state.durationMs) {
        while (true) {
            progress = if (state.durationMs > 0) (getPositionMs().toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f
            delay(500)
        }
    }
    val shape = BlockShape

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clip(shape)
            .background(CardColor)
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    listOf(Accent.copy(alpha = 0.55f), Accent.copy(alpha = 0.15f))
                ),
                shape = shape
            )
            .clickable(onClick = onOpen)
    ) {
        // Фон лежит под содержимым и занимает весь блок.
        MiniPlayerBackground(
            trackId = state.mediaId?.toLongOrNull(),
            modifier = Modifier.matchParentSize()
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            state.mediaId?.toLongOrNull()?.let { TrackCover(trackId = it, size = 42.dp, corner = 7.dp) }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    state.title,
                    color = Color.White,
                    fontFamily = TrackTitleFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    style = TextStyle(shadow = TextOverImageShadow),
                    maxLines = 1,
                    modifier = Modifier.scrollingText()
                )
                Text(
                    state.artist,
                    color = SecondaryText,
                    fontSize = 12.sp,
                    style = TextStyle(shadow = TextOverImageShadow),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Accent)
                    .clickable(onClick = onTogglePlay),
                contentAlignment = Alignment.Center
            ) {
                PlayPauseIcon(isPlaying = state.isPlaying, color = Color.Black, size = 20.dp)
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(BlockShape)
                    .clickable(onClick = onNext),
                contentAlignment = Alignment.Center
            ) {
                FastForwardIcon(size = 24.dp)
            }
        }
        // Тонкая полоска прогресса по нижнему краю.
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .height(2.dp)
                .background(Color.White.copy(alpha = 0.12f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(2.dp)
                    .background(Accent)
            )
        }
    }
}

/**
 * Фон мини-плеера: обложка текущего трека или, если обложки нет, фирменная картинка
 * (res/drawable-nodpi/mini_player_fallback.webp). При смене трека плавно перекрашивается,
 * пока грузится новая обложка, остаётся предыдущая.
 */
@Composable
private fun MiniPlayerBackground(trackId: Long?, modifier: Modifier = Modifier) {
    val context = LocalContext.current

    val cover by produceState<ImageBitmap?>(initialValue = null, trackId) {
        value = if (trackId == null) {
            null
        } else {
            withContext(Dispatchers.IO) {
                ArtworkLoader.loadCached(context, trackId)?.asImageBitmap()
            }
        }
    }

    Crossfade(
        targetState = cover,
        modifier = modifier
            // Offscreen нужен, чтобы маска (DstIn) действовала только на этот слой.
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(brush = BackgroundFadeMask, blendMode = BlendMode.DstIn)
            },
        animationSpec = tween(durationMillis = 400),
        label = "miniPlayerBackground"
    ) { bitmap ->
        Box(modifier = Modifier.fillMaxSize()) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.Center
                )
                // Небольшое затемнение: текст остаётся читаемым даже на светлой обложке.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.3f))
                )
            } else {
                Image(
                    painter = painterResource(R.drawable.mini_player_fallback),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.Center
                )
            }
        }
    }
}
