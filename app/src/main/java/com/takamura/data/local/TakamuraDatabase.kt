package com.takamura.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        FavoriteEntity::class,
        PlayHistoryEntity::class,
        PlaylistEntity::class,
        PlaylistTrackEntity::class,
        ListeningEventEntity::class,
        TrackExtrasEntity::class,
        QueueBookmarkEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class TakamuraDatabase : RoomDatabase() {
    abstract fun musicDao(): MusicDao
    abstract fun listeningEventDao(): ListeningEventDao
    abstract fun trackExtrasDao(): TrackExtrasDao
    abstract fun queueBookmarkDao(): QueueBookmarkDao

    companion object {
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `listening_events` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `trackId` INTEGER NOT NULL,
                        `artistName` TEXT NOT NULL,
                        `playedAtMs` INTEGER NOT NULL,
                        `listenedMs` INTEGER NOT NULL,
                        `dayEpoch` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_listening_events_dayEpoch` ON `listening_events` (`dayEpoch`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_listening_events_playedAtMs` ON `listening_events` (`playedAtMs`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `track_extras` (
                        `trackId` INTEGER NOT NULL,
                        `isPinned` INTEGER NOT NULL,
                        `pinnedAtMs` INTEGER NOT NULL,
                        `savedLoopAMs` INTEGER,
                        `savedLoopBMs` INTEGER,
                        `lyricOffsetMs` INTEGER NOT NULL,
                        PRIMARY KEY(`trackId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `queue_bookmarks` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `trackIdsCsv` TEXT NOT NULL,
                        `currentIndex` INTEGER NOT NULL,
                        `positionMs` INTEGER NOT NULL,
                        `createdAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }
    }
}
