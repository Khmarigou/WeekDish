package com.khmarigou.weekdish.domain.shopping

import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.core.units.UnitConverter
import com.khmarigou.weekdish.domain.model.ShoppingNeed

/**
 * A computed line removed from a week's list stays hidden while the plan needs no more of it than when it was
 * removed. Planning the recipe again, adding people or using up the stock brings it back with its full quantity.
 */
object RemovedShoppingLines {

    private const val EPSILON = 1e-6

    /** [quantity] in its unit family's base unit, so a need shown in g and later in kg still compares. */
    fun baseQuantity(quantity: Double?, unit: MeasurementUnit): Double? {
        quantity ?: return null
        return UnitConverter.convert(quantity, unit, ShoppingListCalculator.aggregationUnit(unit)) ?: quantity
    }

    /** [removedLines] maps removed keys to the base quantity they needed when removed. */
    fun isHidden(need: ShoppingNeed, removedLines: Map<String, Double?>): Boolean {
        if (need.key !in removedLines) return false
        val removedQuantity = removedLines[need.key] ?: return true
        val needed = baseQuantity(need.quantity, need.unit) ?: return true
        return needed <= removedQuantity + EPSILON
    }
}
