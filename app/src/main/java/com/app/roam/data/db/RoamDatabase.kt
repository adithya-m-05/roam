package com.app.roam.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.app.roam.data.model.JournalNote
import com.app.roam.data.model.Journey
import com.app.roam.data.model.MediaItem

@Database(
    entities = [Journey::class, MediaItem::class, JournalNote::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(RoamConverters::class)
abstract class RoamDatabase : RoomDatabase() {
    abstract fun roamDao(): RoamDao

    companion object {
        @Volatile
        private var INSTANCE: RoamDatabase? = null

        fun getInstance(context: Context): RoamDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RoamDatabase::class.java,
                    "roam_database.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
