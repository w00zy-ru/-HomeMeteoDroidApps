package com.example.mymeteo.data

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.mymeteo.MyMeteoApp
import com.example.mymeteo.model.SensorEntity

@Database(entities = [SensorEntity::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun sensorDao(): SensorDao
    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null
        fun getDatabase(): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    MyMeteoApp.instance,
                    AppDatabase::class.java,
                    "meteo_db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
