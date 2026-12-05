package com.offlineplayer.music.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment.Companion.CenterStart
import com.offlineplayer.music.ui.components.InfoIcon
import com.offlineplayer.music.ui.components.MenuIcon
import com.offlineplayer.music.ui.components.EqualizerIcon
import com.offlineplayer.music.ui.components.SleepIcon
import com.offlineplayer.music.ui.screens.SleepDialog
import com.offlineplayer.music.ui.screens.SettingsScreen
import com.offlineplayer.music.ui.util.formatDuration
import com.offlineplayer.music.playback.QueueAddResult
import com.offlineplayer.music.playback.SleepTimer
import com.offlineplayer.music.ui.components.PencilIcon
import com.offlineplayer.music.ui.components.SettingsIcon
import com.offlineplayer.music.ui.components.StatsIcon
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import com.offlineplayer.music.ui.theme.BlockShape
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.offlineplayer.music.data.Track
import com.offlineplayer.music.data.TrackSort
import com.offlineplayer.music.ui.components.SortMenuButton
import com.offlineplayer.music.ui.components.LibraryFolder
import com.offlineplayer.music.ui.components.SelectionBar
import com.offlineplayer.music.ui.components.TrackSelection
import com.offlineplayer.music.ui.util.shareTracks
import com.offlineplayer.music.ui.components.MusicSection
import com.offlineplayer.music.ui.components.MusicSectionChips
import com.offlineplayer.music.ui.components.groupByAlbum
import com.offlineplayer.music.ui.components.groupByArtist
import com.offlineplayer.music.ui.screens.GroupsScreen
import com.offlineplayer.music.ui.screens.YearRecapScreen
import com.offlineplayer.music.ui.components.RecapIcon
import com.offlineplayer.music.ui.components.AddToPlaylistDialog
import com.offlineplayer.music.ui.components.MiniPlayer
import com.offlineplayer.music.ui.components.PickTracksDialog
import com.offlineplayer.music.ui.components.PlaylistConfirmDialog
import com.offlineplayer.music.ui.components.PlaylistNameDialog
import com.offlineplayer.music.ui.components.SearchField
import com.offlineplayer.music.ui.components.SearchIcon
import com.offlineplayer.music.ui.components.SectionTitle
import com.offlineplayer.music.ui.components.TrackEditSheet
import com.offlineplayer.music.ui.components.FavoriteTabIcon
import com.offlineplayer.music.ui.components.MusicTabIcon
import com.offlineplayer.music.ui.components.PlaylistTabIcon
import com.offlineplayer.music.ui.components.UserIcon
import com.offlineplayer.music.ui.components.appBackground
import com.offlineplayer.music.ui.profile.ProfileSidePanel
import com.offlineplayer.music.ui.screens.EqualizerScreen
import com.offlineplayer.music.ui.screens.FolderScreen
import com.offlineplayer.music.ui.screens.HeaderPillButton
import com.offlineplayer.music.ui.screens.LibraryScreen
import com.offlineplayer.music.ui.screens.NowPlayingScreen
import com.offlineplayer.music.ui.screens.PermissionScreen
import com.offlineplayer.music.ui.screens.PlaylistsScreen
import com.offlineplayer.music.ui.screens.ProfileScreen
import com.offlineplayer.music.ui.theme.Accent
import com.offlineplayer.music.ui.theme.Background
import com.offlineplayer.music.ui.theme.CardColor
import com.offlineplayer.music.ui.theme.SecondaryText
import androidx.annotation.StringRes
import com.offlineplayer.music.R
import androidx.compose.ui.res.stringResource
import com.offlineplayer.music.ui.components.GroupLabels
import androidx.compose.material3.NavigationBarItemDefaults
import com.offlineplayer.music.ui.components.LineDiscoverIcon
import com.offlineplayer.music.ui.screens.RecommendationsScreen

/** Длительность анимации перехода между вкладками. */
private const val TabAnimationMs = 300

/** Размер круглых кнопок шапки (меню, лупа, карандаш). */
private val HeaderButtonSize = 46.dp

private data class Tab(@StringRes val title: Int, val icon: String)

/** Для чего открыто окно с названием плейлиста. */
private sealed interface PlaylistNameTarget {
    /** Новый плейлист; [firstTrackId] сразу попадёт в него (создание из меню трека). */
    data class Create(val firstTrackId: Long?) : PlaylistNameTarget
    data class Rename(val playlist: PlaylistUi) : PlaylistNameTarget
}

private val tabs = listOf(
    Tab(R.string.tab_music, "♫"),
    Tab(R.string.tab_playlists, "☷"),
    Tab(R.string.tab_favorites, "\u2665\uFE0E"),
    Tab(R.string.tab_profile, "")
)

/** Номер вкладки «Профиль» (последняя). */
private const val ProfileTab = 3

