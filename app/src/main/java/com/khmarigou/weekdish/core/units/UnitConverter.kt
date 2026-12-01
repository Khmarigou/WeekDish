package com.khmarigou.weekdish.core.units

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.round
import kotlin.math.roundToInt

data class ScaledQuantity(
    val quantity: Double?,
    val unit: MeasurementUnit
)

/**
 * Pure Kotlin unit conversion, portion scaling, and display rounding logic.
 */
object UnitConverter {


    /**
     * Converts [quantity] from [from] to [to] within the same convertible unit family.
     * Returns null when units belong to different families or are not convertible.
     */
    fun convert(quantity: Double, from: MeasurementUnit, to: MeasurementUnit): Double? {
        if (from == to) return quantity
        if (!from.isConvertibleInFamily || !to.isConvertibleInFamily) return null
        if (from.family != to.family) return null

        val fromFactor = from.baseFactor ?: return null
        val toFactor = to.baseFactor ?: return null
        return quantity * fromFactor / toFactor
    }

    /**
     * Scales an ingredient [quantity] from [baseServings] to [targetServings],
     * simplifies units where appropriate, and rounds for readability.
     */
    fun scale(
        quantity: Double?,
        unit: MeasurementUnit,
        baseServings: Int,
        targetServings: Int
    ): ScaledQuantity {
        if (quantity == null) return ScaledQuantity(quantity = null, unit = unit)
        if (baseServings <= 0 || targetServings <= 0) {
            return ScaledQuantity(quantity = roundForDisplay(quantity, unit), unit = unit)
        }

        val raw = quantity * (targetServings.toDouble() / baseServings.toDouble())
        val (simplifiedQuantity, simplifiedUnit) = simplify(raw, unit)
        return ScaledQuantity(
            quantity = roundForDisplay(simplifiedQuantity, simplifiedUnit),
            unit = simplifiedUnit
        )
    }

    /** "1,5" in French, "1.5" in English: [locale] defaults to the app language. */
    fun formatQuantity(quantity: Double?, locale: Locale = Locale.getDefault()): String {
        if (quantity == null) return ""
        return DecimalFormat("0.##", DecimalFormatSymbols(locale)).format(quantity)
    }

    private fun simplify(quantity: Double, unit: MeasurementUnit): Pair<Double, MeasurementUnit> {
        return when (unit) {
            MeasurementUnit.GRAM -> {
                if (quantity >= 1000.0) (quantity / 1000.0) to MeasurementUnit.KILOGRAM
                else quantity to MeasurementUnit.GRAM
            }
            MeasurementUnit.KILOGRAM -> {
                if (quantity < 1.0) (quantity * 1000.0) to MeasurementUnit.GRAM
                else quantity to MeasurementUnit.KILOGRAM
            }
            MeasurementUnit.MILLILITER -> {
                if (quantity >= 1000.0) (quantity / 1000.0) to MeasurementUnit.LITER
                else quantity to MeasurementUnit.MILLILITER
            }
            MeasurementUnit.CENTILITER -> {
                if (quantity >= 100.0) (quantity / 100.0) to MeasurementUnit.LITER
                else quantity to MeasurementUnit.CENTILITER
            }
            MeasurementUnit.LITER -> {
                when {
                    quantity < 0.1 -> (quantity * 1000.0) to MeasurementUnit.MILLILITER
                    quantity < 1.0 -> (quantity * 100.0) to MeasurementUnit.CENTILITER
                    else -> quantity to MeasurementUnit.LITER
                }
            }
            MeasurementUnit.TEASPOON -> {
                if (quantity >= 3.0) (quantity / 3.0) to MeasurementUnit.TABLESPOON
                else quantity to MeasurementUnit.TEASPOON
            }
            else -> quantity to unit
        }
    }

    private fun roundForDisplay(value: Double, unit: MeasurementUnit): Double {
        if (value <= 0.0) return 0.0
        return when (unit) {
            MeasurementUnit.GRAM,
            MeasurementUnit.MILLILITER -> {
                if (value >= 10.0) value.roundToInt().toDouble()
                else roundToDecimals(value, 1).coerceAtLeast(0.5)
            }
            MeasurementUnit.CENTILITER -> roundToDecimals(value, 1).coerceAtLeast(0.5)
            MeasurementUnit.KILOGRAM,
            MeasurementUnit.LITER,
            MeasurementUnit.POUND,
            MeasurementUnit.CUP -> roundToDecimals(value, 2)
            MeasurementUnit.OUNCE -> if (value >= 10.0) value.roundToInt().toDouble() else roundToDecimals(value, 1)
            MeasurementUnit.TEASPOON,
            MeasurementUnit.TABLESPOON -> roundToHalf(value).coerceAtLeast(0.5)
            else -> {
                if (unit.family == UnitFamily.COUNTABLE) {
                    roundToHalf(value).coerceAtLeast(0.5)
                } else {
                    roundToDecimals(value, 1)
                }
            }
        }
    }

    private fun roundToHalf(value: Double): Double = round(value * 2.0) / 2.0

    private fun roundToDecimals(value: Double, decimals: Int): Double {
        var factor = 1.0
        repeat(decimals) { factor *= 10.0 }
        return round(value * factor) / factor
    }
}
