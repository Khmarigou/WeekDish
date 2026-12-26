package com.khmarigou.weekdish.feature.shopping

import com.khmarigou.weekdish.core.units.MeasurementUnit
import java.time.LocalDate

/** A displayed line: either computed from the plan ([manualItemId] null) or added by hand. */
data class ShoppingRowUi(
    val id: String,
    val name: String,
    val quantity: Double?,
    val unit: MeasurementUnit,
    val checked: Boolean,
    val manualItemId: Long? = null,
    val recipeTitles: List<String> = emptyList()
) {
    val isManual: Boolean
        get() = manualItemId != null
}

data class ShoppingUiState(
    val isLoading: Boolean = true,
    val weekStart: LocalDate,
    val today: LocalDate,
    val isCurrentWeek: Boolean = true,
    val hasPlannedMeals: Boolean = false,
    val rows: List<ShoppingRowUi> = emptyList(),
    val newItemText: String = "",
    val isStoring: Boolean = false,
    val message: ShoppingMessage? = null,
    val hasRemovedNeeds: Boolean = false,
    /** False when the planner tab is hidden: the list only holds manual items. */
    val usesPlanner: Boolean = true,
    /** False when the pantry tab is hidden: no stock subtracted, checked items are cleared instead of stored. */
    val usesPantry: Boolean = true
) {
    val checkedCount: Int
        get() = rows.count { it.checked }
}

sealed interface ShoppingMessage {
    data class Stored(val count: Int) : ShoppingMessage
    data class Cleared(val count: Int) : ShoppingMessage
    data object Error : ShoppingMessage
    /** A line was removed; the snackbar offers to undo it. */
    data class Removed(val name: String) : ShoppingMessage
}
