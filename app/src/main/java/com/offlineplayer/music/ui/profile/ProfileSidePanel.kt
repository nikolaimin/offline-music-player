package com.offlineplayer.music.ui.profile

import com.offlineplayer.music.ui.theme.BlockShape
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.offlineplayer.music.data.MaxProfileNameLength
import com.offlineplayer.music.data.MaxStatusLength
import com.offlineplayer.music.data.Profile
import com.offlineplayer.music.data.cleanUsername
import com.offlineplayer.music.ui.components.CameraIcon
import com.offlineplayer.music.ui.components.CloseIcon
import com.offlineplayer.music.ui.components.TrashIcon
import com.offlineplayer.music.ui.components.UserAvatar
import com.offlineplayer.music.ui.components.appBackground
import com.offlineplayer.music.ui.theme.Accent
import com.offlineplayer.music.ui.theme.Background
import com.offlineplayer.music.ui.theme.SecondaryText
import com.offlineplayer.music.R
import androidx.compose.ui.res.stringResource

private val Violet = Color(0xFF8B5CF6)
private val VioletLight = Color(0xFFA78BFA)
private val LabelColor = Color(0xFFB69CFF)
private val FieldFill = Color.Black.copy(alpha = 0.28f)

/** Насколько нужно сдвинуть палец влево, чтобы панель закрылась свайпом. */
private const val SwipeCloseDistancePx = 80f

/** Доля ширины экрана, которую занимает панель. */
private const val PanelWidthFraction = 0.74f

/**
 * Панель редактирования профиля: плавно выезжает слева поверх приложения примерно на три
 * четверти ширины, на том же фоне, что и остальные экраны. Остальной экран при этом
 * плавно затемняется. Закрывается нажатием на затемнённую область, крестиком, свайпом
 * влево или кнопкой «назад». Поля заполняются заново при каждом открытии.
 */
@Composable
fun ProfileSidePanel(
    visible: Boolean,
    profile: Profile,
    onClose: () -> Unit,
    onSave: (name: String, username: String, status: String) -> Unit,
    onPhotoPicked: (Uri) -> Unit,
    onRemovePhoto: () -> Unit
) {
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onPhotoPicked(uri) }

    val context = LocalContext.current
    var name by remember { mutableStateOf(profile.name) }
    var username by remember { mutableStateOf(profile.username) }
    var status by remember { mutableStateOf(profile.status) }
    var confirmExit by remember { mutableStateOf(false) }

    // Поля заполняются заново при каждом открытии панели.
    LaunchedEffect(visible) {
        if (visible) {
            name = profile.name
            username = profile.username
            status = profile.status
            confirmExit = false
        }
    }

    val canSave = name.isNotBlank() && username.isNotBlank()
    val dirty = name != profile.name || username != profile.username || status != profile.status

    fun save() {
        onSave(name, username, status)
        Toast.makeText(context, context.getString(R.string.profile_saved), Toast.LENGTH_SHORT).show()
        confirmExit = false
        onClose()
    }

    // Любое закрытие (затемнение, крестик, свайп, «назад») проходит через эту проверку.
    val requestClose = { if (dirty) confirmExit = true else onClose() }

    BackHandler(enabled = visible) { requestClose() }

    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            containerColor = Color(0xFF1D1D25),
            title = { Text(stringResource(R.string.save_changes_q), color = Color.White) },
            text = {
                Text(
                    stringResource(R.string.save_changes_msg),
                    color = SecondaryText
                )
            },
            confirmButton = {
                TextButton(enabled = canSave, onClick = { save() }) {
                    Text(stringResource(R.string.save), color = if (canSave) VioletLight else SecondaryText)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    confirmExit = false
                    onClose()
                }) { Text(stringResource(R.string.dont_save), color = Color.White) }
            }
        )
    }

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
                        onClick = requestClose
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
            PanelContent(
                profile = profile,
                name = name,
                username = username,
                status = status,
                canSave = canSave,
                onNameChange = { name = it.take(MaxProfileNameLength) },
                onUsernameChange = { username = cleanUsername(it) },
                onStatusChange = { status = it.take(MaxStatusLength) },
                onClose = requestClose,
                onSave = { save() },
                onPickPhoto = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onRemovePhoto = onRemovePhoto
            )
        }
    }
}