@Composable
fun MusicPlayerApp(viewModel: MainViewModel = viewModel()) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val queueState by viewModel.queueState.collectAsStateWithLifecycle()
    val equalizerState by viewModel.equalizerState.collectAsStateWithLifecycle()

    var showPlayer by rememberSaveable { mutableStateOf(false) }
    var showEqualizer by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showRecap by rememberSaveable { mutableStateOf(false) }
    var showRecs by rememberSaveable { mutableStateOf(false) }
    val appSettings by viewModel.settings.collectAsStateWithLifecycle()

    // Сменили язык: подписи для файлов без тегов перечитываются на новом языке.
    val uiLanguage = androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language
    LaunchedEffect(uiLanguage) { viewModel.onLanguageChanged(uiLanguage) }
    val libraryFolders by viewModel.libraryFolders.collectAsStateWithLifecycle()
    var openFolder by rememberSaveable { mutableStateOf<LibraryFolder?>(null) }
    var musicSection by rememberSaveable { mutableStateOf(MusicSection.Tracks) }
    var openGroupKey by rememberSaveable { mutableStateOf<String?>(null) }
    var openPlaylistId by rememberSaveable { mutableStateOf<Long?>(null) }
    var openSmartId by rememberSaveable { mutableStateOf<Long?>(null) }
    // Трек, для которого выбирают плейлист («Добавить в плейлист»).
    var trackForPlaylist by remember { mutableStateOf<Long?>(null) }
    var nameDialog by remember { mutableStateOf<PlaylistNameTarget?>(null) }
    var deleteTarget by remember { mutableStateOf<PlaylistUi?>(null) }
    var pickingTracks by remember { mutableStateOf(false) }
    // Трек, который правят, и трек, который собираются удалить с телефона.
    var editTarget by remember { mutableStateOf<Track?>(null) }
    var deleteTrackTarget by remember { mutableStateOf<Track?>(null) }
    // Вкладки листаются пальцем и переключаются нажатием на значок внизу; обе дороги ведут
    // в один pagerState, поэтому подсветка значка и заголовок всегда совпадают с экраном.
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val selectedTab = pagerState.currentPage
    val tabScope = rememberCoroutineScope()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val profileDetails by viewModel.profileDetails.collectAsStateWithLifecycle()
    val trackSort by viewModel.trackSortState.collectAsStateWithLifecycle()
    val playlistSort by viewModel.playlistSortState.collectAsStateWithLifecycle()
    var profileMenuOpen by rememberSaveable { mutableStateOf(false) }
    // Боковая панель с разделами и окно «О приложении».
    var drawerOpen by rememberSaveable { mutableStateOf(false) }
    var aboutOpen by rememberSaveable { mutableStateOf(false) }
    var sleepOpen by rememberSaveable { mutableStateOf(false) }
    val sleepState by SleepTimer.state.collectAsStateWithLifecycle()

    // «Играть следующим» и «Добавить в очередь» из меню трека; короткое подтверждение тостом.
    val queueResultToast: (QueueAddResult) -> Unit = { result ->
        when (result) {
            QueueAddResult.PlayNext ->
                Toast.makeText(context, context.getString(R.string.toast_play_next), Toast.LENGTH_SHORT).show()
            QueueAddResult.Added ->
                Toast.makeText(context, context.getString(R.string.toast_added_queue), Toast.LENGTH_SHORT).show()
            QueueAddResult.Started -> Unit
        }
    }
    val playNextAction: (Track) -> Unit = { queueResultToast(viewModel.playNext(it)) }
    val addToQueueAction: (Track) -> Unit = { queueResultToast(viewModel.addToQueue(it)) }
    val skipSilence by viewModel.skipSilenceState.collectAsStateWithLifecycle()
    var searchText by remember { mutableStateOf("") }
    var searchOpen by rememberSaveable { mutableStateOf(searchText.isNotEmpty()) }
    val focusManager = LocalFocusManager.current
    // Сворачивает поле поиска и сбрасывает запрос: библиотека снова показывает все треки.
    val closeSearch: () -> Unit = {
        focusManager.clearFocus()
        searchOpen = false
        searchText = ""
        viewModel.onQueryChange("")
    }
    var hasPermission by remember { mutableStateOf(hasAudioPermission(context)) }
    var askedForNotifications by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (granted) viewModel.loadTracks()
    }

    // Запуск трека, который ждёт ответа на запрос разрешения уведомлений.
    var pendingStart by remember { mutableStateOf<(() -> Unit)?>(null) }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        // Музыка играет и без уведомления, поэтому результат не важен:
        // главное, что пользователь ответил, и можно начинать воспроизведение.
        pendingStart?.invoke()
        pendingStart = null
    }

    // При каждом возвращении в приложение: перепроверяем доступ и обновляем библиотеку.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasPermission = hasAudioPermission(context)
        if (hasPermission) viewModel.loadTracks()
    }

    // Первый запуск: сразу просим доступ к музыке.
    LaunchedEffect(Unit) {
        if (!hasAudioPermission(context)) permissionLauncher.launch(AudioPermission)
    }

    // Android 13+: без этого разрешения уведомление с кнопками не покажется.
    // Если запрос нужен, музыка стартует только после ответа на него, иначе сразу.
    val startAfterNotificationPrompt: (() -> Unit) -> Unit = { start ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !askedForNotifications &&
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            askedForNotifications = true
            pendingStart = start
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            start()
        }
    }

    // Удаление файла: Android 11+ и 10 просят подтверждение в системном окне,
    // Android 9 и старше сначала нужно разрешение на запись.
    var pendingDelete by remember { mutableStateOf<MainViewModel.DeleteRequest?>(null) }
    var pendingWriteDelete by remember { mutableStateOf<Track?>(null) }

    val showDeleteFailed: () -> Unit = {
        Toast.makeText(context, context.getString(R.string.toast_delete_failed), Toast.LENGTH_SHORT).show()
    }

    val consentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val request = pendingDelete
        pendingDelete = null
        if (request != null && result.resultCode == Activity.RESULT_OK) {
            viewModel.finishDeleteAfterConsent(request, showDeleteFailed)
        }
    }

    val startDelete: (Track) -> Unit = { track ->
        viewModel.deleteTrack(
            track,
            onNeedsConsent = { request ->
                pendingDelete = request
                consentLauncher.launch(IntentSenderRequest.Builder(request.intentSender).build())
            },
            onFailed = showDeleteFailed
        )
    }

    val writePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val track = pendingWriteDelete
        pendingWriteDelete = null
        if (track != null) {
            if (granted) startDelete(track) else showDeleteFailed()
        }
    }

    val requestDelete: (Track) -> Unit = { track ->
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingWriteDelete = track
            writePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            startDelete(track)
        }
    }

    val onTrackClick: (Track) -> Unit = { track ->
        startAfterNotificationPrompt { viewModel.playTrack(track) }
    }

    val playerVisible = showPlayer && playerState.mediaId != null

    // Кнопка «Назад» закрывает экран плеера, а не приложение.
    BackHandler(enabled = playerVisible) { showPlayer = false }

    // Если открыта папка, «Назад» возвращает к библиотеке.
    val folderVisible = openFolder != null && !uiState.hasQuery
    BackHandler(enabled = folderVisible && !playerVisible) { openFolder = null }
    // Открытый альбом или исполнитель закрывается так же.
    BackHandler(enabled = openGroupKey != null && !playerVisible) { openGroupKey = null }

    // Если открыт плейлист (его могли удалить), «Назад» возвращает к списку плейлистов.
    val openPlaylist = uiState.playlists.firstOrNull { it.id == openPlaylistId }
    BackHandler(enabled = openPlaylist != null && selectedTab == 1 && !playerVisible) {
        openPlaylistId = null
    }

    // Открытая умная подборка закрывается так же.
    val openSmart = uiState.smartLists.firstOrNull { it.id == openSmartId }
    BackHandler(enabled = openSmart != null && selectedTab == 1 && !playerVisible) { openSmartId = null }

    // «Назад» сворачивает поиск.
    BackHandler(enabled = searchOpen && !playerVisible) { closeSearch() }

    // Эквалайзер открывается поверх всего (из плеера или боковой панели): «Назад» закрывает сначала его.
    val equalizerVisible = showEqualizer
    BackHandler(enabled = equalizerVisible) { showEqualizer = false }

    // Настройки открываются из боковой панели поверх приложения.
    BackHandler(enabled = showSettings) { showSettings = false }
    BackHandler(enabled = showRecap) { showRecap = false }
    BackHandler(enabled = showRecs) { showRecs = false }

    // Сворачивание приложения: запоминаем, где остановилась музыка.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.saveResumePoint() }

    // «Назад» и смена вкладки отменяют выбор треков.
    BackHandler(enabled = TrackSelection.active && !playerVisible) { TrackSelection.clear() }
    LaunchedEffect(selectedTab) { TrackSelection.clear() }

    Box(modifier = Modifier.fillMaxSize()) {

    Scaffold(
        containerColor = Background,
        bottomBar = {
            Column {
                // Панель действий, пока выбраны треки.
                AnimatedVisibility(
                    visible = TrackSelection.active,
                    enter = expandVertically(tween(220)) + fadeIn(tween(220)),
                    exit = shrinkVertically(tween(180)) + fadeOut(tween(150))
                ) {
                    SelectionBar(
                        count = TrackSelection.ids.size,
                        onShare = {
                            shareTracks(context, TrackSelection.ids.toList())
                            TrackSelection.clear()
                        },
                        onCancel = { TrackSelection.clear() }
                    )
                }
                if (playerState.mediaId != null) {
                    MiniPlayer(
                        state = playerState,
                        onTogglePlay = viewModel::togglePlayPause,
                        onNext = viewModel::skipNext,
                        onOpen = { showPlayer = true },
                        getPositionMs = viewModel::positionMs
                    )
                }
                NavigationBar(containerColor = CardColor) {
                    tabs.forEachIndexed { index, tab ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { tabScope.launch { pagerState.animateScrollToPage(index) } },
                            icon = {
                                when (index) {
                                    0 -> MusicTabIcon(size = 26.dp)
                                    1 -> PlaylistTabIcon(size = 26.dp)
                                    2 -> FavoriteTabIcon(size = 26.dp)
                                    else -> UserIcon(size = 26.dp)
                                }
                            },
                            label = { Text(stringResource(tab.title), fontSize = 11.sp) },
                            alwaysShowLabel = true,
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Accent,
                                selectedTextColor = Accent,
                                indicatorColor = Accent.copy(alpha = 0.14f),
                                unselectedIconColor = SecondaryText,
                                unselectedTextColor = SecondaryText
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .appBackground()
                .padding(padding)
        ) {
            // Общая шапка в один ряд: меню, название вкладки и лупа (в профиле карандаш).
            // Ряд стоит сразу под статус-баром, чтобы списку досталось как можно больше места.
            Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(HeaderButtonSize),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Кнопка меню: открывает боковую панель.
                    Box(
                        modifier = Modifier
                            .size(HeaderButtonSize)
                            .clip(BlockShape)
                            .background(CardColor)
                            .clickable { drawerOpen = true },
                        contentAlignment = Alignment.Center
                    ) {
                        MenuIcon(color = Color.White, size = 24.dp)
                    }

                    Text(
                        text = stringResource(tabs[selectedTab].title),
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        modifier = Modifier.weight(1f).padding(horizontal = 16.dp)
                    )

                    if (selectedTab == ProfileTab) {
                        // Профиль: карандаш открывает панель редактирования.
                        Box(
                            modifier = Modifier
                                .size(HeaderButtonSize)
                                .clip(BlockShape)
                                .background(CardColor)
                                .clickable { profileMenuOpen = true },
                            contentAlignment = Alignment.Center
                        ) {
                            PencilIcon(color = Color.White, size = 22.dp)
                        }
                    } else {
                        // Лупа: нажатие раскрывает поле поиска, повторное нажатие сворачивает.
                        val lupaTint by animateColorAsState(
                            targetValue = if (searchOpen) Accent else Color.White,
                            animationSpec = tween(250),
                            label = "searchTint"
                        )
                        Box(
                            modifier = Modifier
                                .size(HeaderButtonSize)
                                .clip(BlockShape)
                                .background(CardColor)
                                .clickable { if (searchOpen) closeSearch() else searchOpen = true },
                            contentAlignment = Alignment.Center
                        ) {
                            SearchIcon(color = lupaTint, size = 24.dp)
                        }
                    }
                }

                // Поле поиска выезжает под шапкой (не в профиле).
                AnimatedVisibility(
                    visible = searchOpen && selectedTab != ProfileTab,
                    enter = fadeIn(tween(250)) + expandVertically(tween(300)),
                    exit = fadeOut(tween(200)) + shrinkVertically(tween(250))
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(16.dp))
                        SearchField(
                            value = searchText,
                            onValueChange = {
                                searchText = it
                                viewModel.onQueryChange(it)
                            },
                            onClose = closeSearch
                        )
                    }
                }

                // Отступ под шапкой: при прокрутке треки уходят под неё.
                Spacer(modifier = Modifier.height(12.dp))
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                // Соседние вкладки держатся готовыми: свайп начинается без задержки,
                // а прокрутка списка при возврате на соседнюю вкладку сохраняется.
                beyondViewportPageCount = 1,
                key = { it }
            ) { tab ->
                // Отступ слева у каждой страницы свой: сам pager занимает весь экран, поэтому при
                // свайпе страницы уезжают до края экрана. Правое поле каждый экран делает сам.
                Box(modifier = Modifier.fillMaxSize().padding(start = 20.dp)) {
                when (tab) {
                    0 -> if (hasPermission) {
                        val folder = openFolder
                        if (folder != null && folderVisible) {
                            val folderTracks = when (folder) {
                                LibraryFolder.Recent -> uiState.recent
                                LibraryFolder.Frequent -> uiState.frequent
                            }
                            FolderScreen(
                                title = stringResource(folder.titleRes),
                                tracks = folderTracks,
                                emptyText = when (folder) {
                                    LibraryFolder.Recent -> stringResource(R.string.empty_recent)
                                    LibraryFolder.Frequent -> stringResource(R.string.empty_frequent)
                                },
                                currentTrackId = playerState.mediaId?.toLongOrNull(),
                                isPlaying = playerState.isPlaying,
                                favoriteIds = uiState.favoriteIds,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onPlayNext = playNextAction,
                                onAddToQueue = addToQueueAction,
                                onAddToPlaylist = { trackForPlaylist = it },
                                onEditTrack = { editTarget = it },
                                onDeleteTrack = { deleteTrackTarget = it },
                                onBack = { openFolder = null },
                                onTrackClick = { track ->
                                    // Очередь = содержимое папки.
                                    startAfterNotificationPrompt {
                                        viewModel.playTrackFrom(folderTracks, track)
                                    }
                                }
                            )
                        } else Column(modifier = Modifier.fillMaxSize()) {
                            val groups = remember(uiState.tracks, musicSection) {
                                when (musicSection) {
                                    MusicSection.Albums -> groupByAlbum(uiState.tracks, GroupLabels(context.resources))
                                    MusicSection.Artists -> groupByArtist(uiState.tracks, GroupLabels(context.resources))
                                    MusicSection.Tracks -> emptyList()
                                }
                            }
                            val openGroup = groups.firstOrNull { it.key == openGroupKey }
                            AnimatedVisibility(
                                visible = openGroup == null,
                                enter = expandVertically(tween(260)) + fadeIn(tween(260)),
                                exit = shrinkVertically(tween(220)) + fadeOut(tween(160))
                            ) {
                                Column {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    MusicSectionChips(
                                        selected = musicSection,
                                        onSelect = {
                                            musicSection = it
                                            openGroupKey = null
                                        },
                                        modifier = Modifier.padding(end = 20.dp)
                                    )
                                }
                            }
                            // Плавный переход между разделами и при открытии/закрытии альбома.
                            AnimatedContent(
                                targetState = musicSection to openGroupKey,
                                modifier = Modifier.weight(1f),
                                transitionSpec = {
                                    val (fromSection, fromKey) = initialState
                                    val (toSection, toKey) = targetState
                                    val dir = when {
                                        fromKey == null && toKey != null -> 1
                                        fromKey != null && toKey == null -> -1
                                        toSection.ordinal > fromSection.ordinal -> 1
                                        else -> -1
                                    }
                                    (slideInHorizontally(tween(300)) { it / 4 * dir } + fadeIn(tween(300)))
                                        .togetherWith(
                                            slideOutHorizontally(tween(300)) { -it / 4 * dir } + fadeOut(tween(200))
                                        )
                                },
                                label = "musicSection"
                            ) { (shownSection, shownKey) ->
                            val shownGroups = remember(uiState.tracks, shownSection) {
                                when (shownSection) {
                                    MusicSection.Albums -> groupByAlbum(uiState.tracks, GroupLabels(context.resources))
                                    MusicSection.Artists -> groupByArtist(uiState.tracks, GroupLabels(context.resources))
                                    MusicSection.Tracks -> emptyList()
                                }
                            }
                            val shownGroup = shownGroups.firstOrNull { it.key == shownKey }
                            Column(modifier = Modifier.fillMaxSize()) {
                            if (shownGroup != null) {
                                FolderScreen(
                                    title = shownGroup.title,
                                    tracks = shownGroup.tracks,
                                    emptyText = stringResource(R.string.empty_no_tracks),
                                    currentTrackId = playerState.mediaId?.toLongOrNull(),
                                    isPlaying = playerState.isPlaying,
                                    favoriteIds = uiState.favoriteIds,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onPlayNext = playNextAction,
                                    onAddToQueue = addToQueueAction,
                                    onAddToPlaylist = { trackForPlaylist = it },
                                    onEditTrack = { editTarget = it },
                                    onDeleteTrack = { deleteTrackTarget = it },
                                    onBack = { openGroupKey = null },
                                    onTrackClick = { track ->
                                        // Очередь = содержимое альбома или исполнителя.
                                        startAfterNotificationPrompt {
                                            viewModel.playTrackFrom(shownGroup.tracks, track)
                                        }
                                    }
                                )
                            } else if (shownSection != MusicSection.Tracks) {
                                Spacer(modifier = Modifier.height(10.dp))
                                GroupsScreen(
                                    groups = shownGroups,
                                    emptyText = if (uiState.hasQuery) stringResource(R.string.empty_nothing_found) else stringResource(R.string.empty_no_music),
                                    onOpen = { openGroupKey = it.key }
                                )
                            } else {
                            // Заголовок «Ваша библиотека» лежит внутри списка и прокручивается с музыкой.
                            LibraryScreen(
                                title = stringResource(R.string.your_library),
                                count = uiState.totalCount,
                                tracks = uiState.tracks,
                                isLoading = uiState.isLoading,
                                hasQuery = uiState.hasQuery,
                                currentTrackId = playerState.mediaId?.toLongOrNull(),
                                isPlaying = playerState.isPlaying,
                                onTrackClick = onTrackClick,
                                favoriteIds = uiState.favoriteIds,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onPlayNext = playNextAction,
                                onAddToQueue = addToQueueAction,
                                onAddToPlaylist = { trackForPlaylist = it },
                                onEditTrack = { editTarget = it },
                                onDeleteTrack = { deleteTrackTarget = it },
                                recentCover = uiState.recent.firstOrNull(),
                                frequentCover = uiState.lastPlayed,
                                onOpenFolder = { openFolder = it },
                                sort = trackSort,
                                onSortChange = viewModel::setTrackSort
                            )
                            }
                            }
                            }
                        }
                    } else {
                        Column(modifier = Modifier.padding(end = 20.dp)) {
                            Spacer(modifier = Modifier.height(10.dp))
                            SectionTitle(stringResource(R.string.your_library))
                            PermissionScreen(
                                onRequest = { permissionLauncher.launch(AudioPermission) },
                                onOpenSettings = {
                                    context.startActivity(
                                        Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.fromParts("package", context.packageName, null)
                                        )
                                    )
                                }
                            )
                        }
                    }

                    1 -> {
                        val playlist = openPlaylist
                        if (playlist != null) {
                            FolderScreen(
                                title = playlist.name,
                                tracks = playlist.tracks,
                                emptyText = if (uiState.hasQuery) {
                                    stringResource(R.string.empty_nothing_found)
                                } else {
                                    stringResource(R.string.empty_playlist)
                                },
                                currentTrackId = playerState.mediaId?.toLongOrNull(),
                                isPlaying = playerState.isPlaying,
                                favoriteIds = uiState.favoriteIds,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onPlayNext = playNextAction,
                                onAddToQueue = addToQueueAction,
                                onAddToPlaylist = { trackForPlaylist = it },
                                onEditTrack = { editTarget = it },
                                onDeleteTrack = { deleteTrackTarget = it },
                                onRemoveFromPlaylist = { viewModel.removeFromPlaylist(playlist.id, it) },
                                headerAction = {
                                    HeaderPillButton(text = stringResource(R.string.add_tracks_button), onClick = { pickingTracks = true })
                                },
                                onBack = { openPlaylistId = null },
                                onTrackClick = { track ->
                                    // Очередь = содержимое плейлиста.
                                    startAfterNotificationPrompt {
                                        viewModel.playTrackFrom(playlist.tracks, track)
                                    }
                                }
                            )
                        } else if (openSmart != null) {
                            FolderScreen(
                                title = stringResource(openSmart.title),
                                tracks = openSmart.tracks,
                                emptyText = stringResource(openSmart.emptyText),
                                currentTrackId = playerState.mediaId?.toLongOrNull(),
                                isPlaying = playerState.isPlaying,
                                favoriteIds = uiState.favoriteIds,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onPlayNext = playNextAction,
                                onAddToQueue = addToQueueAction,
                                onAddToPlaylist = { trackForPlaylist = it },
                                onEditTrack = { editTarget = it },
                                onDeleteTrack = { deleteTrackTarget = it },
                                onBack = { openSmartId = null },
                                onTrackClick = { track ->
                                    startAfterNotificationPrompt {
                                        viewModel.playTrackFrom(openSmart.tracks, track)
                                    }
                                }
                            )
                        } else {
                            PlaylistsScreen(
                                smartLists = uiState.smartLists,
                                onOpenSmart = { openSmartId = it },
                                playlists = uiState.playlists,
                                onCreate = { nameDialog = PlaylistNameTarget.Create(null) },
                                onOpen = { openPlaylistId = it },
                                onRename = { nameDialog = PlaylistNameTarget.Rename(it) },
                                onDelete = { deleteTarget = it },
                                sort = playlistSort,
                                onSortChange = viewModel::setPlaylistSort
                            )
                        }
                    }

                    ProfileTab -> ProfileScreen(
                        profile = profile,
                        details = profileDetails,
                        onPlayTrack = { list, track ->
                            // Очередь = список, из которого выбран трек.
                            startAfterNotificationPrompt { viewModel.playTrackFrom(list, track) }
                        }
                    )

                    else -> FolderScreen(
                        title = stringResource(R.string.favorites_title),
                        tracks = uiState.favorites,
                        emptyText = if (uiState.hasQuery) {
                            stringResource(R.string.empty_nothing_found)
                        } else {
                            stringResource(R.string.empty_favorites)
                        },
                        currentTrackId = playerState.mediaId?.toLongOrNull(),
                        isPlaying = playerState.isPlaying,
                        favoriteIds = uiState.favoriteIds,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onPlayNext = playNextAction,
                        onAddToQueue = addToQueueAction,
                        onAddToPlaylist = { trackForPlaylist = it },
                        onEditTrack = { editTarget = it },
                        onDeleteTrack = { deleteTrackTarget = it },
                        headerAction = {
                            SortMenuButton(
                                options = TrackSort.entries.map { stringResource(it.title) },
                                selected = trackSort.ordinal,
                                onSelect = { viewModel.setTrackSort(TrackSort.entries[it]) }
                            )
                        },
                        onTrackClick = { track ->
                            // Очередь = избранное.
                            startAfterNotificationPrompt {
                                viewModel.playTrackFrom(uiState.favorites, track)
                            }
                        }
                    )
                }
                }
            }
        }
    }

    // Боковая панель редактирования профиля: поверх вкладок, под экраном плеера.
    ProfileSidePanel(
        visible = profileMenuOpen && selectedTab == ProfileTab,
        profile = profile,
        onClose = { profileMenuOpen = false },
        onSave = viewModel::saveProfile,
        onPhotoPicked = { uri ->
            viewModel.setAvatar(uri) {
                Toast.makeText(context, context.getString(R.string.toast_photo_failed), Toast.LENGTH_SHORT).show()
            }
        },
        onRemovePhoto = viewModel::removeAvatar
    )

    // Боковая панель разделов. Разделы, которых в приложении ещё нет, помечены «скоро»:
    // чтобы подключить новый, достаточно добавить для него запись и обработчик ниже.
    val drawerEntries = listOf(
        DrawerEntry("stats", stringResource(R.string.drawer_stats), { StatsIcon(color = it, size = 24.dp) }),
        DrawerEntry(
            "recs", stringResource(R.string.drawer_recs), { LineDiscoverIcon(color = it, size = 24.dp) },
            subtitle = stringResource(R.string.drawer_recs_sub)
        ),
        DrawerEntry(
            "recap", stringResource(R.string.drawer_recap), { RecapIcon(color = it, size = 24.dp) },
            subtitle = remember { java.util.Calendar.getInstance().get(java.util.Calendar.YEAR).toString() }
        ),
        DrawerEntry("playlists", stringResource(R.string.tab_playlists), { PlaylistTabIcon(color = it, size = 24.dp) }),
        DrawerEntry("favorites", stringResource(R.string.tab_favorites), { FavoriteTabIcon(color = it, size = 24.dp) }),
        DrawerEntry(
            "equalizer", stringResource(R.string.drawer_equalizer), { EqualizerIcon(color = it, size = 24.dp) },
            subtitle = if (equalizerState.available && equalizerState.enabled) stringResource(R.string.drawer_on) else null
        ),
        DrawerEntry(
            "sleep", stringResource(R.string.drawer_sleep), { SleepIcon(color = it, size = 24.dp) },
            subtitle = when {
                !sleepState.active -> null
                sleepState.untilTrackEnd -> stringResource(R.string.sleep_until_end)
                else -> stringResource(R.string.sleep_left, formatDuration(sleepState.remainingMs))
            }
        ),
        DrawerEntry("settings", stringResource(R.string.drawer_settings), { SettingsIcon(color = it, size = 24.dp) })
    )
    val drawerFooter = listOf(
        DrawerEntry("about", stringResource(R.string.drawer_about), { InfoIcon(color = it, size = 24.dp) })
    )
    val versionText = remember {
        val info = runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
        @Suppress("DEPRECATION")
        if (info != null) context.getString(R.string.version_text, info.versionName, info.versionCode) else ""
    }
    val goToTab: (Int) -> Unit = { tab -> tabScope.launch { pagerState.animateScrollToPage(tab) } }

    SideDrawer(
        visible = drawerOpen,
        profile = profile,
        entries = drawerEntries,
        footerEntries = drawerFooter,
        selectedId = when (selectedTab) {
            1 -> "playlists"
            2 -> "favorites"
            ProfileTab -> "stats"
            else -> null
        },
        versionText = versionText,
        onClose = { drawerOpen = false },
        onOpenProfile = {
            drawerOpen = false
            goToTab(ProfileTab)
        },
        onSelect = { entry ->
            drawerOpen = false
            when (entry.id) {
                "stats" -> goToTab(ProfileTab)
                "playlists" -> goToTab(1)
                "favorites" -> goToTab(2)
                "about" -> aboutOpen = true
                "equalizer" -> showEqualizer = true
                "settings" -> showSettings = true
                "recap" -> showRecap = true
                "recs" -> showRecs = true
                "sleep" -> if (playerState.mediaId != null) {
                    sleepOpen = true
                } else {
                    Toast.makeText(context, context.getString(R.string.toast_start_track_first), Toast.LENGTH_SHORT).show()
                }
                else -> if (entry.comingSoon) {
                    Toast.makeText(
                        context,
                        context.getString(R.string.coming_soon, entry.title),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    )

    // Свайп вправо от левого края открывает панель. Полоса узкая и лежит в левом поле экрана
    // (содержимое начинается с отступа 20 dp), поэтому листание вкладок и нажатия не страдают.
    if (!drawerOpen && !playerVisible && !profileMenuOpen) {
        Box(
            modifier = Modifier
                .align(CenterStart)
                .fillMaxHeight()
                .width(20.dp)
                .pointerInput(Unit) {
                    var total = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { total = 0f },
                        onDragEnd = { if (total > 60f) drawerOpen = true },
                        onHorizontalDrag = { _, delta -> total += delta }
                    )
                }
        )
    }

    if (sleepOpen) {
        SleepDialog(active = sleepState.active, onDismiss = { sleepOpen = false })
    }

    if (aboutOpen) {
        AlertDialog(
            onDismissRequest = { aboutOpen = false },
            containerColor = CardColor,
            title = { Text("Planix", color = Color.White) },
            text = {
                Column {
                    Text(
                        stringResource(R.string.about_text),
                        color = SecondaryText
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(versionText, color = Accent, fontSize = 13.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = { aboutOpen = false }) { Text(stringResource(R.string.close), color = Accent) }
            }
        )
    }

    AnimatedVisibility(
        visible = playerVisible,
        enter = slideInVertically(initialOffsetY = { it }),
        exit = slideOutVertically(targetOffsetY = { it })
    ) {
        NowPlayingScreen(
            state = playerState,
            queue = queueState,
            getPositionMs = viewModel::positionMs,
            onClose = { showPlayer = false },
            onTogglePlay = viewModel::togglePlayPause,
            onNext = viewModel::skipNext,
            onPrevious = viewModel::skipPrevious,
            onSeek = viewModel::seekTo,
            onToggleShuffle = viewModel::toggleShuffle,
            onCycleRepeat = viewModel::cycleRepeat,
            onQueueItemClick = viewModel::playQueueItem,
            isFavorite = playerState.mediaId?.toLongOrNull()?.let { it in uiState.favoriteIds } == true,
            onToggleFavorite = {
                playerState.mediaId?.toLongOrNull()?.let(viewModel::toggleFavorite)
            },
            equalizerEnabled = equalizerState.available && equalizerState.enabled,
            onOpenEqualizer = { showEqualizer = true },
            skipSilence = skipSilence,
            onSpeedChange = viewModel::setPlaybackSpeed,
            onSkipSilenceChange = viewModel::setSkipSilence,
            coverColors = appSettings.coverColors,
            blurCover = appSettings.blurCover
        )
    }

    AnimatedVisibility(
        visible = equalizerVisible,
        enter = slideInVertically(initialOffsetY = { it }),
        exit = slideOutVertically(targetOffsetY = { it })
    ) {
        EqualizerScreen(
            state = equalizerState,
            onClose = { showEqualizer = false },
            onToggle = viewModel::setEqualizerEnabled,
            onPreset = viewModel::selectEqualizerPreset,
            onBandChange = viewModel::setEqualizerBand,
            onBandChangeFinished = viewModel::commitEqualizer,
            onBassChange = viewModel::setEqualizerBass,
            onVirtualizerChange = viewModel::setEqualizerVirtualizer,
            onLoudnessChange = viewModel::setEqualizerLoudness,
            onReset = viewModel::resetEqualizer
        )
    }

    AnimatedVisibility(
        visible = showRecs,
        enter = fadeIn(tween(300)) + slideInVertically(initialOffsetY = { it / 6 }),
        exit = fadeOut(tween(200)) + slideOutVertically(targetOffsetY = { it / 6 })
    ) {
        RecommendationsScreen(
            load = { force -> viewModel.recommendations(force) },
            onPreviewStart = viewModel::pauseForPreview,
            onClose = { showRecs = false }
        )
    }

    AnimatedVisibility(
        visible = showRecap,
        enter = fadeIn(tween(300)) + slideInVertically(initialOffsetY = { it / 6 }),
        exit = fadeOut(tween(200)) + slideOutVertically(targetOffsetY = { it / 6 })
    ) {
        YearRecapScreen(
            loadRecap = { viewModel.yearRecap() },
            onClose = { showRecap = false }
        )
    }

    AnimatedVisibility(
        visible = showSettings,
        enter = slideInVertically(initialOffsetY = { it }),
        exit = slideOutVertically(targetOffsetY = { it })
    ) {
        SettingsScreen(
            settings = appSettings,
            folders = libraryFolders,
            versionText = versionText,
            onClose = { showSettings = false },
            onResumeChange = viewModel::setResumePlayback,
            onMinDurationChange = viewModel::setMinDurationSec,
            onCrossfadeChange = viewModel::setCrossfadeSec,
            onNormalizeChange = viewModel::setNormalizeVolume,
            onShakeChange = viewModel::setShakeEnabled,
            onCoverColorsChange = viewModel::setCoverColors,
            onBlurCoverChange = viewModel::setBlurCover,
            onAutoPlayChange = viewModel::setAutoPlayHeadphones,
            onShakeSensitivityChange = viewModel::setShakeSensitivity,
            onFolderExcluded = viewModel::setFolderExcluded,
            onFolderTreeExcluded = viewModel::setFolderTreeExcluded,
            onClearStatistics = viewModel::clearStatistics
        )
    }

    // Окна работы с плейлистами.
    nameDialog?.let { target ->
        val renaming = target as? PlaylistNameTarget.Rename
        PlaylistNameDialog(
            title = if (renaming != null) stringResource(R.string.rename_playlist) else stringResource(R.string.new_playlist),
            initialName = renaming?.playlist?.name.orEmpty(),
            confirmText = if (renaming != null) stringResource(R.string.save) else stringResource(R.string.create),
            onConfirm = { name ->
                when (target) {
                    is PlaylistNameTarget.Rename -> viewModel.renamePlaylist(target.playlist.id, name)
                    is PlaylistNameTarget.Create -> viewModel.createPlaylist(name, target.firstTrackId)
                }
                nameDialog = null
            },
            onDismiss = { nameDialog = null }
        )
    }

    deleteTarget?.let { target ->
        PlaylistConfirmDialog(
            title = stringResource(R.string.delete_playlist_q),
            message = stringResource(R.string.delete_playlist_msg, target.name),
            confirmText = stringResource(R.string.delete),
            onConfirm = {
                viewModel.deletePlaylist(target.id)
                if (openPlaylistId == target.id) openPlaylistId = null
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }

    trackForPlaylist?.let { trackId ->
        AddToPlaylistDialog(
            playlists = uiState.playlists,
            trackId = trackId,
            onToggle = { playlistId -> viewModel.togglePlaylistTrack(playlistId, trackId) },
            onCreateNew = {
                trackForPlaylist = null
                nameDialog = PlaylistNameTarget.Create(trackId)
            },
            onDismiss = { trackForPlaylist = null }
        )
    }

    editTarget?.let { track ->
        TrackEditSheet(
            track = track,
            isEdited = track.id in uiState.editedIds,
            onSave = { title, artist, album ->
                viewModel.saveTrackEdit(track.id, title, artist, album)
                editTarget = null
            },
            onReset = {
                viewModel.resetTrackEdit(track.id)
                editTarget = null
            },
            onDismiss = { editTarget = null }
        )
    }

    deleteTrackTarget?.let { track ->
        PlaylistConfirmDialog(
            title = stringResource(R.string.delete_track_q),
            message = stringResource(R.string.delete_track_msg, track.title),
            confirmText = stringResource(R.string.delete),
            onConfirm = {
                deleteTrackTarget = null
                requestDelete(track)
            },
            onDismiss = { deleteTrackTarget = null }
        )
    }

    if (pickingTracks && openPlaylist != null) {
        PickTracksDialog(
            tracks = uiState.library,
            selectedIds = openPlaylist.trackIds,
            onConfirm = { selected ->
                viewModel.setPlaylistTracks(openPlaylist.id, selected)
                pickingTracks = false
            },
            onDismiss = { pickingTracks = false }
        )
    }

    }
}
