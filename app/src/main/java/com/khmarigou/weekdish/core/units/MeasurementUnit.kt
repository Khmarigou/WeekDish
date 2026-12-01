package com.khmarigou.weekdish.core.units

/**
 * Supported measurement units grouped by family.
 * [baseFactor] converts to the family base unit (gram for MASS, milliliter for VOLUME).
 */
enum class MeasurementUnit(
    val family: UnitFamily,
    val baseFactor: Double?,
    val isConvertibleInFamily: Boolean,
    /** US units: kept as written when every amount of an ingredient uses them, rather than shown in g or ml. */
    val isImperial: Boolean = false
) {
    GRAM(UnitFamily.MASS, baseFactor = 1.0, isConvertibleInFamily = true),
    KILOGRAM(UnitFamily.MASS, baseFactor = 1000.0, isConvertibleInFamily = true),
    OUNCE(UnitFamily.MASS, baseFactor = 28.349523125, isConvertibleInFamily = true, isImperial = true),
    POUND(UnitFamily.MASS, baseFactor = 453.59237, isConvertibleInFamily = true, isImperial = true),

    MILLILITER(UnitFamily.VOLUME, baseFactor = 1.0, isConvertibleInFamily = true),
    CENTILITER(UnitFamily.VOLUME, baseFactor = 10.0, isConvertibleInFamily = true),
    LITER(UnitFamily.VOLUME, baseFactor = 1000.0, isConvertibleInFamily = true),
    TEASPOON(UnitFamily.VOLUME, baseFactor = 5.0, isConvertibleInFamily = true),
    TABLESPOON(UnitFamily.VOLUME, baseFactor = 15.0, isConvertibleInFamily = true),
    /** US cup, as used by English-language recipe sites. */
    CUP(UnitFamily.VOLUME, baseFactor = 240.0, isConvertibleInFamily = true, isImperial = true),

    PIECE(UnitFamily.COUNTABLE, baseFactor = null, isConvertibleInFamily = false),
    CLOVE(UnitFamily.COUNTABLE, baseFactor = null, isConvertibleInFamily = false),
    SLICE(UnitFamily.COUNTABLE, baseFactor = null, isConvertibleInFamily = false),
    BUNCH(UnitFamily.COUNTABLE, baseFactor = null, isConvertibleInFamily = false),
    CAN(UnitFamily.COUNTABLE, baseFactor = null, isConvertibleInFamily = false),
    SACHET(UnitFamily.COUNTABLE, baseFactor = null, isConvertibleInFamily = false),
    PINCH(UnitFamily.COUNTABLE, baseFactor = null, isConvertibleInFamily = false),

    NONE(UnitFamily.OTHER, baseFactor = null, isConvertibleInFamily = false)
}
