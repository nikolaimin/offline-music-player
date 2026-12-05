package com.offlineplayer.music.ui.util

import java.util.Locale

/** 215000 мс -> "3:35" */
fun formatDuration(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}

/** «1 трек», «5 треков» / «1 track», «5 tracks». */
@androidx.compose.runtime.Composable
fun tracksCountText(count: Int): String =
    androidx.compose.ui.res.pluralStringResource(com.offlineplayer.music.R.plurals.tracks_count, count, count)

/** «Исполнитель • Альбом»; если исполнитель неизвестен — только альбом (часто это папка, например WhatsApp Audio). */
fun trackSubtitle(artist: String, album: String): String = when {
    com.offlineplayer.music.data.UnknownTags.isArtist(artist) ->
        album.takeUnless { com.offlineplayer.music.data.UnknownTags.isAlbum(it) }.orEmpty()
    com.offlineplayer.music.data.UnknownTags.isAlbum(album) || album.isBlank() -> artist
    else -> "$artist • $album"
}
