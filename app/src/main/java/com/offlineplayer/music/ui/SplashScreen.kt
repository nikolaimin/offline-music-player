package com.offlineplayer.music.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.offlineplayer.music.R
import com.offlineplayer.music.ui.theme.Accent
import com.offlineplayer.music.ui.theme.Background
import com.offlineplayer.music.ui.theme.SecondaryText
import com.offlineplayer.music.ui.theme.TrackTitleFont
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.res.stringResource

/** Страховка: если инициализация зависнет, заставка всё равно закроется. Обычно не срабатывает. */
private const val FailsafeMs = 8_000L

/**
 * Заставка с логотипом и названием Planix. Элементы появляются по очереди: логотип, название,
 * подпись, затем индикатор. Индикатор показывает настоящий прогресс запуска ([progress] от 0 до 1),
 * а заставка закрывается, как только запуск закончен и вступительная анимация доиграла, без
 * заранее заданной задержки. Фон: облегчённая картинка res/drawable-nodpi/app_background.webp.
 */
@Composable
fun SplashScreen(progress: Float, onFinished: () -> Unit) {
    val currentOnFinished by rememberUpdatedState(onFinished)

    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.92f) }
    val titleAlpha = remember { Animatable(0f) }
    val taglineAlpha = remember { Animatable(0f) }
    val loaderAlpha = remember { Animatable(0f) }
    var introFinished by remember { mutableStateOf(false) }

    // Вступление: каждый следующий элемент стартует чуть позже предыдущего.
    LaunchedEffect(Unit) {
        coroutineScope {
            launch { logoAlpha.animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }
            launch { logoScale.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
            launch {
                delay(250)
                titleAlpha.animateTo(1f, tween(500))
            }
            launch {
                delay(500)
                taglineAlpha.animateTo(1f, tween(500))
            }
            launch {
                delay(750)
                loaderAlpha.animateTo(1f, tween(400))
            }
        }
        introFinished = true
    }

    // Полоса плавно догоняет реальный прогресс запуска.
    val shownProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(350, easing = FastOutSlowInEasing),
        label = "splashProgress"
    )

    val readyToLeave = introFinished && progress >= 1f && shownProgress >= 0.995f
    LaunchedEffect(readyToLeave) {
        if (readyToLeave) currentOnFinished()
    }
    LaunchedEffect(Unit) {
        delay(FailsafeMs)
        currentOnFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            // Заставка перекрывает приложение: нажатия под неё не проходят.
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        Image(
            painter = painterResource(R.drawable.app_background),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(R.drawable.planix_logo),
                contentDescription = null,
                modifier = Modifier
                    .width(220.dp)
                    .graphicsLayer {
                        alpha = logoAlpha.value
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                    }
            )
            Spacer(modifier = Modifier.height(28.dp))
            Text(
                text = "Planix",
                color = Color.White,
                fontFamily = TrackTitleFont,
                fontSize = 44.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 2.sp,
                modifier = Modifier.graphicsLayer { alpha = titleAlpha.value }
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "PLAY  ·  ENJOY  ·  OFFLINE",
                color = Accent,
                fontSize = 12.sp,
                letterSpacing = 3.sp,
                modifier = Modifier.graphicsLayer { alpha = taglineAlpha.value }
            )
        }

        // Индикатор запуска и подпись под ним, внизу экрана.
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 48.dp)
                .graphicsLayer { alpha = loaderAlpha.value },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(160.dp)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(Accent.copy(alpha = 0.18f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(shownProgress)
                        .clip(CircleShape)
                        .background(Accent)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.splash_preparing),
                color = SecondaryText,
                fontSize = 12.sp
            )
        }
    }
}
