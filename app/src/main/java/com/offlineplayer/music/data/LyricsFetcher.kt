package com.offlineplayer.music.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.abs

/** Пометка «инструментальная композиция» в сохранённом тексте; подпись выбирает интерфейс. */
const val InstrumentalMarker = "[instrumental]"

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
                for ((t, a) in variants(title, cleanArtist)) {
                    // 1) Точное совпадение (с альбомом и без него).
                    if (a.isNotEmpty()) {
                        for (withAlbum in listOf(true, false)) {
                            if (withAlbum && cleanAlbum.isEmpty()) continue
                            val q = buildString {
                                append("track_name=").append(enc(t))
                                append("&artist_name=").append(enc(a))
                                if (withAlbum) append("&album_name=").append(enc(cleanAlbum))
                                if (durationSec > 0) append("&duration=").append(durationSec)
                            }
                            request("$Base/get?$q")?.let { body ->
                                toResult(JSONObject(body))?.let { return@withContext it }
                            }
                        }
                    }
                    // 2) Поиск по названию и исполнителю; 3) свободный запрос; 4) только по названию.
                    val searches = buildList {
                        if (a.isNotEmpty()) add("track_name=${enc(t)}&artist_name=${enc(a)}")
                        add("q=${enc(if (a.isNotEmpty()) "$a $t" else t)}")
                        if (a.isNotEmpty()) add("track_name=${enc(t)}")
                    }
                    for (query in searches) {
                        val body = request("$Base/search?$query") ?: continue
                        pickBest(JSONArray(body), a, durationSec)?.let { return@withContext it }
                    }
                }
                LyricsResult.NotFound
            } catch (e: Exception) {
                LyricsResult.NetworkError
            }
        }

    /** Варианты написания: как есть, без «мусора» в названии, и «Исполнитель - Название» из имени файла. */
    internal fun variants(title: String, artist: String): List<Pair<String, String>> {
        val out = LinkedHashSet<Pair<String, String>>()
        out += title.trim() to artist
        val cleaned = cleanTitle(title)
        out += cleaned to artist
        if (cleaned.contains(" - ")) {
            val left = cleaned.substringBefore(" - ").trim()
            val right = cleaned.substringAfter(" - ").trim()
            if (left.isNotEmpty() && right.isNotEmpty()) {
                out += right to (if (artist.isEmpty() || norm(artist) in norm(left) || norm(left) in norm(artist)) left else artist)
                out += right to artist
            }
        }
        if (artist.isNotEmpty()) {
            // Первый из нескольких исполнителей: «A feat. B», «A, B», «A & B».
            val first = artist.split(Regex("""\s*(?:,|&|feat\.?|ft\.?|featuring|x|×|;)\s*""", RegexOption.IGNORE_CASE))
                .firstOrNull()?.trim().orEmpty()
            if (first.isNotEmpty() && first != artist) out += cleaned to first
        }
        return out.filter { it.first.isNotBlank() }
    }

    /** Убирает номера, скобки с пометками, «feat.», расширения и т. п. */
    internal fun cleanTitle(raw: String): String {
        var t = raw.replace('_', ' ')
        t = t.replace(Regex("""^\s*\d{1,3}\s*[.\-)]\s*"""), "")
        t = t.replace(Regex("""\s*[(\[{][^)\]}]*[)\]}]"""), "")
        t = t.replace(Regex("""\s+(?:feat\.?|ft\.?|featuring|при уч\.?)\s+.*$""", RegexOption.IGNORE_CASE), "")
        t = t.replace(Regex("""\s*-\s*(?:topic|official.*|remaster.*|\d{4}.*)$""", RegexOption.IGNORE_CASE), "")
        t = t.replace(Regex("""\.(mp3|m4a|flac|wav|ogg|opus|aac)$""", RegexOption.IGNORE_CASE), "")
        return t.replace(Regex("""\s+"""), " ").trim()
    }

    private fun norm(s: String) = s.lowercase().filter { it.isLetterOrDigit() }

    /** Лучший результат поиска: подходящая длительность, совпадающий исполнитель, с отметками времени. */
    private fun pickBest(arr: JSONArray, artist: String, durationSec: Int): LyricsResult.Found? {
        val na = norm(artist)
        val all = (0 until arr.length()).map { arr.getJSONObject(it) }
        val byDuration = all.filter { durationSec <= 0 || abs(it.optDouble("duration", 0.0) - durationSec) <= 10.0 }
        val byArtist = if (na.isEmpty()) byDuration else byDuration.filter {
            val c = norm(it.optString("artistName"))
            c.isNotEmpty() && (c in na || na in c)
        }
        for (list in listOf(byArtist, if (na.isEmpty()) byDuration else emptyList())) {
            val best = list.firstOrNull { it.optString("syncedLyrics").let { s -> s.isNotBlank() && s != "null" } }
                ?: list.firstOrNull { it.optString("plainLyrics").let { s -> s.isNotBlank() && s != "null" } }
                ?: list.firstOrNull { it.optBoolean("instrumental") }
            best?.let { toResult(it) }?.let { return it }
        }
        return null
    }

    private fun toResult(o: JSONObject): LyricsResult.Found? {
        if (o.optBoolean("instrumental")) return LyricsResult.Found(InstrumentalMarker, "")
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
