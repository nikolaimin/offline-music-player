package com.offlineplayer.music.data

/** Окончание записи, которая исключает папку вместе со всеми её подпапками (родитель + «*»). */
const val FolderTreeSuffix = "*"

/** Сколько подпапок у одного родителя, чтобы они свернулись в группу. */
const val FolderGroupMin = 3

/** Папка в списке исключений. */
data class FolderEntry(val folder: String, val trackCount: Int, val excluded: Boolean)

/**
 * Строка списка исключений: одиночная папка ([parent] == null, одна запись) или группа
 * подпапок одного родителя (например, недельные папки голосовых WhatsApp).
 */
data class FolderGroup(
    val parent: String?,
    val entries: List<FolderEntry>,
    /** Группа исключена целиком (вместе с будущими подпапками). */
    val treeExcluded: Boolean
) {
    val key: String get() = parent?.let { "group:$it" } ?: entries.first().folder
    val trackCount: Int get() = entries.sumOf { it.trackCount }
    val excluded: Boolean get() = treeExcluded || entries.all { it.excluded }
    val partlyExcluded: Boolean get() = !excluded && entries.any { it.excluded }
}

/** Папка скрыта: исключена сама или входит в исключённую ветку (родитель + «*»). */
fun isFolderExcluded(folder: String, excluded: Set<String>): Boolean {
    if (excluded.isEmpty()) return false
    if (folder in excluded) return true
    return excluded.any { it.endsWith(FolderTreeSuffix) && folder.startsWith(it.dropLast(FolderTreeSuffix.length)) }
}

/** Родитель папки «A/B/C/» -> «A/B/»; у папки верхнего уровня родителя нет. */
internal fun parentOf(folder: String): String? {
    val trimmed = folder.trimEnd('/')
    if (!trimmed.contains('/')) return null
    return trimmed.substringBeforeLast('/') + "/"
}

/** Собирает строки списка исключений: подпапки одного родителя (от [FolderGroupMin]) сворачиваются в группу. */
fun groupFolders(counts: Map<String, Int>, excluded: Set<String>): List<FolderGroup> {
    val trees = excluded.filter { it.endsWith(FolderTreeSuffix) }
        .map { it.dropLast(FolderTreeSuffix.length) }.toSet()
    val folders = (counts.keys + excluded.filterNot { it.endsWith(FolderTreeSuffix) }).distinct()
    val byParent = folders.groupBy { parentOf(it) }

    val result = ArrayList<FolderGroup>()
    val grouped = HashSet<String>()
    for ((parent, children) in byParent) {
        if (parent == null || children.size < FolderGroupMin) continue
        grouped += children
        result += FolderGroup(
            parent = parent,
            entries = children.sortedBy { it.lowercase() }.map {
                FolderEntry(it, counts[it] ?: 0, isFolderExcluded(it, excluded))
            },
            treeExcluded = parent in trees
        )
    }
    // Исключённые ветки, у которых сейчас нет ни одной папки, тоже видны, чтобы их можно было вернуть.
    for (tree in trees) {
        if (result.none { it.parent == tree }) {
            result += FolderGroup(tree, emptyList(), treeExcluded = true)
        }
    }
    for (folder in folders) {
        if (folder in grouped) continue
        result += FolderGroup(null, listOf(FolderEntry(folder, counts[folder] ?: 0, isFolderExcluded(folder, excluded))), false)
    }
    return result.sortedBy { (it.parent ?: it.entries.first().folder).lowercase() }
}

/** Новый набор исключений после переключения всей группы [parent]. */
fun toggleFolderTree(excluded: Set<String>, parent: String, exclude: Boolean): Set<String> {
    // Отдельные записи внутри ветки больше не нужны в обоих случаях.
    val cleaned = excluded.filterNot { it == parent + FolderTreeSuffix || (!it.endsWith(FolderTreeSuffix) && it.startsWith(parent)) }.toSet()
    return if (exclude) cleaned + (parent + FolderTreeSuffix) else cleaned
}
