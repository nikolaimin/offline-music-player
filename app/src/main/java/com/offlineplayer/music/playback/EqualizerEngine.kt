package com.offlineplayer.music.playback

import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.util.Log
import androidx.media3.common.C
import com.offlineplayer.music.data.CustomPreset
import com.offlineplayer.music.data.EqualizerStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.ln
import kotlin.math.roundToInt

/** Готовая настройка: усиление в децибелах на пяти опорных частотах [PresetReferenceHz]. */
data class EqualizerPreset(val title: String, val gainsDb: List<Float>)

/** Опорные частоты пресетов. На устройстве полос может быть другое число: значения пересчитываются. */
private val PresetReferenceHz = listOf(60f, 230f, 910f, 3600f, 14000f)

val EqualizerPresets = listOf(
    EqualizerPreset("Normal", listOf(0f, 0f, 0f, 0f, 0f)),
    EqualizerPreset("Bass Boost", listOf(6f, 4f, 1f, 0f, 0f)),
    EqualizerPreset("Classical", listOf(4f, 3f, -2f, 3f, 4f)),
    EqualizerPreset("Dance", listOf(5f, 3f, 0f, 2f, 4f)),
    EqualizerPreset("Electronic", listOf(5f, 2f, -1f, 3f, 4f)),
    EqualizerPreset("Hip-Hop", listOf(5f, 4f, 0f, 1f, 3f)),
    EqualizerPreset("Rock", listOf(5f, 3f, -1f, 3f, 5f)),
    EqualizerPreset("Pop", listOf(-1f, 2f, 4f, 2f, -1f)),
    EqualizerPreset("Jazz", listOf(3f, 2f, -2f, 2f, 4f))
)

data class EqualizerState(
    /** false, если на этом телефоне эквалайзер недоступен или плеер ещё не готов. */
    val available: Boolean = false,
    val enabled: Boolean = false,
    /** Центральные частоты полос, Гц. */
    val bandFreqsHz: List<Int> = emptyList(),
    val minLevelMb: Int = -1500,
    val maxLevelMb: Int = 1500,
    /** Текущие уровни полос, милли-децибелы. */
    val levelsMb: List<Int> = emptyList(),
    /** Номер пресета в [EqualizerPresets] или [CustomPreset]. */
    val preset: Int = 0,
    /** Дополнительные эффекты; значения 0..1000 (громкость — милли-децибелы). Поддержка зависит от телефона. */
    val bassSupported: Boolean = false,
    val bass: Int = 0,
    val virtualizerSupported: Boolean = false,
    val virtualizer: Int = 0,
    val loudnessSupported: Boolean = false,
    val loudnessMb: Int = 0
)

/** Верхняя граница ползунков дополнительных эффектов. */
const val ExtraEffectMax = 1000

/**
 * Системный эквалайзер Android, подключённый к аудиосессии плеера.
 * Сервис воспроизведения вызывает [attach] и [release], интерфейс меняет настройки.
 * Сервис и интерфейс работают в одном процессе, поэтому достаточно общего объекта.
 */
object EqualizerEngine {

    private const val Tag = "EqualizerEngine"

    private var store: EqualizerStore? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudness: LoudnessEnhancer? = null

    private val _state = MutableStateFlow(EqualizerState())
    val state: StateFlow<EqualizerState> = _state.asStateFlow()

    fun init(context: Context) {
        if (store == null) store = EqualizerStore(context.applicationContext)
    }

    /** Подключает эквалайзер к аудиосессии плеера и применяет сохранённые настройки. */
    fun attach(audioSessionId: Int) {
        releaseEffect()
        // 0 — общий микс системы: на него эффект вешать нельзя.
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId == 0) {
            _state.value = EqualizerState(available = false)
            return
        }

