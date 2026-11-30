package com.khmarigou.weekdish.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Per-week settings. [selectedSlots] is a comma-separated list of slot keys (see MealPlanMapper). */
@Entity(tableName = "meal_plan_weeks")
data class MealPlanWeekEntity(
    @PrimaryKey
    val weekStartEpochDay: Long,
    val defaultServings: Int,
    val selectedSlots: String
)

@Entity(
    tableName = "planned_meals",
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["weekStartEpochDay", "dayOfWeek", "mealType"], unique = true),
        Index(value = ["recipeId"])
    ]
)
data class PlannedMealEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val weekStartEpochDay: Long,
    /** ISO day of week, 1 = Monday. */
    val dayOfWeek: Int,
    val mealType: String,
    val recipeId: Long,
    val servingsOverride: Int?,
    val locked: Boolean
)
