package com.kwan.multidownloader.data.db

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [DownloadEntity::class, PlaylistEntity::class, PlaylistItemEntity::class],
    version = 3,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2), // v2: errorKind column
        AutoMigration(from = 2, to = 3), // v3: playlists and their songs
    ],
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun downloadDao(): DownloadDao
    abstract fun playlistDao(): PlaylistDao

    companion object {
        const val NAME = "multidownloader.db"
    }
}
