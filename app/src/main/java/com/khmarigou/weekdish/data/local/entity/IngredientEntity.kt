package com.khmarigou.weekdish.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.khmarigou.weekdish.core.units.MeasurementUnit

@Entity(
    tableName = "ingredients",
    indices = [Index(value = ["normalizedName"], unique = true)]
)
data class IngredientEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val normalizedName: String,
    val defaultUnit: MeasurementUnit
)
