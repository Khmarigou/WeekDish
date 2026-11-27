package com.khmarigou.weekdish.core.units

/**
 * Supported measurement units grouped by family.
 * [baseFactor] converts to the family base unit (gram for MASS, milliliter for VOLUME).
 */
enum class MeasurementUnit(
    val family: UnitFamily,
    val baseFactor: Double?,
    val isConvertibleInFamily: Boolean
) {
    GRAM(UnitFamily.MASS, baseFactor = 1.0, isConvertibleInFamily = true),
    KILOGRAM(UnitFamily.MASS, baseFactor = 1000.0, isConvertibleInFamily = true),

    MILLILITER(UnitFamily.VOLUME, baseFactor = 1.0, isConvertibleInFamily = true),
    CENTILITER(UnitFamily.VOLUME, baseFactor = 10.0, isConvertibleInFamily = true),
    LITER(UnitFamily.VOLUME, baseFactor = 1000.0, isConvertibleInFamily = true),
    TEASPOON(UnitFamily.VOLUME, baseFactor = 5.0, isConvertibleInFamily = true),
    TABLESPOON(UnitFamily.VOLUME, baseFactor = 15.0, isConvertibleInFamily = true),

    PIECE(UnitFamily.COUNTABLE, baseFactor = null, isConvertibleInFamily = false),
    CLOVE(UnitFamily.COUNTABLE, baseFactor = null, isConvertibleInFamily = false),
    SLICE(UnitFamily.COUNTABLE, baseFactor = null, isConvertibleInFamily = false),
    BUNCH(UnitFamily.COUNTABLE, baseFactor = null, isConvertibleInFamily = false),
    CAN(UnitFamily.COUNTABLE, baseFactor = null, isConvertibleInFamily = false),
    SACHET(UnitFamily.COUNTABLE, baseFactor = null, isConvertibleInFamily = false),
    PINCH(UnitFamily.COUNTABLE, baseFactor = null, isConvertibleInFamily = false),

    NONE(UnitFamily.OTHER, baseFactor = null, isConvertibleInFamily = false)
}
