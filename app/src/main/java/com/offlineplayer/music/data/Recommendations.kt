package com.offlineplayer.music.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Рекомендованный трек из интернета: только данные и 30-секундное превью, сам файл не скачивается. */
data class RecTrack(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val coverUrl: String,
    val previewUrl: String,
    val link: String,
    /** Любимый исполнитель пользователя, на которого похож этот трек. */
    val because: String
)

sealed interface RecResult {
    data class Ok(val tracks: List<RecTrack>) : RecResult
    /** Мало прослушиваний — не от чего отталкиваться. */
    object NoSeeds : RecResult
    object NetworkError : RecResult
}

/**
 * Рекомендации через открытый API Deezer (ключ не нужен): любимые исполнители пользователя ->
 * похожие исполнители -> их популярные треки. Уходят только имена исполнителей.
 * Результат кэшируется на сутки, чтобы не ходить в интернет при каждом открытии.
 */
object Recommender {

    private const val Api = "https://api.deezer.com"
    private const val Prefs = "recommendations"
    private const val CacheMs = 24 * 60 * 60 * 1000L

    suspend fun load(
        context: Context,
        seeds: List<String>,
        ownedKeys: Set<String>,
        force: Boolean = false
    ): RecResult = withContext(Dispatchers.IO) {
        if (seeds.isEmpty()) return@withContext RecResult.NoSeeds
        val prefs = context.getSharedPreferences(Prefs, Context.MODE_PRIVATE)
        val seedKey = seeds.joinToString("|").lowercase()
        if (!force && prefs.getString("seeds", null) == seedKey &&
            System.currentTimeMillis() - prefs.getLong("at", 0L) < CacheMs
        ) {
            parse(prefs.getString("json", null))?.let { cached ->
                return@withContext RecResult.Ok(cached.filter { recKey(it.title, it.artist) !in ownedKeys })
            }
        }
        try {
            val result = fetch(seeds, ownedKeys)
            prefs.edit()
                .putString("seeds", seedKey)
                .putLong("at", System.currentTimeMillis())
                .putString("json", toJson(result))
                .apply()
            RecResult.Ok(result)
        } catch (e: Exception) {
            // Нет сети — показываем прошлые рекомендации, если они есть.
            parse(prefs.getString("json", null))?.takeIf { it.isNotEmpty() }?.let { RecResult.Ok(it) }
                ?: RecResult.NetworkError
        }
    }

    private fun fetch(seeds: List<String>, ownedKeys: Set<String>): List<RecTrack> {
        val seedNames = seeds.map { norm(it) }.toSet()
        val out = LinkedHashMap<Long, RecTrack>()
        for (seed in seeds.take(4)) {
            val artist = get("$Api/search/artist?limit=1&q=${enc(seed)}").optJSONArray("data")?.optJSONObject(0) ?: continue
            val related = get("$Api/artist/${artist.getLong("id")}/related?limit=6").optJSONArray("data") ?: continue
            var fromSeed = 0
            for (i in 0 until related.length()) {
                if (fromSeed >= 6) break
                val rel = related.getJSONObject(i)
                if (norm(rel.optString("name")) in seedNames) continue
                val top = get("$Api/artist/${rel.getLong("id")}/top?limit=3").optJSONArray("data") ?: continue
                var fromArtist = 0
                for (j in 0 until top.length()) {
                    if (fromArtist >= 2) break
                    val t = top.getJSONObject(j)
                    val rec = RecTrack(
                        id = t.getLong("id"),
                        title = t.optString("title_short").ifBlank { t.optString("title") },
                        artist = t.optJSONObject("artist")?.optString("name").orEmpty(),
                        album = t.optJSONObject("album")?.optString("title").orEmpty(),
                        coverUrl = t.optJSONObject("album")?.optString("cover_medium").orEmpty(),
                        previewUrl = t.optString("preview"),
                        link = t.optString("link"),
                        because = seed
                    )
                    if (rec.id in out || recKey(rec.title, rec.artist) in ownedKeys) continue
                    out[rec.id] = rec
                    fromArtist++
                    fromSeed++
                }
            }
        }
        // Перемешиваем источники, чтобы подряд не шли треки одного исполнителя.
        return out.values.groupBy { it.because }.values
            .flatMap { list -> list.withIndex() }
            .sortedBy { it.index }
            .map { it.value }
            .take(30)
    }

    /** Ключ для сравнения «есть ли уже такой трек на телефоне». */
    fun recKey(title: String, artist: String): String = norm(title) + "|" + norm(artist)

    private fun norm(s: String) = s.lowercase().filter { it.isLetterOrDigit() }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private fun get(url: String): JSONObject {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 8000
            c.readTimeout = 8000
            c.setRequestProperty("User-Agent", "Planix/1.0 (Android music player)")
            if (c.responseCode !in 200..299) throw java.io.IOException("HTTP ${c.responseCode}")
            return JSONObject(c.inputStream.bufferedReader().use { it.readText() })
        } finally {
            c.disconnect()
        }
    }

    private fun toJson(list: List<RecTrack>): String = JSONArray().apply {
        list.forEach {
            put(
                JSONObject().put("id", it.id).put("title", it.title).put("artist", it.artist).put("album", it.album)
                    .put("cover", it.coverUrl).put("preview", it.previewUrl).put("link", it.link).put("because", it.because)
            )
        }
    }.toString()

    private fun parse(raw: String?): List<RecTrack>? = raw?.let {
        runCatching {
            val a = JSONArray(it)
            (0 until a.length()).map { i ->
                val o = a.getJSONObject(i)
                RecTrack(
                    o.getLong("id"), o.optString("title"), o.optString("artist"), o.optString("album"),
                    o.optString("cover"), o.optString("preview"), o.optString("link"), o.optString("because")
                )
            }
        }.getOrNull()
    }
}
