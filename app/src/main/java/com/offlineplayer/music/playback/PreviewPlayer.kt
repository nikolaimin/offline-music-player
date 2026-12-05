package com.offlineplayer.music.playback

import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Проигрывание 30-секундных превью рекомендаций. Отдельно от основного плеера:
 * превью не попадает в очередь, статистику и уведомление.
 */
object PreviewPlayer {
    private var player: MediaPlayer? = null

    /** Адрес превью, которое сейчас играет или загружается (null — ничего). */
    var current by mutableStateOf<String?>(null)
        private set
    var loading by mutableStateOf(false)
        private set

    fun toggle(url: String) {
        if (current == url) stop() else play(url)
    }

    private fun play(url: String) {
        stop()
        current = url
        loading = true
        val mp = MediaPlayer()
        player = mp
        try {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            mp.setDataSource(url)
            mp.setOnPreparedListener { if (player === it) { loading = false; it.start() } }
            mp.setOnCompletionListener { if (player === it) stop() }
            mp.setOnErrorListener { p, _, _ -> if (player === p) stop(); true }
            mp.prepareAsync()
        } catch (e: Exception) {
            stop()
        }
    }

    fun stop() {
        player?.let { runCatching { it.reset(); it.release() } }
        player = null
        current = null
        loading = false
    }
}
