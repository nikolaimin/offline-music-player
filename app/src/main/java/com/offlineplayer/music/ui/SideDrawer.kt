package com.offlineplayer.music.ui

import com.offlineplayer.music.ui.theme.BlockShape
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.offlineplayer.music.R
import com.offlineplayer.music.data.Profile
import com.offlineplayer.music.ui.components.CloseIcon
import com.offlineplayer.music.ui.components.UserAvatar
import com.offlineplayer.music.ui.components.appBackground
import com.offlineplayer.music.ui.profile.glassSurface
import com.offlineplayer.music.ui.theme.Accent
import com.offlineplayer.music.ui.theme.Background
import com.offlineplayer.music.ui.theme.IconTile
import com.offlineplayer.music.ui.theme.SecondaryText
import com.offlineplayer.music.ui.theme.TrackTitleFont
import kotlinx.coroutines.delay
import androidx.compose.ui.res.stringResource

/** Насколько нужно сдвинуть палец влево, чтобы панель закрылась свайпом. */
private const val SwipeCloseDistancePx = 80f

/** Доля ширины экрана, которую занимает панель. */
private const val PanelWidthFraction = 0.82f

/** Пауза перед появлением первого пункта и шаг между пунктами. */
private const val ItemsStartDelayMs = 120L
private const val ItemsStepMs = 45L

/**
 * Пункт боковой панели. Новые разделы подключаются добавлением записи в список в MusicPlayerApp:
 * [id] нужен для подсветки текущего раздела, [comingSoon] показывает пункт приглушённым,
 * пока сам раздел не готов (нажатие при этом ничего не открывает).
 */
data class DrawerEntry(
    val id: String,
    val title: String,
    val icon: @Composable (tint: Color) -> Unit,
    val comingSoon: Boolean = false,
    /** Короткая пометка состояния под названием (например, «Включён»). */
    val subtitle: String? = null
)

/**
 * Боковая панель: плавно выезжает слева поверх приложения, остальной экран затемняется.
 * Закрывается нажатием на затемнение, крестиком, свайпом влево или кнопкой «назад».
 * Оформление и механика те же, что у панели профиля.
 *
 * Содержимое: заголовок (логотип, название, слоган), карточка профиля, основные разделы
 * ([entries]) и нижний блок ([footerEntries]) с версией приложения.
 */
@Composable
fun SideDrawer(
    visible: Boolean,
    profile: Profile,
    entries: List<DrawerEntry>,
    footerEntries: List<DrawerEntry>,
    selectedId: String?,
    versionText: String,
    onClose: () -> Unit,
    onOpenProfile: () -> Unit,
    onSelect: (DrawerEntry) -> Unit
) {
    BackHandler(enabled = visible, onBack = onClose)

    Box(modifier = Modifier.fillMaxSize()) {
        // Затемнение остального экрана: нажатие по нему закрывает панель.
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(300)),
            exit = fadeOut(tween(240))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClose
                    )
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(tween(340, easing = FastOutSlowInEasing)) { -it } +
                fadeIn(tween(220)),
            exit = slideOutHorizontally(tween(260, easing = FastOutSlowInEasing)) { -it } +
                fadeOut(tween(220))
        ) {
            DrawerContent(
                profile = profile,
                entries = entries,
                footerEntries = footerEntries,
                selectedId = selectedId,
                versionText = versionText,
                onClose = onClose,
                onOpenProfile = onOpenProfile,
                onSelect = onSelect
            )
        }
    }
}

