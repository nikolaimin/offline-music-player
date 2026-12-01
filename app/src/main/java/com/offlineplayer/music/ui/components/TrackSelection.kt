package com.offlineplayer.music.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Выбор нескольких треков (для отправки). Один общий набор на всё приложение:
 * карточки треков читают его напрямую, поэтому через экраны ничего передавать не нужно.
 * Выбор активен, пока в наборе есть хотя бы один трек.
 */
object TrackSelection {
    var ids by mutableStateOf<Set<Long>>(emptySet())
        private set

    val active: Boolean get() = ids.isNotEmpty()

    fun toggle(id: Long) {
        ids = if (id in ids) ids - id else ids + id
    }

    fun start(id: Long) {
        ids = ids + id
    }

    fun clear() {
        ids = emptySet()
    }
}
