package com.offlineplayer.music.data

import android.content.Context
import android.content.SharedPreferences

private const val KeyFavorites = "favorite_ids"

/** Хранит на телефоне, какие треки добавлены в избранное (набор id треков). */
class FavoritesStore(context: Context) {

    private val prefs = context.getSharedPreferences("favorites", Context.MODE_PRIVATE)

    fun loadAll(): Set<Long> =
        prefs.getStringSet(KeyFavorites, emptySet())
            .orEmpty()
            .mapNotNull { it.toLongOrNull() }
            .toSet()

    /**
     * Сообщает [onChange], когда избранное поменялось (в том числе из уведомления плеера).
     * Возвращает функцию отписки; держите её, пока слушатель нужен.
     */
    fun observe(onChange: () -> Unit): () -> Unit {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == KeyFavorites) onChange()
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        return { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    /** Добавляет трек в избранное или убирает его и возвращает новый набор. */
    fun setFavorite(trackId: Long, favorite: Boolean): Set<Long> {
        val updated = loadAll().toMutableSet()
        if (favorite) updated.add(trackId) else updated.remove(trackId)
        // В SharedPreferences нужно сохранять новый набор, а не менять прочитанный.
        prefs.edit().putStringSet(KeyFavorites, updated.map { it.toString() }.toSet()).apply()
        return updated
    }
}
