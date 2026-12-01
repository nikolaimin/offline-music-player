package com.offlineplayer.music.playback

import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.offlineplayer.music.data.TrackEdit
import com.offlineplayer.music.data.TrackEditStore

/**
 * Обёртка над плеером для сессии: подменяет название, исполнителя и альбом текущего трека
 * правками пользователя. Так уведомление и экран блокировки показывают те же данные,
 * что и приложение, даже если правка сделана уже после постановки трека в очередь.
 */
@UnstableApi
class EditedMetadataPlayer(player: Player, private val store: TrackEditStore) : ForwardingPlayer(player) {

    @Volatile
    private var edits: Map<Long, TrackEdit> = store.loadAll()

    /** Перечитывает правки; вызывается, когда пользователь их изменил. */
    fun reloadEdits() {
        edits = store.loadAll()
    }

    override fun getMediaMetadata(): MediaMetadata {
        val base = super.getMediaMetadata()
        val id = currentMediaItem?.mediaId?.toLongOrNull() ?: return base
        val edit = edits[id] ?: return base
        return base.buildUpon()
            .setTitle(edit.title)
            .setArtist(edit.artist)
            .setAlbumTitle(edit.album)
            .build()
    }
}
