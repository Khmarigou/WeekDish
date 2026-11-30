package com.khmarigou.weekdish.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.khmarigou.weekdish.core.units.MeasurementUnit
import java.time.LocalDate

@Entity(
    tableName = "pantry_items",
    foreignKeys = [
        ForeignKey(
            entity = IngredientEntity::class,
            parentColumns = ["id"],
            childColumns = ["ingredientId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index(value = ["ingredientId"])]
)
data class PantryItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val ingredientId: Long,
    val quantity: Double?,
    val unit: MeasurementUnit,
    val expiryDate: LocalDate?
)
