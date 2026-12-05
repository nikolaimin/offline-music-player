package com.offlineplayer.music.ui.profile

import com.offlineplayer.music.ui.theme.BlockShape
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.offlineplayer.music.data.Track
import com.offlineplayer.music.ui.components.TrackCover
import com.offlineplayer.music.ui.theme.Accent
import com.offlineplayer.music.ui.theme.IconTile
import com.offlineplayer.music.ui.theme.SecondaryText
import com.offlineplayer.music.ui.theme.SecondaryFont
import com.offlineplayer.music.ui.theme.TrackTitleFont
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.offlineplayer.music.R
import androidx.compose.ui.res.stringResource

private val AchievementGradient = Brush.linearGradient(listOf(Color(0xFFD2C2FF), Color(0xFF8B5CF6)))

/**
 * Блоки профиля под шапкой: статистика, топ-5, любимые исполнитель и альбом, история, достижения.
 * Каждый блок отдельный элемент списка, поэтому экран листается и работает с ползунком прокрутки.
 * Топ-5, любимое, история и достижения раскрываются по нажатию на заголовок.
 */
fun LazyListScope.profileSections(
    details: ProfileDetails,
    onPlay: (List<Track>, Track) -> Unit
) {
    item(key = "stats") { StatsSection(details.stats) }
    item(key = "top") { TopTracksSection(details.topTracks, onPlay) }
    item(key = "favorites") { FavoritesSection(details.favoriteArtist, details.favoriteAlbum) }
    item(key = "recent") { RecentSection(details.recent, onPlay) }
    item(key = "achievements") { AchievementsSection(details.achievements) }
}

@Composable
private fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        color = Accent,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 2.sp
    )
}

/**
 * Раскрывающийся блок: заголовок со стрелкой, по нажатию содержимое плавно появляется и скрывается.
 * По умолчанию свёрнут; состояние переживает поворот экрана.
 */
@Composable
private fun CollapsibleBlock(
    label: String,
    trailing: String? = null,
    content: @Composable () -> Unit
) {
    var expanded by rememberSaveable(label) { mutableStateOf(false) }
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(250),
        label = "blockArrow"
    )

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(BlockShape)
                .clickable { expanded = !expanded }
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionLabel(label, Modifier.weight(1f))
            if (trailing != null) {
                Text(
                    text = trailing,
                    color = SecondaryText,
                    fontFamily = SecondaryFont,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.width(10.dp))
            }
            Canvas(
                modifier = Modifier
                    .size(14.dp)
                    .graphicsLayer { rotationZ = arrowRotation }
            ) {
                val w = size.width
                val stroke = w * 0.16f
                drawLine(SecondaryText, Offset(w * 0.1f, w * 0.32f), Offset(w * 0.5f, w * 0.72f), stroke, StrokeCap.Round)
                drawLine(SecondaryText, Offset(w * 0.9f, w * 0.32f), Offset(w * 0.5f, w * 0.72f), stroke, StrokeCap.Round)
            }
        }
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(250)) + expandVertically(tween(300)),
            exit = fadeOut(tween(150)) + shrinkVertically(tween(250))
        ) {
            Column {
                Spacer(modifier = Modifier.height(8.dp))
                content()
            }
        }
    }
}

@Composable
private fun EmptyBlock(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .glassSurface()
            .padding(horizontal = 16.dp, vertical = 18.dp)
    ) {
        Text(text = text, color = SecondaryText, fontSize = 13.sp)
    }
}

// ---------- Моя статистика ----------

@Composable
private fun StatsSection(stats: ProfileStats) {
    Column {
        SectionLabel(stringResource(R.string.my_stats))
        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("▶", stats.totalPlays, stringResource(R.string.stat_plays), Modifier.weight(1f))
            StatCard("♫", stats.trackCount, stringResource(R.string.stat_tracks), Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("\u2665\uFE0E", stats.favoriteCount, stringResource(R.string.stat_favorites), Modifier.weight(1f))
            StatCard("☷", stats.playlistCount, stringResource(R.string.stat_playlists), Modifier.weight(1f))
        }
    }
}

@Composable
private fun StatCard(icon: String, value: Int, label: String, modifier: Modifier = Modifier) {
    // Число «досчитывается» от нуля до значения.
    var shown by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(value) { shown = true }
    val shownValue by animateIntAsState(
        targetValue = if (shown) value else 0,
        animationSpec = tween(800),
        label = "statCount"
    )

    Row(
        modifier = modifier
            .glassSurface()
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(BlockShape)
                .background(IconTile),
            contentAlignment = Alignment.Center
        ) {
            Text(icon, color = Accent, fontSize = 18.sp)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = shownValue.toString(),
                color = Color.White,
                fontFamily = TrackTitleFont,
                fontWeight = FontWeight.Medium,
                fontSize = 24.sp,
                maxLines = 1
            )
            Text(
                text = label,
                color = SecondaryText,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
                maxLines = 1
            )
        }
    }
}

// ---------- Топ-5 треков и недавно прослушанные ----------

