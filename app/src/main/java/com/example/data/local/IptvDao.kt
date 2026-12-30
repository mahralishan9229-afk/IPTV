package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface IptvDao {

    @Query("SELECT * FROM playlists ORDER BY lastUpdated DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE id = :playlistId LIMIT 1")
    suspend fun getPlaylistById(playlistId: Long): PlaylistEntity?

    @Query("SELECT COUNT(*) FROM playlists")
    suspend fun getPlaylistCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET channelCount = :count, lastUpdated = :updatedAt WHERE id = :playlistId")
    suspend fun updatePlaylistMeta(playlistId: Long, count: Int, updatedAt: Long)

    @Query("UPDATE playlists SET isActive = :isActive WHERE id = :playlistId")
    suspend fun setPlaylistActive(playlistId: Long, isActive: Boolean)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylistById(playlistId: Long)

    @Query(
        """
        SELECT c.* FROM channels c
        INNER JOIN playlists p ON c.playlistId = p.id
        WHERE p.isActive = 1
        ORDER BY c.id ASC
        """
    )
    fun observeActiveChannels(): Flow<List<ChannelEntity>>

    @Query(
        """
        SELECT c.* FROM channels c
        INNER JOIN playlists p ON c.playlistId = p.id
        WHERE p.isActive = 1 AND c.isFavorite = 1
        ORDER BY c.name ASC
        """
    )
    fun observeFavoriteChannels(): Flow<List<ChannelEntity>>

    @Query(
        """
        SELECT c.* FROM channels c
        INNER JOIN playlists p ON c.playlistId = p.id
        WHERE p.isActive = 1 AND c.lastWatchedAt IS NOT NULL
        ORDER BY c.lastWatchedAt DESC
        LIMIT 30
        """
    )
    fun observeRecentChannels(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE playlistId = :playlistId")
    suspend fun getChannelsForPlaylist(playlistId: Long): List<ChannelEntity>

    @Query("SELECT * FROM channels WHERE id = :channelId LIMIT 1")
    suspend fun getChannelById(channelId: Long): ChannelEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChannels(channels: List<ChannelEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChannel(channel: ChannelEntity): Long

    @Query("DELETE FROM channels WHERE playlistId = :playlistId")
    suspend fun deleteChannelsForPlaylist(playlistId: Long)

    @Query("DELETE FROM channels WHERE id = :channelId")
    suspend fun deleteChannelById(channelId: Long)

    @Query("UPDATE channels SET isFavorite = :isFavorite WHERE id = :channelId")
    suspend fun updateFavorite(channelId: Long, isFavorite: Boolean)

    @Query("UPDATE channels SET lastWatchedAt = :watchedAt, watchCount = watchCount + 1 WHERE id = :channelId")
    suspend fun markWatched(channelId: Long, watchedAt: Long)

    @Query("UPDATE channels SET lastWatchedAt = NULL")
    suspend fun clearWatchHistory()

    @Transaction
    suspend fun replacePlaylistChannels(
        playlistId: Long,
        newChannels: List<ChannelEntity>,
        updatedAt: Long
    ) {
        val existingFavorites = getChannelsForPlaylist(playlistId)
            .filter { it.isFavorite }
            .map { it.streamUrl }
            .toSet()

        deleteChannelsForPlaylist(playlistId)
        val merged = newChannels.map { channel ->
            channel.copy(
                playlistId = playlistId,
                isFavorite = channel.streamUrl in existingFavorites
            )
        }
        if (merged.isNotEmpty()) {
            insertChannels(merged)
        }
        updatePlaylistMeta(playlistId, merged.size, updatedAt)
    }
}
