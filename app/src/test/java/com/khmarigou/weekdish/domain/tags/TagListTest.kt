package com.khmarigou.weekdish.domain.tags

import com.khmarigou.weekdish.domain.model.RecipeTag
import org.junit.Assert.assertEquals
import org.junit.Test

class TagListTest {

    @Test
    fun `clean trims and collapses spaces`() {
        assertEquals("Plat du soir", TagList.clean("  Plat   du\n soir "))
        assertEquals("", TagList.clean("   "))
    }

    @Test
    fun `merge keeps the first spelling and drops blanks`() {
        assertEquals(
            listOf("Économique", "Rapide", "Dessert"),
            TagList.merge(listOf("Économique", "Rapide"), listOf("économique", " ", "Dessert", "RAPIDE"))
        )
    }

    @Test
    fun `rename onto an existing tag leaves only one`() {
        assertEquals(listOf("Dessert", "Rapide"), TagList.rename(listOf("Desserts", "Rapide", "Dessert"), "desserts", "Dessert"))
        assertEquals(listOf("Léger"), TagList.rename(listOf("Healthy"), "Healthy", "Léger"))
    }

    @Test
    fun `missing lists the defaults that were removed`() {
        assertEquals(listOf("Fête"), TagList.missing(listOf("rapide"), listOf("Rapide", "Fête")))
    }

    @Test
    fun `counts ignore case and the order follows the language`() {
        val tags = TagList.withCounts(
            library = listOf("Végétarien", "Fête", "Économique"),
            tagsByRecipe = mapOf(1L to listOf("économique", "Dessert"), 2L to listOf("Économique"))
        )

        assertEquals(
            listOf(RecipeTag("Dessert", 1), RecipeTag("Économique", 2), RecipeTag("Fête", 0), RecipeTag("Végétarien", 0)),
            tags
        )
    }
}