@Composable
private fun TopTracksSection(top: List<TopTrack>, onPlay: (List<Track>, Track) -> Unit) {
    CollapsibleBlock(stringResource(R.string.top5_tracks)) {
        if (top.isEmpty()) {
            EmptyBlock(stringResource(R.string.top5_empty))
        } else {
            val tracks = top.map { it.track }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                top.forEachIndexed { index, item ->
                    ProfileTrackRow(
                        lead = (index + 1).toString(),
                        track = item.track,
                        trailing = timesText(item.plays),
                        trailingColor = Accent,
                        onClick = { onPlay(tracks, item.track) }
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentSection(recent: List<RecentPlay>, onPlay: (List<Track>, Track) -> Unit) {
    CollapsibleBlock(stringResource(R.string.recently_played)) {
        if (recent.isEmpty()) {
            EmptyBlock(stringResource(R.string.history_empty))
        } else {
            val tracks = recent.map { it.track }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                recent.forEach { item ->
                    ProfileTrackRow(
                        lead = null,
                        track = item.track,
                        trailing = formatPlayedAt(item.playedAtMs),
                        trailingColor = SecondaryText,
                        onClick = { onPlay(tracks, item.track) }
                    )
                }
            }
        }
    }
}

/** Строка трека для профиля: номер (если есть), обложка, название, исполнитель и подпись справа. */
@Composable
private fun ProfileTrackRow(
    lead: String?,
    track: Track,
    trailing: String,
    trailingColor: Color,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = tween(120),
        label = "profileRowScale"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .glassSurface()
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (lead != null) {
            Text(
                text = lead,
                color = Accent,
                fontFamily = TrackTitleFont,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(22.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        TrackCover(trackId = track.id, size = 48.dp, corner = 10.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = Color.White,
                fontFamily = TrackTitleFont,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = track.artist,
                color = SecondaryText,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = trailing,
            color = trailingColor,
            fontFamily = SecondaryFont,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

// ---------- Любимые исполнитель и альбом ----------

@Composable
private fun FavoritesSection(artist: FavoriteArtist?, album: FavoriteAlbum?) {
    CollapsibleBlock(stringResource(R.string.favorite_block)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FavoriteCard(
                caption = stringResource(R.string.caption_artist),
                name = artist?.name,
                subtitle = null,
                plays = artist?.plays ?: 0,
                coverTrackId = artist?.coverTrackId,
                circle = true,
                modifier = Modifier.weight(1f)
            )
            FavoriteCard(
                caption = stringResource(R.string.caption_album),
                name = album?.name,
                subtitle = album?.artist,
                plays = album?.plays ?: 0,
                coverTrackId = album?.coverTrackId,
                circle = false,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun FavoriteCard(
    caption: String,
    name: String?,
    subtitle: String?,
    plays: Int,
    coverTrackId: Long?,
    circle: Boolean,
    modifier: Modifier = Modifier
) {
    val coverSize = 84.dp
    Column(
        modifier = modifier
            .glassSurface()
            .padding(horizontal = 12.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (coverTrackId != null) {
            TrackCover(
                trackId = coverTrackId,
                size = coverSize,
                corner = if (circle) coverSize / 2 else 16.dp
            )
        } else {
            Box(
                modifier = Modifier
                    .size(coverSize)
                    .clip(if (circle) CircleShape else BlockShape)
                    .background(IconTile),
                contentAlignment = Alignment.Center
            ) {
                Text("♫", color = Accent, fontSize = 30.sp)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = caption,
            color = SecondaryText,
            fontSize = 10.sp,
            letterSpacing = 1.sp
        )

        Spacer(modifier = Modifier.height(4.dp))

        if (name == null) {
            Text(
                text = stringResource(R.string.not_enough_data),
                color = SecondaryText,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        } else {
            Text(
                text = name,
                color = Color.White,
                fontFamily = TrackTitleFont,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = SecondaryText,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = timesText(plays),
                color = Accent,
                fontFamily = SecondaryFont,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

// ---------- Достижения ----------

@Composable
private fun AchievementsSection(items: List<AchievementUi>) {
    CollapsibleBlock(
        label = stringResource(R.string.achievements),
        trailing = stringResource(R.string.n_of_m, items.count { it.unlockedAtMs != null }, items.size)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items.forEach { AchievementCard(it) }
        }
    }
}

@Composable
private fun AchievementCard(item: AchievementUi) {
    val unlocked = item.unlockedAtMs != null
    val achievement = item.achievement
    val shape = BlockShape

    Row(
        modifier = Modifier
            .fillMaxWidth()
            // Недоступное достижение приглушено целиком.
            .graphicsLayer { alpha = if (unlocked) 1f else 0.62f }
            .glassSurface()
            .then(if (unlocked) Modifier.border(1.dp, Accent.copy(alpha = 0.55f), shape) else Modifier)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .then(
                    if (unlocked) Modifier.background(AchievementGradient)
                    else Modifier.background(IconTile)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = achievement.icon,
                color = if (unlocked) Color(0xFF1A1030) else SecondaryText,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(achievement.title),
                color = Color.White,
                fontFamily = TrackTitleFont,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = stringResource(achievement.description),
                color = SecondaryText,
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (unlocked) {
                Text(
                    text = stringResource(R.string.unlocked_on, formatDate(item.unlockedAtMs ?: 0L)),
                    color = Accent,
                    fontFamily = SecondaryFont,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            } else {
                ProgressBar(progress = item.progress, target = achievement.target)
            }
        }
    }
}

/** Полоса прогресса к достижению с подписью «37 / 100». */
@Composable
private fun ProgressBar(progress: Int, target: Int) {
    val fraction by animateFloatAsState(
        targetValue = if (target > 0) progress.toFloat() / target else 0f,
        animationSpec = tween(600),
        label = "achievementProgress"
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(5.dp)
                .clip(CircleShape)
                .background(IconTile)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(Accent)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "$progress / $target",
            color = SecondaryText,
            fontFamily = SecondaryFont,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun formatDate(timeMs: Long): String =
    SimpleDateFormat("d MMM yyyy", androidx.compose.ui.platform.LocalConfiguration.current.locales[0]).format(Date(timeMs))
