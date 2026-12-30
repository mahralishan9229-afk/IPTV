package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.ChannelEntity
import com.example.data.local.IptvDao
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistSourceType
import com.example.data.parser.M3uParser
import com.example.data.parser.ParsedChannel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

class IptvRepository(
    private val context: Context,
    private val dao: IptvDao
) {
    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    val playlists: Flow<List<PlaylistEntity>> = dao.observePlaylists()
    val activeChannels: Flow<List<ChannelEntity>> = dao.observeActiveChannels()
    val favoriteChannels: Flow<List<ChannelEntity>> = dao.observeFavoriteChannels()
    val recentChannels: Flow<List<ChannelEntity>> = dao.observeRecentChannels()

    suspend fun ensureStarterStreamsSeeded() = withContext(Dispatchers.IO) {
        if (dao.getPlaylistCount() > 0) return@withContext

        val starterStreams = listOf(
            ParsedChannel(
                name = "Mux HD Showcase (Live Test)",
                streamUrl = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
                groupTitle = "Movies & Demo"
            ),
            ParsedChannel(
                name = "Apple fMP4 Cinema HLS",
                streamUrl = "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8",
                groupTitle = "HD Test"
            ),
            ParsedChannel(
                name = "Tears of Steel (Open Sci-Fi)",
                streamUrl = "https://demo.unified-streaming.com/k8s/features/stable/video/tears-of-steel/tears-of-steel.ism/.m3u8",
                groupTitle = "Movies & Demo"
            ),
            ParsedChannel(
                name = "Sintel — Blender Open Movie",
                streamUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
                groupTitle = "Movies & Demo"
            ),
            ParsedChannel(
                name = "Elephants Dream HD",
                streamUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
                groupTitle = "Animation"
            ),
            ParsedChannel(
                name = "Action Fire Reel",
                streamUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
                groupTitle = "Entertainment"
            ),
            ParsedChannel(
                name = "Ocean & Nature 4K Sample",
                streamUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4",
                groupTitle = "Nature"
            ),
            ParsedChannel(
                name = "Cinema Spotlight Reel",
                streamUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerFun.mp4",
                groupTitle = "Entertainment"
            )
        )

        val playlistId = dao.insertPlaylist(
            PlaylistEntity(
                name = "Ali Shan Starter Streams",
                url = null,
                sourceType = PlaylistSourceType.STARTER.name,
                channelCount = starterStreams.size,
                lastUpdated = System.currentTimeMillis(),
                isActive = true
            )
        )

        dao.insertChannels(
            starterStreams.map { parsed ->
                ChannelEntity(
                    playlistId = playlistId,
                    name = parsed.name,
                    streamUrl = parsed.streamUrl,
                    logoUrl = parsed.logoUrl,
                    groupTitle = parsed.groupTitle,
                    userAgent = parsed.userAgent
                )
            }
        )
    }

    suspend fun addRemotePlaylist(name: String, rawUrl: String): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = rawUrl.trim()
                if (!M3uParser.isValidStreamUrl(url)) {
                    throw IllegalArgumentException("Please enter a valid http:// or https:// URL")
                }
                val content = downloadText(url)
                val parsed = M3uParser.parse(content)
                if (parsed.isEmpty()) {
                    throw IllegalStateException("No playable channels found in this M3U playlist")
                }

                val playlistId = dao.insertPlaylist(
                    PlaylistEntity(
                        name = name.trim().ifBlank { "My IPTV Playlist" },
                        url = url,
                        sourceType = PlaylistSourceType.REMOTE_M3U.name,
                        channelCount = parsed.size,
                        lastUpdated = System.currentTimeMillis(),
                        isActive = true
                    )
                )

                dao.insertChannels(parsed.map { it.toEntity(playlistId) })
                parsed.size
            }
        }

    suspend fun importLocalPlaylist(name: String, uri: Uri): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                val content = context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.bufferedReader().readText()
                } ?: throw IOException("Unable to read selected file")

                val parsed = M3uParser.parse(content)
                if (parsed.isEmpty()) {
                    throw IllegalStateException("No playable streams found in this file")
                }

                val playlistId = dao.insertPlaylist(
                    PlaylistEntity(
                        name = name.trim().ifBlank { "Imported M3U" },
                        url = null,
                        sourceType = PlaylistSourceType.LOCAL_M3U.name,
                        channelCount = parsed.size,
                        lastUpdated = System.currentTimeMillis(),
                        isActive = true
                    )
                )

                dao.insertChannels(parsed.map { it.toEntity(playlistId) })
                parsed.size
            }
        }

    suspend fun refreshRemotePlaylist(playlistId: Long): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                val playlist = dao.getPlaylistById(playlistId)
                    ?: throw IllegalStateException("Playlist not found")
                val url = playlist.url
                    ?: throw IllegalStateException("This playlist has no remote URL to refresh")

                val content = downloadText(url)
                val parsed = M3uParser.parse(content)
                if (parsed.isEmpty()) {
                    throw IllegalStateException("Refreshed playlist contains no valid channels")
                }

                dao.replacePlaylistChannels(
                    playlistId = playlistId,
                    newChannels = parsed.map { it.toEntity(playlistId) },
                    updatedAt = System.currentTimeMillis()
                )
                parsed.size
            }
        }

    suspend fun addSingleChannel(
        name: String,
        streamUrl: String,
        groupTitle: String,
        logoUrl: String?
    ): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUrl = streamUrl.trim()
            if (!M3uParser.isValidStreamUrl(cleanUrl)) {
                throw IllegalArgumentException("Stream URL must start with http:// or https://")
            }

            val playlistId = findOrCreateManualPlaylistId()

            val channelId = dao.insertChannel(
                ChannelEntity(
                    playlistId = playlistId,
                    name = name.trim().ifBlank { "Custom Stream" },
                    streamUrl = cleanUrl,
                    logoUrl = logoUrl?.trim()?.takeIf { M3uParser.isValidStreamUrl(it) },
                    groupTitle = groupTitle.trim().ifBlank { "Custom Streams" }
                )
            )
            val count = dao.getChannelsForPlaylist(playlistId).size
            dao.updatePlaylistMeta(playlistId, count, System.currentTimeMillis())
            channelId
        }
    }

    private suspend fun findOrCreateManualPlaylistId(): Long {
        val existingId = manualPlaylistIdCache
        if (existingId != null && dao.getPlaylistById(existingId) != null) {
            return existingId
        }
        val newId = dao.insertPlaylist(
            PlaylistEntity(
                name = "My Custom Streams",
                url = null,
                sourceType = PlaylistSourceType.MANUAL.name,
                channelCount = 0,
                lastUpdated = System.currentTimeMillis(),
                isActive = true
            )
        )
        manualPlaylistIdCache = newId
        return newId
    }

    @Volatile
    private var manualPlaylistIdCache: Long? = null

    suspend fun setPlaylistActive(playlistId: Long, isActive: Boolean) =
        withContext(Dispatchers.IO) {
            dao.setPlaylistActive(playlistId, isActive)
        }

    suspend fun deletePlaylist(playlistId: Long) = withContext(Dispatchers.IO) {
        dao.deletePlaylistById(playlistId)
        if (manualPlaylistIdCache == playlistId) {
            manualPlaylistIdCache = null
        }
    }

    suspend fun toggleFavorite(channel: ChannelEntity) = withContext(Dispatchers.IO) {
        dao.updateFavorite(channel.id, !channel.isFavorite)
    }

    suspend fun markWatched(channelId: Long) = withContext(Dispatchers.IO) {
        dao.markWatched(channelId, System.currentTimeMillis())
    }

    suspend fun saveGeneratedPlaylist(
        name: String,
        channels: List<ParsedChannel>
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val validChannels = channels.filter { M3uParser.isValidStreamUrl(it.streamUrl) }
            if (validChannels.isEmpty()) {
                throw IllegalArgumentException("Add at least one valid http:// or https:// stream URL")
            }
            val playlistId = dao.insertPlaylist(
                PlaylistEntity(
                    name = name.trim().ifBlank { "Ali Shan Custom Playlist" },
                    url = null,
                    sourceType = PlaylistSourceType.GENERATED.name,
                    channelCount = validChannels.size,
                    lastUpdated = System.currentTimeMillis(),
                    isActive = true
                )
            )
            dao.insertChannels(validChannels.map { it.toEntity(playlistId) })
            validChannels.size
        }
    }

    suspend fun buildPlaylistM3u(playlistId: Long): Result<Pair<String, String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val playlist = dao.getPlaylistById(playlistId)
                    ?: throw IllegalStateException("Playlist not found")
                val channels = dao.getChannelsForPlaylist(playlistId).map {
                    ParsedChannel(
                        name = it.name,
                        streamUrl = it.streamUrl,
                        logoUrl = it.logoUrl,
                        groupTitle = it.groupTitle,
                        userAgent = it.userAgent
                    )
                }
                if (channels.isEmpty()) {
                    throw IllegalStateException("This playlist has no channels to export")
                }
                val fileName = playlist.name
                    .lowercase()
                    .replace(Regex("[^a-z0-9]+"), "_")
                    .trim('_')
                    .ifBlank { "ali_shan_playlist" } + ".m3u"
                val content = M3uParser.generateM3u(channels, playlist.name)
                fileName to content
            }
        }

    suspend fun writeTextToUri(uri: Uri, content: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.bufferedWriter().use { writer ->
                        writer.write(content)
                    }
                } ?: throw IOException("Unable to write to selected file")
            }
        }

    suspend fun clearWatchHistory() = withContext(Dispatchers.IO) {
        dao.clearWatchHistory()
    }

    private fun downloadText(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "AliShanIPTV/1.0 (Android)")
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Server returned HTTP ${response.code}")
            }
            val body = response.body ?: throw IOException("Empty response body")
            return body.string()
        }
    }

    private fun ParsedChannel.toEntity(playlistId: Long) = ChannelEntity(
        playlistId = playlistId,
        name = name,
        streamUrl = streamUrl,
        logoUrl = logoUrl,
        groupTitle = groupTitle,
        userAgent = userAgent
    )
}
