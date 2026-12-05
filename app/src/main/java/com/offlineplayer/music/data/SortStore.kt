package com.offlineplayer.music.data

import android.content.Context
import androidx.annotation.StringRes
import com.offlineplayer.music.R

/** Порядок треков в библиотеке. */
enum class TrackSort(val id: String, @StringRes val title: Int) {
    Alphabet("alphabet", R.string.sort_alpha),
    Size("size", R.string.sort_size),
    DateAdded("date", R.string.sort_date);

    companion object {
        fun fromId(id: String?): TrackSort = entries.firstOrNull { it.id == id } ?: Alphabet
    }
}

/** Порядок плейлистов. */
enum class PlaylistSort(val id: String, @StringRes val title: Int) {
    Created("created", R.string.sort_created),
    Name("name", R.string.sort_name);

    companion object {
        fun fromId(id: String?): PlaylistSort = entries.firstOrNull { it.id == id } ?: Created
    }
}

/** Запоминает выбранную сортировку между запусками приложения. */
class SortStore(context: Context) {
    private val prefs = context.getSharedPreferences("sort_settings", Context.MODE_PRIVATE)

    fun loadTrackSort(): TrackSort = TrackSort.fromId(prefs.getString("track_sort", null))
    fun saveTrackSort(sort: TrackSort) = prefs.edit().putString("track_sort", sort.id).apply()

    fun loadPlaylistSort(): PlaylistSort = PlaylistSort.fromId(prefs.getString("playlist_sort", null))
    fun savePlaylistSort(sort: PlaylistSort) = prefs.edit().putString("playlist_sort", sort.id).apply()
}
