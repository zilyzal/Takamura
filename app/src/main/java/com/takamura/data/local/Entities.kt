package com.takamura.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val trackId: Long,
    val addedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "play_history")
data class PlayHistoryEntity(
    @PrimaryKey val trackId: Long,
    val playCount: Int = 1,
    val lastPlayedMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackId"]
)
data class PlaylistTrackEntity(
    val playlistId: Long,
    val trackId: Long,
    val position: Int = 0
)

@Entity(
    tableName = "listening_events",
    indices = [
        Index(value = ["dayEpoch"], name = "index_listening_events_dayEpoch"),
        Index(value = ["playedAtMs"], name = "index_listening_events_playedAtMs")
    ]
)
data class ListeningEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trackId: Long,
    val artistName: String,
    val playedAtMs: Long,
    val listenedMs: Long,
    val dayEpoch: Long
)

@Entity(tableName = "track_extras")
data class TrackExtrasEntity(
    @PrimaryKey val trackId: Long,
    val isPinned: Boolean = false,
    val pinnedAtMs: Long = 0L,
    val savedLoopAMs: Long? = null,
    val savedLoopBMs: Long? = null,
    val lyricOffsetMs: Long = 0L
)

@Entity(tableName = "queue_bookmarks")
data class QueueBookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val trackIdsCsv: String,
    val currentIndex: Int,
    val positionMs: Long,
    val createdAtMs: Long
)
