package com.ontariofishingmap.app.ui

import com.ontariofishingmap.app.data.ConsumptionAdvisoryEntity
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

enum class SafetyTier {
    GREAT,      // 8+ meals/mo
    MODERATE,   // 4 meals/mo
    LIMITED,    // 1-2 meals/mo
    DO_NOT_EAT, // 0 meals/mo
    UNKNOWN
}

object AnglerFormatters {

    private val cmRangeRegex = Regex("""(\d+)\s*-\s*(\d+)\s*cm""", RegexOption.IGNORE_CASE)
    private val cmPlusRegex = Regex("""([><]=?)\s*(\d+)\s*cm""", RegexOption.IGNORE_CASE)

    /**
     * Converts Ontario Guide length strings like "45-50 cm" or "> 75 cm" into dual metric + imperial
     * labels like `45–50 cm (18–20")` so anglers can read lengths in either unit.
     */
    fun formatLengthWithInches(lengthCategory: String): String {
        val trimmed = lengthCategory.trim()
        cmRangeRegex.find(trimmed)?.let { match ->
            val minCm = match.groupValues[1].toDoubleOrNull() ?: return trimmed
            val maxCm = match.groupValues[2].toDoubleOrNull() ?: return trimmed
            val minIn = (minCm / 2.54).roundToInt()
            val maxIn = (maxCm / 2.54).roundToInt()
            return "${minCm.toInt()}–${maxCm.toInt()} cm ($minIn–$maxIn\")"
        }
        cmPlusRegex.find(trimmed)?.let { match ->
            val op = match.groupValues[1]
            val cm = match.groupValues[2].toDoubleOrNull() ?: return trimmed
            val inches = (cm / 2.54).roundToInt()
            return "$op ${cm.toInt()} cm ($op $inches\")"
        }
        return trimmed
    }

    /**
     * Haversine distance in kilometers between two coordinates.
     */
    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadiusKm * c
    }

    fun formatDistanceKm(km: Double): String = when {
        km < 1.0 -> "${(km * 1000).roundToInt()} m"
        km < 10.0 -> String.format(java.util.Locale.US, "%.1f km", km)
        else -> "${km.roundToInt()} km"
    }

    fun safetyTierForMeals(mealsPerMonth: String): SafetyTier {
        val n = mealsPerMonth.trim().toIntOrNull() ?: return SafetyTier.UNKNOWN
        return when {
            n <= 0 -> SafetyTier.DO_NOT_EAT
            n <= 2 -> SafetyTier.LIMITED
            n <= 4 -> SafetyTier.MODERATE
            else -> SafetyTier.GREAT
        }
    }

    /**
     * Computes the best (highest) safe meals/month tier for each species at a waterbody
     * for the selected population group, so anglers can see color-coded safety dots at a glance.
     */
    fun speciesBestSafetyTier(
        advisories: List<ConsumptionAdvisoryEntity>,
        populationType: String
    ): Map<String, SafetyTier> {
        return advisories
            .filter { it.populationType.equals(populationType, ignoreCase = true) }
            .groupBy { it.species }
            .mapValues { (_, rows) ->
                val maxMeals = rows.mapNotNull { it.mealsPerMonth.trim().toIntOrNull() }.maxOrNull()
                if (maxMeals == null) SafetyTier.UNKNOWN
                else safetyTierForMeals(maxMeals.toString())
            }
    }
}
