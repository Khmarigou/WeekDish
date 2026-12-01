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

    @Test
    fun `parseLine reads a quantity written after the name`() {
        // Regression: "Farine 100g" used to become a product named "Farine 100g" without quantity.
        assertEquals(ParsedIngredient("Farine", 100.0, MeasurementUnit.GRAM), IngredientParser.parseLine("Farine 100g"))
        assertEquals(ParsedIngredient("Farine", 100.0, MeasurementUnit.GRAM), IngredientParser.parseLine("Farine 100 g"))
        assertEquals(ParsedIngredient("Lait", 1.5, MeasurementUnit.LITER), IngredientParser.parseLine("Lait : 1,5 l"))
        assertEquals(ParsedIngredient("Sucre", 2.0, MeasurementUnit.KILOGRAM), IngredientParser.parseLine("Sucre - 2 kg"))
        assertEquals(ParsedIngredient("Œufs", 6.0, MeasurementUnit.PIECE), IngredientParser.parseLine("Œufs 6"))
        assertEquals(ParsedIngredient("Huile", 2.0, MeasurementUnit.TABLESPOON), IngredientParser.parseLine("Huile 2 c. à soupe"))
        assertEquals(
            ParsedIngredient("Pâte 7 épices", 200.0, MeasurementUnit.GRAM),
            IngredientParser.parseLine("Pâte 7 épices 200 g")
        )
    }

    @Test
    fun `parseLine keeps names that only contain a number`() {
        assertEquals(ParsedIngredient("Farine T55", null, MeasurementUnit.NONE), IngredientParser.parseLine("Farine T55"))
        assertEquals(ParsedIngredient("Pâte 7 épices", null, MeasurementUnit.NONE), IngredientParser.parseLine("Pâte 7 épices"))
        // The quantity in front still wins.
        assertEquals(ParsedIngredient("farine", 200.0, MeasurementUnit.GRAM), IngredientParser.parseLine("200 g de farine"))
    }

    @Test
    fun `parseAmount reads a bare amount with or without unit`() {
        assertEquals(ParsedAmount(500.0, MeasurementUnit.GRAM), IngredientParser.parseAmount("500 g"))
        assertEquals(ParsedAmount(500.0, MeasurementUnit.GRAM), IngredientParser.parseAmount("500g"))
        assertEquals(ParsedAmount(1.5, MeasurementUnit.LITER), IngredientParser.parseAmount(" 1,5 l "))
        assertEquals(ParsedAmount(2.0, null), IngredientParser.parseAmount("2"))
        assertNull(IngredientParser.parseAmount("farine"))
        assertNull(IngredientParser.parseAmount("2 pommes"))
        assertNull(IngredientParser.parseAmount(""))
    }
}
