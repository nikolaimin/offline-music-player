package com.offlineplayer.music.ui.components

import com.offlineplayer.music.ui.theme.BlockShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.offlineplayer.music.data.Track
import com.offlineplayer.music.ui.theme.Accent
import com.offlineplayer.music.ui.theme.SecondaryText
import com.offlineplayer.music.R
import androidx.compose.ui.res.stringResource

private const val MaxTagLength = 100

/**
 * Правка названия, исполнителя и альбома трека в панели, выезжающей снизу.
 * Данные хранятся в приложении, файл не меняется.
 * [isEdited] показывает кнопку возврата к исходным данным из файла.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackEditSheet(
    track: Track,
    isEdited: Boolean,
    onSave: (title: String, artist: String, album: String) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember(track.id) { mutableStateOf(track.title) }
    var artist by remember(track.id) { mutableStateOf(track.artist) }
    var album by remember(track.id) { mutableStateOf(track.album) }
    val canSave = title.isNotBlank()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = DialogColor,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = SecondaryText) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TrackCover(trackId = track.id, size = 56.dp)
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.edit_track),
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.edit_track_note),
                        color = SecondaryText,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(MaxTagLength) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.title), color = SecondaryText) },
                colors = dialogFieldColors()
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = artist,
                onValueChange = { artist = it.take(MaxTagLength) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.artist), color = SecondaryText) },
                colors = dialogFieldColors()
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = album,
                onValueChange = { album = it.take(MaxTagLength) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.album), color = SecondaryText) },
                colors = dialogFieldColors()
            )

            if (isEdited) {
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(onClick = onReset) {
                    Text(stringResource(R.string.restore_original), color = Accent)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = BlockShape,
                    border = BorderStroke(1.dp, SecondaryText.copy(alpha = 0.5f))
                ) {
                    Text(stringResource(R.string.cancel), color = SecondaryText)
                }
                Button(
                    onClick = { onSave(title, artist, album) },
                    enabled = canSave,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = BlockShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Accent,
                        contentColor = Color.Black,
                        disabledContainerColor = Accent.copy(alpha = 0.3f),
                        disabledContentColor = Color.Black.copy(alpha = 0.5f)
                    )
                ) {
                    Text(stringResource(R.string.save), fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
