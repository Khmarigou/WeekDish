package com.khmarigou.weekdish.domain.pantry

import com.khmarigou.weekdish.core.units.UnitConverter
import com.khmarigou.weekdish.domain.model.PantryItem
import com.khmarigou.weekdish.domain.model.normalizeIngredientName
import kotlin.math.roundToLong

/**
 * Decides whether a newly added pantry item can be folded into an existing one:
 * same ingredient, same expiry date, and a unit convertible to the existing item's unit.
 */
object PantryMerger {

    fun findMergeTarget(existing: List<PantryItem>, addition: PantryItem): PantryItem? {
        val normalizedName = normalizeIngredientName(addition.ingredient.name)
        return existing.firstOrNull { candidate ->
            normalizeIngredientName(candidate.ingredient.name) == normalizedName &&
                candidate.expiryDate == addition.expiryDate &&
                UnitConverter.convert(1.0, addition.unit, candidate.unit) != null
        }
    }

    /** Returns [target] with [addition]'s quantity converted into the target unit and added. */
    fun merge(target: PantryItem, addition: PantryItem): PantryItem {
        val addedQuantity = addition.quantity?.let {
            UnitConverter.convert(it, addition.unit, target.unit)
        }
        val total = when {
            target.quantity == null && addedQuantity == null -> null
            else -> roundStoredQuantity((target.quantity ?: 0.0) + (addedQuantity ?: 0.0))
        }
        return target.copy(quantity = total)
    }

    // Avoids persisting floating-point noise such as 1.2000000000000002.
    private fun roundStoredQuantity(value: Double): Double =
        (value * 1_000_000.0).roundToLong() / 1_000_000.0
}
