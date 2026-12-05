package com.offlineplayer.music.ui.components

import com.offlineplayer.music.ui.theme.BlockCorner
import com.offlineplayer.music.ui.theme.BlockShape
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import com.offlineplayer.music.ui.util.shareTrack
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.offlineplayer.music.ui.theme.Accent
import com.offlineplayer.music.ui.theme.SecondaryFont
import com.offlineplayer.music.ui.theme.SecondaryText
import com.offlineplayer.music.ui.theme.TrackTitleFont
import com.offlineplayer.music.R
import androidx.compose.ui.res.stringResource

// Палитра «Premium Neon Glass»: тёмно-фиолетовое стекло и сиреневые акценты.
private val CardCorner = BlockCorner
private val GlassTop = Color(0xFF241638).copy(alpha = 0.78f)
private val GlassBottom = Color(0xFF140C24).copy(alpha = 0.72f)
private val ActiveTop = Color(0xFF3A2266).copy(alpha = 0.86f)
private val ActiveBottom = Color(0xFF1D1136).copy(alpha = 0.80f)
private val GlowColor = Color(0xFF8B5CF6)
private val MenuColor = Color(0xFF1B1230)
private val DangerColor = Color(0xFFFF8A80)
private val GlassBorder = Brush.linearGradient(
    listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.04f))
)
private val ActiveBorder = Brush.linearGradient(
    listOf(Color(0xFFD2C2FF), Color(0xFF8B5CF6))
)

/**
 * Карточка трека: обложка слева, название и исполнитель по центру,
 * длительность и меню «⋮» справа. Играющий трек выделяется свечением и эквалайзером.
 * Все анимации (нажатие, подсветка) рисуются без перекомпоновки списка.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackCard(
    trackId: Long,
    title: String,
    subtitle: String,
    duration: String,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onPlayNext: (() -> Unit)? = null,
    onAddToQueue: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
    onRemoveFromPlaylist: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "cardScale"
    )
    val active by animateFloatAsState(
        targetValue = if (isCurrent) 1f else 0f,
        animationSpec = tween(durationMillis = 350),
        label = "cardActive"
    )
    var menuOpen by remember { mutableStateOf(false) }
    val shareContext = androidx.compose.ui.platform.LocalContext.current
    val selecting = TrackSelection.active
    val selected = trackId in TrackSelection.ids

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(if (selected) Modifier.background(Accent.copy(alpha = 0.16f), BlockShape) else Modifier)
            // Обычный трек — без плашки, играющий — мягкая лиловая подложка.
            .drawBehind { drawLightRowBackground(active) }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { if (selecting) TrackSelection.toggle(trackId) else onClick() },
                onLongClick = { if (!selecting) TrackSelection.start(trackId) }
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(contentAlignment = Alignment.Center) {
            TrackCover(trackId = trackId, size = 50.dp, corner = 7.dp)
            // У играющего трека поверх обложки — затемнение и прыгающие полоски.
            androidx.compose.animation.AnimatedVisibility(
                visible = isCurrent,
                enter = fadeIn(tween(250)),
                exit = fadeOut(tween(200))
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    EqualizerBars(isPlaying = isPlaying, color = Accent)
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    color = lerp(Color.White, Accent, active),
                    fontFamily = TrackTitleFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.sp,
                    maxLines = 1,
                    // Бежит только название играющего трека: десятки бегущих строк в списке утомляют.
                    overflow = if (isCurrent) TextOverflow.Clip else TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .scrollingText(enabled = isCurrent)
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                color = SecondaryText,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(10.dp))
        Text(text = duration, color = SecondaryText, fontFamily = SecondaryFont, fontSize = 12.sp)
        Spacer(modifier = Modifier.width(2.dp))

        Box {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(BlockShape)
                    .clickable { if (selecting) TrackSelection.toggle(trackId) else menuOpen = true },
                contentAlignment = Alignment.Center
            ) {
                if (selecting) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(if (selected) Accent else Color.Transparent)
                            .border(1.5.dp, if (selected) Accent else SecondaryText, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) Text("✓", color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    MoreDots(color = SecondaryText)
                }
            }

            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                shape = RoundedCornerShape(12.dp),
                containerColor = MenuColor
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = if (isFavorite) stringResource(R.string.remove_favorite) else stringResource(R.string.add_favorite),
                            color = Color.White
                        )
                    },
                    leadingIcon = {
                        // Свой значок вместо символа «♥»: на части телефонов он рисуется красным эмодзи.
                        LineCirclePlusIcon(
                            color = if (isFavorite) Accent else SecondaryText,
                            size = 20.dp,
                            minus = isFavorite
                        )
                    },
                    onClick = {
                        menuOpen = false
                        onToggleFavorite()
                    }
                )

                if (onPlayNext != null) {
                    TrackMenuItem(text = stringResource(R.string.play_next), drawIcon = { LinePlayNextIcon(color = it, size = 20.dp) }) {
                        menuOpen = false
                        onPlayNext()
                    }
                }
                if (onAddToQueue != null) {
                    TrackMenuItem(text = stringResource(R.string.add_to_queue), drawIcon = { LineQueueAddIcon(color = it, size = 20.dp) }) {
                        menuOpen = false
                        onAddToQueue()
                    }
                }
                if (onAddToPlaylist != null) {
                    TrackMenuItem(text = stringResource(R.string.add_to_playlist), drawIcon = { LinePlaylistIcon(color = it, size = 20.dp) }) {
                        menuOpen = false
                        onAddToPlaylist()
                    }
                }
                if (onRemoveFromPlaylist != null) {
                    TrackMenuItem(text = stringResource(R.string.remove_from_playlist), drawIcon = { LinePlaylistIcon(color = it, size = 20.dp, remove = true) }) {
                        menuOpen = false
                        onRemoveFromPlaylist()
                    }
                }
                if (onEdit != null) {
                    TrackMenuItem(text = stringResource(R.string.edit), drawIcon = { LineEditIcon(color = it, size = 20.dp) }) {
                        menuOpen = false
                        onEdit()
                    }
                }
                TrackMenuItem(text = stringResource(R.string.share), drawIcon = { LineShareIcon(color = it, size = 20.dp) }) {
                    menuOpen = false
                    shareTrack(shareContext, trackId, title)
                }
                TrackMenuItem(text = stringResource(R.string.select_multiple), drawIcon = { LineSelectIcon(color = it, size = 20.dp) }) {
                    menuOpen = false
                    TrackSelection.start(trackId)
                }
                if (onDelete != null) {
                    TrackMenuItem(text = stringResource(R.string.delete_from_phone), color = DangerColor, drawIcon = { LineTrashIcon(color = it, size = 20.dp) }) {
                        menuOpen = false
                        onDelete()
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackMenuItem(
    text: String,
    icon: String = "",
    color: Color = Color.White,
    drawIcon: (@Composable (Color) -> Unit)? = null,
    onClick: () -> Unit
) {
    val iconColor = if (color == Color.White) SecondaryText else color
    DropdownMenuItem(
        text = { Text(text = text, color = color) },
        leadingIcon = {
            if (drawIcon != null) drawIcon(iconColor)
            else Text(text = icon, color = iconColor, fontSize = 18.sp)
        },
        onClick = onClick
    )
}

/** Три вертикальные точки (значок меню). Рисуются сами, без набора иконок. */
@Composable
internal fun MoreDots(color: Color) {
    Canvas(modifier = Modifier.size(width = 4.dp, height = 18.dp)) {
        val radius = size.width / 2f
        listOf(radius, size.height / 2f, size.height - radius).forEach { centerY ->
            drawCircle(color = color, radius = radius, center = Offset(size.width / 2f, centerY))
        }
    }
}

