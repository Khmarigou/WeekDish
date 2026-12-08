package com.khmarigou.weekdish.core.recipetext

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeTextPartsTest {

    @Test
    fun `metadata reads servings and named times`() {
        assertEquals(15, RecipeMetadataExtractor.extract("Préparation : 15 min").metadata.prepMinutes)
        assertEquals(70, RecipeMetadataExtractor.extract("1 h 10 de cuisson").metadata.cookMinutes)
        assertEquals(90, RecipeMetadataExtractor.extract("Temps de cuisson : 1h30").metadata.cookMinutes)
        assertEquals(4, RecipeMetadataExtractor.extract("Pour 4 à 6 personnes").metadata.servings)
        assertEquals(2, RecipeMetadataExtractor.extract("Serves 2").metadata.servings)
    }

    @Test
    fun `an instruction with a time is not metadata`() {
        val cook = RecipeMetadataExtractor.extract("Cook 20 minutes.")
        assertEquals(RecipeMetadata(), cook.metadata)
        assertEquals("Cook 20 minutes.", cook.remainder)
        assertNull(RecipeMetadataExtractor.extract("Couper en 8 parts.").metadata.servings)
    }

    @Test
    fun `cleaner removes decoration and splits inline lists`() {
        val cleaned = RecipeTextCleaner.clean("🍰 Gâteau #yummy @chef\n1️⃣ Mélanger\nfarine • sucre • sel\nVoir https://ex.fr/a.")

        assertEquals(
            listOf("Gâteau", "Mélanger", "farine", "sucre", "sel", "Voir"),
            cleaned.lines.map { it.text }
        )
        assertTrue(cleaned.lines[1].numbered)
        assertEquals(listOf("https://ex.fr/a"), cleaned.urls)
    }

    @Test
    fun `a single number in a sentence is not numbering`() {
        val cleaned = RecipeTextCleaner.clean("Couper en 4. Ajouter le sel.\n1/2 citron")

        assertEquals(listOf("Couper en 4. Ajouter le sel.", "1/2 citron"), cleaned.lines.map { it.text })
        assertFalse(cleaned.lines[1].numbered)
    }

    @Test
    fun `best cut puts the ingredient block before the steps`() {
        assertEquals(2, RecipeLineClassifier.bestCut(listOf(4, 3, -1, -5, -6)))
        assertEquals(0, RecipeLineClassifier.bestCut(listOf(-3, -2)))
        assertEquals(2, RecipeLineClassifier.bestCut(listOf(3, 3)))
        // An ambiguous line between ingredients follows its neighbours.
        assertEquals(3, RecipeLineClassifier.bestCut(listOf(4, -1, 4, -5)))
    }

    @Test
    fun `headings are recognised with or without colon and with inline content`() {
        assertEquals(RecipeTextLexicon.Section.INGREDIENTS to "", RecipeTextLexicon.sectionHeader("Ingrédients"))
        assertEquals(
            RecipeTextLexicon.Section.INGREDIENTS to "200 g de farine",
            RecipeTextLexicon.sectionHeader("Il vous faut : 200 g de farine")
        )
        assertEquals(RecipeTextLexicon.Section.RECIPE to "", RecipeTextLexicon.sectionHeader("La recette"))
        assertNull(RecipeTextLexicon.sectionHeader("Il faut 200 g de farine"))
        assertNull(RecipeTextLexicon.sectionHeader("Recette de la tarte"))
    }
}
