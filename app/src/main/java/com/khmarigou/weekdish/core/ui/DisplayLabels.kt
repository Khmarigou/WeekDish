package com.khmarigou.weekdish.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.core.units.UnitConverter

/** Unit name in the app language, plural when [quantity] is above 1 ("2 gousses", "2 cloves"). */
@Composable
fun unitLabel(unit: MeasurementUnit, quantity: Double?): String {
    val count = if (quantity != null && quantity > 1.0) 2 else 1
    return when (unit) {
        MeasurementUnit.GRAM -> stringResource(R.string.unit_gram)
        MeasurementUnit.KILOGRAM -> stringResource(R.string.unit_kilogram)
        MeasurementUnit.OUNCE -> stringResource(R.string.unit_ounce)
        MeasurementUnit.POUND -> stringResource(R.string.unit_pound)
        MeasurementUnit.MILLILITER -> stringResource(R.string.unit_milliliter)
        MeasurementUnit.CENTILITER -> stringResource(R.string.unit_centiliter)
        MeasurementUnit.LITER -> stringResource(R.string.unit_liter)
        MeasurementUnit.TEASPOON -> stringResource(R.string.unit_teaspoon)
        MeasurementUnit.TABLESPOON -> stringResource(R.string.unit_tablespoon)
        MeasurementUnit.CUP -> pluralStringResource(R.plurals.unit_cup, count)
        MeasurementUnit.PIECE -> pluralStringResource(R.plurals.unit_piece, count)
        MeasurementUnit.CLOVE -> pluralStringResource(R.plurals.unit_clove, count)
        MeasurementUnit.SLICE -> pluralStringResource(R.plurals.unit_slice, count)
        MeasurementUnit.BUNCH -> pluralStringResource(R.plurals.unit_bunch, count)
        MeasurementUnit.CAN -> pluralStringResource(R.plurals.unit_can, count)
        MeasurementUnit.SACHET -> pluralStringResource(R.plurals.unit_sachet, count)
        MeasurementUnit.PINCH -> pluralStringResource(R.plurals.unit_pinch, count)
        MeasurementUnit.NONE -> stringResource(R.string.unit_none)
    }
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