// Плоские карточки списков треков: однотонный фон без стекла, градиента и свечения.
private val FlatCorner = BlockCorner
private val FlatColor = Color(0xFF1D1D25)
private val FlatActiveColor = Color(0xFF2E2350)
private val FlatActiveBorder = Color(0xFFB69CFF)

/** Плоский фон карточки трека. [active] от 0 до 1 плавно выделяет играющий трек. */
/** Фон строки трека: прозрачный, у играющего — лёгкая лиловая подложка. */
internal fun DrawScope.drawLightRowBackground(active: Float) {
    if (active <= 0f) return
    drawRoundRect(color = Accent.copy(alpha = 0.12f * active), cornerRadius = CornerRadius(FlatCorner.toPx()))
}

internal fun DrawScope.drawFlatCardBackground(active: Float) {
    val radius = CornerRadius(FlatCorner.toPx())
    drawRoundRect(color = lerp(FlatColor, FlatActiveColor, active), cornerRadius = radius)
    if (active > 0f) {
        drawRoundRect(
            color = FlatActiveBorder,
            cornerRadius = radius,
            style = Stroke(width = 1.dp.toPx()),
            alpha = 0.7f * active
        )
    }
}

/** Фон карточки. [active] от 0 до 1 плавно переводит обычное стекло в подсвеченное. */
internal fun DrawScope.drawCardBackground(active: Float) {
    val radius = CornerRadius(CardCorner.toPx())

    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(lerp(GlassTop, ActiveTop, active), lerp(GlassBottom, ActiveBottom, active))
        ),
        cornerRadius = radius
    )
    drawRoundRect(
        brush = GlassBorder,
        cornerRadius = radius,
        style = Stroke(width = 1.dp.toPx()),
        alpha = 1f - active
    )

    if (active > 0f) {
        // Мягкое свечение вокруг рамки, затем тонкая светящаяся рамка.
        drawRoundRect(
            color = GlowColor.copy(alpha = 0.10f * active),
            cornerRadius = radius,
            style = Stroke(width = 11.dp.toPx())
        )
        drawRoundRect(
            color = GlowColor.copy(alpha = 0.20f * active),
            cornerRadius = radius,
            style = Stroke(width = 6.dp.toPx())
        )
        drawRoundRect(
            brush = ActiveBorder,
            cornerRadius = radius,
            style = Stroke(width = 1.4.dp.toPx()),
            alpha = active
        )
    }
}
