package com.offlineplayer.music.data

import android.content.Context

/** Настройки приложения. Хранятся на телефоне в SharedPreferences, как и остальные данные. */
private const val KeyRepeatMode = "repeat_mode"
private const val KeyShuffle = "shuffle_enabled"
private const val KeyCrossfade = "crossfade_sec"
private const val KeyNormalize = "normalize_volume"
private const val KeyShake = "shake_enabled"
private const val KeyCoverColors = "cover_colors"
private const val KeyBlurCover = "blur_cover"
private const val KeyAutoPlay = "autoplay_headphones"
private const val KeyShakeSensitivity = "shake_sensitivity"

class SettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** Возвращать последний трек и место остановки при следующем запуске. */
    fun resumePlayback(): Boolean = prefs.getBoolean(KeyResume, true)

    fun setResumePlayback(value: Boolean) {
        prefs.edit().putBoolean(KeyResume, value).apply()
    }

    /** Режим повтора плеера (Player.REPEAT_MODE_*): запоминается между запусками. */
    fun repeatMode(): Int = prefs.getInt(KeyRepeatMode, 0)

    fun setRepeatMode(value: Int) {
        prefs.edit().putInt(KeyRepeatMode, value).apply()
    }

    /** Перемешивание: запоминается между запусками. */
    fun shuffleEnabled(): Boolean = prefs.getBoolean(KeyShuffle, false)

    fun setShuffleEnabled(value: Boolean) {
        prefs.edit().putBoolean(KeyShuffle, value).apply()
    }

    /** Длительность плавного перехода между треками в секундах (0 — выключено). */
    fun crossfadeSec(): Int = prefs.getInt(KeyCrossfade, 0)

    fun setCrossfadeSec(value: Int) {
        prefs.edit().putInt(KeyCrossfade, value).apply()
    }

    /** Выравнивать громкость по тегам ReplayGain. */
    fun normalizeVolume(): Boolean = prefs.getBoolean(KeyNormalize, false)

    fun setNormalizeVolume(value: Boolean) {
        prefs.edit().putBoolean(KeyNormalize, value).apply()
    }

    /** «Встряхнуть — следующий трек». */
    fun shakeEnabled(): Boolean = prefs.getBoolean(KeyShake, false)

    fun setShakeEnabled(value: Boolean) {
        prefs.edit().putBoolean(KeyShake, value).apply()
    }

    /** Чувствительность встряхивания: 0 — низкая, 1 — средняя, 2 — высокая. */
    fun shakeSensitivity(): Int = prefs.getInt(KeyShakeSensitivity, 1)

    fun setShakeSensitivity(value: Int) {
        prefs.edit().putInt(KeyShakeSensitivity, value).apply()
    }

    /** Размытая обложка на фоне плеера. */
    fun blurCover(): Boolean = prefs.getBoolean(KeyBlurCover, true)

    fun setBlurCover(value: Boolean) {
        prefs.edit().putBoolean(KeyBlurCover, value).apply()
    }

    /** Включать музыку при подключении наушников. */
    fun autoPlayHeadphones(): Boolean = prefs.getBoolean(KeyAutoPlay, false)

    fun setAutoPlayHeadphones(value: Boolean) {
        prefs.edit().putBoolean(KeyAutoPlay, value).apply()
    }

    /** Подстраивать цвет плеера под обложку текущего трека. */
    fun coverColors(): Boolean = prefs.getBoolean(KeyCoverColors, true)

    fun setCoverColors(value: Boolean) {
        prefs.edit().putBoolean(KeyCoverColors, value).apply()
    }

    /** Пропускать длинные паузы тишины в треках. */
    fun skipSilence(): Boolean = prefs.getBoolean(KeySkipSilence, false)

    fun setSkipSilence(value: Boolean) {
        prefs.edit().putBoolean(KeySkipSilence, value).apply()
    }

    /** Треки короче этого числа секунд скрыты. 1 — как раньше: скрыты только файлы без длительности. */
    fun minDurationSec(): Int = prefs.getInt(KeyMinDuration, DefaultMinDurationSec)

    fun setMinDurationSec(value: Int) {
        prefs.edit().putInt(KeyMinDuration, value).apply()
    }

    /** Папки (как их отдаёт [Track.folder]), музыка из которых не показывается. */
    fun excludedFolders(): Set<String> =
        prefs.getStringSet(KeyExcluded, emptySet()).orEmpty().toSet()

    fun setExcludedFolders(folders: Set<String>) {
        prefs.edit().putStringSet(KeyExcluded, folders).apply()
    }

    companion object {
        const val DefaultMinDurationSec = 1
        private const val KeyResume = "resume_playback"
        private const val KeyMinDuration = "min_duration_sec"
        private const val KeySkipSilence = "skip_silence"
        private const val KeyExcluded = "excluded_folders"
    }
}

/** Где остановилась музыка: очередь (id треков), номер текущего трека и позиция в нём. */
data class ResumePoint(val trackIds: List<Long>, val index: Int, val positionMs: Long)

/** Запоминает [ResumePoint], чтобы при следующем запуске вернуть плеер на то же место. */
class ResumeStore(context: Context) {

    private val prefs = context.getSharedPreferences("resume_point", Context.MODE_PRIVATE)

    fun save(point: ResumePoint) {
        prefs.edit()
            .putString(KeyIds, point.trackIds.joinToString(","))
            .putInt(KeyIndex, point.index)
            .putLong(KeyPosition, point.positionMs)
            .apply()
    }

    fun load(): ResumePoint? {
        val ids = prefs.getString(KeyIds, null)
            ?.split(',')
            ?.mapNotNull { it.toLongOrNull() }
            .orEmpty()
        if (ids.isEmpty()) return null
        val index = prefs.getInt(KeyIndex, 0)
        if (index !in ids.indices) return null
        return ResumePoint(ids, index, prefs.getLong(KeyPosition, 0L).coerceAtLeast(0L))
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val KeyIds = "ids"
        const val KeyIndex = "index"
        const val KeyPosition = "position"
    }
}
