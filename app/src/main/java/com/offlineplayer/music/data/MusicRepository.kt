package com.offlineplayer.music.data

import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Читает список музыкальных файлов телефона через MediaStore.
 * Система сама сканирует память, поэтому новые файлы появляются при следующей загрузке.
 */
class MusicRepository(private val context: Context) {

    /** [minDurationMs]: треки короче скрываются (не меньше секунды: файлы без длительности не воспроизвести). */
    suspend fun loadTracks(minDurationMs: Long = MIN_DURATION_MS): List<Track> = withContext(Dispatchers.IO) {
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        // Android 10+ отдаёт папку готовой; на старых версиях её берём из пути к файлу.
        val folderColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.RELATIVE_PATH
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Audio.Media.DATA
        }

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.SIZE,
            folderColumn
        )

        // Файлы без длительности (служебные копии вроде AutoBackup) воспроизвести нельзя: скрываем их.
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND " +
            "${MediaStore.Audio.Media.DURATION} >= ${maxOf(minDurationMs, MIN_DURATION_MS)}"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        val tracks = ArrayList<Track>()

        try {
            context.contentResolver.query(
                collection, projection, selection, null, sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val folderCol = cursor.getColumnIndexOrThrow(folderColumn)

                val untitled = UnknownTags.title(context)
                val unknownArtist = UnknownTags.artist(context)
                val unknownAlbum = UnknownTags.album(context)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    tracks.add(
                        Track(
                            id = id,
                            title = cursor.getString(titleCol).orEmpty().ifBlank { untitled },
                            artist = cursor.getString(artistCol).cleanUnknown(unknownArtist),
                            album = cursor.getString(albumCol).cleanUnknown(unknownAlbum),
                            albumId = cursor.getLong(albumIdCol),
                            durationMs = cursor.getLong(durationCol),
                            dateAddedSec = cursor.getLong(dateCol),
                            sizeBytes = cursor.getLong(sizeCol),
                            uri = ContentUris.withAppendedId(collection, id),
                            folder = folderOf(cursor.getString(folderCol))
                        )
                    )
                }
            }
        } catch (e: Exception) {
            // Нет доступа или система вернула ошибку: не роняем приложение.
            Log.e("MusicRepository", "Не удалось прочитать библиотеку", e)
        }

        tracks
    }

    /** Приводит значение колонки к виду «Music/Rock/» на любой версии Android. */
    private fun folderOf(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) return raw
        val dir = raw.substringBeforeLast('/', "")
        val relative = dir.removePrefix("/storage/emulated/0").removePrefix("/sdcard").trim('/')
        return if (relative.isEmpty()) "" else "$relative/"
    }

    private fun String?.cleanUnknown(fallback: String): String =
        if (this.isNullOrBlank() || this == MediaStore.UNKNOWN_STRING) fallback else this

    private companion object {
        const val MIN_DURATION_MS = 1000L
    }
}
