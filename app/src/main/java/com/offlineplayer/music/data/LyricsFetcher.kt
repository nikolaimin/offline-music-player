package com.offlineplayer.music.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.abs

/** Результат поиска текста. */
sealed interface LyricsResult {
    data class Found(val plain: String, val synced: String) : LyricsResult
    object NotFound : LyricsResult
    object NetworkError : LyricsResult
}

/**
 * Ищет текст песни в LRCLIB (бесплатная открытая база, ключ не нужен). Уходят только название,
 * исполнитель, альбом и длительность трека.
 */
object LyricsFetcher {

    private const val Base = "https://lrclib.net/api"

    suspend fun find(title: String, artist: String, album: String, durationSec: Int): LyricsResult =
        withContext(Dispatchers.IO) {
            val cleanArtist = artist.takeUnless { it.isBlank() || it.equals("<unknown>", true) } ?: ""
            val cleanAlbum = album.takeUnless { it.isBlank() || it.equals("<unknown>", true) } ?: ""
            if (title.isBlank()) return@withContext LyricsResult.NotFound
            try {
                // 1) Точное совпадение по всем данным.
                if (cleanArtist.isNotEmpty()) {
                    val q = buildString {
                        append("track_name=").append(enc(title))
                        append("&artist_name=").append(enc(cleanArtist))
                        if (cleanAlbum.isNotEmpty()) append("&album_name=").append(enc(cleanAlbum))
                        if (durationSec > 0) append("&duration=").append(durationSec)
                    }
                    val exact = request("$Base/get?$q")
                    if (exact != null) toResult(JSONObject(exact))?.let { return@withContext it }
                }
                // 2) Поиск и выбор лучшего по длительности.
                val q = buildString {
                    append("track_name=").append(enc(title))
                    if (cleanArtist.isNotEmpty()) append("&artist_name=").append(enc(cleanArtist))
                }
                val body = request("$Base/search?$q") ?: return@withContext LyricsResult.NotFound
                val arr = JSONArray(body)
                val candidates = (0 until arr.length()).map { arr.getJSONObject(it) }
                    .filter { durationSec <= 0 || abs(it.optDouble("duration", 0.0) - durationSec) <= 5.0 }
                val best = candidates.firstOrNull { it.optString("syncedLyrics").isNotBlank() }
                    ?: candidates.firstOrNull { it.optString("plainLyrics").isNotBlank() }
                    ?: candidates.firstOrNull { it.optBoolean("instrumental") }
                best?.let { toResult(it) } ?: LyricsResult.NotFound
            } catch (e: Exception) {
                LyricsResult.NetworkError
            }
        }

    private fun toResult(o: JSONObject): LyricsResult.Found? {
        if (o.optBoolean("instrumental")) return LyricsResult.Found("Инструментальная композиция", "")
        val synced = o.optString("syncedLyrics").takeIf { it != "null" } ?: ""
        var plain = o.optString("plainLyrics").takeIf { it != "null" } ?: ""
        if (plain.isBlank() && synced.isNotBlank()) {
            plain = parseLrc(synced).joinToString("\n") { it.text }
        }
        return if (plain.isBlank() && synced.isBlank()) null else LyricsResult.Found(plain, synced)
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    /** Тело ответа или null, если сервер ответил «не найдено». Сетевые сбои — исключение. */
    private fun request(url: String): String? {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 8000
            c.readTimeout = 8000
            c.setRequestProperty("User-Agent", "Planix/1.0 (Android music player)")
            val code = c.responseCode
            if (code == 404) return null
            if (code !in 200..299) throw java.io.IOException("HTTP $code")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }
}
