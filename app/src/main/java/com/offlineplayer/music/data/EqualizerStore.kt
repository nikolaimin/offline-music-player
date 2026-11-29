package com.offlineplayer.music.data

import android.content.Context

private const val KeyEnabled = "enabled"
private const val KeyPreset = "preset"
private const val KeyLevels = "levels"

/** Номер «своей» настройки: полосы выставлены вручную, ни один пресет не выбран. */
const val CustomPreset = -1

/** Сохранённые настройки эквалайзера. [levelsMb] — уровни полос в милли-децибелах. */
data class SavedEqualizer(
    val enabled: Boolean,
    val preset: Int,
    val levelsMb: List<Int>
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
            .orEmpty()
    )

    fun save(enabled: Boolean, preset: Int, levelsMb: List<Int>) {
        prefs.edit()
            .putBoolean(KeyEnabled, enabled)
            .putInt(KeyPreset, preset)
            .putString(KeyLevels, levelsMb.joinToString(","))
            .apply()
    }
}
