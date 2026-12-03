package com.khmarigou.weekdish.core.units

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CommercialUnitConverterTest {

    @Test
    fun `spoons of a product sold by weight become grams`() {
        val result = CommercialUnitConverter.toCommercial("farine", 3.0, MeasurementUnit.TABLESPOON)
        assertEquals(MeasurementUnit.GRAM, result.unit)
        assertEquals(23.85, result.quantity ?: 0.0, 0.001)
    }

    @Test
    fun `cups of flour in an English recipe become grams`() {
        val result = CommercialUnitConverter.toCommercialRounded("all-purpose flour", 2.0, MeasurementUnit.CUP)
        assertEquals(CommercialQuantity(254.0, MeasurementUnit.GRAM), result)
    }

    @Test
    fun `liquids become milliliters`() {
        assertEquals(
            CommercialQuantity(30.0, MeasurementUnit.MILLILITER),
            CommercialUnitConverter.toCommercial("huile d'olive", 2.0, MeasurementUnit.TABLESPOON)
        )
        assertEquals(
            CommercialQuantity(480.0, MeasurementUnit.MILLILITER),
            CommercialUnitConverter.toCommercial("Milk", 2.0, MeasurementUnit.CUP)
        )
    }

    @Test
    fun `unknown ingredients become milliliters`() {
        assertEquals(
            CommercialQuantity(5.0, MeasurementUnit.MILLILITER),
            CommercialUnitConverter.toCommercial("cumin", 1.0, MeasurementUnit.TEASPOON)
        )
    }

    @Test
    fun `a pinch loses its amount`() {
        assertEquals(
            CommercialQuantity(null, MeasurementUnit.NONE),
            CommercialUnitConverter.toCommercial("sel", 2.0, MeasurementUnit.PINCH)
        )
    }

    @Test
    fun `metric and US weights stay as written`() {
        listOf(MeasurementUnit.GRAM, MeasurementUnit.LITER, MeasurementUnit.OUNCE, MeasurementUnit.POUND, MeasurementUnit.PIECE)
            .forEach { unit ->
                assertEquals(CommercialQuantity(2.0, unit), CommercialUnitConverter.toCommercial("farine", 2.0, unit))
            }
    }

    @Test
    fun `rounding simplifies large amounts`() {
        assertEquals(
            CommercialQuantity(1.2, MeasurementUnit.LITER),
            CommercialUnitConverter.toCommercialRounded("lait", 5.0, MeasurementUnit.CUP)
        )
    }

    @Test
    fun `specific phrases win over the words they contain`() {
        assertNull(CommercialUnitConverter.densityOf("lait de coco"))
        assertEquals(0.35, CommercialUnitConverter.densityOf("noix de coco râpée") ?: 0.0, 0.001)
        assertEquals(0.4, CommercialUnitConverter.densityOf("poudre d'amande") ?: 0.0, 0.001)
        assertEquals(0.5, CommercialUnitConverter.densityOf("Sucre glace") ?: 0.0, 0.001)
        assertEquals(0.95, CommercialUnitConverter.densityOf("salted butter") ?: 0.0, 0.001)
        assertNull(CommercialUnitConverter.densityOf("vinaigre balsamique"))
        assertNull(CommercialUnitConverter.densityOf("persil"))
    }

    @Test
    fun `plurals and accents are recognised`() {
        assertEquals(0.8, CommercialUnitConverter.densityOf("lentilles corail") ?: 0.0, 0.001)
        assertEquals(0.4, CommercialUnitConverter.densityOf("rolled oats") ?: 0.0, 0.001)
        assertEquals(0.53, CommercialUnitConverter.densityOf("Fécule de pomme de terre") ?: 0.0, 0.001)
    }
}
