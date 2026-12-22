package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [AnalysisEntity::class], version = 1, exportSchema = false)
abstract class ForesightDatabase : RoomDatabase() {
    abstract fun analysisDao(): AnalysisDao

    companion object {
        @Volatile
        private var instance: ForesightDatabase? = null

        fun getInstance(context: Context): ForesightDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ForesightDatabase::class.java,
                    "foresight_analytics.db"
                ).build().also { instance = it }
            }
        }
    }
}
