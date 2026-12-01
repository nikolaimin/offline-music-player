package com.offlineplayer.music.ui.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.ContentUris
import android.provider.MediaStore
import android.widget.Toast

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
        context.startActivity(Intent.createChooser(send, "Отправить трек").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        Toast.makeText(context, "Не удалось открыть отправку", Toast.LENGTH_SHORT).show()
    }
}
