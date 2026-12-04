package com.offlineplayer.music.ui.screens

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.offlineplayer.music.data.RecapItem
import com.offlineplayer.music.data.YearRecap
import com.offlineplayer.music.ui.components.Artwork
import com.offlineplayer.music.ui.theme.Accent
import com.offlineplayer.music.ui.theme.BlockShape
import com.offlineplayer.music.ui.theme.SecondaryFont
import com.offlineplayer.music.ui.theme.TrackTitleFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import com.offlineplayer.music.data.DayPart
import com.offlineplayer.music.R
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource

private val Muted = Color.White.copy(alpha = 0.66f)

/** Фоны слайдов: оттенки фиолетовой палитры Planix. */
private val SlideBackgrounds = listOf(
    listOf(Color(0xFF2A1260), Color(0xFF101014)),
    listOf(Color(0xFF4A1F8C), Color(0xFF15102A)),
    listOf(Color(0xFF5B2A86), Color(0xFF1B1230)),
    listOf(Color(0xFF1E2A6E), Color(0xFF120F24)),
    listOf(Color(0xFF6A2468), Color(0xFF1A1024)),
    listOf(Color(0xFF2F4A7A), Color(0xFF101420)),
    listOf(Color(0xFF3A1A6B), Color(0xFF101014))
)

/**
 * «Итоги года» в виде истории из слайдов: время прослушивания, трек, исполнитель и альбом года,
 * топ-5 и итоговая карточка, которой можно поделиться картинкой.
 */
@Composable
fun YearRecapScreen(
    loadRecap: suspend () -> YearRecap,
    onClose: () -> Unit
) {
    val recap by produceState<YearRecap?>(initialValue = null) { value = loadRecap() }
    val r = recap

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF101014))
    ) {
        when {
            r == null -> Text(
                stringResource(R.string.recap_counting),
                color = Muted,
                fontFamily = SecondaryFont,
                modifier = Modifier.align(Alignment.Center)
            )
            r.isEmpty -> Slide(0) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Big(stringResource(R.string.recap_title, r.year), 34)
                    Spacer(modifier = Modifier.height(16.dp))
                    Body(stringResource(R.string.recap_empty))
                }
            }
            else -> RecapPager(r)
        }

        // Кнопка закрытия поверх слайдов.
        Text(
            text = "✕",
            color = Color.White,
            fontSize = 20.sp,
            modifier = Modifier
                .systemBarsPadding()
                .padding(top = 18.dp, end = 16.dp)
                .align(Alignment.TopEnd)
                .clip(BlockShape)
                .clickable(onClick = onClose)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun RecapPager(r: YearRecap) {
    val slides = buildList<@Composable () -> Unit> {
        add { IntroSlide(r) }
        add { TimeSlide(r) }
        if (r.topTracks.isNotEmpty()) add { TopTrackSlide(r.topTracks.first()) }
        if (r.topTracks.size > 1) add { TopListSlide(stringResource(R.string.recap_top_n, r.topTracks.size), r.topTracks) }
        if (r.topArtists.isNotEmpty()) add { TopArtistSlide(r) }
        add { HabitsSlide(r) }
        add { SummarySlide(r) }
    }
    val pager = rememberPagerState { slides.size }
    val scope = rememberCoroutineScope()

    Box(modifier = Modifier.fillMaxSize()) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
            Slide(page) { slides[page]() }
        }
        // Полоски прогресса, как в историях.
        Row(
            modifier = Modifier
                .systemBarsPadding()
                .padding(start = 16.dp, end = 64.dp, top = 12.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            repeat(slides.size) { i ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.dp)
                        .clip(BlockShape)
                        .background(if (i <= pager.currentPage) Color.White else Color.White.copy(alpha = 0.25f))
                        .clickable { scope.launch { pager.animateScrollToPage(i) } }
                )
            }
        }
    }
}

/** Слайд: градиентный фон, содержимое по центру, плавное появление при показе. */
@Composable
private fun Slide(index: Int, content: @Composable BoxScope.() -> Unit) {
    val colors = SlideBackgrounds[index % SlideBackgrounds.size]
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, tween(500)) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors))
            .systemBarsPadding()
            .padding(horizontal = 28.dp, vertical = 56.dp)
            .graphicsLayer {
                alpha = appear.value
                translationY = (1f - appear.value) * 40f
            },
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
private fun IntroSlide(r: YearRecap) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Small("PLANIX")
        Spacer(modifier = Modifier.height(12.dp))
        Big(stringResource(R.string.recap_intro, r.year), 40)
        Spacer(modifier = Modifier.height(20.dp))
        Body(stringResource(R.string.recap_swipe))
    }
}

@Composable
private fun TimeSlide(r: YearRecap) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Small(stringResource(R.string.recap_you_listened))
        Spacer(modifier = Modifier.height(12.dp))
        Big(formatNumber(r.minutes), 64, Accent)
        Body(pluralStringResource(R.plurals.recap_minutes_acc, r.minutes.toInt()))
        if (r.minutes >= 120) {
            Spacer(modifier = Modifier.height(6.dp))
            Body(pluralStringResource(R.plurals.recap_about_hours, (r.minutes / 60).toInt(), formatNumber(r.minutes / 60)))
        }
        Spacer(modifier = Modifier.height(28.dp))
        Body(
            pluralStringResource(R.plurals.recap_plays, r.totalPlays, formatNumber(r.totalPlays.toLong())) +
                if (r.activeDays > 0) "\n" + pluralStringResource(R.plurals.recap_days, r.activeDays, r.activeDays) else ""
        )
    }
}

