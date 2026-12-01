package com.offlineplayer.music.ui.components

import com.offlineplayer.music.ui.theme.BlockShape
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.offlineplayer.music.ui.theme.Accent
import com.offlineplayer.music.ui.theme.SecondaryText

private val SortMenuColor = Color(0xFF1B1230)

/**
 * Круглая кнопка сортировки с выпадающим меню. [options] — названия вариантов,
 * [selected] — номер выбранного (отмечается галочкой).
 */
@Composable
fun SortMenuButton(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var open by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(BlockShape)
                .background(Accent.copy(alpha = if (open) 0.24f else 0.14f))
                .clickable { open = true },
            contentAlignment = Alignment.Center
        ) {
            SortIcon(color = Accent)
        }

        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            shape = RoundedCornerShape(16.dp),
            containerColor = SortMenuColor
        ) {
            options.forEachIndexed { index, title ->
                val isSelected = index == selected
                DropdownMenuItem(
                    text = {
                        Text(
                            text = title,
                            color = if (isSelected) Accent else Color.White
                        )
                    },
                    leadingIcon = {
                        Text(
                            text = if (isSelected) "✓" else "",
                            color = Accent,
                            fontSize = 16.sp,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    onClick = {
                        open = false
                        onSelect(index)
                    }
                )
            }
        }
    }
}

/** Значок сортировки: три полоски убывающей длины. */
@Composable
private fun SortIcon(color: Color) {
    Canvas(modifier = Modifier.size(20.dp)) {
        val w = size.width
        val stroke = w * 0.1f
        val rows = listOf(0.2f to 0.9f, 0.5f to 0.65f, 0.8f to 0.4f)
        for ((y, len) in rows) {
            drawLine(
                color = color,
                start = Offset(w * 0.05f, w * y),
                end = Offset(w * (0.05f + len), w * y),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
    }
}