@Composable
private fun DrawerContent(
    profile: Profile,
    entries: List<DrawerEntry>,
    footerEntries: List<DrawerEntry>,
    selectedId: String?,
    versionText: String,
    onClose: () -> Unit,
    onOpenProfile: () -> Unit,
    onSelect: (DrawerEntry) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth(PanelWidthFraction)
            .widthIn(max = 360.dp)
            .clip(RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp))
            .background(Background)
            .appBackground()
            // Касания внутри панели не должны доходить до затемнения и закрывать её.
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .pointerInput(Unit) {
                var total = 0f
                detectHorizontalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = { if (total < -SwipeCloseDistancePx) onClose() },
                    onHorizontalDrag = { _, delta -> total += delta }
                )
            }
            .systemBarsPadding()
    ) {
        // Верх и основные разделы прокручиваются, если не помещаются (маленький экран, крупный шрифт).
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 20.dp)
        ) {
            Staggered(index = 0) { DrawerHeader(onClose = onClose) }

            Spacer(modifier = Modifier.height(22.dp))

            Staggered(index = 1) {
                ProfileCard(profile = profile, onClick = onOpenProfile)
            }

            Spacer(modifier = Modifier.height(18.dp))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                entries.forEachIndexed { i, entry ->
                    Staggered(index = 2 + i) {
                        DrawerRow(
                            entry = entry,
                            selected = entry.id == selectedId,
                            onClick = { onSelect(entry) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // Нижний блок закреплён внизу панели.
        Staggered(index = 2 + entries.size) {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color.White.copy(alpha = 0.08f))
                )
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    footerEntries.forEach { entry ->
                        DrawerRow(
                            entry = entry,
                            selected = entry.id == selectedId,
                            onClick = { onSelect(entry) }
                        )
                    }
                }
                Text(
                    text = versionText,
                    color = SecondaryText,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(start = 12.dp, top = 12.dp, bottom = 18.dp)
                )
            }
        }
    }
}

/** Содержимое плавно проявляется и чуть сдвигается слева; каждый следующий блок позже предыдущего. */
@Composable
private fun Staggered(index: Int, content: @Composable () -> Unit) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(ItemsStartDelayMs + ItemsStepMs * index)
        progress.animateTo(1f, tween(320, easing = FastOutSlowInEasing))
    }
    Box(
        modifier = Modifier.graphicsLayer {
            alpha = progress.value
            translationX = (1f - progress.value) * -24.dp.toPx()
        }
    ) { content() }
}

/** Логотип, название и слоган слева, кнопка закрытия справа. */
@Composable
private fun DrawerHeader(onClose: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Image(
            painter = painterResource(R.drawable.planix_logo),
            contentDescription = null,
            modifier = Modifier.size(52.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Planix",
                color = Color.White,
                fontFamily = TrackTitleFont,
                fontSize = 26.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "PLAY · ENJOY · OFFLINE",
                color = Accent,
                fontSize = 10.sp,
                letterSpacing = 1.5.sp,
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(BlockShape)
                .background(Color.White.copy(alpha = 0.06f))
                .border(1.dp, Accent.copy(alpha = 0.35f), BlockShape)
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center
        ) {
            CloseIcon(color = Color.White, size = 20.dp)
        }
    }
}

/** Карточка владельца приложения: аватар, имя и @имя пользователя. Нажатие открывает профиль. */
@Composable
private fun ProfileCard(profile: Profile, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glassSurface()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        UserAvatar(
            name = profile.name,
            avatarPath = profile.avatarPath,
            avatarVersion = profile.avatarVersion,
            size = 52.dp
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = profile.name,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "@${profile.username}",
                color = Accent,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Строка раздела: значок в плитке и название; текущий раздел подсвечен, «скоро» приглушён. */
@Composable
private fun DrawerRow(entry: DrawerEntry, selected: Boolean, onClick: () -> Unit) {
    val shape = BlockShape
    val dimmed = entry.comingSoon
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .then(if (selected) Modifier.glassSurface() else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(BlockShape)
                .background(IconTile.copy(alpha = if (selected) 1f else 0.6f)),
            contentAlignment = Alignment.Center
        ) {
            entry.icon(if (dimmed) SecondaryText else if (selected) Accent else Color.White)
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.title,
                color = if (dimmed) SecondaryText else Color.White,
                fontSize = 16.sp,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (entry.subtitle != null) {
                Text(
                    text = entry.subtitle,
                    color = Accent,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (dimmed) {
            Text(text = stringResource(R.string.soon), color = SecondaryText, fontSize = 11.sp, letterSpacing = 0.5.sp)
            Spacer(modifier = Modifier.width(4.dp))
        }
    }
}
