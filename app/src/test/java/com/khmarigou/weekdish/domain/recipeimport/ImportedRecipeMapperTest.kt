package com.khmarigou.weekdish.domain.recipeimport

import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.domain.model.ImportedRecipeDraft
import org.junit.Assert.assertEquals
import org.junit.Test

class ImportedRecipeMapperTest {

    @Test
    fun `a draft becomes a recipe with parsed ingredients and numbered steps`() {
        val recipe = ImportedRecipeDraft(
            title = "  Crêpes ",
            description = " Pour 4 ",
            baseServings = 0,
            prepTimeMinutes = -5,
            cookTimeMinutes = 10,
            rawIngredientLines = listOf("250 g de farine", "", "4 œufs"),
            steps = listOf("Mélanger.", "  ", "Laisser reposer.\nCuire."),
            imageUri = "file:///photo.jpg",
            sourceUrl = "https://example.com",
            tags = listOf("Dessert")
        ).toRecipe(id = 9L)

        assertEquals(9L, recipe.id)
        assertEquals("Crêpes", recipe.title)
        assertEquals("Pour 4", recipe.description)
        assertEquals(1, recipe.baseServings)
        assertEquals(0, recipe.prepTimeMinutes)
        assertEquals(10, recipe.cookTimeMinutes)
        assertEquals(listOf("farine", "œufs"), recipe.ingredients.map { it.ingredient.name })
        assertEquals(MeasurementUnit.GRAM, recipe.ingredients.first().unit)
        assertEquals(250.0, requireNotNull(recipe.ingredients.first().quantity), 0.001)
        assertEquals(listOf("Mélanger.", "Laisser reposer.", "Cuire."), recipe.steps.map { it.instruction })
        assertEquals(listOf(1, 2, 3), recipe.steps.map { it.position })
        assertEquals(listOf("Dessert"), recipe.tags)
        assertEquals("file:///photo.jpg", recipe.imageUri)
        assertEquals("https://example.com", recipe.sourceUrl)
    }
}
