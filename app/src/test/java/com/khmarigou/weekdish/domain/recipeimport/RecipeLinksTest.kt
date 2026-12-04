package com.khmarigou.weekdish.domain.recipeimport

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeLinksTest {

    @Test
    fun `a lone link or a link in a short sentence is imported from the web`() {
        assertEquals("https://www.marmiton.org/tarte", RecipeLinks.linkToImport("https://www.marmiton.org/tarte"))
        assertEquals(
            "https://example.com/r",
            RecipeLinks.linkToImport("Découvre la recette Tarte aux pommes sur Example : https://example.com/r.")
        )
    }

    @Test
    fun `a recipe text containing a link is read as text`() {
        assertNull(RecipeLinks.linkToImport("Crêpes\n250 g de farine\nPlus d'idées sur https://example.com"))
        assertNull(RecipeLinks.linkToImport("Deux liens https://a.fr et https://b.fr"))
        assertNull(RecipeLinks.linkToImport("200 g de farine, 3 oeufs"))
    }

    @Test
    fun `social networks are recognised whatever the subdomain`() {
        assertTrue(RecipeLinks.isSocialNetwork("https://www.instagram.com/p/abc/?igsh=1"))
        assertTrue(RecipeLinks.isSocialNetwork("https://m.facebook.com/story.php?id=1"))
        assertTrue(RecipeLinks.isSocialNetwork("https://vm.tiktok.com/xyz"))
        assertTrue(RecipeLinks.isSocialNetwork("youtu.be/abc"))
        assertFalse(RecipeLinks.isSocialNetwork("https://www.marmiton.org/recettes"))
        assertFalse(RecipeLinks.isSocialNetwork("https://notinstagram.com/p"))
    }
}
