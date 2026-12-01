package com.offlineplayer.music.data

import android.content.Context

private const val KeyEnabled = "enabled"
private const val KeyPreset = "preset"
private const val KeyLevels = "levels"
private const val KeyBass = "bass"
private const val KeyVirtualizer = "virtualizer"
private const val KeyLoudness = "loudness"

/** Номер «своей» настройки: полосы выставлены вручную, ни один пресет не выбран. */
const val CustomPreset = -1

/** Сохранённые настройки эквалайзера. [levelsMb] — уровни полос в милли-децибелах. */
data class SavedEqualizer(
    val enabled: Boolean,
    val preset: Int,
    val levelsMb: List<Int>,
    /** Усиление баса и объёмный звук: 0..1000. Громкость: добавка в милли-децибелах, 0..1000. */
    val bass: Int = 0,
    val virtualizer: Int = 0,
    val loudnessMb: Int = 0
)

/** Хранит настройки эквалайзера на телефоне, чтобы они переживали перезапуск приложения. */
class EqualizerStore(context: Context) {

    private val prefs = context.getSharedPreferences("equalizer", Context.MODE_PRIVATE)

    fun load(): SavedEqualizer = SavedEqualizer(
        enabled = prefs.getBoolean(KeyEnabled, false),
        preset = prefs.getInt(KeyPreset, 0),
        levelsMb = prefs.getString(KeyLevels, null)
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull() }
            .orEmpty(),
        bass = prefs.getInt(KeyBass, 0),
        virtualizer = prefs.getInt(KeyVirtualizer, 0),
        loudnessMb = prefs.getInt(KeyLoudness, 0)
    )

    fun save(
        enabled: Boolean,
        preset: Int,
        levelsMb: List<Int>,
        bass: Int = 0,
        virtualizer: Int = 0,
        loudnessMb: Int = 0
    ) {
        prefs.edit()
            .putInt(KeyBass, bass)
            .putInt(KeyVirtualizer, virtualizer)
            .putInt(KeyLoudness, loudnessMb)
            .putBoolean(KeyEnabled, enabled)
            .putInt(KeyPreset, preset)
            .putString(KeyLevels, levelsMb.joinToString(","))
            .apply()
    }
}
