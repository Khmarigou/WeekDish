package com.khmarigou.weekdish.domain.model

import com.khmarigou.weekdish.core.units.MeasurementUnit

/**
 * One line to buy, computed from the planned meals minus the pantry.
 * [key] identifies the line across recomputations (ingredient + unit group) so its check state survives.
 */
data class ShoppingNeed(
    val key: String,
    val name: String,
    val quantity: Double?,
    val unit: MeasurementUnit,
    /** Titles of the planned recipes needing this ingredient, in plan order, without duplicates. */
    val recipeTitles: List<String> = emptyList()
)

data class ManualShoppingItem(
    val id: Long = 0L,
    val name: String,
    val quantity: Double?,
    val unit: MeasurementUnit,
    val checked: Boolean = false
)

data class WeekShoppingList(
    val hasPlannedMeals: Boolean,
    val needs: List<ShoppingNeed>,
    val checkedKeys: Set<String>,
    val manualItems: List<ManualShoppingItem>,
    /** Some lines needed by the plan were removed by the user, so [needs] is missing them. */
    val hasRemovedNeeds: Boolean = false
)
