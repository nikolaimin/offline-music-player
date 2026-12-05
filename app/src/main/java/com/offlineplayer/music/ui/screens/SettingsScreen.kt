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
import com.offlineplayer.music.data.AppLanguage
import com.offlineplayer.music.R
import androidx.compose.ui.res.stringResource
import com.offlineplayer.music.data.MusicRepository
import com.offlineplayer.music.data.TrackFingerprint
import com.offlineplayer.music.data.RestoreResult
import com.offlineplayer.music.data.Backup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult

/** Варианты порога длительности: секунды и подпись. */
private val DurationOptions = listOf(1 to R.string.dur_all, 10 to R.string.dur_10s, 30 to R.string.dur_30s, 60 to R.string.dur_1min)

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
    onBlurCoverChange: (Boolean) -> Unit,
    onAutoPlayChange: (Boolean) -> Unit,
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
                text = stringResource(R.string.settings_title),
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
            SectionLabel(stringResource(R.string.section_playback))
            SettingsCard {
                SwitchRow(
                    title = stringResource(R.string.resume_title),
                    subtitle = stringResource(R.string.resume_sub),
                    checked = settings.resumePlayback,
                    onChange = onResumeChange
                )
            }
            SettingsCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.fades_title), color = Color.White, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.fades_sub),
                        color = SecondaryText,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0, 2, 4, 6, 8).map { it to if (it == 0) stringResource(R.string.off) else stringResource(R.string.sec_short, it) }.forEach { (sec, label) ->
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
                    title = stringResource(R.string.normalize_title),
                    subtitle = stringResource(R.string.normalize_sub),
                    checked = settings.normalizeVolume,
                    onChange = onNormalizeChange
                )
            }
            SettingsCard {
                SwitchRow(
                    title = stringResource(R.string.cover_colors_title),
                    subtitle = stringResource(R.string.cover_colors_sub),
                    checked = settings.coverColors,
                    onChange = onCoverColorsChange
                )
            }
            SettingsCard {
                SwitchRow(
                    title = stringResource(R.string.blur_cover_title),
                    subtitle = stringResource(R.string.blur_cover_sub),
                    checked = settings.blurCover,
                    onChange = onBlurCoverChange
                )
            }
            SettingsCard {
                SwitchRow(
                    title = stringResource(R.string.autoplay_title),
                    subtitle = stringResource(R.string.autoplay_sub),
                    checked = settings.autoPlayHeadphones,
                    onChange = onAutoPlayChange
                )
            }
            SettingsCard {
                Column {
                    SwitchRow(
                        title = stringResource(R.string.shake_title),
                        subtitle = stringResource(R.string.shake_sub),
                        checked = settings.shakeEnabled,
                        onChange = onShakeChange
                    )
                    if (settings.shakeEnabled) {
                        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                            Text(stringResource(R.string.sensitivity), color = SecondaryText, fontSize = 13.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(0 to stringResource(R.string.low), 1 to stringResource(R.string.medium), 2 to stringResource(R.string.high)).forEach { (level, label) ->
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

            SectionLabel(stringResource(R.string.section_library))
            SettingsCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.short_files_title), color = Color.White, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.short_files_sub),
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
                                text = stringResource(label),
                                selected = settings.minDurationSec == seconds,
                                onClick = { onMinDurationChange(seconds) }
                            )
                        }
                    }
                }
            }
            SettingsCard {
                ActionRow(
                    title = stringResource(R.string.excluded_folders_title),
                    subtitle = stringResource(R.string.excluded_folders_sub),
                    value = folders.count { it.excluded || it.partlyExcluded }.takeIf { it > 0 }?.toString(),
                    onClick = { foldersOpen = true }
                )
            }

            SectionLabel(stringResource(R.string.section_language))
            SettingsCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.language_title), color = Color.White, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    val activity = context as? android.app.Activity
                    val currentLanguage = remember { AppLanguage.current(context) }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Названия языков — на самих языках, чтобы их узнавали при любом интерфейсе.
                        listOf(
                            AppLanguage.System to stringResource(R.string.language_system),
                            "ru" to "Русский",
                            "en" to "English"
                        ).forEach { (tag, label) ->
                            OptionChip(
                                text = label,
                                selected = currentLanguage == tag,
                                onClick = { if (activity != null) AppLanguage.set(activity, tag) }
                            )
                        }
                    }
                }
            }

            BackupSection()

            SectionLabel(stringResource(R.string.section_data))
            SettingsCard {
                ActionRow(
                    title = stringResource(R.string.clear_stats_title),
                    subtitle = stringResource(R.string.clear_stats_sub),
                    titleColor = Color(0xFFFF8A8A),
                    onClick = { confirmClear = true }
                )
            }

            SectionLabel(stringResource(R.string.section_about))
            SettingsCard {
                Column {
                    InfoRow(title = "Planix", value = versionText)
                    AppLinks.privacyPolicyUrl?.let { url ->
                        ActionRow(title = stringResource(R.string.privacy_policy), onClick = {
                            openLink(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        })
                    }
                    AppLinks.supportEmail?.let { email ->
                        ActionRow(title = stringResource(R.string.contact_support), subtitle = email, onClick = {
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
            title = { Text(stringResource(R.string.clear_stats_q), color = Color.White) },
            text = {
                Text(
                    stringResource(R.string.clear_stats_msg),
                    color = SecondaryText
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    onClearStatistics()
                    Toast.makeText(context, context.getString(R.string.stats_cleared), Toast.LENGTH_SHORT).show()
                }) { Text(stringResource(R.string.clear), color = Color(0xFFFF8A8A)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.cancel), color = Color.White) }
            }
        )
    }
}

private fun openLink(context: android.content.Context, intent: Intent) {
    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, context.getString(R.string.link_failed), Toast.LENGTH_SHORT).show()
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
        title = { Text(stringResource(R.string.exclude_folders), color = Color.White) },
        text = {
            if (folders.isEmpty()) {
                Text(stringResource(R.string.no_music_folders), color = SecondaryText)
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                    folders.forEach { group ->
                        val parent = group.parent
                        if (parent == null) {
                            val entry = group.entries.first()
                            item(key = group.key) {
                                FolderRow(
                                    title = entry.folder.ifEmpty { stringResource(R.string.phone_root) },
                                    subtitle = stringResource(R.string.tracks_n, entry.trackCount),
                                    state = if (entry.excluded) ToggleableState.On else ToggleableState.Off,
                                    onClick = { onToggle(entry.folder, !entry.excluded) }
                                )
                            }
                        } else {
                            val open = group.key in expanded
                            item(key = group.key) {
                                FolderRow(
                                    title = parent.trimEnd('/').substringAfterLast('/'),
                                    subtitle = stringResource(R.string.folders_tracks_n, group.entries.size, group.trackCount),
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
                                        subtitle = stringResource(R.string.tracks_n, entry.trackCount),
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
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.done), color = Accent) }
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

/**
 * Резервная копия: сохранение в файл, который выбирает пользователь (Загрузки, Google Диск,
 * Telegram…), и восстановление с вопросом «заменить или объединить».
 */
@Composable
private fun BackupSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var pendingRestore by remember { mutableStateOf<String?>(null) }
    var restored by remember { mutableStateOf<RestoreResult?>(null) }

    suspend fun library(): List<TrackFingerprint> =
        runCatching { MusicRepository(context).loadTracks(0) }.getOrDefault(emptyList())
            .map { TrackFingerprint(it.id, it.title, it.artist, it.durationMs, it.sizeBytes) }

    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val json = Backup.export(context, library())
                    context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(json.toByteArray()) }
                }.isSuccess
            }
            busy = false
            Toast.makeText(context, context.getString(if (ok) R.string.backup_saved else R.string.backup_failed), Toast.LENGTH_SHORT).show()
        }
    }
    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openInputStream(uri)!!.use { it.readBytes().toString(Charsets.UTF_8) } }.getOrNull()
            }
            if (raw != null && Backup.isBackup(raw)) pendingRestore = raw
            else Toast.makeText(context, context.getString(R.string.backup_not_planix), Toast.LENGTH_SHORT).show()
        }
    }

    fun restore(merge: Boolean) {
        val raw = pendingRestore ?: return
        pendingRestore = null
        busy = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { Backup.restore(context, raw, library(), merge) }.getOrNull()
            }
            busy = false
            if (result != null) restored = result
            else Toast.makeText(context, context.getString(R.string.restore_failed), Toast.LENGTH_SHORT).show()
        }
    }

    SectionLabel(stringResource(R.string.section_backup))
    SettingsCard {
        Column {
            ActionRow(
                title = stringResource(if (busy) R.string.working else R.string.backup_save),
                subtitle = stringResource(R.string.backup_save_sub),
                onClick = {
                    if (!busy) {
                        val date = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
                        saveLauncher.launch("planix-backup-$date.json")
                    }
                }
            )
            ActionRow(
                title = stringResource(R.string.backup_restore),
                subtitle = stringResource(R.string.backup_restore_sub),
                onClick = { if (!busy) openLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }
            )
        }
    }

    if (pendingRestore != null) {
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            containerColor = DialogColor,
            title = { Text(stringResource(R.string.restore_mode_q), color = Color.White) },
            text = { Text(stringResource(R.string.restore_mode_msg), color = SecondaryText) },
            confirmButton = {
                TextButton(onClick = { restore(merge = false) }) { Text(stringResource(R.string.restore_replace), color = Accent) }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { pendingRestore = null }) { Text(stringResource(R.string.cancel), color = SecondaryText) }
                    TextButton(onClick = { restore(merge = true) }) { Text(stringResource(R.string.restore_merge), color = Accent) }
                }
            }
        )
    }

    restored?.let { r ->
        AlertDialog(
            onDismissRequest = { restartApp(context) },
            containerColor = DialogColor,
            title = { Text(stringResource(R.string.restore_done_title), color = Color.White) },
            text = { Text(stringResource(R.string.restore_done_msg, r.matchedTracks, r.totalTracks), color = SecondaryText) },
            confirmButton = {
                TextButton(onClick = { restartApp(context) }) { Text(stringResource(R.string.restart), color = Accent) }
            }
        )
    }
}

/** Перезапуск приложения: все экраны и плеер заново читают восстановленные данные. */
private fun restartApp(context: android.content.Context) {
    val intent = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
    intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK)
    context.startActivity(intent)
    Runtime.getRuntime().exit(0)
}
