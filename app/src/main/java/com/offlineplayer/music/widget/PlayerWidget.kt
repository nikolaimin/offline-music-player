package com.offlineplayer.music.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.media3.common.Player
import android.widget.RemoteViews
import com.offlineplayer.music.MainActivity
import com.offlineplayer.music.R
import com.offlineplayer.music.data.AppLanguage

internal const val ActionWidgetPrev = "com.offlineplayer.music.widget.PREV"
internal const val ActionWidgetPlayPause = "com.offlineplayer.music.widget.PLAY_PAUSE"
internal const val ActionWidgetNext = "com.offlineplayer.music.widget.NEXT"
internal const val ActionWidgetShuffle = "com.offlineplayer.music.widget.SHUFFLE"
internal const val ActionWidgetRepeat = "com.offlineplayer.music.widget.REPEAT"

/** Последнее состояние плеера для виджета (виджет живёт и когда приложение закрыто). */
object PlayerWidget {

    private const val Prefs = "widget_state"

    fun save(
        context: Context,
        trackId: Long?,
        title: String,
        artist: String,
        isPlaying: Boolean,
        shuffle: Boolean = false,
        repeatMode: Int = Player.REPEAT_MODE_OFF
    ) {
        context.getSharedPreferences(Prefs, Context.MODE_PRIVATE).edit()
            .putLong("track", trackId ?: -1L)
            .putString("title", title)
            .putString("artist", artist)
            .putBoolean("playing", isPlaying)
            .putBoolean("shuffle", shuffle)
            .putInt("repeat", repeatMode)
            .apply()
    }

    /** Перерисовывает все виджеты Planix. */
    fun refresh(context: Context) {
        val app = context.applicationContext
        val manager = AppWidgetManager.getInstance(app)
        val ids = manager.getAppWidgetIds(ComponentName(app, PlayerWidgetProvider::class.java))
        if (ids.isEmpty()) return

        val prefs = app.getSharedPreferences(Prefs, Context.MODE_PRIVATE)
        val hasTrack = prefs.getLong("track", -1L) >= 0
        val title = prefs.getString("title", "") ?: ""
        val artist = prefs.getString("artist", "") ?: ""
        val playing = prefs.getBoolean("playing", false)
        val shuffle = prefs.getBoolean("shuffle", false)
        val repeat = prefs.getInt("repeat", Player.REPEAT_MODE_OFF)

        val views = RemoteViews(app.packageName, R.layout.widget_player)
        views.setTextViewText(R.id.widget_title, if (!hasTrack || title.isEmpty()) "Planix" else title)
        views.setTextViewText(R.id.widget_artist, if (!hasTrack) AppLanguage.wrap(app).getString(R.string.widget_pick_track) else artist)
        views.setImageViewResource(
            R.id.widget_play,
            if (playing) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
        )
        // Как в плеере: включённые «перемешать» и «повтор» подсвечены акцентом.
        views.setInt(R.id.widget_shuffle, "setColorFilter", if (shuffle) Accent else Secondary)
        views.setImageViewResource(
            R.id.widget_repeat,
            if (repeat == Player.REPEAT_MODE_ONE) R.drawable.ic_widget_repeat_one else R.drawable.ic_widget_repeat
        )
        views.setInt(R.id.widget_repeat, "setColorFilter", if (repeat == Player.REPEAT_MODE_OFF) Secondary else Accent)

        views.setOnClickPendingIntent(R.id.widget_shuffle, actionIntent(app, ActionWidgetShuffle, 4))
        views.setOnClickPendingIntent(R.id.widget_prev, actionIntent(app, ActionWidgetPrev, 1))
        views.setOnClickPendingIntent(R.id.widget_play, actionIntent(app, ActionWidgetPlayPause, 2))
        views.setOnClickPendingIntent(R.id.widget_next, actionIntent(app, ActionWidgetNext, 3))
        views.setOnClickPendingIntent(R.id.widget_repeat, actionIntent(app, ActionWidgetRepeat, 5))
        views.setOnClickPendingIntent(
            R.id.widget_root,
            PendingIntent.getActivity(
                app, 0, Intent(app, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        )
        manager.updateAppWidget(ids, views)
    }

    private fun actionIntent(context: Context, action: String, code: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context, code,
            Intent(context, PlayerWidgetProvider::class.java).setAction(action),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

    private val Accent = 0xFFB69CFF.toInt()
    private val Secondary = 0xFF9999A8.toInt()
}
