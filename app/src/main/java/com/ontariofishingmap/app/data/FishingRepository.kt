package com.ontariofishingmap.app.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class FishingRepository(private val dao: FishingSpotDao) {

    fun observeAllSpots(): Flow<List<FishingSpotEntity>> = dao.observeAllSpots()

    fun observeFavoriteIds(): Flow<Set<String>> =
        dao.observeFavoriteSpotIds().map { it.toSet() }

    suspend fun getAdvisoriesForSpot(spotId: String): List<ConsumptionAdvisoryEntity> =
        dao.getAdvisoriesForSpot(spotId)

    suspend fun toggleFavorite(spotId: String) {
        if (dao.isFavorite(spotId)) {
            dao.removeFavorite(spotId)
        } else {
            dao.addFavorite(FavoriteSpotEntity(spotId = spotId, addedAt = System.currentTimeMillis()))
        }
    }
}
