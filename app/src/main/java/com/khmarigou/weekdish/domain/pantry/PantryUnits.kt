package com.khmarigou.weekdish.domain.pantry

import com.khmarigou.weekdish.core.units.CommercialUnitConverter
import com.khmarigou.weekdish.domain.model.PantryItem

/** The pantry holds what shops sell: spoons and cups become grams or milliliters, and a pinch has no amount. */
fun PantryItem.inCommercialUnits(): PantryItem {
    if (!CommercialUnitConverter.isKitchenMeasure(unit)) return this
    val converted = CommercialUnitConverter.toCommercialRounded(ingredient.name, quantity, unit)
    return copy(
        ingredient = ingredient.copy(defaultUnit = converted.unit),
        quantity = converted.quantity,
        unit = converted.unit
    )
}
