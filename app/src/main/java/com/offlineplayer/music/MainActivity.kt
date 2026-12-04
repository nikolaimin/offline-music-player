package com.offlineplayer.music

import android.content.Context
import android.os.Bundle
import com.offlineplayer.music.data.AppLanguage
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.offlineplayer.music.ui.MainViewModel
import com.offlineplayer.music.ui.MusicPlayerApp
import com.offlineplayer.music.ui.SplashScreen
import com.offlineplayer.music.ui.hasAudioPermission
import com.offlineplayer.music.ui.theme.OfflinePlayerTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Заглушка «ещё не готово» для шагов запуска, пока ViewModel не создана. */
private val NotReady: StateFlow<Boolean> = MutableStateFlow(false)

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    // Выбранный в настройках язык (на Android 12 и ниже).
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Без доступа к музыке библиотеку при запуске грузить не из чего: этот шаг считается готовым.
        val libraryNeeded = hasAudioPermission(this)

        setContent {
            OfflinePlayerTheme {
                // Заставка показывается один раз за запуск и переживает поворот экрана.
                var splashDone by rememberSaveable { mutableStateOf(false) }

                // Приложение под заставкой собирается после её первого кадра, чтобы она появилась сразу.
                var appComposed by remember { mutableStateOf(splashDone) }
                LaunchedEffect(Unit) {
                    if (!appComposed) {
                        withFrameNanos { }
                        appComposed = true
                    }
                }

                // Три настоящих шага запуска: данные приложения, связь с плеером, первая загрузка музыки.
                val vm = if (appComposed) viewModel else null
                val playerReady by (vm?.playerReady ?: NotReady).collectAsStateWithLifecycle()
                val libraryLoaded by (vm?.libraryLoaded ?: NotReady).collectAsStateWithLifecycle()
                val steps = (if (vm != null) 1 else 0) +
                    (if (playerReady) 1 else 0) +
                    (if (libraryLoaded || !libraryNeeded) 1 else 0)

                Box(modifier = Modifier.fillMaxSize()) {
                    if (appComposed) MusicPlayerApp(viewModel)

                    AnimatedVisibility(
                        visible = !splashDone,
                        exit = fadeOut(tween(450))
                    ) {
                        SplashScreen(
                            progress = steps / 3f,
                            onFinished = { splashDone = true }
                        )
                    }
                }
            }
        }
    }
}
