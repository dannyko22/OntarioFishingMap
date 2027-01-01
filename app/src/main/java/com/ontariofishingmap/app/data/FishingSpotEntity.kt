package com.ontariofishingmap.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "fishing_spots",
    indices = [Index(value = ["name"], name = "index_fishing_spots_name")]
)
data class FishingSpotEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "location")
    val location: String,
    @ColumnInfo(name = "latitude")
    val latitude: Double,
    @ColumnInfo(name = "longitude")
    val longitude: Double,
    @ColumnInfo(name = "species_csv")
    val speciesCsv: String,
    @ColumnInfo(name = "advisory_url")
    val advisoryUrl: String,
    @ColumnInfo(name = "guide_year")
    val guideYear: Int
) {
    @delegate:Ignore
    val speciesList: List<String> by lazy(LazyThreadSafetyMode.NONE) {
        speciesCsv
            .split('|')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }
}
