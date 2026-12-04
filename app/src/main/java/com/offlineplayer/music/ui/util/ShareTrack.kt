package com.offlineplayer.music.ui.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.ContentUris
import android.provider.MediaStore
import android.widget.Toast
import com.offlineplayer.music.R

/**
 * Отправляет файл трека через системное окно «Поделиться» (Bluetooth, Quick Share, мессенджеры).
 * Получатель получает обычный аудиофайл. Адрес берётся из медиатеки, поэтому дополнительных
 * разрешений не нужно; чтение получателю выдаётся на время отправки.
 */
fun shareTrack(context: Context, trackId: Long, title: String) {
    val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, trackId)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "audio/*"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TITLE, title)
        clipData = ClipData.newRawUri(title, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        context.startActivity(Intent.createChooser(send, context.getString(R.string.send_track)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        Toast.makeText(context, context.getString(R.string.share_failed), Toast.LENGTH_SHORT).show()
    }
}

/** Отправляет сразу несколько треков одним действием «Поделиться». */
fun shareTracks(context: Context, trackIds: List<Long>) {
    if (trackIds.isEmpty()) return
    if (trackIds.size == 1) {
        shareTrack(context, trackIds[0], "")
        return
    }
    val uris = ArrayList(trackIds.map { ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, it) })
    val send = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
        type = "audio/*"
        putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
        clipData = ClipData.newRawUri("Planix", uris[0]).also { clip ->
            uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
        }
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        context.startActivity(Intent.createChooser(send, context.getString(R.string.send_tracks)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        Toast.makeText(context, context.getString(R.string.share_failed), Toast.LENGTH_SHORT).show()
    }
}
