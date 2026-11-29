package com.offlineplayer.music.data

import android.content.Context

/** Порядок треков в библиотеке. */
enum class TrackSort(val id: String, val title: String) {
    Alphabet("alphabet", "По алфавиту"),
    Size("size", "По размеру"),
    DateAdded("date", "По дате добавления");

    companion object {
        fun fromId(id: String?): TrackSort = entries.firstOrNull { it.id == id } ?: Alphabet
    }
}

/** Порядок плейлистов. */
enum class PlaylistSort(val id: String, val title: String) {
    Created("created", "По порядку создания"),
    Name("name", "По названию");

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
