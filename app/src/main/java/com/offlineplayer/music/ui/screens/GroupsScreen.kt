package com.offlineplayer.music.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.offlineplayer.music.ui.components.EmptyState
import com.offlineplayer.music.ui.components.GroupCard
import com.offlineplayer.music.ui.components.ListScrollbar
import com.offlineplayer.music.ui.components.TrackGroup

/** Список альбомов или исполнителей. */
@Composable
fun GroupsScreen(
    groups: List<TrackGroup>,
    emptyText: String,
    onOpen: (TrackGroup) -> Unit
) {
    if (groups.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize()) { EmptyState(emptyText) }
        return
    }
    val listState = rememberLazyListState()
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 6.dp, end = 20.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(groups, key = { it.key }) { group ->
                GroupCard(group = group, onClick = { onOpen(group) })
            }
        }
        ListScrollbar(state = listState, modifier = Modifier.align(Alignment.CenterEnd))
    }
}
