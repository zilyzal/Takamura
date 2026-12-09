package com.takamura.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MusicDao {
    @Query("SELECT trackId FROM favorites ORDER BY addedAtMs DESC")
    fun observeFavoriteIds(): Flow<List<Long>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(entity: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE trackId = :trackId")
    suspend fun removeFavorite(trackId: Long)

    @Query("SELECT * FROM play_history")
    fun observePlayHistory(): Flow<List<PlayHistoryEntity>>

    @Query("SELECT * FROM play_history WHERE trackId = :trackId LIMIT 1")
    suspend fun getPlayHistory(trackId: Long): PlayHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlayHistory(entity: PlayHistoryEntity)

    @Query("DELETE FROM play_history")
    suspend fun clearPlayHistory()

    @Query("SELECT * FROM playlists ORDER BY createdAtMs DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlist_tracks ORDER BY position ASC")
    fun observeAllPlaylistTracks(): Flow<List<PlaylistTrackEntity>>

    @Insert
    suspend fun insertPlaylist(entity: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name WHERE id = :id")
    suspend fun renamePlaylist(id: Long, name: String)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun deletePlaylistTracks(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addTrackToPlaylist(entity: PlaylistTrackEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addTracksToPlaylist(entities: List<PlaylistTrackEntity>)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun nextPlaylistPosition(playlistId: Long): Int

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long)
}

@Dao
interface ListeningEventDao {
    @Query("SELECT * FROM listening_events ORDER BY playedAtMs DESC")
    fun observeAllEvents(): Flow<List<ListeningEventEntity>>

    @Query("SELECT * FROM listening_events WHERE dayEpoch >= :sinceDayEpoch ORDER BY playedAtMs DESC")
    fun observeEventsSince(sinceDayEpoch: Long): Flow<List<ListeningEventEntity>>

    @Insert
    suspend fun insertEvent(entity: ListeningEventEntity): Long

    @Query("DELETE FROM listening_events")
    suspend fun clearAll()
}

@Dao
interface TrackExtrasDao {
    @Query("SELECT * FROM track_extras")
    fun observeAll(): Flow<List<TrackExtrasEntity>>

    @Query("SELECT * FROM track_extras WHERE trackId = :trackId LIMIT 1")
    suspend fun getForTrack(trackId: Long): TrackExtrasEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TrackExtrasEntity)
}

@Dao
interface QueueBookmarkDao {
    @Query("SELECT * FROM queue_bookmarks ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<QueueBookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: QueueBookmarkEntity): Long

    @Query("DELETE FROM queue_bookmarks WHERE id = :id")
    suspend fun delete(id: Long)
}
