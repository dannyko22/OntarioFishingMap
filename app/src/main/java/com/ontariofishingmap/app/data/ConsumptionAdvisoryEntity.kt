package com.ontariofishingmap.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "consumption_advisories",
    foreignKeys = [
        ForeignKey(
            entity = FishingSpotEntity::class,
            parentColumns = ["id"],
            childColumns = ["spot_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["spot_id"], name = "index_consumption_advisories_spot_id")]
)
data class ConsumptionAdvisoryEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: Int,
    @ColumnInfo(name = "spot_id")
    val spotId: String,
    @ColumnInfo(name = "species")
    val species: String,
    @ColumnInfo(name = "population_type")
    val populationType: String,
    @ColumnInfo(name = "length_category")
    val lengthCategory: String,
    @ColumnInfo(name = "meals_per_month")
    val mealsPerMonth: String,
    @ColumnInfo(name = "cause")
    val cause: String
)
