package com.offlineplayer.music.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.offlineplayer.music.R
import com.offlineplayer.music.data.RecResult
import com.offlineplayer.music.data.RecTrack
import com.offlineplayer.music.playback.PreviewPlayer
import com.offlineplayer.music.ui.components.PlayPauseIcon
import com.offlineplayer.music.ui.components.appBackground
import com.offlineplayer.music.ui.theme.Accent
import com.offlineplayer.music.ui.theme.Background
import com.offlineplayer.music.ui.theme.BlockShape
import com.offlineplayer.music.ui.theme.CardColor
import com.offlineplayer.music.ui.theme.SecondaryFont
import com.offlineplayer.music.ui.theme.SecondaryText
import com.offlineplayer.music.ui.theme.TrackTitleFont
import com.offlineplayer.music.ui.util.rememberRemoteImage
import java.net.URLEncoder

private val MenuColor = Color(0xFF1B1230)

/**
 * «Рекомендации»: похожие на любимых исполнителей треки из интернета. Можно послушать
 * 30-секундное превью и открыть трек целиком в стриминговом сервисе. Файлы не скачиваются.
 */
@Composable
fun RecommendationsScreen(
    load: suspend (force: Boolean) -> RecResult,
    onPreviewStart: () -> Unit,
    onClose: () -> Unit
) {
    var result by remember { mutableStateOf<RecResult?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    LaunchedEffect(reload) {
        result = null
        result = load(reload > 0)
    }
    // Ушли с экрана — превью замолкает.
    DisposableEffect(Unit) { onDispose { PreviewPlayer.stop() } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .appBackground()
            .systemBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "‹",
                color = Color.White,
                fontSize = 30.sp,
                modifier = Modifier
                    .clip(BlockShape)
                    .clickable(onClick = onClose)
                    .padding(horizontal = 10.dp)
            )
            Text(
                stringResource(R.string.recs_title),
                color = Color.White,
                fontFamily = TrackTitleFont,
                fontWeight = FontWeight.Medium,
                fontSize = 24.sp,
                modifier = Modifier.weight(1f)
            )
            if (result is RecResult.Ok || result is RecResult.NetworkError) {
                Text(
                    stringResource(R.string.recs_refresh),
                    color = Accent,
                    fontFamily = SecondaryFont,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .clip(BlockShape)
                        .background(Accent.copy(alpha = 0.14f))
                        .clickable { reload++ }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
        Text(
            stringResource(R.string.recs_subtitle),
            color = SecondaryText,
            fontFamily = SecondaryFont,
            fontSize = 12.sp,
            modifier = Modifier.padding(start = 4.dp, bottom = 10.dp)
        )

        when (val r = result) {
            null -> Message(stringResource(R.string.recs_loading))
            RecResult.NoSeeds -> Message(stringResource(R.string.recs_no_seeds))
            RecResult.NetworkError -> Message(stringResource(R.string.recs_network))
            is RecResult.Ok -> if (r.tracks.isEmpty()) {
                Message(stringResource(R.string.recs_empty))
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(r.tracks, key = { it.id }) { track ->
                        RecRow(track, onPreviewStart)
                    }
                }
            }
        }
    }
}

@Composable
private fun Message(text: String) {
    Box(modifier = Modifier.fillMaxSize().padding(bottom = 80.dp), contentAlignment = Alignment.Center) {
        Text(text, color = SecondaryText, fontFamily = SecondaryFont, fontSize = 14.sp, lineHeight = 22.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun RecRow(track: RecTrack, onPreviewStart: () -> Unit) {
    val context = LocalContext.current
    val playing = PreviewPlayer.current == track.previewUrl && track.previewUrl.isNotBlank()
    var menuOpen by remember { mutableStateOf(false) }
    val cover = rememberRemoteImage(track.coverUrl)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(BlockShape)
            .background(if (playing) Accent.copy(alpha = 0.12f) else Color.Transparent)
            .clickable { menuOpen = true }
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(CardColor)
        ) {
            cover?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                track.title,
                color = if (playing) Accent else Color.White,
                fontFamily = TrackTitleFont,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(track.artist, color = SecondaryText, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                stringResource(R.string.recs_because, track.because),
                color = Accent.copy(alpha = 0.8f),
                fontFamily = SecondaryFont,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (track.previewUrl.isNotBlank()) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (playing) Accent else Accent.copy(alpha = 0.18f))
                    .clickable {
                        if (!playing) onPreviewStart()
                        PreviewPlayer.toggle(track.previewUrl)
                    },
                contentAlignment = Alignment.Center
            ) {
                PlayPauseIcon(isPlaying = playing, color = if (playing) Color.Black else Accent, size = 16.dp)
            }
        }
        Box {
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                shape = RoundedCornerShape(12.dp),
                containerColor = MenuColor
            ) {
                Text(
                    stringResource(R.string.recs_listen_full),
                    color = SecondaryText,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
                val query = URLEncoder.encode("${track.artist} ${track.title}", "UTF-8")
                listOf(
                    "YouTube Music" to "https://music.youtube.com/search?q=$query",
                    "Spotify" to "https://open.spotify.com/search/$query",
                    "Яндекс Музыка" to "https://music.yandex.ru/search?text=$query",
                    "Deezer" to track.link.ifBlank { "https://www.deezer.com/search/$query" }
                ).forEach { (name, url) ->
                    DropdownMenuItem(
                        text = { Text(name, color = Color.White) },
                        onClick = {
                            menuOpen = false
                            open(context, url)
                        }
                    )
                }
            }
        }
    }
}

/** Открывает ссылку: приложение сервиса, если установлено, иначе браузер. */
private fun open(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        Toast.makeText(context, context.getString(R.string.link_failed), Toast.LENGTH_SHORT).show()
    }
}
