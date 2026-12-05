package com.offlineplayer.music.ui

import android.app.Application
import android.content.IntentSender
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.offlineplayer.music.data.AchievementStore
import com.offlineplayer.music.data.FavoritesStore
import com.offlineplayer.music.data.MusicRepository
import com.offlineplayer.music.data.PlayCountStore
import com.offlineplayer.music.data.FolderGroup
import com.offlineplayer.music.data.PlayHistoryStore
import com.offlineplayer.music.data.RecapTrack
import com.offlineplayer.music.data.YearRecap
import com.offlineplayer.music.data.YearStatsStore
import com.offlineplayer.music.data.buildYearRecap
import com.offlineplayer.music.data.groupFolders
import com.offlineplayer.music.data.isFolderExcluded
import com.offlineplayer.music.data.toggleFolderTree
import com.offlineplayer.music.data.Playlist
import com.offlineplayer.music.data.PlaylistStore
import com.offlineplayer.music.data.Profile
import com.offlineplayer.music.data.ProfileStore
import com.offlineplayer.music.data.Track
import com.offlineplayer.music.data.TrackDeleter
import com.offlineplayer.music.data.TrackEdit
import com.offlineplayer.music.data.PlaylistSort
import com.offlineplayer.music.data.ResumePoint
import com.offlineplayer.music.data.ResumeStore
import com.offlineplayer.music.data.SettingsStore
import com.offlineplayer.music.data.SortStore
import com.offlineplayer.music.data.TrackEditStore
import com.offlineplayer.music.data.TrackSort
import com.offlineplayer.music.playback.EqualizerEngine
import com.offlineplayer.music.playback.EqualizerState
import com.offlineplayer.music.playback.PlayerConnection
import com.offlineplayer.music.playback.QueueAddResult
import com.offlineplayer.music.playback.PlayerState
import com.offlineplayer.music.playback.QueueState
import com.offlineplayer.music.ui.profile.Achievement
import com.offlineplayer.music.ui.profile.ProfileDetails
import com.offlineplayer.music.ui.profile.buildProfileDetails
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.offlineplayer.music.data.UnknownTags
import androidx.annotation.StringRes
import com.offlineplayer.music.R
import com.offlineplayer.music.data.Recommender
import com.offlineplayer.music.data.RecResult

private const val MaxTagLength = 100

/** Сколько треков хранят папки «Недавно добавленные» и «Часто прослушиваемые». */
private const val FolderLimit = 100

/** Сколько миллисекунд трек должен играть, чтобы считаться прослушанным. */
private const val ListenThresholdMs = 10_000L

/**
 * Для коротких треков (голосовые сообщения и т.п.) порог ниже: достаточно проиграть половину,
 * иначе такой трек закончится раньше порога и никогда не попадёт в «Часто прослушиваемые».
 */
internal fun listenThresholdMs(durationMs: Long): Long =
    if (durationMs > 0L) minOf(ListenThresholdMs, maxOf(1_000L, durationMs / 2)) else ListenThresholdMs

/** Плейлист для показа на экране. */
data class PlaylistUi(
    val id: Long,
    val name: String,
    /** Сколько треков плейлиста сейчас есть на телефоне. */
    val trackCount: Int,
    /** Треки плейлиста в порядке добавления (при поиске фильтруются как библиотека). */
    val tracks: List<Track>,
    /** id всех существующих треков плейлиста (для отметок в диалогах). */
    val trackIds: Set<Long>,
    /** Трек, обложка которого служит обложкой плейлиста (первый существующий). */
    val coverTrackId: Long?
)

private const val MaxPlaylistNameLength = 40

data class LibraryUiState(
    val tracks: List<Track> = emptyList(),
    val totalCount: Int = 0,
    val hasQuery: Boolean = false,
    val isLoading: Boolean = false,
    val recent: List<Track> = emptyList(),
    val frequent: List<Track> = emptyList(),
    /** Трек, который играл последним (обложка папки «Часто прослушиваемые»). */
    val lastPlayed: Track? = null,
    /** Избранные треки (при поиске фильтруются так же, как библиотека). */
    val favorites: List<Track> = emptyList(),
    val favoriteIds: Set<Long> = emptySet(),
    val playlists: List<PlaylistUi> = emptyList(),
    /** Умные подборки (пусто при поиске). */
    val smartLists: List<SmartList> = emptyList(),
    /** Вся библиотека без учёта поиска (выбор треков для плейлиста). */
    val library: List<Track> = emptyList(),
    /** id треков, у которых данные изменены пользователем. */
    val editedIds: Set<Long> = emptySet()
)

