package com.offlineplayer.music.ui.screens

import com.offlineplayer.music.ui.theme.BlockShape
import com.offlineplayer.music.ui.SmartList
import com.offlineplayer.music.ui.theme.CardColor
import com.offlineplayer.music.ui.components.Artwork
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.offlineplayer.music.ui.PlaylistUi
import com.offlineplayer.music.ui.components.EmptyState
import com.offlineplayer.music.ui.components.ListScrollbar
import com.offlineplayer.music.ui.components.MoreDots
import com.offlineplayer.music.data.PlaylistSort
import com.offlineplayer.music.ui.components.SectionTitle
import com.offlineplayer.music.ui.components.SortMenuButton
import com.offlineplayer.music.ui.components.TrackCover
import com.offlineplayer.music.ui.components.drawCardBackground
import com.offlineplayer.music.ui.theme.Accent
import com.offlineplayer.music.ui.theme.SecondaryText
import com.offlineplayer.music.ui.theme.SecondaryFont
import com.offlineplayer.music.ui.theme.TrackTitleFont
import com.offlineplayer.music.ui.util.tracksCountText
import com.offlineplayer.music.R
import androidx.compose.ui.res.stringResource

private val MenuColor = Color(0xFF1B1230)

/** Вкладка «Плейлисты»: список плейлистов с кнопкой создания. */
@Composable
fun PlaylistsScreen(
    playlists: List<PlaylistUi>,
    onCreate: () -> Unit,
    onOpen: (Long) -> Unit,
    onRename: (PlaylistUi) -> Unit,
    onDelete: (PlaylistUi) -> Unit,
    sort: PlaylistSort = PlaylistSort.Created,
    onSortChange: ((PlaylistSort) -> Unit)? = null,
    smartLists: List<SmartList> = emptyList(),
    onOpenSmart: (Long) -> Unit = {}
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth().padding(end = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionTitle(stringResource(R.string.your_collections, playlists.size))
            Spacer(modifier = Modifier.weight(1f))
            if (onSortChange != null && playlists.size > 1) {
                SortMenuButton(
                    options = PlaylistSort.entries.map { stringResource(it.title) },
                    selected = sort.ordinal,
                    onSelect = { onSortChange(PlaylistSort.entries[it]) }
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            HeaderPillButton(text = stringResource(R.string.create_button), onClick = onCreate)
        }

        Spacer(modifier = Modifier.height(14.dp))

        run {
            val listState = rememberLazyListState()

            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    // Правое поле экрана, как слева; ползунок стоит в нём у самого края.
                    contentPadding = PaddingValues(end = 20.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (smartLists.isNotEmpty()) {
                        item(key = "smart_title") {
                            Text(stringResource(R.string.smart_lists), color = SecondaryText, fontFamily = SecondaryFont, fontSize = 13.sp)
                        }
                        items(smartLists.chunked(2), key = { row -> "smart_${row.first().id}" }) { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                row.forEach { smart ->
                                    SmartTile(
                                        smart = smart,
                                        onClick = { onOpenSmart(smart.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                        item(key = "mine_title") {
                            Text(stringResource(R.string.my_playlists), color = SecondaryText, fontFamily = SecondaryFont, fontSize = 13.sp)
                        }
                    }
                    if (playlists.isEmpty()) {
                        item(key = "empty") { EmptyState(stringResource(R.string.no_playlists)) }
                    }
                    items(playlists, key = { it.id }) { playlist ->
                        PlaylistCard(
                            playlist = playlist,
                            onClick = { onOpen(playlist.id) },
                            onRename = { onRename(playlist) },
                            onDelete = { onDelete(playlist) }
                        )
                    }
                }

                ListScrollbar(
                    state = listState,
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }
        }
    }
}

/** Плитка умной подборки: обложка первого трека, название и число треков. */
@Composable
private fun SmartTile(smart: SmartList, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .height(60.dp)
            .clip(BlockShape)
            .background(CardColor)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Artwork(
            trackId = smart.tracks.firstOrNull()?.id,
            modifier = Modifier.size(60.dp),
            placeholderSize = 24.sp
        )
        Column(modifier = Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text(
                text = stringResource(smart.title),
                color = Color.White,
                fontFamily = TrackTitleFont,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${smart.tracks.size}",
                color = SecondaryText,
                fontFamily = SecondaryFont,
                fontSize = 11.sp
            )
        }
    }
}

/** Небольшая кнопка-«таблетка» в заголовке списка. */
@Composable
fun HeaderPillButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(BlockShape)
            .background(Accent.copy(alpha = 0.16f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, color = Accent, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

/** Карточка плейлиста в стиле карточек треков: обложка, название, число треков, меню. */
@Composable
private fun PlaylistCard(
    playlist: PlaylistUi,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "playlistScale"
    )
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .drawBehind { drawCardBackground(0f) }
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Обложка первого трека; у пустого плейлиста рисуется абстрактная фиолетовая.
        TrackCover(
            trackId = playlist.coverTrackId ?: playlist.id,
            size = 56.dp,
            showArtwork = playlist.coverTrackId != null
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = playlist.name,
                color = Color.White,
                fontFamily = TrackTitleFont,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = tracksCountText(playlist.trackCount),
                color = SecondaryText,
                fontFamily = SecondaryFont,
                fontSize = 12.sp
            )
        }

        Box {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(BlockShape)
                    .clickable { menuOpen = true },
                contentAlignment = Alignment.Center
            ) {
                MoreDots(color = SecondaryText)
            }

            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                shape = RoundedCornerShape(16.dp),
                containerColor = MenuColor
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.rename), color = Color.White) },
                    leadingIcon = { Text("✎", color = SecondaryText, fontSize = 18.sp) },
                    onClick = {
                        menuOpen = false
                        onRename()
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.delete), color = Color.White) },
                    leadingIcon = { Text("✕", color = SecondaryText, fontSize = 18.sp) },
                    onClick = {
                        menuOpen = false
                        onDelete()
                    }
                )
            }
        }
    }
}
