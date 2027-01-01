package com.ontariofishingmap.app

import com.ontariofishingmap.app.data.ConsumptionAdvisoryEntity
import com.ontariofishingmap.app.data.FishingSpotEntity
import com.ontariofishingmap.app.ui.AnglerFormatters
import com.ontariofishingmap.app.ui.POPULATION_GENERAL
import com.ontariofishingmap.app.ui.SafetyTier
import com.ontariofishingmap.app.ui.filterFishingSpots
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FishingSpotFilterTest {

    private val sampleSpots = listOf(
        FishingSpotEntity(
            id = "41508250",
            name = "Lake Erie - Western Basin",
            location = "Detroit River mouth to Point Pelee",
            latitude = 41.833333,
            longitude = -82.833333,
            speciesCsv = "|Smallmouth Bass|Walleye|Yellow Perch|",
            advisoryUrl = "https://www.ontario.ca/page/guide-eating-ontario-fish",
            guideYear = 2026
        ),
        FishingSpotEntity(
            id = "44287915",
            name = "Lake Simcoe",
            location = "Cook's Bay and main basin",
            latitude = 44.45,
            longitude = -79.35,
            speciesCsv = "|Lake Trout|Lake Whitefish|Northern Pike|Yellow Perch|",
            advisoryUrl = "https://www.ontario.ca/page/guide-eating-ontario-fish",
            guideYear = 2026
        ),
        FishingSpotEntity(
            id = "45307845",
            name = "Algonquin Lake Opeongo",
            location = "Algonquin Provincial Park",
            latitude = 45.7,
            longitude = -78.38,
            speciesCsv = "|Brook Trout|Lake Trout|Smallmouth Bass|",
            advisoryUrl = "https://www.ontario.ca/page/guide-eating-ontario-fish",
            guideYear = 2026
        )
    )

    @Test
    fun speciesListParsesPipeDelimitedSpecies() {
        assertEquals(
            listOf("Smallmouth Bass", "Walleye", "Yellow Perch"),
            sampleSpots.first().speciesList
        )
    }

    @Test
    fun filterBySearchQueryMatchesNameOrLocation() {
        val byName = filterFishingSpots(sampleSpots, "simcoe", null, false, emptySet())
        assertEquals(listOf("44287915"), byName.map { it.id })

        val byLocation = filterFishingSpots(sampleSpots, "algonquin", null, false, emptySet())
        assertEquals(listOf("45307845"), byLocation.map { it.id })
    }

    @Test
    fun filterBySpeciesMatchesExactSpeciesToken() {
        val lakeTroutSpots = filterFishingSpots(sampleSpots, "", "Lake Trout", false, emptySet())
        assertEquals(listOf("44287915", "45307845"), lakeTroutSpots.map { it.id })
    }

    @Test
    fun filterByFavoritesOnlyRestrictsToSavedIds() {
        val favorites = setOf("41508250")
        val filtered = filterFishingSpots(sampleSpots, "", null, true, favorites)
        assertEquals(listOf("41508250"), filtered.map { it.id })
    }

    @Test
    fun ontarioBoundsCheckWorks() {
        assertTrue(MainActivity.isWithinOntario(44.000559, -79.484977))
        assertFalse(MainActivity.isWithinOntario(34.0522, -118.2437))
    }

    @Test
    fun lengthFormatterAddsInchesToCmRanges() {
        assertEquals("45–50 cm (18–20\")", AnglerFormatters.formatLengthWithInches("45-50 cm"))
        assertEquals("> 75 cm (> 30\")", AnglerFormatters.formatLengthWithInches("> 75 cm"))
    }

    @Test
    fun distanceFormatterCalculatesAndFormatsKm() {
        val km = AnglerFormatters.distanceKm(43.6532, -79.3832, 44.45, -79.35)
        assertTrue(km in 85.0..95.0)
        assertEquals("850 m", AnglerFormatters.formatDistanceKm(0.85))
        assertEquals("4.2 km", AnglerFormatters.formatDistanceKm(4.23))
        assertEquals("89 km", AnglerFormatters.formatDistanceKm(88.7))
    }

    @Test
    fun speciesBestSafetyTierPicksSafestMealRating() {
        val advisories = listOf(
            ConsumptionAdvisoryEntity(1, "1", "Walleye", POPULATION_GENERAL, "35-40 cm", "8", "Mercury"),
            ConsumptionAdvisoryEntity(2, "1", "Walleye", POPULATION_GENERAL, "55-60 cm", "2", "Mercury"),
            ConsumptionAdvisoryEntity(3, "1", "Common Carp", POPULATION_GENERAL, "45-50 cm", "0", "PCB")
        )
        val map = AnglerFormatters.speciesBestSafetyTier(advisories, POPULATION_GENERAL)
        assertEquals(SafetyTier.GREAT, map["Walleye"])
        assertEquals(SafetyTier.DO_NOT_EAT, map["Common Carp"])
    }
}