/** Умная подборка: собирается автоматически из статистики и данных треков. */
data class SmartList(
    /** Отрицательный номер, чтобы не пересекаться с id обычных плейлистов. */
    val id: Long,
    @StringRes val title: Int,
    @StringRes val emptyText: Int,
    val tracks: List<Track>
)

const val SmartTopId = -1L
const val SmartForgottenId = -2L
const val SmartUnplayedId = -3L
const val SmartNewId = -4L
const val SmartShortId = -5L

private const val SmartLimit = 50
private const val NewDays = 30
private const val ShortTrackMs = 3 * 60_000L

/** Строит умные подборки. [recentPlayedIds] — id недавно прослушанных (из истории). */
internal fun buildSmartLists(
    all: List<Track>,
    counts: Map<Long, Int>,
    recentPlayedIds: Set<Long>,
    nowSec: Long
): List<SmartList> = listOf(
    SmartList(
        SmartTopId, R.string.smart_top, R.string.empty_frequent,
        all.filter { (counts[it.id] ?: 0) > 0 }
            .sortedByDescending { counts[it.id] ?: 0 }
            .take(SmartLimit)
    ),
    SmartList(
        SmartForgottenId, R.string.smart_forgotten, R.string.smart_forgotten_empty,
        all.filter { (counts[it.id] ?: 0) > 0 && it.id !in recentPlayedIds }
            .sortedBy { counts[it.id] ?: 0 }
            .take(SmartLimit)
    ),
    SmartList(
        SmartUnplayedId, R.string.smart_unplayed, R.string.smart_unplayed_empty,
        all.filter { (counts[it.id] ?: 0) == 0 }
            .sortedByDescending { it.dateAddedSec }
            .take(SmartLimit)
    ),
    SmartList(
        SmartNewId, R.string.smart_new, R.string.smart_new_empty,
        all.filter { nowSec - it.dateAddedSec <= NewDays * 86_400L }
            .sortedByDescending { it.dateAddedSec }
            .take(SmartLimit)
    ),
    SmartList(
        SmartShortId, R.string.smart_short, R.string.smart_short_empty,
        all.filter { it.durationMs in 1 until ShortTrackMs }
            .sortedBy { it.title.lowercase() }
            .take(SmartLimit)
    )
)

/** Настройки, которые меняют работу приложения. */
data class AppSettings(
    val resumePlayback: Boolean = true,
    val minDurationSec: Int = SettingsStore.DefaultMinDurationSec,
    val excludedFolders: Set<String> = emptySet(),
    val crossfadeSec: Int = 0,
    val normalizeVolume: Boolean = false,
    val shakeEnabled: Boolean = false,
    val shakeSensitivity: Int = 1,
    val coverColors: Boolean = true,
    val blurCover: Boolean = true,
    val autoPlayHeadphones: Boolean = false
)

