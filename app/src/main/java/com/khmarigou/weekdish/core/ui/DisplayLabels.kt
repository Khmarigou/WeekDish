package com.khmarigou.weekdish.core.ui

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.core.units.UnitConverter

/** Unit name in the app language, plural when [quantity] is above 1 ("2 gousses", "2 cloves"). */
@Composable
fun unitLabel(unit: MeasurementUnit, quantity: Double?): String {
    val label = unitLabelRes(unit)
    return if (label.isPlural) {
        pluralStringResource(label.resId, pluralCount(quantity))
    } else {
        stringResource(label.resId)
    }
}

/** Same as the composable [unitLabel], for text written outside Compose (printed recipes). */
fun Resources.unitLabel(unit: MeasurementUnit, quantity: Double?): String {
    val label = unitLabelRes(unit)
    return if (label.isPlural) {
        getQuantityString(label.resId, pluralCount(quantity))
    } else {
        getString(label.resId)
    }
}

private class UnitLabelRes(val resId: Int, val isPlural: Boolean = false)

private fun pluralCount(quantity: Double?): Int = if (quantity != null && quantity > 1.0) 2 else 1

private fun unitLabelRes(unit: MeasurementUnit): UnitLabelRes = when (unit) {
    MeasurementUnit.GRAM -> UnitLabelRes(R.string.unit_gram)
    MeasurementUnit.KILOGRAM -> UnitLabelRes(R.string.unit_kilogram)
    MeasurementUnit.OUNCE -> UnitLabelRes(R.string.unit_ounce)
    MeasurementUnit.POUND -> UnitLabelRes(R.string.unit_pound)
    MeasurementUnit.MILLILITER -> UnitLabelRes(R.string.unit_milliliter)
    MeasurementUnit.CENTILITER -> UnitLabelRes(R.string.unit_centiliter)
    MeasurementUnit.LITER -> UnitLabelRes(R.string.unit_liter)
    MeasurementUnit.TEASPOON -> UnitLabelRes(R.string.unit_teaspoon)
    MeasurementUnit.TABLESPOON -> UnitLabelRes(R.string.unit_tablespoon)
    MeasurementUnit.CUP -> UnitLabelRes(R.plurals.unit_cup, isPlural = true)
    MeasurementUnit.PIECE -> UnitLabelRes(R.string.unit_none)
    MeasurementUnit.CLOVE -> UnitLabelRes(R.plurals.unit_clove, isPlural = true)
    MeasurementUnit.SLICE -> UnitLabelRes(R.plurals.unit_slice, isPlural = true)
    MeasurementUnit.BUNCH -> UnitLabelRes(R.plurals.unit_bunch, isPlural = true)
    MeasurementUnit.CAN -> UnitLabelRes(R.plurals.unit_can, isPlural = true)
    MeasurementUnit.SACHET -> UnitLabelRes(R.plurals.unit_sachet, isPlural = true)
    MeasurementUnit.PINCH -> UnitLabelRes(R.plurals.unit_pinch, isPlural = true)
    MeasurementUnit.NONE -> UnitLabelRes(R.string.unit_none)
}

val suggestedTagLabelRes: List<Int> = listOf(
    R.string.tag_quick,
    R.string.tag_healthy,
    R.string.tag_vegetarian,
    R.string.tag_party,
    R.string.tag_budget,
    R.string.tag_comfort
)

/** Plain counts ("4 œufs") are stored as pieces but read better without the word. */
fun MeasurementUnit.isWrittenOut(): Boolean = this != MeasurementUnit.NONE && this != MeasurementUnit.PIECE

fun formatIngredientMeasure(
    quantity: Double?,
    unit: MeasurementUnit,
    unitLabel: String
): String {
    val qtyText = UnitConverter.formatQuantity(quantity)
    return when {
        qtyText.isNotEmpty() && unit.isWrittenOut() -> "$qtyText $unitLabel"
        qtyText.isNotEmpty() -> qtyText
        unit.isWrittenOut() -> unitLabel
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
