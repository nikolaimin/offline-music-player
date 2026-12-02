package com.offlineplayer.music.playback

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Состояние таймера сна для интерфейса. */
data class SleepTimerState(
    val active: Boolean = false,
    /** Таймер стоит «до конца трека», а не на время. */
    val untilTrackEnd: Boolean = false,
    /** Сколько осталось до остановки; для режима «до конца трека» не используется. */
    val remainingMs: Long = 0L
)

/**
 * Режим сна: через заданное время музыка плавно затихает и ставится на паузу. Работает в
 * сервисе воспроизведения, поэтому продолжает отсчёт, когда приложение свёрнуто или экран
 * выключен. Все вызовы идут из главного потока.
 */
object SleepTimer {

    /** За сколько до конца громкость начинает плавно снижаться. */
    private const val FadeMs = 10_000L
    private const val TickMs = 250L

    private val handler = Handler(Looper.getMainLooper())
    private var player: ExoPlayer? = null
    private var endAt = 0L

    private val _state = MutableStateFlow(SleepTimerState())
    val state: StateFlow<SleepTimerState> = _state.asStateFlow()

    private val tick = object : Runnable {
        override fun run() {
            val exo = player ?: return
            val left = endAt - SystemClock.elapsedRealtime()
            if (left <= 0L) {
                exo.pause()
                finish()
                return
            }
            if (left < FadeMs) PlayerVolume.setSleep(left.toFloat() / FadeMs)
            // Секунды в состоянии публикуются только при смене, чтобы не будить интерфейс зря.
            _state.value = SleepTimerState(active = true, remainingMs = (left + 999) / 1000 * 1000)
            handler.postDelayed(this, TickMs)
        }
    }

    /** Пауза в конце трека: срабатывает сам плеер, мы лишь ловим момент и сбрасываем таймер. */
    private val listener = object : Player.Listener {
        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            if (!playWhenReady && reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) {
                finish()
            }
        }
    }

    fun attach(exo: ExoPlayer) {
        player = exo
        exo.addListener(listener)
    }

    fun release() {
        cancel()
        player?.removeListener(listener)
        player = null
    }

    /** Остановить музыку через [minutes] минут. Повторный вызов заменяет прежний таймер. */
    fun startMinutes(minutes: Int) {
        val exo = player ?: return
        cancel()
        endAt = SystemClock.elapsedRealtime() + minutes * 60_000L
        _state.value = SleepTimerState(active = true, remainingMs = minutes * 60_000L)
        handler.post(tick)
        // Если плеер сейчас не играет, отсчёт всё равно идёт; пауза в конце безвредна.
        PlayerVolume.setSleep(1f)
    }

    /** Остановить музыку, когда закончится текущий трек. */
    fun startEndOfTrack() {
        val exo = player ?: return
        cancel()
        exo.pauseAtEndOfMediaItems = true
        _state.value = SleepTimerState(active = true, untilTrackEnd = true)
    }

    /** Выключить таймер, не трогая воспроизведение. */
    fun cancel() {
        handler.removeCallbacks(tick)
        player?.let {
            it.pauseAtEndOfMediaItems = false
        }
        PlayerVolume.setSleep(1f)
        player?.let {
        }
        _state.value = SleepTimerState()
    }

    private fun finish() = cancel()
}
