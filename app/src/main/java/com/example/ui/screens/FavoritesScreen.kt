package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ChannelEntity
import com.example.ui.components.AliShanTopBar
import com.example.ui.components.ChannelListCard
import com.example.ui.components.EmptyStateView

@Composable
fun FavoritesScreen(
    favorites: List<ChannelEntity>,
    recent: List<ChannelEntity>,
    playingChannelId: Long?,
    onPlayChannel: (ChannelEntity, List<ChannelEntity>) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onClearHistory: () -> Unit,
    onBrowseChannels: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSegment by remember { mutableIntStateOf(0) } // 0=Favorites, 1=Recent
    var showClearDialog by remember { mutableStateOf(false) }

    val activeList = if (selectedSegment == 0) favorites else recent

    Column(modifier = modifier.fillMaxSize()) {
        AliShanTopBar(subtitle = "Favorites & recent history")

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedSegment == 0,
                    onClick = { selectedSegment = 0 },
                    label = { Text("Favorites (${favorites.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("favorites_segment_saved")
                )
                FilterChip(
                    selected = selectedSegment == 1,
                    onClick = { selectedSegment = 1 },
                    label = { Text("Recent (${recent.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("favorites_segment_recent")
                )
            }

            if (selectedSegment == 1 && recent.isNotEmpty()) {
                TextButton(
                    onClick = { showClearDialog = true },
                    modifier = Modifier.testTag("clear_history_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Clear", color = MaterialTheme.colorScheme.error)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (activeList.isEmpty()) {
            EmptyStateView(
                title = if (selectedSegment == 0) "No Favorite Channels Yet" else "No Watch History Yet",
                subtitle = if (selectedSegment == 0) {
                    "Tap the heart icon on any channel to keep your favorite live TV stations right here."
                } else {
                    "Channels you play in Ali Shan IPTV will automatically appear in your recent list."
                },
                actionLabel = "Browse Channels",
                onAction = onBrowseChannels,
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(activeList, key = { it.id }) { channel ->
                    ChannelListCard(
                        channel = channel,
                        isPlayingNow = channel.id == playingChannelId,
                        onClick = { onPlayChannel(channel, activeList) },
                        onToggleFavorite = { onToggleFavorite(channel) }
                    )
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear Watch History?") },
            text = { Text("This removes your recently watched list. Your playlists and favorites stay safe.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearHistory()
                        showClearDialog = false
                    },
                    modifier = Modifier.testTag("confirm_clear_history_button")
                ) {
                    Text(
                        stringResource(R.string.action_clear_history),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            shape = RoundedCornerShape(22.dp)
        )
    }
}
