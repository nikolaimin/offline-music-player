package com.offlineplayer.music.data

import android.content.Context

/** Текст трека: обычный и, если есть, с отметками времени. */
data class LyricsData(
    val plain: String = "",
    val synced: String = "",
    /** Текст написан пользователем: автопоиск его не трогает. */
    val userMade: Boolean = false
) {
    val isEmpty: Boolean get() = plain.isBlank() && synced.isBlank()
}

/** Тексты песен на телефоне: найденные автоматически и написанные пользователем. */
class LyricsStore(context: Context) {

    private val prefs = context.getSharedPreferences("lyrics", Context.MODE_PRIVATE)

    fun get(trackId: Long): LyricsData = LyricsData(
        plain = prefs.getString("$trackId", "") ?: "",
        synced = prefs.getString("s$trackId", "") ?: "",
        userMade = prefs.getBoolean("u$trackId", false)
    )

    /** Текст, найденный в интернете. Пользовательский не перезаписывается. */
    fun saveFound(trackId: Long, plain: String, synced: String) {
        if (get(trackId).userMade) return
        prefs.edit()
            .putString("$trackId", plain)
            .putString("s$trackId", synced)
            .remove("nf$trackId")
            .apply()
    }

    /** Свой текст пользователя; пустой удаляет всё (и разрешает автопоиск снова). */
    fun saveUser(trackId: Long, text: String) {
        val clean = text.trim()
        prefs.edit().apply {
            if (clean.isEmpty()) {
                remove("$trackId"); remove("s$trackId"); remove("u$trackId")
            } else {
                putString("$trackId", clean); remove("s$trackId"); putBoolean("u$trackId", true)
            }
            remove("nf$trackId")
        }.apply()
    }

    fun markNotFound(trackId: Long) {
        prefs.edit().putLong("nf$trackId", System.currentTimeMillis()).apply()
    }

    /** Искали недавно и не нашли — повторять автоматически рано (неделя). */
    fun recentlyNotFound(trackId: Long): Boolean {
        val t = prefs.getLong("nf$trackId", 0L)
        return t > 0 && System.currentTimeMillis() - t < 7L * 24 * 3600 * 1000
    }

    fun clearNotFound(trackId: Long) {
        prefs.edit().remove("nf$trackId").apply()
    }
}
