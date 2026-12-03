package com.khmarigou.weekdish.domain.print

import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.domain.model.Ingredient
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.model.RecipeIngredient
import com.khmarigou.weekdish.domain.model.RecipeStep
import org.junit.Assert.assertEquals
import org.junit.Test

class RecipePrintContentTest {

    private val recipe = Recipe(
        title = "Crêpes",
        baseServings = 4,
        prepTimeMinutes = 10,
        cookTimeMinutes = 20,
        ingredients = listOf(
            RecipeIngredient(ingredient = Ingredient(name = "farine"), quantity = 250.0, unit = MeasurementUnit.GRAM),
            RecipeIngredient(ingredient = Ingredient(name = "œufs"), quantity = 3.0, unit = MeasurementUnit.PIECE, note = " "),
            RecipeIngredient(ingredient = Ingredient(name = "sel"), quantity = null, unit = MeasurementUnit.PINCH, note = "fin")
        ),
        steps = listOf(
            RecipeStep(position = 2, instruction = "Cuire à la poêle."),
            RecipeStep(position = 1, instruction = "  Mélanger.  "),
            RecipeStep(position = 3, instruction = "   ")
        ),
        imageUri = "file:///photo.jpg"
    )

    @Test
    fun `quantities follow the servings shown on screen`() {
        val content = RecipePrintContent.from(recipe, servings = 8)

        assertEquals(8, content.servings)
        assertEquals(
            listOf(
                PrintedIngredient(quantity = 500.0, unit = MeasurementUnit.GRAM, name = "farine", note = null),
                PrintedIngredient(quantity = 6.0, unit = MeasurementUnit.PIECE, name = "œufs", note = null),
                PrintedIngredient(quantity = null, unit = MeasurementUnit.PINCH, name = "sel", note = "fin")
            ),
            content.ingredients
        )
    }

    @Test
    fun `scaled quantities switch to a larger unit when they grow`() {
        val content = RecipePrintContent.from(recipe, servings = 16)

        assertEquals(PrintedIngredient(1.0, MeasurementUnit.KILOGRAM, "farine", null), content.ingredients.first())
    }

    @Test
    fun `steps are ordered, trimmed and blank ones dropped`() {
        val content = RecipePrintContent.from(recipe, servings = 4)

        assertEquals(listOf("Mélanger.", "Cuire à la poêle."), content.steps)
        assertEquals(10, content.prepTimeMinutes)
        assertEquals(20, content.cookTimeMinutes)
        assertEquals("file:///photo.jpg", content.imageUri)
    }

    @Test
    fun `servings never drop below one`() {
        assertEquals(1, RecipePrintContent.from(recipe, servings = 0).servings)
    }
}
