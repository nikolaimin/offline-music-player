package com.offlineplayer.music.ui.screens

import com.offlineplayer.music.ui.theme.BlockShape
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.offlineplayer.music.data.AppLinks
import com.offlineplayer.music.ui.AppSettings
import com.offlineplayer.music.data.FolderEntry
import androidx.compose.ui.state.ToggleableState
import androidx.compose.material3.TriStateCheckbox
import com.offlineplayer.music.data.FolderGroup
import com.offlineplayer.music.ui.components.DialogColor
import com.offlineplayer.music.ui.components.appBackground
import com.offlineplayer.music.ui.profile.glassSurface
import com.offlineplayer.music.ui.theme.Accent
import com.offlineplayer.music.ui.theme.Background
import com.offlineplayer.music.ui.theme.CardColor
import com.offlineplayer.music.ui.theme.SecondaryText

/** Варианты порога длительности: секунды и подпись. */
private val DurationOptions = listOf(1 to "Все", 10 to "10 с", 30 to "30 с", 60 to "1 мин")

/**
 * Экран настроек: воспроизведение, библиотека, данные и «О приложении».
 * Открывается поверх приложения из боковой панели, оформление как у экрана эквалайзера.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    folders: List<FolderGroup>,
    versionText: String,
    onClose: () -> Unit,
    onResumeChange: (Boolean) -> Unit,
    onMinDurationChange: (Int) -> Unit,
    onCrossfadeChange: (Int) -> Unit,
    onNormalizeChange: (Boolean) -> Unit,
    onShakeChange: (Boolean) -> Unit,
    onCoverColorsChange: (Boolean) -> Unit,
    onShakeSensitivityChange: (Int) -> Unit,
    onFolderExcluded: (folder: String, excluded: Boolean) -> Unit,
    onFolderTreeExcluded: (parent: String, excluded: Boolean) -> Unit,
    onClearStatistics: () -> Unit
) {
    val context = LocalContext.current
    var foldersOpen by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .appBackground()
            .systemBarsPadding()
            .padding(horizontal = 24.dp)
    ) {
        // Верхняя строка: закрыть и заголовок.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoundButton(text = "⌄", size = 44.dp, textSize = 26, onClick = onClose)
            Text(
                text = "НАСТРОЙКИ",
                color = Accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 2.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(44.dp))
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SectionLabel("ВОСПРОИЗВЕДЕНИЕ")
            SettingsCard {
                SwitchRow(
                    title = "Продолжать с места остановки",
                    subtitle = "При запуске вернуть последний трек и позицию",
                    checked = settings.resumePlayback,
                    onChange = onResumeChange
                )
            }
            SettingsCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Плавные переходы", color = Color.White, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Трек мягко затихает в конце, а следующий плавно нарастает",
                        color = SecondaryText,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0 to "Выкл", 2 to "2 с", 4 to "4 с", 6 to "6 с", 8 to "8 с").forEach { (sec, label) ->
                            OptionChip(
                                text = label,
                                selected = settings.crossfadeSec == sec,
                                onClick = { onCrossfadeChange(sec) }
                            )
                        }
                    }
                }
            }
            SettingsCard {
                SwitchRow(
                    title = "Выравнивание громкости",
                    subtitle = "Громкие треки звучат тише, чтобы громкость не скакала. Работает для файлов с тегами ReplayGain",
                    checked = settings.normalizeVolume,
                    onChange = onNormalizeChange
                )
            }
            SettingsCard {
                SwitchRow(
                    title = "Цвет плеера под обложку",
                    subtitle = "Фон и кнопки плеера окрашиваются в главный цвет обложки трека",
                    checked = settings.coverColors,
                    onChange = onCoverColorsChange
                )
            }
            SettingsCard {
                Column {
                    SwitchRow(
                        title = "Встряхнуть — следующий трек",
                        subtitle = "Встряхните телефон два раза подряд, когда экран включён",
                        checked = settings.shakeEnabled,
                        onChange = onShakeChange
                    )
                    if (settings.shakeEnabled) {
                        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                            Text("Чувствительность", color = SecondaryText, fontSize = 13.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(0 to "Низкая", 1 to "Средняя", 2 to "Высокая").forEach { (level, label) ->
                                    OptionChip(
                                        text = label,
                                        selected = settings.shakeSensitivity == level,
                                        onClick = { onShakeSensitivityChange(level) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            SectionLabel("БИБЛИОТЕКА")
            SettingsCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Короткие файлы", color = Color.White, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Скрывать треки короче выбранного времени (голосовые заметки, рингтоны)",
                        color = SecondaryText,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DurationOptions.forEach { (seconds, label) ->
                            OptionChip(
                                text = label,
                                selected = settings.minDurationSec == seconds,
                                onClick = { onMinDurationChange(seconds) }
                            )
                        }
                    }
                }
            }
            SettingsCard {
                ActionRow(
                    title = "Исключённые папки",
                    subtitle = "Не показывать музыку из выбранных папок",
                    value = folders.count { it.excluded || it.partlyExcluded }.takeIf { it > 0 }?.toString(),
                    onClick = { foldersOpen = true }
                )
            }

            SectionLabel("ДАННЫЕ")
            SettingsCard {
                ActionRow(
                    title = "Очистить статистику",
                    subtitle = "Прослушивания, история и достижения. Избранное и плейлисты не затрагиваются",
                    titleColor = Color(0xFFFF8A8A),
                    onClick = { confirmClear = true }
                )
            }

            SectionLabel("О ПРИЛОЖЕНИИ")
            SettingsCard {
                Column {
                    InfoRow(title = "Planix", value = versionText)
                    AppLinks.privacyPolicyUrl?.let { url ->
                        ActionRow(title = "Политика конфиденциальности", onClick = {
                            openLink(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        })
                    }
                    AppLinks.supportEmail?.let { email ->
                        ActionRow(title = "Связаться с поддержкой", subtitle = email, onClick = {
                            openLink(context, Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email")))
                        })
                    }
                }
            }
        }
    }

    if (foldersOpen) {
        FoldersDialog(
            folders = folders,
            onToggle = onFolderExcluded,
            onToggleTree = onFolderTreeExcluded,
            onDismiss = { foldersOpen = false }
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = DialogColor,
            title = { Text("Очистить статистику?", color = Color.White) },
            text = {
                Text(
                    "Число прослушиваний, история и достижения будут стёрты. Это нельзя отменить.",
                    color = SecondaryText
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    onClearStatistics()
                    Toast.makeText(context, "Статистика очищена", Toast.LENGTH_SHORT).show()
                }) { Text("Очистить", color = Color(0xFFFF8A8A)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Отмена", color = Color.White) }
            }
        )
    }
}

private fun openLink(context: android.content.Context, intent: Intent) {
    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "Не удалось открыть ссылку", Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = Accent,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 1.5.sp,
        modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 2.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().glassSurface()) { content() }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, color = SecondaryText, fontSize = 13.sp)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Accent,
                uncheckedThumbColor = SecondaryText,
                uncheckedTrackColor = CardColor,
                uncheckedBorderColor = SecondaryText
            )
        )
    }
}

@Composable
private fun ActionRow(
    title: String,
    onClick: () -> Unit,
    subtitle: String? = null,
    value: String? = null,
    titleColor: Color = Color.White
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = titleColor, fontSize = 16.sp)
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, color = SecondaryText, fontSize = 13.sp)
            }
        }
        if (value != null) {
            Spacer(modifier = Modifier.width(12.dp))
            Text(value, color = Accent, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun InfoRow(title: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = Color.White, fontSize = 16.sp, modifier = Modifier.weight(1f))
        Text(value, color = SecondaryText, fontSize = 13.sp)
    }
}

@Composable
private fun OptionChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val shape = BlockShape
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) Accent else Accent.copy(alpha = 0.16f))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) Background else Accent,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * Список папок с музыкой: отмеченные не показываются в библиотеке. Подпапки одного родителя
 * (например, недельные папки голосовых WhatsApp) свёрнуты в одну строку. Изменения применяются сразу.
 */
