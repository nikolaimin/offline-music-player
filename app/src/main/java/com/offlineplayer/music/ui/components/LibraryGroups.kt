package com.offlineplayer.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.offlineplayer.music.data.Track
import com.offlineplayer.music.ui.theme.Accent
import com.offlineplayer.music.ui.theme.BlockShape
import com.offlineplayer.music.ui.theme.CardColor
import com.offlineplayer.music.ui.theme.SecondaryFont
import com.offlineplayer.music.ui.theme.SecondaryText
import com.offlineplayer.music.ui.theme.TrackTitleFont
import android.content.res.Resources
import androidx.annotation.StringRes
import com.offlineplayer.music.R
import androidx.compose.ui.res.stringResource

/** Разделы вкладки «Музыка». */
enum class MusicSection(@StringRes val title: Int) {
    Tracks(R.string.section_tracks),
    Albums(R.string.section_albums),
    Artists(R.string.section_artists)
}

/** Альбом или исполнитель: название, треки и трек, чья обложка показывается. */
data class TrackGroup(
    val key: String,
    val title: String,
    val subtitle: String,
    val tracks: List<Track>
)

/** Подписи для групп на языке интерфейса (из ресурсов экрана). */
class GroupLabels(private val res: Resources) {
    val unknownAlbum: String = res.getString(R.string.unknown_album)
    val unknownArtist: String = res.getString(R.string.unknown_artist)
    val variousArtists: String = res.getString(R.string.various_artists)
    fun tracks(n: Int): String = res.getQuantityString(R.plurals.tracks_count, n, n)
    fun albums(n: Int): String = res.getQuantityString(R.plurals.albums_count, n, n)
}

private fun cleanName(raw: String, fallback: String): String {
    val v = raw.trim()
    return if (v.isEmpty() || v.equals("<unknown>", true) || v.equals("unknown", true)) fallback else v
}

/** Альбомы, отсортированные по названию. Внутри альбома — как в исходном списке. */
fun groupByAlbum(tracks: List<Track>, labels: GroupLabels): List<TrackGroup> =
    tracks.groupBy { cleanName(it.album, "").lowercase() + "|" + it.albumId }
        .map { (key, list) ->
            val artists = list.map { cleanName(it.artist, labels.unknownArtist) }.distinct()
            val artist = if (artists.size == 1) artists[0] else labels.variousArtists
            TrackGroup(
                key = key,
                title = cleanName(list.first().album, labels.unknownAlbum),
                subtitle = "$artist • ${labels.tracks(list.size)}",
                tracks = list
            )
        }
        .sortedBy { it.title.lowercase() }

/** Исполнители, отсортированные по имени. */
fun groupByArtist(tracks: List<Track>, labels: GroupLabels): List<TrackGroup> =
    tracks.groupBy { cleanName(it.artist, "").lowercase() }
        .map { (key, list) ->
            val albums = list.map { it.albumId to it.album.lowercase() }.distinct().size
            TrackGroup(
                key = key,
                title = cleanName(list.first().artist, labels.unknownArtist),
                subtitle = "${labels.tracks(list.size)} • ${labels.albums(albums)}",
                tracks = list
            )
        }
        .sortedBy { it.title.lowercase() }

/** Переключатель «Треки / Альбомы / Исполнители». */
@Composable
fun MusicSectionChips(
    selected: MusicSection,
    onSelect: (MusicSection) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MusicSection.entries.forEach { section ->
            val active = section == selected
            Text(
                text = stringResource(section.title),
                color = if (active) Color.White else SecondaryText,
                fontFamily = SecondaryFont,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier
                    .weight(1f)
                    .clip(BlockShape)
                    .background(if (active) Accent.copy(alpha = 0.28f) else CardColor)
                    .clickable { onSelect(section) }
                    .padding(horizontal = 4.dp, vertical = 8.dp)
            )
        }
    }
}

/** Карточка альбома или исполнителя: обложка, название, подпись. */
@Composable
fun GroupCard(group: TrackGroup, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(BlockShape)
            .background(CardColor)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Artwork(
            trackId = group.tracks.firstOrNull()?.id,
            modifier = Modifier.size(64.dp),
            placeholderSize = 26.sp
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = group.title,
                color = Color.White,
                fontFamily = TrackTitleFont,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = group.subtitle,
                color = SecondaryText,
                fontFamily = SecondaryFont,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