/** Папка с музыкой в списке исключений: сколько в ней треков и исключена ли она. */

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = MusicRepository(application.applicationContext)
    private val playerConnection = PlayerConnection(application.applicationContext)
    private val playCountStore = PlayCountStore(application.applicationContext)
    private val playCounts = MutableStateFlow(playCountStore.loadAll())
    private val lastPlayedId = MutableStateFlow(playCountStore.lastPlayedId())
    private val favoritesStore = FavoritesStore(application.applicationContext)
    private val favoriteIds = MutableStateFlow(favoritesStore.loadAll())
    // Избранное можно изменить и из уведомления плеера: подхватываем такие изменения.
    private val stopObservingFavorites = favoritesStore.observe {
        favoriteIds.value = favoritesStore.loadAll()
    }
    private val playlistStore = PlaylistStore(application.applicationContext)
    private val playlists = MutableStateFlow(playlistStore.loadAll())
    private val sortStore = SortStore(application.applicationContext)
    private val trackSort = MutableStateFlow(sortStore.loadTrackSort())
    private val playlistSort = MutableStateFlow(sortStore.loadPlaylistSort())
    private val trackEditStore = TrackEditStore(application.applicationContext)
    private val trackEdits = MutableStateFlow(trackEditStore.loadAll())

    private val profileStore = ProfileStore(application.applicationContext)
    private val _profile = MutableStateFlow(profileStore.load())
    val profile: StateFlow<Profile> = _profile

    // История прослушиваний, общее число прослушиваний и полученные достижения профиля.
    private val playHistoryStore = PlayHistoryStore(application.applicationContext)
    private val playHistory = MutableStateFlow(playHistoryStore.loadAll())
    private val yearStatsStore = YearStatsStore(application.applicationContext)
    private val totalPlays = MutableStateFlow(playHistoryStore.totalPlays())
    private val achievementStore = AchievementStore(application.applicationContext)
    private val unlockedAchievements = MutableStateFlow(achievementStore.loadAll())

    private val settingsStore = SettingsStore(application.applicationContext)
    private val resumeStore = ResumeStore(application.applicationContext)
    private val resumeEnabled = MutableStateFlow(settingsStore.resumePlayback())
    private val minDurationSec = MutableStateFlow(settingsStore.minDurationSec())
    private val excludedFolders = MutableStateFlow(settingsStore.excludedFolders())
    private val crossfadeSec = MutableStateFlow(settingsStore.crossfadeSec())
    private val normalizeVolume = MutableStateFlow(settingsStore.normalizeVolume())
    private val coverColors = MutableStateFlow(settingsStore.coverColors())
    private val blurCover = MutableStateFlow(settingsStore.blurCover())
    private val autoPlayHeadphones = MutableStateFlow(settingsStore.autoPlayHeadphones())
    private val lookSettings = combine(coverColors, blurCover, autoPlayHeadphones) { c, b, a -> Triple(c, b, a) }
    private val shake = MutableStateFlow(settingsStore.shakeEnabled() to settingsStore.shakeSensitivity())

    // combine принимает не больше пяти потоков, поэтому звук и встряхивание собраны парами.
    private val soundSettings = combine(crossfadeSec, normalizeVolume, shake) { fade, normalize, sh ->
        Triple(fade, normalize, sh)
    }

    val settings: StateFlow<AppSettings> =
        combine(resumeEnabled, minDurationSec, excludedFolders, soundSettings, lookSettings) { resume, minSec, excluded, sound, look ->
            AppSettings(resume, minSec, excluded, sound.first, sound.second, sound.third.first, sound.third.second, look.first, look.second, look.third)
        }.stateIn(
            viewModelScope, SharingStarted.Eagerly,
            AppSettings(
                resumeEnabled.value, minDurationSec.value, excludedFolders.value, crossfadeSec.value,
                normalizeVolume.value, shake.value.first, shake.value.second, coverColors.value,
                blurCover.value, autoPlayHeadphones.value
            )
        )

    fun setBlurCover(enabled: Boolean) {
        settingsStore.setBlurCover(enabled)
        blurCover.value = enabled
    }

    fun setAutoPlayHeadphones(enabled: Boolean) {
        settingsStore.setAutoPlayHeadphones(enabled)
        autoPlayHeadphones.value = enabled
    }

    fun setCoverColors(enabled: Boolean) {
        settingsStore.setCoverColors(enabled)
        coverColors.value = enabled
    }

    fun setShakeEnabled(enabled: Boolean) {
        settingsStore.setShakeEnabled(enabled)
        shake.value = enabled to shake.value.second
        com.offlineplayer.music.playback.ShakeToSkip.refresh()
    }

    fun setShakeSensitivity(level: Int) {
        settingsStore.setShakeSensitivity(level)
        shake.value = shake.value.first to level
    }

    /** Плавные переходы между треками; сервис читает настройку сам, здесь — только сохранение. */
    fun setCrossfadeSec(seconds: Int) {
        settingsStore.setCrossfadeSec(seconds)
        crossfadeSec.value = seconds
    }

    fun setNormalizeVolume(enabled: Boolean) {
        settingsStore.setNormalizeVolume(enabled)
        normalizeVolume.value = enabled
        // Сервис в том же процессе: применяем сразу, если он запущен.
        com.offlineplayer.music.playback.SmoothTransitions.refresh()
    }

    private val allTracks = MutableStateFlow<List<Track>>(emptyList())
    private val query = MutableStateFlow("")
    private val isLoading = MutableStateFlow(false)
    private var loadJob: Job? = null

    // Треки с учётом правок пользователя: всё приложение работает с этим списком.
    // MediaStore отдаёт треки по названию, поэтому после правки порядок пересчитываем.
    private val displayTracks = combine(allTracks, trackEdits, excludedFolders) { all, edits, excluded ->
        visibleTracks(all, edits, excluded)
    }

    private fun visibleTracks(
        all: List<Track>,
        edits: Map<Long, TrackEdit>,
        excluded: Set<String>
    ): List<Track> {
        val shown = if (excluded.isEmpty()) all else all.filter { !isFolderExcluded(it.folder, excluded) }
        return if (edits.isEmpty()) {
            shown
        } else {
            shown.map { track ->
                edits[track.id]?.let { track.copy(title = it.title, artist = it.artist, album = it.album) }
                    ?: track
            }.sortedBy { it.title.lowercase() }
        }
    }

    /** Папки, в которых нашлась музыка (в том числе исключённые), для окна исключений. */
    val libraryFolders: StateFlow<List<FolderGroup>> =
        combine(allTracks, excludedFolders) { all, excluded ->
            groupFolders(all.groupingBy { it.folder }.eachCount(), excluded)
        }.flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Плеер хранит название из момента постановки в очередь, поэтому подставляем правки сами.
    val playerState: StateFlow<PlayerState> =
        combine(playerConnection.state, trackEdits) { state, edits ->
            val edit = state.mediaId?.toLongOrNull()?.let { edits[it] }
            if (edit == null) state else state.copy(title = edit.title, artist = edit.artist, album = edit.album)
        }.stateIn(viewModelScope, SharingStarted.Eagerly, playerConnection.state.value)

    val queueState: StateFlow<QueueState> =
        combine(playerConnection.queue, trackEdits) { queue, edits ->
            if (edits.isEmpty()) {
                queue
            } else {
                queue.copy(items = queue.items.map { item ->
                    val edit = item.mediaId.toLongOrNull()?.let { edits[it] }
                    if (edit == null) item else item.copy(title = edit.title, artist = edit.artist)
                })
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, playerConnection.queue.value)

    private class Extras(
        val counts: Map<Long, Int>,
        val lastId: Long?,
        val favIds: Set<Long>,
        val playlists: List<Playlist>,
        val editedIds: Set<Long>
    )

    // Статистика, избранное, плейлисты и правки собраны в один поток: combine принимает не больше пяти потоков.
    private val extras = combine(
        playCounts, lastPlayedId, favoriteIds, playlists, trackEdits
    ) { counts, lastId, favIds, lists, edits ->
        Extras(counts, lastId, favIds, lists, edits.keys)
    }

    // Выбранные способы сортировки (треки, плейлисты) одним потоком: у combine ограничено число потоков.
    private val sorts = combine(trackSort, playlistSort) { tracks, lists -> tracks to lists }

    val trackSortState: StateFlow<TrackSort> = trackSort
    val playlistSortState: StateFlow<PlaylistSort> = playlistSort

    fun setTrackSort(sort: TrackSort) {
        trackSort.value = sort
        sortStore.saveTrackSort(sort)
    }

    fun setPlaylistSort(sort: PlaylistSort) {
        playlistSort.value = sort
        sortStore.savePlaylistSort(sort)
    }

    val uiState: StateFlow<LibraryUiState> =
        combine(displayTracks, query, isLoading, extras, sorts) { all, q, loading, extra, sortPair ->
            val (tracksOrder, playlistsOrder) = sortPair
            val counts = extra.counts
            val lastId = extra.lastId
            val favIds = extra.favIds
            val trimmed = q.trim()
            val byId = all.associateBy { it.id }
            val filtered = if (trimmed.isEmpty()) all else all.filter { it.matches(trimmed) }
            val shown = when (tracksOrder) {
                TrackSort.Alphabet -> filtered.sortedBy { it.title.lowercase() }
                TrackSort.Size -> filtered.sortedWith(
                    compareByDescending<Track> { it.sizeBytes }.thenBy { it.title.lowercase() }
                )
                TrackSort.DateAdded -> filtered.sortedWith(
                    compareByDescending<Track> { it.dateAddedSec }.thenBy { it.title.lowercase() }
                )
            }
            // Папки показываем только когда поиск пуст.
            val browsing = trimmed.isEmpty()
            LibraryUiState(
                tracks = shown,
                totalCount = all.size,
                hasQuery = trimmed.isNotEmpty(),
                isLoading = loading,
                recent = if (browsing) {
                    all.sortedByDescending { it.dateAddedSec }.take(FolderLimit)
                } else emptyList(),
                frequent = if (browsing) {
                    all.filter { (counts[it.id] ?: 0) > 0 }
                        .sortedByDescending { counts[it.id] ?: 0 }
                        .take(FolderLimit)
                } else emptyList(),
                lastPlayed = lastId?.let { id -> all.firstOrNull { it.id == id } },
                favorites = shown.filter { it.id in favIds },
                favoriteIds = favIds,
                playlists = extra.playlists.map { playlist ->
                    val existing = playlist.trackIds.mapNotNull { byId[it] }
                    PlaylistUi(
                        id = playlist.id,
                        name = playlist.name,
                        trackCount = existing.size,
                        tracks = if (trimmed.isEmpty()) existing else existing.filter { it.matches(trimmed) },
                        trackIds = existing.mapTo(HashSet()) { it.id },
                        coverTrackId = existing.firstOrNull()?.id
                    )
                }.let { lists ->
                    if (playlistsOrder == PlaylistSort.Name) lists.sortedBy { it.name.lowercase() } else lists
                },
                smartLists = if (browsing) {
                    buildSmartLists(
                        all, counts,
                        playHistoryStore.loadAll().mapTo(HashSet()) { it.trackId },
                        System.currentTimeMillis() / 1000
                    ).filter { it.tracks.isNotEmpty() }
                } else emptyList(),
                library = all,
                editedIds = extra.editedIds
            )
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUiState())

    // Данные экрана профиля: статистика, топ-5, любимые исполнитель и альбом, история, достижения.
    val profileDetails: StateFlow<ProfileDetails> =
        combine(uiState, playCounts, totalPlays, playHistory, unlockedAchievements) { ui, counts, total, history, unlocked ->
            buildProfileDetails(
                library = ui.library,
                counts = counts,
                totalPlays = total,
                favoriteCount = ui.favoriteIds.size,
                playlistCount = ui.playlists.size,
                history = history,
                unlocked = unlocked
            )
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileDetails())

    init {
        // Достижение отмечается полученным, когда выполнено условие, и остаётся полученным навсегда,
        // даже если число потом уменьшится (например, плейлист удалили).
        viewModelScope.launch {
            profileDetails
                .map { it.stats }
                .distinctUntilChanged()
                .collect { stats ->
                    val reached = Achievement.entries
                        .filter { it.isReached(stats) && it.id !in unlockedAchievements.value }
                        .map { it.id }
                    if (reached.isNotEmpty()) {
                        unlockedAchievements.value =
                            achievementStore.unlock(reached, System.currentTimeMillis())
                    }
                }
        }
    }

    init {
        // Прослушивание засчитывается, когда трек непрерывно играет ListenThresholdMs.
        // Пауза до этого момента сбрасывает отсчёт; один и тот же трек за раз считается один раз.
        viewModelScope.launch {
            var currentId: String? = null
            var counted = false
            playerState
                .map { it.mediaId to it.isPlaying }
                .distinctUntilChanged()
                .collectLatest { (mediaId, playing) ->
                    if (mediaId != currentId) {
                        currentId = mediaId
                        counted = false
                    }
                    val trackId = mediaId?.toLongOrNull()
                    // Обложка папки «Часто прослушиваемые» меняется, как только трек заиграл.
                    if (trackId != null && playing && lastPlayedId.value != trackId) {
                        playCountStore.setLastPlayed(trackId)
                        lastPlayedId.value = trackId
                    }
                    if (trackId != null && playing && !counted) {
                        delay(listenThresholdMs(playerState.value.durationMs))
                        counted = true
                        playCountStore.increment(trackId)
                        playCounts.value = playCountStore.loadAll()
                        // Та же засчитанная запись идёт в историю и в общее число для профиля.
                        playHistoryStore.recordPlay(trackId, System.currentTimeMillis())
                        yearStatsStore.record(trackId, System.currentTimeMillis())
                        playHistory.value = playHistoryStore.loadAll()
                        totalPlays.value = playHistoryStore.totalPlays()
                    }
                }
        }
    }

    init {
        // Место остановки обновляется при каждой паузе, запуске и смене трека.
        viewModelScope.launch {
            playerState
                .map { it.mediaId to it.isPlaying }
                .distinctUntilChanged()
                .collect { (mediaId, _) -> if (mediaId != null) saveResumePoint() }
        }
    }

    /** Сохраняет имя, имя пользователя и статус профиля. */
    fun saveProfile(name: String, username: String, status: String) {
        _profile.value = profileStore.save(name, username, status)
    }

    /** Ставит выбранную картинку аватаром; если прочитать её не вышло, вызывается [onFailed]. */
    fun setAvatar(uri: Uri, onFailed: () -> Unit) {
        viewModelScope.launch {
            val updated = withContext(Dispatchers.IO) { profileStore.saveAvatarFrom(uri) }
            if (updated != null) _profile.value = updated else onFailed()
        }
    }

    fun removeAvatar() {
        viewModelScope.launch {
            _profile.value = withContext(Dispatchers.IO) { profileStore.removeAvatar() }
        }
    }

    /** Добавляет трек в избранное или убирает из него. */
    fun toggleFavorite(trackId: Long) {
        favoriteIds.value = favoritesStore.setFavorite(trackId, trackId !in favoriteIds.value)
    }

    private fun updatePlaylists(transform: (List<Playlist>) -> List<Playlist>) {
        val updated = transform(playlists.value)
        playlistStore.saveAll(updated)
        playlists.value = updated
    }

    private fun cleanName(name: String): String = name.trim().take(MaxPlaylistNameLength)

    /** Создаёт плейлист (с первым треком, если он задан) и возвращает его id; пустое имя не принимается. */
    fun createPlaylist(name: String, firstTrackId: Long? = null): Long? {
        val clean = cleanName(name)
        if (clean.isEmpty()) return null
        val id = maxOf(System.currentTimeMillis(), (playlists.value.maxOfOrNull { it.id } ?: 0L) + 1)
        updatePlaylists { it + Playlist(id, clean, listOfNotNull(firstTrackId)) }
        return id
    }

    fun renamePlaylist(playlistId: Long, name: String) {
        val clean = cleanName(name)
        if (clean.isEmpty()) return
        updatePlaylists { list -> list.map { if (it.id == playlistId) it.copy(name = clean) else it } }
    }

    fun deletePlaylist(playlistId: Long) {
        updatePlaylists { list -> list.filterNot { it.id == playlistId } }
    }

    /** Добавляет трек в плейлист, а если он там уже есть, убирает. */
    fun togglePlaylistTrack(playlistId: Long, trackId: Long) {
        updatePlaylists { list ->
            list.map { playlist ->
                when {
                    playlist.id != playlistId -> playlist
                    trackId in playlist.trackIds ->
                        playlist.copy(trackIds = playlist.trackIds - trackId)
                    else -> playlist.copy(trackIds = playlist.trackIds + trackId)
                }
            }
        }
    }

    /** Подтверждённый выбор треков: оставшиеся сохраняют порядок, новые добавляются в конец. */
    fun setPlaylistTracks(playlistId: Long, selected: Set<Long>) {
        updatePlaylists { list ->
            list.map { playlist ->
                if (playlist.id != playlistId) {
                    playlist
                } else {
                    val kept = playlist.trackIds.filter { it in selected }
                    playlist.copy(trackIds = kept + selected.filter { it !in kept })
                }
            }
        }
    }

    fun removeFromPlaylist(playlistId: Long, trackId: Long) {
        updatePlaylists { list ->
            list.map { if (it.id == playlistId) it.copy(trackIds = it.trackIds - trackId) else it }
        }
    }

    private fun updateEdits(transform: (Map<Long, TrackEdit>) -> Map<Long, TrackEdit>) {
        val updated = transform(trackEdits.value)
        trackEditStore.saveAll(updated)
        trackEdits.value = updated
    }

    /** Сохраняет свои название, исполнителя и альбом трека. Пустое название не принимается. */
    fun saveTrackEdit(trackId: Long, title: String, artist: String, album: String) {
        val cleanTitle = title.trim().take(MaxTagLength)
        if (cleanTitle.isEmpty()) return
        val edit = TrackEdit(
            title = cleanTitle,
            artist = artist.trim().take(MaxTagLength).ifEmpty { UnknownTags.artist(getApplication()) },
            album = album.trim().take(MaxTagLength).ifEmpty { UnknownTags.album(getApplication()) }
        )
        updateEdits { it + (trackId to edit) }
    }

    /** Возвращает трек к данным из файла. */
    fun resetTrackEdit(trackId: Long) {
        updateEdits { it - trackId }
    }

    /** Запрос подтверждения у системы перед удалением файла. */
    class DeleteRequest(
        val track: Track,
        val intentSender: IntentSender,
        val deleteAfterConsent: Boolean
    )

    /**
     * Удаляет файл трека с телефона. Если Android просит подтверждение, вызывается [onNeedsConsent]
     * (окно нужно показать пользователю); если удалить не вышло, вызывается [onFailed].
     */
    fun deleteTrack(track: Track, onNeedsConsent: (DeleteRequest) -> Unit, onFailed: () -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                TrackDeleter.delete(getApplication<Application>(), track.uri)
            }
            when (result) {
                is TrackDeleter.Result.Deleted -> forgetTrack(track.id)
                is TrackDeleter.Result.Failed -> onFailed()
                is TrackDeleter.Result.NeedsConsent ->
                    onNeedsConsent(DeleteRequest(track, result.intentSender, result.deleteAfterConsent))
            }
        }
    }

    /** Вызывается, когда пользователь нажал «Разрешить» в системном окне удаления. */
    fun finishDeleteAfterConsent(request: DeleteRequest, onFailed: () -> Unit) {
        if (!request.deleteAfterConsent) {
            // Android 11+: файл уже удалён системой.
            forgetTrack(request.track.id)
            return
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                TrackDeleter.delete(getApplication<Application>(), request.track.uri)
            }
            if (result is TrackDeleter.Result.Deleted) forgetTrack(request.track.id) else onFailed()
        }
    }

    /** Убирает удалённый трек отовсюду: из списка, очереди, избранного, плейлистов, статистики и правок. */
    private fun forgetTrack(trackId: Long) {
        allTracks.value = allTracks.value.filterNot { it.id == trackId }

        playerConnection.removeFromQueue(trackId.toString())

        if (trackId in favoriteIds.value) {
            favoriteIds.value = favoritesStore.setFavorite(trackId, false)
        }
        if (playlists.value.any { trackId in it.trackIds }) {
            updatePlaylists { list ->
                list.map { if (trackId in it.trackIds) it.copy(trackIds = it.trackIds - trackId) else it }
            }
        }
        playCountStore.forget(trackId)
        playCounts.value = playCountStore.loadAll()
        playHistoryStore.forgetTrack(trackId)
        playHistory.value = playHistoryStore.loadAll()
        lastPlayedId.value = playCountStore.lastPlayedId()

        if (trackId in trackEdits.value) resetTrackEdit(trackId)

        // Сверяемся с MediaStore: библиотека должна совпадать с тем, что реально на телефоне.
        loadTracks()
    }

    fun onQueryChange(newQuery: String) {
        query.value = newQuery
    }

    // Признаки готовности для заставки: связь с плеером и первая загрузка библиотеки.
    val playerReady: StateFlow<Boolean> = playerConnection.connectionReady

    private val firstLoadDone = MutableStateFlow(false)
    val libraryLoaded: StateFlow<Boolean> = firstLoadDone

    private var resumeTried = false

    /**
     * Один раз после первой загрузки возвращает плеер на место остановки (без запуска музыки).
     * Если плеер уже что-то играет (приложение открыли заново), ничего не трогает.
     */
    private fun restoreResumePoint() {
        if (resumeTried) return
        resumeTried = true
        if (!resumeEnabled.value) return
        val point = resumeStore.load() ?: return
        viewModelScope.launch {
            playerConnection.connectionReady.first { it }
            if (playerConnection.queue.value.items.isNotEmpty()) return@launch
            val byId = visibleTracks(allTracks.value, trackEdits.value, excludedFolders.value)
                .associateBy { it.id }
            val tracks = point.trackIds.mapNotNull { byId[it] }
            val index = tracks.indexOfFirst { it.id == point.trackIds[point.index] }
            if (index >= 0) playerConnection.restoreTracks(tracks, index, point.positionMs)
        }
    }

    /** Запоминает очередь, трек и позицию, если включено «Продолжать с места остановки». */
    fun saveResumePoint() {
        if (!resumeEnabled.value) return
        val queue = playerConnection.queue.value
        if (queue.items.isEmpty() || queue.currentIndex !in queue.items.indices) return
        val ids = queue.items.mapNotNull { it.mediaId.toLongOrNull() }
        if (ids.size != queue.items.size) return
        resumeStore.save(ResumePoint(ids, queue.currentIndex, playerConnection.positionMs()))
    }

    fun setResumePlayback(enabled: Boolean) {
        settingsStore.setResumePlayback(enabled)
        resumeEnabled.value = enabled
        if (enabled) saveResumePoint() else resumeStore.clear()
    }

    /** Скрывает треки короче [seconds] секунд и сразу перечитывает библиотеку. */
    fun setMinDurationSec(seconds: Int) {
        if (seconds == minDurationSec.value) return
        settingsStore.setMinDurationSec(seconds)
        minDurationSec.value = seconds
        loadJob?.cancel()
        loadTracks()
    }

    /** Исключает или возвращает всю группу подпапок (вместе с будущими). */
    fun setFolderTreeExcluded(parent: String, excluded: Boolean) {
        val updated = toggleFolderTree(excludedFolders.value, parent, excluded)
        settingsStore.setExcludedFolders(updated)
        excludedFolders.value = updated
    }

    fun setFolderExcluded(folder: String, excluded: Boolean) {
        val updated = if (excluded) excludedFolders.value + folder else excludedFolders.value - folder
        settingsStore.setExcludedFolders(updated)
        excludedFolders.value = updated
    }

    /** Стирает статистику прослушиваний, историю и достижения. Избранное и плейлисты остаются. */
    /** «Итоги года» по библиотеке (с учётом правок названий). Считается в фоне. */
    suspend fun yearRecap(year: Int = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)): YearRecap =
        withContext(Dispatchers.Default) {
            val byId = visibleTracks(allTracks.value, trackEdits.value, emptySet()).associateBy { it.id }
            buildYearRecap(yearStatsStore.load(year)) { id ->
                byId[id]?.let { RecapTrack(it.id, it.title, it.artist, it.album, it.durationMs) }
            }
        }

    /**
     * Основа для рекомендаций: любимые исполнители (по прослушиваниям, затем по избранному
     * и числу треков) и ключи всех треков на телефоне, чтобы не советовать то, что уже есть.
     */
    suspend fun recommendations(force: Boolean): RecResult {
        val (seeds, owned) = withContext(Dispatchers.Default) {
            val tracks = visibleTracks(allTracks.value, trackEdits.value, emptySet())
            val counts = playCounts.value
            val favs = favoriteIds.value
            val score = HashMap<String, Double>()
            tracks.forEach { t ->
                if (UnknownTags.isArtist(t.artist) || t.artist.isBlank()) return@forEach
                val s = (counts[t.id] ?: 0) * 3.0 + (if (t.id in favs) 5.0 else 0.0)
                if (s > 0) score[t.artist] = (score[t.artist] ?: 0.0) + s
            }
            val seeds = score.entries.sortedByDescending { it.value }.take(4).map { it.key }
            seeds to tracks.mapTo(HashSet()) { Recommender.recKey(it.title, it.artist) }
        }
        return Recommender.load(getApplication(), seeds, owned, force)
    }

    /** Перед превью рекомендации основная музыка встаёт на паузу. */
    fun pauseForPreview() {
        if (playerState.value.isPlaying) playerConnection.togglePlayPause()
    }

    fun clearStatistics() {
        yearStatsStore.clearAll()
        playCountStore.clearAll()
        playCounts.value = emptyMap()
        lastPlayedId.value = null
        playHistoryStore.clearAll()
        playHistory.value = emptyList()
        totalPlays.value = 0
        achievementStore.clearAll()
        unlockedAchievements.value = emptyMap()
    }

    private var libraryLanguage: String? = null

    /** Язык интерфейса сменился: подписи «Неизвестный исполнитель» и т. п. перечитываются. */
    fun onLanguageChanged(language: String) {
        val previous = libraryLanguage
        libraryLanguage = language
        if (previous != null && previous != language && firstLoadDone.value) {
            _profile.value = profileStore.load()
            loadTracks()
        }
    }

    /** Читает библиотеку заново. Повторный вызов во время загрузки игнорируется. */
    fun loadTracks() {
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            isLoading.value = true
            try {
                allTracks.value = repository.loadTracks(minDurationSec.value * 1000L)
                restoreResumePoint()
            } finally {
                isLoading.value = false
                firstLoadDone.value = true
            }
        }
    }

    /** Играет выбранный трек; очередью становится список, который сейчас на экране. */
    fun playTrack(track: Track) {
        val list = uiState.value.tracks
        val index = list.indexOfFirst { it.id == track.id }
        if (index >= 0) playerConnection.playTracks(list, index)
    }

    /** Играет [track]; очередью становится [list] (например, содержимое открытой папки). */
    fun playTrackFrom(list: List<Track>, track: Track) {
        val index = list.indexOfFirst { it.id == track.id }
        if (index >= 0) playerConnection.playTracks(list, index)
    }

    // Эквалайзер: состояние общее с сервисом воспроизведения (он подключает эффект к плееру).
    val equalizerState: StateFlow<EqualizerState> = EqualizerEngine.state

    init {
        EqualizerEngine.init(application)
    }

    fun setEqualizerEnabled(enabled: Boolean) = EqualizerEngine.setEnabled(enabled)

    fun selectEqualizerPreset(index: Int) = EqualizerEngine.selectPreset(index)

    fun setEqualizerBand(band: Int, levelMb: Int) = EqualizerEngine.setBandLevel(band, levelMb)

    fun commitEqualizer() = EqualizerEngine.commit()

    fun setEqualizerBass(v: Int) = EqualizerEngine.setBass(v)

    fun setEqualizerVirtualizer(v: Int) = EqualizerEngine.setVirtualizer(v)

    fun setEqualizerLoudness(v: Int) = EqualizerEngine.setLoudness(v)

    fun resetEqualizer() = EqualizerEngine.reset()

    private val skipSilence = MutableStateFlow(settingsStore.skipSilence())
    val skipSilenceState: StateFlow<Boolean> = skipSilence

    fun setPlaybackSpeed(speed: Float) = playerConnection.setSpeed(speed)

    fun setSkipSilence(enabled: Boolean) {
        settingsStore.setSkipSilence(enabled)
        skipSilence.value = enabled
        playerConnection.setSkipSilence(enabled)
    }

    fun playNext(track: Track): QueueAddResult = playerConnection.playNext(track)

    fun addToQueue(track: Track): QueueAddResult = playerConnection.addToQueue(track)

    fun togglePlayPause() = playerConnection.togglePlayPause()

    fun skipNext() = playerConnection.skipNext()

    fun skipPrevious() = playerConnection.skipPrevious()

    fun seekTo(positionMs: Long) = playerConnection.seekTo(positionMs)

    fun positionMs(): Long = playerConnection.positionMs()

    fun toggleShuffle() = playerConnection.toggleShuffle()

    fun cycleRepeat() = playerConnection.cycleRepeat()

    fun playQueueItem(index: Int) = playerConnection.playQueueItem(index)

    override fun onCleared() {
        stopObservingFavorites()
        playerConnection.release()
        super.onCleared()
    }
}