@Composable
private fun TopTrackSlide(item: RecapItem) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Small(stringResource(R.string.recap_track_of_year))
        Spacer(modifier = Modifier.height(18.dp))
        Artwork(
            trackId = item.coverTrackId,
            modifier = Modifier
                .size(230.dp)
                .clip(BlockShape),
            placeholderSize = 72.sp
        )
        Spacer(modifier = Modifier.height(20.dp))
        Big(item.title, 26)
        Spacer(modifier = Modifier.height(4.dp))
        Body(item.subtitle.ifEmpty { stringResource(R.string.unknown_artist) })
        Spacer(modifier = Modifier.height(14.dp))
        Body(pluralStringResource(R.plurals.times, item.plays, item.plays), Accent)
    }
}

@Composable
private fun TopListSlide(title: String, items: List<RecapItem>) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Small(title.uppercase(), center = false)
        Spacer(modifier = Modifier.height(18.dp))
        items.forEachIndexed { i, item ->
            TopRow(i + 1, item)
            if (i < items.lastIndex) Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun TopRow(place: Int, item: RecapItem) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            "$place",
            color = if (place == 1) Accent else Muted,
            fontFamily = TrackTitleFont,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            modifier = Modifier.width(30.dp)
        )
        Artwork(
            trackId = item.coverTrackId,
            modifier = Modifier
                .size(52.dp)
                .clip(BlockShape),
            placeholderSize = 20.sp
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                item.title,
                color = Color.White,
                fontFamily = TrackTitleFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val sub = listOf(item.subtitle, pluralStringResource(R.plurals.times, item.plays, item.plays))
                .filter { it.isNotBlank() }.joinToString(" · ")
            Text(sub, color = Muted, fontFamily = SecondaryFont, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun TopArtistSlide(r: YearRecap) {
    val top = r.topArtists.first()
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Small(stringResource(R.string.recap_artist_of_year))
        Spacer(modifier = Modifier.height(18.dp))
        Artwork(
            trackId = top.coverTrackId,
            modifier = Modifier
                .size(170.dp)
                .clip(androidx.compose.foundation.shape.CircleShape),
            placeholderSize = 56.sp
        )
        Spacer(modifier = Modifier.height(16.dp))
        Big(top.title.ifEmpty { stringResource(R.string.unknown_artist) }, 28)
        Spacer(modifier = Modifier.height(4.dp))
        Body(pluralStringResource(R.plurals.recap_plays, top.plays, formatNumber(top.plays.toLong())), Accent)
        if (r.topArtists.size > 1) {
            Spacer(modifier = Modifier.height(24.dp))
            Column(modifier = Modifier.fillMaxWidth()) {
                r.topArtists.drop(1).forEachIndexed { i, item ->
                    Row {
                        Text("${i + 2}", color = Muted, fontFamily = TrackTitleFont, fontSize = 16.sp, modifier = Modifier.width(30.dp))
                        Text(item.title.ifEmpty { stringResource(R.string.unknown_artist) }, color = Color.White, fontFamily = TrackTitleFont, fontSize = 16.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text("${item.plays}", color = Muted, fontFamily = SecondaryFont, fontSize = 14.sp)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun HabitsSlide(r: YearRecap) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        r.topAlbum?.let { album ->
            Small(stringResource(R.string.recap_album_of_year))
            Spacer(modifier = Modifier.height(14.dp))
            Artwork(
                trackId = album.coverTrackId,
                modifier = Modifier
                    .size(150.dp)
                    .clip(BlockShape),
                placeholderSize = 48.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            Big(album.title, 22)
            Body(album.subtitle.ifEmpty { stringResource(R.string.unknown_artist) })
            Spacer(modifier = Modifier.height(32.dp))
        }
        r.favoriteTime?.let {
            Small(stringResource(R.string.recap_most_often))
            Spacer(modifier = Modifier.height(6.dp))
            val part = when (it) {
                DayPart.Night -> R.string.recap_night
                DayPart.Morning -> R.string.recap_morning
                DayPart.Afternoon -> R.string.recap_afternoon
                DayPart.Evening -> R.string.recap_evening
            }
            Big(stringResource(part), 34, Accent)
            Spacer(modifier = Modifier.height(28.dp))
        }
        Body(
            pluralStringResource(R.plurals.recap_unique_tracks, r.uniqueTracks, formatNumber(r.uniqueTracks.toLong())) + "\n" +
                pluralStringResource(R.plurals.artists_n, r.uniqueArtists, r.uniqueArtists)
        )
    }
}

/** Итоговая карточка: её же сохраняем картинкой и отправляем. */
@Composable
private fun SummarySlide(r: YearRecap) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val layer = rememberGraphicsLayer()
    var sharing by remember { mutableStateOf(false) }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawWithContent {
                    layer.record { this@drawWithContent.drawContent() }
                    drawLayer(layer)
                }
        ) {
            SummaryCard(r)
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = if (sharing) stringResource(R.string.recap_preparing) else stringResource(R.string.share),
            color = Color(0xFF1B1230),
            fontFamily = SecondaryFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            modifier = Modifier
                .clip(BlockShape)
                .background(Accent)
                .clickable(enabled = !sharing) {
                    sharing = true
                    scope.launch {
                        try {
                            val bitmap = layer.toImageBitmap().asAndroidBitmap()
                            shareImage(context, bitmap, r.year)
                        } catch (e: Exception) {
                            Toast.makeText(context, context.getString(R.string.recap_image_failed), Toast.LENGTH_SHORT).show()
                        } finally {
                            sharing = false
                        }
                    }
                }
                .padding(horizontal = 28.dp, vertical = 12.dp)
        )
    }
}

@Composable
private fun SummaryCard(r: YearRecap) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(BlockShape)
            .background(Brush.linearGradient(listOf(Color(0xFF4A1F8C), Color(0xFF1B1230))))
            .padding(20.dp)
    ) {
        Text(stringResource(R.string.recap_card_header, r.year), color = Accent, fontFamily = SecondaryFont, fontSize = 12.sp, letterSpacing = 2.sp)
        Spacer(modifier = Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(formatNumber(r.minutes), color = Color.White, fontFamily = TrackTitleFont, fontWeight = FontWeight.Bold, fontSize = 40.sp)
            Spacer(modifier = Modifier.width(8.dp))
            Text(pluralStringResource(R.plurals.recap_minutes_music, r.minutes.toInt()), color = Muted, fontFamily = SecondaryFont,
                fontSize = 14.sp, modifier = Modifier.padding(bottom = 8.dp))
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row {
            Column(modifier = Modifier.weight(1f)) {
                CardLabel(stringResource(R.string.recap_card_track))
                CardValue(r.topTracks.firstOrNull()?.title ?: "—")
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                CardLabel(stringResource(R.string.recap_card_artist))
                CardValue(r.topArtists.firstOrNull()?.title?.ifEmpty { stringResource(R.string.unknown_artist) } ?: "—")
            }
        }
        if (r.topTracks.size > 1) {
            Spacer(modifier = Modifier.height(16.dp))
            CardLabel(stringResource(R.string.recap_card_top))
            r.topTracks.forEachIndexed { i, t ->
                Text(
                    "${i + 1}. ${t.title}",
                    color = Color.White,
                    fontFamily = TrackTitleFont,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            pluralStringResource(R.plurals.recap_plays, r.totalPlays, formatNumber(r.totalPlays.toLong())) + " · " +
                pluralStringResource(R.plurals.artists_n, r.uniqueArtists, r.uniqueArtists),
            color = Muted,
            fontFamily = SecondaryFont,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun CardLabel(text: String) {
    Text(text, color = Muted, fontFamily = SecondaryFont, fontSize = 11.sp)
}

@Composable
private fun CardValue(text: String) {
    Text(text, color = Color.White, fontFamily = TrackTitleFont, fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
        maxLines = 2, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun Big(text: String, size: Int, color: Color = Color.White) {
    Text(
        text = text,
        color = color,
        fontFamily = TrackTitleFont,
        fontWeight = FontWeight.Bold,
        fontSize = size.sp,
        lineHeight = (size * 1.15f).sp,
        textAlign = TextAlign.Center,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun Small(text: String, center: Boolean = true) {
    Text(
        text = text,
        color = Accent,
        fontFamily = SecondaryFont,
        fontSize = 12.sp,
        letterSpacing = 2.sp,
        textAlign = if (center) TextAlign.Center else TextAlign.Start,
        modifier = Modifier.alpha(0.95f)
    )
}

@Composable
private fun Body(text: String, color: Color = Muted) {
    Text(
        text = text,
        color = color,
        fontFamily = SecondaryFont,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        textAlign = TextAlign.Center
    )
}

/** 12345 -> «12 345». */
private fun formatNumber(n: Long): String = String.format(Locale.US, "%,d", n).replace(',', ' ')

private fun plural(n: Long, one: String, few: String, many: String): String {
    val m100 = n % 100
    val m10 = n % 10
    return when {
        m100 in 11..14 -> many
        m10 == 1L -> one
        m10 in 2..4 -> few
        else -> many
    }
}

/** Сохраняет картинку во временную папку и открывает окно «Поделиться». */
private suspend fun shareImage(context: Context, bitmap: Bitmap, year: Int) {
    val uri = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        val file = File(dir, "planix-$year.png")
        val soft = if (android.os.Build.VERSION.SDK_INT >= 26 && bitmap.config == Bitmap.Config.HARDWARE) {
            bitmap.copy(Bitmap.Config.ARGB_8888, false)
        } else bitmap
        file.outputStream().use { soft.compress(Bitmap.CompressFormat.PNG, 100, it) }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newRawUri("Planix $year", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, context.getString(R.string.recap_share_chooser)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
