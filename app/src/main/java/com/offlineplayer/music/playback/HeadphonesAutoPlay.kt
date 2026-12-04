package com.offlineplayer.music.playback

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.media3.exoplayer.ExoPlayer
import com.offlineplayer.music.data.SettingsStore

/**
 * Включает музыку, когда подключили наушники: проводные, USB или Bluetooth.
 * Работает, пока Planix запущен (играет или стоит на паузе); после отключения наушников
 * музыка и так встаёт на паузу (setHandleAudioBecomingNoisy в плеере).
 */
object HeadphonesAutoPlay {

    /** Bluetooth подключается не мгновенно: даём звуку переключиться на наушники. */
    private const val StartDelayMs = 900L

    private val handler = Handler(Looper.getMainLooper())
    private var audioManager: AudioManager? = null
    private var player: ExoPlayer? = null
    private var settings: SettingsStore? = null
    private var initialReportDone = false

    private val headphoneTypes: Set<Int> = buildSet {
        add(AudioDeviceInfo.TYPE_WIRED_HEADPHONES)
        add(AudioDeviceInfo.TYPE_WIRED_HEADSET)
        add(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP)
        add(AudioDeviceInfo.TYPE_USB_HEADSET)
        if (Build.VERSION.SDK_INT >= 31) {
            add(AudioDeviceInfo.TYPE_BLE_HEADSET)
            add(AudioDeviceInfo.TYPE_BLE_SPEAKER)
        }
    }

    private val callback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
            // Сразу после подписки система сообщает об уже подключённых устройствах — это не новое подключение.
            if (!initialReportDone) {
                initialReportDone = true
                return
            }
            if (addedDevices.none { it.isSink && it.type in headphoneTypes }) return
            handler.postDelayed(::startIfNeeded, StartDelayMs)
        }
    }

    fun attach(exo: ExoPlayer, context: Context) {
        player = exo
        settings = SettingsStore(context.applicationContext)
        initialReportDone = false
        audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        audioManager?.registerAudioDeviceCallback(callback, handler)
    }

    fun release() {
        handler.removeCallbacksAndMessages(null)
        audioManager?.unregisterAudioDeviceCallback(callback)
        audioManager = null
        player = null
    }

    private fun startIfNeeded() {
        val exo = player ?: return
        if (settings?.autoPlayHeadphones() != true) return
        if (exo.mediaItemCount == 0 || exo.playWhenReady) return
        exo.prepare()
        exo.play()
    }
}
