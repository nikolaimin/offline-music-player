package com.offlineplayer.music.playback

import androidx.media3.exoplayer.ExoPlayer

/**
 * Итоговая громкость плеера — произведение независимых множителей: таймер сна, плавные
 * переходы между треками и выравнивание громкости. Так они не перебивают друг друга.
 * Вызовы — из главного потока.
 */
object PlayerVolume {
    private var player: ExoPlayer? = null
    private var sleep = 1f
    private var fade = 1f
    private var gain = 1f

    fun attach(exo: ExoPlayer) {
        player = exo
        apply()
    }

    fun release() {
        player = null
        sleep = 1f; fade = 1f; gain = 1f
    }

    fun setSleep(value: Float) { if (sleep != value) { sleep = value; apply() } }
    fun setFade(value: Float) { if (fade != value) { fade = value; apply() } }
    fun setGain(value: Float) { if (gain != value) { gain = value; apply() } }

    private fun apply() {
        player?.volume = (sleep * fade * gain).coerceIn(0f, 1f)
    }
}
