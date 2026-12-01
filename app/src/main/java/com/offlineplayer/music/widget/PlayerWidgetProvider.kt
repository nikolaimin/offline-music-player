package com.offlineplayer.music.widget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.offlineplayer.music.MainActivity
import com.offlineplayer.music.playback.PlaybackService
import java.util.concurrent.Executors

/**
 * Виджет рабочего стола: обложка, название, исполнитель и кнопки «назад / пауза / вперёд».
 * Кнопки подключаются к сессии воспроизведения через MediaController. Если ничего не играет
 * и очередь пуста, нажатие просто открывает приложение.
 */
class PlayerWidgetProvider : android.appwidget.AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        io.execute {
            try { PlayerWidget.refresh(context) } finally { pending.finish() }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action != ActionWidgetPrev && action != ActionWidgetPlayPause && action != ActionWidgetNext) return

        val app = context.applicationContext
        val pending = goAsync()
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        future.addListener({
            try {
                val controller = future.get()
                if (controller.mediaItemCount == 0) {
                    app.startActivity(
                        Intent(app, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } else {
                    when (action) {
                        ActionWidgetPrev -> controller.seekToPrevious()
                        ActionWidgetNext -> controller.seekToNext()
                        else -> if (controller.isPlaying) controller.pause() else {
                            controller.prepare()
                            controller.play()
                        }
                    }
                }
                controller.release()
            } catch (_: Exception) {
                // Сервис недоступен — молча ничего не делаем.
            } finally {
                pending.finish()
            }
        }, ContextCompat.getMainExecutor(app))
    }

    private companion object {
        val io = Executors.newSingleThreadExecutor()
    }
}
