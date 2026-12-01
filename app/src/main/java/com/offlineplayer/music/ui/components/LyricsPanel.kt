package com.offlineplayer.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Canvas
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.offlineplayer.music.ui.theme.Accent
import com.offlineplayer.music.ui.theme.BlockShape
import com.offlineplayer.music.ui.theme.CardColor
import com.offlineplayer.music.ui.theme.SecondaryFont
import com.offlineplayer.music.ui.theme.SecondaryText

/** Значок «текст»: строки разной длины. */
@Composable
fun LyricsIcon(color: Color, size: Dp = 22.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val h = this.size.height / 12f
        val rows = listOf(2.5f to 1f, 5.5f to 0.78f, 8.5f to 1f)
        val extra = 11f to 0.5f
        (rows + extra).forEach { (y, frac) ->
            drawRoundRect(
                color = color,
                topLeft = Offset(this.size.width * 0.1f, y * h - h / 2f),
                size = Size(this.size.width * 0.8f * frac, h * 1.1f),
                cornerRadius = CornerRadius(h, h)
            )
        }
    }
}

/**
 * Текст песни текущего трека. Если текста нет, предлагает добавить свой; кнопка «Изменить»
 * открывает редактор. Сохранение — через [onSave] (пустой текст удаляет запись).
 */
@Composable
fun LyricsPanel(
    text: String,
    onSave: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var editing by remember { mutableStateOf(false) }
    var draft by remember(editing) { mutableStateOf(text) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .clip(BlockShape)
            .background(CardColor.copy(alpha = 0.72f))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Текст песни",
                color = Accent,
                fontFamily = SecondaryFont,
                fontSize = 13.sp,
                modifier = Modifier.weight(1f)
            )
            if (editing) {
                PanelAction("Отмена", SecondaryText) { editing = false }
                Spacer(modifier = Modifier.size(8.dp))
                PanelAction("Сохранить", Accent) {
                    onSave(draft)
                    editing = false
                }
            } else {
                PanelAction(if (text.isBlank()) "Добавить" else "Изменить", Accent) { editing = true }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        when {
            editing -> BasicTextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                textStyle = TextStyle(color = Color.White, fontSize = 16.sp, lineHeight = 26.sp),
                cursorBrush = SolidColor(Accent),
                decorationBox = { inner ->
                    Box {
                        if (draft.isEmpty()) {
                            Text("Вставьте или напишите текст песни", color = SecondaryText, fontSize = 16.sp)
                        }
                        inner()
                    }
                }
            )
            text.isBlank() -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Для этого трека текста пока нет.\nНажмите «Добавить», чтобы вставить свой.",
                    color = SecondaryText,
                    fontFamily = SecondaryFont,
                    fontSize = 14.sp,
                    lineHeight = 22.sp
                )
            }
            else -> Text(
                text = text,
                color = Color.White,
                fontSize = 17.sp,
                lineHeight = 28.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            )
        }
    }
}

@Composable
private fun PanelAction(label: String, color: Color, onClick: () -> Unit) {
    Text(
        text = label,
        color = color,
        fontFamily = SecondaryFont,
        fontSize = 13.sp,
        modifier = Modifier
            .clip(BlockShape)
            .background(color.copy(alpha = 0.14f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    )
}
