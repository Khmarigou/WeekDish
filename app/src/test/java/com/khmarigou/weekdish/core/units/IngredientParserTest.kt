package com.khmarigou.weekdish.core.units

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IngredientParserTest {

    @Test
    fun `parseLine detects quantity unit preposition and note`() {
        val parsed = IngredientParser.parseLine("200 g de farine (tamisée)")!!
        assertEquals(200.0, parsed.quantity!!, 0.001)
        assertEquals(MeasurementUnit.GRAM, parsed.unit)
        assertEquals("farine", parsed.name)
        assertEquals("tamisée", parsed.note)
    }

    @Test
    fun `parseLine handles french decimals fractions and spoon aliases`() {
        val oil = IngredientParser.parseLine("2 c. à soupe d'huile d'olive")!!
        assertEquals(2.0, oil.quantity!!, 0.001)
        assertEquals(MeasurementUnit.TABLESPOON, oil.unit)
        assertEquals("huile d'olive", oil.name)

        val milk = IngredientParser.parseLine("1,5 l de lait")!!
        assertEquals(1.5, milk.quantity!!, 0.001)
        assertEquals(MeasurementUnit.LITER, milk.unit)
        assertEquals("lait", milk.name)

        val butter = IngredientParser.parseLine("½ plaquette de beurre")!!
        assertEquals(0.5, butter.quantity!!, 0.001)
        assertEquals(MeasurementUnit.PIECE, butter.unit)
        assertEquals("plaquette de beurre", butter.name)
    }

    @Test
    fun `parseLine handles countable without explicit unit and unquantified text`() {
        val eggs = IngredientParser.parseLine("- 3 œufs")!!
        assertEquals(3.0, eggs.quantity!!, 0.001)
        assertEquals(MeasurementUnit.PIECE, eggs.unit)
        assertEquals("œufs", eggs.name)

        val pinchSalt = IngredientParser.parseLine("pincée de sel")!!
        assertNull(pinchSalt.quantity)
        assertEquals(MeasurementUnit.PINCH, pinchSalt.unit)
        assertEquals("sel", pinchSalt.name)

        val pepper = IngredientParser.parseLine("Poivre du moulin")!!
        assertNull(pepper.quantity)
        assertEquals(MeasurementUnit.NONE, pepper.unit)
        assertEquals("Poivre du moulin", pepper.name)
    }

    @Test
    fun `parseLines skips blank lines and round trips with formatLine`() {
        val lines = IngredientParser.parseLines("250 g de sucre\n\n4 pommes\nSel")
        assertEquals(3, lines.size)

        val formatted = IngredientParser.formatLine(
            quantity = lines[0].quantity,
            unit = lines[0].unit,
            name = lines[0].name,
            note = lines[0].note
        )
        val reparsed = IngredientParser.parseLine(formatted)!!
        assertEquals(lines[0], reparsed)
    }
}
