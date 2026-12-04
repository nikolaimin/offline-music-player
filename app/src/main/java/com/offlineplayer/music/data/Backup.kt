package com.offlineplayer.music.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.abs

/** Приметы трека: по ним трек узнаётся на другом телефоне, где у него другой номер. */
data class TrackFingerprint(
    val id: Long,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val sizeBytes: Long
)

/** Итог восстановления: сколько треков из копии нашлось на телефоне. */
data class RestoreResult(val matchedTracks: Int, val totalTracks: Int)

/**
 * Сопоставляет треки из копии с треками на телефоне: старый id -> новый id.
 * Сначала по размеру файла и длительности (это почти всегда один и тот же файл),
 * затем по названию, исполнителю и длительности (файл могли пережать или переименовать).
 */
fun matchTracks(old: List<TrackFingerprint>, current: List<TrackFingerprint>): Map<Long, Long> {
    fun norm(s: String) = s.lowercase().filter { it.isLetterOrDigit() }
    val bySize = current.groupBy { it.sizeBytes }
    val byName = current.groupBy { norm(it.title) + "|" + norm(it.artist) }
    val byTitle = current.groupBy { norm(it.title) }
    val used = HashSet<Long>()
    val result = HashMap<Long, Long>()

    fun take(candidates: List<TrackFingerprint>?, durationToleranceMs: Long, from: TrackFingerprint): Boolean {
        val hit = candidates
            ?.filter { it.id !in used && abs(it.durationMs - from.durationMs) <= durationToleranceMs }
            ?.minByOrNull { abs(it.durationMs - from.durationMs) }
            ?: return false
        used += hit.id
        result[from.id] = hit.id
        return true
    }

    // Три прохода по всем трекам: так точные совпадения не «отбирают» друг у друга кандидатов.
    old.forEach { if (it.sizeBytes > 0) take(bySize[it.sizeBytes], 1_500, it) }
    old.filter { it.id !in result }.forEach { take(byName[norm(it.title) + "|" + norm(it.artist)], 3_000, it) }
    old.filter { it.id !in result }.forEach { if (norm(it.title).length >= 3) take(byTitle[norm(it.title)], 2_000, it) }
    return result
}

/**
 * Резервная копия Planix в одном JSON-файле: все настройки и данные приложения
 * (SharedPreferences), фото профиля и приметы треков, чтобы при восстановлении
 * плейлисты, избранное и статистика «прилипли» к тем же песням на новом телефоне.
 * Аудиофайлы в копию не входят.
 */
object Backup {

    private const val Format = "planix-backup"
    private const val Version = 1
    private const val AvatarFile = "profile_avatar.jpg"

    /** Хранилища, которые попадают в копию. Язык и виджет — свойства конкретного телефона. */
    private val Stores = listOf(
        "favorites", "playlists", "track_edits", "play_counts", "play_history", "lyrics",
        "year_stats", "achievements", "profile", "settings", "equalizer", "sort_settings", "resume_point"
    )

    // ---------- сохранение ----------

    fun export(context: Context, library: List<TrackFingerprint>): String {
        val root = JSONObject()
            .put("format", Format)
            .put("version", Version)
            .put("createdAt", System.currentTimeMillis())

        val tracks = JSONArray()
        library.forEach {
            tracks.put(
                JSONObject().put("id", it.id).put("title", it.title).put("artist", it.artist)
                    .put("duration", it.durationMs).put("size", it.sizeBytes)
            )
        }
        root.put("tracks", tracks)

        val prefs = JSONObject()
        Stores.forEach { name -> prefs.put(name, dump(context.getSharedPreferences(name, Context.MODE_PRIVATE))) }
        root.put("prefs", prefs)

        File(context.filesDir, AvatarFile).takeIf { it.exists() }?.let {
            root.put("avatar", Base64.encodeToString(it.readBytes(), Base64.NO_WRAP))
        }
        return root.toString()
    }

    /** Значения с типами, чтобы при восстановлении записать их тем же типом. */
    private fun dump(prefs: SharedPreferences): JSONObject {
        val out = JSONObject()
        for ((key, value) in prefs.all) {
            val entry = when (value) {
                is String -> JSONObject().put("t", "s").put("v", value)
                is Int -> JSONObject().put("t", "i").put("v", value)
                is Long -> JSONObject().put("t", "l").put("v", value)
                is Boolean -> JSONObject().put("t", "b").put("v", value)
                is Float -> JSONObject().put("t", "f").put("v", value.toDouble())
                is Set<*> -> JSONObject().put("t", "ss").put("v", JSONArray(value.map { it.toString() }))
                else -> continue
            }
            out.put(key, entry)
        }
        return out
    }

