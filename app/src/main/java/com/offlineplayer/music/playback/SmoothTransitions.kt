package com.offlineplayer.music.playback

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.extractor.metadata.flac.VorbisComment
import androidx.media3.extractor.metadata.id3.InternalFrame
import androidx.media3.extractor.metadata.id3.TextInformationFrame
import com.offlineplayer.music.data.SettingsStore
import kotlin.math.min
import kotlin.math.pow

/**
 * Плавные переходы (затухание в конце трека и нарастание в начале) и выравнивание громкости
 * по тегам ReplayGain. Настройки читаются из [SettingsStore] на лету.
 */
object SmoothTransitions {

    private const val TickMs = 50L
    private const val IdleTickMs = 500L

    /** Добавка к ReplayGain: громкие треки становятся тише, тихие не трогаются (усиления выше 100% нет). */
    private const val PreampDb = 6f

    private val handler = Handler(Looper.getMainLooper())
    private var player: ExoPlayer? = null
    private var settings: SettingsStore? = null
    /** ReplayGain текущего трека в дБ (null — тегов нет). */
    private var trackGainDb: Float? = null

    private val tick = object : Runnable {
        override fun run() {
            val exo = player ?: return
            update(exo)
            if (exo.isPlaying) {
                val fading = (settings?.crossfadeSec() ?: 0) > 0
                handler.postDelayed(this, if (fading) TickMs else IdleTickMs)
            }
        }
    }

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            handler.removeCallbacks(tick)
            if (isPlaying) handler.post(tick)
        }

        override fun onTracksChanged(tracks: Tracks) {
            trackGainDb = replayGainOf(tracks)
            player?.let { update(it) }
        }

        override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
            player?.let { update(it) }
        }
    }

    fun attach(exo: ExoPlayer, context: Context) {
        player = exo
        settings = SettingsStore(context.applicationContext)
        exo.addListener(listener)
        trackGainDb = replayGainOf(exo.currentTracks)
        update(exo)
        if (exo.isPlaying) handler.post(tick)
    }

    fun release() {
        handler.removeCallbacks(tick)
        player?.removeListener(listener)
        player = null
    }

    /** Настройку поменяли — применить сразу, даже на паузе. */
    fun refresh() {
        player?.let { update(it) }
    }

    private fun update(exo: ExoPlayer) {
        val store = settings ?: return
        PlayerVolume.setFade(fadeFactor(exo.currentPosition, exo.duration, store.crossfadeSec() * 1000L))
        val g = trackGainDb
        PlayerVolume.setGain(if (store.normalizeVolume() && g != null) gainToVolume(g + PreampDb) else 1f)
    }

    /** Множитель громкости 0..1 по положению в треке. */
    internal fun fadeFactor(positionMs: Long, durationMs: Long, fadeMs: Long): Float {
        if (fadeMs <= 0 || durationMs == C.TIME_UNSET || durationMs <= 0) return 1f
        // На коротком треке переход не длиннее трети его длины.
        val f = min(fadeMs, durationMs / 3).coerceAtLeast(1)
        val fadeIn = positionMs.toFloat() / f
        val fadeOut = (durationMs - positionMs).toFloat() / f
        return min(fadeIn, fadeOut).coerceIn(0f, 1f)
    }

    internal fun gainToVolume(db: Float): Float = 10f.pow(db / 20f).coerceIn(0f, 1f)

    /** «-7.23 dB» -> -7.23. */
    internal fun parseGain(raw: String?): Float? =
        raw?.trim()?.replace(',', '.')?.let { Regex("""^[+-]?\d+(\.\d+)?""").find(it)?.value?.toFloatOrNull() }

    @OptIn(UnstableApi::class)
    private fun replayGainOf(tracks: Tracks): Float? {
        var track: Float? = null
        var album: Float? = null
        for (group in tracks.groups) {
            for (i in 0 until group.length) {
                val metadata = group.getTrackFormat(i).metadata ?: continue
                for (j in 0 until metadata.length()) {
                    val (key, value) = when (val e = metadata[j]) {
                        is TextInformationFrame -> (e.description ?: e.id) to e.values.firstOrNull()
                        is VorbisComment -> e.key to e.value
                        is InternalFrame -> e.description to e.text
                        else -> continue
                    }
                    when (key.uppercase()) {
                        "REPLAYGAIN_TRACK_GAIN" -> track = track ?: parseGain(value)
                        "REPLAYGAIN_ALBUM_GAIN" -> album = album ?: parseGain(value)
                    }
                }
            }
        }
        return track ?: album
    }
}
