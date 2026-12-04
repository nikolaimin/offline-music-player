package com.offlineplayer.music.ui.profile

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.offlineplayer.music.R
import java.text.SimpleDateFormat
import java.util.Date

private const val Minute = 60_000L
private const val Hour = 60 * Minute
private const val Day = 24 * Hour

/** Насколько давно был прослушан трек: без текста, чтобы подпись выбрал язык интерфейса. */
sealed interface PlayedAgo {
    data object JustNow : PlayedAgo
    data class Minutes(val n: Long) : PlayedAgo
    data class Hours(val n: Long) : PlayedAgo
    data object Yesterday : PlayedAgo
    data class OnDate(val timeMs: Long) : PlayedAgo
}

fun playedAgo(playedAtMs: Long, nowMs: Long = System.currentTimeMillis()): PlayedAgo {
    val diff = (nowMs - playedAtMs).coerceAtLeast(0L)
    return when {
        diff < Minute -> PlayedAgo.JustNow
        diff < Hour -> PlayedAgo.Minutes(diff / Minute)
        diff < Day -> PlayedAgo.Hours(diff / Hour)
        diff < 2 * Day -> PlayedAgo.Yesterday
        else -> PlayedAgo.OnDate(playedAtMs)
    }
}

/** «только что», «5 мин назад», «3 ч назад», «вчера», затем дата вида «27 нояб.». */
@Composable
fun formatPlayedAt(playedAtMs: Long): String = when (val ago = playedAgo(playedAtMs)) {
    PlayedAgo.JustNow -> stringResource(R.string.just_now)
    is PlayedAgo.Minutes -> stringResource(R.string.min_ago, ago.n.toInt())
    is PlayedAgo.Hours -> stringResource(R.string.h_ago, ago.n.toInt())
    PlayedAgo.Yesterday -> stringResource(R.string.yesterday)
    is PlayedAgo.OnDate -> SimpleDateFormat("d MMM", LocalConfiguration.current.locales[0]).format(Date(ago.timeMs))
}

/** «12 раз» / «12 times». */
@Composable
fun timesText(count: Int): String = pluralStringResource(R.plurals.times, count, count)
