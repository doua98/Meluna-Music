package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TrackEntity::class,
        PlaylistEntity::class,
        PlaylistTrackEntity::class,
        PlayHistoryEntity::class,
        CachedLyricsEntity::class,
        LyricMomentEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class GravityDatabase : RoomDatabase() {
    abstract fun gravityDao(): GravityDao

    companion object {
        @Volatile
        private var INSTANCE: GravityDatabase? = null

        fun getInstance(context: Context): GravityDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GravityDatabase::class.java,
                    "gravity_music.db",
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
