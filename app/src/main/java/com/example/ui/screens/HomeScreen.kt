package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ChannelEntity
import com.example.ui.components.AliShanLogoBadge
import com.example.ui.components.AliShanTopBar
import com.example.ui.components.ChannelListCard
import com.example.ui.components.CompactRecentCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LiveIndicatorPill
import com.example.ui.components.tvFocusHighlight

@Composable
fun HomeScreen(
    channels: List<ChannelEntity>,
    recentChannels: List<ChannelEntity>,
    favoriteCount: Int,
    playlistCount: Int,
    categories: List<String>,
    playingChannelId: Long?,
    onPlayChannel: (ChannelEntity, List<ChannelEntity>) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onSelectCategory: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAddSource: () -> Unit,
    onViewAllChannels: () -> Unit,
    modifier: Modifier = Modifier
) {
    val featuredChannel = recentChannels.firstOrNull() ?: channels.firstOrNull()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item(key = "topbar") {
            AliShanTopBar(
                subtitle = stringResource(R.string.brand_owner_credit),
                onSearchClick = onOpenSearch,
                onAddClick = onOpenAddSource
            )
        }

        item(key = "hero_banner") {
            HeroBannerCard(
                featuredChannel = featuredChannel,
                isResume = recentChannels.isNotEmpty(),
                totalChannels = channels.size,
                playlistCount = playlistCount,
                favoriteCount = favoriteCount,
                onWatchClick = {
                    if (featuredChannel != null) {
                        onPlayChannel(featuredChannel, channels)
                    } else {
                        onOpenAddSource()
                    }
                },
                onAddPlaylistClick = onOpenAddSource,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        if (recentChannels.isNotEmpty()) {
            item(key = "recent_header") {
                SectionHeader(
                    title = "Continue Watching",
                    actionLabel = "All",
                    onAction = onViewAllChannels
                )
            }
            item(key = "recent_row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(recentChannels.take(10), key = { it.id }) { channel ->
                        CompactRecentCard(
                            channel = channel,
                            onClick = { onPlayChannel(channel, recentChannels) }
                        )
                    }
                }
            }
        }

        if (categories.size > 1) {
            item(key = "categories_header") {
                SectionHeader(
                    title = "Browse Categories",
                    actionLabel = "Explore",
                    onAction = onViewAllChannels
                )
            }
            item(key = "categories_row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(categories, key = { it }) { category ->
                        FilterChip(
                            selected = category == "All",
                            onClick = { onSelectCategory(category) },
                            label = {
                                Text(
                                    text = category,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = category == "All",
                                borderColor = MaterialTheme.colorScheme.outline,
                                selectedBorderColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("home_category_chip_$category")
                        )
                    }
                }
            }
        }

        item(key = "featured_header") {
            SectionHeader(
                title = "Live & Featured",
                actionLabel = "See All",
                onAction = onViewAllChannels
            )
        }

        if (channels.isEmpty()) {
            item(key = "empty_home") {
                EmptyStateView(
                    title = "Your TV List Is Empty",
                    subtitle = "Add an M3U playlist URL, import a local .m3u file, or add a live stream link to start watching in Ali Shan IPTV.",
                    actionLabel = stringResource(R.string.action_add_playlist),
                    onAction = onOpenAddSource
                )
            }
        } else {
            items(channels.take(12), key = { it.id }) { channel ->
                ChannelListCard(
                    channel = channel,
                    isPlayingNow = channel.id == playingChannelId,
                    onClick = { onPlayChannel(channel, channels) },
                    onToggleFavorite = { onToggleFavorite(channel) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}

@Composable
private fun HeroBannerCard(
    featuredChannel: ChannelEntity?,
    isResume: Boolean,
    totalChannels: Int,
    playlistCount: Int,
    favoriteCount: Int,
    onWatchClick: () -> Unit,
    onAddPlaylistClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_banner)
    } else {
        null
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                )
            )
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10.5f)
        ) {
            AsyncImage(
                model = R.drawable.img_hero_banner,
                contentDescription = stringResource(R.string.cd_hero_banner),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xF0090C12),
                                Color(0xCC090C12),
                                Color(0x45090C12)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LiveIndicatorPill(
                        label = "ALI SHAN TV",
                        color = MaterialTheme.colorScheme.secondary
                    )
                    AliShanLogoBadge(size = 34.dp, borderWidth = 1.dp)
                }

                Column(modifier = Modifier.fillMaxWidth(0.88f)) {
                    Text(
                        text = featuredChannel?.name ?: "Ali Shan IPTV Player",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 2
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (featuredChannel != null) {
                            "${featuredChannel.groupTitle} • Ready to stream"
                        } else {
                            stringResource(R.string.brand_tagline)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onWatchClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .tvFocusHighlight(shape = RoundedCornerShape(14.dp), focusedScale = 1.05f)
                                .testTag("hero_watch_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (featuredChannel != null) {
                                    if (isResume) "Resume" else "Watch Live"
                                } else {
                                    "Add Playlist"
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        if (featuredChannel != null) {
                            OutlinedButton(
                                onClick = onAddPlaylistClick,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color(0x55090C12),
                                    contentColor = MaterialTheme.colorScheme.onBackground
                                ),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .tvFocusHighlight(shape = RoundedCornerShape(14.dp), focusedScale = 1.05f)
                                    .testTag("hero_add_m3u_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("M3U")
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        StatMiniText(value = "$totalChannels", label = "Channels")
                        StatMiniText(value = "$playlistCount", label = "Playlists")
                        StatMiniText(value = "$favoriteCount", label = "Favorites")
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniText(value: String, label: String) {
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        TextButton(
            onClick = onAction,
            modifier = Modifier.testTag("section_action_${title.lowercase().replace(" ", "_")}")
        ) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(2.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
