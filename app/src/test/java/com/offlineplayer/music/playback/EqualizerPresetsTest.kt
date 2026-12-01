package com.offlineplayer.music.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EqualizerPresetsTest {

    private val reference = listOf(60f, 230f, 910f, 3600f, 14000f)

    @Test
    fun everyPresetHasGainForEachReferenceFrequency() {
        EqualizerPresets.forEach { preset ->
            assertEquals(preset.title, reference.size, preset.gainsDb.size)
        }
    }

    @Test
    fun presetTitlesAreUnique() {
        assertEquals(EqualizerPresets.size, EqualizerPresets.map { it.title }.toSet().size)
    }

    @Test
    fun firstPresetIsFlat() {
        assertTrue(EqualizerPresets.first().gainsDb.all { it == 0f })
    }

    @Test
    fun gainAtReferenceFrequencyIsThePresetValue() {
        val gains = EqualizerPresets.first { it.title == "Bass Boost" }.gainsDb
        reference.forEachIndexed { i, hz ->
            assertEquals(gains[i], presetGainAt(hz, gains), 0.001f)
        }
    }

    @Test
    fun gainOutsideTheRangeKeepsEdgeValues() {
        val gains = listOf(6f, 4f, 1f, 0f, -3f)
        assertEquals(6f, presetGainAt(20f, gains), 0.001f)
        assertEquals(-3f, presetGainAt(20_000f, gains), 0.001f)
    }

    @Test
    fun gainBetweenReferencesIsInterpolatedOnLogScale() {
        val gains = listOf(6f, 4f, 1f, 0f, 0f)
        // Геометрическая середина 60 и 230 Гц: ровно посередине между 6 и 4 дБ.
        val middle = Math.sqrt(60.0 * 230.0).toFloat()
        assertEquals(5f, presetGainAt(middle, gains), 0.01f)
    }
}
