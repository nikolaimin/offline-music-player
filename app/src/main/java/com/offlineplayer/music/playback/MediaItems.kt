package com.offlineplayer.music.playback

import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.offlineplayer.music.data.Track

fun Track.toMediaItem(): MediaItem =
    MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(uri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setArtworkUri(artworkUriFor(id))
                .build()
        )
        .build()
