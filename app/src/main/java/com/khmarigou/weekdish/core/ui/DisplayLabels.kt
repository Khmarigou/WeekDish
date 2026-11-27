package com.khmarigou.weekdish.core.ui

import androidx.annotation.StringRes
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.core.units.UnitConverter

@StringRes
fun MeasurementUnit.labelRes(): Int = when (this) {
    MeasurementUnit.GRAM -> R.string.unit_gram
    MeasurementUnit.KILOGRAM -> R.string.unit_kilogram
    MeasurementUnit.MILLILITER -> R.string.unit_milliliter
    MeasurementUnit.CENTILITER -> R.string.unit_centiliter
    MeasurementUnit.LITER -> R.string.unit_liter
    MeasurementUnit.TEASPOON -> R.string.unit_teaspoon
    MeasurementUnit.TABLESPOON -> R.string.unit_tablespoon
    MeasurementUnit.PIECE -> R.string.unit_piece
    MeasurementUnit.CLOVE -> R.string.unit_clove
    MeasurementUnit.SLICE -> R.string.unit_slice
    MeasurementUnit.BUNCH -> R.string.unit_bunch
    MeasurementUnit.CAN -> R.string.unit_can
    MeasurementUnit.SACHET -> R.string.unit_sachet
    MeasurementUnit.PINCH -> R.string.unit_pinch
    MeasurementUnit.NONE -> R.string.unit_none
}

val suggestedTagLabelRes: List<Int> = listOf(
    R.string.tag_quick,
    R.string.tag_healthy,
    R.string.tag_vegetarian,
    R.string.tag_party,
    R.string.tag_budget,
    R.string.tag_comfort
)

fun formatIngredientMeasure(
    quantity: Double?,
    unit: MeasurementUnit,
    unitLabel: String
): String {
    val qtyText = UnitConverter.formatQuantity(quantity)
    return when {
        qtyText.isNotEmpty() && unit != MeasurementUnit.NONE -> "$qtyText $unitLabel"
        qtyText.isNotEmpty() -> qtyText
        unit != MeasurementUnit.NONE -> unitLabel
        else -> ""
    }
}

fun formatIngredientEditableLine(
    quantity: Double?,
    unit: MeasurementUnit,
    unitLabel: String,
    name: String,
    note: String?
): String = buildString {
    val measure = formatIngredientMeasure(quantity, unit, unitLabel)
    if (measure.isNotEmpty()) {
        append(measure)
        append(' ')
    }
    append(name)
    if (!note.isNullOrBlank()) {
        append(" (")
        append(note)
        append(')')
    }
}
