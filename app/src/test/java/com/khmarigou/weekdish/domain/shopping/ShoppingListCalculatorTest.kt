package com.khmarigou.weekdish.domain.shopping

import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.domain.model.Ingredient
import com.khmarigou.weekdish.domain.model.PantryItem
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.model.RecipeIngredient
import com.khmarigou.weekdish.domain.model.ShoppingNeed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShoppingListCalculatorTest {

    private fun ingredient(name: String, quantity: Double?, unit: MeasurementUnit) =
        RecipeIngredient(ingredient = Ingredient(name = name), quantity = quantity, unit = unit)

    private fun recipe(id: Long, baseServings: Int, vararg ingredients: RecipeIngredient) =
        Recipe(id = id, title = "Recette $id", baseServings = baseServings, ingredients = ingredients.toList())

    private fun stock(name: String, quantity: Double?, unit: MeasurementUnit) =
        PantryItem(ingredient = Ingredient(name = name), quantity = quantity, unit = unit)

    private fun List<ShoppingNeed>.byName(name: String) = single { it.name.equals(name, ignoreCase = true) }

    @Test
    fun `scales each meal to its servings and merges convertible units across recipes`() {
        val crepes = recipe(1L, 4, ingredient("Farine", 250.0, MeasurementUnit.GRAM), ingredient("Lait", 50.0, MeasurementUnit.CENTILITER))
        val gateau = recipe(2L, 6, ingredient("farine", 0.3, MeasurementUnit.KILOGRAM), ingredient("Lait", 2.0, MeasurementUnit.TABLESPOON))

        val needs = ShoppingListCalculator.compute(
            meals = listOf(MealRequirement(crepes, servings = 8), MealRequirement(gateau, servings = 6)),
            pantry = emptyList()
        )

        // 500 g + 300 g of flour, merged regardless of the name's case.
        val flour = needs.byName("Farine")
        assertEquals(800.0, requireNotNull(flour.quantity), 0.001)
        assertEquals(MeasurementUnit.GRAM, flour.unit)

        // 100 cl + 2 tablespoons (30 ml) of milk = 1030 ml, shown as litres.
        val milk = needs.byName("Lait")
        assertEquals(1.03, requireNotNull(milk.quantity), 0.001)
        assertEquals(MeasurementUnit.LITER, milk.unit)
    }

    @Test
    fun `same ingredient in two unit families stays on two lines`() {
        val needs = ShoppingListCalculator.compute(
            meals = listOf(
                MealRequirement(recipe(1L, 2, ingredient("Tomates", 3.0, MeasurementUnit.PIECE)), 2),
                MealRequirement(recipe(2L, 2, ingredient("Tomates", 400.0, MeasurementUnit.GRAM)), 2)
            ),
            pantry = emptyList()
        )

        assertEquals(2, needs.size)
        assertEquals(setOf(MeasurementUnit.PIECE, MeasurementUnit.GRAM), needs.map { it.unit }.toSet())
        assertEquals(2, needs.map { it.key }.toSet().size)
    }

    @Test
    fun `countable ingredients are rounded up to whole units`() {
        val needs = ShoppingListCalculator.compute(
            meals = listOf(MealRequirement(recipe(1L, 4, ingredient("Oeufs", 3.0, MeasurementUnit.PIECE)), 6)),
            pantry = emptyList()
        )
        assertEquals(5.0, requireNotNull(needs.single().quantity), 0.0)
    }

    @Test
    fun `stock is subtracted when convertible and never goes negative`() {
        val meal = MealRequirement(
            recipe(
                1L, 4,
                ingredient("Farine", 500.0, MeasurementUnit.GRAM),
                ingredient("Beurre", 100.0, MeasurementUnit.GRAM),
                ingredient("Oeufs", 4.0, MeasurementUnit.PIECE)
            ),
            servings = 4
        )
        val needs = ShoppingListCalculator.compute(
            meals = listOf(meal),
            pantry = listOf(
                stock("farine", 0.2, MeasurementUnit.KILOGRAM),
                stock("Beurre", 250.0, MeasurementUnit.GRAM),
                stock("Oeufs", 1.0, MeasurementUnit.PIECE),
                stock("Oeufs", 1.0, MeasurementUnit.PIECE)
            )
        )

        assertEquals(300.0, requireNotNull(needs.byName("Farine").quantity), 0.001)
        assertTrue(needs.none { it.name == "Beurre" })
        assertEquals(2.0, requireNotNull(needs.byName("Oeufs").quantity), 0.0)
    }

    @Test
    fun `stock in a non convertible unit is not subtracted`() {
        val needs = ShoppingListCalculator.compute(
            meals = listOf(MealRequirement(recipe(1L, 2, ingredient("Tomates", 400.0, MeasurementUnit.GRAM)), 2)),
            pantry = listOf(stock("Tomates", 6.0, MeasurementUnit.PIECE), stock("Tomates", null, MeasurementUnit.GRAM))
        )
        assertEquals(400.0, requireNotNull(needs.single().quantity), 0.001)
    }

    @Test
    fun `quantity-less ingredients are hidden when present in the pantry`() {
        val meal = MealRequirement(
            recipe(1L, 2, ingredient("Sel", null, MeasurementUnit.NONE), ingredient("Poivre", null, MeasurementUnit.NONE)),
            servings = 4
        )
        val needs = ShoppingListCalculator.compute(
            meals = listOf(meal, meal),
            pantry = listOf(stock("sel", 1.0, MeasurementUnit.KILOGRAM))
        )

        val pepper = needs.single()
        assertEquals("Poivre", pepper.name)
        assertNull(pepper.quantity)
    }

    @Test
    fun `each line lists the recipes needing it once in plan order`() {
        val crepes = recipe(1L, 4, ingredient("Farine", 250.0, MeasurementUnit.GRAM), ingredient("Oeufs", 4.0, MeasurementUnit.PIECE))
        val gateau = recipe(2L, 6, ingredient("Farine", 300.0, MeasurementUnit.GRAM))

        val needs = ShoppingListCalculator.compute(
            meals = listOf(MealRequirement(crepes, 4), MealRequirement(gateau, 6), MealRequirement(crepes, 4)),
            pantry = emptyList()
        )

        assertEquals(listOf("Recette 1", "Recette 2"), needs.byName("Farine").recipeTitles)
        assertEquals(listOf("Recette 1"), needs.byName("Oeufs").recipeTitles)
    }

    @Test
    fun `no meals means an empty list and keys are stable`() {
        assertTrue(ShoppingListCalculator.compute(emptyList(), emptyList()).isEmpty())

        val meal = MealRequirement(recipe(1L, 2, ingredient("Crème fraîche", 20.0, MeasurementUnit.CENTILITER)), 2)
        val first = ShoppingListCalculator.compute(listOf(meal), emptyList()).single().key
        val doubled = ShoppingListCalculator.compute(listOf(meal, meal), emptyList()).single().key
        assertEquals("creme fraiche|VOLUME", first)
        assertEquals(first, doubled)
    }

    @Test
    fun `cups become grams for products sold by weight and milliliters for liquids`() {
        val pancakes = recipe(1L, 4, ingredient("Flour", 1.5, MeasurementUnit.CUP), ingredient("Milk", 1.0, MeasurementUnit.CUP))
        val cake = recipe(2L, 4, ingredient("flour", 0.5, MeasurementUnit.CUP), ingredient("Milk", 100.0, MeasurementUnit.MILLILITER))

        val needs = ShoppingListCalculator.compute(
            meals = listOf(MealRequirement(pancakes, servings = 4), MealRequirement(cake, servings = 4)),
            pantry = listOf(stock("Flour", 60.0, MeasurementUnit.GRAM))
        )

        // 2 cups of flour (about 254 g) minus 60 g in stock.
        val flour = needs.byName("Flour")
        assertEquals(194.0, requireNotNull(flour.quantity), 0.001)
        assertEquals(MeasurementUnit.GRAM, flour.unit)

        // 1 cup (240 ml) + 100 ml.
        val milk = needs.byName("Milk")
        assertEquals(340.0, requireNotNull(milk.quantity), 0.001)
        assertEquals(MeasurementUnit.MILLILITER, milk.unit)
    }

    @Test
    fun `an ingredient only written in oz or lb stays in that unit`() {
        val needs = ShoppingListCalculator.compute(
            meals = listOf(MealRequirement(recipe(1L, 2, ingredient("Chocolate", 6.0, MeasurementUnit.OUNCE)), 4)),
            pantry = emptyList()
        )

        val chocolate = needs.single()
        assertEquals(12.0, requireNotNull(chocolate.quantity), 0.001)
        assertEquals(MeasurementUnit.OUNCE, chocolate.unit)
    }

    @Test
    fun `spoons become grams or milliliters and merge with metric amounts`() {
        val chili = recipe(1L, 6, ingredient("Piment", 1.0, MeasurementUnit.TEASPOON), ingredient("Beurre", 3.0, MeasurementUnit.TABLESPOON))
        val curry = recipe(2L, 4, ingredient("Cumin", 1.0, MeasurementUnit.TEASPOON), ingredient("farine", 200.0, MeasurementUnit.GRAM))
        val soup = recipe(3L, 4, ingredient("cumin", 1.0, MeasurementUnit.TABLESPOON), ingredient("Farine", 3.0, MeasurementUnit.TABLESPOON))

        val needs = ShoppingListCalculator.compute(
            meals = listOf(MealRequirement(chili, servings = 4), MealRequirement(curry, servings = 4), MealRequirement(soup, servings = 4)),
            pantry = listOf(stock("Beurre", 1.0, MeasurementUnit.TABLESPOON))
        )

        // 2/3 teaspoon of an ingredient without density: milliliters.
        val chiliPowder = needs.byName("Piment")
        assertEquals(3.3, requireNotNull(chiliPowder.quantity), 0.001)
        assertEquals(MeasurementUnit.MILLILITER, chiliPowder.unit)

        // 2 tablespoons of butter (28.5 g) minus one tablespoon in stock.
        val butter = needs.byName("Beurre")
        assertEquals(14.0, requireNotNull(butter.quantity), 0.001)
        assertEquals(MeasurementUnit.GRAM, butter.unit)

        // 1 teaspoon + 1 tablespoon.
        val cumin = needs.byName("Cumin")
        assertEquals(20.0, requireNotNull(cumin.quantity), 0.001)
        assertEquals(MeasurementUnit.MILLILITER, cumin.unit)

        // 200 g + 3 tablespoons (about 24 g) on a single line.
        val flour = needs.byName("Farine")
        assertEquals(224.0, requireNotNull(flour.quantity), 0.001)
        assertEquals(MeasurementUnit.GRAM, flour.unit)
    }

    @Test
    fun `a pinch has no amount and disappears next to a measured amount or a stock`() {
        val needs = ShoppingListCalculator.compute(
            meals = listOf(
                MealRequirement(
                    recipe(
                        1L, 2,
                        ingredient("Muscade", 1.0, MeasurementUnit.PINCH),
                        ingredient("Sel", 2.0, MeasurementUnit.PINCH),
                        ingredient("Poivre", 1.0, MeasurementUnit.PINCH)
                    ),
                    2
                ),
                MealRequirement(recipe(2L, 2, ingredient("sel", 10.0, MeasurementUnit.GRAM)), 2)
            ),
            pantry = listOf(stock("Poivre", null, MeasurementUnit.NONE))
        )

        assertEquals(listOf("muscade", "sel"), needs.map { it.name.lowercase() })
        assertNull(needs.byName("Muscade").quantity)
        assertEquals(MeasurementUnit.NONE, needs.byName("Muscade").unit)
        assertEquals(10.0, requireNotNull(needs.byName("Sel").quantity), 0.001)
    }

    @Test
    fun `singular and plural names are merged, and the pantry matches either form`() {
        val needs = ShoppingListCalculator.compute(
            meals = listOf(
                MealRequirement(recipe(1L, 2, ingredient("citron", 1.0, MeasurementUnit.PIECE), ingredient("Tomatoes", 2.0, MeasurementUnit.PIECE)), 2),
                MealRequirement(recipe(2L, 2, ingredient("Citrons", 2.0, MeasurementUnit.PIECE), ingredient("tomato", 1.0, MeasurementUnit.PIECE)), 2)
            ),
            pantry = listOf(stock("tomate", 1.0, MeasurementUnit.PIECE), stock("Tomatoes", 1.0, MeasurementUnit.PIECE))
        )

        assertEquals(2, needs.size)
        val lemons = needs.byName("citron")
        assertEquals(3.0, requireNotNull(lemons.quantity), 0.001)
        assertEquals(listOf("Recette 1", "Recette 2"), lemons.recipeTitles)
        // 3 tomatoes needed, 1 "Tomatoes" in stock ("tomate" is another word and is not counted).
        assertEquals(2.0, requireNotNull(needs.byName("Tomatoes").quantity), 0.001)
    }
}