@Composable
private fun FoldersDialog(
    folders: List<FolderGroup>,
    onToggle: (folder: String, excluded: Boolean) -> Unit,
    onToggleTree: (parent: String, excluded: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var expanded by remember { mutableStateOf(setOf<String>()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DialogColor,
        title = { Text("Исключить папки", color = Color.White) },
        text = {
            if (folders.isEmpty()) {
                Text("Папки с музыкой пока не найдены.", color = SecondaryText)
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                    folders.forEach { group ->
                        val parent = group.parent
                        if (parent == null) {
                            val entry = group.entries.first()
                            item(key = group.key) {
                                FolderRow(
                                    title = entry.folder.ifEmpty { "Память телефона (корень)" },
                                    subtitle = "треков: ${entry.trackCount}",
                                    state = if (entry.excluded) ToggleableState.On else ToggleableState.Off,
                                    onClick = { onToggle(entry.folder, !entry.excluded) }
                                )
                            }
                        } else {
                            val open = group.key in expanded
                            item(key = group.key) {
                                FolderRow(
                                    title = parent.trimEnd('/').substringAfterLast('/'),
                                    subtitle = "папок: ${group.entries.size} · треков: ${group.trackCount}",
                                    path = parent,
                                    state = when {
                                        group.excluded -> ToggleableState.On
                                        group.partlyExcluded -> ToggleableState.Indeterminate
                                        else -> ToggleableState.Off
                                    },
                                    onClick = { onToggleTree(parent, !group.excluded) },
                                    expandable = group.entries.isNotEmpty(),
                                    expanded = open,
                                    onExpand = {
                                        expanded = if (open) expanded - group.key else expanded + group.key
                                    }
                                )
                            }
                            if (open) {
                                items(group.entries, key = { "${group.key}/${it.folder}" }) { entry ->
                                    FolderRow(
                                        title = entry.folder.removePrefix(parent).trimEnd('/'),
                                        subtitle = "треков: ${entry.trackCount}",
                                        state = if (entry.excluded) ToggleableState.On else ToggleableState.Off,
                                        // Пока исключена вся группа, отдельные подпапки не меняются.
                                        enabled = !group.treeExcluded,
                                        indent = true,
                                        onClick = { onToggle(entry.folder, !entry.excluded) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Готово", color = Accent) }
        }
    )
}

@Composable
private fun FolderRow(
    title: String,
    subtitle: String,
    state: ToggleableState,
    onClick: () -> Unit,
    path: String? = null,
    enabled: Boolean = true,
    indent: Boolean = false,
    expandable: Boolean = false,
    expanded: Boolean = false,
    onExpand: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (indent) 24.dp else 0.dp)
            .clickable(enabled = enabled, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TriStateCheckbox(
            state = state,
            onClick = if (enabled) onClick else null,
            enabled = enabled,
            colors = CheckboxDefaults.colors(
                checkedColor = Accent,
                uncheckedColor = SecondaryText,
                checkmarkColor = Background,
                disabledCheckedColor = Accent.copy(alpha = 0.4f)
            )
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 14.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (path != null) {
                Text(
                    text = path,
                    color = SecondaryText.copy(alpha = 0.7f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(text = subtitle, color = SecondaryText, fontSize = 12.sp)
        }
        if (expandable) {
            Text(
                text = if (expanded) "⌃" else "⌄",
                color = SecondaryText,
                fontSize = 20.sp,
                modifier = Modifier
                    .clip(BlockShape)
                    .clickable(onClick = onExpand)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}
