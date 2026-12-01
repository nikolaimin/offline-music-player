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

/** Разделы вкладки «Музыка». */
enum class MusicSection(val title: String) {
    Tracks("Треки"),
    Albums("Альбомы"),
    Artists("Исполнители")
}

/** Альбом или исполнитель: название, треки и трек, чья обложка показывается. */
data class TrackGroup(
    val key: String,
    val title: String,
    val subtitle: String,
    val tracks: List<Track>
)

private fun cleanName(raw: String, fallback: String): String {
    val v = raw.trim()
    return if (v.isEmpty() || v.equals("<unknown>", true) || v.equals("unknown", true)) fallback else v
}

private fun tracksWord(n: Int): String {
    val m100 = n % 100
    val m10 = n % 10
    return when {
        m100 in 11..14 -> "треков"
        m10 == 1 -> "трек"
        m10 in 2..4 -> "трека"
        else -> "треков"
    }
}

/** Альбомы, отсортированные по названию. Внутри альбома — как в исходном списке. */
fun groupByAlbum(tracks: List<Track>): List<TrackGroup> =
    tracks.groupBy { cleanName(it.album, "Неизвестный альбом").lowercase() + "|" + it.albumId }
        .map { (key, list) ->
            val artists = list.map { cleanName(it.artist, "Неизвестный исполнитель") }.distinct()
            val artist = if (artists.size == 1) artists[0] else "Разные исполнители"
            TrackGroup(
                key = key,
                title = cleanName(list.first().album, "Неизвестный альбом"),
                subtitle = "$artist • ${list.size} ${tracksWord(list.size)}",
                tracks = list
            )
        }
        .sortedBy { it.title.lowercase() }

/** Исполнители, отсортированные по имени. */
fun groupByArtist(tracks: List<Track>): List<TrackGroup> =
    tracks.groupBy { cleanName(it.artist, "Неизвестный исполнитель").lowercase() }
        .map { (key, list) ->
            val albums = list.map { it.albumId to it.album.lowercase() }.distinct().size
            TrackGroup(
                key = key,
                title = cleanName(list.first().artist, "Неизвестный исполнитель"),
                subtitle = "${list.size} ${tracksWord(list.size)} • $albums ${if (albums % 10 == 1 && albums % 100 != 11) "альбом" else if (albums % 10 in 2..4 && albums % 100 !in 12..14) "альбома" else "альбомов"}",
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
                text = section.title,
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
