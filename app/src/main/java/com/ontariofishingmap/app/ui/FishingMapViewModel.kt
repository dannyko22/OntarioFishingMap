package com.ontariofishingmap.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.maps.android.compose.MapType
import com.ontariofishingmap.app.data.ConsumptionAdvisoryEntity
import com.ontariofishingmap.app.data.FishingRepository
import com.ontariofishingmap.app.data.FishingSpotEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FishingMapUiState(
    val isLoading: Boolean = true,
    val totalSpotCount: Int = 0,
    val filteredSpots: List<FishingSpotEntity> = emptyList(),
    val favoriteSpots: List<FishingSpotEntity> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val availableSpecies: List<String> = emptyList(),
    val searchQuery: String = "",
    val selectedSpecies: String? = null,
    val favoritesOnly: Boolean = false,
    val mapType: MapType = MapType.NORMAL,
    val selectedSpot: FishingSpotEntity? = null,
    val selectedSpotAdvisories: List<ConsumptionAdvisoryEntity> = emptyList(),
    val isLoadingAdvisories: Boolean = false,
    val selectedPopulationType: String = POPULATION_GENERAL,
    val selectedAdvisorySpecies: String? = null
)

const val POPULATION_GENERAL = "General"
const val POPULATION_SENSITIVE = "Sensitive"

internal fun filterFishingSpots(
    spots: List<FishingSpotEntity>,
    query: String,
    selectedSpecies: String?,
    favoritesOnly: Boolean,
    favoriteIds: Set<String>
): List<FishingSpotEntity> {
    val trimmed = query.trim()
    val speciesToken = selectedSpecies?.let { "|$it|" }
    if (trimmed.isEmpty() && speciesToken == null && !favoritesOnly) {
        return spots
    }
    return spots.filter { spot ->
        val matchesFavorite = !favoritesOnly || spot.id in favoriteIds
        val matchesSpecies = speciesToken == null || spot.speciesCsv.contains(speciesToken, ignoreCase = true)
        val matchesQuery = trimmed.isEmpty() ||
            spot.name.contains(trimmed, ignoreCase = true) ||
            spot.location.contains(trimmed, ignoreCase = true) ||
            spot.speciesCsv.contains(trimmed, ignoreCase = true)
        matchesFavorite && matchesSpecies && matchesQuery
    }
}

class FishingMapViewModel(
    private val repository: FishingRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedSpecies = MutableStateFlow<String?>(null)
    private val favoritesOnly = MutableStateFlow(false)
    private val mapType = MutableStateFlow(MapType.NORMAL)
    private val selectedSpot = MutableStateFlow<FishingSpotEntity?>(null)
    private val selectedSpotAdvisories = MutableStateFlow<List<ConsumptionAdvisoryEntity>>(emptyList())
    private val isLoadingAdvisories = MutableStateFlow(false)
    private val selectedPopulationType = MutableStateFlow(POPULATION_GENERAL)
    private val selectedAdvisorySpecies = MutableStateFlow<String?>(null)

    private val allSpotsFlow = repository.observeAllSpots()
    private val favoriteIdsFlow = repository.observeFavoriteIds()

    // Computed once on a background dispatcher when the database loads
    private val availableSpeciesFlow = allSpotsFlow
        .map { spots ->
            spots.asSequence()
                .flatMap { it.speciesList.asSequence() }
                .distinct()
                .sorted()
                .toList()
        }
        .flowOn(Dispatchers.Default)

    private val filterFlow = combine(
        searchQuery,
        selectedSpecies,
        favoritesOnly,
        mapType
    ) { query, species, favOnly, type ->
        FilterParams(query, species, favOnly, type)
    }

    private val detailFlow = combine(
        selectedSpot,
        selectedSpotAdvisories,
        isLoadingAdvisories,
        selectedPopulationType,
        selectedAdvisorySpecies
    ) { spot, advisories, loading, popType, advSpecies ->
        DetailParams(spot, advisories, loading, popType, advSpecies)
    }

    val uiState: StateFlow<FishingMapUiState> = combine(
        allSpotsFlow,
        availableSpeciesFlow,
        favoriteIdsFlow,
        filterFlow,
        detailFlow
    ) { spots, allSpecies, favoriteIds, filter, detail ->
        val filtered = filterFishingSpots(
            spots = spots,
            query = filter.query,
            selectedSpecies = filter.species,
            favoritesOnly = filter.favoritesOnly,
            favoriteIds = favoriteIds
        )

        val favorites = if (favoriteIds.isEmpty()) {
            emptyList()
        } else {
            spots.filter { it.id in favoriteIds }
        }

        FishingMapUiState(
            isLoading = spots.isEmpty(),
            totalSpotCount = spots.size,
            filteredSpots = filtered,
            favoriteSpots = favorites,
            favoriteIds = favoriteIds,
            availableSpecies = allSpecies,
            searchQuery = filter.query,
            selectedSpecies = filter.species,
            favoritesOnly = filter.favoritesOnly,
            mapType = filter.mapType,
            selectedSpot = detail.spot,
            selectedSpotAdvisories = detail.advisories,
            isLoadingAdvisories = detail.isLoadingAdvisories,
            selectedPopulationType = detail.populationType,
            selectedAdvisorySpecies = detail.advisorySpecies
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = FishingMapUiState()
        )

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun onSpeciesSelected(species: String?) {
        selectedSpecies.value = if (selectedSpecies.value == species) null else species
    }

    fun onFavoritesOnlyToggled() {
        favoritesOnly.value = !favoritesOnly.value
    }

    fun onMapTypeSelected(type: MapType) {
        mapType.value = type
    }

    fun onClearFilters() {
        searchQuery.value = ""
        selectedSpecies.value = null
        favoritesOnly.value = false
    }

    fun onSpotSelected(spot: FishingSpotEntity) {
        selectedSpot.value = spot
        selectedAdvisorySpecies.value = selectedSpecies.value?.takeIf { it in spot.speciesList }
            ?: spot.speciesList.firstOrNull()
        isLoadingAdvisories.value = true
        viewModelScope.launch {
            val advisories = repository.getAdvisoriesForSpot(spot.id)
            selectedSpotAdvisories.value = advisories
            if (selectedAdvisorySpecies.value == null) {
                selectedAdvisorySpecies.value = advisories.firstOrNull()?.species
            }
            isLoadingAdvisories.value = false
        }
    }

    fun onDismissSpotDetail() {
        selectedSpot.value = null
        selectedSpotAdvisories.value = emptyList()
        selectedAdvisorySpecies.value = null
    }

    fun onPopulationTypeSelected(populationType: String) {
        selectedPopulationType.value = populationType
    }

    fun onAdvisorySpeciesSelected(species: String) {
        selectedAdvisorySpecies.value = species
    }

    fun onToggleFavorite(spotId: String) {
        viewModelScope.launch {
            repository.toggleFavorite(spotId)
        }
    }

    private data class FilterParams(
        val query: String,
        val species: String?,
        val favoritesOnly: Boolean,
        val mapType: MapType
    )

    private data class DetailParams(
        val spot: FishingSpotEntity?,
        val advisories: List<ConsumptionAdvisoryEntity>,
        val isLoadingAdvisories: Boolean,
        val populationType: String,
        val advisorySpecies: String?
    )

    companion object {
        fun factory(repository: FishingRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return FishingMapViewModel(repository) as T
                }
            }
    }
}
