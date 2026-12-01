package com.offlineplayer.music.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.widget.RemoteViews
import com.offlineplayer.music.MainActivity
import com.offlineplayer.music.R
import com.offlineplayer.music.data.ArtworkLoader

internal const val ActionWidgetPrev = "com.offlineplayer.music.widget.PREV"
internal const val ActionWidgetPlayPause = "com.offlineplayer.music.widget.PLAY_PAUSE"
internal const val ActionWidgetNext = "com.offlineplayer.music.widget.NEXT"

/** Последнее состояние плеера для виджета (виджет живёт и когда приложение закрыто). */
object PlayerWidget {

    private const val Prefs = "widget_state"
    private const val CoverSidePx = 192

    fun save(context: Context, trackId: Long?, title: String, artist: String, isPlaying: Boolean) {
        context.getSharedPreferences(Prefs, Context.MODE_PRIVATE).edit()
            .putLong("track", trackId ?: -1L)
            .putString("title", title)
            .putString("artist", artist)
            .putBoolean("playing", isPlaying)
            .apply()
    }

    /** Перерисовывает все виджеты Planix. Обложка читается с диска, поэтому вызывать не из главного потока. */
    fun refresh(context: Context) {
        val app = context.applicationContext
        val manager = AppWidgetManager.getInstance(app)
        val ids = manager.getAppWidgetIds(ComponentName(app, PlayerWidgetProvider::class.java))
        if (ids.isEmpty()) return

        val prefs = app.getSharedPreferences(Prefs, Context.MODE_PRIVATE)
        val trackId = prefs.getLong("track", -1L).takeIf { it >= 0 }
        val title = prefs.getString("title", "") ?: ""
        val artist = prefs.getString("artist", "") ?: ""
        val playing = prefs.getBoolean("playing", false)
        val cover = trackId?.let { runCatching { ArtworkLoader.loadCached(app, it) }.getOrNull() }
            ?.let { scaled(it) }

        val views = RemoteViews(app.packageName, R.layout.widget_player)
        views.setTextViewText(R.id.widget_title, if (trackId == null || title.isEmpty()) "Planix" else title)
        views.setTextViewText(R.id.widget_artist, if (trackId == null) "Выберите трек" else artist)
        if (cover != null) views.setImageViewBitmap(R.id.widget_cover, cover)
        else views.setImageViewResource(R.id.widget_cover, R.mipmap.ic_launcher)
        views.setImageViewResource(
            R.id.widget_play,
            if (playing) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
        )

        views.setOnClickPendingIntent(R.id.widget_prev, actionIntent(app, ActionWidgetPrev, 1))
        views.setOnClickPendingIntent(R.id.widget_play, actionIntent(app, ActionWidgetPlayPause, 2))
        views.setOnClickPendingIntent(R.id.widget_next, actionIntent(app, ActionWidgetNext, 3))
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

    /** Квадрат по центру обложки и сжатие: RemoteViews ограничены по объёму картинок. */
    private fun scaled(src: Bitmap): Bitmap {
        val side = minOf(src.width, src.height)
        val square = Bitmap.createBitmap(src, (src.width - side) / 2, (src.height - side) / 2, side, side)
        return if (side <= CoverSidePx) square else Bitmap.createScaledBitmap(square, CoverSidePx, CoverSidePx, true)
    }
}
