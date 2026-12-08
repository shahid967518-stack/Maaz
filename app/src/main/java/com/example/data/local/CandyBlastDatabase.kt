package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PlayerProfileEntity::class,
        LevelProgressEntity::class,
        LeaderboardEntryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class CandyBlastDatabase : RoomDatabase() {
    abstract fun candyBlastDao(): CandyBlastDao

    companion object {
        @Volatile
        private var instance: CandyBlastDatabase? = null

        fun getInstance(context: Context): CandyBlastDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CandyBlastDatabase::class.java,
                    "candy_blast_300.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
