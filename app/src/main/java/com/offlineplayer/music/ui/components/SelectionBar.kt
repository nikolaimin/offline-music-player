package com.offlineplayer.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.offlineplayer.music.ui.theme.Accent
import com.offlineplayer.music.ui.theme.BlockShape
import com.offlineplayer.music.ui.theme.CardColor
import com.offlineplayer.music.ui.theme.SecondaryFont
import com.offlineplayer.music.ui.theme.SecondaryText
import com.offlineplayer.music.R
import androidx.compose.ui.res.stringResource

/** Панель над мини-плеером: сколько выбрано, «Поделиться» и «Отмена». */
@Composable
fun SelectionBar(count: Int, onShare: () -> Unit, onCancel: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardColor)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.selected_n, count),
            color = Color.White,
            fontFamily = SecondaryFont,
            fontSize = 14.sp,
            modifier = Modifier.weight(1f)
        )
        BarButton(stringResource(R.string.cancel), SecondaryText, onCancel)
        Spacer(modifier = Modifier.width(8.dp))
        BarButton(stringResource(R.string.share), Accent, onShare)
    }
}

@Composable
private fun BarButton(label: String, color: Color, onClick: () -> Unit) {
    Text(
        text = label,
        color = color,
        fontFamily = SecondaryFont,
        fontSize = 13.sp,
        modifier = Modifier
            .clip(BlockShape)
            .background(color.copy(alpha = 0.16f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    )
}
