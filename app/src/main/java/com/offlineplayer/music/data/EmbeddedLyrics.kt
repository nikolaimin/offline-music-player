package com.offlineplayer.music.data

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.MetadataRetriever
import androidx.media3.extractor.metadata.flac.VorbisComment
import androidx.media3.extractor.metadata.id3.BinaryFrame
import androidx.media3.extractor.metadata.id3.TextInformationFrame
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.charset.Charset
import java.util.concurrent.TimeUnit

/**
 * Текст, встроенный в сам аудиофайл (без интернета):
 * MP3 — теги ID3 USLT (обычный) и SYLT (по времени), M4A — «©lyr», FLAC/OGG — комментарий LYRICS.
 */
object EmbeddedLyrics {

    @OptIn(UnstableApi::class)
    suspend fun read(context: Context, trackId: Long): LyricsResult.Found? = withContext(Dispatchers.IO) {
        try {
            val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, trackId)
            val groups = MetadataRetriever.retrieveMetadata(context.applicationContext, MediaItem.fromUri(uri))
                .get(10, TimeUnit.SECONDS)
            var plain = ""
            var synced = ""
            for (g in 0 until groups.length) {
                val group = groups[g]
                for (f in 0 until group.length) {
                    val metadata = group.getFormat(f).metadata ?: continue
                    for (i in 0 until metadata.length()) {
                        when (val e = metadata[i]) {
                            is BinaryFrame -> when (e.id) {
                                "USLT" -> if (plain.isBlank()) plain = usltText(e.data)
                                "SYLT" -> if (synced.isBlank()) synced = syltToLrc(e.data)
                            }
                            is TextInformationFrame -> if (e.id == "USLT" && plain.isBlank()) {
                                plain = e.values.firstOrNull().orEmpty()
                            }
                            is VorbisComment -> if (plain.isBlank() && e.key.replace(" ", "") in VorbisKeys) {
                                plain = e.value
                            }
                        }
                    }
                }
            }
            toFound(plain, synced)
        } catch (e: Exception) {
            null
        }
    }

    private val VorbisKeys = setOf("LYRICS", "UNSYNCEDLYRICS", "UNSYNCED_LYRICS")

    /** Текст с отметками «[мм:сс]» считается синхронизированным. */
    internal fun toFound(plainRaw: String, syncedRaw: String): LyricsResult.Found? {
        var plain = plainRaw.replace("\r\n", "\n").replace('\r', '\n').trim()
        var synced = syncedRaw.trim()
        if (synced.isBlank() && parseLrc(plain).size >= 3) {
            synced = plain
            plain = ""
        }
        if (plain.isBlank() && synced.isNotBlank()) plain = parseLrc(synced).joinToString("\n") { it.text }
        return if (plain.isBlank() && synced.isBlank()) null else LyricsResult.Found(plain, synced)
    }

    /** USLT: кодировка, язык (3 байта), описание до нуля, затем текст. */
    internal fun usltText(data: ByteArray): String {
        if (data.size < 5) return ""
        val enc = data[0].toInt()
        val afterDescription = skipString(data, 4, enc)
        if (afterDescription >= data.size) return ""
        return decode(data, afterDescription, data.size, enc).trimEnd('\u0000').trim()
    }

    /** SYLT: строки «текст\0 + время (4 байта)»; поддерживается время в миллисекундах. */
    internal fun syltToLrc(data: ByteArray): String {
        if (data.size < 6) return ""
        val enc = data[0].toInt()
        val timeFormat = data[4].toInt()
        if (timeFormat != 2) return ""
        var pos = skipString(data, 6, enc)
        val out = StringBuilder()
        while (pos < data.size) {
            val end = stringEnd(data, pos, enc)
            val text = decode(data, pos, end, enc).trim().trimStart('\n')
            pos = end + terminatorSize(enc)
            if (pos + 4 > data.size) break
            val ms = ((data[pos].toLong() and 0xFF) shl 24) or ((data[pos + 1].toLong() and 0xFF) shl 16) or
                ((data[pos + 2].toLong() and 0xFF) shl 8) or (data[pos + 3].toLong() and 0xFF)
            pos += 4
            val min = ms / 60_000
            val sec = (ms % 60_000) / 1000
            val cs = (ms % 1000) / 10
            out.append(String.format(java.util.Locale.US, "[%02d:%02d.%02d]%s\n", min, sec, cs, text))
        }
        return out.toString()
    }

    private fun terminatorSize(enc: Int) = if (enc == 1 || enc == 2) 2 else 1

    private fun stringEnd(data: ByteArray, from: Int, enc: Int): Int {
        if (terminatorSize(enc) == 1) {
            var i = from
            while (i < data.size && data[i] != 0.toByte()) i++
            return i
        }
        var i = from
        while (i + 1 < data.size && !(data[i] == 0.toByte() && data[i + 1] == 0.toByte())) i += 2
        return if (i + 1 < data.size) i else data.size
    }

    private fun skipString(data: ByteArray, from: Int, enc: Int): Int =
        (stringEnd(data, from, enc) + terminatorSize(enc)).coerceAtMost(data.size)

    private fun decode(data: ByteArray, from: Int, to: Int, enc: Int): String {
        if (to <= from) return ""
        val bytes = data.copyOfRange(from, to)
        return when (enc) {
            1 -> String(bytes, Charsets.UTF_16)
            2 -> String(bytes, Charsets.UTF_16BE)
            3 -> String(bytes, Charsets.UTF_8)
            else -> String(bytes, if (looksCp1251(bytes)) Charset.forName("windows-1251") else Charsets.ISO_8859_1)
        }
    }

    /** Русские теги часто записаны в cp1251 под видом Latin-1: большинство «старших» байтов — буквы А..я. */
    private fun looksCp1251(bytes: ByteArray): Boolean {
        var high = 0
        var cyr = 0
        for (b in bytes) {
            val v = b.toInt() and 0xFF
            if (v >= 0x80) {
                high++
                if (v >= 0xC0 || v == 0xA8 || v == 0xB8) cyr++
            }
        }
        return high > 0 && cyr * 10 >= high * 8
    }
}
