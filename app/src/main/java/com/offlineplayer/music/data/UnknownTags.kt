package com.offlineplayer.music.data

import android.content.Context
import com.offlineplayer.music.R

/**
 * Подписи для файлов без тегов. В треке хранится подпись на языке интерфейса; чтобы
 * «неизвестные» узнавались и после смены языка, проверяются подписи всех языков.
 */
object UnknownTags {
    private val artists = setOf("Unknown artist", "Неизвестный исполнитель")
    private val albums = setOf("Unknown album", "Неизвестный альбом")

    fun isArtist(value: String): Boolean = value in artists
    fun isAlbum(value: String): Boolean = value in albums

    fun artist(context: Context): String = AppLanguage.wrap(context).getString(R.string.unknown_artist)
    fun album(context: Context): String = AppLanguage.wrap(context).getString(R.string.unknown_album)
    fun title(context: Context): String = AppLanguage.wrap(context).getString(R.string.untitled)
}
