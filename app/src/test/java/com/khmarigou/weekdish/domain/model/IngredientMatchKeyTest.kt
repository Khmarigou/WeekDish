package com.khmarigou.weekdish.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class IngredientMatchKeyTest {

    @Test
    fun `singular and plural forms share a key`() {
        assertEquals(ingredientMatchKey("citron"), ingredientMatchKey("Citrons"))
        assertEquals(ingredientMatchKey("poireau"), ingredientMatchKey("poireaux"))
        assertEquals(ingredientMatchKey("pois chiche"), ingredientMatchKey("pois chiches"))
        assertEquals(ingredientMatchKey("tomato"), ingredientMatchKey("tomatoes"))
        assertEquals(ingredientMatchKey("berry"), ingredientMatchKey("berries"))
        assertEquals(ingredientMatchKey("Crème fraîche"), ingredientMatchKey("creme fraiche"))
    }

    @Test
    fun `short words and double s are left alone`() {
        assertEquals("riz", ingredientMatchKey("riz"))
        assertEquals("cress", ingredientMatchKey("cress"))
        assertNotEquals(ingredientMatchKey("pâte brisée"), ingredientMatchKey("pâtes"))
    }
}
