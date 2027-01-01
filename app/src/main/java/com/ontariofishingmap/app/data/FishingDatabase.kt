package com.ontariofishingmap.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        FishingSpotEntity::class,
        ConsumptionAdvisoryEntity::class,
        FavoriteSpotEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class FishingDatabase : RoomDatabase() {

    abstract fun fishingSpotDao(): FishingSpotDao

    companion object {
        private const val DATABASE_NAME = "ontario_fishing_2026.db"
        private const val ASSET_PATH = "databases/ontario_fishing_2026.db"

        @Volatile
        private var INSTANCE: FishingDatabase? = null

        fun getInstance(context: Context): FishingDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FishingDatabase::class.java,
                    DATABASE_NAME
                )
                    .createFromAsset(ASSET_PATH)
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
