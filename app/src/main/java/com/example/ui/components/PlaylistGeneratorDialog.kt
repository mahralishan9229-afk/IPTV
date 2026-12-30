package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.local.ChannelEntity
import com.example.data.parser.M3uParser
import com.example.data.parser.ParsedChannel

@Composable
fun PlaylistGeneratorDialog(
    favoriteChannels: List<ChannelEntity>,
    isSaving: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSavePlaylist: (name: String, channels: List<ParsedChannel>) -> Unit,
    onExportM3u: (suggestedFileName: String, m3uContent: String) -> Unit,
    onCopyM3u: (m3uContent: String) -> Unit,
    onShareM3u: (title: String, m3uContent: String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Builder, 1=Raw M3U
    var playlistName by remember { mutableStateOf("Ali Shan My Playlist") }

    var draftName by remember { mutableStateOf("") }
    var draftGroup by remember { mutableStateOf("General") }
    var draftUrl by remember { mutableStateOf("") }
    var draftLogo by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val draftChannels = remember { mutableStateListOf<ParsedChannel>() }
    var rawM3uText by remember { mutableStateOf("#EXTM3U\n# Generated with Ali Shan IPTV\n") }

    fun syncRawFromBuilder() {
        rawM3uText = M3uParser.generateM3u(draftChannels.toList(), playlistName)
    }

    fun currentResolvedChannels(): List<ParsedChannel> {
        return if (selectedTab == 1) {
            M3uParser.parse(rawM3uText)
        } else {
            draftChannels.toList()
        }
    }

    fun currentM3uText(): String {
        return if (selectedTab == 1) {
            rawM3uText
        } else {
            M3uParser.generateM3u(draftChannels.toList(), playlistName)
        }
    }

    fun suggestedFileName(): String {
        return playlistName
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "ali_shan_playlist" } + ".m3u"
    }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
        focusedLabelColor = MaterialTheme.colorScheme.primary,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        cursorColor = MaterialTheme.colorScheme.primary
    )

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Generate M3U Playlist",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = { if (!isSaving) onDismiss() },
                        modifier = Modifier.testTag("generator_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_cancel),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = playlistName,
                    onValueChange = {
                        playlistName = it
                        if (selectedTab == 0 && draftChannels.isNotEmpty()) syncRawFromBuilder()
                    },
                    label = { Text("Playlist Name") },
                    singleLine = true,
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("generator_playlist_name")
                )

                Spacer(modifier = Modifier.height(12.dp))

                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.primary,
                    indicator = { tabPositions ->
                        if (selectedTab < tabPositions.size) {
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = {
                            if (selectedTab == 1) {
                                val parsed = M3uParser.parse(rawM3uText)
                                draftChannels.clear()
                                draftChannels.addAll(parsed)
                            }
                            selectedTab = 0
                            localError = null
                        },
                        text = { Text("Builder (${draftChannels.size})") },
                        icon = { Icon(Icons.Rounded.PlaylistAdd, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.testTag("generator_tab_builder")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = {
                            if (selectedTab == 0) {
                                syncRawFromBuilder()
                            }
                            selectedTab = 1
                            localError = null
                        },
                        text = { Text("Raw M3U") },
                        icon = { Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.testTag("generator_tab_raw")
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (selectedTab == 0) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            OutlinedTextField(
                                value = draftName,
                                onValueChange = { draftName = it },
                                label = { Text("Channel Name") },
                                placeholder = { Text("e.g. Geo / Ary / Sports HD") },
                                singleLine = true,
                                colors = textFieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("generator_channel_name")
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = draftUrl,
                                onValueChange = {
                                    draftUrl = it
                                    localError = null
                                },
                                label = { Text("Stream URL (http:// or https://)") },
                                placeholder = { Text("https://example.com/live.m3u8") },
                                singleLine = true,
                                colors = textFieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("generator_channel_url")
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = draftGroup,
                                    onValueChange = { draftGroup = it },
                                    label = { Text("Category") },
                                    singleLine = true,
                                    colors = textFieldColors,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("generator_channel_group")
                                )
                                OutlinedTextField(
                                    value = draftLogo,
                                    onValueChange = { draftLogo = it },
                                    label = { Text("Logo (Opt)") },
                                    singleLine = true,
                                    colors = textFieldColors,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("generator_channel_logo")
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val cleanUrl = draftUrl.trim()
                                        if (!M3uParser.isValidStreamUrl(cleanUrl)) {
                                            localError = "Stream URL must start with http:// or https://"
                                            return@Button
                                        }
                                        draftChannels.add(
                                            ParsedChannel(
                                                name = draftName.trim().ifBlank { "Channel ${draftChannels.size + 1}" },
                                                streamUrl = cleanUrl,
                                                groupTitle = draftGroup.trim().ifBlank { "General" },
                                                logoUrl = draftLogo.trim().takeIf { M3uParser.isValidStreamUrl(it) }
                                            )
                                        )
                                        draftName = ""
                                        draftUrl = ""
                                        draftLogo = ""
                                        localError = null
                                        syncRawFromBuilder()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondary,
                                        contentColor = MaterialTheme.colorScheme.onSecondary
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("generator_add_channel_button")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add Channel")
                                }

                                if (favoriteChannels.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = {
                                            val existingUrls = draftChannels.map { it.streamUrl }.toSet()
                                            val additions = favoriteChannels
                                                .filter { it.streamUrl !in existingUrls }
                                                .map {
                                                    ParsedChannel(
                                                        name = it.name,
                                                        streamUrl = it.streamUrl,
                                                        logoUrl = it.logoUrl,
                                                        groupTitle = it.groupTitle,
                                                        userAgent = it.userAgent
                                                    )
                                                }
                                            draftChannels.addAll(additions)
                                            syncRawFromBuilder()
                                            localError = null
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("generator_import_favorites_button")
                                    ) {
                                        Icon(
                                            Icons.Rounded.Favorite,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("+Favs")
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (draftChannels.isEmpty()) {
                        Text(
                            text = "No channels added yet. Add your stream links above or tap +Favs to build your custom M3U playlist.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            draftChannels.forEachIndexed { index, item ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${index + 1}. ${item.name}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${item.groupTitle} • ${item.streamUrl}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                draftChannels.removeAt(index)
                                                syncRawFromBuilder()
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Remove channel",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val parsedCount = remember(rawM3uText) { M3uParser.parse(rawM3uText).size }
                    Text(
                        text = "Detected $parsedCount valid channel(s). Paste or edit #EXTM3U text directly:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = rawM3uText,
                        onValueChange = {
                            rawM3uText = it
                            localError = null
                        },
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        minLines = 8,
                        maxLines = 14,
                        colors = textFieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("generator_raw_m3u_input")
                    )
                }

                val displayError = localError ?: errorMessage
                if (!displayError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = displayError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Export / Copy / Share row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val list = currentResolvedChannels()
                            if (list.isEmpty()) {
                                localError = "Add at least one channel first"
                            } else {
                                onCopyM3u(currentM3uText())
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("generator_copy_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copy")
                    }

                    OutlinedButton(
                        onClick = {
                            val list = currentResolvedChannels()
                            if (list.isEmpty()) {
                                localError = "Add at least one channel first"
                            } else {
                                onShareM3u(playlistName.ifBlank { "Ali Shan Playlist" }, currentM3uText())
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("generator_share_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val list = currentResolvedChannels()
                            if (list.isEmpty()) {
                                localError = "Add at least one channel first"
                            } else {
                                onExportM3u(suggestedFileName(), currentM3uText())
                            }
                        },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("generator_export_file_button")
                    ) {
                        Icon(
                            Icons.Rounded.Download,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save .m3u", color = MaterialTheme.colorScheme.secondary)
                    }

                    Button(
                        onClick = {
                            val list = currentResolvedChannels()
                            if (list.isEmpty()) {
                                localError = "Add at least one channel with a valid http/https URL"
                            } else {
                                localError = null
                                onSavePlaylist(playlistName, list)
                            }
                        },
                        enabled = !isSaving,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("generator_save_app_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text("Save to App")
                        }
                    }
                }
            }
        }
    }
}
