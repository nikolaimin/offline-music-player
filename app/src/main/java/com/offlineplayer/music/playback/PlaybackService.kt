package com.offlineplayer.music.playback

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.offlineplayer.music.MainActivity
import com.offlineplayer.music.R
import com.offlineplayer.music.data.FavoritesStore
import com.offlineplayer.music.data.SettingsStore
import com.offlineplayer.music.data.TrackEditStore

/** Команда кнопки «Избранное» в уведомлении плеера. */
private const val ActionToggleFavorite = "com.offlineplayer.music.TOGGLE_FAVORITE"

/**
 * Сервис воспроизведения. Владеет плеером и сессией, поэтому музыка продолжает играть,
 * когда приложение свёрнуто или экран выключен. Уведомление, экран блокировки и
 * кнопки Bluetooth-наушников подключаются к MediaSession автоматически.
 *
 * В уведомлении: обложка трека, значок Planix, актуальные название и исполнитель
 * (с учётом правок пользователя) и кнопка «Избранное», связанная с приложением.
 */
@UnstableApi
class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private var metadataPlayer: EditedMetadataPlayer? = null
    private var exoPlayer: ExoPlayer? = null
    private lateinit var favoritesStore: FavoritesStore
    private val toggleFavoriteCommand = SessionCommand(ActionToggleFavorite, Bundle.EMPTY)
    private val skipSilenceCommand = SessionCommand(ActionSetSkipSilence, Bundle.EMPTY)
    private val stopObserving = mutableListOf<() -> Unit>()

    // Тексты уведомления — на выбранном языке (на Android 12 и ниже).
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(com.offlineplayer.music.data.AppLanguage.wrap(newBase))
    }

    override fun onCreate() {
        super.onCreate()

        favoritesStore = FavoritesStore(applicationContext)
        val trackEditStore = TrackEditStore(applicationContext)

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                /* handleAudioFocus = */ true
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        exoPlayer = player
        val settingsStore = SettingsStore(applicationContext)
        player.skipSilenceEnabled = settingsStore.skipSilence()
        // Повтор и перемешивание помнятся между запусками.
        player.repeatMode = settingsStore.repeatMode()
        player.shuffleModeEnabled = settingsStore.shuffleEnabled()
        player.addListener(object : Player.Listener {
            override fun onRepeatModeChanged(repeatMode: Int) = settingsStore.setRepeatMode(repeatMode)
            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) =
                settingsStore.setShuffleEnabled(shuffleModeEnabled)
        })

        // Эквалайзер подключается к аудиосессии плеера и переподключается, если она сменится.
        EqualizerEngine.init(applicationContext)
        EqualizerEngine.attach(player.audioSessionId)
        PlayerVolume.attach(player)
        SleepTimer.attach(player)
        SmoothTransitions.attach(player, applicationContext)
        ShakeToSkip.attach(player, applicationContext)
        HeadphonesAutoPlay.attach(player, applicationContext)

        // Если файл не открылся, переходим к следующему треку, а не застреваем на ошибке.
        // Счётчик подряд идущих ошибок не даёт зациклиться, когда не играет ни один файл.
        var failedInARow = 0
        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                EqualizerEngine.attach(audioSessionId)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) failedInARow = 0
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                // У нового трека своё состояние сердечка.
                refreshCustomLayout()
            }

            override fun onPlayerError(error: PlaybackException) {
                failedInARow++
                if (player.hasNextMediaItem() && failedInARow < player.mediaItemCount) {
                    player.seekToNextMediaItem()
                    player.prepare()
                    player.play()
                }
            }
        })

        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val sessionPlayer = EditedMetadataPlayer(player, trackEditStore)
        metadataPlayer = sessionPlayer

        mediaSession = MediaSession.Builder(this, sessionPlayer)
            .setSessionActivity(openAppIntent)
            .setBitmapLoader(ArtworkBitmapLoader(this))
            .setCallback(object : MediaSession.Callback {
                override fun onConnect(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo
                ): MediaSession.ConnectionResult {
                    val commands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                        .buildUpon()
                        .add(toggleFavoriteCommand)
                        .add(skipSilenceCommand)
                        .build()
                    return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                        .setAvailableSessionCommands(commands)
                        .build()
                }

                override fun onCustomCommand(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    customCommand: SessionCommand,
                    args: Bundle
                ): ListenableFuture<SessionResult> {
                    if (customCommand.customAction == ActionToggleFavorite) {
                        toggleCurrentFavorite()
                        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                    }
                    if (customCommand.customAction == ActionSetSkipSilence) {
                        exoPlayer?.skipSilenceEnabled = args.getBoolean(ExtraSkipSilence, false)
                        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                    }
                    return super.onCustomCommand(session, controller, customCommand, args)
                }
            })
            .build()

        // Оформление уведомления: значок Planix и понятное название канала в настройках телефона.
        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this)
                .setChannelName(R.string.notification_channel_name)
                .build()
                .apply { setSmallIcon(R.drawable.ic_notification_planix) }
        )

        refreshCustomLayout()

        // Виджет рабочего стола следит за тем же плеером, что и уведомление.
        sessionPlayer.addListener(object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                if (events.containsAny(
                        Player.EVENT_IS_PLAYING_CHANGED,
                        Player.EVENT_PLAY_WHEN_READY_CHANGED,
                        Player.EVENT_PLAYBACK_STATE_CHANGED,
                        Player.EVENT_MEDIA_ITEM_TRANSITION,
                        Player.EVENT_MEDIA_METADATA_CHANGED,
                        Player.EVENT_TIMELINE_CHANGED,
                        Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
                        Player.EVENT_REPEAT_MODE_CHANGED
                    )
                ) updateWidget()
            }
        })
        updateWidget()

        // Избранное меняют и в приложении, и в уведомлении: сердечко всегда должно совпадать.
        stopObserving += favoritesStore.observe { refreshCustomLayout() }
        // Правка названия: перечитываем её и просим уведомление перерисоваться.
        stopObserving += trackEditStore.observe {
            metadataPlayer?.reloadEdits()
            refreshCustomLayout()
            updateWidget()
        }
    }

    private val widgetExecutor = java.util.concurrent.Executors.newSingleThreadExecutor()

    /** Передаёт виджету текущий трек и состояние; рисуется в фоне (обложка читается с диска). */
    private fun updateWidget() {
        val player = metadataPlayer ?: return
        val item = player.currentMediaItem
        val id = item?.mediaId?.toLongOrNull()
        val meta = player.mediaMetadata
        val title = meta.title?.toString().orEmpty()
        val artist = meta.artist?.toString().orEmpty()
        val playing = player.wantsToPlay()
        val shuffle = player.shuffleModeEnabled
        val repeat = player.repeatMode
        val app = applicationContext
        widgetExecutor.execute {
            com.offlineplayer.music.widget.PlayerWidget.save(app, id, title, artist, playing, shuffle, repeat)
            com.offlineplayer.music.widget.PlayerWidget.refresh(app)
        }
    }

    /** Добавляет текущий трек в избранное или убирает его оттуда. */
    private fun toggleCurrentFavorite() {
        val id = mediaSession?.player?.currentMediaItem?.mediaId?.toLongOrNull() ?: return
        favoritesStore.setFavorite(id, id !in favoritesStore.loadAll())
        refreshCustomLayout()
    }

    /** Обновляет кнопку «Избранное»; заодно уведомление перечитывает название и исполнителя. */
    private fun refreshCustomLayout() {
        val session = mediaSession ?: return
        val id = session.player.currentMediaItem?.mediaId?.toLongOrNull()
        if (id == null) {
            session.setCustomLayout(emptyList())
            return
        }
        val favorite = id in favoritesStore.loadAll()
        val button = CommandButton.Builder()
            .setDisplayName(getString(if (favorite) R.string.notif_remove_fav else R.string.notif_add_fav))
            .setIconResId(if (favorite) R.drawable.ic_notif_heart_filled else R.drawable.ic_notif_heart)
            .setSessionCommand(toggleFavoriteCommand)
            .build()
        session.setCustomLayout(listOf(button))
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onDestroy() {
        stopObserving.forEach { it() }
        stopObserving.clear()
        SleepTimer.release()
        SmoothTransitions.release()
        ShakeToSkip.release()
        HeadphonesAutoPlay.release()
        PlayerVolume.release()
        EqualizerEngine.release()
        // Сервис остановлен: виджет не должен показывать «играет».
        val app = applicationContext
        widgetExecutor.execute {
            com.offlineplayer.music.widget.PlayerWidget.save(app, null, "", "", false)
            com.offlineplayer.music.widget.PlayerWidget.refresh(app)
        }
        widgetExecutor.shutdown()
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        metadataPlayer = null
        exoPlayer = null
        super.onDestroy()
    }
}
