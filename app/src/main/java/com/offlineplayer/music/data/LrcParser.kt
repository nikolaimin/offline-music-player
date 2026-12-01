package com.offlineplayer.music.data

/** Строка текста с отметкой времени (в миллисекундах от начала трека). */
data class LrcLine(val timeMs: Long, val text: String)

private val Stamp = Regex("""\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?]""")

/**
 * Разбирает текст в формате LRC («[01:23.45] слова»). Допускает несколько отметок в строке;
 * служебные теги ([ar:], [ti:] и т. п.) пропускает. Результат отсортирован по времени.
 */
fun parseLrc(raw: String): List<LrcLine> {
    val lines = ArrayList<LrcLine>()
    for (row in raw.lineSequence()) {
        val stamps = Stamp.findAll(row).toList()
        if (stamps.isEmpty()) continue
        val text = row.substring(stamps.last().range.last + 1).trim()
        for (m in stamps) {
            val min = m.groupValues[1].toLong()
            val sec = m.groupValues[2].toLong()
            val fracRaw = m.groupValues[3]
            val ms = when (fracRaw.length) {
                0 -> 0L
                1 -> fracRaw.toLong() * 100
                2 -> fracRaw.toLong() * 10
                else -> fracRaw.take(3).toLong()
            }
            lines += LrcLine(min * 60_000 + sec * 1000 + ms, text)
        }
    }
    return lines.sortedBy { it.timeMs }
}

/** Индекс строки, которая поёт сейчас (-1 до первой строки). */
fun currentLrcIndex(lines: List<LrcLine>, positionMs: Long): Int {
    var lo = 0
    var hi = lines.size - 1
    var ans = -1
    while (lo <= hi) {
        val mid = (lo + hi) ushr 1
        if (lines[mid].timeMs <= positionMs) { ans = mid; lo = mid + 1 } else hi = mid - 1
    }
    return ans
}
