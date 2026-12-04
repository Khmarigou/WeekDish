package com.khmarigou.weekdish.core.units

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import java.util.Locale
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

    @Test
    fun `parseLine reads English units, mixed numbers and articles`() {
        val flour = IngredientParser.parseLine("1 1/2 cups of all-purpose flour")!!
        assertEquals(1.5, flour.quantity!!, 0.001)
        assertEquals(MeasurementUnit.CUP, flour.unit)
        assertEquals("all-purpose flour", flour.name)

        val oil = IngredientParser.parseLine("2 tbsp olive oil")!!
        assertEquals(MeasurementUnit.TABLESPOON, oil.unit)
        assertEquals("olive oil", oil.name)

        val sugar = IngredientParser.parseLine("1½ teaspoons sugar")!!
        assertEquals(1.5, sugar.quantity!!, 0.001)
        assertEquals(MeasurementUnit.TEASPOON, sugar.unit)

        val beef = IngredientParser.parseLine("1 lb ground beef")!!
        assertEquals(MeasurementUnit.POUND, beef.unit)
        assertEquals("ground beef", beef.name)

        val cheese = IngredientParser.parseLine("8 oz cheddar (grated)")!!
        assertEquals(MeasurementUnit.OUNCE, cheese.unit)
        assertEquals("grated", cheese.note)

        // Regression: "1.5" used to be read as the list number "1." followed by 5.
        assertEquals(1.5, IngredientParser.parseLine("1.5 cups milk")!!.quantity!!, 0.001)
        assertEquals("farine", IngredientParser.parseLine("1. 200 g de farine")!!.name)
        assertEquals(MeasurementUnit.CLOVE, IngredientParser.parseLine("3 cloves garlic")!!.unit)
        assertEquals(MeasurementUnit.CAN, IngredientParser.parseLine("1 can chickpeas")!!.unit)

        val salt = IngredientParser.parseLine("a pinch of salt")!!
        assertEquals(MeasurementUnit.PINCH, salt.unit)
        assertNull(salt.quantity)
        assertEquals("salt", salt.name)

        val frenchSalt = IngredientParser.parseLine("une pincée de sel")!!
        assertEquals(MeasurementUnit.PINCH, frenchSalt.unit)
        assertEquals("sel", frenchSalt.name)
    }

    @Test
    fun `English words starting like a unit stay ingredient names`() {
        val cinnamon = IngredientParser.parseLine("2 cannelle")!!
        assertEquals(MeasurementUnit.PIECE, cinnamon.unit)
        assertEquals("cannelle", cinnamon.name)

        val eggs = IngredientParser.parseLine("2 large eggs")!!
        assertEquals(MeasurementUnit.PIECE, eggs.unit)
        assertEquals("large eggs", eggs.name)
    }

    @Test
    fun `formatLine writes the app language and reads back in both`() {
        val english = IngredientParser.formatLine(1.5, MeasurementUnit.CUP, "flour", locale = Locale.ENGLISH)
        assertEquals("1.5 cups flour", english)
        assertEquals("2 tbsp olive oil", IngredientParser.formatLine(2.0, MeasurementUnit.TABLESPOON, "olive oil", locale = Locale.ENGLISH))
        assertEquals("1 clove garlic", IngredientParser.formatLine(1.0, MeasurementUnit.CLOVE, "garlic", locale = Locale.ENGLISH))
        assertEquals("1,5 tasse farine", IngredientParser.formatLine(1.5, MeasurementUnit.CUP, "farine", locale = Locale.FRENCH))

        val parsed = IngredientParser.parseLine(english)!!
        assertEquals(1.5, parsed.quantity!!, 0.001)
        assertEquals(MeasurementUnit.CUP, parsed.unit)
        assertEquals("flour", parsed.name)
    }

    @Test
    fun `fractions, ranges and equivalents from English recipe sites`() {
        // Regression: "3/4" used to be read as 3 pieces of "/4 teaspoon...".
        val soda = IngredientParser.parseLine("3/4 teaspoon (3g) baking soda")!!
        assertEquals(0.75, soda.quantity!!, 0.001)
        assertEquals(MeasurementUnit.TEASPOON, soda.unit)
        assertEquals("baking soda", soda.name)
        assertEquals("3g", soda.note)

        val chocolate = IngredientParser.parseLine("6 oz. (170 g) bittersweet chocolate (chopped)")!!
        assertEquals(MeasurementUnit.OUNCE, chocolate.unit)
        assertEquals("bittersweet chocolate", chocolate.name)
        assertEquals("170 g; chopped", chocolate.note)

        val bananas = IngredientParser.parseLine("2 to 3 very ripe bananas")!!
        assertEquals(3.0, bananas.quantity!!, 0.001)
        assertEquals("very ripe bananas", bananas.name)

        val eggs = IngredientParser.parseLine("2-3 œufs")!!
        assertEquals(3.0, eggs.quantity!!, 0.001)
        assertEquals("œufs", eggs.name)

        val spoons = IngredientParser.parseLine("2 à 3 c. à soupe de crème")!!
        assertEquals(3.0, spoons.quantity!!, 0.001)
        assertEquals(MeasurementUnit.TABLESPOON, spoons.unit)
        assertEquals("crème", spoons.name)

        assertEquals("2-inch piece ginger", IngredientParser.parseLine("1 2-inch piece ginger")!!.name)
    }

    @Test
    fun `a unit letter followed by an accented letter is part of the name`() {
        val vegetables = IngredientParser.parseLine("Légumes")!!
        assertEquals("Légumes", vegetables.name)
        assertEquals(MeasurementUnit.NONE, vegetables.unit)

        val cake = IngredientParser.parseLine("1 gâteau")!!
        assertEquals("gâteau", cake.name)
        assertEquals(MeasurementUnit.PIECE, cake.unit)
    }
}