@Composable
private fun PanelContent(
    profile: Profile,
    name: String,
    username: String,
    status: String,
    canSave: Boolean,
    onNameChange: (String) -> Unit,
    onUsernameChange: (String) -> Unit,
    onStatusChange: (String) -> Unit,
    onClose: () -> Unit,
    onSave: () -> Unit,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit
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
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp)
    ) {
        // Шапка: надпись и заголовок слева, кнопка закрытия справа.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.profile_header),
                    color = Violet,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.editing),
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(BlockShape)
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(1.dp, Violet.copy(alpha = 0.35f), BlockShape)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                CloseIcon(color = Color.White, size = 20.dp)
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Фото: аватар слева, кнопки справа.
        Row(verticalAlignment = Alignment.CenterVertically) {
            UserAvatar(
                name = name,
                avatarPath = profile.avatarPath,
                avatarVersion = profile.avatarVersion,
                size = 88.dp
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PhotoButton(text = stringResource(R.string.change_photo), onClick = onPickPhoto) {
                    CameraIcon(color = Color.White, size = 20.dp)
                }
                if (profile.avatarPath != null) {
                    PhotoButton(text = stringResource(R.string.remove_photo), onClick = onRemovePhoto) {
                        TrashIcon(color = Color.White, size = 20.dp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        PanelField(
            value = name,
            onValueChange = onNameChange,
            label = stringResource(R.string.name)
        )

        Spacer(modifier = Modifier.height(18.dp))

        PanelField(
            value = username,
            onValueChange = onUsernameChange,
            label = stringResource(R.string.username),
            prefix = { Text("@", color = Violet, fontSize = 16.sp) }
        )

        Spacer(modifier = Modifier.height(18.dp))

        PanelField(
            value = status,
            onValueChange = onStatusChange,
            label = stringResource(R.string.status),
            placeholder = stringResource(R.string.status),
            singleLine = false
        )

        Spacer(modifier = Modifier.height(28.dp))

        SaveButton(enabled = canSave, onClick = onSave)
    }
}

/** Поле ввода с фиолетовой рамкой и названием на линии рамки. */
@Composable
private fun PanelField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    prefix: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = singleLine,
        maxLines = if (singleLine) 1 else 2,
        textStyle = LocalTextStyle.current.copy(fontSize = 16.sp),
        label = { Text(label) },
        placeholder = placeholder?.let { hint -> { Text(hint, fontSize = 16.sp) } },
        prefix = prefix,
        shape = BlockShape,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedBorderColor = VioletLight,
            unfocusedBorderColor = Violet.copy(alpha = 0.7f),
            focusedLabelColor = LabelColor,
            unfocusedLabelColor = LabelColor,
            focusedPlaceholderColor = SecondaryText,
            unfocusedPlaceholderColor = SecondaryText,
            focusedContainerColor = FieldFill,
            unfocusedContainerColor = FieldFill,
            cursorColor = Accent
        )
    )
}

/** Кнопка-таблетка с контурной рамкой и значком слева. */
@Composable
private fun PhotoButton(
    text: String,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    val shape = BlockShape
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(shape)
            .background(Color.Black.copy(alpha = 0.25f))
            .border(1.dp, Violet.copy(alpha = 0.45f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        icon()
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

/** Главная кнопка: фиолетовый градиент с мягким бликом сверху. */
@Composable
private fun SaveButton(enabled: Boolean, onClick: () -> Unit) {
    val shape = BlockShape
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF7C3AED), Color(0xFF5B21D6), Color(0xFFA78BFA))
                )
            )
            .background(
                Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.18f), Color.Transparent),
                    endY = 90f
                )
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.save),
            color = Color.White.copy(alpha = if (enabled) 1f else 0.4f),
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
