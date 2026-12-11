package com.example.finalprojectgroup4.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.finalprojectgroup4.data.model.Checkin
import androidx.room.TypeConverters

/**
 * The app's Room database (spot.db): its tables and DAOs.
 *
 * Kind: abstract class extending RoomDatabase. Owner: Track B (Ana).
 */
@Database(
    entities = [Checkin::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class) // stores Category as text
abstract class AppDatabase : RoomDatabase() {

    abstract fun checkinDao(): CheckinDao

    companion object {
        const val DATABASE_NAME = "spot.db"

        @Volatile
        private var instance: AppDatabase? = null

        // one shared database for the whole app
        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
                    // rebuilds the database when the schema changes
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
    }
}