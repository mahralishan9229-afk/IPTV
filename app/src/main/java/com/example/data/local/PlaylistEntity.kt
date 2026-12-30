package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class PlaylistSourceType {
    REMOTE_M3U,
    LOCAL_M3U,
    MANUAL,
    GENERATED,
    STARTER
}

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val url: String? = null,
    val sourceType: String = PlaylistSourceType.REMOTE_M3U.name,
    val channelCount: Int = 0,
    val lastUpdated: Long = System.currentTimeMillis(),
    val isActive: Boolean = true
)
