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