    // ---------- восстановление ----------

    /** Проверка файла до вопроса «заменить или объединить». */
    fun isBackup(raw: String): Boolean =
        runCatching { JSONObject(raw).optString("format") == Format }.getOrDefault(false)

    fun restore(context: Context, raw: String, library: List<TrackFingerprint>, merge: Boolean): RestoreResult {
        val root = JSONObject(raw)
        require(root.optString("format") == Format) { "not a Planix backup" }

        val oldTracks = root.optJSONArray("tracks") ?: JSONArray()
        val old = (0 until oldTracks.length()).map { i ->
            val t = oldTracks.getJSONObject(i)
            TrackFingerprint(t.getLong("id"), t.optString("title"), t.optString("artist"), t.optLong("duration"), t.optLong("size"))
        }
        val ids = matchTracks(old, library)
        val usedIds = referencedIds(root.optJSONObject("prefs") ?: JSONObject())
        val map: (Long) -> Long? = { ids[it] }

        val prefsJson = root.optJSONObject("prefs") ?: JSONObject()
        for (name in Stores) {
            val backup = prefsJson.optJSONObject(name)?.let { load(it) } ?: continue
            val remapped = remap(name, backup, map)
            val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)
            val result = if (merge) mergeStore(name, current = HashMap(prefs.all), backup = remapped) else remapped
            write(prefs, result)
        }

        root.optString("avatar").takeIf { it.isNotEmpty() && (!merge || !File(context.filesDir, AvatarFile).exists()) }?.let {
            File(context.filesDir, AvatarFile).writeBytes(Base64.decode(it, Base64.NO_WRAP))
        }

