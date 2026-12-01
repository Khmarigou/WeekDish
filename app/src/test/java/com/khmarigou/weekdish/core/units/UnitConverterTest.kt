package com.khmarigou.weekdish.core.units

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import java.util.Locale
import org.junit.Test

class UnitConverterTest {

    @Test
    fun `convert within mass family succeeds`() {
        assertEquals(1.5, UnitConverter.convert(1500.0, MeasurementUnit.GRAM, MeasurementUnit.KILOGRAM)!!, 0.001)
        assertEquals(250.0, UnitConverter.convert(0.25, MeasurementUnit.KILOGRAM, MeasurementUnit.GRAM)!!, 0.001)
    }

    @Test
    fun `convert within volume family succeeds`() {
        assertEquals(25.0, UnitConverter.convert(250.0, MeasurementUnit.MILLILITER, MeasurementUnit.CENTILITER)!!, 0.001)
        assertEquals(15.0, UnitConverter.convert(1.0, MeasurementUnit.TABLESPOON, MeasurementUnit.MILLILITER)!!, 0.001)
        assertEquals(3.0, UnitConverter.convert(1.0, MeasurementUnit.TABLESPOON, MeasurementUnit.TEASPOON)!!, 0.001)
    }

    @Test
    fun `convert across different families or countable returns null`() {
        assertNull(UnitConverter.convert(100.0, MeasurementUnit.GRAM, MeasurementUnit.MILLILITER))
        assertNull(UnitConverter.convert(2.0, MeasurementUnit.PIECE, MeasurementUnit.CLOVE))
        assertNull(UnitConverter.convert(1.0, MeasurementUnit.PINCH, MeasurementUnit.GRAM))
    }

    @Test
    fun `scale mass simplifies grams to kilograms above 1000g and back below 1kg`() {
        val up = UnitConverter.scale(600.0, MeasurementUnit.GRAM, baseServings = 4, targetServings = 8)
        assertEquals(1.2, up.quantity!!, 0.001)
        assertEquals(MeasurementUnit.KILOGRAM, up.unit)

        val down = UnitConverter.scale(0.5, MeasurementUnit.KILOGRAM, baseServings = 4, targetServings = 2)
        assertEquals(250.0, down.quantity!!, 0.001)
        assertEquals(MeasurementUnit.GRAM, down.unit)
    }

    @Test
    fun `scale countable ingredients rounds cleanly without tiny decimals`() {
        val oneThirdEgg = UnitConverter.scale(1.0, MeasurementUnit.PIECE, baseServings = 3, targetServings = 1)
        assertEquals(0.5, oneThirdEgg.quantity!!, 0.001)
        assertEquals(MeasurementUnit.PIECE, oneThirdEgg.unit)

        val scaledEggs = UnitConverter.scale(3.0, MeasurementUnit.PIECE, baseServings = 4, targetServings = 6)
        assertEquals(4.5, scaledEggs.quantity!!, 0.001)
    }

    @Test
    fun `scale preserves null optional quantity`() {
        val scaled = UnitConverter.scale(null, MeasurementUnit.PINCH, baseServings = 2, targetServings = 6)
        assertNull(scaled.quantity)
        assertEquals(MeasurementUnit.PINCH, scaled.unit)
    }

    @Test
    fun `formatQuantity formats french decimals without trailing zeros`() {
        assertEquals("2", UnitConverter.formatQuantity(2.0))
        assertEquals("1,5", UnitConverter.formatQuantity(1.5))
        assertEquals("1,25", UnitConverter.formatQuantity(1.25))
        assertEquals("", UnitConverter.formatQuantity(null))
    }

    @Test
    fun `quantities use the decimal separator of the language and US units convert`() {
        assertEquals("1.5", UnitConverter.formatQuantity(1.5, Locale.ENGLISH))
        assertEquals("1,5", UnitConverter.formatQuantity(1.5, Locale.FRENCH))
        assertEquals(480.0, UnitConverter.convert(2.0, MeasurementUnit.CUP, MeasurementUnit.MILLILITER)!!, 0.001)
        assertEquals(453.592, UnitConverter.convert(1.0, MeasurementUnit.POUND, MeasurementUnit.GRAM)!!, 0.001)
        assertEquals(16.0, UnitConverter.convert(1.0, MeasurementUnit.POUND, MeasurementUnit.OUNCE)!!, 0.001)
        assertEquals(0.33, UnitConverter.scale(1.0, MeasurementUnit.CUP, 3, 1).quantity!!, 0.001)
    }
}