        try {
            val eq = Equalizer(0, audioSessionId)
            val bands = eq.numberOfBands.toInt()
            val range = eq.bandLevelRange
            val min = range[0].toInt()
            val max = range[1].toInt()
            val freqs = (0 until bands).map { eq.getCenterFreq(it.toShort()) / 1000 }

            val saved = store?.load()
            val savedPreset = saved?.preset ?: 0
            // Свои уровни годятся, только если число полос то же, что при сохранении.
            val customUsable = savedPreset == CustomPreset && saved != null && saved.levelsMb.size == bands
            val storedPreset = when {
                customUsable -> CustomPreset
                savedPreset in EqualizerPresets.indices -> savedPreset
                else -> 0
            }
            val levels = if (customUsable && saved != null) {
                saved.levelsMb.map { it.coerceIn(min, max) }
            } else {
                levelsForPreset(storedPreset, freqs, min, max)
            }

            levels.forEachIndexed { band, level -> eq.setBandLevel(band.toShort(), level.toShort()) }
            eq.setEnabled(saved?.enabled ?: false)

            equalizer = eq

            // Дополнительные эффекты: каждый создаётся отдельно, на части телефонов их нет.
            val enabled = eq.enabled
            val bass = saved?.bass ?: 0
            val virt = saved?.virtualizer ?: 0
            val loud = saved?.loudnessMb ?: 0
            bassBoost = try {
                BassBoost(0, audioSessionId).takeIf { it.strengthSupported }?.also {
                    it.setStrength(bass.toShort()); it.enabled = enabled
                }
            } catch (e: Exception) { Log.w(Tag, "BassBoost недоступен", e); null }
            virtualizer = try {
                Virtualizer(0, audioSessionId).takeIf { it.strengthSupported }?.also {
                    it.setStrength(virt.toShort()); it.enabled = enabled
                }
            } catch (e: Exception) { Log.w(Tag, "Virtualizer недоступен", e); null }
            loudness = try {
                LoudnessEnhancer(audioSessionId).also {
                    it.setTargetGain(loud); it.enabled = enabled
                }
            } catch (e: Exception) { Log.w(Tag, "LoudnessEnhancer недоступен", e); null }

            _state.value = EqualizerState(
                available = true,
                enabled = enabled,
                bandFreqsHz = freqs,
                minLevelMb = min,
                maxLevelMb = max,
                levelsMb = levels,
                preset = storedPreset,
                bassSupported = bassBoost != null,
                bass = bass,
                virtualizerSupported = virtualizer != null,
                virtualizer = virt,
                loudnessSupported = loudness != null,
                loudnessMb = loud
            )
        } catch (e: Exception) {
            // На части телефонов эффект недоступен: приложение продолжает работать без него.
            Log.e(Tag, "Эквалайзер недоступен", e)
            equalizer = null
            _state.value = EqualizerState(available = false)
        }
    }

    /** Отключает эквалайзер от плеера (при остановке сервиса). */
    fun release() {
        releaseEffect()
        _state.value = _state.value.copy(available = false)
    }

    fun setEnabled(enabled: Boolean) {
        val eq = equalizer ?: return
        try {
            eq.setEnabled(enabled)
            runCatching { bassBoost?.enabled = enabled }
            runCatching { virtualizer?.enabled = enabled }
            runCatching { loudness?.enabled = enabled }
            _state.value = _state.value.copy(enabled = eq.enabled)
            persist()
        } catch (e: Exception) {
            Log.e(Tag, "Не удалось переключить эквалайзер", e)
        }
    }

    fun selectPreset(index: Int) {
        val eq = equalizer ?: return
        val current = _state.value
        if (index !in EqualizerPresets.indices) return

        val levels = levelsForPreset(index, current.bandFreqsHz, current.minLevelMb, current.maxLevelMb)
        try {
            levels.forEachIndexed { band, level -> eq.setBandLevel(band.toShort(), level.toShort()) }
            _state.value = current.copy(levelsMb = levels, preset = index)
            persist()
        } catch (e: Exception) {
            Log.e(Tag, "Не удалось применить пресет", e)
        }
    }

    /** Меняет одну полосу. Во время перетаскивания не сохраняет: после жеста вызывается [commit]. */
    fun setBandLevel(band: Int, levelMb: Int) {
        val eq = equalizer ?: return
        val current = _state.value
        if (band !in current.levelsMb.indices) return

        val level = levelMb.coerceIn(current.minLevelMb, current.maxLevelMb)
        try {
            eq.setBandLevel(band.toShort(), level.toShort())
            val levels = current.levelsMb.toMutableList().also { it[band] = level }
            _state.value = current.copy(levelsMb = levels, preset = CustomPreset)
        } catch (e: Exception) {
            Log.e(Tag, "Не удалось изменить полосу", e)
        }
    }

    /** Усиление баса, 0..[ExtraEffectMax]. */
    fun setBass(strength: Int) {
        val v = strength.coerceIn(0, ExtraEffectMax)
        if (runCatching { bassBoost?.setStrength(v.toShort()) }.isSuccess) _state.value = _state.value.copy(bass = v)
    }

    /** Объёмный звук, 0..[ExtraEffectMax]. */
    fun setVirtualizer(strength: Int) {
        val v = strength.coerceIn(0, ExtraEffectMax)
        if (runCatching { virtualizer?.setStrength(v.toShort()) }.isSuccess) _state.value = _state.value.copy(virtualizer = v)
    }

    /** Добавка громкости в милли-децибелах, 0..[ExtraEffectMax]. */
    fun setLoudness(gainMb: Int) {
        val v = gainMb.coerceIn(0, ExtraEffectMax)
        if (runCatching { loudness?.setTargetGain(v) }.isSuccess) _state.value = _state.value.copy(loudnessMb = v)
    }

    /** Сохраняет текущие настройки (после окончания перетаскивания полосы). */
    fun commit() = persist()

    fun reset() = selectPreset(0)

    private fun persist() {
        val s = _state.value
        store?.save(s.enabled, s.preset, s.levelsMb, s.bass, s.virtualizer, s.loudnessMb)
    }

    private fun releaseEffect() {
        try {
            equalizer?.release()
        } catch (e: Exception) {
            Log.e(Tag, "Не удалось освободить эквалайзер", e)
        }
        equalizer = null
        runCatching { bassBoost?.release() }
        bassBoost = null
        runCatching { virtualizer?.release() }
        virtualizer = null
        runCatching { loudness?.release() }
        loudness = null
    }

    /** Уровни полос для пресета: усиление между опорными частотами считается по логарифму частоты. */
    private fun levelsForPreset(index: Int, freqsHz: List<Int>, min: Int, max: Int): List<Int> {
        val gains = EqualizerPresets[index].gainsDb
        return freqsHz.map { hz ->
            (presetGainAt(hz.toFloat(), gains) * 100f).roundToInt().coerceIn(min, max)
        }
    }
}

/**
 * Усиление пресета на частоте [freqHz]: между опорными частотами считается по логарифму частоты,
 * за краями берётся крайнее значение. [gains] даны на частотах [PresetReferenceHz].
 */
internal fun presetGainAt(freqHz: Float, gains: List<Float>): Float {
    val refs = PresetReferenceHz
    if (freqHz <= refs.first()) return gains.first()
    if (freqHz >= refs.last()) return gains.last()

    val i = refs.indexOfLast { it <= freqHz }
    val t = (ln(freqHz) - ln(refs[i])) / (ln(refs[i + 1]) - ln(refs[i]))
    return gains[i] + (gains[i + 1] - gains[i]) * t
}