        val referenced = usedIds.ifEmpty { old.map { it.id }.toSet() }
        return RestoreResult(matchedTracks = referenced.count { it in ids }, totalTracks = referenced.size)
    }

    private fun load(json: JSONObject): MutableMap<String, Any?> {
        val out = HashMap<String, Any?>()
        for (key in json.keys()) {
            val e = json.getJSONObject(key)
            out[key] = when (e.getString("t")) {
                "s" -> e.getString("v")
                "i" -> e.getInt("v")
                "l" -> e.getLong("v")
                "b" -> e.getBoolean("v")
                "f" -> e.getDouble("v").toFloat()
                "ss" -> e.getJSONArray("v").let { a -> (0 until a.length()).map { a.getString(it) }.toSet() }
                else -> null
            }
        }
        return out
    }

    private fun write(prefs: SharedPreferences, values: Map<String, Any?>) {
        val editor = prefs.edit().clear()
        for ((key, value) in values) {
            when (value) {
                is String -> editor.putString(key, value)
                is Int -> editor.putInt(key, value)
                is Long -> editor.putLong(key, value)
                is Boolean -> editor.putBoolean(key, value)
                is Float -> editor.putFloat(key, value)
                is Set<*> -> editor.putStringSet(key, value.map { it.toString() }.toSet())
            }
        }
        editor.commit()
    }

    /** Треки, к которым в копии что-то привязано (для честного «восстановлено N из M»). */
    private fun referencedIds(prefs: JSONObject): Set<Long> {
        val out = HashSet<Long>()
        prefs.optJSONObject("favorites")?.let { load(it) }?.get("favorite_ids")
            ?.let { (it as Set<*>).mapNotNullTo(out) { s -> s.toString().toLongOrNull() } }
        prefs.optJSONObject("play_counts")?.let { load(it) }?.keys?.mapNotNullTo(out) { it.toLongOrNull() }
        prefs.optJSONObject("playlists")?.let { load(it) }?.get("playlists_json")?.let { raw ->
            runCatching {
                val arr = JSONArray(raw as String)
                for (i in 0 until arr.length()) {
                    val t = arr.getJSONObject(i).getJSONArray("tracks")
                    for (j in 0 until t.length()) out += t.getLong(j)
                }
            }
        }
        prefs.optJSONObject("track_edits")?.let { load(it) }?.get("edits_json")?.let { raw ->
            runCatching { JSONObject(raw as String).keys().forEach { k -> k.toLongOrNull()?.let(out::add) } }
        }
        return out
    }

    // ---------- перенос номеров треков ----------

    /** Заменяет старые номера треков на номера этого телефона; не найденные треки отбрасываются. */
    private fun remap(store: String, values: MutableMap<String, Any?>, map: (Long) -> Long?): MutableMap<String, Any?> {
        val out = HashMap<String, Any?>()
        when (store) {
            "favorites" -> values.forEach { (k, v) ->
                out[k] = if (k == "favorite_ids") (v as Set<*>).mapNotNull { it.toString().toLongOrNull()?.let(map)?.toString() }.toSet() else v
            }
            "playlists" -> values.forEach { (k, v) ->
                out[k] = if (k == "playlists_json") runCatching {
                    val arr = JSONArray(v as String)
                    for (i in 0 until arr.length()) {
                        val p = arr.getJSONObject(i)
                        val t = p.getJSONArray("tracks")
                        p.put("tracks", JSONArray((0 until t.length()).mapNotNull { map(t.getLong(it)) }.distinct()))
                    }
                    arr.toString()
                }.getOrDefault(v) else v
            }
            "track_edits" -> values.forEach { (k, v) ->
                out[k] = if (k == "edits_json") remapJsonKeys(v as String, map) else v
            }
            "play_counts" -> values.forEach { (k, v) ->
                val id = k.toLongOrNull()
                when {
                    id != null -> map(id)?.let { out[it.toString()] = v }
                    k == "last_played" -> (v as? Long)?.let(map)?.let { out[k] = it }
                    else -> out[k] = v
                }
            }
            "play_history" -> values.forEach { (k, v) ->
                out[k] = if (k == "history_json") runCatching {
                    val arr = JSONArray(v as String)
                    val kept = JSONArray()
                    for (i in 0 until arr.length()) {
                        val e = arr.getJSONObject(i)
                        map(e.getLong("id"))?.let { kept.put(JSONObject().put("id", it).put("t", e.getLong("t"))) }
                    }
                    kept.toString()
                }.getOrDefault(v) else v
            }
            // Ключи текстов: «id», «sid» (по времени), «uid» (свой текст), «nfid» (не найден).
            "lyrics" -> values.forEach { (k, v) ->
                val prefix = k.takeWhile { !it.isDigit() }
                k.drop(prefix.length).toLongOrNull()?.let(map)?.let { out[prefix + it] = v }
            }
            "year_stats" -> values.forEach { (k, v) ->
                out[k] = if (k.startsWith("y") && v is String) runCatching {
                    val o = JSONObject(v)
                    o.put("counts", JSONObject(remapJsonKeys(o.getJSONObject("counts").toString(), map)))
                    o.toString()
                }.getOrDefault(v) else v
            }
            "resume_point" -> {
                val ids = (values["ids"] as? String)?.split(',')?.mapNotNull { it.toLongOrNull() }.orEmpty()
                val index = values["index"] as? Int ?: 0
                val current = ids.getOrNull(index)?.let(map)
                val mapped = ids.mapNotNull(map)
                if (current != null && mapped.isNotEmpty()) {
                    out["ids"] = mapped.joinToString(",")
                    out["index"] = mapped.indexOf(current)
                    values["position"]?.let { out["position"] = it }
                }
            }
            else -> out.putAll(values)
        }
        return out
    }

    private fun remapJsonKeys(raw: String, map: (Long) -> Long?): String = runCatching {
        val src = JSONObject(raw)
        val dst = JSONObject()
        for (k in src.keys()) k.toLongOrNull()?.let(map)?.let { dst.put(it.toString(), src.get(k)) }
        dst.toString()
    }.getOrDefault(raw)

    // ---------- объединение с текущими данными ----------

    /** «Объединить»: данные копии добавляются к текущим, настройки остаются как есть. */
    private fun mergeStore(store: String, current: MutableMap<String, Any?>, backup: Map<String, Any?>): Map<String, Any?> {
        when (store) {
            "favorites" -> {
                val a = (current["favorite_ids"] as? Set<*>).orEmpty().map { it.toString() }
                val b = (backup["favorite_ids"] as? Set<*>).orEmpty().map { it.toString() }
                current["favorite_ids"] = (a + b).toSet()
            }
            "playlists" -> {
                val mine = runCatching { JSONArray(current["playlists_json"] as? String ?: "[]") }.getOrDefault(JSONArray())
                val theirs = runCatching { JSONArray(backup["playlists_json"] as? String ?: "[]") }.getOrDefault(JSONArray())
                var nextId = (0 until mine.length()).maxOfOrNull { mine.getJSONObject(it).getLong("id") }?.plus(1) ?: 1L
                val existing = (0 until mine.length()).map { mine.getJSONObject(it).let { p -> p.getString("name") to p.getJSONArray("tracks").toString() } }.toSet()
                for (i in 0 until theirs.length()) {
                    val p = theirs.getJSONObject(i)
                    if ((p.getString("name") to p.getJSONArray("tracks").toString()) in existing) continue
                    mine.put(p.put("id", nextId++))
                }
                current["playlists_json"] = mine.toString()
            }
            "track_edits" -> {
                val mine = runCatching { JSONObject(current["edits_json"] as? String ?: "{}") }.getOrDefault(JSONObject())
                val theirs = runCatching { JSONObject(backup["edits_json"] as? String ?: "{}") }.getOrDefault(JSONObject())
                for (k in theirs.keys()) if (!mine.has(k)) mine.put(k, theirs.get(k))
                current["edits_json"] = mine.toString()
            }
            "play_counts" -> backup.forEach { (k, v) ->
                if (k.toLongOrNull() != null && v is Int) current[k] = ((current[k] as? Int) ?: 0) + v
                else if (!current.containsKey(k)) current[k] = v
            }
            "play_history" -> {
                fun entries(raw: Any?) = runCatching {
                    val a = JSONArray(raw as? String ?: "[]")
                    (0 until a.length()).map { a.getJSONObject(it).let { e -> e.getLong("id") to e.getLong("t") } }
                }.getOrDefault(emptyList())
                val all = (entries(current["history_json"]) + entries(backup["history_json"]))
                    .distinct().sortedByDescending { it.second }.take(MaxHistoryEntries)
                val arr = JSONArray()
                all.forEach { (id, t) -> arr.put(JSONObject().put("id", id).put("t", t)) }
                current["history_json"] = arr.toString()
                current["total_plays"] = ((current["total_plays"] as? Int) ?: 0) + ((backup["total_plays"] as? Int) ?: 0)
            }
            "lyrics" -> backup.forEach { (k, v) ->
                // Текст трека переносится целиком (обычный, по времени, пометки), только если своего нет.
                val id = k.dropWhile { !it.isDigit() }
                if (!current.containsKey(id) && !current.containsKey("u$id")) current[k] = v
            }
            "year_stats" -> backup.forEach { (k, v) ->
                if (k.startsWith("y") && v is String && current[k] is String) {
                    current[k] = runCatching { mergeYear(current[k] as String, v) }.getOrDefault(current[k])
                } else if (!current.containsKey(k)) current[k] = v
            }
            "achievements" -> backup.forEach { (k, v) ->
                val a = current[k] as? Long
                val b = v as? Long
                if (b != null && (a == null || b < a)) current[k] = b
            }
            // Профиль, настройки, эквалайзер, сортировка и место остановки остаются текущими.
            else -> backup.forEach { (k, v) -> if (!current.containsKey(k)) current[k] = v }
        }
        return current
    }

    private fun mergeYear(mineRaw: String, theirsRaw: String): String {
        val mine = JSONObject(mineRaw)
        val theirs = JSONObject(theirsRaw)
        val counts = mine.getJSONObject("counts")
        val tc = theirs.getJSONObject("counts")
        for (k in tc.keys()) counts.put(k, counts.optInt(k, 0) + tc.getInt(k))
        val hours = mine.getJSONArray("hours")
        val th = theirs.getJSONArray("hours")
        for (i in 0 until minOf(hours.length(), th.length())) hours.put(i, hours.getInt(i) + th.getInt(i))
        val days = HashSet<Int>()
        val md = mine.getJSONArray("days")
        val td = theirs.getJSONArray("days")
        for (i in 0 until md.length()) days += md.getInt(i)
        for (i in 0 until td.length()) days += td.getInt(i)
        mine.put("days", JSONArray(days.sorted()))
        return mine.toString()
    }
}
