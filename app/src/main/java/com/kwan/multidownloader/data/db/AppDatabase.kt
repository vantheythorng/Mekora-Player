package com.kwan.multidownloader.data.db

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [DownloadEntity::class, PlaylistEntity::class, PlaylistItemEntity::class, RecentPlayEntity::class],
    version = 4,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2), // v2: errorKind column
        AutoMigration(from = 2, to = 3), // v3: playlists and their songs
        AutoMigration(from = 3, to = 4), // v4: recently played
    ],
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun downloadDao(): DownloadDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun recentPlayDao(): RecentPlayDao

    companion object {
        const val NAME = "multidownloader.db"
    }
}
