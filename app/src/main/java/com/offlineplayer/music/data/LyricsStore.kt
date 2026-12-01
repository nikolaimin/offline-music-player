package com.offlineplayer.music.data

import android.content.Context

/** Тексты песен, которые пользователь добавил к трекам. Хранятся на телефоне: id трека -> текст. */
class LyricsStore(context: Context) {

    private val prefs = context.getSharedPreferences("lyrics", Context.MODE_PRIVATE)

    fun get(trackId: Long): String = prefs.getString(trackId.toString(), "") ?: ""

    /** Пустой текст удаляет запись. */
    fun set(trackId: Long, text: String) {
        val clean = text.trim()
        prefs.edit().apply {
            if (clean.isEmpty()) remove(trackId.toString()) else putString(trackId.toString(), clean)
        }.apply()
    }
}
