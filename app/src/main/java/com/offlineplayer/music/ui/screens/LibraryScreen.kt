package com.offlineplayer.music.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.offlineplayer.music.data.Track
import com.offlineplayer.music.data.TrackSort
import com.offlineplayer.music.ui.components.SortMenuButton
import com.offlineplayer.music.ui.components.EmptyState
import com.offlineplayer.music.ui.components.FolderTiles
import com.offlineplayer.music.ui.components.LibraryFolder
import com.offlineplayer.music.ui.components.ListScrollbar
import com.offlineplayer.music.ui.components.SectionTitle
import com.offlineplayer.music.ui.components.TrackCard
import com.offlineplayer.music.ui.util.formatDuration
import com.offlineplayer.music.R
import androidx.compose.ui.res.stringResource
import com.offlineplayer.music.ui.util.trackSubtitle
import com.offlineplayer.music.ui.theme.SecondaryText
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.width

@Composable
fun LibraryScreen(
    title: String,
    tracks: List<Track>,
    isLoading: Boolean,
    hasQuery: Boolean,
    currentTrackId: Long?,
    onTrackClick: (Track) -> Unit,
    favoriteIds: Set<Long> = emptySet(),
    onToggleFavorite: (Long) -> Unit = {},
    isPlaying: Boolean = false,
    onPlayNext: ((Track) -> Unit)? = null,
    onAddToQueue: ((Track) -> Unit)? = null,
    onAddToPlaylist: ((Long) -> Unit)? = null,
    onEditTrack: ((Track) -> Unit)? = null,
    onDeleteTrack: ((Track) -> Unit)? = null,
    recentCover: Track? = null,
    frequentCover: Track? = null,
    onOpenFolder: (LibraryFolder) -> Unit = {},
    sort: TrackSort = TrackSort.Alphabet,
    onSortChange: ((TrackSort) -> Unit)? = null,
    count: Int? = null
) {
    if (tracks.isNotEmpty()) {
        val listState = rememberLazyListState()

        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                // Правое поле экрана, как слева; ползунок стоит в нём у самого края.
                contentPadding = PaddingValues(top = 10.dp, end = 20.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // Две папки рядом; при поиске скрыты.
                if (!hasQuery) {
                    item(key = "folders") {
                        FolderTiles(
                            recentCover = recentCover,
                            frequentCover = frequentCover,
                            onOpen = onOpenFolder,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                }

                // Заголовок — часть списка: прокручивается вместе с музыкой.
                item(key = "header") {
                    Row(
                        modifier = Modifier.padding(top = 4.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionTitle(title)
                        if (count != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("$count", color = SecondaryText, fontSize = 15.sp)
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        if (onSortChange != null) {
                            SortMenuButton(
                                options = TrackSort.entries.map { stringResource(it.title) },
                                selected = sort.ordinal,
                                onSelect = { onSortChange(TrackSort.entries[it]) }
                            )
                        }
                    }
                }

                items(tracks, key = { it.id }) { track ->
                    TrackCard(
                        trackId = track.id,
                        title = track.title,
                        subtitle = trackSubtitle(track.artist, track.album),
                        duration = formatDuration(track.durationMs),
                        isCurrent = track.id == currentTrackId,
                        isPlaying = isPlaying,
                        isFavorite = track.id in favoriteIds,
                        onToggleFavorite = { onToggleFavorite(track.id) },
                        onPlayNext = onPlayNext?.let { next -> { next(track) } },
                        onAddToQueue = onAddToQueue?.let { queue -> { queue(track) } },
                        onAddToPlaylist = onAddToPlaylist?.let { add -> { add(track.id) } },
                        onEdit = onEditTrack?.let { edit -> { edit(track) } },
                        onDelete = onDeleteTrack?.let { delete -> { delete(track) } },
                        onClick = { onTrackClick(track) }
                    )
                }
            }

            ListScrollbar(
                state = listState,
                modifier = Modifier.align(Alignment.CenterEnd)
            )
        }
    } else {
        Column(modifier = Modifier.padding(end = 20.dp)) {
            Spacer(modifier = Modifier.height(10.dp))
            SectionTitle(title)
            Spacer(modifier = Modifier.height(14.dp))

            when {
                isLoading -> EmptyState(stringResource(R.string.loading_library))
                hasQuery -> EmptyState(stringResource(R.string.empty_nothing_found))
                else -> EmptyState(stringResource(R.string.empty_no_music))
            }
        }
    }
}
