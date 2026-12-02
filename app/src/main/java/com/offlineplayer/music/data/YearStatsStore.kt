package com.offlineplayer.music.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/** Прослушивания за один год: сколько раз играл каждый трек, по часам и по дням. */
data class YearStats(
    val year: Int,
    val counts: Map<Long, Int> = emptyMap(),
    /** Прослушивания по часам суток (24 значения). */
    val hours: List<Int> = List(24) { 0 },
    /** Номера дней года, когда что-то слушали. */
    val days: Set<Int> = emptySet()
)

/**
 * Статистика по годам для «Итогов года». Хранится отдельно от общих счётчиков: они копятся
 * за всё время, а итоги считаются только за календарный год.
 */
class YearStatsStore(private val context: Context) {

    private val prefs = context.getSharedPreferences("year_stats", Context.MODE_PRIVATE)

    fun load(year: Int): YearStats {
        val raw = prefs.getString(key(year), null) ?: return seedIfCurrent(year)
        return try {
            val o = JSONObject(raw)
            val c = o.getJSONObject("counts")
            val counts = c.keys().asSequence().associate { it.toLong() to c.getInt(it) }
            val h = o.getJSONArray("hours")
            val d = o.getJSONArray("days")
            YearStats(
                year = year,
                counts = counts,
                hours = List(24) { if (it < h.length()) h.getInt(it) else 0 },
                days = (0 until d.length()).mapTo(HashSet()) { d.getInt(it) }
            )
        } catch (e: Exception) {
            YearStats(year)
        }
    }

    /** Засчитанное прослушивание трека в момент [atMs]. */
    fun record(trackId: Long, atMs: Long) {
        val cal = Calendar.getInstance().apply { timeInMillis = atMs }
        val year = cal.get(Calendar.YEAR)
        val s = load(year)
        val hours = s.hours.toMutableList().also { it[cal.get(Calendar.HOUR_OF_DAY)]++ }
        save(
            s.copy(
                counts = s.counts + (trackId to (s.counts[trackId] ?: 0) + 1),
                hours = hours,
                days = s.days + cal.get(Calendar.DAY_OF_YEAR)
            )
        )
    }

    fun clearAll() {
        prefs.edit().clear().putBoolean(KeySeeded, true).apply()
    }

    private fun save(s: YearStats) {
        val counts = JSONObject().apply { s.counts.forEach { (id, n) -> put(id.toString(), n) } }
        val o = JSONObject()
            .put("counts", counts)
            .put("hours", JSONArray(s.hours))
            .put("days", JSONArray(s.days.sorted()))
        prefs.edit().putString(key(s.year), o.toString()).apply()
    }

    /**
     * Годовая статистика появилась позже общих счётчиков. Один раз переносим накопленное в
     * текущий год: приложение новое, и всё прослушанное относится к нему.
     */
    private fun seedIfCurrent(year: Int): YearStats {
        val current = Calendar.getInstance().get(Calendar.YEAR)
        if (year != current || prefs.getBoolean(KeySeeded, false)) return YearStats(year)
        val counts = PlayCountStore(context).loadAll().filterValues { it > 0 }
        val cal = Calendar.getInstance()
        val hours = MutableList(24) { 0 }
        val days = HashSet<Int>()
        PlayHistoryStore(context).loadAll().forEach { entry ->
            cal.timeInMillis = entry.playedAtMs
            if (cal.get(Calendar.YEAR) == year) {
                hours[cal.get(Calendar.HOUR_OF_DAY)]++
                days += cal.get(Calendar.DAY_OF_YEAR)
            }
        }
        val seeded = YearStats(year, counts, hours, days)
        prefs.edit().putBoolean(KeySeeded, true).apply()
        if (counts.isNotEmpty()) save(seeded)
        return seeded
    }

    private fun key(year: Int) = "y$year"

    private companion object {
        const val KeySeeded = "seeded"
    }
}
