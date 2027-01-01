package com.ontariofishingmap.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FishingSpotDao {

    @Query("SELECT * FROM fishing_spots ORDER BY name ASC")
    fun observeAllSpots(): Flow<List<FishingSpotEntity>>

    @Query("SELECT * FROM consumption_advisories WHERE spot_id = :spotId ORDER BY species ASC, id ASC")
    suspend fun getAdvisoriesForSpot(spotId: String): List<ConsumptionAdvisoryEntity>

    @Query("SELECT spot_id FROM favorite_spots ORDER BY added_at DESC")
    fun observeFavoriteSpotIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(favorite: FavoriteSpotEntity)

    @Query("DELETE FROM favorite_spots WHERE spot_id = :spotId")
    suspend fun removeFavorite(spotId: String)

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_spots WHERE spot_id = :spotId)")
    suspend fun isFavorite(spotId: String): Boolean
}
