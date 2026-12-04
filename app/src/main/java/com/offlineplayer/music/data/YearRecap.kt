package com.offlineplayer.music.data

/** Данные трека, нужные для итогов (без Android-типов, чтобы считать в тестах). */
data class RecapTrack(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long
)

data class RecapItem(val title: String, val subtitle: String, val plays: Int, val coverTrackId: Long?)

/** Время суток для «чаще всего вы слушали …». */
enum class DayPart { Night, Morning, Afternoon, Evening }

/** Готовые «Итоги года». Пустое имя исполнителя — «неизвестный», подпись выбирает интерфейс. */
data class YearRecap(
    val year: Int,
    val totalPlays: Int,
    val minutes: Long,
    val uniqueTracks: Int,
    val uniqueArtists: Int,
    val activeDays: Int,
    val topTracks: List<RecapItem>,
    val topArtists: List<RecapItem>,
    val topAlbum: RecapItem?,
    /** Время суток, когда слушали больше всего (null — нет данных). */
    val favoriteTime: DayPart?
) {
    val isEmpty: Boolean get() = totalPlays == 0
}

private fun known(value: String, fallback: String): String =
    value.trim().takeUnless { it.isEmpty() || it.equals("<unknown>", true) } ?: fallback

/** Считает итоги. Треки, которых уже нет на телефоне, учитываются в общих числах, но не в топах. */
fun buildYearRecap(stats: YearStats, lookup: (Long) -> RecapTrack?): YearRecap {
    val plays = stats.counts.filterValues { it > 0 }
    val present = plays.mapNotNull { (id, n) -> lookup(id)?.let { it to n } }

    val topTracks = present.sortedByDescending { it.second }.take(5).map { (t, n) ->
        RecapItem(t.title, known(t.artist, ""), n, t.id)
    }
    val byArtist = present.groupBy { known(it.first.artist, "") }
    val topArtists = byArtist.map { (name, list) ->
        val top = list.maxBy { it.second }.first
        RecapItem(name, "", list.sumOf { it.second }, top.id)
    }.sortedByDescending { it.plays }.take(5)
    val topAlbum = present
        .filter { known(it.first.album, "").isNotEmpty() }
        .groupBy { it.first.album.trim().lowercase() to known(it.first.artist, "").lowercase() }
        .map { (_, list) ->
            val top = list.maxBy { it.second }.first
            RecapItem(known(top.album, ""), known(top.artist, ""), list.sumOf { it.second }, top.id)
        }
        .maxByOrNull { it.plays }

    val slots = listOf(
        DayPart.Night to (0..5), DayPart.Morning to (6..11), DayPart.Afternoon to (12..17), DayPart.Evening to (18..23)
    ).map { (name, range) -> name to range.sumOf { stats.hours.getOrElse(it) { 0 } } }
    val favoriteTime = slots.maxBy { it.second }.takeIf { it.second > 0 }?.first

    return YearRecap(
        year = stats.year,
        totalPlays = plays.values.sum(),
        minutes = present.sumOf { (t, n) -> t.durationMs * n } / 60_000,
        uniqueTracks = plays.size,
        uniqueArtists = byArtist.size,
        activeDays = stats.days.size,
        topTracks = topTracks,
        topArtists = topArtists,
        topAlbum = topAlbum,
        favoriteTime = favoriteTime
    )
}
