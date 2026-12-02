package com.offlineplayer.music.playback

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.os.VibrationAttributes
import android.media.AudioAttributes
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.offlineplayer.music.data.SettingsStore
import kotlin.math.sqrt

/**
 * «Встряхнуть — следующий трек». Датчик слушается только пока музыка играет и функция
 * включена, поэтому батарея не тратится зря. Нужно два резких встряхивания подряд, чтобы
 * трек не переключался от ходьбы или тряски в транспорте.
 */
object ShakeToSkip : SensorEventListener {

    private const val ShakeWindowMs = 600L
    private const val CooldownMs = 1500L

    private var player: ExoPlayer? = null
    private var context: Context? = null
    private var settings: SettingsStore? = null
    private var sensorManager: SensorManager? = null
    private var registered = false

    private var firstShakeAt = 0L
    private var lastActionAt = 0L
    private var lastPeakAt = 0L

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) = refresh()
    }

    fun attach(exo: ExoPlayer, appContext: Context) {
        player = exo
        context = appContext.applicationContext
        settings = SettingsStore(appContext.applicationContext)
        sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        exo.addListener(listener)
        refresh()
    }

    fun release() {
        unregister()
        player?.removeListener(listener)
        player = null
        context = null
    }

    /** Включает датчик, только если функция включена и музыка играет. */
    fun refresh() {
        val shouldListen = player?.isPlaying == true && settings?.shakeEnabled() == true
        if (shouldListen && !registered) {
            val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
            registered = sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI) == true
        } else if (!shouldListen && registered) {
            unregister()
        }
    }

    private fun unregister() {
        if (registered) sensorManager?.unregisterListener(this)
        registered = false
        firstShakeAt = 0L
    }

    override fun onSensorChanged(event: SensorEvent) {
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val gForce = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
        val threshold = shakeThreshold(settings?.shakeSensitivity() ?: 1)
        if (gForce < threshold) return

        val now = SystemClock.elapsedRealtime()
        if (now - lastActionAt < CooldownMs) return
        // Одна встряска даёт несколько всплесков подряд: считаем их одним пиком.
        if (now - lastPeakAt < 150) return
        lastPeakAt = now

        if (firstShakeAt == 0L || now - firstShakeAt > ShakeWindowMs) {
            firstShakeAt = now
            return
        }
        firstShakeAt = 0L
        if (!screenOn()) return
        lastActionAt = now
        player?.let { if (it.hasNextMediaItem()) it.seekToNextMediaItem() else it.seekToNext() }
        buzz()
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    /** В кармане экран выключен — там встряхивание не срабатывает. */
    private fun screenOn(): Boolean {
        val pm = context?.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return pm.isInteractive
    }

    /**
     * Короткий отклик. Сервис работает без экрана, поэтому обычная тактильная отдача кнопок
     * недоступна; вибрация помечается как «медиа», иначе часть оболочек (в т. ч. на Infinix)
     * её глушит. Сила максимальная: короткий слабый импульс на многих моторах не ощущается.
     */
    private fun buzz() {
        val ctx = context ?: return
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= 31) {
            (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator == null || !vibrator.hasVibrator()) return
        try {
            when {
                Build.VERSION.SDK_INT >= 33 -> vibrator.vibrate(
                    VibrationEffect.createOneShot(70, 255),
                    VibrationAttributes.createForUsage(VibrationAttributes.USAGE_MEDIA)
                )
                Build.VERSION.SDK_INT >= 26 -> {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(
                        VibrationEffect.createOneShot(70, 255),
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                }
                else -> {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(70)
                }
            }
        } catch (_: Exception) {
        }
    }
}
}

/** Порог силы встряски в g: 0 — слабая чувствительность (нужно трясти сильно), 2 — высокая. */
internal fun shakeThreshold(sensitivity: Int): Float = when (sensitivity) {
    0 -> 3.0f
    2 -> 1.9f
    else -> 2.4f
}
